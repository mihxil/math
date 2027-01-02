/*
 *  Copyright 2027 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.math.symbolic;

import java.math.BigInteger;
import java.util.*;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.AdditiveMonoidElement;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.ScalarField;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumber;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.exceptions.MathException;
import org.meeuw.math.exceptions.NoSuchOperatorException;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.math.operators.BasicFunction;
import org.meeuw.math.operators.SpecialFunction;
import org.meeuw.math.uncertainnumbers.Uncertain;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.*;

/**
 * Solves {@link Equation equations} in one variable, exactly, like {@code Solve} of Mathematica: {@code x^2 = 5} has
 * the solutions {@code x = -√5} and {@code x = √5}.
 * <p>
 * The solutions of a polynomial equation are the zeros of {@code left - right}: those of the factors of its numerator,
 * as {@link Simplifier#factor} makes them, but not those of its denominator. In a structure in which square roots are
 * exact, like {@code ℚ̄}, those factors are of degree 1 where their roots can be written with roots, so also
 * {@code x^2 = -1} has solutions, {@code x = -i} and {@code x = i}, and {@code x^3 = 2} three. Of real numbers, factors
 * of degree 2 are solved with the quadratic formula, and those like {@code a xⁿ + c} with {@code n}-th roots, and only
 * real solutions are given, so {@code x^2 = -1} has none. Cubics of real numbers are solved by Cardano's formula, or, if
 * they have three real solutions, which can't be written with real roots, by the trigonometric formula of Viète:
 * {@code x^3 - 3 x + 1 = 0} has {@code x = 2 cos(2 π / 9)}, {@code 2 cos(4 π / 9)} and {@code 2 cos(8 π / 9)}.
 * <p>
 * Other variables can be coefficients, like in {@code a x^2 + b x + c = 0}, of which the solutions are those of the
 * quadratic formula, or in {@code x^2 = y}. Then whether a solution is real can't be known, and it is assumed that the
 * coefficient of the highest power isn't zero, like Mathematica does: it gives the generic solutions.
 * <p>
 * Other equations are solved by taking the functions from the side with the variable, by applying their inverses to
 * the other side, like {@code exp(x) = 2}, which is {@code x = ln(2)}, or {@code sqrt(x) = 2}, which is {@code x = 4}.
 * Periodic functions have infinitely many solutions, which are given with a variable that is any integer, like
 * Mathematica does: {@code sin(x) = 0} has the solutions {@code x = 2 π n} and {@code x = π + 2 π n}, with
 * {@code n ∈ ℤ}. A product is zero if one of its factors is, so {@code x sin(x) = 0} has {@code x = 0} too. A polynomial
 * in one function of the variable is solved for that, like {@code exp(2 x) - 3 exp(x) + 2 = 0}, which has {@code x = 0}
 * and {@code x = ln(2)}, or {@code 2 sin(x)^2 - sin(x) - 1 = 0}.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/Solve.html">Wolfram Language: Solve</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cubic_equation#Trigonometric_solution_for_three_real_roots">Wikipedia: Cubic equation, trigonometric solution for three real roots</a>
 * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#General_solutions">Wikipedia: Inverse trigonometric functions, general solutions</a>
 * @since 1.1
 */
public final class Solver<E extends AlgebraicElement<E>> {

    /**
     * The names that the variable that is any integer may have: the first one that the equation doesn't have already.
     */
    private static final List<String> INTEGERS = List.of("n", "m", "k", "l", "j");

    /**
     * Solutions of an equation.
     *
     * @param equations the solutions, as equations of the variable and its values, like {@code x = √5}
     * @param integers  the names of the variables in them that can be any integer, like the {@code n} of {@code x = 2 π n}
     */
    public record Solutions<E extends AlgebraicElement<E>>(List<Equation<E>> equations, List<String> integers) {
    }

    /**
     * Solutions of a system of equations.
     *
     * @param solutions each solution, as equations of the variables and their values, in the order of the variables,
     *                  like {@code {x = 1, y = 2}}; without those that can have any value, of which the others are then
     *                  expressions; with an equation of a variable, if it could not be solved exactly, like
     *                  {@code x⁵ - x - 1 = 0}, and with the values of the parameters, if the solution is for those
     * @param variables the variables it is solved for
     * @param integers  the names of the variables in them that can be any integer, like the {@code n} of
     *                  {@code {x = 2 + i π n / ln(2), y = 1 + i π n / ln(2)}}
     * @since 1.1
     */
    public record SystemSolutions<E extends AlgebraicElement<E>>(List<List<Equation<E>>> solutions, List<String> variables, List<String> integers) {

        /**
         * Solutions without integers.
         */
        public SystemSolutions(List<List<Equation<E>>> solutions, List<String> variables) {
            this(solutions, variables, List.of());
        }
    }

    /**
     * The solutions of a system of equations in the variables that they have, see {@link #solve(List, List, AlgebraicStructure)}.
     *
     * @since 1.1
     */
    public static <F extends AlgebraicElement<F>> SystemSolutions<F> solve(List<Equation<F>> equations, AlgebraicStructure<F> structure) {
        SortedSet<String> names = new TreeSet<>();
        for (Equation<F> equation : equations) {
            variables(equation.left(), structure, names);
            variables(equation.right(), structure, names);
        }
        if (names.isEmpty()) {
            throw new IllegalArgumentException("There are no variables in " + equations);
        }
        return solve(equations, List.copyOf(names), structure);
    }

    /**
     * The solutions of a system of polynomial equations, with rational coefficients, in the variables, like
     * {@code Solve} of Mathematica: {@code x² + y² = 1} and {@code x = y} have the solutions
     * {@code {x = -√2 / 2, y = -√2 / 2}} and {@code {x = √2 / 2, y = √2 / 2}}. The {@link Groebner Gröbner basis} of the
     * polynomials {@code left - right} (of their numerators, if they are fractions), in the lexicographic order with the
     * first variable highest, is triangular: its last polynomials have only the last variable, which are solved for it,
     * like an equation in one variable, and the values found are substituted into those with the variable before it,
     * and so on. A variable that no polynomial of the basis starts with can have any value, and the others are then
     * expressions of it, like {@code x = 1 - y} of {@code x + y = 1}; also if the polynomials that start with it are all
     * zero for the values of the variables after it, like {@code x} of {@code x y = x} and {@code y² = 1} for
     * {@code y = 1}. Other names in the equations are parameters, which
     * come after the variables in the order, so that the solutions are expressions of them, like
     * {@code {x = (a + b) / 2, y = (a - b) / 2}} of {@code x + y = a} and {@code x - y = b}: generic solutions, that
     * may not be ones for some values of the parameters, like for which a denominator is zero. Those values are cases
     * of their own, with the values of the parameters in the solutions, like {@code Reduce} of Mathematica does: so
     * {@code a x = b} has the solutions {@code {x = b / a}}, and {@code {a = 0, b = 0}}, for which {@code x} can have
     * any value, and {@code x = a} and {@code x = b} has {@code {x = b, a = b}}. Every solution is checked in the
     * equations themselves, so that those for which a denominator is zero are not solutions. If in a case the polynomial
     * in a variable can't be solved exactly, like {@code x⁵ - x - 1}, that case has it as an equation, of which the other
     * variables may be expressions: {@code x⁵ - x - 1 = y} and {@code y = 0} have {@code {x⁵ - x - 1 = 0, y = 0}}.
     *
     * @param variables the variables to solve it for, of which the values are found in the reverse order
     * @throws UnsupportedOperationException if they are not polynomials with rational coefficients in the variables, if
     * the basis takes too long to calculate, or if in no case a polynomial in one variable can be solved exactly
     * @see <a href="https://en.wikipedia.org/wiki/System_of_polynomial_equations">Wikipedia: System of polynomial
     * equations</a>
     * @see <a href="https://en.wikipedia.org/wiki/Gr%C3%B6bner_basis#Solving_equations">Wikipedia: Gröbner basis, Solving
     * equations</a>
     * @since 1.1
     */
    public static <F extends AlgebraicElement<F>> SystemSolutions<F> solve(List<Equation<F>> equations, List<String> variables, AlgebraicStructure<F> structure) {
        if (equations.stream().anyMatch(e -> hasKernel(e.left(), variables, structure) || hasKernel(e.right(), variables, structure))) {
            List<String> integers = new ArrayList<>();
            List<List<Equation<F>>> solutions = transcendental(equations, variables, structure, 0, integers).stream()
                .map(solution -> solution.stream()
                    .map(e -> {
                        Expression<F> removed = periodsRemoved(e.right(), integers, structure);
                        Expression<F> value = removed.equals(e.right()) ? e.right() : Simplifier.simplify(removed, structure);
                        value = Simplifier.withSmallestBases(value, structure);
                        return value.equals(e.right()) ? e : new Equation<>(e.left(), value);
                    })
                    .toList())
                .map(solution -> integersMerged(solution, integers, structure))
                .toList();
            // only the integers that are in the solutions
            List<String> used = integers.stream()
                .filter(n -> solutions.stream().flatMap(List::stream).anyMatch(e -> Simplifier.contains(e.right(), v -> v.getName().equals(n))))
                .toList();
            return new SystemSolutions<>(solutions, variables, used);
        }
        // the other names are parameters, after the variables, so lowest in the order
        List<String> names = new ArrayList<>(variables);
        SortedSet<String> parameters = new TreeSet<>();
        for (Equation<F> equation : equations) {
            variables(equation.left(), structure, parameters);
            variables(equation.right(), structure, parameters);
        }
        parameters.removeAll(variables);
        names.addAll(parameters);
        List<Expression<F>> differences = new ArrayList<>();
        List<Expression<F>> withoutRoots = new ArrayList<>();
        // the square roots with the variables, each an unknown s of its own, with s² = what it is of, first in the order,
        // so that they are eliminated
        Map<Expression<F>, Variable<F>> roots = new LinkedHashMap<>();
        for (Equation<F> equation : equations) {
            Expression<F> difference = new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right());
            differences.add(difference);
            withoutRoots.add(rootsReplaced(difference, names, roots, structure));
        }
        for (Map.Entry<Expression<F>, Variable<F>> root : roots.entrySet()) {
            withoutRoots.add(new BinaryOperation<>(SUBTRACTION, new IntPowerOperation<>(root.getValue(), new Value<>(Simplifier.integer(2, structure))), root.getKey()));
        }
        List<String> auxiliary = roots.values().stream().map(Variable::getName).toList();
        names.addAll(0, auxiliary);
        List<MultivariatePolynomial> polynomials = new ArrayList<>();
        for (int i = 0; i < withoutRoots.size(); i++) {
            Expression<F> together = Simplifier.together(withoutRoots.get(i), structure);
            Expression<F> numerator = together instanceof BinaryOperation<F> fraction && fraction.getOperator() == DIVISION ? fraction.getLeft() : together;
            Equation<F> equation = i < equations.size() ? equations.get(i) : new Equation<>(withoutRoots.get(i), Simplifier.zero(structure));
            polynomials.add(Simplifier.multivariate(numerator, names, structure)
                .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + equation + ": it is not a polynomial with rational coefficients in " + variables + " and " + parameters)));
        }
        List<Variable<F>> unknowns = names.stream()
            .map(name -> roots.values().stream().filter(r -> r.getName().equals(name)).findFirst()
                .orElseGet(() -> new Variable<F>(name, () -> {
                    throw new IllegalStateException("No value for " + name);
                })))
            .toList();
        int[] order = eliminationOrder(polynomials, auxiliary.size(), variables.size(), names.size());
        List<MultivariatePolynomial> ordered = polynomials.stream().map(p -> p.permuted(order)).toList();
        List<String> orderedNames = Arrays.stream(order).mapToObj(names::get).toList();
        List<Variable<F>> orderedUnknowns = Arrays.stream(order).mapToObj(unknowns::get).toList();
        List<Case<F>> cases = components(ordered, auxiliary.size() + variables.size(), orderedNames, orderedUnknowns, structure, 0);
        List<List<Equation<F>>> result = new ArrayList<>();
        for (Case<F> c : cases) {
            if (!differences.stream().allMatch(d -> vanishes(substitute(d, c.values()), structure))) {
                continue;
            }
            List<Equation<F>> solution = new ArrayList<>();
            // the variables, and the parameters that have values in this case, or an equation that was not solved; not the
            // square roots
            for (int v = auxiliary.size(); v < names.size(); v++) {
                if (c.values().containsKey(names.get(v))) {
                    solution.add(new Equation<>(unknowns.get(v), Simplifier.simplify(c.values().get(names.get(v)), structure)));
                } else if (c.unsolved().containsKey(names.get(v))) {
                    solution.add(new Equation<>(c.unsolved().get(names.get(v)), Simplifier.zero(structure)));
                }
            }
            if (!result.contains(solution)) {
                result.add(solution);
            }
        }
        if (!cases.isEmpty() && cases.stream().allMatch(c -> c.values().isEmpty())) {
            // nothing solved at all
            throw new UnsupportedOperationException("Can't solve " + String.join(", ", cases.get(0).unsolved().entrySet().stream()
                .map(e -> ExpressionFormatter.unicode(e.getValue()) + " = 0 for " + e.getKey())
                .toList()) + " exactly");
        }
        // the generic solutions first, then those for values of the parameters
        result.sort(Comparator.<List<Equation<F>>>comparingLong(solution -> solution.stream()
                .filter(e -> e.left() instanceof Variable<F> v && parameters.contains(v.getName()))
                .count())
            .thenComparing(Solver::compare));
        // without the special cases of others, like {x = 0, z = 0} of {z = 0}, and {x = -d / (b c), y = 1 / b, a = 0}
        // of {x = d / (a d - b c), y = -c / (a d - b c)}
        List<List<Equation<F>>> general = new ArrayList<>();
        for (int i = 0; i < result.size(); i++) {
            List<Equation<F>> solution = result.get(i);
            boolean special = false;
            for (int j = 0; j < result.size() && !special; j++) {
                List<Equation<F>> other = result.get(j);
                // of two that are special cases of each other, the first is kept
                special = j != i && specialCase(solution, other, structure) && (j < i || !specialCase(other, solution, structure));
            }
            if (!special) {
                general.add(solution);
            }
        }
        return new SystemSolutions<>(List.copyOf(general), variables);
    }

    /**
     * How often {@link #transcendental} solves a system again, at most, with what it found. Our choice.
     */
    private static final int MAX_TRANSCENDENTAL_DEPTH = 4;

    /**
     * The functions of the variables that {@link #transcendental} replaces by unknowns, see {@link #hasKernel}.
     */
    private static final Set<AlgebraicUnaryOperator> TRANSCENDENTAL_KERNELS = Set.of(EXP, LN, SIN, COS, TAN);

    /**
     * Whether the expression has a function of the variables that {@link #transcendental} replaces by an unknown: an
     * exponential {@code exp(u)}, a power {@code aᵘ} of a base without them, a logarithm {@code ln(u)}, a sine, cosine
     * or tangent, or, of real numbers, an absolute value {@code |u|}.
     */
    private static <F extends AlgebraicElement<F>> boolean hasKernel(Expression<F> expression, List<String> variables, AlgebraicStructure<F> structure) {
        if (isKernel(expression, variables, structure)) {
            return true;
        }
        if (expression instanceof BinaryOperation<F> binary) {
            return hasKernel(binary.getLeft(), variables, structure) || hasKernel(binary.getRight(), variables, structure);
        }
        if (expression instanceof UnaryOperation<F> unary) {
            return hasKernel(unary.getOperand(), variables, structure);
        }
        if (expression instanceof FunctionApplication<F> application) {
            return hasKernel(application.getArgument(), variables, structure);
        }
        return false;
    }

    private static <F extends AlgebraicElement<F>> boolean isKernel(Expression<F> expression, List<String> variables, AlgebraicStructure<F> structure) {
        Predicate<Variable<?>> isVariable = v -> variables.contains(v.getName());
        if (expression instanceof UnaryOperation<F> unary && TRANSCENDENTAL_KERNELS.contains(unary.getOperator())) {
            return Simplifier.contains(unary.getOperand(), isVariable);
        }
        if (expression instanceof BinaryOperation<F> power && (power instanceof IntPowerOperation<F> || power.getOperator() == POWER)) {
            return !Simplifier.contains(power.getLeft(), isVariable) && Simplifier.contains(power.getRight(), isVariable);
        }
        if (expression instanceof FunctionApplication<F> application && application.getFunction() == BasicFunction.ABS) {
            return structure instanceof ScalarField<?, ?> && Simplifier.contains(application.getArgument(), isVariable);
        }
        return false;
    }

    /**
     * The solutions of a system with exponentials, powers {@code aᵘ}, logarithms and absolute values of the variables,
     * see {@link #hasKernel}. Each of those is replaced by an unknown of its own, and constants that are not rational
     * numbers, like {@code ln(6)}, by parameters, so that it is a system of polynomial equations, which is solved, see
     * {@link #solve(List, List, AlgebraicStructure)}. Of each of its solutions, the values of the variables are
     * substituted in the equations, with those of the unknowns: {@code f(u) = c}. If {@code c} is a number, that is
     * {@code u = ln(c)} for {@code exp(u)}, {@code u = exp(c)} for {@code ln(u)}, {@code u = ln(c) / ln(a)} for
     * {@code aᵘ}, and {@code u² = c²} for {@code |u|}. Those equations, in the variables that have no value yet, are
     * solved again, in the same way, or, if they have one of them, like equations in one variable. So
     * {@code exp(x) + exp(y) = 3} and {@code exp(x) - exp(y) = 1} have {@code {x = ln(2), y = 0}}, and
     * {@code 2^x + 2^y = 6} and {@code x + y = 3}, with {@code x = 3 - y}, are {@code 2^(3 - y) + 2^y = 6}, so
     * {@code {x = 1, y = 2}} and {@code {x = 2, y = 1}}. Every solution is checked in the equations themselves, so that,
     * of real numbers, there are none with a logarithm of a negative number, and none with the wrong sign in an absolute
     * value. The unknowns and how it solves again are our choice. Of complex numbers, {@code exp(u) = c} is
     * {@code u = ln(c) + 2 π i n}, for any integer {@code n}, and each time it is inverted with another integer, which is
     * added to the integers; the integers of equations in one variable are too.
     *
     * @see <a href="https://en.wikipedia.org/wiki/System_of_polynomial_equations">Wikipedia: System of polynomial equations</a>
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>, the same idea
     */
    private static <F extends AlgebraicElement<F>> List<List<Equation<F>>> transcendental(List<Equation<F>> equations, List<String> variables, AlgebraicStructure<F> structure, int depth, List<String> integers) {
        if (depth > MAX_TRANSCENDENTAL_DEPTH) {
            throw new UnsupportedOperationException("Can't solve " + equations + " exactly");
        }
        List<Equation<F>> relevant = logarithmsOfProducts(equations.stream()
            .filter(e -> !vanishesIdentically(e, structure))
            .toList(), variables, structure);
        if (variables.size() == 1) {
            return checked(inOneVariable(relevant, variables.get(0), structure, integers), equations, variables, structure)
                .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + equations + " exactly"));
        }
        Optional<List<List<Equation<F>>>> separately = oneVariableFirst(relevant, variables, structure, depth, integers);
        if (separately.isPresent()) {
            return checked(separately.get(), equations, variables, structure)
                .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + equations + " exactly"));
        }
        UnsupportedOperationException unsolved = new UnsupportedOperationException("Can't solve " + equations + " exactly");
        try {
            Optional<List<List<Equation<F>>>> checked = checked(bySubstitution(relevant, variables, structure, depth, integers), equations, variables, structure);
            if (checked.isPresent()) {
                return checked.get();
            }
        } catch (UnsupportedOperationException e) {
            unsolved = e;
        }
        Optional<List<List<Equation<F>>>> eliminated = eliminated(relevant, variables, structure, depth, integers);
        if (eliminated.isPresent()) {
            Optional<List<List<Equation<F>>>> checked = checked(eliminated.get(), equations, variables, structure);
            if (checked.isPresent()) {
                return checked.get();
            }
        }
        throw unsolved;
    }

    /**
     * The solutions that are solutions of the equations themselves, see {@link #transcendental}, or empty if there
     * are none, but some that are not solved, like {@code y = 4 y / e²}.
     */
    private static <F extends AlgebraicElement<F>> Optional<List<List<Equation<F>>>> checked(List<List<Equation<F>>> result, List<Equation<F>> equations, List<String> variables, AlgebraicStructure<F> structure) {
        List<List<Equation<F>>> checked = new ArrayList<>();
        boolean unsolved = false;
        for (List<Equation<F>> solution : result) {
            Map<String, Expression<F>> values = new LinkedHashMap<>();
            for (Equation<F> e : solution) {
                if (e.left() instanceof Variable<F> v) {
                    values.put(v.getName(), e.right());
                }
            }
            if (values.values().stream().anyMatch(value -> Simplifier.contains(value, w -> variables.contains(w.getName())))) {
                // like y = 4 y / e²: not solved
                unsolved = true;
                continue;
            }
            if (equations.stream().allMatch(e -> vanishes(substitute(new BinaryOperation<>(SUBTRACTION, e.left(), e.right()), values), structure))
                && values.values().stream().allMatch(v -> real(v, structure))
                && !checked.contains(solution)) {
                checked.add(solution);
            }
        }
        if (unsolved && checked.isEmpty()) {
            return Optional.empty();
        }
        checked.sort(Solver::compare);
        return Optional.of(checked);
    }

    /**
     * If {@link #bySubstitution} can't solve them: the solutions with a variable that is in one of the equations only in
     * sums, products, quotients and integer powers, like {@code y} of {@code 2^x y = 12}, solved from it, without
     * integers, and substituted in the others, which are then solved for the other variables. As the unknowns of
     * {@link #bySubstitution} are independent, they don't have that {@code ln(y)} is the logarithm of {@code y}, while
     * with {@code y = 12 / 2ˣ}, {@code x + ln(y) = 2 + ln(3)} is an equation in {@code x} alone. Empty if there is no
     * such variable, or it can't be solved like that. Our choice.
     */
    private static <F extends AlgebraicElement<F>> Optional<List<List<Equation<F>>>> eliminated(List<Equation<F>> equations, List<String> variables,
                                                                                              AlgebraicStructure<F> structure, int depth, List<String> integers) {
        for (Equation<F> equation : equations) {
            for (String variable : variables) {
                if (!Simplifier.contains(new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right()), v -> v.getName().equals(variable))
                    || !algebraicIn(equation.left(), variable, structure) || !algebraicIn(equation.right(), variable, structure)) {
                    continue;
                }
                try {
                    Solutions<F> values = solve(equation, variable, structure);
                    if (!values.integers().isEmpty() || values.equations().isEmpty()) {
                        continue;
                    }
                    List<String> others = variables.stream().filter(v -> !v.equals(variable)).toList();
                    List<List<Equation<F>>> result = new ArrayList<>();
                    for (Equation<F> value : values.equations()) {
                        List<Equation<F>> rest = equations.stream()
                            .filter(e -> e != equation)
                            .map(e -> new Equation<>(Simplifier.substitute(e.left(), variable, value.right()), Simplifier.substitute(e.right(), variable, value.right())))
                            .toList();
                        for (List<Equation<F>> solution : transcendental(rest, others, structure, depth + 1, integers)) {
                            Map<String, Expression<F>> known = new LinkedHashMap<>();
                            solution.forEach(e -> known.put(((Variable<F>) e.left()).getName(), e.right()));
                            known.put(variable, Simplifier.simplify(substitute(value.right(), known), structure));
                            List<Equation<F>> complete = new ArrayList<>();
                            for (String v : variables) {
                                complete.add(new Equation<>(new Variable<>(v, () -> {
                                    throw new IllegalStateException("No value for " + v);
                                }), known.get(v)));
                            }
                            result.add(complete);
                        }
                    }
                    return Optional.of(result);
                } catch (RuntimeException e) {
                    // not like this
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Whether the variable is in the expression only in sums, products, quotients and integer powers, and not in a
     * function, or an exponent, see {@link #eliminated}.
     */
    private static <F extends AlgebraicElement<F>> boolean algebraicIn(Expression<F> expression, String variable, AlgebraicStructure<F> structure) {
        if (expression instanceof BinaryOperation<F> binary) {
            AlgebraicBinaryOperator operator = binary.getOperator();
            if (operator == ADDITION || operator == SUBTRACTION || Simplifier.isMultiplication(operator, structure) || operator == DIVISION) {
                return algebraicIn(binary.getLeft(), variable, structure) && algebraicIn(binary.getRight(), variable, structure);
            }
            if (binary instanceof IntPowerOperation<F> || operator == POWER) {
                OptionalDouble exponent = Simplifier.contains(binary.getRight(), v -> true) ? OptionalDouble.empty() : doubleValue(binary.getRight());
                if (exponent.isPresent() && exponent.getAsDouble() == Math.rint(exponent.getAsDouble())) {
                    return algebraicIn(binary.getLeft(), variable, structure);
                }
            }
        }
        if (expression instanceof UnaryOperation<F> unary && unary.getOperator() == NEGATION) {
            return algebraicIn(unary.getOperand(), variable, structure);
        }
        return expression instanceof Variable<F> || !Simplifier.contains(expression, v -> v.getName().equals(variable));
    }

    private static <F extends AlgebraicElement<F>> OptionalDouble doubleValue(Expression<F> expression) {
        Optional<ComplexNumber> approximation = Simplifier.approximation(expression);
        return approximation.isPresent() && approximation.get().getImaginary().doubleValue() == 0
            ? OptionalDouble.of(approximation.get().getReal().doubleValue()) : OptionalDouble.empty();
    }

    /**
     * Of real numbers, if the equations have the logarithm of a variable {@code y}, of the equations that are products of
     * {@code y}, powers, exponentials and positive numbers on both sides, the logarithms of both sides, as then
     * {@code y} is positive in every solution: {@code 2^x y = 12} is {@code x ln(2) + ln(y) = ln(12)}, which, with
     * {@code x + ln(y) = 2 + ln(3)}, are linear equations in {@code x} and {@code ln(y)}. Our choice.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm, Product, quotient, power, and root</a>
     */
    private static <F extends AlgebraicElement<F>> List<Equation<F>> logarithmsOfProducts(List<Equation<F>> equations, List<String> variables, AlgebraicStructure<F> structure) {
        if (!(structure instanceof ScalarField<?, ?>) || !structure.getSupportedUnaryOperators().contains(LN)) {
            return equations;
        }
        Set<String> logarithms = new HashSet<>();
        for (Equation<F> e : equations) {
            logarithmsOfVariables(e.left(), variables, logarithms);
            logarithmsOfVariables(e.right(), variables, logarithms);
        }
        if (logarithms.isEmpty()) {
            return equations;
        }
        List<Equation<F>> result = new ArrayList<>();
        for (Equation<F> e : equations) {
            List<Expression<F>> left = new ArrayList<>();
            List<Expression<F>> right = new ArrayList<>();
            boolean[] withVariable = {false};
            if (logarithmOfProduct(e.left(), variables, logarithms, structure, left, withVariable)
                && logarithmOfProduct(e.right(), variables, logarithms, structure, right, withVariable) && withVariable[0]
                && (Simplifier.contains(e.left(), v -> variables.contains(v.getName())) || Simplifier.contains(e.right(), v -> variables.contains(v.getName())))) {
                result.add(new Equation<>(sum(left, structure), sum(right, structure)));
            } else {
                result.add(e);
            }
        }
        return result;
    }

    private static <F extends AlgebraicElement<F>> Expression<F> sum(List<Expression<F>> terms, AlgebraicStructure<F> structure) {
        Expression<F> result = Simplifier.zero(structure);
        for (Expression<F> term : terms) {
            result = new BinaryOperation<>(ADDITION, result, term);
        }
        return Simplifier.simplify(result, structure);
    }

    private static <F extends AlgebraicElement<F>> void logarithmsOfVariables(Expression<F> expression, List<String> variables, Set<String> result) {
        if (expression instanceof UnaryOperation<F> unary) {
            if (unary.getOperator() == LN && unary.getOperand() instanceof Variable<F> v && variables.contains(v.getName())) {
                result.add(v.getName());
            }
            logarithmsOfVariables(unary.getOperand(), variables, result);
        } else if (expression instanceof BinaryOperation<F> binary) {
            logarithmsOfVariables(binary.getLeft(), variables, result);
            logarithmsOfVariables(binary.getRight(), variables, result);
        } else if (expression instanceof FunctionApplication<F> application) {
            logarithmsOfVariables(application.getArgument(), variables, result);
        }
    }

    /**
     * The logarithms of the factors of a product of positive factors, see {@link #logarithmsOfProducts}, or
     * {@code false} if it is not one.
     */
    private static <F extends AlgebraicElement<F>> boolean logarithmOfProduct(Expression<F> expression, List<String> variables, Set<String> logarithms, AlgebraicStructure<F> structure, List<Expression<F>> terms, boolean[] withVariable) {
        Predicate<Variable<?>> isVariable = v -> variables.contains(v.getName());
        if (expression instanceof BinaryOperation<F> product && Simplifier.isMultiplication(product.getOperator(), structure)) {
            return logarithmOfProduct(product.getLeft(), variables, logarithms, structure, terms, withVariable)
                && logarithmOfProduct(product.getRight(), variables, logarithms, structure, terms, withVariable);
        }
        if (expression instanceof BinaryOperation<F> quotient && quotient.getOperator() == DIVISION) {
            List<Expression<F>> denominator = new ArrayList<>();
            if (!logarithmOfProduct(quotient.getLeft(), variables, logarithms, structure, terms, withVariable)
                || !logarithmOfProduct(quotient.getRight(), variables, logarithms, structure, denominator, withVariable)) {
                return false;
            }
            denominator.forEach(d -> terms.add(new UnaryOperation<>(NEGATION, d)));
            return true;
        }
        if (expression instanceof UnaryOperation<F> exp && exp.getOperator() == EXP) {
            terms.add(exp.getOperand());
            return true;
        }
        if (expression instanceof Variable<F> v && logarithms.contains(v.getName())) {
            withVariable[0] = true;
            terms.add(new UnaryOperation<>(LN, v));
            return true;
        }
        if (expression instanceof BinaryOperation<F> power && power.getOperator() == POWER) {
            if (power.getLeft() instanceof Variable<F> v && logarithms.contains(v.getName()) && !Simplifier.contains(power.getRight(), isVariable)) {
                // yᵏ
                withVariable[0] = true;
                terms.add(new BinaryOperation<>(MULTIPLICATION, power.getRight(), new UnaryOperation<>(LN, v)));
                return true;
            }
            if (!Simplifier.contains(power.getLeft(), isVariable) && positiveNumber(power.getLeft())) {
                // aᵘ, for a > 0
                terms.add(new BinaryOperation<>(MULTIPLICATION, power.getRight(), new UnaryOperation<>(LN, power.getLeft())));
                return true;
            }
            return false;
        }
        if (!Simplifier.contains(expression, isVariable) && positiveNumber(expression)) {
            terms.add(new UnaryOperation<>(LN, expression));
            return true;
        }
        return false;
    }

    private static <F extends AlgebraicElement<F>> boolean positiveNumber(Expression<F> expression) {
        Optional<ComplexNumber> approximation = Simplifier.approximation(expression);
        return approximation.isPresent() && approximation.get().getImaginary().doubleValue() == 0 && approximation.get().getReal().doubleValue() > 1e-9;
    }

    /**
     * Whether the value is real, if it should be, as the structure is that of real numbers: so not {@code ln(-2)}, of
     * which {@code exp(ln(-2)) = -2} nevertheless. Values with other variables, or without an approximation, are.
     */
    private static <F extends AlgebraicElement<F>> boolean real(Expression<F> value, AlgebraicStructure<F> structure) {
        if (!(structure instanceof ScalarField<?, ?>) || Simplifier.contains(value, v -> structure.getConstant(v.getName()).isEmpty())) {
            return true;
        }
        Optional<ComplexNumber> approximation = Simplifier.approximation(value);
        return approximation.isEmpty() || (Math.abs(approximation.get().getImaginary().doubleValue()) < 1e-12
            && Double.isFinite(approximation.get().getReal().doubleValue()));
    }

    private static <F extends AlgebraicElement<F>> boolean vanishesIdentically(Equation<F> equation, AlgebraicStructure<F> structure) {
        return identicallyZero(new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right()), structure)
            && Simplifier.simplify(new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right()), structure) instanceof Value<F>;
    }

    /**
     * The solutions of equations in one variable: those of the first that can be solved, that are solutions of the
     * others too. Their integers are renamed to ones that are not in the integers yet, and added to them.
     */
    private static <F extends AlgebraicElement<F>> List<List<Equation<F>>> inOneVariable(List<Equation<F>> equations, String variable, AlgebraicStructure<F> structure, List<String> integers) {
        RuntimeException unsolvable = null;
        for (Equation<F> equation : equations) {
            Set<String> names = new HashSet<>();
            variables(equation.left(), structure, names);
            variables(equation.right(), structure, names);
            if (!names.contains(variable)) {
                continue;
            }
            try {
                Solutions<F> solutions = solve(equation, variable, structure);
                Map<String, Expression<F>> renamed = new LinkedHashMap<>();
                for (String n : solutions.integers()) {
                    renamed.put(n, newInteger(integers, names));
                }
                List<List<Equation<F>>> result = new ArrayList<>();
                for (Equation<F> solution : solutions.equations()) {
                    result.add(List.of(new Equation<>(solution.left(), substitute(solution.right(), renamed))));
                }
                return result;
            } catch (RuntimeException e) {
                unsolvable = e;
            }
        }
        if (unsolvable != null) {
            throw unsolvable;
        }
        // it can have any value
        return List.of(List.of());
    }

    private static <F extends AlgebraicElement<F>> List<List<Equation<F>>> bySubstitution(List<Equation<F>> equations, List<String> variables, AlgebraicStructure<F> structure, int depth, List<String> integers) {
        Map<Expression<F>, Variable<F>> kernels = new LinkedHashMap<>();
        Map<Expression<F>, Variable<F>> constants = new LinkedHashMap<>();
        List<Equation<F>> replaced = new ArrayList<>();
        for (Equation<F> e : equations) {
            Expression<F> difference = Simplifier.simplify(new BinaryOperation<>(SUBTRACTION, e.left(), e.right()), structure);
            replaced.add(new Equation<>(kernelsReplaced(difference, variables, kernels, constants, structure), Simplifier.zero(structure)));
        }
        List<String> unknowns = new ArrayList<>(variables);
        kernels.values().forEach(k -> unknowns.add(k.getName()));
        Set<String> parameters = new HashSet<>();
        constants.values().forEach(c -> parameters.add(c.getName()));
        SystemSolutions<F> polynomial = solve(replaced, unknowns, structure);
        Map<String, Expression<F>> back = new LinkedHashMap<>();
        kernels.forEach((kernel, unknown) -> back.put(unknown.getName(), kernel));
        constants.forEach((constant, unknown) -> back.put(unknown.getName(), constant));
        List<List<Equation<F>>> result = new ArrayList<>();
        for (List<Equation<F>> solution : polynomial.solutions()) {
            if (solution.stream().anyMatch(e -> e.left() instanceof Variable<F> v && parameters.contains(v.getName()))) {
                // a case for values of the constants, which have theirs
                continue;
            }
            Map<String, Expression<F>> assigned = new LinkedHashMap<>();
            List<Equation<F>> rest = new ArrayList<>();
            for (Equation<F> e : solution) {
                Expression<F> value = substitute(e.right(), back);
                if (e.left() instanceof Variable<F> v && variables.contains(v.getName())
                    && !Simplifier.contains(value, w -> w.getName().equals(v.getName()))) {
                    assigned.put(v.getName(), value);
                } else if (e.left() instanceof Variable<F> v && variables.contains(v.getName())) {
                    // like x = 4 - |x|: an equation of it
                    rest.add(new Equation<>(e.left(), value));
                } else if (e.left() instanceof Variable<F> v && back.containsKey(v.getName())) {
                    rest.add(inverted(back.get(v.getName()), value, variables, structure, integers));
                } else {
                    // a polynomial that could not be solved exactly
                    rest.add(new Equation<>(substitute(e.left(), back), substitute(e.right(), back)));
                }
            }
            // the variables that have a value, in the others, and in the rest
            rest.addAll(equations);
            for (Map.Entry<String, Expression<F>> a : assigned.entrySet()) {
                for (int i = 0; i < rest.size(); i++) {
                    Equation<F> e = rest.get(i);
                    rest.set(i, new Equation<>(Simplifier.substitute(e.left(), a.getKey(), a.getValue()), Simplifier.substitute(e.right(), a.getKey(), a.getValue())));
                }
                assigned.replaceAll((k, v) -> Simplifier.substitute(v, a.getKey(), a.getValue()));
            }
            List<String> remaining = variables.stream().filter(v -> !assigned.containsKey(v)).toList();
            // without the periods of the integers, which the values of the variables may have brought in: exp(2 π i n - y)
            // is exp(-y)
            List<Equation<F>> remainingEquations = rest.stream()
                .map(e -> new Equation<>(Simplifier.simplify(periodsRemoved(e.left(), integers, structure), structure),
                    Simplifier.simplify(periodsRemoved(e.right(), integers, structure), structure)))
                .filter(e -> !vanishesIdentically(e, structure))
                .toList();
            List<List<Equation<F>>> further;
            if (remainingEquations.isEmpty() || remaining.isEmpty()) {
                further = List.of(List.of());
            } else if (remaining.size() == variables.size() && remainingEquations.stream().allMatch(e -> equations.stream().anyMatch(o -> same(o, e, structure)))) {
                throw new UnsupportedOperationException("Can't solve " + equations + " exactly");
            } else {
                further = transcendental(remainingEquations, remaining, structure, depth + 1, integers);
            }
            for (List<Equation<F>> f : further) {
                Map<String, Expression<F>> values = new LinkedHashMap<>();
                for (Equation<F> e : f) {
                    if (e.left() instanceof Variable<F> v) {
                        values.put(v.getName(), e.right());
                    }
                }
                List<Equation<F>> complete = new ArrayList<>();
                for (String v : variables) {
                    Variable<F> x = new Variable<>(v, () -> {
                        throw new IllegalStateException("No value for " + v);
                    });
                    if (values.containsKey(v)) {
                        complete.add(new Equation<>(x, values.get(v)));
                    } else if (assigned.containsKey(v)) {
                        complete.add(new Equation<>(x, Simplifier.simplify(substitute(assigned.get(v), values), structure)));
                    }
                }
                result.add(complete);
            }
        }
        return result;
    }

    /**
     * If one of the equations has only one of the variables, and isn't a polynomial, like {@code sin(x) = 1 / 2} of
     * {@code sin(x) = 1 / 2} and {@code y = 2 x}: the solutions of it, each substituted in the other equations, which are
     * solved for the other variables. Empty if there is no such equation, or it can't be solved.
     */
    private static <F extends AlgebraicElement<F>> Optional<List<List<Equation<F>>>> oneVariableFirst(List<Equation<F>> equations, List<String> variables,
                                                                                                    AlgebraicStructure<F> structure, int depth, List<String> integers) {
        for (Equation<F> equation : equations) {
            Set<String> names = new HashSet<>();
            variables(equation.left(), structure, names);
            variables(equation.right(), structure, names);
            List<String> in = variables.stream().filter(names::contains).toList();
            if (in.size() != 1 || !(hasKernel(equation.left(), in, structure) || hasKernel(equation.right(), in, structure))) {
                continue;
            }
            String variable = in.get(0);
            List<List<Equation<F>>> first;
            try {
                first = inOneVariable(List.of(equation), variable, structure, integers);
            } catch (RuntimeException e) {
                continue;
            }
            List<String> others = variables.stream().filter(v -> !v.equals(variable)).toList();
            List<List<Equation<F>>> result = new ArrayList<>();
            // the integers of the others are the same names for each solution of this one, as they are independent
            List<String> before = List.copyOf(integers);
            Set<String> added = new LinkedHashSet<>();
            for (List<Equation<F>> solution : first) {
                if (solution.isEmpty()) {
                    // any value
                    return Optional.empty();
                }
                Expression<F> value = solution.get(0).right();
                List<Equation<F>> rest = equations.stream()
                    .filter(e -> e != equation)
                    .map(e -> new Equation<>(Simplifier.simplify(Simplifier.substitute(e.left(), variable, value), structure),
                        Simplifier.simplify(Simplifier.substitute(e.right(), variable, value), structure)))
                    .filter(e -> !vanishesIdentically(e, structure))
                    .toList();
                List<List<Equation<F>>> further = rest.isEmpty() ? List.of(List.of()) : othersSolved(rest, others, structure, depth, integers);
                integers.stream().filter(n -> !before.contains(n)).forEach(added::add);
                integers.retainAll(before);
                for (List<Equation<F>> f : further) {
                    List<Equation<F>> complete = new ArrayList<>();
                    for (String v : variables) {
                        if (v.equals(variable)) {
                            complete.add(solution.get(0));
                        } else {
                            f.stream().filter(e -> e.left() instanceof Variable<F> w && w.getName().equals(v)).findFirst().ifPresent(complete::add);
                        }
                    }
                    result.add(complete);
                }
            }
            added.stream().filter(n -> !integers.contains(n)).forEach(integers::add);
            return Optional.of(result);
        }
        return Optional.empty();
    }

    /**
     * The solutions of equations in the variables, which may be polynomials.
     */
    private static <F extends AlgebraicElement<F>> List<List<Equation<F>>> othersSolved(List<Equation<F>> equations, List<String> variables,
                                                                                      AlgebraicStructure<F> structure, int depth, List<String> integers) {
        if (equations.stream().anyMatch(e -> hasKernel(e.left(), variables, structure) || hasKernel(e.right(), variables, structure))) {
            return transcendental(equations, variables, structure, depth + 1, integers);
        }
        if (variables.size() == 1) {
            return inOneVariable(equations, variables.get(0), structure, integers);
        }
        return solve(equations, variables, structure).solutions();
    }

    private static <F extends AlgebraicElement<F>> boolean same(Equation<F> a, Equation<F> b, AlgebraicStructure<F> structure) {
        return identicallyZero(new BinaryOperation<>(SUBTRACTION,
            new BinaryOperation<>(SUBTRACTION, a.left(), a.right()), new BinaryOperation<>(SUBTRACTION, b.left(), b.right())), structure);
    }

    /**
     * {@code f(u) = value}, with the inverse of {@code f} if the value is a number: {@code u = ln(c)} for {@code exp(u)},
     * {@code u = exp(c)} for {@code ln(u)}, {@code u = ln(c) / ln(a)} for {@code aᵘ}, and {@code u² = c²} for {@code |u|}.
     * Of complex numbers, {@code ln(c)} is {@code ln(c) + 2 π i n}, with a new integer {@code n}, which is added to the
     * integers.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_logarithm">Wikipedia: Complex logarithm</a>
     */
    private static <F extends AlgebraicElement<F>> Equation<F> inverted(Expression<F> kernel, Expression<F> value, List<String> variables, AlgebraicStructure<F> structure, List<String> integers) {
        if (Simplifier.contains(value, v -> variables.contains(v.getName()))) {
            return new Equation<>(kernel, value);
        }
        Set<String> names = new HashSet<>(variables);
        variables(kernel, structure, names);
        variables(value, structure, names);
        Supplier<Expression<F>> logarithm = () -> {
            Expression<F> ln = new UnaryOperation<>(LN, value);
            Optional<Expression<F>> period = period(structure, () -> newInteger(integers, names));
            return period.<Expression<F>>map(p -> new BinaryOperation<>(ADDITION, ln, p)).orElse(ln);
        };
        if (kernel instanceof UnaryOperation<F> unary && unary.getOperator() == EXP) {
            return new Equation<>(unary.getOperand(), logarithm.get());
        }
        if (kernel instanceof UnaryOperation<F> unary && unary.getOperator() == LN) {
            return new Equation<>(unary.getOperand(), new UnaryOperation<>(EXP, value));
        }
        if (kernel instanceof BinaryOperation<F> power && (power instanceof IntPowerOperation<F> || power.getOperator() == POWER)) {
            return new Equation<>(power.getRight(), new BinaryOperation<>(DIVISION, logarithm.get(), new UnaryOperation<>(LN, power.getLeft())));
        }
        if (kernel instanceof FunctionApplication<F> application && application.getFunction() == BasicFunction.ABS) {
            Expression<F> two = new Value<>(Simplifier.integer(2, structure));
            return new Equation<>(new IntPowerOperation<>(application.getArgument(), two), new IntPowerOperation<>(value, two));
        }
        return new Equation<>(kernel, value);
    }

    /**
     * The expression with its functions of the variables that are {@link #isKernel kernels} replaced by unknowns of
     * their own, and the parts without the variables that are not polynomials with rational coefficients, like
     * {@code ln(6)}, by parameters. Their names, {@code #k1}, {@code #c1}, ..., can't be parsed.
     */
    private static <F extends AlgebraicElement<F>> Expression<F> kernelsReplaced(Expression<F> expression, List<String> variables,
                                                                                   Map<Expression<F>, Variable<F>> kernels, Map<Expression<F>, Variable<F>> constants,
                                                                                   AlgebraicStructure<F> structure) {
        if (isKernel(expression, variables, structure)) {
            return kernels.computeIfAbsent(Simplifier.simplify(expression, structure), k -> unknown("#k" + (kernels.size() + 1)));
        }
        if (!Simplifier.contains(expression, v -> variables.contains(v.getName()))) {
            if (Simplifier.multivariate(expression, List.of(), structure).isPresent()) {
                return expression;
            }
            return constants.computeIfAbsent(Simplifier.simplify(expression, structure), k -> unknown("#c" + (constants.size() + 1)));
        }
        if (expression instanceof IntPowerOperation<F> power) {
            return new IntPowerOperation<>(kernelsReplaced(power.getLeft(), variables, kernels, constants, structure), power.getRight(), power.getMaxExponent());
        }
        if (expression instanceof BinaryOperation<F> binary) {
            return new BinaryOperation<>(binary.getOperator(), kernelsReplaced(binary.getLeft(), variables, kernels, constants, structure),
                kernelsReplaced(binary.getRight(), variables, kernels, constants, structure));
        }
        if (expression instanceof UnaryOperation<F> unary) {
            return new UnaryOperation<>(unary.getOperator(), kernelsReplaced(unary.getOperand(), variables, kernels, constants, structure));
        }
        if (expression instanceof FunctionApplication<F> application) {
            return new FunctionApplication<>(application.getFunction(), kernelsReplaced(application.getArgument(), variables, kernels, constants, structure));
        }
        return expression;
    }

    /**
     * Of complex numbers, {@code 2 π i n}, the period of the exponential function, with {@code n} the integer that is
     * supplied; empty of other numbers.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponential_function#Complex_plane">Wikipedia: Exponential function, complex plane</a>
     */
    @SuppressWarnings("unchecked")
    private static <F extends AlgebraicElement<F>> Optional<Expression<F>> period(AlgebraicStructure<F> structure, Supplier<Expression<F>> integer) {
        if (structure instanceof ScalarField<?, ?> || !(structure instanceof AbstractComplexNumbers<?, ?, ?, ?> complexNumbers)) {
            return Optional.empty();
        }
        Optional<F> pi = structure.getConstant("pi");
        if (pi.isEmpty()) {
            return Optional.empty();
        }
        Expression<F> twoPiI = new BinaryOperation<>(MULTIPLICATION, new Value<>(Simplifier.integer(2, structure)),
            new BinaryOperation<>(MULTIPLICATION, new Variable<>("pi", pi::get), new Value<>((F) complexNumbers.i())));
        return Optional.of(new BinaryOperation<>(MULTIPLICATION, twoPiI, integer.get()));
    }

    /**
     * An integer with a name that is not one of the integers yet, nor one of the names, which is added to the integers.
     */
    private static <F extends AlgebraicElement<F>> Expression<F> newInteger(List<String> integers, Set<String> names) {
        String name = INTEGERS.stream()
            .filter(n -> !integers.contains(n) && !names.contains(n))
            .findFirst()
            .orElseGet(() -> {
                for (int i = 1; ; i++) {
                    if (!integers.contains("n" + i) && !names.contains("n" + i)) {
                        return "n" + i;
                    }
                }
            });
        integers.add(name);
        return new Variable<>(name, () -> {
            throw new IllegalStateException(name + " is any integer");
        });
    }

    private static <F extends AlgebraicElement<F>> Variable<F> unknown(String name) {
        return new Variable<>(name, () -> {
            throw new IllegalStateException("No value for " + name);
        });
    }

    /**
     * The largest number of variables of which every order is tried, see {@link #eliminationOrder}. Our choice: each
     * order has its own Gröbner basis to calculate.
     */
    private static final int MAX_ORDERED_VARIABLES = 4;

    /**
     * The order of the names in which the system is solved, as a permutation of them: the variables in the order of
     * which the {@link Groebner Gröbner basis} is the simplest, with the smallest sum of the total degrees of its
     * polynomials, then with the fewest terms; of those equally simple the first. The values of the variables are then
     * found from the last in it to the first, and a simple basis gives simple solutions, fast: so {@code x² + y² = 1}
     * and {@code x³ = y} are solved for {@code x} first, of which {@code x⁶ + x² - 1 = 0}, and then {@code y = x³}, and
     * not for {@code y} first, as then {@code x} is a polynomial of degree 5 in {@code y}. The square roots stay first,
     * and the parameters last. Which order is simplest is our choice.
     *
     * @param first the index of the first variable
     * @param count how many variables there are
     * @param size how many names there are
     * @see <a href="https://en.wikipedia.org/wiki/Gr%C3%B6bner_basis#Elimination">Wikipedia: Gröbner basis, Elimination</a>
     */
    private static int[] eliminationOrder(List<MultivariatePolynomial> polynomials, int first, int count, int size) {
        int[] identity = new int[size];
        for (int i = 0; i < size; i++) {
            identity[i] = i;
        }
        if (count < 2 || count > MAX_ORDERED_VARIABLES) {
            return identity;
        }
        int[] best = identity;
        long[] bestScore = null;
        for (int[] order : permutations(identity, first, first + count)) {
            List<MultivariatePolynomial> basis;
            try {
                basis = Groebner.basis(polynomials.stream().map(p -> p.permuted(order)).toList(), size);
            } catch (UnsupportedOperationException tooLong) {
                continue;
            }
            long[] score = {
                basis.stream().mapToLong(MultivariatePolynomial::totalDegree).sum(),
                basis.stream().mapToLong(p -> p.terms().size()).sum()
            };
            if (bestScore == null || Arrays.compare(score, bestScore) < 0) {
                best = order;
                bestScore = score;
            }
        }
        return best;
    }

    /**
     * The permutations of the array that differ only at the indices from {@code from} to {@code to}, the array itself
     * first.
     */
    private static List<int[]> permutations(int[] array, int from, int to) {
        if (to - from <= 1) {
            return List.of(array.clone());
        }
        List<int[]> result = new ArrayList<>();
        for (int i = from; i < to; i++) {
            int[] swapped = array.clone();
            int t = swapped[from];
            swapped[from] = swapped[i];
            swapped[i] = t;
            // the rest in its order, so that the array itself is first
            Arrays.sort(swapped, from + 1, to);
            result.addAll(permutations(swapped, from + 1, to));
        }
        return result;
    }

    /**
     * The expression with its square roots of expressions with the names replaced by unknowns of their own, the same for
     * the same root, like {@code √1 - 3} for {@code √(x + y) - 3}. They are called {@code √1}, {@code √2}, ..., which
     * are no names that can be parsed.
     */
    private static <F extends AlgebraicElement<F>> Expression<F> rootsReplaced(Expression<F> expression, List<String> names, Map<Expression<F>, Variable<F>> roots, AlgebraicStructure<F> structure) {
        if (expression instanceof UnaryOperation<F> unary) {
            Expression<F> operand = rootsReplaced(unary.getOperand(), names, roots, structure);
            if (unary.getOperator() == SQRT && Simplifier.contains(operand, v -> names.contains(v.getName()) || v.getName().startsWith("√"))) {
                Expression<F> key = Simplifier.simplify(operand, structure);
                return roots.computeIfAbsent(key, k -> {
                    String name = "√" + (roots.size() + 1);
                    return new Variable<>(name, () -> {
                        throw new IllegalStateException("No value for " + name);
                    });
                });
            }
            return new UnaryOperation<>(unary.getOperator(), operand);
        }
        if (expression instanceof IntPowerOperation<F> power) {
            return new IntPowerOperation<>(rootsReplaced(power.getLeft(), names, roots, structure), power.getRight(), power.getMaxExponent());
        }
        if (expression instanceof BinaryOperation<F> binary) {
            if (binary.getOperator() == POWER && Simplifier.contains(binary.getLeft(), v -> names.contains(v.getName()))) {
                // u^(1/2) is √u
                try {
                    if (Simplifier.isZero(Simplifier.simplify(new BinaryOperation<>(SUBTRACTION, binary.getRight(),
                        new BinaryOperation<>(DIVISION, new Value<>(Simplifier.integer(1, structure)), new Value<>(Simplifier.integer(2, structure)))), structure).eval(), structure)) {
                        return rootsReplaced(new UnaryOperation<>(SQRT, binary.getLeft()), names, roots, structure);
                    }
                } catch (RuntimeException e) {
                    // not a number
                }
            }
            return new BinaryOperation<>(binary.getOperator(), rootsReplaced(binary.getLeft(), names, roots, structure), rootsReplaced(binary.getRight(), names, roots, structure));
        }
        if (expression instanceof FunctionApplication<F> application) {
            return new FunctionApplication<>(application.getFunction(), rootsReplaced(application.getArgument(), names, roots, structure));
        }
        return expression;
    }

    /**
     * A case of a system: the values of its variables, and for those of which the polynomial could not be solved
     * exactly that polynomial, which is zero, and of which the other variables may be expressions.
     */
    private record Case<F extends AlgebraicElement<F>>(Map<String, Expression<F>> values, Map<String, Expression<F>> unsolved) {

        Case<F> with(String variable, Expression<F> value) {
            Map<String, Expression<F>> result = new LinkedHashMap<>(values);
            result.put(variable, value);
            return new Case<>(result, unsolved);
        }

        Case<F> unsolved(String variable, Expression<F> polynomial) {
            Map<String, Expression<F>> result = new LinkedHashMap<>(unsolved);
            result.put(variable, polynomial);
            return new Case<>(values, result);
        }
    }

    /**
     * Whether the solution is a special case of the other: if every name that has a value in the other has one in the
     * solution, the same as that of the other with the values of the solution filled in, of which no denominator is then
     * zero. So {@code {x = 0, z = 0}} is one of {@code {z = 0}}, and {@code {x = -d / (b c), y = 1 / b, a = 0}} one of
     * {@code {x = d / (a d - b c), y = -c / (a d - b c)}}, but {@code {x = 1 / c, a = 0, b = 0}} not, as then
     * {@code a d - b c} is zero. Not if one has an equation that was not solved.
     */
    private static <F extends AlgebraicElement<F>> boolean specialCase(List<Equation<F>> solution, List<Equation<F>> other, AlgebraicStructure<F> structure) {
        Map<String, Expression<F>> values = new LinkedHashMap<>();
        for (Equation<F> e : solution) {
            if (!(e.left() instanceof Variable<F> variable)) {
                return false;
            }
            values.put(variable.getName(), e.right());
        }
        for (Equation<F> e : other) {
            if (!(e.left() instanceof Variable<F> variable) || !values.containsKey(variable.getName())) {
                return false;
            }
            try {
                // not, if they are numbers that are not close: fast, while comparing them exactly, like algebraic numbers
                // of different fields, can take long
                Expression<F> difference = new BinaryOperation<>(SUBTRACTION, values.get(variable.getName()), substitute(e.right(), values));
                if (!Simplifier.contains(difference, v -> structure.getConstant(v.getName()).isEmpty())) {
                    Optional<ComplexNumber> approximation = Simplifier.approximation(difference);
                    if (approximation.isPresent()
                        && Math.hypot(approximation.get().getReal().doubleValue(), approximation.get().getImaginary().doubleValue()) > 1e-6) {
                        return false;
                    }
                }
                Expression<F> together = Simplifier.together(e.right(), structure);
                if (together instanceof BinaryOperation<F> fraction && fraction.getOperator() == DIVISION
                    && identicallyZero(substitute(fraction.getRight(), values), structure)) {
                    return false;
                }
                if (!identicallyZero(new BinaryOperation<>(SUBTRACTION, values.get(variable.getName()), substitute(e.right(), values)), structure)) {
                    return false;
                }
            } catch (RuntimeException ex) {
                return false;
            }
        }
        return true;
    }

    /**
     * The largest number of times that a system is split into cases by the factors of its polynomials. Our choice, as
     * each case has its own Gröbner basis to calculate.
     */
    private static final int MAX_SPLITS = 8;

    /**
     * The values of the variables, and of the parameters, for which the polynomials are zero, found from their
     * {@link Groebner Gröbner basis}, see {@link #solve(List, List, AlgebraicStructure)}. If one of its polynomials has
     * more than one factor, or a repeated one, like {@code x y} of {@code x y = 0}, the system is split into the cases
     * of its factors: the basis with {@code x}, and the basis with {@code y}, of which the solutions are together those
     * of the system. Then each case has its own variables that can have any value ({@code y} if {@code x = 0}, {@code x}
     * if {@code y = 0}). Likewise, if the highest coefficient of one, as a polynomial in the variable it starts with, is
     * a polynomial in the parameters, by which its solutions are divided, like {@code a + 1} of {@code (a + 1) y - 1},
     * the system is also solved with each of its factors: the case {@code a = -1}, in which the parameters have values.
     * Also if it starts with a parameter, like {@code q} of {@code q a - c p}, which gives {@code a = c p / q}.
     * The factor is not in the ideal of the basis already (else the polynomial would not be in a reduced basis), so that
     * each case has a larger one, and it ends. Which cases are made is our choice: a simple form of what is done for
     * comprehensive Gröbner bases, which may not find all the values of the parameters for which the solutions differ.
     *
     * @param variables how many of the names are variables; the others are parameters
     * @see <a href="https://en.wikipedia.org/wiki/Primary_decomposition">Wikipedia: Primary decomposition</a>
     */
    private static <F extends AlgebraicElement<F>> List<Case<F>> components(List<MultivariatePolynomial> polynomials, int variables, List<String> names, List<Variable<F>> unknowns, AlgebraicStructure<F> structure, int splits) {
        List<MultivariatePolynomial> basis = Groebner.basis(polynomials, names.size());
        if (basis.stream().anyMatch(p -> Groebner.leadingVariable(p) < 0)) {
            // 1: no solutions
            return List.of();
        }
        if (splits < MAX_SPLITS) {
            for (MultivariatePolynomial p : basis) {
                Map<MultivariatePolynomial, Integer> factors = MultivariatePolynomial.factor(p).factors();
                if (factors.size() > 1 || factors.values().stream().anyMatch(e -> e > 1)) {
                    List<Case<F>> result = new ArrayList<>();
                    for (MultivariatePolynomial factor : factors.keySet()) {
                        List<MultivariatePolynomial> with = new ArrayList<>(basis);
                        with.add(factor);
                        result.addAll(components(with, variables, names, unknowns, structure, splits + 1));
                    }
                    return result;
                }
            }
        }
        List<Case<F>> result = new ArrayList<>(backSubstituted(basis, names, unknowns, structure));
        if (splits < MAX_SPLITS) {
            // the cases in which a highest coefficient, in the parameters, is zero
            Set<MultivariatePolynomial> conditions = new LinkedHashSet<>();
            for (MultivariatePolynomial p : basis) {
                // also of those that start with a parameter, like q of q a - c p
                int v = Groebner.leadingVariable(p);
                List<MultivariatePolynomial> coefficients = p.coefficients(v);
                MultivariatePolynomial highest = coefficients.get(coefficients.size() - 1);
                if (!highest.isConstant() && Groebner.leadingVariable(highest) >= variables) {
                    conditions.addAll(MultivariatePolynomial.factor(highest).factors().keySet());
                }
            }
            for (MultivariatePolynomial condition : conditions) {
                List<MultivariatePolynomial> with = new ArrayList<>(basis);
                with.add(condition);
                result.addAll(components(with, variables, names, unknowns, structure, splits + 1));
            }
        }
        return result;
    }

    /**
     * The values of the variables for which the polynomials of the Gröbner basis are zero: from the last variable to
     * the first. Parameters are variables here too, which the basis may have values for, in a case, and else can have
     * any value.
     */
    private static <F extends AlgebraicElement<F>> List<Case<F>> backSubstituted(List<MultivariatePolynomial> basis, List<String> variables, List<Variable<F>> unknowns, AlgebraicStructure<F> structure) {
        List<Case<F>> partial = new ArrayList<>();
        partial.add(new Case<>(new LinkedHashMap<>(), new LinkedHashMap<>()));
        for (int v = variables.size() - 1; v >= 0; v--) {
            int k = v;
            List<MultivariatePolynomial> starting = basis.stream().filter(p -> Groebner.leadingVariable(p) == k).toList();
            if (starting.isEmpty()) {
                // it can have any value
                continue;
            }
            List<Case<F>> next = new ArrayList<>();
            for (Case<F> c : partial) {
                List<Expression<F>> substituted = new ArrayList<>();
                for (MultivariatePolynomial p : starting) {
                    Expression<F> q = Simplifier.simplify(substitute(Simplifier.primitiveExpression(p, unknowns, structure), c.values()), structure);
                    // those that are zero for these values say nothing about it
                    if (!(q instanceof Value<F> value && Simplifier.isZero(value.getValue(), structure))) {
                        substituted.add(q);
                    }
                }
                if (substituted.isEmpty()) {
                    // for these values it can have any value
                    next.add(c);
                    continue;
                }
                // the one of the lowest degree in it is solved, the others checked
                Expression<F> first = substituted.get(substituted.size() - 1);
                List<Expression<F>> zeros;
                try {
                    zeros = Simplifier.zeros(first, variables.get(v), structure);
                } catch (UnsupportedOperationException notExactly) {
                    // like x⁵ - x - 1: this case has it as an equation, and the others may be expressions of it
                    next.add(c.unsolved(variables.get(v), first));
                    continue;
                }
                for (Expression<F> zero : zeros) {
                    if (substituted.stream().allMatch(q -> vanishes(substitute(q, Map.of(variables.get(k), zero)), structure))) {
                        next.add(c.with(variables.get(v), zero));
                    }
                }
            }
            partial = next;
        }
        return partial;
    }

    private static <F extends AlgebraicElement<F>> Expression<F> substitute(Expression<F> expression, Map<String, Expression<F>> values) {
        Expression<F> result = expression;
        for (Map.Entry<String, Expression<F>> value : values.entrySet()) {
            result = Simplifier.substitute(result, value.getKey(), value.getValue());
        }
        return result;
    }

    /**
     * Whether the expression is zero, also if it has variables, for all their values: if the numerator of it as one
     * fraction is zero, or, if it is a number that is not exact, close to it.
     */
    private static <F extends AlgebraicElement<F>> boolean identicallyZero(Expression<F> expression, AlgebraicStructure<F> structure) {
        try {
            Expression<F> together = Simplifier.simplify(Simplifier.together(expression, structure), structure);
            Expression<F> numerator = together instanceof BinaryOperation<F> fraction && fraction.getOperator() == DIVISION ? fraction.getLeft() : together;
            if (numerator instanceof Value<F> value) {
                return Simplifier.isZero(value.getValue(), structure) || vanishes(numerator, structure);
            }
            return !Simplifier.contains(numerator, v -> true) && vanishes(numerator, structure);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Whether the expression is zero: exactly, or, if it is a number that is not exact, close to it, or, if it has
     * other variables, generically, or, if it is not exact, like a complex number of doubles, zero within its
     * uncertainty. Not if it has no value, like when a denominator is zero. If it can't be calculated
     * exactly, like a cube root of a complex algebraic number that can't be written with roots, it is if its
     * approximation is close to zero.
     */
    private static <F extends AlgebraicElement<F>> boolean vanishes(Expression<F> expression, AlgebraicStructure<F> structure) {
        Expression<F> simplified;
        try {
            simplified = Simplifier.simplify(expression, structure);
        } catch (ArithmeticException e) {
            return false;
        }
        if (Simplifier.contains(simplified, v -> true)) {
            // with other variables: generically
            return true;
        }
        // not zero, if its approximation is not: that is fast, while calculating it exactly, like a square root of a
        // complex number, can take long
        Optional<ComplexNumber> approximation = Simplifier.approximation(simplified);
        if (approximation.isPresent() && Math.hypot(approximation.get().getReal().doubleValue(), approximation.get().getImaginary().doubleValue()) > 1e-6) {
            return false;
        }
        try {
            F value = simplified.eval();
            if (value instanceof Scalar<?> scalar) {
                return Math.abs(scalar.doubleValue()) < 1e-9;
            }
            if (value instanceof Uncertain uncertain && !uncertain.isExact() && value instanceof AdditiveMonoidElement<?> element) {
                // like a complex number of doubles: zero within its uncertainty
                return element.isZero();
            }
            return Simplifier.isZero(value, structure);
        } catch (NoSuchOperatorException notExactly) {
            return approximation.isPresent();
        } catch (ArithmeticException e) {
            return false;
        } catch (RuntimeException noValue) {
            return true;
        }
    }

    /**
     * Solutions by the values of their variables, as far as they are numbers, in their order: real numbers by their
     * values, complex ones by their real, then by their imaginary parts.
     */
    private static <F extends AlgebraicElement<F>> int compare(List<Equation<F>> a, List<Equation<F>> b) {
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            double[] x = doubleValues(a.get(i).right());
            double[] y = doubleValues(b.get(i).right());
            int compared = Double.compare(x[0], y[0]);
            if (compared == 0) {
                compared = Double.compare(x[1], y[1]);
            }
            if (compared != 0) {
                return compared;
            }
        }
        return 0;
    }

    private static <F extends AlgebraicElement<F>> double[] doubleValues(Expression<F> expression) {
        // approximately, as calculating it exactly, like a square root of a complex number, can take long
        Optional<ComplexNumber> approximation = Simplifier.approximation(expression);
        if (approximation.isPresent()) {
            return new double[] {approximation.get().getReal().doubleValue(), approximation.get().getImaginary().doubleValue()};
        }
        try {
            F value = expression.eval();
            if (value instanceof AbstractComplexNumber<?, ?, ?, ?> c) {
                return new double[] {c.getReal().doubleValue(), c.getImaginary().doubleValue()};
            }
            return new double[] {value instanceof Scalar<?> scalar ? scalar.doubleValue() : 0, 0};
        } catch (RuntimeException e) {
            return new double[] {0, 0};
        }
    }

    private final AlgebraicStructure<E> structure;
    private final Simplifier<E> simplifier;
    private final String variable;
    private final Set<String> names;
    private final List<String> integers = new ArrayList<>();

    private Solver(AlgebraicStructure<E> structure, String variable, Set<String> names) {
        this.structure = structure;
        this.simplifier = new Simplifier<>(structure);
        this.variable = variable;
        this.names = names;
    }

    /**
     * The solutions of the equation for its one variable, see {@link #solve(Equation, String, AlgebraicStructure)}.
     *
     * @throws IllegalArgumentException if it has no variable, or more than one
     */
    public static <F extends AlgebraicElement<F>> Solutions<F> solve(Equation<F> equation, AlgebraicStructure<F> structure) {
        SortedSet<String> variables = new TreeSet<>();
        variables(equation.left(), structure, variables);
        variables(equation.right(), structure, variables);
        if (variables.size() != 1) {
            throw new IllegalArgumentException("Which variable? " + (variables.isEmpty() ? "There is none" : "There are " + variables) + " in " + equation);
        }
        return solve(equation, variables.first(), structure);
    }

    /**
     * The solutions of the equation for a variable, as equations of it and its values, like {@code x = √5}, each
     * once, from small to large, if they are real numbers.
     *
     * @throws UnsupportedOperationException if they can't be calculated exactly, like those of {@code x^5 = x + 1}, or
     * those of {@code x^5 = x + a}, or those of {@code sin(x) = x}
     */
    public static <F extends AlgebraicElement<F>> Solutions<F> solve(Equation<F> equation, String variable, AlgebraicStructure<F> structure) {
        Set<String> names = new HashSet<>();
        variables(equation.left(), structure, names);
        variables(equation.right(), structure, names);
        if (structure instanceof ScalarField<?, ?> && (logarithmOfNonPositive(equation.left(), structure) || logarithmOfNonPositive(equation.right(), structure))) {
            // like ln(-2 √(1 / y)), which no real number has
            return new Solutions<>(List.of(), List.of());
        }
        Solver<F> solver = new Solver<>(structure, variable, names);
        List<Expression<F>> zeros = new ArrayList<>();
        for (Expression<F> found : solver.solve(equation.left(), equation.right())) {
            // like the systems: ln(25) ln(5) is 2 ln(5)², which may be added to other terms with ln(5)²
            Expression<F> zero = solver.periodLast(Simplifier.withSmallestBases(found, structure));
            if (!zeros.contains(zero) && defined(equation, variable, zero, structure) && satisfies(equation, variable, zero)) {
                zeros.add(zero);
            }
        }
        sort(zeros);
        Variable<F> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        List<Equation<F>> result = new ArrayList<>();
        for (Expression<F> zero : zeros) {
            result.add(new Equation<>(x, zero));
        }
        // only the integers that are in the solutions, not those of ways of solving that didn't work
        List<String> integers = solver.integers.stream()
            .filter(n -> zeros.stream().anyMatch(zero -> Simplifier.contains(zero, v -> v.getName().equals(n))))
            .toList();
        return new Solutions<>(List.copyOf(result), integers);
    }

    /**
     * The solution of a system with fewer integers where they are not needed: if an integer {@code n} is in one equation
     * only, as {@code a n}, then another integer {@code k} in it as {@code b k}, with {@code b / a} an integer, is not
     * needed there, as {@code n + (b / a) k} is any integer too: {@code x = 2 π i n - 2 π i k + ln(2)} and
     * {@code y = ln(3) + 2 π i k} is {@code x = 2 π i n + ln(2)} and {@code y = ln(3) + 2 π i k}.
     */
    private static <F extends AlgebraicElement<F>> List<Equation<F>> integersMerged(List<Equation<F>> solution, List<String> integers, AlgebraicStructure<F> structure) {
        List<Equation<F>> result = new ArrayList<>(solution);
        Simplifier<F> simplifier = new Simplifier<>(structure);
        for (String n : integers) {
            List<Integer> in = new ArrayList<>();
            for (int i = 0; i < result.size(); i++) {
                if (Simplifier.contains(result.get(i).right(), v -> v.getName().equals(n))) {
                    in.add(i);
                }
            }
            if (in.size() != 1) {
                continue;
            }
            int i = in.get(0);
            Expression<F> value = result.get(i).right();
            Expression<F> a = Simplifier.simplify(Differentiator.derivative(value, n, structure), structure);
            if ((a instanceof Value<F> zero && simplifier.rational(zero.getValue()).filter(RationalNumber::isZero).isPresent()) || hasInteger(a, integers)) {
                continue;
            }
            for (String k : integers) {
                if (k.equals(n) || !Simplifier.contains(value, v -> v.getName().equals(k))) {
                    continue;
                }
                Expression<F> b = Simplifier.simplify(Differentiator.derivative(value, k, structure), structure);
                if (hasInteger(b, integers)) {
                    continue;
                }
                Expression<F> ratio = Simplifier.simplify(new BinaryOperation<>(DIVISION, b, a), structure);
                if (ratio instanceof Value<F> number && simplifier.rational(number.getValue()).filter(RationalNumber::isInteger).isPresent()) {
                    Variable<F> integer = new Variable<>(k, () -> {
                        throw new IllegalStateException("No value for " + k);
                    });
                    value = Simplifier.simplify(new BinaryOperation<>(SUBTRACTION, value, new BinaryOperation<>(MULTIPLICATION, b, integer)), structure);
                }
            }
            if (!value.equals(result.get(i).right())) {
                result.set(i, new Equation<>(result.get(i).left(), value));
            }
        }
        return result;
    }

    private static <F extends AlgebraicElement<F>> boolean hasInteger(Expression<F> expression, List<String> integers) {
        return Simplifier.contains(expression, v -> integers.contains(v.getName()));
    }

    /**
     * Whether the expression has a logarithm of something that is not positive for any value of its variables, like
     * {@code ln(-2 √(1 / y))}, so that, of real numbers, it has no value at all.
     */
    private static <F extends AlgebraicElement<F>> boolean logarithmOfNonPositive(Expression<F> expression, AlgebraicStructure<F> structure) {
        if (expression instanceof UnaryOperation<F> unary) {
            if (unary.getOperator() == LN && sign(unary.getOperand(), structure) < 0) {
                return true;
            }
            return logarithmOfNonPositive(unary.getOperand(), structure);
        }
        if (expression instanceof BinaryOperation<F> binary) {
            return logarithmOfNonPositive(binary.getLeft(), structure) || logarithmOfNonPositive(binary.getRight(), structure);
        }
        if (expression instanceof FunctionApplication<F> application) {
            return logarithmOfNonPositive(application.getArgument(), structure);
        }
        return false;
    }

    /**
     * Of real numbers, {@code 1} if the expression is not negative for any values of its variables for which it has a
     * value, {@code -1} if it is not positive, and {@code 0} if that is not known: from the signs of numbers, and of
     * square roots, exponentials, absolute values and even powers, which are not negative, and how those are combined.
     */
    private static <F extends AlgebraicElement<F>> int sign(Expression<F> expression, AlgebraicStructure<F> structure) {
        if (!Simplifier.contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            try {
                Optional<ComplexNumber> value = Simplifier.approximation(expression);
                if (value.isPresent() && Math.abs(value.get().getImaginary().doubleValue()) < 1e-12) {
                    double re = value.get().getReal().doubleValue();
                    return re > 0 ? 1 : re < 0 ? -1 : 0;
                }
            } catch (RuntimeException e) {
                // no value
            }
            return 0;
        }
        if (expression instanceof UnaryOperation<F> unary) {
            AlgebraicUnaryOperator operator = unary.getOperator();
            if (operator == SQRT || operator == EXP || operator == SQR || operator == COSH) {
                return 1;
            }
            if (operator == NEGATION) {
                return -sign(unary.getOperand(), structure);
            }
            return operator == RECIPROCAL ? sign(unary.getOperand(), structure) : 0;
        }
        if (expression instanceof FunctionApplication<F> application && application.getFunction() == BasicFunction.ABS) {
            return 1;
        }
        if (expression instanceof IntPowerOperation<F> power) {
            OptionalDouble k = Simplifier.approximation(power.getRight()).map(c -> OptionalDouble.of(c.getReal().doubleValue())).orElse(OptionalDouble.empty());
            if (k.isPresent() && k.getAsDouble() % 2 == 0) {
                return 1;
            }
            return k.isPresent() ? sign(power.getLeft(), structure) : 0;
        }
        if (expression instanceof BinaryOperation<F> binary) {
            int left = sign(binary.getLeft(), structure);
            int right = sign(binary.getRight(), structure);
            if (binary.getOperator() == MULTIPLICATION || binary.getOperator() == DIVISION) {
                return left * right;
            }
            if (binary.getOperator() == ADDITION) {
                return left == right ? left : 0;
            }
            return binary.getOperator() == SUBTRACTION && left == -right ? left : 0;
        }
        return 0;
    }

    /**
     * Whether the equation holds for this value of the variable, as far as is seen from the
     * {@link Simplifier#approximation approximations} of its sides, if they have them: not for a value that is a solution
     * only of an equation that it was rewritten into, but not of itself, like {@code x = -5} of
     * {@code ln(x) + ln(x + 3) = ln(10)}, from {@code ln(x (x + 3)) = ln(10)}, of complex numbers, of which the left side
     * is then {@code ln(10) + 2 π i}. That they differ less than {@code 10⁻⁷} of their size is our choice.
     */
    private static <F extends AlgebraicElement<F>> boolean satisfies(Equation<F> equation, String variable, Expression<F> value) {
        Optional<ComplexNumber> left;
        Optional<ComplexNumber> right;
        try {
            left = Simplifier.approximation(Simplifier.substitute(equation.left(), variable, value));
            right = Simplifier.approximation(Simplifier.substitute(equation.right(), variable, value));
        } catch (RuntimeException e) {
            return true;
        }
        if (left.isEmpty() || right.isEmpty()) {
            return true;
        }
        double[] l = {left.get().getReal().doubleValue(), left.get().getImaginary().doubleValue()};
        double[] r = {right.get().getReal().doubleValue(), right.get().getImaginary().doubleValue()};
        if (!Double.isFinite(l[0] + l[1] + r[0] + r[1])) {
            return true;
        }
        double size = Math.max(1, Math.max(Math.hypot(l[0], l[1]), Math.hypot(r[0], r[1])));
        return Math.hypot(l[0] - r[0], l[1] - r[1]) <= 1e-7 * size;
    }

    /**
     * Whether both sides of the equation have a value for this value of the variable, if it is a number: not if one of
     * them is, like {@code ln(x) ln(x - 1)} for {@code x = 1}, a product with a logarithm of zero, or, of real numbers, if
     * it is not real, like with a logarithm of a negative number. That is found from the {@link Simplifier#approximation
     * approximations}, so a value without one, like one with other variables, is.
     */
    private static <F extends AlgebraicElement<F>> boolean defined(Equation<F> equation, String variable, Expression<F> value, AlgebraicStructure<F> structure) {
        for (Expression<F> side : List.of(equation.left(), equation.right())) {
            Optional<ComplexNumber> approximation;
            Expression<F> substituted;
            try {
                substituted = Simplifier.substitute(side, variable, value);
                approximation = Simplifier.approximation(substituted);
            } catch (RuntimeException e) {
                continue;
            }
            if (approximation.isEmpty()) {
                if (!Simplifier.contains(substituted, v -> structure.getConstant(v.getName()).isEmpty())) {
                    // no approximation, maybe as it has none, like ln(0)
                    try {
                        substituted.eval();
                    } catch (MathException e) {
                        return false;
                    } catch (RuntimeException e) {
                        // can't be evaluated, like a root of a polynomial
                    }
                }
                continue;
            }
            double real = approximation.get().getReal().doubleValue();
            double imaginary = approximation.get().getImaginary().doubleValue();
            if (!Double.isFinite(real) || !Double.isFinite(imaginary)) {
                return false;
            }
            if (structure instanceof ScalarField<?, ?> && Math.abs(imaginary) > 1e-9 * Math.max(1, Math.abs(real))) {
                return false;
            }
        }
        return true;
    }

    /**
     * The values of the variable for which left is right.
     */
    private List<Expression<E>> solve(Expression<E> left, Expression<E> right) {
        try {
            return solveOtherwise(left, right);
        } catch (RuntimeException e) {
            Expression<E> difference = new BinaryOperation<>(SUBTRACTION, left, right);
            Expression<E> exponentials = hyperbolicExponentials(difference);
            if (exponentials.equals(difference) || !structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
                throw e;
            }
            // with the hyperbolic functions written with exponentials, only if it can't be solved otherwise, as that
            // gives simpler solutions, if it can
            return substitutedIn(simplified(exponentials), e).orElseThrow(() -> e);
        }
    }

    private List<Expression<E>> solveOtherwise(Expression<E> left, Expression<E> right) {
        try {
            return Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, left, right), variable, structure);
        } catch (Simplifier.NotPolynomialException notPolynomial) {
            Optional<List<Expression<E>>> substituted = substituted(new BinaryOperation<>(SUBTRACTION, left, right), notPolynomial);
            if (substituted.isPresent()) {
                return substituted.get();
            }
            Optional<List<Expression<E>>> logarithms = logarithms(left, right);
            if (logarithms.isPresent()) {
                return logarithms.get();
            }
            Optional<List<Expression<E>>> combined = combinedLogarithms(new BinaryOperation<>(SUBTRACTION, left, right));
            if (combined.isPresent()) {
                return combined.get();
            }
            Optional<List<Expression<E>>> inverse = inverseCosines(new BinaryOperation<>(SUBTRACTION, left, right));
            if (inverse.isPresent()) {
                return inverse.get();
            }
            Optional<List<Expression<E>>> branches = logarithmBranches(new BinaryOperation<>(SUBTRACTION, left, right));
            if (branches.isPresent()) {
                return branches.get();
            }
            Optional<List<Expression<E>>> ofExponentials = logarithmsOfExponentials(new BinaryOperation<>(SUBTRACTION, left, right));
            if (ofExponentials.isPresent()) {
                return ofExponentials.get();
            }
            if (structure instanceof ScalarField<?, ?>) {
                // of real numbers the logarithms written out, like ln(x) ln(x²) = 2 ln(x)²
                Expression<E> difference = new BinaryOperation<>(SUBTRACTION, left, right);
                Expression<E> expanded = expandedLogarithms(difference);
                if (!expanded.equals(difference)) {
                    try {
                        return solveOtherwise(expanded, zero());
                    } catch (RuntimeException e) {
                        // not like this
                    }
                }
            }
            Optional<List<Expression<E>>> absolute = absoluteValues(new BinaryOperation<>(SUBTRACTION, left, right));
            if (absolute.isPresent()) {
                return absolute.get();
            }
            // before squaring roots, which may be in a logarithm, like ln(2 √(1 / y)) + y = 1
            Optional<List<Expression<E>>> lambert = lambertW(new BinaryOperation<>(SUBTRACTION, left, right));
            if (lambert.isPresent()) {
                return lambert.get();
            }
            Optional<List<Expression<E>>> roots = rootsSquared(left, right);
            if (roots.isPresent()) {
                return roots.get();
            }
            try {
                return isolatedInEither(left, right, notPolynomial);
            } catch (RuntimeException e) {
                // with powers written as exponentials, only if it can't be solved otherwise, as that gives simpler
                // solutions, if it can: so that x 2^x = 8 is x exp(x ln(2)) = 8, with the Lambert W function, and
                // x^x = 4 is exp(x ln(x)) = 4
                Expression<E> l = exponentials(left, true);
                Expression<E> r = exponentials(right, true);
                if (!l.equals(left) || !r.equals(right)) {
                    try {
                        return solveOtherwise(l, r);
                    } catch (RuntimeException other) {
                        // not like this
                    }
                }
                Optional<List<Expression<E>>> other = numerator(left, right)
                    .or(() -> rootRaised(left, right))
                    .or(() -> inPowerOfVariable(left, right));
                if (other.isPresent()) {
                    return other.get();
                }
                throw e;
            }
        }
    }

    /**
     * Of a fraction, the zeros of its numerator, at which its denominator is not zero: {@code ln(x) / x = 1/5} is
     * {@code x - 5 ln(x) = 0}.
     */
    private Optional<List<Expression<E>>> numerator(Expression<E> left, Expression<E> right) {
        Equation<E> equation = new Equation<>(left, right);
        try {
            Expression<E> together = Simplifier.together(new BinaryOperation<>(SUBTRACTION, left, right), structure);
            if (!(together instanceof BinaryOperation<E> fraction) || fraction.getOperator() != DIVISION || !hasVariable(fraction.getRight())) {
                return Optional.empty();
            }
            return Optional.of(solveOtherwise(fraction.getLeft(), zero()).stream()
                .filter(solution -> !isZero(simplified(Simplifier.substitute(fraction.getRight(), variable, solution))))
                .filter(solution -> satisfies(equation, variable, solution))
                .toList());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Of a root {@code u^(1 / n)} on one side, the solutions of {@code u = vⁿ}, of the other side {@code v}, that are
     * solutions: {@code (x + 7)^(1/3) = x + 1} is {@code x + 7 = (x + 1)³}, of which only {@code x = 1} is one, as is done
     * with square roots. If the root is one term of a sum, with a constant factor or not, and the other terms have no
     * such root, it is isolated first: {@code (2 x + 1)^(1/3) + 1 = x} is {@code (2 x + 1)^(1/3) = x - 1}.
     */
    private Optional<List<Expression<E>>> rootRaised(Expression<E> left, Expression<E> right) {
        Equation<E> equation = new Equation<>(left, right);
        for (Expression<E>[] sides : List.of(new Expression[] {left, right}, new Expression[] {right, left})) {
            Optional<Long> n = rootIndex(sides[0]);
            if (n.isPresent()) {
                return raised((BinaryOperation<E>) sides[0], n.get(), sides[1], equation);
            }
        }
        // the root isolated: c u^(1 / n) + r = 0 is u^(1 / n) = -r / c
        List<Expression<E>> terms = new ArrayList<>();
        terms(simplified(new BinaryOperation<>(SUBTRACTION, left, right)), false, terms);
        List<Expression<E>> withRoot = terms.stream().filter(this::hasRootPower).toList();
        if (terms.size() < 2 || withRoot.size() != 1) {
            return Optional.empty();
        }
        Expression<E> term = withRoot.get(0);
        Optional<BinaryOperation<E>> root = rootFactor(term);
        if (root.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> rest = zero();
        for (Expression<E> other : terms) {
            if (other != term) {
                rest = new BinaryOperation<>(SUBTRACTION, rest, other);
            }
        }
        Expression<E> factor = simplified(new BinaryOperation<>(DIVISION, term, root.get()));
        if (hasVariable(factor) || isZero(factor)) {
            return Optional.empty();
        }
        return raised(root.get(), rootIndex(root.get()).orElseThrow(), simplified(new BinaryOperation<>(DIVISION, rest, factor)), equation);
    }

    /**
     * The solutions of {@code u^(1 / n) = v}, as far as they are solutions of the equation: those of {@code u = vⁿ} that
     * are.
     */
    private Optional<List<Expression<E>>> raised(BinaryOperation<E> root, long n, Expression<E> value, Equation<E> equation) {
        try {
            return Optional.of(solve(root.getLeft(), new IntPowerOperation<>(value, number(n))).stream()
                .filter(solution -> satisfies(equation, variable, solution))
                .toList());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * The {@code n} of a root {@code u^(1 / n)}, with {@code n} from {@code 2} to {@link #MAX_RAISED}. Also if it is an
     * {@link IntPowerOperation}, as the parser makes every power of fields without other powers, like the algebraic
     * numbers.
     */
    private Optional<Long> rootIndex(Expression<E> expression) {
        if (!(expression instanceof BinaryOperation<E> power) || power.getOperator() != POWER || hasVariable(power.getRight())) {
            return Optional.empty();
        }
        return reciprocalInteger(power.getRight()).filter(n -> n >= 2 && n <= MAX_RAISED);
    }

    /**
     * The root {@code u^(1 / n)} of the variable in a term that is it, or its negation, or a product of it and factors
     * without the variable.
     */
    private Optional<BinaryOperation<E>> rootFactor(Expression<E> term) {
        if (rootIndex(term).isPresent() && hasVariable(term)) {
            return Optional.of((BinaryOperation<E>) term);
        }
        if (term instanceof UnaryOperation<E> unary && unary.getOperator() == NEGATION) {
            return rootFactor(unary.getOperand());
        }
        if (term instanceof BinaryOperation<E> product && product.getOperator() == MULTIPLICATION) {
            if (!hasVariable(product.getLeft())) {
                return rootFactor(product.getRight());
            }
            if (!hasVariable(product.getRight())) {
                return rootFactor(product.getLeft());
            }
        }
        return Optional.empty();
    }

    /**
     * Whether the expression has a root {@code u^(1 / n)} of the variable in it.
     */
    private boolean hasRootPower(Expression<E> expression) {
        if (rootIndex(expression).isPresent() && hasVariable(expression)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return hasRootPower(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return hasRootPower(binary.getLeft()) || hasRootPower(binary.getRight());
        }
        return false;
    }

    /**
     * The largest power to which {@link #rootRaised} and {@link #inPowerOfVariable} raise: our choice.
     */
    private static final long MAX_RAISED = 12;

    /**
     * The {@code n} of a number {@code 1 / n}.
     */
    private Optional<Long> reciprocalInteger(Expression<E> exponent) {
        try {
            Optional<ComplexNumber> approximation = Simplifier.approximation(exponent);
            if (approximation.isEmpty() || approximation.get().getImaginary().doubleValue() != 0 || approximation.get().getReal().doubleValue() <= 0) {
                return Optional.empty();
            }
            long n = Math.round(1 / approximation.get().getReal().doubleValue());
            if (n < 1 || !isZero(simplified(new BinaryOperation<>(SUBTRACTION, exponent, new BinaryOperation<>(DIVISION, number(1), number(n)))))) {
                return Optional.empty();
            }
            return Optional.of(n);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Of real numbers, with {@code u = xᵐ}, if the variable is only in powers {@code xᵏ} of which {@code k} is a multiple of
     * {@code m ≥ 2}, and in {@code ln(x)}, which is {@code ln(u) / m} for {@code x > 0}: {@code x² ln(x) = 2 x² - 1} is
     * {@code u ln(u) = 4 u - 2}. Or, if one side is a number {@code c}, and the other a product of {@code xᵃ} and such
     * factors, raised to the power {@code m}: {@code x exp(x²) = 2} is {@code u exp(2 u) = 4}. Of the solutions
     * {@code u}, the real {@code m}-th roots that are solutions. Not of complex numbers, of which {@code ln(x²)} is not
     * always {@code 2 ln(x)}, so that solutions could be missing.
     */
    private Optional<List<Expression<E>>> inPowerOfVariable(Expression<E> left, Expression<E> right) {
        if (!(structure instanceof ScalarField<?, ?>)) {
            return Optional.empty();
        }
        Expression<E> difference = simplified(new BinaryOperation<>(SUBTRACTION, left, right));
        SortedSet<Long> exponents = new TreeSet<>();
        if (!powersOfVariable(difference, exponents, false)) {
            return Optional.empty();
        }
        String u = "#u";
        Variable<E> unknown = new Variable<>(u, () -> {
            throw new IllegalStateException("No value for " + u);
        });
        long m = exponents.stream().reduce(0L, (a, b) -> IntegerUtils.gcd(a, b));
        Expression<E> inU = null;
        if (m >= 2 && m <= MAX_RAISED) {
            inU = inPower(difference, m, unknown);
        } else {
            // c = xᵃ f(xᵐ): cᵐ = uᵃ f(u)ᵐ
            Expression<E> product = hasVariable(left) && !hasVariable(right) ? left : !hasVariable(left) && hasVariable(right) ? right : null;
            Expression<E> c = product == left ? right : left;
            if (product == null) {
                return Optional.empty();
            }
            List<Expression<E>> factors = new ArrayList<>();
            factors(simplified(product), factors);
            long a = 0;
            SortedSet<Long> inner = new TreeSet<>();
            List<Expression<E>> rest = new ArrayList<>();
            for (Expression<E> factor : factors) {
                Optional<Long> k = powerOfVariable(factor);
                if (k.isPresent()) {
                    a += k.get();
                } else if (!hasVariable(factor)) {
                    rest.add(factor);
                } else if (powersOfVariable(factor, inner, false)) {
                    rest.add(factor);
                } else {
                    return Optional.empty();
                }
            }
            m = inner.stream().reduce(0L, (x, y) -> IntegerUtils.gcd(x, y));
            if (m < 2 || m > MAX_RAISED || a == 0) {
                return Optional.empty();
            }
            Expression<E> raised = new IntPowerOperation<>(unknown, number(a));
            for (Expression<E> factor : rest) {
                Expression<E> f = inPower(factor, m, unknown);
                if (f == null) {
                    return Optional.empty();
                }
                raised = new BinaryOperation<>(MULTIPLICATION, raised, f instanceof UnaryOperation<E> exp && exp.getOperator() == EXP
                    ? new UnaryOperation<>(EXP, new BinaryOperation<>(MULTIPLICATION, number(m), exp.getOperand()))
                    : new IntPowerOperation<>(f, number(m)));
            }
            inU = new BinaryOperation<>(SUBTRACTION, raised, new IntPowerOperation<>(c, number(m)));
        }
        if (inU == null) {
            return Optional.empty();
        }
        Equation<E> equation = new Equation<>(left, right);
        try {
            List<Expression<E>> result = new ArrayList<>();
            for (Equation<E> solution : solve(new Equation<>(simplified(inU), zero()), u, structure).equations()) {
                Expression<E> value = solution.right();
                Expression<E> root = m == 2 ? new UnaryOperation<>(SQRT, value) : new BinaryOperation<>(POWER, value, new BinaryOperation<>(DIVISION, number(1), number(m)));
                List<Expression<E>> candidates = m % 2 == 0 ? List.of(root, new UnaryOperation<>(NEGATION, root)) : List.of(root);
                for (Expression<E> candidate : candidates) {
                    Expression<E> x = simplified(candidate);
                    Optional<ComplexNumber> approximation = Simplifier.approximation(x);
                    if (approximation.isPresent() && approximation.get().getImaginary().doubleValue() == 0
                        && satisfies(equation, variable, x) && !result.contains(x)) {
                        result.add(x);
                    }
                }
            }
            return Optional.of(result);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private void factors(Expression<E> expression, List<Expression<E>> result) {
        if (expression instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure)) {
            factors(product.getLeft(), result);
            factors(product.getRight(), result);
        } else {
            result.add(expression);
        }
    }

    /**
     * {@code k} of {@code xᵏ}, or {@code 1} of {@code x}.
     */
    private Optional<Long> powerOfVariable(Expression<E> expression) {
        if (expression instanceof Variable<E> v && v.getName().equals(variable)) {
            return Optional.of(1L);
        }
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && power.getLeft() instanceof Variable<E> v && v.getName().equals(variable) && !hasVariable(power.getRight())) {
            try {
                Optional<ComplexNumber> approximation = Simplifier.approximation(power.getRight());
                if (approximation.isPresent()) {
                    double k = approximation.get().getReal().doubleValue();
                    if (k == Math.rint(k) && k > 0 && approximation.get().getImaginary().doubleValue() == 0) {
                        return Optional.of((long) k);
                    }
                }
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /**
     * Whether the variable is only in positive integer powers of it, of which the exponents are collected, and in
     * {@code ln(x)}.
     */
    private boolean powersOfVariable(Expression<E> expression, Set<Long> exponents, boolean inLogarithm) {
        if (!hasVariable(expression)) {
            return true;
        }
        Optional<Long> k = powerOfVariable(expression);
        if (k.isPresent()) {
            exponents.add(k.get());
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN && unary.getOperand() instanceof Variable<E>) {
                return true;
            }
            return powersOfVariable(unary.getOperand(), exponents, inLogarithm);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) && hasVariable(binary.getRight())) {
                return false;
            }
            return powersOfVariable(binary.getLeft(), exponents, inLogarithm) && powersOfVariable(binary.getRight(), exponents, inLogarithm);
        }
        return false;
    }

    /**
     * The expression with {@code xᵏ} replaced by {@code u^(k / m)}, and {@code ln(x)} by {@code ln(u) / m}, or
     * {@code null} if a {@code k} is not a multiple of {@code m}.
     */
    private Expression<E> inPower(Expression<E> expression, long m, Variable<E> u) {
        if (!hasVariable(expression)) {
            return expression;
        }
        Optional<Long> k = powerOfVariable(expression);
        if (k.isPresent()) {
            return k.get() % m != 0 ? null : k.get() == m ? u : new IntPowerOperation<>(u, number(k.get() / m));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN && unary.getOperand() instanceof Variable<E>) {
                return new BinaryOperation<>(DIVISION, new UnaryOperation<>(LN, u), number(m));
            }
            Expression<E> operand = inPower(unary.getOperand(), m, u);
            return operand == null ? null : new UnaryOperation<>(unary.getOperator(), operand);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            Expression<E> l = inPower(binary.getLeft(), m, u);
            Expression<E> r = inPower(binary.getRight(), m, u);
            if (l == null || r == null) {
                return null;
            }
            return binary instanceof IntPowerOperation<E> ? new IntPowerOperation<>(l, r) : new BinaryOperation<>(binary.getOperator(), l, r);
        }
        return null;
    }

    /**
     * The values of the variable for which left is right, if it can't be solved by {@link #solveOtherwise} otherwise: by
     * isolating the variable, or of a product that is zero, one of its factors.
     */
    private List<Expression<E>> isolatedInEither(Expression<E> left, Expression<E> right, Simplifier.NotPolynomialException notPolynomial) {
        if (!hasVariable(right)) {
            return isolatedOrFactored(left, right, notPolynomial);
        }
        if (!hasVariable(left)) {
            return isolatedOrFactored(right, left, notPolynomial);
        }
        // √u = v: u = v², if v isn't negative for it
        if (left instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
            return squared(root.getOperand(), right);
        }
        if (right instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
            return squared(root.getOperand(), left);
        }

        // both sides have it: of a product that is zero, one of its factors is
        Expression<E> difference = new BinaryOperation<>(SUBTRACTION, left, right);
        Expression<E> factored = Simplifier.factor(difference, structure);
        try {
            return isolated(factored, zero(), notPolynomial);
        } catch (RuntimeException e) {
            if (!structure.getSupportedUnaryOperators().containsAll(List.of(SIN, COS))) {
                throw e;
            }
            // with sines and cosines of single angles, like cos(x) - sin(2 x) = cos(x) (1 - 2 sin(x))
            Expression<E> expanded = Simplifier.factor(Simplifier.trigExpand(difference, structure), structure);
            if (expanded.equals(factored)) {
                throw e;
            }
            return isolated(expanded, zero(), notPolynomial);
        }
    }

    /**
     * The zeros of an expression with one exponential or logarithm of a linear function of the variable, in which it is
     * linear, with coefficients that are linear in the variable too, with the Lambert W function, see
     * {@link SpecialFunction#LAMBERTW}. Each is written as {@code (a x + b) e^(c x + d) = k}:
     * {@code p exp(c x + d) + q x + r = 0} is {@code (q x + r) e^(-c x - d) = -p}, and
     * {@code q x + r + p ln(m x + n) = 0} is {@code (m x + n) e^((q x + r) / p) = 1}. With {@code t = c (x + b / a)} that
     * is {@code t eᵗ = K}, with {@code K = k c e^(c b / a - d) / a}, so {@code t = W(K)}, and, of real numbers, also
     * {@code t = W₋₁(K)}, if {@code -1/e < K < 0}, and none if {@code K < -1/e}. So {@code x eˣ = 1} has the solution
     * {@code x = W(1)}, and {@code x + ln(x) = 1} has {@code x = W(e)}, which is {@code 1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Solving_equations">Wikipedia: Lambert W function, Solving equations</a>
     */
    private Optional<List<Expression<E>>> lambertW(Expression<E> difference) {
        boolean real = structure instanceof ScalarField<?, ?> && structure.getSupportedFunctions().contains(SpecialFunction.LAMBERTW);
        if ((!real && imaginaryPeriod().isEmpty()) || !structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
            return Optional.empty();
        }
        try {
            // expanded after simplifying, which would contract the logarithms again
            Expression<E> simplified = real ? expandedLogarithms(simplified(difference)) : simplified(difference);
            Set<Expression<E>> kernels = new LinkedHashSet<>();
            lambertKernels(simplified, kernels);
            if (kernels.size() != 1) {
                return Optional.empty();
            }
            UnaryOperation<E> kernel = (UnaryOperation<E>) kernels.iterator().next();
            Optional<Expression<E>[]> argument = linear(kernel.getOperand());
            if (argument.isEmpty()) {
                return Optional.empty();
            }
            String k = "#l";
            Variable<E> unknown = new Variable<>(k, () -> {
                throw new IllegalStateException("No value for " + k);
            });
            Expression<E> replaced = simplified(Integrator.replace(simplified, kernel, unknown));
            // replaced = P + Q #l, with P and Q linear in x
            Expression<E> q = simplified(Differentiator.derivative(replaced, k, structure));
            if (Simplifier.contains(q, v -> v.getName().equals(k))) {
                return Optional.empty();
            }
            Expression<E> p = simplified(Simplifier.substitute(replaced, k, zero()));
            Optional<List<Expression<E>>> other = kernel.getOperator() == EXP
                ? powerTimesExponential(p, q, argument.get())
                : linearTimesLogarithm(p, q, argument.get(), simplified);
            if (other.isPresent()) {
                return other;
            }
            if (kernel.getOperator() == EXP && hasVariable(p) && !hasVariable(q)) {
                // k xᵐ + q e^(c x + d) = 0 is q + k xᵐ e^(-c x - d) = 0, like x² = 2ˣ
                @SuppressWarnings("unchecked")
                Expression<E>[] negated = new Expression[] {
                    simplified(new UnaryOperation<>(NEGATION, argument.get()[0])), simplified(new UnaryOperation<>(NEGATION, argument.get()[1]))};
                other = powerTimesExponential(q, p, negated);
                if (other.isPresent()) {
                    return other;
                }
            }
            Optional<Expression<E>[]> linearP = linear(p);
            Optional<Expression<E>[]> linearQ = linear(q);
            if (kernel.getOperator() == LN && linearP.isEmpty() && !hasVariable(q)
                && isZero(simplified(new BinaryOperation<>(SUBTRACTION, argument.get()[0], number(1)))) && isZero(argument.get()[1])) {
                Optional<List<Expression<E>>> power = powerPlusLogarithm(p, q);
                if (power.isPresent()) {
                    return power;
                }
            }
            if (linearP.isEmpty() || linearQ.isEmpty()) {
                return Optional.empty();
            }
            Expression<E> a;
            Expression<E> b;
            Expression<E> c;
            Expression<E> d;
            Expression<E> value;
            if (kernel.getOperator() == EXP) {
                Expression<E> c0 = argument.get()[0];
                Expression<E> d0 = argument.get()[1];
                if (isZero(linearQ.get()[0]) && !isZero(linearP.get()[0])) {
                    // q0 e^(c x + d) + p1 x + p0 = 0: (p1 x + p0) e^(-c x - d) = -q0
                    a = linearP.get()[0];
                    b = linearP.get()[1];
                    c = new UnaryOperation<>(NEGATION, c0);
                    d = new UnaryOperation<>(NEGATION, d0);
                    value = new UnaryOperation<>(NEGATION, linearQ.get()[1]);
                } else if (isZero(linearP.get()[0]) && !isZero(linearQ.get()[0])) {
                    // (q1 x + q0) e^(c x + d) = -p0
                    a = linearQ.get()[0];
                    b = linearQ.get()[1];
                    c = c0;
                    d = d0;
                    value = new UnaryOperation<>(NEGATION, p);
                } else {
                    return Optional.empty();
                }
            } else {
                // p1 x + p0 + q0 ln(m x + n) = 0: (m x + n) e^((p1 x + p0) / q0) = 1
                if (!isZero(linearQ.get()[0]) || isZero(linearP.get()[0])) {
                    return Optional.empty();
                }
                a = argument.get()[0];
                b = argument.get()[1];
                c = new BinaryOperation<>(DIVISION, linearP.get()[0], q);
                d = new BinaryOperation<>(DIVISION, linearP.get()[1], q);
                value = number(1);
            }
            List<Expression<E>> solutions = productLog(simplified(a), simplified(b), simplified(c), simplified(d), simplified(value),
                kernel.getOperator() == LN ? simplified : null);
            return Optional.of(solutions);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * The solutions of {@code (a x + b) e^(c x + d) = k}, see {@link #lambertW(Expression)}. Of complex numbers, with
     * every branch {@code n} of the Lambert W function: {@code t = Wₙ(K)}, or only {@code t = 0} if {@code K = 0}.
     */
    private List<Expression<E>> productLog(Expression<E> a, Expression<E> b, Expression<E> c, Expression<E> d, Expression<E> k, Expression<E> logarithm) {
        if (isZero(c)) {
            return List.of();
        }
        Expression<E> bOverA = new BinaryOperation<>(DIVISION, b, a);
        Expression<E> argument = simplified(new BinaryOperation<>(DIVISION,
            new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, k, c),
                new UnaryOperation<>(EXP, new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(MULTIPLICATION, c, bOverA), d))), a));
        if (imaginaryPeriod().isPresent()) {
            if (isZero(argument)) {
                return List.of(simplified(new UnaryOperation<>(NEGATION, bOverA)));
            }
            if (logarithm != null) {
                return logarithmBranches(logarithm, argument, c, bOverA);
            }
            return List.of(simplified(new BinaryOperation<>(SUBTRACTION,
                new BinaryOperation<>(DIVISION, new ProductLog<>(integer(), argument), c), bOverA)));
        }
        OptionalDouble value = value(argument);
        List<SpecialFunction> branches = new ArrayList<>();
        if (value.isEmpty() || value.getAsDouble() >= 0) {
            branches.add(SpecialFunction.LAMBERTW);
        } else if (value.getAsDouble() >= -1 / Math.E - 1e-15) {
            branches.add(SpecialFunction.LAMBERTWM1);
            if (Math.abs(value.getAsDouble() + 1 / Math.E) > 1e-12) {
                branches.add(SpecialFunction.LAMBERTW);
            }
        }
        List<Expression<E>> result = new ArrayList<>();
        for (SpecialFunction branch : branches) {
            // x = t / c - b / a
            result.add(simplified(new BinaryOperation<>(SUBTRACTION,
                new BinaryOperation<>(DIVISION, new FunctionApplication<>(branch, argument), c), bOverA)));
        }
        return result;
    }

    /**
     * The largest branch, and minus the smallest, of the Lambert W function that {@link #logarithmBranches} tries: our
     * choice. With {@code t = Wₖ(K)}, {@code t + ln(t) = ln(K) + 2 π i k}, so the principal logarithm in the equation
     * is that of only one or a few branches, which differ from {@code 0} by the turns with which the logarithms of the
     * products in it differ from the sums of their logarithms, of which there are a few, if the coefficients are real.
     */
    private static final int MAX_BRANCH = 3;

    /**
     * Of complex numbers, the solutions {@code x = Wₖ(K) / c - b / a} of an equation with a logarithm, which has the
     * principal value, of only those branches {@code k} of which they are: the equation with an exponential instead,
     * {@code (a x + b) e^(c x + d) = k}, has more, like {@code x + ln(x) = 2}, of which only {@code W₀(e²)} is a
     * solution, of {@code x eˣ = e²}.
     */
    private List<Expression<E>> logarithmBranches(Expression<E> difference, Expression<E> argument, Expression<E> c, Expression<E> bOverA) {
        return branches(difference, MAX_BRANCH, branch -> new BinaryOperation<>(SUBTRACTION,
            new BinaryOperation<>(DIVISION, new ProductLog<>(number(branch), argument), c), bOverA));
    }

    /**
     * The integers of a period, like the {@code n} of {@code x ln(x) = ln(4) + 2 π i n}, with which {@link #branches}
     * checks which branches are solutions: from minus this to this. Our choice: the imaginary part of
     * {@code W₀} is always in {@code (-π, π)}, so that {@code exp(W₀(u))} is {@code u / W₀(u)} with the principal
     * logarithm for every {@code n}, but of the other branches it is outside that, but for a few {@code n} close to
     * {@code 0}: those of {@code W₋₁} and {@code W₁} tend to {@code ∓3 π / 2} as {@code n} grows.
     */
    private static final int MAX_PERIOD = 10;

    /**
     * Of the solutions with the branches {@code -max} to {@code max} of the Lambert W function, those for which the
     * expression is zero, see {@link #MAX_BRANCH}. If it has the integer of a period, a branch is a solution for any
     * integer if it is one for all of {@code -MAX_PERIOD} to {@code MAX_PERIOD}, and else only for those of these for
     * which it is one: {@code x^x = 4} has {@code x = (ln(4) + 2 π i n) / W₀(ln(4) + 2 π i n)}.
     *
     * @throws UnsupportedOperationException if that can't be calculated of any of them, like if it has another variable,
     * as then it isn't known which are solutions
     */
    private List<Expression<E>> branches(Expression<E> difference, long max, LongFunction<Expression<E>> solutionOfBranch) {
        Optional<String> period = integers.stream().filter(n -> Simplifier.contains(difference, v -> v.getName().equals(n))).findFirst();
        if (period.isPresent()) {
            return periodicBranches(difference, max, solutionOfBranch, period.get());
        }
        List<Expression<E>> result = new ArrayList<>();
        int calculated = 0;
        for (long branch = -max; branch <= max; branch++) {
            Expression<E> solution = simplified(solutionOfBranch.apply(branch));
            try {
                Optional<ComplexNumber> value = Simplifier.approximation(Simplifier.substitute(difference, variable, solution));
                if (value.isPresent()) {
                    calculated++;
                    if (value.get().abs().doubleValue() < 1e-9) {
                        result.add(solution);
                    }
                }
            } catch (RuntimeException e) {
                // no value of this branch
            }
        }
        if (calculated == 0) {
            throw new UnsupportedOperationException("Can't tell which branches of the Lambert W function solve " + ExpressionFormatter.unicode(difference) + " = 0");
        }
        return result;
    }

    /**
     * See {@link #branches}: with the integer {@code n} of a period in the expression.
     */
    private List<Expression<E>> periodicBranches(Expression<E> difference, long max, LongFunction<Expression<E>> solutionOfBranch, String n) {
        List<Expression<E>> result = new ArrayList<>();
        for (long branch = -max; branch <= max; branch++) {
            Expression<E> solution = simplified(solutionOfBranch.apply(branch));
            List<Expression<E>> some = new ArrayList<>();
            boolean all = true;
            for (long value = -MAX_PERIOD; value <= MAX_PERIOD; value++) {
                Expression<E> integer = number(value);
                Expression<E> solutionOfValue = Simplifier.substitute(solution, n, integer);
                boolean zero;
                try {
                    Optional<ComplexNumber> zeroValue = Simplifier.approximation(Simplifier.substitute(Simplifier.substitute(difference, n, integer), variable, solutionOfValue));
                    if (zeroValue.isEmpty()) {
                        throw new UnsupportedOperationException("Can't tell which branches of the Lambert W function solve " + ExpressionFormatter.unicode(difference) + " = 0");
                    }
                    zero = zeroValue.get().abs().doubleValue() < 1e-9;
                } catch (ArithmeticException | IllegalArgumentException e) {
                    // no value of this branch
                    zero = false;
                }
                if (zero) {
                    some.add(simplified(solutionOfValue));
                } else {
                    all = false;
                }
            }
            if (all) {
                result.add(solution);
            } else {
                result.addAll(some);
            }
        }
        return result;
    }

    /**
     * Of real numbers, the expression with its logarithms written out where that has a value for the same values of the
     * variable: {@code ln(c u) = ln(c) + ln(u)} and {@code ln(u / c) = ln(u) - ln(c)} for a positive {@code c},
     * {@code ln(c / u) = ln(c) - ln(u)}, {@code ln(√u) = ln(u) / 2}, and {@code ln(uᵏ) = k ln(u)} for an odd
     * {@code k}; not {@code ln(u v)}, nor even powers, of which both may be negative, unless {@code ln(u)} is in the
     * expression too, so that {@code u} must be positive: {@code ln(x) ln(x²)} is {@code 2 ln(x)²}. Likewise
     * {@code ln(uᵏ) = (k / m) ln(uᵐ)}, if {@code ln(uᵐ)} is in it, and {@code m} is odd, or both are even:
     * {@code ln(x²) ln(x⁴)} is {@code 2 ln(x²)²}. Else {@code ln(uᵏ) = k ln|u|} for an even {@code k}, so that
     * {@code x + ln(x²) = 1} is {@code x + 2 ln|x| = 1}. So
     * {@code ln(2 √(1 / y))} is {@code ln(2) - ln(y) / 2}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Logarithmic_identities">Wikipedia: Logarithm, Logarithmic identities</a>
     */
    private Expression<E> expandedLogarithms(Expression<E> expression) {
        Set<Expression<E>> positive = new HashSet<>();
        logarithmArguments(expression, positive);
        return expandedLogarithms(expression, positive);
    }

    /**
     * The arguments with the variable of the logarithms in the expression, which must be positive for it to have a real
     * value.
     */
    private void logarithmArguments(Expression<E> expression, Set<Expression<E>> arguments) {
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == LN && hasVariable(unary.getOperand())) {
            arguments.add(simplified(unary.getOperand()));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            logarithmArguments(unary.getOperand(), arguments);
        } else if (expression instanceof BinaryOperation<E> binary) {
            logarithmArguments(binary.getLeft(), arguments);
            logarithmArguments(binary.getRight(), arguments);
        } else if (expression instanceof IntPowerOperation<E> power) {
            logarithmArguments(power.getLeft(), arguments);
        } else if (expression instanceof FunctionApplication<E> application) {
            logarithmArguments(application.getArgument(), arguments);
        }
    }

    private Expression<E> expandedLogarithms(Expression<E> expression, Set<Expression<E>> positive) {
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == LN && hasVariable(unary.getOperand())) {
            Expression<E> u = unary.getOperand();
            if (u instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
                return new BinaryOperation<>(DIVISION, expandedLogarithms(new UnaryOperation<>(LN, root.getOperand()), positive), number(2));
            }
            if (u instanceof UnaryOperation<E> reciprocal && reciprocal.getOperator() == RECIPROCAL) {
                return new UnaryOperation<>(NEGATION, expandedLogarithms(new UnaryOperation<>(LN, reciprocal.getOperand()), positive));
            }
            if (u instanceof IntPowerOperation<E> || (u instanceof BinaryOperation<E> p && p.getOperator() == POWER && !hasVariable(p.getRight()))) {
                BinaryOperation<E> power = (BinaryOperation<E>) u;
                OptionalDouble k = realValue(power.getRight());
                if (k.isPresent() && k.getAsDouble() == Math.rint(k.getAsDouble())
                    && (Math.abs(k.getAsDouble() % 2) == 1 || positive.contains(simplified(power.getLeft())))) {
                    return new BinaryOperation<>(MULTIPLICATION, power.getRight(), expandedLogarithms(new UnaryOperation<>(LN, power.getLeft()), positive));
                }
                if (k.isPresent() && k.getAsDouble() == Math.rint(k.getAsDouble())) {
                    // ln(uᵏ) = (k / m) ln(uᵐ), if ln(uᵐ) is in it too, so that uᵐ is positive, and m is odd, or both are even
                    Expression<E> base = simplified(power.getLeft());
                    for (Expression<E> other : positive) {
                        if (other.equals(simplified(u)) || !(other instanceof BinaryOperation<E> p && (p instanceof IntPowerOperation<E> || p.getOperator() == POWER))
                            || !simplified(p.getLeft()).equals(base)) {
                            continue;
                        }
                        OptionalDouble m = realValue(p.getRight());
                        // only to a smaller power, else they would be written as each other
                        if (m.isPresent() && m.getAsDouble() == Math.rint(m.getAsDouble()) && m.getAsDouble() != 0
                            && Math.abs(m.getAsDouble()) < Math.abs(k.getAsDouble())
                            && (Math.abs(m.getAsDouble() % 2) == 1 || k.getAsDouble() % 2 == 0)) {
                            return new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(DIVISION, power.getRight(), p.getRight()), new UnaryOperation<>(LN, other));
                        }
                    }
                    boolean otherPowers = positive.stream().anyMatch(other -> !other.equals(simplified(u))
                        && other instanceof BinaryOperation<E> p && (p instanceof IntPowerOperation<E> || p.getOperator() == POWER)
                        && simplified(p.getLeft()).equals(base));
                    if (!otherPowers && k.getAsDouble() != 0 && k.getAsDouble() % 2 == 0) {
                        // ln(uᵏ) = k ln|u|, for an even k, for every u ≠ 0
                        return new BinaryOperation<>(MULTIPLICATION, power.getRight(), new UnaryOperation<>(LN, new FunctionApplication<>(BasicFunction.ABS, power.getLeft())));
                    }
                }
            }
            if (u instanceof BinaryOperation<E> binary && (binary.getOperator() == MULTIPLICATION || binary.getOperator() == DIVISION)) {
                Expression<E> a = binary.getLeft();
                Expression<E> b = binary.getRight();
                boolean division = binary.getOperator() == DIVISION;
                if (!hasVariable(a) && positive(a)) {
                    Expression<E> rest = expandedLogarithms(new UnaryOperation<>(LN, b), positive);
                    return new BinaryOperation<>(division ? SUBTRACTION : ADDITION, new UnaryOperation<>(LN, a), rest);
                }
                if (!hasVariable(b) && positive(b)) {
                    return new BinaryOperation<>(division ? SUBTRACTION : ADDITION, expandedLogarithms(new UnaryOperation<>(LN, a), positive), new UnaryOperation<>(LN, b));
                }
            }
            return unary;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), expandedLogarithms(unary.getOperand(), positive));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(expandedLogarithms(power.getLeft(), positive), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), expandedLogarithms(binary.getLeft(), positive), expandedLogarithms(binary.getRight(), positive));
        }
        if (expression instanceof FunctionApplication<E> application) {
            return new FunctionApplication<>(application.getFunction(), expandedLogarithms(application.getArgument(), positive));
        }
        return expression;
    }

    /**
     * Of complex numbers, the solutions if the expression has the logarithm of a power {@code uᵏ}:
     * {@code ln(uᵏ) = k ln(u) + 2 π i m}, for the integer {@code m} of which the imaginary part is in
     * {@code (-π, π]}, which is one with {@code |m| ≤ k / 2}. The equation is solved for each of those, and its
     * solutions are those that are solutions of the equation itself. So {@code ln(x) ln(x²) = 8} has {@code x = e²},
     * {@code x = 1 / e²}, and, with {@code m = ±1}, two more, and {@code x + ln(x²) = 1} is {@code x + 2 ln(x) = 1},
     * or {@code x + 2 ln(x) ± 2 π i = 1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_logarithm#Logarithms_of_powers">Wikipedia: Complex logarithm</a>
     */
    private Optional<List<Expression<E>>> logarithmBranches(Expression<E> difference) {
        Optional<Expression<E>> i = imaginaryUnit();
        Optional<Expression<E>> pi = pi();
        if (structure instanceof ScalarField<?, ?> || i.isEmpty() || pi.isEmpty()) {
            return Optional.empty();
        }
        Set<Expression<E>> arguments = new HashSet<>();
        logarithmArguments(difference, arguments);
        for (Expression<E> argument : arguments) {
            if (!(argument instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER))) {
                continue;
            }
            OptionalDouble k = realValue(power.getRight());
            if (k.isEmpty() || k.getAsDouble() != Math.rint(k.getAsDouble()) || k.getAsDouble() < 2 || k.getAsDouble() > MAX_POWER) {
                continue;
            }
            Expression<E> lnU = new UnaryOperation<>(LN, simplified(power.getLeft()));
            List<Expression<E>> result = new ArrayList<>();
            try {
                for (long m = -(long) k.getAsDouble() / 2; m <= (long) k.getAsDouble() / 2; m++) {
                    Expression<E> branch = new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, power.getRight(), lnU),
                        new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, number(2 * m), pi.get()), i.get()));
                    Expression<E> replaced = simplified(Integrator.replace(simplified(difference), new UnaryOperation<>(LN, argument), branch));
                    for (Expression<E> candidate : solveOtherwise(replaced, zero())) {
                        // numerically, as simplifying may take ln(uᵏ) as k ln(u) again
                        if (satisfies(new Equation<>(difference, zero()), variable, candidate) && !result.contains(candidate)) {
                            result.add(candidate);
                        }
                    }
                }
            } catch (RuntimeException e) {
                return Optional.empty();
            }
            return Optional.of(result);
        }
        return Optional.empty();
    }

    /**
     * Of complex numbers, the solutions if the expression has the logarithm of an exponential {@code ln(eᵘ)}, which is
     * {@code u + 2 π i m}, for the integer {@code m} with which its imaginary part is in {@code (-π, π]}, or of an
     * exponential times or divided by a positive number {@code c}, like {@code ln(c eᵘ) = ln(c) + u + 2 π i m}. The equation is
     * solved for each {@code m} from {@code -MAX_PERIOD} to {@code MAX_PERIOD}, and its solutions are those that are
     * solutions of the equation itself. So {@code x + ln(eˣ) = 2} has {@code x = 1} and, with {@code m = 1},
     * {@code x = 1 - π i}, as {@code ln(e^(1 - π i)) = ln(-e) = 1 + π i}. If {@code m = ±MAX_PERIOD} still gives a
     * solution, there may be more, and it is not solved like this.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_logarithm">Wikipedia: Complex logarithm</a>
     */
    private Optional<List<Expression<E>>> logarithmsOfExponentials(Expression<E> difference) {
        Optional<Expression<E>> i = imaginaryUnit();
        Optional<Expression<E>> pi = pi();
        if (structure instanceof ScalarField<?, ?> || i.isEmpty() || pi.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> simplified = simplified(difference);
        Optional<UnaryOperation<E>> kernel = logarithmOfExponential(simplified);
        if (kernel.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> u = exponent(kernel.get().getOperand()).orElseThrow();
        List<Expression<E>> result = new ArrayList<>();
        try {
            for (long m = -MAX_PERIOD; m <= MAX_PERIOD; m++) {
                Expression<E> branch = new BinaryOperation<>(ADDITION, u,
                    new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, number(2 * m), pi.get()), i.get()));
                Expression<E> replaced = simplified(Integrator.replace(simplified, kernel.get(), branch));
                for (Expression<E> candidate : solveOtherwise(replaced, zero())) {
                    if (Simplifier.contains(candidate, v -> integers.contains(v.getName()))) {
                        // a period of its own, of which it is not known for which integers it is a solution
                        return Optional.empty();
                    }
                    // numerically, as simplifying may take ln(eᵘ) as u again
                    if (satisfies(new Equation<>(difference, zero()), variable, candidate)) {
                        if (Math.abs(m) == MAX_PERIOD) {
                            return Optional.empty();
                        }
                        if (!result.contains(candidate)) {
                            result.add(candidate);
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.of(result);
    }

    /**
     * A logarithm {@code ln(eᵘ)} in the expression, of which {@code u} has the variable, or of {@code c eᵘ},
     * {@code eᵘ / c} or {@code c / eᵘ}, for a positive {@code c}, see {@link #exponent}.
     */
    private Optional<UnaryOperation<E>> logarithmOfExponential(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN && exponent(unary.getOperand()).isPresent()) {
                return Optional.of(unary);
            }
            return logarithmOfExponential(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return logarithmOfExponential(binary.getLeft()).or(() -> logarithmOfExponential(binary.getRight()));
        }
        if (expression instanceof FunctionApplication<E> application) {
            return logarithmOfExponential(application.getArgument());
        }
        return Optional.empty();
    }

    /**
     * Of {@code eᵘ}, {@code c eᵘ}, {@code eᵘ / c} or {@code c / eᵘ}, for a positive number {@code c} and a {@code u} with
     * the variable, the logarithm but for the multiple of {@code 2 π i}: {@code u}, {@code ln(c) + u},
     * {@code u - ln(c)} or {@code ln(c) - u}, as the logarithm of a positive number is real.
     */
    private Optional<Expression<E>> exponent(Expression<E> argument) {
        if (argument instanceof UnaryOperation<E> exp && exp.getOperator() == EXP && hasVariable(exp.getOperand())) {
            return Optional.of(exp.getOperand());
        }
        if (argument instanceof BinaryOperation<E> binary && (binary.getOperator() == MULTIPLICATION || binary.getOperator() == DIVISION)) {
            Expression<E> left = binary.getLeft();
            Expression<E> right = binary.getRight();
            if (!hasVariable(left) && positive(left)) {
                Expression<E> lnC = new UnaryOperation<>(LN, left);
                return exponent(right)
                    .filter(u -> right instanceof UnaryOperation<E>)
                    .map(u -> binary.getOperator() == MULTIPLICATION ? new BinaryOperation<>(ADDITION, lnC, u) : new BinaryOperation<>(SUBTRACTION, lnC, u));
            }
            if (!hasVariable(right) && positive(right)) {
                Expression<E> lnC = new UnaryOperation<>(LN, right);
                return exponent(left)
                    .filter(u -> left instanceof UnaryOperation<E>)
                    .map(u -> binary.getOperator() == MULTIPLICATION ? new BinaryOperation<>(ADDITION, u, lnC) : new BinaryOperation<>(SUBTRACTION, u, lnC));
            }
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private Optional<Expression<E>> imaginaryUnit() {
        return structure instanceof AbstractComplexNumbers<?, ?, ?, ?> complexNumbers && !(structure instanceof ScalarField<?, ?>)
            ? Optional.of(new Value<>((E) complexNumbers.i())) : Optional.empty();
    }

    /**
     * Whether the expression is a positive real number, also as a complex number.
     */
    private boolean positive(Expression<E> expression) {
        OptionalDouble value = realValue(expression);
        return value.isPresent() && value.getAsDouble() > 0;
    }

    /**
     * Of real numbers, the solutions of {@code k xᵐ + c + q ln(x) = 0}, for {@code m > 1}, with {@code p = k xᵐ + c}:
     * with {@code u = xᵐ}, which is positive, as {@code x} is, {@code ln(x) = ln(u) / m}, so
     * {@code k u + c + (q / m) ln(u) = 0}, which is solved with the Lambert W function, and {@code x} is the positive
     * {@code m}-th root of {@code u}. So {@code ln(x) = 4 - x²} has {@code x = √(W(2 e⁸) / 2)}. Of complex numbers
     * {@code ln(xᵐ)} is not always {@code m ln(x)}, so solutions would be missing.
     */
    private Optional<List<Expression<E>>> powerPlusLogarithm(Expression<E> p, Expression<E> q) {
        Variable<E> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        Expression<E> c = simplified(Simplifier.substitute(p, variable, zero()));
        for (int m = 2; m <= MAX_POWER; m++) {
            Expression<E> k = simplified(new BinaryOperation<>(DIVISION, new BinaryOperation<>(SUBTRACTION, p, c), new IntPowerOperation<>(x, number(m))));
            if (hasVariable(k) || isZero(k)) {
                continue;
            }
            String u = fresh("u");
            Variable<E> unknown = new Variable<>(u, () -> {
                throw new IllegalStateException("No value for " + u);
            });
            if (structure instanceof ScalarField<?, ?>) {
                Expression<E> inU = new BinaryOperation<>(ADDITION, new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, k, unknown), c),
                    new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(DIVISION, q, number(m)), new UnaryOperation<>(LN, unknown)));
                List<Expression<E>> result = new ArrayList<>();
                for (Equation<E> solution : solve(new Equation<>(inU, zero()), u, structure).equations()) {
                    if (!negative(solution.right())) {
                        result.add(simplified(new BinaryOperation<>(POWER, solution.right(), new BinaryOperation<>(DIVISION, number(1), number(m)))));
                    }
                }
                return Optional.of(result);
            }
            return complexPowerPlusLogarithm(p, q, k, c, m, unknown);
        }
        return Optional.empty();
    }

    /**
     * Of complex numbers, the solutions of {@code k xᵐ + c + q ln(x) = 0}: with {@code u = xᵐ}, {@code ln(x)} is
     * {@code (ln(u) + 2 π i j) / m} for an integer {@code j} with {@code |j| ≤ m / 2}, so, for each of those,
     * {@code k u + c + q (ln(u) + 2 π i j) / m = 0} is solved, and of each solution the {@code m}-th roots that are
     * solutions of the equation itself, checked numerically, are.
     */
    private Optional<List<Expression<E>>> complexPowerPlusLogarithm(Expression<E> p, Expression<E> q, Expression<E> k, Expression<E> c, int m, Variable<E> unknown) {
        Optional<Expression<E>> i = imaginaryUnit();
        Optional<Expression<E>> pi = pi();
        if (i.isEmpty() || pi.isEmpty()) {
            return Optional.empty();
        }
        Variable<E> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        Equation<E> equation = new Equation<>(new BinaryOperation<>(ADDITION, p, new BinaryOperation<>(MULTIPLICATION, q, new UnaryOperation<>(LN, x))), zero());
        List<Expression<E>> result = new ArrayList<>();
        try {
            for (int j = -m / 2; j <= m / 2; j++) {
                Expression<E> logarithm = new BinaryOperation<>(ADDITION, new UnaryOperation<>(LN, unknown),
                    new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, number(2L * j), pi.get()), i.get()));
                Expression<E> inU = new BinaryOperation<>(ADDITION, new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, k, unknown), c),
                    new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(DIVISION, q, number(m)), logarithm));
                Solutions<E> solutions = solve(new Equation<>(inU, zero()), unknown.getName(), structure);
                if (!solutions.integers().isEmpty()) {
                    return Optional.empty();
                }
                for (Equation<E> solution : solutions.equations()) {
                    String y = fresh("y");
                    Variable<E> root = new Variable<>(y, () -> {
                        throw new IllegalStateException("No value for " + y);
                    });
                    for (Expression<E> candidate : Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, new IntPowerOperation<>(root, number(m)), solution.right()), y, structure)) {
                        Expression<E> simplified = simplified(candidate);
                        if (satisfies(equation, variable, simplified) && !result.contains(simplified)) {
                            result.add(simplified);
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        return Optional.of(result);
    }

    /**
     * The largest power {@code m} of {@code xᵐ e^(c x + d)} that {@link #powerTimesExponential} looks for: our choice.
     */
    private static final int MAX_POWER = 8;

    /**
     * The solutions of {@code q xᵐ e^(c x + d) + p = 0}, for {@code m > 1}: that is {@code (x e^((c x + d) / m))ᵐ = K},
     * with {@code K = -p / q}, so {@code x e^((c x + d) / m) = r}, for each {@code m}-th root {@code r} of {@code K}, of
     * which the solutions are those of {@link #productLog}. So {@code x² eˣ = 1} has {@code x e^(x / 2) = ±1}, and
     * {@code x = 2 W(±1 / 2)}, of which {@code 2 W(-1 / 2)} isn't real.
     */
    private Optional<List<Expression<E>>> powerTimesExponential(Expression<E> p, Expression<E> q, Expression<E>[] argument) {
        if (hasVariable(p)) {
            return Optional.empty();
        }
        Variable<E> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        for (int m = 2; m <= MAX_POWER; m++) {
            Expression<E> coefficient = simplified(new BinaryOperation<>(DIVISION, q, new IntPowerOperation<>(x, number(m))));
            if (hasVariable(coefficient) || isZero(coefficient)) {
                continue;
            }
            Expression<E> value = simplified(new BinaryOperation<>(DIVISION, new UnaryOperation<>(NEGATION, p), coefficient));
            String y = fresh("y");
            Variable<E> unknown = new Variable<>(y, () -> {
                throw new IllegalStateException("No value for " + y);
            });
            List<Expression<E>> roots = Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, new IntPowerOperation<>(unknown, number(m)), value), y, structure);
            Expression<E> c = simplified(new BinaryOperation<>(DIVISION, argument[0], number(m)));
            Expression<E> d = simplified(new BinaryOperation<>(DIVISION, argument[1], number(m)));
            List<Expression<E>> result = new ArrayList<>();
            for (Expression<E> root : roots) {
                result.addAll(productLog(number(1), zero(), c, d, root, null));
            }
            return Optional.of(result);
        }
        return Optional.empty();
    }

    /**
     * The solutions of {@code λ uᵐ ln(u) + p = 0}, with {@code u = a x + b}, the argument of the logarithm: that is
     * {@code m ln(u) e^(m ln(u)) = m K}, with {@code K = -p / λ}, so {@code m ln(u) = W(m K)}, and
     * {@code u = e^(W(m K) / m)}, which is {@code K / W(K)} if {@code m = 1}, or {@code u = 1} if {@code K = 0}. So
     * {@code x ln(x) = 1} has {@code x = 1 / W(1)}, and {@code x² ln(x) = 1} has {@code x = e^(W(2) / 2)}. Of real
     * numbers with both real branches, if {@code -1/e < m K < 0}, and of complex numbers with the branches of which
     * {@code W(m K) / m} is the principal value of the logarithm, of which there are more if {@code m} is larger, see
     * {@link #branches}. If {@code p = μ u + ν} is linear, and {@code m = 1}, it is
     * {@code λ u ln(u e^(μ / λ)) + ν = 0}, which is this with {@code v = u e^(μ / λ)} for {@code u}: so
     * {@code x ln(x) = 2 x + 1} has {@code x = 1 / W(e⁻²)}.
     */
    private Optional<List<Expression<E>>> linearTimesLogarithm(Expression<E> p, Expression<E> q, Expression<E>[] argument, Expression<E> difference) {
        if (hasVariable(p)) {
            Optional<Expression<E>[]> linearP = linear(p);
            Expression<E> u = new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, argument[0], new Variable<E>(variable, () -> {
                throw new IllegalStateException("No value for " + variable);
            })), argument[1]);
            Expression<E> lambda = simplified(new BinaryOperation<>(DIVISION, q, u));
            if (linearP.isEmpty() || hasVariable(lambda) || isZero(lambda)) {
                return Optional.empty();
            }
            // p = μ u + ν
            Expression<E> mu = simplified(new BinaryOperation<>(DIVISION, linearP.get()[0], argument[0]));
            Expression<E> nu = simplified(new BinaryOperation<>(SUBTRACTION, linearP.get()[1], new BinaryOperation<>(MULTIPLICATION, mu, argument[1])));
            if (isZero(nu)) {
                // λ ln(u) + μ = 0, or u = 0, which is solved otherwise
                return Optional.empty();
            }
            Expression<E> factor = new UnaryOperation<>(EXP, new BinaryOperation<>(DIVISION, mu, lambda));
            return Optional.of(logarithmSolutions(nu, simplified(new BinaryOperation<>(DIVISION, lambda, factor)), 1,
                simplified(new BinaryOperation<>(MULTIPLICATION, argument[0], factor)),
                simplified(new BinaryOperation<>(MULTIPLICATION, argument[1], factor)), difference));
        }
        Expression<E> a = argument[0];
        Expression<E> b = argument[1];
        Expression<E> u = new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, a, new Variable<E>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        })), b);
        for (int m = 1; m <= MAX_POWER; m++) {
            Expression<E> lambda = simplified(new BinaryOperation<>(DIVISION, q, new IntPowerOperation<>(u, number(m))));
            if (hasVariable(lambda) || isZero(lambda)) {
                continue;
            }
            return Optional.of(logarithmSolutions(p, lambda, m, a, b, difference));
        }
        return Optional.empty();
    }

    /**
     * The solutions of {@code λ uᵐ ln(u) + p = 0}, with {@code u = a x + b}, see {@link #linearTimesLogarithm}.
     */
    private List<Expression<E>> logarithmSolutions(Expression<E> p, Expression<E> lambda, int m, Expression<E> a, Expression<E> b, Expression<E> difference) {
        Expression<E> k = simplified(new BinaryOperation<>(DIVISION, new UnaryOperation<>(NEGATION, p), lambda));
        Expression<E> mk = simplified(new BinaryOperation<>(MULTIPLICATION, number(m), k));
        UnaryOperator<Expression<E>> x = v -> new BinaryOperation<>(DIVISION, new BinaryOperation<>(SUBTRACTION, v, b), a);
        Expression<E> power = number(m);
        Function<Expression<E>, Expression<E>> ofW = m == 1
            ? w -> x.apply(new BinaryOperation<>(DIVISION, k, w))
            : w -> x.apply(new UnaryOperation<>(EXP, new BinaryOperation<>(DIVISION, w, power)));
        if (isZero(k)) {
            return List.of(simplified(x.apply(number(1))));
        }
        if (imaginaryPeriod().isPresent()) {
            return branches(difference, MAX_BRANCH + m / 2, branch -> ofW.apply(new ProductLog<>(number(branch), mk)));
        }
        OptionalDouble value = value(mk);
        List<SpecialFunction> functions = new ArrayList<>();
        if (value.isEmpty() || value.getAsDouble() >= 0) {
            functions.add(SpecialFunction.LAMBERTW);
        } else if (value.getAsDouble() >= -1 / Math.E - 1e-15) {
            functions.add(SpecialFunction.LAMBERTWM1);
            functions.add(SpecialFunction.LAMBERTW);
        }
        List<Expression<E>> result = new ArrayList<>();
        for (SpecialFunction function : functions) {
            Expression<E> solution = simplified(ofW.apply(new FunctionApplication<>(function, mk)));
            if (!result.contains(solution)) {
                result.add(solution);
            }
        }
        return result;
    }

    /**
     * The exponentials and logarithms in the expression of which the argument has the variable.
     */
    private void lambertKernels(Expression<E> expression, Set<Expression<E>> kernels) {
        if (expression instanceof UnaryOperation<E> unary && (unary.getOperator() == EXP || unary.getOperator() == LN) && hasVariable(unary.getOperand())) {
            kernels.add(expression);
            return;
        }
        if (expression instanceof IntPowerOperation<E> power && !hasVariable(power.getLeft()) && hasVariable(power.getRight())) {
            // like 2^x, with which it is not solved here: two of them
            kernels.add(expression);
            kernels.add(power.getLeft());
            return;
        }
        if (expression instanceof BinaryOperation<E> binary) {
            lambertKernels(binary.getLeft(), kernels);
            lambertKernels(binary.getRight(), kernels);
        } else if (expression instanceof UnaryOperation<E> unary) {
            lambertKernels(unary.getOperand(), kernels);
        } else if (expression instanceof FunctionApplication<E> application) {
            lambertKernels(application.getArgument(), kernels);
        }
    }

    /**
     * Of {@code c x + d}, with {@code c} and {@code d} without the variable, {@code {c, d}}.
     */
    @SuppressWarnings("unchecked")
    private Optional<Expression<E>[]> linear(Expression<E> expression) {
        Expression<E> c = simplified(Differentiator.derivative(expression, variable, structure));
        if (hasVariable(c)) {
            return Optional.empty();
        }
        Expression<E> d = simplified(new BinaryOperation<>(SUBTRACTION, expression, new BinaryOperation<>(MULTIPLICATION, c,
            new Variable<>(variable, () -> {
                throw new IllegalStateException("No value for " + variable);
            }))));
        if (hasVariable(d)) {
            return Optional.empty();
        }
        return Optional.of(new Expression[] {c, d});
    }

    /**
     * The values for which the expression is the value, see {@link #isolated}, or, if that can't be done, and it is
     * zero, for which one of its factors is, like {@code x ln(x) - 2 ln(x) = ln(x) (x - 2)}.
     */
    private List<Expression<E>> isolatedOrFactored(Expression<E> expression, Expression<E> value, RuntimeException unsolvable) {
        try {
            return isolated(expression, value, unsolvable);
        } catch (RuntimeException e) {
            if (!isZero(value)) {
                throw e;
            }
            Expression<E> factored = Simplifier.factor(expression, structure);
            if (factored.equals(expression) || !(factored instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure))) {
                throw e;
            }
            return isolated(factored, value, unsolvable);
        }
    }

    /**
     * The functions that a polynomial in them may be solved for, see {@link #substituted}.
     */
    private static final Set<AlgebraicUnaryOperator> KERNELS = Set.of(EXP, LN, SIN, COS, TAN, SQRT);

    /**
     * The values of the variable for which the expression is zero, if it is a polynomial in one function of it, the
     * kernel {@code f(u)}: if every place the variable is in, is in the same {@code f(u)}, or in an exponential
     * {@code exp(k u)}, with {@code k} an integer, which is {@code exp(u)ᵏ}, or, with {@code √x}, is {@code x}, which is
     * {@code (√x)²}. Then it is solved for {@code y = f(u)}, and
     * {@code f(u) = y} for each of those: {@code exp(2 x) - 3 exp(x) + 2 = 0} is {@code y² - 3 y + 2 = 0}, so
     * {@code exp(x)} is {@code 1} or {@code 2}, and {@code x} is {@code 0} or {@code ln(2)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>, the same idea
     */
    private Optional<List<Expression<E>>> substituted(Expression<E> expression, RuntimeException unsolvable) {
        // as it is, and simplified, which may have other functions, like cos(2 x) for 2 sin(x)² - 1, and so expanded
        // again, with the squares of cosines as 1 - sin², or the other way around
        List<Expression<E>> forms = new ArrayList<>(List.of(expression, simplified(expression)));
        if (structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
            Expression<E> exponentials = exponentials(expression);
            if (!exponentials.equals(expression)) {
                forms.add(simplified(exponentials));
            }
        }
        if (structure.getSupportedUnaryOperators().containsAll(List.of(SIN, COS))) {
            Expression<E> expanded = Simplifier.trigExpand(expression, structure);
            forms.add(squares(expanded, COS, SIN));
            forms.add(squares(expanded, SIN, COS));
        }
        RuntimeException failed = null;
        for (Expression<E> form : forms) {
            try {
                Optional<List<Expression<E>>> result = substitutedIn(form, unsolvable);
                if (result.isPresent()) {
                    return result;
                }
            } catch (RuntimeException e) {
                // like √x + x^(1 / 4) = 6, with the kernel √x: maybe with all powers of x
                failed = e;
                break;
            }
        }
        for (Expression<E> form : List.of(expression, simplified(expression))) {
            Optional<List<Expression<E>>> result = fractionalPowers(form, unsolvable);
            if (result.isPresent()) {
                return result;
            }
        }
        Optional<List<Expression<E>>> primes = primeBases(expression, unsolvable);
        if (primes.isPresent()) {
            return primes;
        }
        if (failed != null) {
            throw failed;
        }
        if (structure.getSupportedUnaryOperators().containsAll(List.of(SIN, COS, TAN, ATAN))) {
            Optional<List<Expression<E>>> tangent = tangent(Simplifier.trigExpand(expression, structure), unsolvable);
            if (tangent.isPresent()) {
                return tangent;
            }
            return halfAngle(Simplifier.trigExpand(expression, structure), unsolvable);
        }
        return Optional.empty();
    }

    /**
     * The values of the variable for which the expression is zero, if it is a rational function of {@code sin(u)},
     * {@code cos(u)} and {@code tan(u)}, like {@code a sin(x) + b cos(x) - c} or {@code tan(x) - 2 sin(x)}: with the
     * tangent half-angle substitution {@code t = tan(u / 2)}, of which they are {@code 2 t / (1 + t²)},
     * {@code (1 - t²) / (1 + t²)} and {@code 2 t / (1 - t²)}, a rational function of {@code t}. The zeros of its
     * numerator, for which its denominator is not zero, are those of {@code t}, and {@code u = 2 atan(t) + 2 π n}. And
     * {@code u = π + 2 π n}, for which {@code t} has no value, if that is a zero too.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Tangent_half-angle_substitution">Wikipedia: Tangent half-angle
     * substitution</a>
     */
    private Optional<List<Expression<E>>> halfAngle(Expression<E> expanded, RuntimeException unsolvable) {
        List<UnaryOperation<E>> kernels = new ArrayList<>();
        if (!kernels(expanded, kernels) || kernels.isEmpty() || bare(expanded)) {
            return Optional.empty();
        }
        Expression<E> u = kernels.get(0).getOperand();
        if (!kernels.stream().allMatch(k -> k.getOperand().equals(u) && (k.getOperator() == SIN || k.getOperator() == COS || k.getOperator() == TAN))) {
            return Optional.empty();
        }
        String tName = fresh("t");
        Variable<E> t = new Variable<>(tName, () -> {
            throw new IllegalStateException("No value for " + tName);
        });
        Expression<E> onePlus = new BinaryOperation<>(ADDITION, number(1), new IntPowerOperation<>(t, number(2)));
        Expression<E> oneMinus = new BinaryOperation<>(SUBTRACTION, number(1), new IntPowerOperation<>(t, number(2)));
        Expression<E> twoT = new BinaryOperation<>(MULTIPLICATION, two(), t);
        Expression<E> inT = Integrator.replace(expanded, new UnaryOperation<>(SIN, u), new BinaryOperation<>(DIVISION, twoT, onePlus));
        inT = Integrator.replace(inT, new UnaryOperation<>(COS, u), new BinaryOperation<>(DIVISION, oneMinus, onePlus));
        inT = Integrator.replace(inT, new UnaryOperation<>(TAN, u), new BinaryOperation<>(DIVISION, twoT, oneMinus));
        Expression<E> together = Simplifier.together(simplified(inT), structure);
        Expression<E> numerator = together;
        Expression<E> denominator = number(1);
        if (together instanceof BinaryOperation<E> fraction && fraction.getOperator() == DIVISION) {
            numerator = fraction.getLeft();
            denominator = fraction.getRight();
        }
        List<Expression<E>> result = new ArrayList<>();
        Expression<E> half = simplified(new BinaryOperation<>(DIVISION, u, two()));
        for (Expression<E> root : Simplifier.zeros(numerator, tName, structure)) {
            if (identicallyZero(Simplifier.substitute(denominator, tName, root), structure)) {
                continue;
            }
            result.addAll(isolated(new UnaryOperation<>(TAN, half), root, unsolvable));
        }
        // u = π: sin(u) = 0, cos(u) = -1, tan(u) = 0
        Expression<E> atPi = Integrator.replace(expanded, new UnaryOperation<>(SIN, u), zero());
        atPi = Integrator.replace(atPi, new UnaryOperation<>(COS, u), number(-1));
        atPi = Integrator.replace(atPi, new UnaryOperation<>(TAN, u), zero());
        if (identicallyZero(atPi, structure)) {
            result.addAll(isolated(new UnaryOperation<>(COS, u), number(-1), unsolvable));
        }
        return Optional.of(result);
    }

    /**
     * The largest prime that a base is divided by, to write its logarithm as one of primes. Our choice, to keep that
     * cheap: what is left is a factor of which the logarithm is taken itself.
     */
    private static final int MAX_PRIME = 10_000;

    /**
     * The expression with its hyperbolic sines and cosines written as {@code sinh(u) = (exp(u) - exp(-u)) / 2} and
     * {@code cosh(u) = (exp(u) + exp(-u)) / 2}, so that {@code sinh(x) / cosh(x) = 1 / 2} is a rational function of
     * {@code exp(x)}, and {@code x = ln(3) / 2}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Hyperbolic_functions#Exponential_definitions">Wikipedia: Hyperbolic functions, Exponential definitions</a>
     */
    private Expression<E> hyperbolicExponentials(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary && (unary.getOperator() == SINH || unary.getOperator() == COSH)) {
            // sinh(u) = (exp(u) - exp(-u)) / 2, cosh(u) = (exp(u) + exp(-u)) / 2
            Expression<E> u = hyperbolicExponentials(unary.getOperand());
            return new BinaryOperation<>(DIVISION, new BinaryOperation<>(unary.getOperator() == SINH ? SUBTRACTION : ADDITION,
                new UnaryOperation<>(EXP, u), new UnaryOperation<>(EXP, new UnaryOperation<>(NEGATION, u))), two());
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(hyperbolicExponentials(power.getLeft()), power.getRight());
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), hyperbolicExponentials(unary.getOperand()));
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), hyperbolicExponentials(binary.getLeft()), hyperbolicExponentials(binary.getRight()));
        }
        return expression;
    }

    /**
     * The expression with powers {@code aᵘ} of which the exponent has the variable, and the base not, written as
     * {@code exp(u ln(a))}, and of a rational base with the logarithms of its prime factors: {@code ln(4)} is
     * {@code 2 ln(2)}, so that {@code 4ˣ} is {@code exp(2 x ln(2))}, which is {@code exp(x ln(2))²}, see
     * {@link #power(UnaryOperation, UnaryOperation)}: powers with a common base. If {@code variableBases}, also powers
     * {@code uᵛ} of which both have the variable, as {@code exp(v ln(u))}, their principal value, which is defined for
     * {@code u > 0} of real numbers, so that {@code x^x = 4} is {@code x ln(x) = ln(4)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation#Powers_via_logarithms">Wikipedia: Exponentiation, Powers
     * via logarithms</a>
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm,
     * Product, quotient, power, and root</a>
     */
    private Expression<E> exponentials(Expression<E> expression) {
        return exponentials(expression, false);
    }

    private Expression<E> exponentials(Expression<E> expression, boolean variableBases) {
        if (!hasVariable(expression)) {
            return expression;
        }
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && hasVariable(power.getRight())) {
            if (!hasVariable(power.getLeft())) {
                Optional<Expression<E>> ln = logarithm(power.getLeft());
                if (ln.isPresent()) {
                    return new UnaryOperation<>(EXP, new BinaryOperation<>(MULTIPLICATION, exponentials(power.getRight(), variableBases), ln.get()));
                }
                return expression;
            }
            if (variableBases) {
                return new UnaryOperation<>(EXP, new BinaryOperation<>(MULTIPLICATION, exponentials(power.getRight(), true),
                    new UnaryOperation<>(LN, exponentials(power.getLeft(), true))));
            }
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(exponentials(power.getLeft(), variableBases), power.getRight());
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), exponentials(unary.getOperand(), variableBases));
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), exponentials(binary.getLeft(), variableBases), exponentials(binary.getRight(), variableBases));
        }
        return expression;
    }

    /**
     * The logarithm of a positive number, of a rational one as a sum of the logarithms of its prime factors, like
     * {@code 2 ln(2) - ln(3)} of {@code 4 / 3}.
     */
    private Optional<Expression<E>> logarithm(Expression<E> number) {
        // also of complex numbers, of which the principal logarithm of a positive real number is the real one
        OptionalDouble value = realValue(number);
        if (value.isEmpty() || value.getAsDouble() <= 0) {
            return Optional.empty();
        }
        Optional<RationalNumber> rational = Optional.empty();
        try {
            rational = simplifier.rational(simplified(number).eval());
        } catch (RuntimeException e) {
            // not a number
        }
        if (rational.isEmpty()) {
            return Optional.of(new UnaryOperation<>(LN, number));
        }
        Map<BigInteger, Long> exponents = new TreeMap<>();
        primes(rational.get().getNumerator(), 1, exponents);
        primes(rational.get().getDenominator(), -1, exponents);
        Expression<E> result = null;
        for (Map.Entry<BigInteger, Long> prime : exponents.entrySet()) {
            if (prime.getValue() == 0) {
                continue;
            }
            Expression<E> term = new BinaryOperation<>(MULTIPLICATION, number(prime.getValue()), new UnaryOperation<>(LN, new Value<>(simplifier.integer(prime.getKey()))));
            result = result == null ? term : new BinaryOperation<>(ADDITION, result, term);
        }
        return Optional.of(result == null ? zero() : result);
    }

    private static void primes(BigInteger n, long sign, Map<BigInteger, Long> exponents) {
        BigInteger rest = n.abs();
        for (long p = 2; p <= MAX_PRIME && rest.compareTo(BigInteger.ONE) > 0; p++) {
            BigInteger prime = BigInteger.valueOf(p);
            while (rest.mod(prime).signum() == 0) {
                rest = rest.divide(prime);
                exponents.merge(prime, sign, Long::sum);
            }
        }
        if (rest.compareTo(BigInteger.ONE) > 0) {
            exponents.merge(rest, sign, Long::sum);
        }
    }

    /**
     * The values of the variable for which {@code left = right}, if both are products of powers with the variable in
     * their exponents, and of positive numbers: then so are their logarithms, which are sums, like
     * {@code x ln(2) = (x - 1) ln(3)} of {@code 2ˣ = 3ˣ⁻¹}, that may be solved as polynomials. Of complex numbers, they
     * may differ by {@code 2 π i n}.
     */
    private Optional<List<Expression<E>>> logarithms(Expression<E> left, Expression<E> right) {
        if (!structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
            return Optional.empty();
        }
        if (isZero(right) && left instanceof BinaryOperation<E> difference && difference.getOperator() == SUBTRACTION) {
            // a - b = 0
            return logarithms(difference.getLeft(), difference.getRight());
        }
        Optional<Expression<E>> l = logarithmOfProduct(left);
        Optional<Expression<E>> r = logarithmOfProduct(right);
        if (l.isEmpty() || r.isEmpty()) {
            return Optional.empty();
        }
        // of complex numbers, they are equal if their logarithms differ by 2 π i n
        Expression<E> difference = new BinaryOperation<>(SUBTRACTION, l.get(), r.get());
        Optional<Expression<E>> period = imaginaryPeriod();
        if (period.isPresent()) {
            difference = new BinaryOperation<>(SUBTRACTION, difference, period.get());
        }
        try {
            return Optional.of(Simplifier.zeros(difference, variable, structure));
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    /**
     * The largest number of absolute values in {@link #absoluteValues}: our choice, as there are {@code 2ⁿ} cases.
     */
    private static final int MAX_ABSOLUTE_VALUES = 4;

    /**
     * The real values of the variable for which the expression is zero, if it has absolute values {@code |uᵢ|} of
     * expressions with it, like {@code |x - 1| + |x + 2| - 5}: for each choice of the signs of the {@code uᵢ}, it is
     * solved with {@code ±uᵢ} for {@code |uᵢ|}, and of its solutions only those for which every {@code uᵢ} has that
     * sign. So {@code x - 1 + x + 2 = 5}, for {@code x ≥ 1}, gives {@code x = 2}, and {@code 1 - x - x - 2 = 5}, for
     * {@code x ≤ -2}, gives {@code x = -3}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Absolute_value#Real_numbers">Wikipedia: Absolute value, Real
     * numbers</a>
     */
    private Optional<List<Expression<E>>> absoluteValues(Expression<E> expression) {
        if (!(structure instanceof ScalarField<?, ?>)) {
            return Optional.empty();
        }
        List<FunctionApplication<E>> absolutes = new ArrayList<>();
        absolutes(expression, absolutes);
        if (absolutes.isEmpty() || absolutes.size() > MAX_ABSOLUTE_VALUES) {
            return Optional.empty();
        }
        List<Expression<E>> result = new ArrayList<>();
        for (int signs = 0; signs < 1 << absolutes.size(); signs++) {
            Expression<E> replaced = expression;
            for (int i = 0; i < absolutes.size(); i++) {
                Expression<E> u = absolutes.get(i).getArgument();
                replaced = Integrator.replace(replaced, absolutes.get(i), (signs & (1 << i)) == 0 ? u : new UnaryOperation<>(NEGATION, u));
            }
            if (identicallyZero(replaced, structure)) {
                // like |x - 1| + |x + 2| = 3, for -2 ≤ x ≤ 1
                List<String> conditions = new ArrayList<>();
                for (int i = 0; i < absolutes.size(); i++) {
                    conditions.add(ExpressionFormatter.unicode(absolutes.get(i).getArgument()) + ((signs & (1 << i)) == 0 ? " ≥ 0" : " ≤ 0"));
                }
                throw new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression) + " = 0 for " + variable
                    + ": it is zero for every " + variable + " for which " + String.join(" and ", conditions));
            }
            List<Expression<E>> candidates;
            try {
                candidates = solve(simplified(replaced), zero());
            } catch (UnsupportedOperationException e) {
                return Optional.empty();
            }
            for (Expression<E> candidate : candidates) {
                boolean valid = true;
                for (int i = 0; i < absolutes.size() && valid; i++) {
                    OptionalDouble v = value(Simplifier.substitute(absolutes.get(i).getArgument(), variable, candidate));
                    if (v.isEmpty()) {
                        // like with parameters: not known
                        return Optional.empty();
                    }
                    valid = (signs & (1 << i)) == 0 ? v.getAsDouble() >= 0 : v.getAsDouble() <= 0;
                }
                if (valid && result.stream().noneMatch(r -> r.equals(candidate) || vanishes(new BinaryOperation<>(SUBTRACTION, r, candidate), structure))) {
                    result.add(candidate);
                }
            }
        }
        sort(result);
        return Optional.of(result);
    }

    private void absolutes(Expression<E> expression, List<FunctionApplication<E>> result) {
        if (expression instanceof FunctionApplication<E> application) {
            if (application.getFunction() == BasicFunction.ABS && hasVariable(application.getArgument()) && !result.contains(application)) {
                result.add(application);
            }
            absolutes(application.getArgument(), result);
        } else if (expression instanceof BinaryOperation<E> binary) {
            absolutes(binary.getLeft(), result);
            absolutes(binary.getRight(), result);
        } else if (expression instanceof UnaryOperation<E> unary) {
            absolutes(unary.getOperand(), result);
        }
    }

    /**
     * The largest integer factor of a logarithm in {@link #combinedLogarithms}: our choice, as it is a power of what it is
     * of.
     */
    private static final int MAX_LOGARITHM_FACTOR = 10;

    /**
     * The values of the variable for which the expression is zero, if it is a sum of logarithms of expressions with it,
     * times integers, and of terms without it, {@code k₁ ln(u₁) + k₂ ln(u₂) + ... + c}, like
     * {@code ln(x) + ln(x - 1) - ln(6)}: then the product {@code u₁ᵏ¹ u₂ᵏ² ...} is {@code exp(-c)}, like
     * {@code x (x - 1) = 6}. Of those solutions, only those for which every {@code uᵢ} is positive, if they are real
     * numbers, as that is where their logarithms are real, so {@code x = 3}, and not {@code x = -2}; and else those for
     * which the expression is zero.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm,
     * Product, quotient, power, and root</a>
     */
    private Optional<List<Expression<E>>> combinedLogarithms(Expression<E> expression) {
        if (!structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
            return Optional.empty();
        }
        List<Expression<E>> terms = new ArrayList<>();
        terms(simplified(expression), false, terms);
        // the factors may be fractions, like in (ln(1 + x) - ln(1 - x)) / 2: then all is multiplied by the least common
        // multiple of their denominators
        long multiple = 1;
        for (Expression<E> term : terms) {
            Expression<E> t = term instanceof UnaryOperation<E> negation && negation.getOperator() == NEGATION ? negation.getOperand() : term;
            long q = 1;
            if (hasVariable(t) && t instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure) && !hasVariable(product.getLeft())) {
                q = fraction(product.getLeft()).map(f -> f[1]).orElse(1L);
            } else if (hasVariable(t) && t instanceof BinaryOperation<E> quotient && quotient.getOperator() == DIVISION && !hasVariable(quotient.getRight())) {
                OptionalDouble d = realValue(quotient.getRight());
                q = d.isPresent() && d.getAsDouble() == Math.rint(d.getAsDouble()) && Math.abs(d.getAsDouble()) <= MAX_LOGARITHM_FACTOR ? Math.abs((long) d.getAsDouble()) : 1;
            }
            if (q > 1) {
                multiple = IntegerUtils.lcm(multiple, q);
            }
        }
        if (multiple > 1) {
            terms.clear();
            terms(simplified(Simplifier.expand(new BinaryOperation<>(MULTIPLICATION, number(multiple), expression), structure)), false, terms);
        }
        Expression<E> numerator = number(1);
        Expression<E> denominator = number(1);
        Expression<E> constant = zero();
        List<Expression<E>> arguments = new ArrayList<>();
        for (Expression<E> term : terms) {
            if (!hasVariable(term)) {
                constant = new BinaryOperation<>(ADDITION, constant, term);
                continue;
            }
            boolean negated = false;
            Expression<E> t = term;
            if (t instanceof UnaryOperation<E> negation && negation.getOperator() == NEGATION) {
                negated = true;
                t = negation.getOperand();
            }
            long k = 1;
            if (t instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure) && !hasVariable(product.getLeft())) {
                OptionalDouble factor = realValue(product.getLeft());
                if (factor.isEmpty() || factor.getAsDouble() != Math.rint(factor.getAsDouble()) || Math.abs(factor.getAsDouble()) > MAX_LOGARITHM_FACTOR) {
                    return Optional.empty();
                }
                k = (long) factor.getAsDouble();
                t = product.getRight();
            }
            if (!(t instanceof UnaryOperation<E> ln && ln.getOperator() == LN) || k == 0) {
                return Optional.empty();
            }
            if (negated) {
                k = -k;
            }
            arguments.add(ln.getOperand());
            Expression<E> power = k == 1 || k == -1 ? ln.getOperand() : new IntPowerOperation<>(ln.getOperand(), number(Math.abs(k)));
            if (k > 0) {
                numerator = new BinaryOperation<>(MULTIPLICATION, numerator, power);
            } else {
                denominator = new BinaryOperation<>(MULTIPLICATION, denominator, power);
            }
        }
        if (arguments.size() < 2) {
            return Optional.empty();
        }
        Expression<E> value = simplified(new UnaryOperation<>(EXP, new UnaryOperation<>(NEGATION, constant)));
        List<Expression<E>> candidates;
        try {
            candidates = solve(simplified(numerator), simplified(new BinaryOperation<>(MULTIPLICATION, value, denominator)));
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> candidate : candidates) {
            boolean valid;
            if (structure instanceof ScalarField<?, ?>) {
                valid = arguments.stream().noneMatch(u -> {
                    OptionalDouble v = value(Simplifier.substitute(u, variable, candidate));
                    return v.isPresent() && v.getAsDouble() <= 0;
                });
            } else {
                valid = vanishes(Simplifier.substitute(expression, variable, candidate), structure);
            }
            if (valid) {
                result.add(candidate);
            }
        }
        return Optional.of(result);
    }

    /**
     * The logarithm of a product of positive factors, as a sum, if it is one: of powers {@code aᵘ}, with a positive
     * base, of exponentials, and of positive numbers.
     */
    private Optional<Expression<E>> logarithmOfProduct(Expression<E> expression) {
        if (!hasVariable(expression)) {
            return logarithm(expression);
        }
        if (expression instanceof UnaryOperation<E> exp && exp.getOperator() == EXP) {
            return Optional.of(exp.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER)) {
                if (!hasVariable(binary.getLeft())) {
                    return logarithm(binary.getLeft()).map(ln -> new BinaryOperation<>(MULTIPLICATION, binary.getRight(), ln));
                }
                if (!hasVariable(binary.getRight())) {
                    return logarithmOfProduct(binary.getLeft()).map(ln -> new BinaryOperation<>(MULTIPLICATION, binary.getRight(), ln));
                }
                return Optional.empty();
            }
            if (binary.getOperator() == MULTIPLICATION || binary.getOperator() == DIVISION) {
                Optional<Expression<E>> a = logarithmOfProduct(binary.getLeft());
                Optional<Expression<E>> b = logarithmOfProduct(binary.getRight());
                if (a.isEmpty() || b.isEmpty()) {
                    return Optional.empty();
                }
                return Optional.of(new BinaryOperation<>(binary.getOperator() == MULTIPLICATION ? ADDITION : SUBTRACTION, a.get(), b.get()));
            }
        }
        return Optional.empty();
    }

    /**
     * The zeros of a homogeneous polynomial in {@code sin(u)} and {@code cos(u)}, of degree {@code k}: divided by
     * {@code cos(u)ᵏ}, that is a polynomial in {@code tan(u)}. It is zero where {@code cos(u)} is too if it has no
     * term {@code sin(u)ᵏ}. So {@code sin(x) = cos(x)} gives {@code x = π / 4 + π n}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Homogeneous_polynomial">Wikipedia: Homogeneous polynomial</a>
     */
    private Optional<List<Expression<E>>> tangent(Expression<E> expanded, RuntimeException unsolvable) {
        List<UnaryOperation<E>> kernels = new ArrayList<>();
        if (!kernels(expanded, kernels) || kernels.size() != 2 || bare(expanded)) {
            return Optional.empty();
        }
        Expression<E> u = kernels.get(0).getOperand();
        if (!kernels.get(1).getOperand().equals(u) || kernels.stream().map(UnaryOperation::getOperator).distinct().count() != 2
            || !kernels.stream().allMatch(k -> k.getOperator() == SIN || k.getOperator() == COS)) {
            return Optional.empty();
        }
        UnaryOperation<E> sin = new UnaryOperation<>(SIN, u);
        UnaryOperation<E> cos = new UnaryOperation<>(COS, u);
        String yName = fresh("y");
        Variable<E> y = new Variable<>(yName, () -> {
            throw new IllegalStateException("No value for " + yName);
        });
        String zName = fresh("z");
        Variable<E> z = new Variable<>(zName, () -> {
            throw new IllegalStateException("No value for " + zName);
        });
        // E(y z, z) = zᵏ E(y, 1)
        Expression<E> scaled = Integrator.replace(Integrator.replace(expanded, sin, new BinaryOperation<>(MULTIPLICATION, y, z)), cos, z);
        Expression<E> polynomial = simplified(Integrator.replace(Integrator.replace(expanded, sin, y), cos, number(1)));
        for (long k = 1; k <= 10; k++) {
            Expression<E> difference = new BinaryOperation<>(SUBTRACTION, scaled, new BinaryOperation<>(MULTIPLICATION, new IntPowerOperation<>(z, number(k)), polynomial));
            if (!isZero(simplified(difference))) {
                continue;
            }
            List<Expression<E>> result = new ArrayList<>();
            for (Expression<E> root : Simplifier.zeros(polynomial, yName, structure)) {
                result.addAll(isolated(new UnaryOperation<>(TAN, u), root, unsolvable));
            }
            // the coefficient of sin(u)ᵏ
            if (isZero(simplified(Integrator.replace(Integrator.replace(expanded, sin, number(1)), cos, zero())))) {
                result.addAll(isolated(cos, zero(), unsolvable));
            }
            return Optional.of(result);
        }
        return Optional.empty();
    }

    private Optional<List<Expression<E>>> substitutedIn(Expression<E> simplified, RuntimeException unsolvable) {
        List<UnaryOperation<E>> kernels = new ArrayList<>();
        if (!kernels(simplified, kernels) || kernels.isEmpty()) {
            return Optional.empty();
        }
        // the variable itself, if it is outside the kernel, only in √x, as (√x)²
        if (bare(simplified) && !(kernels.size() == 1 && kernels.get(0).getOperator() == SQRT && isVariable(kernels.get(0).getOperand()))) {
            return Optional.empty();
        }
        // the kernel, and the powers of it that the others are
        for (UnaryOperation<E> kernel : kernels) {
            Map<UnaryOperation<E>, Long> powers = new HashMap<>();
            for (UnaryOperation<E> other : kernels) {
                Optional<Long> k = power(other, kernel);
                if (k.isEmpty()) {
                    powers = null;
                    break;
                }
                powers.put(other, k.get());
            }
            if (powers == null) {
                continue;
            }
            String y = fresh("y");
            Variable<E> unknown = new Variable<>(y, () -> {
                throw new IllegalStateException("No value for " + y);
            });
            Expression<E> polynomial = replaced(simplified, powers, unknown);
            if (Simplifier.contains(polynomial, v -> true) && hasDivision(polynomial)) {
                // a rational function of y, as one fraction, of which the numerator is zero
                polynomial = Simplifier.together(polynomial, structure);
            }
            List<Expression<E>> result = new ArrayList<>();
            for (Expression<E> root : Simplifier.zeros(polynomial, y, structure)) {
                result.addAll(isolated(kernel, root, unsolvable));
            }
            return Optional.of(result);
        }
        return Optional.empty();
    }

    private static <F extends AlgebraicElement<F>> boolean hasDivision(Expression<F> expression) {
        if (expression instanceof BinaryOperation<F> binary) {
            return binary.getOperator() == DIVISION || hasDivision(binary.getLeft()) || hasDivision(binary.getRight());
        }
        return expression instanceof UnaryOperation<F> unary && hasDivision(unary.getOperand());
    }

    /**
     * The expression with the even powers of {@code f(u)} written with {@code g(u)}: {@code f(u)²ᵏ = (1 - g(u)²)ᵏ}, by
     * {@code sin²u + cos²u = 1}.
     */
    private Expression<E> squares(Expression<E> expression, AlgebraicUnaryOperator f, AlgebraicUnaryOperator g) {
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && power.getLeft() instanceof UnaryOperation<E> base && base.getOperator() == f) {
            OptionalDouble k = realValue(power.getRight());
            if (k.isPresent() && k.getAsDouble() == Math.rint(k.getAsDouble()) && k.getAsDouble() > 0 && k.getAsDouble() % 2 == 0 && k.getAsDouble() <= 100) {
                Expression<E> oneMinus = new BinaryOperation<>(SUBTRACTION, number(1),
                    new IntPowerOperation<>(new UnaryOperation<>(g, base.getOperand()), two()));
                long half = (long) k.getAsDouble() / 2;
                return half == 1 ? oneMinus : new IntPowerOperation<>(oneMinus, number(half));
            }
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), squares(unary.getOperand(), f, g));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(squares(power.getLeft(), f, g), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), squares(binary.getLeft(), f, g), squares(binary.getRight(), f, g));
        }
        return expression;
    }

    /**
     * Collects the kernels in the expression: the {@link #KERNELS functions} of the variable that are not in another
     * one, and whether the variable is in nothing else.
     */
    private boolean kernels(Expression<E> expression, List<UnaryOperation<E>> kernels) {
        if (!hasVariable(expression)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary && KERNELS.contains(unary.getOperator())) {
            if (!kernels.contains(unary)) {
                kernels.add(unary);
            }
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return kernels(unary.getOperand(), kernels);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) && hasVariable(binary.getRight())) {
                return false;
            }
            return kernels(binary.getLeft(), kernels) && kernels(binary.getRight(), kernels);
        }
        // the variable itself, see bare, or in a function that isn't a kernel
        return isVariable(expression);
    }

    private boolean isVariable(Expression<E> expression) {
        return expression instanceof Variable<E> v && v.getName().equals(variable);
    }

    /**
     * Whether the variable itself is in the expression, not in a kernel.
     */
    private boolean bare(Expression<E> expression) {
        if (isVariable(expression)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return !KERNELS.contains(unary.getOperator()) && bare(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return bare(binary.getLeft()) || bare(binary.getRight());
        }
        return false;
    }

    /**
     * Which power of {@code kernel} the other one is: {@code 1} if it is the same, and of exponentials {@code exp(a)}
     * and {@code exp(b)}, {@code a / b}, if that is an integer.
     */
    private Optional<Long> power(UnaryOperation<E> other, UnaryOperation<E> kernel) {
        if (other.equals(kernel)) {
            return Optional.of(1L);
        }
        if (other.getOperator() != EXP || kernel.getOperator() != EXP) {
            return Optional.empty();
        }
        Expression<E> quotient = simplified(new BinaryOperation<>(DIVISION, other.getOperand(), kernel.getOperand()));
        OptionalDouble k = realValue(quotient);
        if (k.isEmpty() || k.getAsDouble() != Math.rint(k.getAsDouble()) || k.getAsDouble() == 0 || Math.abs(k.getAsDouble()) > 100) {
            return Optional.empty();
        }
        return Optional.of((long) k.getAsDouble());
    }

    /**
     * The expression with each kernel replaced by its power of {@code y}.
     */
    private Expression<E> replaced(Expression<E> expression, Map<UnaryOperation<E>, Long> powers, Variable<E> y) {
        if (isVariable(expression)) {
            // x = (√x)²
            return new IntPowerOperation<>(y, number(2));
        }
        if (expression instanceof UnaryOperation<E> unary && powers.containsKey(unary)) {
            long k = powers.get(unary);
            Expression<E> power = k == 1 ? y : new IntPowerOperation<>(y, number(Math.abs(k)));
            return k < 0 ? new BinaryOperation<>(DIVISION, number(1), power) : power;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), replaced(unary.getOperand(), powers, y));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(replaced(power.getLeft(), powers, y), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), replaced(binary.getLeft(), powers, y), replaced(binary.getRight(), powers, y));
        }
        return expression;
    }

    /**
     * The values of the variable for which {@code √u = v}: those for which {@code u = v²}, but not those of them that are
     * solutions of {@code -√u = v} instead, for which, if they have values, {@code √u} isn't {@code v}.
     */
    private List<Expression<E>> squared(Expression<E> u, Expression<E> v) {
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> solution : solve(u, new BinaryOperation<>(MULTIPLICATION, v, v))) {
            if (!different(Simplifier.substitute(new UnaryOperation<>(SQRT, u), variable, solution), Simplifier.substitute(v, variable, solution))) {
                result.add(solution);
            }
        }
        return result;
    }

    /**
     * The expression with the multiples of their periods of the integers taken out of the arguments of sines, cosines
     * (period {@code 2 π}), tangents and cotangents ({@code π}), and, of complex numbers, exponentials
     * ({@code 2 π i}): {@code sin(π / 2 + 2 π n)} is {@code sin(π / 2)}, which is {@code 1}, for every integer {@code n}.
     */
    private static <F extends AlgebraicElement<F>> Expression<F> periodsRemoved(Expression<F> expression, List<String> integers, AlgebraicStructure<F> structure) {
        if (integers.isEmpty()) {
            return expression;
        }
        if (expression instanceof UnaryOperation<F> unary) {
            Expression<F> operand = periodsRemoved(unary.getOperand(), integers, structure);
            AlgebraicUnaryOperator operator = unary.getOperator();
            double[] period = operator == SIN || operator == COS ? new double[] {2 * Math.PI, 0}
                : operator == TAN || operator == COT ? new double[] {Math.PI, 0}
                : operator == EXP && !(structure instanceof ScalarField<?, ?>) ? new double[] {0, 2 * Math.PI} : null;
            if (period != null) {
                for (String n : integers) {
                    if (!Simplifier.contains(operand, v -> v.getName().equals(n))) {
                        continue;
                    }
                    Expression<F> slope;
                    try {
                        slope = Differentiator.derivative(operand, n, structure);
                    } catch (RuntimeException e) {
                        // like the branch of Wₙ(2 e), which is not a multiple of n
                        continue;
                    }
                    Optional<ComplexNumber> value = Simplifier.contains(slope, v -> structure.getConstant(v.getName()).isEmpty())
                        ? Optional.empty() : Simplifier.approximation(slope);
                    if (value.isEmpty()) {
                        continue;
                    }
                    // slope / period, which must be an integer
                    double re = value.get().getReal().doubleValue();
                    double im = value.get().getImaginary().doubleValue();
                    double k = period[0] != 0 ? re / period[0] : im / period[1];
                    double other = period[0] != 0 ? im : re;
                    if (Math.abs(other) < 1e-12 && Math.abs(k - Math.rint(k)) < 1e-12 && Math.rint(k) != 0) {
                        operand = Simplifier.substitute(operand, n, new Value<>(Simplifier.integer(0, structure)));
                    }
                }
            }
            return new UnaryOperation<>(operator, operand);
        }
        if (expression instanceof BinaryOperation<F> binary) {
            Expression<F> left = periodsRemoved(binary.getLeft(), integers, structure);
            Expression<F> right = periodsRemoved(binary.getRight(), integers, structure);
            if (binary.getOperator() == POWER && !(binary instanceof IntPowerOperation<F>) && !(structure instanceof ScalarField<?, ?>)) {
                right = powerPeriodsRemoved(left, right, integers, structure);
            }
            return binary instanceof IntPowerOperation<F> power ? new IntPowerOperation<>(left, right, power.getMaxExponent()) : new BinaryOperation<>(binary.getOperator(), left, right);
        }
        return expression;
    }

    /**
     * Of complex numbers, the exponent of {@code bᶻ}, of a number {@code b}, with the integers taken out of which it has
     * multiples of the period {@code 2 π i / ln(b)}, as {@code bᶻ = e^(z ln(b))}: {@code 2^(2 π i n / ln(2) + 3)} is
     * {@code 2³}, for every integer {@code n}.
     */
    private static <F extends AlgebraicElement<F>> Expression<F> powerPeriodsRemoved(Expression<F> base, Expression<F> exponent, List<String> integers, AlgebraicStructure<F> structure) {
        if (Simplifier.contains(base, v -> structure.getConstant(v.getName()).isEmpty())) {
            return exponent;
        }
        Optional<ComplexNumber> b = Simplifier.approximation(base);
        if (b.isEmpty()) {
            return exponent;
        }
        double br = b.get().getReal().doubleValue();
        double bi = b.get().getImaginary().doubleValue();
        // ln(b), the principal value
        double lr = Math.log(Math.hypot(br, bi));
        double li = Math.atan2(bi, br);
        if (!Double.isFinite(lr) || (lr == 0 && li == 0)) {
            return exponent;
        }
        for (String n : integers) {
            if (!Simplifier.contains(exponent, v -> v.getName().equals(n))) {
                continue;
            }
            Optional<ComplexNumber> value;
            try {
                Expression<F> slope = Differentiator.derivative(exponent, n, structure);
                value = Simplifier.contains(slope, v -> structure.getConstant(v.getName()).isEmpty())
                    ? Optional.empty() : Simplifier.approximation(slope);
            } catch (RuntimeException e) {
                continue;
            }
            if (value.isEmpty()) {
                continue;
            }
            double sr = value.get().getReal().doubleValue();
            double si = value.get().getImaginary().doubleValue();
            // slope ln(b) / (2 π i), which must be an integer
            double pr = sr * lr - si * li;
            double pi = sr * li + si * lr;
            double k = pi / (2 * Math.PI);
            if (Math.abs(pr) < 1e-12 && Math.abs(k - Math.rint(k)) < 1e-12 && Math.rint(k) != 0) {
                exponent = Simplifier.substitute(exponent, n, new Value<>(Simplifier.integer(0, structure)));
            }
        }
        return exponent;
    }

    /**
     * The values of the variable for which {@code left = right}, of which the terms have square roots of it, like
     * {@code √(x + 5) + √x = 5}: one such term {@code t} is taken to one side, {@code t = r}, and both sides are
     * squared, {@code t² = r²}, in which that root is gone, and which is solved in the same way, until there are no
     * roots left. This is done if more than one term has a root, or the other terms have the variable too, and there are no
     * more than two roots: of three, squaring makes products of them, which don't go. Or if a term is a product of two roots. Its solutions are those of the equation, and maybe others, of {@code t = -r}, so each is checked in
     * the equation itself: {@code √(x + 5) + √x = 5} gives {@code x = 4}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Equation_solving#Radical_equations">Wikipedia: Equation solving,
     * Radical equations</a>
     */
    private Optional<List<Expression<E>>> rootsSquared(Expression<E> left, Expression<E> right) {
        List<Expression<E>> terms = new ArrayList<>();
        terms(simplified(new BinaryOperation<>(SUBTRACTION, left, right)), false, terms);
        Optional<Expression<E>> withRoot = terms.stream().filter(this::hasRoot).findFirst();
        long withRoots = terms.stream().filter(this::hasRoot).count();
        Set<Expression<E>> distinct = new HashSet<>();
        terms.forEach(term -> roots(term, distinct));
        if (distinct.size() > 2) {
            // squaring makes products of them, and the roots don't go: √a + √b + √c = d
            return Optional.empty();
        }
        // one root, of which the other terms don't have the variable, is isolated, and squared, by isolated; but not a
        // product of roots, like √(2 x + 3) √(x - 1) = 5
        Set<Expression<E>> inTerm = new HashSet<>();
        withRoot.ifPresent(term -> roots(term, inTerm));
        if (withRoots == 0 || roots > MAX_ROOTS
            || (withRoots == 1 && inTerm.size() < 2 && terms.stream().filter(term -> term != withRoot.get()).noneMatch(this::hasVariable))) {
            return Optional.empty();
        }
        // t = r, of the other terms
        Expression<E> rest = zero();
        for (Expression<E> term : terms) {
            if (term != withRoot.get()) {
                rest = new BinaryOperation<>(SUBTRACTION, rest, term);
            }
        }
        Expression<E> t = withRoot.get();
        roots++;
        List<Expression<E>> candidates;
        try {
            candidates = solve(simplified(new BinaryOperation<>(MULTIPLICATION, t, t)), simplified(new BinaryOperation<>(MULTIPLICATION, rest, rest)));
        } catch (RuntimeException e) {
            return Optional.empty();
        } finally {
            roots--;
        }
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> candidate : candidates) {
            if (!different(Simplifier.substitute(left, variable, candidate), Simplifier.substitute(right, variable, candidate))) {
                result.add(candidate);
            }
        }
        return Optional.of(result);
    }

    /**
     * How often both sides were squared, in {@link #rootsSquared}, and at most. Our choice.
     */
    private int roots = 0;
    private static final int MAX_ROOTS = 3;

    /**
     * The terms of a sum, negated if {@code negated}.
     */
    private void terms(Expression<E> expression, boolean negated, List<Expression<E>> result) {
        if (expression instanceof BinaryOperation<E> binary && !(expression instanceof IntPowerOperation<E>)
            && (binary.getOperator() == ADDITION || binary.getOperator() == SUBTRACTION)) {
            terms(binary.getLeft(), negated, result);
            terms(binary.getRight(), negated != (binary.getOperator() == SUBTRACTION), result);
        } else if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == NEGATION) {
            terms(unary.getOperand(), !negated, result);
        } else {
            result.add(negated ? new UnaryOperation<>(NEGATION, expression) : expression);
        }
    }

    /**
     * Collects the square roots of expressions with the variable.
     */
    private void roots(Expression<E> expression, Set<Expression<E>> result) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == SQRT && hasVariable(unary.getOperand())) {
                result.add(unary);
            }
            roots(unary.getOperand(), result);
        } else if (expression instanceof BinaryOperation<E> binary) {
            roots(binary.getLeft(), result);
            roots(binary.getRight(), result);
        }
    }

    /**
     * Whether the expression has a square root of the variable, of an expression with it.
     */
    private boolean hasRoot(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            return (unary.getOperator() == SQRT && hasVariable(unary.getOperand())) || hasRoot(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return hasRoot(binary.getLeft()) || hasRoot(binary.getRight());
        }
        return false;
    }

    /**
     * Whether two expressions have values, and those are not the same: exactly, or, of numbers that are not exact, like
     * real numbers, not even close.
     */
    private boolean different(Expression<E> a, Expression<E> b) {
        try {
            E left = simplified(a).eval();
            E right = simplified(b).eval();
            if (left.equals(right)) {
                return false;
            }
            if (left instanceof Scalar<?> l && right instanceof Scalar<?> r) {
                double x = l.doubleValue();
                double y = r.doubleValue();
                return Math.abs(x - y) > 1e-9 * Math.max(1, Math.max(Math.abs(x), Math.abs(y)));
            }
            return true;
        } catch (RuntimeException noValue) {
            // like with other variables: generically a solution
            return false;
        }
    }

    /**
     * The values of the variable for which {@code expression}, which has it, is {@code value}, which doesn't: by taking
     * from the expression what can be taken, and doing the inverse of it to the value, and if what is left can't be
     * solved like that, with the Lambert W function, like {@code x ln(x) = ln(4)}, which is what {@code exp(x ln(x)) = 4}
     * is, of {@code x^x = 4}.
     */
    private List<Expression<E>> isolated(Expression<E> expression, Expression<E> value, RuntimeException unsolvable) {
        try {
            return isolatedDirectly(expression, value, unsolvable);
        } catch (RuntimeException e) {
            Optional<List<Expression<E>>> lambert = lambertW(new BinaryOperation<>(SUBTRACTION, expression, value));
            if (lambert.isPresent()) {
                return lambert.get();
            }
            throw e;
        }
    }

    private List<Expression<E>> isolatedDirectly(Expression<E> expression, Expression<E> value, RuntimeException unsolvable) {
        if (expression instanceof Variable<E> v && v.getName().equals(variable)) {
            return List.of(simplified(value));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            Expression<E> u = unary.getOperand();
            AlgebraicUnaryOperator operator = unary.getOperator();
            if (operator == NEGATION) {
                return isolated(u, new UnaryOperation<>(NEGATION, value), unsolvable);
            }
            if (operator == SQRT) {
                return negative(value) ? List.of() : squared(u, value);
            }
            if (operator == EXP) {
                if (negative(value) || isZero(value) || zeroNumber(value)) {
                    return List.of();
                }
                // of complex numbers, exp has the period 2 π i: u = ln(c) + 2 π i n
                Optional<Expression<E>> period = imaginaryPeriod();
                UnaryOperator<Expression<E>> periodic = ln -> period.isPresent() ? new BinaryOperation<>(ADDITION, ln, period.get()) : ln;
                return simplest(
                    () -> isolated(u, periodic.apply(new UnaryOperation<>(LN, value)), unsolvable),
                    () -> isolated(u, periodic.apply(logarithm(value).orElseGet(() -> new UnaryOperation<>(LN, value))), unsolvable));
            }
            if (operator == SINH && imaginaryPeriod().isEmpty() && structure.getSupportedUnaryOperators().containsAll(List.of(LN, SQRT))) {
                // asinh(c) = ln(c + √(c² + 1)); of complex numbers there are more, which are found with exponentials
                return isolated(u, new UnaryOperation<>(LN, new BinaryOperation<>(ADDITION, value,
                    new UnaryOperation<>(SQRT, new BinaryOperation<>(ADDITION, new IntPowerOperation<>(value, number(2)), number(1))))), unsolvable);
            }
            if (operator == COSH && structure instanceof ScalarField<?, ?> && structure.getSupportedUnaryOperators().containsAll(List.of(LN, SQRT))) {
                // ±acosh(c) = ±ln(c + √(c² - 1)), if c ≥ 1
                OptionalDouble c = value(value);
                if (c.isPresent() && c.getAsDouble() < 1) {
                    return List.of();
                }
                Expression<E> acosh = new UnaryOperation<>(LN, new BinaryOperation<>(ADDITION, value,
                    new UnaryOperation<>(SQRT, new BinaryOperation<>(SUBTRACTION, new IntPowerOperation<>(value, number(2)), number(1)))));
                return plusMinus(u, simplified(acosh), unsolvable);
            }
            if (operator == LN) {
                return isolated(u, new UnaryOperation<>(EXP, value), unsolvable);
            }
            if (operator == ATAN || operator == ASIN || operator == ACOS) {
                // the inverse, if the value is in the range of it: atan(u) = c, if |c| < π / 2, is u = tan(c)
                OptionalDouble c = value(value);
                if (c.isPresent()) {
                    double v = c.getAsDouble();
                    boolean outside = switch ((BasicAlgebraicUnaryOperator) operator) {
                        case ATAN -> Math.abs(v) >= Math.PI / 2;
                        case ASIN -> Math.abs(v) > Math.PI / 2;
                        default -> v < 0 || v > Math.PI;
                    };
                    if (outside && structure instanceof ScalarField<?, ?>) {
                        return List.of();
                    }
                }
                AlgebraicUnaryOperator inverse = operator == ATAN ? TAN : operator == ASIN ? SIN : COS;
                return isolated(u, new UnaryOperation<>(inverse, value), unsolvable);
            }
            if (operator == SIN || operator == COS) {
                if (outsideUnit(value)) {
                    return List.of();
                }
                // sin: asin(c) + 2 π n and π - asin(c) + 2 π n, cos: ±acos(c) + 2 π n
                Optional<Expression<E>> pi = pi();
                if (pi.isEmpty()) {
                    throw unsolvable;
                }
                Expression<E> period = new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, two(), pi.get()), integer());
                Expression<E> principal = new UnaryOperation<>(operator == SIN ? ASIN : ACOS, value);
                Expression<E> other = operator == SIN
                    ? new BinaryOperation<>(SUBTRACTION, pi.get(), principal)
                    : new UnaryOperation<>(NEGATION, principal);
                List<Expression<E>> result = new ArrayList<>();
                for (Expression<E> angle : List.of(principal, other)) {
                    Expression<E> simplified = simplified(angle);
                    // the same, also if they differ by a period, like π and -π of cos(x) = -1
                    if (result.stream().noneMatch(r -> r.equals(simplified) || samePeriod(r, simplified))) {
                        result.add(simplified);
                    }
                }
                List<Expression<E>> solutions = new ArrayList<>();
                for (Expression<E> angle : result) {
                    solutions.addAll(isolated(u, new BinaryOperation<>(ADDITION, angle, period), unsolvable));
                }
                return solutions;
            }
            if (operator == TAN) {
                Optional<Expression<E>> pi = pi();
                if (pi.isEmpty()) {
                    throw unsolvable;
                }
                return isolated(u, new BinaryOperation<>(ADDITION, new UnaryOperation<>(ATAN, value), new BinaryOperation<>(MULTIPLICATION, pi.get(), integer())), unsolvable);
            }
            throw unsolvable;
        }
        if (expression instanceof FunctionApplication<E> abs && abs.getFunction() == BasicFunction.ABS && structure instanceof ScalarField<?, ?>) {
            // |u| = c: u = ±c, if c isn't negative
            return negative(value) ? List.of() : plusMinus(abs.getArgument(), simplified(value), unsolvable);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            Expression<E> a = binary.getLeft();
            Expression<E> b = binary.getRight();
            boolean inA = hasVariable(a);
            boolean inB = hasVariable(b);
            AlgebraicBinaryOperator operator = binary.getOperator();
            if (operator == ADDITION && inA != inB) {
                return inA ? isolated(a, new BinaryOperation<>(SUBTRACTION, value, b), unsolvable) : isolated(b, new BinaryOperation<>(SUBTRACTION, value, a), unsolvable);
            }
            if (operator == SUBTRACTION && inA != inB) {
                return inA ? isolated(a, new BinaryOperation<>(ADDITION, value, b), unsolvable) : isolated(b, new BinaryOperation<>(SUBTRACTION, a, value), unsolvable);
            }
            if ((operator == ADDITION || operator == SUBTRACTION) && inA && inB) {
                // like x ln(2) + x ln(3) = c: a polynomial, maybe
                try {
                    return Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, expression, value), variable, structure);
                } catch (Simplifier.NotPolynomialException notPolynomial) {
                    throw unsolvable;
                }
            }
            if (Simplifier.isMultiplication(operator, structure)) {
                if (inA && inB) {
                    if (isZero(value)) {
                        List<Expression<E>> result = new ArrayList<>(solve(a, zero()));
                        result.addAll(solve(b, zero()));
                        return result;
                    }
                    throw unsolvable;
                }
                return inA ? isolated(a, new BinaryOperation<>(DIVISION, value, b), unsolvable) : isolated(b, new BinaryOperation<>(DIVISION, value, a), unsolvable);
            }
            if (operator == DIVISION) {
                if (!inB) {
                    return isolated(a, new BinaryOperation<>(MULTIPLICATION, value, b), unsolvable);
                }
                if (isZero(value)) {
                    // the numerator is zero, where the denominator isn't
                    return inA ? solve(a, zero()) : List.of();
                }
                if (!inA) {
                    return isolated(b, new BinaryOperation<>(DIVISION, a, value), unsolvable);
                }
                throw unsolvable;
            }
            if (binary instanceof IntPowerOperation<E> || operator == POWER) {
                if (!inA) {
                    // aᵘ = c: u = ln(c) / ln(a), or the integer k for which aᵏ is c
                    if (negative(value) || isZero(value) || zeroNumber(value)) {
                        return List.of();
                    }
                    // of complex numbers, aᵘ = exp(u ln(a)) has the periods 2 π i n / ln(a)
                    Optional<Expression<E>> period = imaginaryPeriod();
                    Expression<E> lnValue = logarithm(value).orElseGet(() -> new UnaryOperation<>(LN, value));
                    Expression<E> lnBase = logarithm(a).orElseGet(() -> new UnaryOperation<>(LN, a));
                    OptionalDouble base = realValue(a);
                    OptionalDouble power = realValue(value);
                    if (base.isPresent() && power.isPresent() && base.getAsDouble() > 0 && power.getAsDouble() > 0) {
                        long k = Math.round(Math.log(power.getAsDouble()) / Math.log(base.getAsDouble()));
                        Expression<E> exponent = simplified(number(k));
                        if (simplified(new BinaryOperation<>(POWER, a, exponent)).equals(simplified(value))) {
                            return isolated(b, period.isPresent()
                                ? new BinaryOperation<>(ADDITION, exponent, new BinaryOperation<>(DIVISION, period.get(), lnBase))
                                : exponent, unsolvable);
                        }
                    }
                    UnaryOperator<Expression<E>> periodic = ln -> period.isPresent() ? new BinaryOperation<>(ADDITION, ln, period.get()) : ln;
                    return simplest(
                        () -> isolated(b, new BinaryOperation<>(DIVISION, periodic.apply(new UnaryOperation<>(LN, value)), new UnaryOperation<>(LN, a)), unsolvable),
                        () -> isolated(b, new BinaryOperation<>(DIVISION, periodic.apply(lnValue), lnBase), unsolvable));
                }
                if (!inB) {
                    Optional<long[]> fraction = fraction(b);
                    if (fraction.isPresent()) {
                        return fractionalPower(a, fraction.get()[0], fraction.get()[1], value, unsolvable);
                    }
                    // uᵏ = c: u is one of the values of y for which yᵏ = c
                    String y = fresh("y");
                    Variable<E> unknown = new Variable<>(y, () -> {
                        throw new IllegalStateException("No value for " + y);
                    });
                    Expression<E> power = binary instanceof IntPowerOperation<E> ? new IntPowerOperation<>(unknown, b) : new BinaryOperation<>(POWER, unknown, b);
                    List<Expression<E>> result = new ArrayList<>();
                    for (Expression<E> root : Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, power, value), y, structure)) {
                        result.addAll(isolated(a, root, unsolvable));
                    }
                    return result;
                }
            }
        }
        throw unsolvable;
    }

    /**
     * The largest denominator of an exponent that {@link #fraction} finds: our choice.
     */
    private static final int MAX_DENOMINATOR = 24;

    /**
     * The exponent as a fraction {@code p / q}, with {@code q > 1}, if it is one (with {@code q} at most
     * {@link #MAX_DENOMINATOR}).
     */
    private Optional<long[]> fraction(Expression<E> exponent) {
        if (hasVariable(exponent)) {
            return Optional.empty();
        }
        Optional<ComplexNumber> approximation = Simplifier.approximation(exponent);
        if (approximation.isEmpty() || approximation.get().getImaginary().doubleValue() != 0) {
            return Optional.empty();
        }
        double v = approximation.get().getReal().doubleValue();
        if (v == Math.rint(v)) {
            return Optional.empty();
        }
        for (long q = 2; q <= MAX_DENOMINATOR; q++) {
            double p = v * q;
            if (Math.abs(p - Math.rint(p)) < 1e-12 && BigInteger.valueOf(Math.round(p)).gcd(BigInteger.valueOf(q)).equals(BigInteger.ONE)) {
                return Optional.of(new long[]{Math.round(p), q});
            }
        }
        return Optional.empty();
    }

    /**
     * {@code u^(p / q) = c}: with {@code w = u^(1 / q)}, the principal root, {@code wᵖ = c} and {@code u = w^q}. Of the
     * values of {@code w}, those that are principal roots: of real numbers, those that are not negative (a negative
     * number has no such power), and of complex numbers, those with an argument larger than {@code -π / q}, and not
     * larger than {@code π / q}. So {@code x^(2 / 3) = 4} is {@code x = 8}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Principal_value_of_complex_roots">Wikipedia: nth root, Principal value of complex roots</a>
     */
    private List<Expression<E>> fractionalPower(Expression<E> u, long p, long q, Expression<E> value, RuntimeException unsolvable) {
        String y = fresh("y");
        Variable<E> unknown = new Variable<>(y, () -> {
            throw new IllegalStateException("No value for " + y);
        });
        Expression<E> power = p < 0
            ? new BinaryOperation<>(DIVISION, number(1), new IntPowerOperation<>(unknown, number(-p)))
            : new IntPowerOperation<>(unknown, number(p));
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> w : Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, power, value), y, structure)) {
            if (principal(w, q).orElseThrow(() -> unsolvable)) {
                result.addAll(isolated(u, new IntPowerOperation<>(w, number(q)), unsolvable));
            }
        }
        return result;
    }

    /**
     * Whether {@code w} is a principal {@code q}-th root, {@code u^(1 / q)} of some {@code u}: of real numbers, if it is
     * not negative (a negative number has no such power), and of complex numbers, if its argument is larger than
     * {@code -π / q}, and not larger than {@code π / q}. Empty if it has no value.
     */
    private Optional<Boolean> principal(Expression<E> w, long q) {
        Optional<ComplexNumber> approximation = Simplifier.approximation(w);
        if (approximation.isEmpty()) {
            return Optional.empty();
        }
        double re = approximation.get().getReal().doubleValue();
        double im = approximation.get().getImaginary().doubleValue();
        double argument = Math.atan2(im, re);
        double limit = Math.PI / q;
        return Optional.of(structure instanceof ScalarField<?, ?>
            ? re >= -1e-12
            : argument > -limit + 1e-12 && argument <= limit + 1e-12);
    }

    /**
     * The values of the variable for which the expression is zero, if it has the variable only in powers
     * {@code x^(p / q)} of it, and in {@code √x}: with {@code t = x^(1 / L)}, for {@code L} the least common multiple of
     * the denominators {@code q}, they are {@code t^(p L / q)}, integer powers, as {@code t} is the principal root. So
     * it is a rational function of {@code t}, and of its zeros those that are principal roots, see {@link #principal},
     * give {@code x = t^L}: {@code x^(1 / 3) + x^(2 / 3) = 6} is {@code t + t² = 6}, so {@code t = 2}, as {@code -3}
     * is negative, and {@code x = 8}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>, the same idea
     */
    private Optional<List<Expression<E>>> fractionalPowers(Expression<E> expression, RuntimeException unsolvable) {
        List<long[]> exponents = new ArrayList<>();
        if (!exponents(expression, exponents) || exponents.stream().allMatch(e -> e[1] == 1)) {
            return Optional.empty();
        }
        long l = 1;
        for (long[] exponent : exponents) {
            l = IntegerUtils.lcm(l, exponent[1]);
        }
        if (l > MAX_DENOMINATOR) {
            return Optional.empty();
        }
        String t = fresh("t");
        Variable<E> unknown = new Variable<>(t, () -> {
            throw new IllegalStateException("No value for " + t);
        });
        Expression<E> rational = withPowers(expression, unknown, l);
        if (hasDivision(rational)) {
            rational = Simplifier.together(rational, structure);
        }
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> root : Simplifier.zeros(rational, t, structure)) {
            Optional<Boolean> principal = principal(root, l);
            if (principal.isEmpty()) {
                return Optional.empty();
            }
            if (principal.get()) {
                Expression<E> x = simplified(new IntPowerOperation<>(root, number(l)));
                if (!result.contains(x)) {
                    result.add(x);
                }
            }
        }
        return Optional.of(result);
    }

    /**
     * The largest base of which {@link #primeBases} looks for the prime factors, by trial division: our choice.
     */
    private static final long MAX_PRIME_BASE = 1L << 31;

    /**
     * The values of the variable for which the expression is zero, if it has the variable only in powers
     * {@code a^(c x + d)} of positive rational numbers {@code a}, with integers {@code c}, of which the bases together
     * have one or two primes {@code p} and {@code q}. Each base is a product of powers of those, so each power is
     * {@code a^d (p^i q^j)ˣ}. If the exponents {@code (i, j)} of the powers are on one line, in the direction of
     * {@code d}, each is {@code k d + m n}, for integers {@code k} and {@code m}, with {@code n} of which the determinant
     * with {@code d} is 1, so each power is {@code a^d tᵏ wᵐ}, with {@code t = (p^d₀ q^d₁)ˣ} and {@code w = (p^n₀ q^n₁)ˣ}.
     * If every term has the same {@code m}, it is {@code wᵐ} times a rational function of {@code t}, of which the zeros
     * are solved for {@code t}, and then {@code (p^d₀ q^d₁)ˣ = t} for {@code x}, with a base larger than 1:
     * {@code 4ˣ + 6ˣ = 2 · 9ˣ} is {@code 1 + t - 2 t² = 0}, with {@code t = (3 / 2)ˣ}, so {@code t = 1}, as
     * {@code t = -1 / 2} has no {@code x}, and {@code x = 0}, and {@code 9ˣ + 12ˣ = 2 · 16ˣ} is in {@code t = (4 / 3)ˣ}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Homogeneous_polynomial">Wikipedia: Homogeneous polynomial</a>
     */
    private Optional<List<Expression<E>>> primeBases(Expression<E> expression, RuntimeException unsolvable) {
        List<BinaryOperation<E>> powers = new ArrayList<>();
        if (!exponentialPowers(expression, powers) || powers.isEmpty()) {
            return Optional.empty();
        }
        // of each power, the base as powers of primes, and c
        List<Map<Long, Long>> factors = new ArrayList<>();
        List<Long> cs = new ArrayList<>();
        SortedSet<Long> primes = new TreeSet<>();
        for (BinaryOperation<E> power : powers) {
            Optional<RationalNumber> base = power.getLeft() instanceof Value<E> value ? simplifier.rational(value.getValue()) : Optional.empty();
            Optional<Expression<E>[]> linear = linear(power.getRight());
            if (base.isEmpty() || base.get().signum() <= 0 || linear.isEmpty()) {
                return Optional.empty();
            }
            OptionalDouble c = realValue(linear.get()[0]);
            if (c.isEmpty() || c.getAsDouble() != Math.rint(c.getAsDouble()) || c.getAsDouble() == 0 || Math.abs(c.getAsDouble()) > MAX_POWER * MAX_POWER) {
                return Optional.empty();
            }
            Map<Long, Long> f = new TreeMap<>();
            if (!primeFactors(base.get().getNumerator(), 1, f) || !primeFactors(base.get().getDenominator(), -1, f)) {
                return Optional.empty();
            }
            primes.addAll(f.keySet());
            factors.add(f);
            cs.add((long) c.getAsDouble());
        }
        if (primes.isEmpty() || primes.size() > 2) {
            return Optional.empty();
        }
        long p = primes.last();
        long q = primes.first();
        // the exponents of each power, of p and q, times c
        long[][] w = new long[powers.size()][];
        for (int k = 0; k < powers.size(); k++) {
            w[k] = new long[] {cs.get(k) * factors.get(k).getOrDefault(p, 0L), primes.size() == 1 ? 0 : cs.get(k) * factors.get(k).getOrDefault(q, 0L)};
        }
        // the direction d of their differences, if they are all on one line, primitive
        long[] d = null;
        for (long[] v : w) {
            long[] difference = {v[0] - w[0][0], v[1] - w[0][1]};
            if (difference[0] == 0 && difference[1] == 0) {
                continue;
            }
            if (d == null) {
                long g = IntegerUtils.gcd(difference[0], difference[1]);
                d = new long[] {difference[0] / g, difference[1] / g};
            } else if (d[0] * difference[1] - d[1] * difference[0] != 0) {
                return Optional.empty();
            }
        }
        if (d == null) {
            long g = IntegerUtils.gcd(w[0][0], w[0][1]);
            d = new long[] {w[0][0] / g, w[0][1] / g};
        }
        // t = (p^d₀ q^d₁)ˣ, with a base larger than 1
        if (d[0] * Math.log(p) + d[1] * Math.log(q) < 0) {
            d = new long[] {-d[0], -d[1]};
        }
        // n, with d₀ n₁ - d₁ n₀ = 1, so that each exponent is k d + m n, for integers k and m
        IntegerUtils.ExtendedGcd bezout = IntegerUtils.extendedGcd(d[0], d[1]);
        long[] n = {-bezout.y(), bezout.x()};
        String t = fresh("t");
        String z = fresh("w");
        Variable<E> unknown = new Variable<>(t, () -> {
            throw new IllegalStateException("No value for " + t);
        });
        Variable<E> other = new Variable<>(z, () -> {
            throw new IllegalStateException("No value for " + z);
        });
        Map<Expression<E>, Expression<E>> replacements = new IdentityHashMap<>();
        long degree = 0;
        for (int k = 0; k < powers.size(); k++) {
            long kk = w[k][0] * n[1] - w[k][1] * n[0];
            degree = d[0] * w[k][1] - d[1] * w[k][0];
            Expression<E> offset = linear(powers.get(k).getRight()).get()[1];
            Expression<E> replacement = new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(POWER, powers.get(k).getLeft(), offset),
                new BinaryOperation<>(MULTIPLICATION, integerPower(unknown, kk), integerPower(other, degree)));
            replacements.put(powers.get(k), replacement);
        }
        Expression<E> replaced = replacedPowers(expression, replacements);
        // homogeneous: without w, if divided by wᵐ
        Expression<E> divided = Simplifier.together(new BinaryOperation<>(DIVISION, replaced, integerPower(other, degree)), structure);
        if (Simplifier.contains(divided, v -> v.getName().equals(z))) {
            return Optional.empty();
        }
        Expression<E> base = new BinaryOperation<>(MULTIPLICATION, rationalPower(p, d[0]), rationalPower(q, primes.size() == 1 ? 0 : d[1]));
        Expression<E> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> root : Simplifier.zeros(divided, t, structure)) {
            for (Expression<E> solution : isolated(new BinaryOperation<>(POWER, base, x), root, unsolvable)) {
                if (!result.contains(solution)) {
                    result.add(solution);
                }
            }
        }
        return Optional.of(result);
    }

    /**
     * {@code pᵏ}, as a number, or a fraction if {@code k} is negative.
     */
    private Expression<E> rationalPower(long p, long k) {
        BigInteger power = BigInteger.valueOf(p).pow((int) Math.abs(k));
        Expression<E> value = new Value<>(simplifier.integer(power));
        return k < 0 ? new BinaryOperation<>(DIVISION, number(1), value) : value;
    }

    private Expression<E> integerPower(Variable<E> v, long k) {
        if (k == 0) {
            return number(1);
        }
        return k < 0 ? new BinaryOperation<>(DIVISION, number(1), new IntPowerOperation<>(v, number(-k))) : new IntPowerOperation<>(v, number(k));
    }

    /**
     * The powers {@code aᵘ} in the expression with the variable in {@code u} and not in {@code a}: false if it has the
     * variable in something else.
     */
    private boolean exponentialPowers(Expression<E> expression, List<BinaryOperation<E>> powers) {
        if (!hasVariable(expression)) {
            return true;
        }
        if (expression instanceof BinaryOperation<E> power && !(power instanceof IntPowerOperation<E>) && power.getOperator() == POWER) {
            if (hasVariable(power.getLeft())) {
                return false;
            }
            powers.add(power);
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == NEGATION) {
            return exponentialPowers(unary.getOperand(), powers);
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return exponentialPowers(power.getLeft(), powers);
        }
        if (expression instanceof BinaryOperation<E> binary && binary.getOperator() != POWER) {
            return exponentialPowers(binary.getLeft(), powers) && exponentialPowers(binary.getRight(), powers);
        }
        return false;
    }

    private Expression<E> replacedPowers(Expression<E> expression, Map<Expression<E>, Expression<E>> replacements) {
        Expression<E> replacement = replacements.get(expression);
        if (replacement != null) {
            return replacement;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), replacedPowers(unary.getOperand(), replacements));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(replacedPowers(power.getLeft(), replacements), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), replacedPowers(binary.getLeft(), replacements), replacedPowers(binary.getRight(), replacements));
        }
        return expression;
    }

    /**
     * The prime factors of {@code n}, by trial division, with their exponents times {@code sign} added to the factors:
     * false if {@code n} is larger than {@link #MAX_PRIME_BASE}.
     */
    private static boolean primeFactors(BigInteger n, long sign, Map<Long, Long> factors) {
        if (n.bitLength() > 62 || n.longValue() > MAX_PRIME_BASE) {
            return false;
        }
        long m = n.longValue();
        for (long d = 2; d * d <= m; d++) {
            while (m % d == 0) {
                factors.merge(d, sign, Long::sum);
                m /= d;
            }
        }
        if (m > 1) {
            factors.merge(m, sign, Long::sum);
        }
        factors.values().removeIf(e -> e == 0);
        return true;
    }

    /**
     * The exponents {@code p / q} of the powers of the variable in the expression, as {@code {p, q}}: false if it has the
     * variable in something else.
     */
    private boolean exponents(Expression<E> expression, List<long[]> exponents) {
        if (isVariable(expression)) {
            exponents.add(new long[] {1, 1});
            return true;
        }
        if (!hasVariable(expression)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == SQRT && isVariable(unary.getOperand())) {
            exponents.add(new long[] {1, 2});
            return true;
        }
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && isVariable(power.getLeft()) && !hasVariable(power.getRight())) {
            Optional<long[]> fraction = fraction(power.getRight());
            if (fraction.isPresent()) {
                exponents.add(fraction.get());
                return true;
            }
            OptionalDouble k = realValue(power.getRight());
            if (k.isPresent() && k.getAsDouble() == Math.rint(k.getAsDouble()) && Math.abs(k.getAsDouble()) <= 1000) {
                exponents.add(new long[] {(long) k.getAsDouble(), 1});
                return true;
            }
            return false;
        }
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == NEGATION) {
            return exponents(unary.getOperand(), exponents);
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return exponents(power.getLeft(), exponents);
        }
        if (expression instanceof BinaryOperation<E> binary && binary.getOperator() != POWER) {
            return exponents(binary.getLeft(), exponents) && exponents(binary.getRight(), exponents);
        }
        return false;
    }

    /**
     * The expression with its powers {@code x^(p / q)} of the variable written as {@code t^(p l / q)}.
     */
    private Expression<E> withPowers(Expression<E> expression, Variable<E> t, long l) {
        if (!hasVariable(expression)) {
            return expression;
        }
        List<long[]> exponent = new ArrayList<>();
        if (isVariable(expression) || (expression instanceof UnaryOperation<E> unary && unary.getOperator() == SQRT && isVariable(unary.getOperand()))
            || (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER) && isVariable(power.getLeft()))) {
            exponents(expression, exponent);
            long k = exponent.get(0)[0] * (l / exponent.get(0)[1]);
            return k < 0
                ? new BinaryOperation<>(DIVISION, number(1), new IntPowerOperation<>(t, number(-k)))
                : new IntPowerOperation<>(t, number(k));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), withPowers(unary.getOperand(), t, l));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(withPowers(power.getLeft(), t, l), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), withPowers(binary.getLeft(), t, l), withPowers(binary.getRight(), t, l));
        }
        return expression;
    }

    /**
     * Of the solutions with logarithms as they are ({@code ln(12)}), and with logarithms of primes, which may cancel
     * ({@code ln(8) / ln(2)} is {@code 3 ln(2) / ln(2)}, so {@code 3}), those with the fewest logarithms, the first if
     * that is a tie.
     */
    private List<Expression<E>> simplest(Supplier<List<Expression<E>>> plain, Supplier<List<Expression<E>>> primes) {
        List<Expression<E>> first = plain.get();
        List<Expression<E>> second;
        try {
            second = primes.get();
        } catch (RuntimeException e) {
            return first;
        }
        return logarithms(second) < logarithms(first) ? second : first;
    }

    private static <F extends AlgebraicElement<F>> int logarithms(List<Expression<F>> expressions) {
        return expressions.stream().mapToInt(Solver::logarithms).sum();
    }

    private static <F extends AlgebraicElement<F>> int logarithms(Expression<F> expression) {
        if (expression instanceof UnaryOperation<F> unary) {
            return (unary.getOperator() == LN ? 1 : 0) + logarithms(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<F> binary) {
            return logarithms(binary.getLeft()) + logarithms(binary.getRight());
        }
        return 0;
    }

    /**
     * The values of the variable for which {@code u = -c} or {@code u = c}, once if {@code c} is zero.
     */
    private List<Expression<E>> plusMinus(Expression<E> u, Expression<E> c, RuntimeException unsolvable) {
        List<Expression<E>> result = new ArrayList<>(isolated(u, new UnaryOperation<>(NEGATION, c), unsolvable));
        if (!isZero(c)) {
            for (Expression<E> solution : isolated(u, c, unsolvable)) {
                if (!result.contains(solution)) {
                    result.add(solution);
                }
            }
        }
        return result;
    }

    /**
     * The term with the integer variable last, as is usual: {@code π / 6 + 2 π n}, not {@code 2 π n + π / 6}. And with
     * a positive period, as {@code n} is any integer: {@code ln(2) + 2 π i n}, not {@code ln(2) - 2 π i n}.
     */
    private Expression<E> periodLast(Expression<E> found) {
        if (integers.isEmpty()) {
            return found;
        }
        Expression<E> solution = positivePeriod(found);
        String n = integers.get(0);
        if (!linear(solution, n)) {
            return solution;
        }
        try {
            // the value for n = 0, and then the rest, which has n
            Expression<E> constant = simplified(Simplifier.substitute(solution, n, zero()));
            Expression<E> period = simplified(new BinaryOperation<>(SUBTRACTION, solution, constant));
            if (Simplifier.contains(constant, v -> v.getName().equals(n)) || !Simplifier.contains(period, v -> v.getName().equals(n))) {
                return solution;
            }
            if (constant instanceof Value<E> c && Simplifier.isZero(c.getValue(), structure)) {
                return period;
            }
            return period instanceof UnaryOperation<E> negation && negation.getOperator() == NEGATION
                ? new BinaryOperation<>(SUBTRACTION, constant, negation.getOperand())
                : new BinaryOperation<>(ADDITION, constant, period);
        } catch (RuntimeException e) {
            return solution;
        }
    }

    /**
     * The solution with {@code -n} for the integer {@code n}, if its period, the difference of its values for
     * {@code n = 1} and {@code n = 0}, is negative: of which the imaginary part is negative, or, if that is zero, the
     * real part.
     */
    private Expression<E> positivePeriod(Expression<E> solution) {
        String n = integers.get(0);
        if (!linear(solution, n)) {
            return solution;
        }
        try {
            Optional<ComplexNumber> one = Simplifier.approximation(Simplifier.substitute(solution, n, number(1)));
            Optional<ComplexNumber> zero = Simplifier.approximation(Simplifier.substitute(solution, n, zero()));
            if (one.isEmpty() || zero.isEmpty()) {
                return solution;
            }
            double re = one.get().getReal().doubleValue() - zero.get().getReal().doubleValue();
            double im = one.get().getImaginary().doubleValue() - zero.get().getImaginary().doubleValue();
            boolean negative = Math.abs(im) > 1e-12 ? im < 0 : re < -1e-12;
            return negative ? simplified(Simplifier.substitute(solution, n, new UnaryOperation<>(NEGATION, integer()))) : solution;
        } catch (RuntimeException e) {
            return solution;
        }
    }

    /**
     * Whether the expression has the integer {@code n}, and is linear in it, like {@code ln(2) + 2 π i n}, and not like
     * {@code Wₙ(1)}.
     */
    private boolean linear(Expression<E> expression, String n) {
        Predicate<Variable<?>> isN = v -> v.getName().equals(n);
        if (!Simplifier.contains(expression, isN)) {
            return false;
        }
        try {
            return !Simplifier.contains(Differentiator.derivative(expression, n, structure), isN);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Whether the two angles are numbers that differ by a multiple of {@code 2 π}.
     */
    private boolean samePeriod(Expression<E> a, Expression<E> b) {
        OptionalDouble x = realValue(a);
        OptionalDouble y = realValue(b);
        if (x.isEmpty() || y.isEmpty()) {
            return false;
        }
        double turns = (x.getAsDouble() - y.getAsDouble()) / (2 * Math.PI);
        return Math.abs(turns - Math.rint(turns)) < 1e-12;
    }

    private boolean hasVariable(Expression<E> expression) {
        return Simplifier.contains(expression, v -> v.getName().equals(variable));
    }

    /**
     * The variable that is any integer.
     */
    private Variable<E> integer() {
        if (integers.isEmpty()) {
            integers.add(INTEGERS.stream()
                .filter(n -> !n.equals(variable) && !names.contains(n))
                .findFirst()
                .orElseGet(() -> fresh("n")));
        }
        // one is enough for all solutions, as they are a union
        String name = integers.get(0);
        return new Variable<>(name, () -> {
            throw new IllegalStateException(name + " is any integer");
        });
    }

    private String fresh(String prefix) {
        for (int i = 1; ; i++) {
            String name = prefix + i;
            if (!name.equals(variable) && !names.contains(name) && !integers.contains(name)) {
                return name;
            }
        }
    }

    /**
     * Of complex numbers (that are not real ones), {@code 2 π i n}, the periods of {@code exp}, for any integer
     * {@code n}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponential_function#Complex_plane">Wikipedia: Exponential function, complex plane</a>
     */
    @SuppressWarnings("unchecked")
    private Optional<Expression<E>> imaginaryPeriod() {
        if (structure instanceof ScalarField<?, ?> || !(structure instanceof AbstractComplexNumbers<?, ?, ?, ?> complexNumbers) || pi().isEmpty()) {
            return Optional.empty();
        }
        Expression<E> i = new Value<>((E) complexNumbers.i());
        return Optional.of(new BinaryOperation<>(MULTIPLICATION, new BinaryOperation<>(MULTIPLICATION, two(), pi().get()),
            new BinaryOperation<>(MULTIPLICATION, i, integer())));
    }

    /**
     * The solutions if the expression has the arcsine and the arccosine of the same argument, with
     * {@code acos(u) = π / 2 - asin(u)}, which is true for all {@code u} of which they have a value, also of complex
     * numbers, with their principal values. So {@code asin(x) = acos(x)} is {@code asin(x) = π / 4}, and
     * {@code asin(x) + acos(x) = x} is {@code π / 2 = x}, which is not a solution of real numbers, as
     * {@code asin(π / 2)} has no real value.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Relationships_among_the_inverse_trigonometric_functions">Wikipedia: Inverse trigonometric functions, Relationships</a>
     */
    private Optional<List<Expression<E>>> inverseCosines(Expression<E> difference) {
        Optional<Expression<E>> pi = pi();
        if (pi.isEmpty()) {
            return Optional.empty();
        }
        Set<Expression<E>> sines = new HashSet<>();
        Set<Expression<E>> cosines = new HashSet<>();
        inverseSinesAndCosines(difference, sines, cosines);
        cosines.retainAll(sines);
        if (cosines.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> replaced = difference;
        for (Expression<E> u : cosines) {
            replaced = Integrator.replace(replaced, new UnaryOperation<>(ACOS, u),
                new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(DIVISION, pi.get(), two()), new UnaryOperation<>(ASIN, u)));
        }
        Expression<E> simplified = simplified(replaced);
        if (!hasVariable(simplified)) {
            // like asin(x) - acos(x) + π / 2 - 2 asin(x)
            return isZero(simplified) ? Optional.empty() : Optional.of(List.of());
        }
        try {
            List<Expression<E>> result = new ArrayList<>();
            for (Expression<E> solution : solveOtherwise(simplified, zero())) {
                // of real numbers, only if the arcsine of it has a value
                if (!(structure instanceof ScalarField<?, ?>) || cosines.stream().allMatch(u -> {
                    OptionalDouble value = value(Simplifier.substitute(u, variable, solution));
                    return value.isEmpty() || Math.abs(value.getAsDouble()) <= 1 + 1e-12;
                })) {
                    result.add(solution);
                }
            }
            return Optional.of(result);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private void inverseSinesAndCosines(Expression<E> expression, Set<Expression<E>> sines, Set<Expression<E>> cosines) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (hasVariable(unary.getOperand()) && unary.getOperator() == ASIN) {
                sines.add(unary.getOperand());
            }
            if (hasVariable(unary.getOperand()) && unary.getOperator() == ACOS) {
                cosines.add(unary.getOperand());
            }
            inverseSinesAndCosines(unary.getOperand(), sines, cosines);
        } else if (expression instanceof BinaryOperation<E> binary) {
            inverseSinesAndCosines(binary.getLeft(), sines, cosines);
            inverseSinesAndCosines(binary.getRight(), sines, cosines);
        } else if (expression instanceof FunctionApplication<E> application) {
            inverseSinesAndCosines(application.getArgument(), sines, cosines);
        }
    }

    private Optional<Expression<E>> pi() {
        return structure.getConstant("pi").map(value -> new Variable<>("pi", () -> value));
    }

    private Expression<E> zero() {
        return simplified(new BinaryOperation<>(SUBTRACTION, two(), two()));
    }

    private Expression<E> two() {
        return number(2);
    }

    /**
     * An integer, exactly, also in structures in which a parsed one may not be, like real numbers when they are parsed as
     * rounded.
     */
    private Expression<E> number(long n) {
        return new Value<>(simplifier.integer(BigInteger.valueOf(n)));
    }

    private Expression<E> simplified(Expression<E> expression) {
        return Simplifier.simplify(expression, structure);
    }

    /**
     * The value of an expression without variables, as a double, if it has one.
     */
    private OptionalDouble value(Expression<E> expression) {
        if (Simplifier.contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return OptionalDouble.empty();
        }
        try {
            return simplified(expression).eval() instanceof Scalar<?> scalar ? OptionalDouble.of(scalar.doubleValue()) : OptionalDouble.empty();
        } catch (RuntimeException e) {
            return OptionalDouble.empty();
        }
    }

    /**
     * The value of the expression as a double, if it is a real number: also if it is a complex number of which the
     * imaginary part is zero, unlike {@link #value}, which is for the real numbers of a {@link ScalarField}, of which
     * the signs matter.
     */
    private OptionalDouble realValue(Expression<E> expression) {
        OptionalDouble value = value(expression);
        if (value.isPresent() || Simplifier.contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return value;
        }
        try {
            return simplified(expression).eval() instanceof AbstractComplexNumber<?, ?, ?, ?> complex && complex.getImaginary().isZero()
                ? OptionalDouble.of(complex.getReal().doubleValue()) : OptionalDouble.empty();
        } catch (RuntimeException e) {
            return OptionalDouble.empty();
        }
    }

    private boolean negative(Expression<E> expression) {
        OptionalDouble value = value(expression);
        return value.isPresent() && value.getAsDouble() < 0;
    }

    private boolean isZero(Expression<E> expression) {
        OptionalDouble value = realValue(expression);
        return value.isPresent() && value.getAsDouble() == 0;
    }

    /**
     * Whether the expression is a number that is zero, also if it is a complex number: from its approximation.
     */
    private boolean zeroNumber(Expression<E> expression) {
        if (Simplifier.contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return false;
        }
        Optional<ComplexNumber> approximation = Simplifier.approximation(simplified(expression));
        return approximation.isPresent() && approximation.get().abs().doubleValue() < 1e-12;
    }

    private boolean outsideUnit(Expression<E> expression) {
        OptionalDouble value = value(expression);
        return value.isPresent() && Math.abs(value.getAsDouble()) > 1;
    }

    /**
     * From small to large, if their values can be compared, like those of real numbers, and complex numbers by their
     * real parts first, and then by their imaginary parts, like {@code Sort} of Mathematica does. By their
     * {@link Simplifier#approximation approximations}, if all have one, which, unlike their exact values, are calculated
     * quickly, also of roots of algebraic numbers of a high degree. The maps are by identity, as the hash codes of
     * algebraic numbers are those of their minimal polynomials, which take long to calculate.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <F extends AlgebraicElement<F>> void sort(List<Expression<F>> zeros) {
        Map<Expression<F>, ComplexNumber> approximations = new IdentityHashMap<>();
        for (Expression<F> zero : zeros) {
            Simplifier.approximation(zero).ifPresent(a -> approximations.put(zero, a));
        }
        if (approximations.size() == zeros.size()) {
            zeros.sort(Comparator.<Expression<F>>comparingDouble(z -> approximations.get(z).getReal().doubleValue())
                .thenComparingDouble(z -> approximations.get(z).getImaginary().doubleValue()));
            return;
        }
        try {
            Map<Expression<F>, Comparable> values = new IdentityHashMap<>();
            Map<Expression<F>, double[]> complex = new IdentityHashMap<>();
            for (Expression<F> zero : zeros) {
                F value = zero.eval();
                if (value instanceof Comparable comparable) {
                    values.put(zero, comparable);
                } else if (value instanceof AbstractComplexNumber<?, ?, ?, ?> c) {
                    complex.put(zero, new double[] {c.getReal().doubleValue(), c.getImaginary().doubleValue()});
                } else {
                    return;
                }
            }
            if (complex.isEmpty()) {
                zeros.sort((a, b) -> values.get(a).compareTo(values.get(b)));
            } else if (values.isEmpty()) {
                zeros.sort(Comparator.<Expression<F>>comparingDouble(z -> complex.get(z)[0]).thenComparingDouble(z -> complex.get(z)[1]));
            }
        } catch (RuntimeException e) {
            // not comparable
        }
    }

    static <F extends AlgebraicElement<F>> void variables(Expression<F> expression, AlgebraicStructure<F> structure, Set<String> result) {
        if (expression instanceof Variable<F> variable) {
            if (structure.getConstant(variable.getName()).isEmpty()) {
                result.add(variable.getName());
            }
        } else if (expression instanceof BinaryOperation<F> binary) {
            variables(binary.getLeft(), structure, result);
            variables(binary.getRight(), structure, result);
        } else if (expression instanceof UnaryOperation<F> unary) {
            variables(unary.getOperand(), structure, result);
        } else if (expression instanceof FunctionApplication<F> application) {
            variables(application.getArgument(), structure, result);
        }
    }
}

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
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.ScalarField;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.operators.BasicFunction;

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
     * @since 1.1
     */
    public record SystemSolutions<E extends AlgebraicElement<E>>(List<List<Equation<E>>> solutions, List<String> variables) {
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
        // the other names are parameters, after the variables, so lowest in the order
        List<String> names = new ArrayList<>(variables);
        SortedSet<String> parameters = new TreeSet<>();
        for (Equation<F> equation : equations) {
            variables(equation.left(), structure, parameters);
            variables(equation.right(), structure, parameters);
        }
        parameters.removeAll(variables);
        names.addAll(parameters);
        List<MultivariatePolynomial> polynomials = new ArrayList<>();
        List<Expression<F>> differences = new ArrayList<>();
        for (Equation<F> equation : equations) {
            Expression<F> difference = new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right());
            differences.add(difference);
            Expression<F> together = Simplifier.together(difference, structure);
            Expression<F> numerator = together instanceof BinaryOperation<F> fraction && fraction.getOperator() == DIVISION ? fraction.getLeft() : together;
            polynomials.add(Simplifier.multivariate(numerator, names, structure)
                .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + equation + ": it is not a polynomial with rational coefficients in " + names)));
        }
        List<Variable<F>> unknowns = names.stream()
            .map(name -> new Variable<F>(name, () -> {
                throw new IllegalStateException("No value for " + name);
            }))
            .toList();
        List<Case<F>> cases = components(polynomials, variables.size(), names, unknowns, structure, 0);
        List<List<Equation<F>>> result = new ArrayList<>();
        for (Case<F> c : cases) {
            if (!differences.stream().allMatch(d -> vanishes(substitute(d, c.values()), structure))) {
                continue;
            }
            List<Equation<F>> solution = new ArrayList<>();
            // the variables, and the parameters that have values in this case, or an equation that was not solved
            for (int v = 0; v < names.size(); v++) {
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
        // without the special cases of others, like {x = 0, z = 0} of {z = 0}
        List<List<Equation<F>>> general = result.stream()
            .filter(solution -> result.stream().noneMatch(other -> other != solution && specialCase(solution, other)))
            .collect(Collectors.toCollection(ArrayList::new));
        // the generic solutions first, then those for values of the parameters
        general.sort(Comparator.<List<Equation<F>>>comparingLong(solution -> solution.stream()
                .filter(e -> e.left() instanceof Variable<F> v && parameters.contains(v.getName()))
                .count())
            .thenComparing(Solver::compare));
        return new SystemSolutions<>(List.copyOf(general), variables);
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
     * Whether the solution is a special case of the other: if the other has fewer equations, all of the solution, of
     * which the values are numbers.
     */
    private static <F extends AlgebraicElement<F>> boolean specialCase(List<Equation<F>> solution, List<Equation<F>> other) {
        return other.size() < solution.size() && solution.containsAll(other)
            && other.stream().noneMatch(e -> Simplifier.contains(e.right(), v -> true));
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
                int v = Groebner.leadingVariable(p);
                if (v >= variables) {
                    continue;
                }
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
     * Whether the expression is zero: exactly, or, if it is a number that is not exact, close to it, or, if it has
     * other variables, generically. Not if it has no value, like when a denominator is zero.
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
        try {
            F value = simplified.eval();
            if (value instanceof Scalar<?> scalar) {
                return Math.abs(scalar.doubleValue()) < 1e-9;
            }
            return Simplifier.isZero(value, structure);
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
        Solver<F> solver = new Solver<>(structure, variable, names);
        List<Expression<F>> zeros = new ArrayList<>();
        for (Expression<F> found : solver.solve(equation.left(), equation.right())) {
            Expression<F> zero = solver.periodLast(found);
            if (!zeros.contains(zero)) {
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
        return new Solutions<>(List.copyOf(result), List.copyOf(solver.integers));
    }

    /**
     * The values of the variable for which left is right.
     */
    private List<Expression<E>> solve(Expression<E> left, Expression<E> right) {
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
            Optional<List<Expression<E>>> roots = rootsSquared(left, right);
            if (roots.isPresent()) {
                return roots.get();
            }
            if (!hasVariable(right)) {
                return isolated(left, right, notPolynomial);
            }
            if (!hasVariable(left)) {
                return isolated(right, left, notPolynomial);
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
        for (Expression<E> form : forms) {
            Optional<List<Expression<E>>> result = substitutedIn(form, unsolvable);
            if (result.isPresent()) {
                return result;
            }
        }
        if (structure.getSupportedUnaryOperators().containsAll(List.of(SIN, COS, TAN))) {
            return tangent(Simplifier.trigExpand(expression, structure), unsolvable);
        }
        return Optional.empty();
    }

    /**
     * The largest prime that a base is divided by, to write its logarithm as one of primes. Our choice, to keep that
     * cheap: what is left is a factor of which the logarithm is taken itself.
     */
    private static final int MAX_PRIME = 10_000;

    /**
     * The expression with powers {@code aᵘ} of which the exponent has the variable, and the base not, written as
     * {@code exp(u ln(a))}, and of a rational base with the logarithms of its prime factors: {@code ln(4)} is
     * {@code 2 ln(2)}, so that {@code 4ˣ} is {@code exp(2 x ln(2))}, which is {@code exp(x ln(2))²}, see
     * {@link #power(UnaryOperation, UnaryOperation)}: powers with a common base.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation#Powers_via_logarithms">Wikipedia: Exponentiation, Powers
     * via logarithms</a>
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm,
     * Product, quotient, power, and root</a>
     */
    private Expression<E> exponentials(Expression<E> expression) {
        if (!hasVariable(expression)) {
            return expression;
        }
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && !hasVariable(power.getLeft()) && hasVariable(power.getRight())) {
            Optional<Expression<E>> ln = logarithm(power.getLeft());
            if (ln.isPresent()) {
                return new UnaryOperation<>(EXP, new BinaryOperation<>(MULTIPLICATION, exponentials(power.getRight()), ln.get()));
            }
            return expression;
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(exponentials(power.getLeft()), power.getRight());
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), exponentials(unary.getOperand()));
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), exponentials(binary.getLeft()), exponentials(binary.getRight()));
        }
        return expression;
    }

    /**
     * The logarithm of a positive number, of a rational one as a sum of the logarithms of its prime factors, like
     * {@code 2 ln(2) - ln(3)} of {@code 4 / 3}.
     */
    private Optional<Expression<E>> logarithm(Expression<E> number) {
        OptionalDouble value = value(number);
        if (value.isEmpty() || value.getAsDouble() <= 0) {
            return Optional.empty();
        }
        Optional<BigInteger[]> rational = Optional.empty();
        try {
            rational = simplifier.rational(simplified(number).eval());
        } catch (RuntimeException e) {
            // not a number
        }
        if (rational.isEmpty()) {
            return Optional.of(new UnaryOperation<>(LN, number));
        }
        Map<BigInteger, Long> exponents = new TreeMap<>();
        primes(rational.get()[0], 1, exponents);
        primes(rational.get()[1], -1, exponents);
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
     * {@code x ln(2) = (x - 1) ln(3)} of {@code 2ˣ = 3ˣ⁻¹}, that may be solved as polynomials.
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
        try {
            return Optional.of(Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, l.get(), r.get()), variable, structure));
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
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
            List<Expression<E>> result = new ArrayList<>();
            for (Expression<E> root : Simplifier.zeros(polynomial, y, structure)) {
                result.addAll(isolated(kernel, root, unsolvable));
            }
            return Optional.of(result);
        }
        return Optional.empty();
    }

    /**
     * The expression with the even powers of {@code f(u)} written with {@code g(u)}: {@code f(u)²ᵏ = (1 - g(u)²)ᵏ}, by
     * {@code sin²u + cos²u = 1}.
     */
    private Expression<E> squares(Expression<E> expression, AlgebraicUnaryOperator f, AlgebraicUnaryOperator g) {
        if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && power.getLeft() instanceof UnaryOperation<E> base && base.getOperator() == f) {
            OptionalDouble k = value(power.getRight());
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
        OptionalDouble k = value(quotient);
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
     * The values of the variable for which {@code left = right}, of which the terms have square roots of it, like
     * {@code √(x + 5) + √x = 5}: one such term {@code t} is taken to one side, {@code t = r}, and both sides are
     * squared, {@code t² = r²}, in which that root is gone, and which is solved in the same way, until there are no
     * roots left. This is done if more than one term has a root, or the other terms have the variable too, and there are no
     * more than two roots: of three, squaring makes products of them, which don't go. Its solutions are those of the equation, and maybe others, of {@code t = -r}, so each is checked in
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
        // one root, of which the other terms don't have the variable, is isolated, and squared, by isolated
        if (withRoots == 0 || roots > MAX_ROOTS
            || (withRoots == 1 && terms.stream().filter(term -> term != withRoot.get()).noneMatch(this::hasVariable))) {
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
     * from the expression what can be taken, and doing the inverse of it to the value.
     */
    private List<Expression<E>> isolated(Expression<E> expression, Expression<E> value, RuntimeException unsolvable) {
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
                if (negative(value) || isZero(value)) {
                    return List.of();
                }
                return simplest(
                    () -> isolated(u, new UnaryOperation<>(LN, value), unsolvable),
                    () -> isolated(u, logarithm(value).orElseGet(() -> new UnaryOperation<>(LN, value)), unsolvable));
            }
            if (operator == SINH && structure.getSupportedUnaryOperators().containsAll(List.of(LN, SQRT))) {
                // asinh(c) = ln(c + √(c² + 1))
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
                    if (result.stream().noneMatch(r -> r.equals(simplified))) {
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
                    if (negative(value) || isZero(value)) {
                        return List.of();
                    }
                    OptionalDouble base = value(a);
                    OptionalDouble power = value(value);
                    if (base.isPresent() && power.isPresent()) {
                        long k = Math.round(Math.log(power.getAsDouble()) / Math.log(base.getAsDouble()));
                        Expression<E> exponent = simplified(number(k));
                        if (simplified(new BinaryOperation<>(POWER, a, exponent)).equals(simplified(value))) {
                            return isolated(b, exponent, unsolvable);
                        }
                    }
                    Expression<E> lnValue = logarithm(value).orElseGet(() -> new UnaryOperation<>(LN, value));
                    Expression<E> lnBase = logarithm(a).orElseGet(() -> new UnaryOperation<>(LN, a));
                    return simplest(
                        () -> isolated(b, new BinaryOperation<>(DIVISION, new UnaryOperation<>(LN, value), new UnaryOperation<>(LN, a)), unsolvable),
                        () -> isolated(b, new BinaryOperation<>(DIVISION, lnValue, lnBase), unsolvable));
                }
                if (!inB) {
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
     * The term with the integer variable last, as is usual: {@code π / 6 + 2 π n}, not {@code 2 π n + π / 6}.
     */
    private Expression<E> periodLast(Expression<E> solution) {
        if (integers.isEmpty() || !(solution instanceof BinaryOperation<E> sum) || sum instanceof IntPowerOperation<E>) {
            return solution;
        }
        Predicate<Variable<?>> isInteger = v -> integers.contains(v.getName());
        if (!Simplifier.contains(sum.getLeft(), isInteger) || Simplifier.contains(sum.getRight(), isInteger)) {
            return solution;
        }
        if (sum.getOperator() == ADDITION) {
            return new BinaryOperation<>(ADDITION, sum.getRight(), sum.getLeft());
        }
        if (sum.getOperator() == SUBTRACTION) {
            return new BinaryOperation<>(ADDITION, new UnaryOperation<>(NEGATION, sum.getRight()), sum.getLeft());
        }
        return solution;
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

    private boolean negative(Expression<E> expression) {
        OptionalDouble value = value(expression);
        return value.isPresent() && value.getAsDouble() < 0;
    }

    private boolean isZero(Expression<E> expression) {
        OptionalDouble value = value(expression);
        return value.isPresent() && value.getAsDouble() == 0;
    }

    private boolean outsideUnit(Expression<E> expression) {
        OptionalDouble value = value(expression);
        return value.isPresent() && Math.abs(value.getAsDouble()) > 1;
    }

    /**
     * From small to large, if their values can be compared, like those of real numbers, and complex numbers by their
     * real parts first, and then by their imaginary parts, like {@code Sort} of Mathematica does.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <F extends AlgebraicElement<F>> void sort(List<Expression<F>> zeros) {
        try {
            Map<Expression<F>, Comparable> values = new HashMap<>();
            Map<Expression<F>, double[]> complex = new HashMap<>();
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

    private static <F extends AlgebraicElement<F>> void variables(Expression<F> expression, AlgebraicStructure<F> structure, Set<String> result) {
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

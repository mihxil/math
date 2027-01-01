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

import java.util.*;
import java.util.function.Predicate;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.operators.AlgebraicUnaryOperator;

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
 * real solutions are given, so {@code x^2 = -1} has none.
 * <p>
 * Other variables can be coefficients, like in {@code a x^2 + b x + c = 0}, of which the solutions are those of the
 * quadratic formula, or in {@code x^2 = y}. Then whether a solution is real can't be known, and it is assumed that the
 * coefficient of the highest power isn't zero, like Mathematica does: it gives the generic solutions.
 * <p>
 * Other equations are solved by taking the functions from the side with the variable, by applying their inverses to
 * the other side, like {@code exp(x) = 2}, which is {@code x = ln(2)}, or {@code sqrt(x) = 2}, which is {@code x = 4}.
 * Periodic functions have infinitely many solutions, which are given with a variable that is any integer, like
 * Mathematica does: {@code sin(x) = 0} has the solutions {@code x = 2 π n} and {@code x = π + 2 π n}, with
 * {@code n ∈ ℤ}. A product is zero if one of its factors is, so {@code x sin(x) = 0} has {@code x = 0} too.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/Solve.html">Wolfram Language: Solve</a>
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

    private final AlgebraicStructure<E> structure;
    private final String variable;
    private final Set<String> names;
    private final List<String> integers = new ArrayList<>();

    private Solver(AlgebraicStructure<E> structure, String variable, Set<String> names) {
        this.structure = structure;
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
            Expression<E> factored = Simplifier.factor(new BinaryOperation<>(SUBTRACTION, left, right), structure);
            return isolated(factored, zero(), notPolynomial);
        }
    }

    /**
     * The values of the variable for which {@code √u = v}: those for which {@code u = v²}, of which those for which
     * {@code v} is negative are solutions of {@code -√u = v} instead.
     */
    private List<Expression<E>> squared(Expression<E> u, Expression<E> v) {
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> solution : solve(u, new BinaryOperation<>(MULTIPLICATION, v, v))) {
            if (!negative(Simplifier.substitute(v, variable, solution))) {
                result.add(solution);
            }
        }
        return result;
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
                return negative(value) ? List.of() : isolated(u, new BinaryOperation<>(MULTIPLICATION, value, value), unsolvable);
            }
            if (operator == EXP) {
                return negative(value) || isZero(value) ? List.of() : isolated(u, new UnaryOperation<>(LN, value), unsolvable);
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
                        Expression<E> exponent = simplified(AST.parse(Long.toString(k), structure));
                        if (simplified(new BinaryOperation<>(POWER, a, exponent)).equals(simplified(value))) {
                            return isolated(b, exponent, unsolvable);
                        }
                    }
                    return isolated(b, new BinaryOperation<>(DIVISION, new UnaryOperation<>(LN, value), new UnaryOperation<>(LN, a)), unsolvable);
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
        return AST.parse("2", structure);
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

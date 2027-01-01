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

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumber;
import org.meeuw.math.arithmetic.ast.*;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.SUBTRACTION;

/**
 * Solves {@link Equation equations} in one variable, exactly, like {@code Solve} of Mathematica: {@code x^2 = 5} has
 * the solutions {@code x = -√5} and {@code x = √5}.
 * <p>
 * The solutions are the zeros of {@code left - right}: those of the factors of its numerator, as
 * {@link Simplifier#factor} makes them, but not those of its denominator. In a structure in which square roots are exact,
 * like {@code ℚ̄}, those factors are of degree 1 where their roots can be written with roots, so also {@code x^2 = -1}
 * has solutions, {@code x = -i} and {@code x = i}, and {@code x^3 = 2} three. Of real numbers, factors of degree 2 are
 * solved with the quadratic formula, and those like {@code a xⁿ + c} with {@code n}-th roots, and only real solutions
 * are given, so {@code x^2 = -1} has none.
 * <p>
 * Other variables can be coefficients, like in {@code a x^2 + b x + c = 0}, of which the solutions are those of the
 * quadratic formula, or in {@code x^2 = y}. Then whether a solution is real can't be known, and it is assumed that the
 * coefficient of the highest power isn't zero, like Mathematica does: it gives the generic solutions.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/Solve.html">Wolfram Language: Solve</a>
 * @since 1.1
 */
public final class Solver {

    private Solver() {
    }

    /**
     * The solutions of the equation for its one variable, see {@link #solve(Equation, String, AlgebraicStructure)}.
     *
     * @throws IllegalArgumentException if it has no variable, or more than one
     */
    public static <E extends AlgebraicElement<E>> List<Equation<E>> solve(Equation<E> equation, AlgebraicStructure<E> structure) {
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
     * @throws UnsupportedOperationException if they can't be calculated exactly, like those of {@code x^5 = x + 1}, or those of {@code x^5 = x + a}
     */
    public static <E extends AlgebraicElement<E>> List<Equation<E>> solve(Equation<E> equation, String variable, AlgebraicStructure<E> structure) {
        Variable<E> x = new Variable<>(variable, () -> {
            throw new IllegalStateException("No value for " + variable);
        });
        List<Expression<E>> zeros = new ArrayList<>(Simplifier.zeros(new BinaryOperation<>(SUBTRACTION, equation.left(), equation.right()), variable, structure));
        sort(zeros);
        List<Equation<E>> result = new ArrayList<>();
        for (Expression<E> zero : zeros) {
            result.add(new Equation<>(x, zero));
        }
        return result;
    }

    /**
     * From small to large, if their values can be compared, like those of real numbers, and complex numbers by their
     * real parts first, and then by their imaginary parts, like {@code Sort} of Mathematica does.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <E extends AlgebraicElement<E>> void sort(List<Expression<E>> zeros) {
        try {
            Map<Expression<E>, Comparable> values = new HashMap<>();
            Map<Expression<E>, double[]> complex = new HashMap<>();
            for (Expression<E> zero : zeros) {
                E value = zero.eval();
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
                zeros.sort(Comparator.<Expression<E>>comparingDouble(z -> complex.get(z)[0]).thenComparingDouble(z -> complex.get(z)[1]));
            }
        } catch (RuntimeException e) {
            // not comparable
        }
    }

    private static <E extends AlgebraicElement<E>> void variables(Expression<E> expression, AlgebraicStructure<E> structure, Set<String> result) {
        if (expression instanceof Variable<E> variable) {
            if (structure.getConstant(variable.getName()).isEmpty()) {
                result.add(variable.getName());
            }
        } else if (expression instanceof BinaryOperation<E> binary) {
            variables(binary.getLeft(), structure, result);
            variables(binary.getRight(), structure, result);
        } else if (expression instanceof UnaryOperation<E> unary) {
            variables(unary.getOperand(), structure, result);
        } else if (expression instanceof FunctionApplication<E> application) {
            variables(application.getArgument(), structure, result);
        }
    }
}

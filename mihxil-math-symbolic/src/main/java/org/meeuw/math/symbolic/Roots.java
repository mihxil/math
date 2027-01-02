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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.arithmetic.ast.*;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.NEGATION;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.SQR;

/**
 * The values of the roots of polynomials, as complex numbers of doubles, for {@link Root}: all of them, by the method of
 * Durand and Kerner, with the real ones first, from small to large, as in {@code Root} of Mathematica, and then the
 * others, by their real parts, and then by their imaginary parts, which is our choice.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Durand%E2%80%93Kerner_method">Wikipedia: Durand–Kerner method</a>
 * @see <a href="https://reference.wolfram.com/language/ref/Root.html">Wolfram Language: Root</a>
 */
final class Roots {

    private static final int MAX_ITERATIONS = 1000;

    /**
     * How small the imaginary part of a root must be, relative to its size, to be a real root. Our choice.
     */
    private static final double REAL = 1e-9;

    private Roots() {
    }

    /**
     * The value of the root, if the coefficients of its polynomial have values, and it has that many roots.
     */
    static <E extends AlgebraicElement<E>> Optional<ComplexNumber> approximation(Root<E> root) {
        return coefficients(root.getPolynomial(), root.getRoot().getName())
            .map(Roots::roots)
            .filter(roots -> root.getIndex() <= roots.size())
            .map(roots -> {
                double[] z = roots.get(root.getIndex() - 1);
                return ComplexNumber.of(z[0], z[1]);
            });
    }

    /**
     * How many real roots the polynomial has, if the values of its coefficients are known, counted by the imaginary
     * parts of the approximations of all of them.
     */
    static <E extends AlgebraicElement<E>> Optional<Integer> realCount(Expression<E> polynomial, String variable) {
        return coefficients(polynomial, variable)
            .map(c -> (int) roots(c).stream().filter(Roots::isReal).count());
    }

    /**
     * The roots, of the polynomial with the coefficients as complex numbers {@code {re, im}}, from the constant term
     * up, in the order of {@link Root}.
     */
    static List<double[]> roots(double[][] coefficients) {
        int n = coefficients.length - 1;
        while (n > 0 && coefficients[n][0] == 0 && coefficients[n][1] == 0) {
            n--;
        }
        if (n < 1) {
            return List.of();
        }
        // monic
        double[][] c = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            c[i] = divide(coefficients[i], coefficients[n]);
        }
        double radius = 1;
        for (int i = 0; i < n; i++) {
            radius = Math.max(radius, 1 + Math.hypot(c[i][0], c[i][1]));
        }
        double[][] z = new double[n][];
        for (int k = 0; k < n; k++) {
            // not on a line, nor symmetric, so that complex roots of polynomials with real coefficients are found too
            double angle = 2 * Math.PI * k / n + 0.4;
            z[k] = new double[]{radius / 2 * Math.cos(angle), radius / 2 * Math.sin(angle)};
        }
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            double change = 0;
            for (int k = 0; k < n; k++) {
                double[] denominator = {1, 0};
                for (int j = 0; j < n; j++) {
                    if (j != k) {
                        denominator = multiply(denominator, new double[]{z[k][0] - z[j][0], z[k][1] - z[j][1]});
                    }
                }
                double[] step = divide(value(c, z[k]), denominator);
                if (!Double.isFinite(step[0]) || !Double.isFinite(step[1])) {
                    continue;
                }
                z[k] = new double[]{z[k][0] - step[0], z[k][1] - step[1]};
                change = Math.max(change, Math.hypot(step[0], step[1]) / Math.max(1, Math.hypot(z[k][0], z[k][1])));
            }
            if (change < 1e-15) {
                break;
            }
        }
        List<double[]> result = new ArrayList<>();
        for (double[] root : z) {
            result.add(isReal(root) ? new double[]{root[0], 0} : root);
        }
        result.sort(Comparator.<double[], Boolean>comparing(r -> !isReal(r))
            .thenComparing((a, b) -> Math.abs(a[0] - b[0]) <= REAL * Math.max(1, Math.abs(a[0])) ? 0 : Double.compare(a[0], b[0]))
            .thenComparing(r -> r[1]));
        return result;
    }

    private static boolean isReal(double[] z) {
        return Math.abs(z[1]) <= REAL * Math.max(1, Math.hypot(z[0], z[1]));
    }

    /**
     * The coefficients of a polynomial in the variable, as complex numbers {@code {re, im}} of doubles, from the
     * constant term up, if it is one of which the coefficients have {@link Simplifier#approximation approximations}.
     */
    static <E extends AlgebraicElement<E>> Optional<double[][]> coefficients(Expression<E> expression, String variable) {
        try {
            return Optional.ofNullable(polynomial(expression, variable));
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
    }

    private static <E extends AlgebraicElement<E>> double[][] polynomial(Expression<E> expression, String variable) {
        if (expression instanceof Variable<E> v && v.getName().equals(variable)) {
            return new double[][]{{0, 0}, {1, 0}};
        }
        if (!Simplifier.contains(expression, v -> v.getName().equals(variable))) {
            return Simplifier.approximation(expression)
                .map(c -> new double[][]{{c.getReal().doubleValue(), c.getImaginary().doubleValue()}})
                .orElse(null);
        }
        if (expression instanceof UnaryOperation<E> unary) {
            double[][] operand = polynomial(unary.getOperand(), variable);
            if (operand == null) {
                return null;
            }
            if (unary.getOperator() == NEGATION) {
                return scaled(operand, new double[]{-1, 0});
            }
            if (unary.getOperator() == SQR) {
                return times(operand, operand);
            }
            return null;
        }
        if (expression instanceof BinaryOperation<E> binary) {
            double[][] left = polynomial(binary.getLeft(), variable);
            if (left == null) {
                return null;
            }
            if (binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) {
                Optional<ComplexNumber> exponent = Simplifier.approximation(binary.getRight());
                if (exponent.isEmpty() || exponent.get().getImaginary().doubleValue() != 0) {
                    return null;
                }
                double e = exponent.get().getReal().doubleValue();
                if (e < 0 || e != Math.rint(e) || e > 1000) {
                    return null;
                }
                double[][] result = {{1, 0}};
                for (int i = 0; i < (int) e; i++) {
                    result = times(result, left);
                }
                return result;
            }
            double[][] right = polynomial(binary.getRight(), variable);
            if (right == null) {
                return null;
            }
            if (binary.getOperator() == ADDITION) {
                return plus(left, right, 1);
            }
            if (binary.getOperator() == SUBTRACTION) {
                return plus(left, right, -1);
            }
            if (binary.getOperator() == MULTIPLICATION || binary.getOperator() == OPERATION) {
                // the operation of a field of numbers, of which the polynomial is, is its multiplication, see Simplifier#isMultiplication
                return times(left, right);
            }
            if (binary.getOperator() == DIVISION && right.length == 1) {
                return scaled(left, divide(new double[]{1, 0}, right[0]));
            }
        }
        return null;
    }

    private static double[][] plus(double[][] a, double[][] b, int sign) {
        double[][] result = new double[Math.max(a.length, b.length)][];
        for (int i = 0; i < result.length; i++) {
            double[] x = i < a.length ? a[i] : new double[]{0, 0};
            double[] y = i < b.length ? b[i] : new double[]{0, 0};
            result[i] = new double[]{x[0] + sign * y[0], x[1] + sign * y[1]};
        }
        return result;
    }

    private static double[][] times(double[][] a, double[][] b) {
        double[][] result = new double[a.length + b.length - 1][];
        Arrays.setAll(result, i -> new double[]{0, 0});
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < b.length; j++) {
                double[] product = multiply(a[i], b[j]);
                result[i + j][0] += product[0];
                result[i + j][1] += product[1];
            }
        }
        return result;
    }

    private static double[][] scaled(double[][] a, double[] factor) {
        double[][] result = new double[a.length][];
        for (int i = 0; i < a.length; i++) {
            result[i] = multiply(a[i], factor);
        }
        return result;
    }

    private static double[] value(double[][] c, double[] z) {
        double[] result = {0, 0};
        for (int i = c.length - 1; i >= 0; i--) {
            result = multiply(result, z);
            result[0] += c[i][0];
            result[1] += c[i][1];
        }
        return result;
    }

    /**
     * The product of two complex numbers, as {@code {re, im}}.
     */
    static double[] multiply(double[] a, double[] b) {
        return new double[]{a[0] * b[0] - a[1] * b[1], a[0] * b[1] + a[1] * b[0]};
    }

    /**
     * The quotient of two complex numbers, as {@code {re, im}}.
     */
    static double[] divide(double[] a, double[] b) {
        double d = b[0] * b[0] + b[1] * b[1];
        return new double[]{(a[0] * b[0] + a[1] * b[1]) / d, (a[1] * b[0] - a[0] * b[1]) / d};
    }
}

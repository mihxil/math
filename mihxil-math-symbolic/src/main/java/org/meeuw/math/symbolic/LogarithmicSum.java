/*
 *  Copyright 2026 Michiel Meeuwissen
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

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.*;
import org.meeuw.math.arithmetic.ast.*;

/**
 * {@code ∫ a / f}, for an irreducible polynomial {@code f} with rational coefficients, and {@code a} of a lower degree,
 * as the {@link RootSum sum} of {@code c(α) ln(x - α)} over the roots {@code α} of {@code f}, with {@code c = a / f'},
 * which is a polynomial in {@code α} modulo {@code f}. Its derivative is {@link #getDerivative() a / f}, and it can be
 * evaluated for real numbers: with the roots of {@code f} found approximately, see {@link #eval()}. Instead of the
 * variable {@code x}, it may be of an expression {@code g}, after a substitution, like {@code tan(x / 2)}: then its
 * derivative to {@code g} is {@code a(g) / f(g)}.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/RootSum.html">Wolfram Language: RootSum</a>
 * @see <a href="https://en.wikipedia.org/wiki/Partial_fraction_decomposition#Residue_method">Wikipedia: Partial fraction
 * decomposition, Residue method</a>
 */
final class LogarithmicSum<E extends AlgebraicElement<E>> extends RootSum<E> {

    /**
     * How often the roots are improved, at most. Our choice.
     */
    private static final int MAX_ITERATIONS = 1000;

    /**
     * The relative uncertainty of the value, our estimate of how precisely the roots are found, in {@code double}s.
     */
    private static final double RELATIVE_UNCERTAINTY = 1e-12;

    /**
     * When the roots change less than this, they are found. Our choice, near the precision of a {@code double}.
     */
    private static final double CONVERGED = 1e-15;

    private final Polynomial<RationalNumber> f;
    private final Polynomial<RationalNumber> c;
    private final Expression<E> argument;
    private final Expression<E> derivative;

    /**
     * @param argument   what the logarithms are of, minus the root: the variable {@code x}, or an expression {@code g}
     * @param derivative its derivative to the argument, {@code a / f}, in the argument
     */
    LogarithmicSum(Variable<E> root, Expression<E> polynomial, Expression<E> summand,
                   Polynomial<RationalNumber> f, Polynomial<RationalNumber> c, Expression<E> argument, Expression<E> derivative) {
        super(root, polynomial, summand);
        this.f = f;
        this.c = c;
        this.argument = argument;
        this.derivative = derivative;
    }

    /**
     * Its derivative to its {@link #getArgument() argument}: {@code a / f}, of the argument.
     */
    Expression<E> getDerivative() {
        return derivative;
    }

    /**
     * What the logarithms are of, minus the root: {@code x}, or {@code g}.
     */
    Expression<E> getArgument() {
        return argument;
    }

    /**
     * This sum, with another root, polynomial and summand, in which the argument is replaced.
     */
    LogarithmicSum<E> with(Variable<E> root, Expression<E> polynomial, Expression<E> summand, Expression<E> target, Expression<E> replacement) {
        return new LogarithmicSum<>(root, polynomial, summand, f, c,
            Integrator.replace(argument, target, replacement), Integrator.replace(derivative, target, replacement));
    }

    /**
     * The real part of {@code Σ c(α) ln(x - α)}, which is its value, as the roots that are not real come in conjugate
     * pairs, and so do their terms. The roots are found in {@code double}s by the method of Durand and Kerner, and its
     * value is a {@link RealNumber}, with an uncertainty that we estimate.
     *
     * @throws UnsupportedOperationException if the variable is not an element of the {@link RealField}
     * @see <a href="https://en.wikipedia.org/wiki/Durand%E2%80%93Kerner_method">Wikipedia: Durand–Kerner method</a>
     */
    @SuppressWarnings("unchecked")
    @Override
    public E eval() {
        E value = argument.eval();
        if (!(value instanceof RealNumber real) || !(value.getStructure() instanceof RealField)) {
            throw new UnsupportedOperationException("Can't evaluate " + ExpressionFormatter.unicode(this) + " for " + value);
        }
        double xv = real.doubleValue();
        double[][] roots = roots();
        double sum = 0;
        double size = 0;
        for (double[] root : roots) {
            double[] coefficient = apply(c, root);
            // ln(x - α) = ln |x - α| + i arg(x - α)
            double re = xv - root[0];
            double im = -root[1];
            double[] ln = {Math.log(Math.hypot(re, im)), Math.atan2(im, re)};
            double[] term = multiply(coefficient, ln);
            sum += term[0];
            size += Math.hypot(term[0], term[1]);
        }
        return (E) DoubleElement.of(sum, RELATIVE_UNCERTAINTY * (size + 1));
    }

    /**
     * The roots of {@code f}, as pairs of their real and imaginary parts.
     */
    private double[][] roots() {
        int n = f.degree();
        double[] monic = new double[n + 1];
        RationalNumber leading = f.getLeadingCoefficient();
        for (int i = 0; i <= n; i++) {
            monic[i] = f.getCoefficient(i).dividedBy(leading).doubleValue();
        }
        double[][] roots = new double[n][];
        // the usual start: powers of a number that is neither real nor a root of unity
        double[] start = {0.4, 0.9};
        double[] power = {1, 0};
        for (int k = 0; k < n; k++) {
            roots[k] = power;
            power = multiply(power, start);
        }
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            double change = 0;
            for (int k = 0; k < n; k++) {
                double[] denominator = {1, 0};
                for (int j = 0; j < n; j++) {
                    if (j != k) {
                        denominator = multiply(denominator, new double[]{roots[k][0] - roots[j][0], roots[k][1] - roots[j][1]});
                    }
                }
                double[] step = divide(apply(monic, roots[k]), denominator);
                roots[k] = new double[]{roots[k][0] - step[0], roots[k][1] - step[1]};
                change = Math.max(change, Math.hypot(step[0], step[1]));
            }
            if (change < CONVERGED) {
                break;
            }
        }
        return roots;
    }

    private static double[] apply(Polynomial<RationalNumber> polynomial, double[] z) {
        double[] coefficients = new double[Math.max(polynomial.degree() + 1, 0)];
        for (int i = 0; i < coefficients.length; i++) {
            coefficients[i] = polynomial.getCoefficient(i).doubleValue();
        }
        return apply(coefficients, z);
    }

    private static double[] apply(double[] coefficients, double[] z) {
        double[] result = {0, 0};
        for (int i = coefficients.length - 1; i >= 0; i--) {
            result = multiply(result, z);
            result[0] += coefficients[i];
        }
        return result;
    }

    private static double[] multiply(double[] a, double[] b) {
        return new double[]{a[0] * b[0] - a[1] * b[1], a[0] * b[1] + a[1] * b[0]};
    }

    private static double[] divide(double[] a, double[] b) {
        double d = b[0] * b[0] + b[1] * b[1];
        return new double[]{(a[0] * b[0] + a[1] * b[1]) / d, (a[1] * b[0] - a[0] * b[1]) / d};
    }
}

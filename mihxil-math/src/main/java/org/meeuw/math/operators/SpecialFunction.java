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
package org.meeuw.math.operators;

import lombok.RequiredArgsConstructor;

import org.meeuw.math.DoubleUtils;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.OperationException;
import org.meeuw.math.text.TextUtils;

/**
 * Functions of real numbers that are not elementary: they can't be written with exponentials, logarithms and roots.
 * Those are the branches of the Lambert W function, which are needed to solve equations like {@code x eˣ = 1}, of which
 * the solution is {@code W(1)}.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 */
@RequiredArgsConstructor
public enum SpecialFunction implements GenericFunction {

    /**
     * The principal branch {@code W₀} of the Lambert W function, {@code W(x)}: the {@code w ≥ -1} with {@code w eʷ = x},
     * for {@code x ≥ -1/e}. {@code W(0) = 0}, {@code W(e) = 1}, and {@code W(-1/e) = -1}. Its name is {@code lambertw},
     * as in Mathematica's {@code ProductLog} it is {@code ProductLog[x]}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function">Wikipedia: Lambert W function</a>
     * @see <a href="https://mathworld.wolfram.com/LambertW-Function.html">MathWorld: Lambert W-Function</a>
     */
    LAMBERTW("W") {
        @Override
        double initial(double x) {
            if (x < -0.32) {
                return nearBranchPoint(x, 1);
            }
            if (x < Math.E) {
                return Math.log1p(x);
            }
            double ln = Math.log(x);
            return ln - Math.log(ln);
        }

        @Override
        boolean inDomain(double x) {
            return x >= -1 / Math.E;
        }
    },

    /**
     * The other real branch {@code W₋₁} of the Lambert W function: the {@code w ≤ -1} with {@code w eʷ = x}, for
     * {@code -1/e ≤ x < 0}. So {@code x eˣ = -1/4} has the solutions {@code W(-1/4)} and {@code W₋₁(-1/4)}. Its name is
     * {@code lambertwm1}, it is Mathematica's {@code ProductLog[-1, x]}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function">Wikipedia: Lambert W function</a>
     * @see <a href="https://mathworld.wolfram.com/LambertW-Function.html">MathWorld: Lambert W-Function</a>
     */
    LAMBERTWM1("W₋₁") {
        @Override
        double initial(double x) {
            if (x < -0.25) {
                return nearBranchPoint(x, -1);
            }
            double ln = Math.log(-x);
            return ln - Math.log(-ln);
        }

        @Override
        boolean inDomain(double x) {
            return x >= -1 / Math.E && x < 0;
        }
    };

    private static final int MAX_ITERATIONS = 100;

    private final String symbol;

    abstract double initial(double x);

    /**
     * Whether the function has a real value at {@code x}.
     */
    abstract boolean inDomain(double x);

    /**
     * The value at {@code x}, of doubles: by Halley's method, from an estimate. The estimate is our choice, and only
     * changes how many steps that takes: near {@code -1/e} it is {@code -1 + p - p²/3 + 11 p³/72}, with
     * {@code p = ±√(2 (e x + 1))}, for larger {@code x} {@code ln(1 + x)}, or {@code ln(x) - ln(ln(x))}.
     *
     * @throws OperationException if it has no real value at {@code x}
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Numerical_evaluation">Wikipedia: Lambert W function, Numerical evaluation</a>
     */
    public double applyAsDouble(double x) {
        if (!inDomain(x)) {
            throw new OperationException(symbol + "(" + x + ") is not a real number", symbol + "(" + x + ")");
        }
        if (x == 0 && this == LAMBERTW) {
            return 0;
        }
        double w = initial(x);
        if (Math.abs(w + 1) < 1e-8) {
            // the branch point, where Halley's method would divide by zero
            return w;
        }
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            double ew = Math.exp(w);
            double f = w * ew - x;
            double next = w - f / (ew * (w + 1) - (w + 2) * f / (2 * w + 2));
            if (!Double.isFinite(next)) {
                return w;
            }
            boolean converged = Math.abs(next - w) <= 4 * Math.ulp(w);
            w = next;
            if (converged) {
                break;
            }
        }
        return w;
    }

    /**
     * The derivative at {@code x}, of which the value is {@code w}: {@code W'(x) = W(x) / (x (1 + W(x)))}, or
     * {@code 1 / (eʷ (1 + w))}, which is {@code 1} at {@code 0} too.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Derivative">Wikipedia: Lambert W function, Derivative</a>
     */
    double derivative(double w) {
        return 1 / (Math.exp(w) * (1 + w));
    }

    /**
     * Of a {@link RealNumber}, with the uncertainty of its argument times the derivative, which is infinite at
     * {@code -1/e}.
     */
    @SuppressWarnings("unchecked")
    @Override
    public <T, R> R apply(T t) {
        if (t instanceof RealNumber real) {
            double x = real.doubleValue();
            double w = applyAsDouble(x);
            double uncertainty = Math.max(real.doubleUncertainty(), DoubleUtils.uncertaintyForDouble(x));
            return (R) DoubleElement.of(w, Math.max(DoubleUtils.uncertaintyForDouble(w), Math.abs(derivative(w)) * uncertainty));
        }
        throw new OperationException(symbol + " is only known of real numbers, not of " + t, stringify(String.valueOf(t)));
    }

    @Override
    public String stringify(String element) {
        return symbol + "(" + element + ")";
    }

    private static double nearBranchPoint(double x, int sign) {
        double p = sign * Math.sqrt(Math.max(0, 2 * (Math.E * x + 1)));
        return -1 + p - p * p / 3 + 11 * p * p * p / 72;
    }

    /**
     * The branch {@code k} of the Lambert W function of a complex number {@code z = re + im i}: the {@code w} of that
     * branch with {@code w eʷ = z}. {@code W₀} and {@code W₋₁} are {@link #LAMBERTW} and {@link #LAMBERTWM1}, where
     * those are real. The branch cuts are along the negative real numbers, and on them it is the limit from above, as
     * usual, also if the imaginary part is a negative zero.
     * <p>
     * It is calculated with Halley's method, like the real branches, from an estimate, which is our choice: near
     * {@code -1/e}, of {@code W₀}, and of {@code W₋₁} and {@code W₁} on the side of their cuts, the same series as of the
     * real branches, with {@code p = ±√(2 (e z + 1))}, of {@code W₀} of small {@code z} {@code ln(1 + z)}, and else
     * {@code L - ln(L)}, with {@code L = ln(z) + 2 π i k}. Then it is checked to be of the branch, with
     * {@code w + ln(w) = ln(z) + 2 π i k}, the logarithm of {@code w eʷ = z}, which is our calculation, and in which
     * {@code ln(w)} may also be taken with {@code -π} as the argument of a negative {@code w}, like the real values
     * of {@code W₋₁}, which are on the boundary of the branch. If it isn't, that equation is solved with Newton's
     * method, from {@code L - ln(L)}.
     *
     * @param k  the branch, {@code 0} of the principal one
     * @param re the real part of {@code z}
     * @param im the imaginary part of {@code z}
     * @return the real and the imaginary part of {@code Wₖ(z)}
     * @throws OperationException if {@code z} is {@code 0}, and {@code k} isn't, of which it is {@code -∞}, or if no
     *         value of the branch was found
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Elementary_properties,_branches_and_range">Wikipedia: Lambert W function, branches</a>
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Numerical_evaluation">Wikipedia: Lambert W function, Numerical evaluation</a>
     * @since 1.1
     */
    public static double[] lambertW(long k, double re, double im) {
        String written = "W" + (k == 0 ? "" : TextUtils.subscript(k)) + "(" + re + (im < 0 ? " - " : " + ") + Math.abs(im) + " i)";
        if (Double.isNaN(re) || Double.isNaN(im)) {
            throw new OperationException("No value of " + written, written);
        }
        // the limit from above, of the negative real numbers
        double imaginary = im == 0 ? 0.0 : im;
        if (re == 0 && imaginary == 0) {
            if (k == 0) {
                return new double[] {0, 0};
            }
            throw new OperationException(written + " is -∞", written);
        }
        if (imaginary == 0 && k == 0 && LAMBERTW.inDomain(re)) {
            return new double[] {LAMBERTW.applyAsDouble(re), 0};
        }
        if (imaginary == 0 && k == -1 && LAMBERTWM1.inDomain(re)) {
            return new double[] {LAMBERTWM1.applyAsDouble(re), 0};
        }
        Complex z = new Complex(re, imaginary);
        Complex logarithm = z.log().plus(new Complex(0, 2 * Math.PI * k));
        Complex w = halley(z, estimate(k, z, logarithm));
        if (w == null || !ofBranch(w, logarithm)) {
            w = newton(logarithm, logarithm.minus(logarithm.log()));
        }
        if (w == null || !ofBranch(w, logarithm)) {
            throw new OperationException("No value of " + written + " found", written);
        }
        return new double[] {w.re(), w.im()};
    }

    private static Complex estimate(long k, Complex z, Complex logarithm) {
        boolean nearBranchPoint = z.plus(new Complex(1 / Math.E, 0)).abs() < 0.3;
        if (nearBranchPoint && (k == 0 || (k == -1 && z.im() >= 0) || (k == 1 && z.im() < 0))) {
            Complex p = z.times(new Complex(2 * Math.E, 0)).plus(new Complex(2, 0)).sqrt();
            if (k != 0) {
                p = p.times(new Complex(-1, 0));
            }
            Complex p2 = p.times(p);
            return new Complex(-1, 0).plus(p).minus(p2.times(new Complex(1d / 3, 0))).plus(p2.times(p).times(new Complex(11d / 72, 0)));
        }
        if (k == 0 && z.abs() < 1 && z.re() > -0.5) {
            return z.plus(new Complex(1, 0)).log();
        }
        return logarithm.minus(logarithm.log());
    }

    /**
     * Halley's method for {@code w eʷ - z = 0}, or {@code null} if it doesn't converge.
     */
    private static Complex halley(Complex z, Complex initial) {
        Complex w = initial;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            Complex ew = w.exp();
            Complex f = w.times(ew).minus(z);
            Complex w1 = w.plus(new Complex(1, 0));
            Complex next = w.minus(f.divide(ew.times(w1).minus(w.plus(new Complex(2, 0)).times(f).divide(w1.times(new Complex(2, 0))))));
            if (!next.isFinite()) {
                return null;
            }
            boolean converged = next.minus(w).abs() <= 1e-15 * Math.max(1, next.abs());
            w = next;
            if (converged) {
                return w;
            }
        }
        return null;
    }

    /**
     * Newton's method for {@code w + ln(w) - L = 0}, of which the steps are {@code w (1 + L - ln(w)) / (1 + w)}, or
     * {@code null} if it doesn't converge.
     */
    private static Complex newton(Complex logarithm, Complex initial) {
        Complex w = initial;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            Complex next = w.times(new Complex(1, 0).plus(logarithm).minus(w.log())).divide(w.plus(new Complex(1, 0)));
            if (!next.isFinite()) {
                return null;
            }
            boolean converged = next.minus(w).abs() <= 1e-15 * Math.max(1, next.abs());
            w = next;
            if (converged) {
                return w;
            }
        }
        return null;
    }

    /**
     * Whether {@code w + ln(w) = L}, also with {@code -π} as the argument of {@code w}, if it is a negative real number.
     */
    private static boolean ofBranch(Complex w, Complex logarithm) {
        Complex difference = w.plus(w.log()).minus(logarithm);
        double tolerance = 1e-9 * Math.max(1, logarithm.abs());
        if (Math.abs(difference.re()) > tolerance) {
            return false;
        }
        if (Math.abs(difference.im()) <= tolerance) {
            return true;
        }
        boolean negativeReal = w.re() < 0 && Math.abs(w.im()) <= 1e-12 * w.abs();
        return negativeReal && Math.abs(difference.im() - 2 * Math.PI) <= tolerance;
    }

    /**
     * A complex number of doubles, for {@link #lambertW(long, double, double)}: the complex numbers themselves are not
     * in this module.
     */
    private record Complex(double re, double im) {

        Complex plus(Complex other) {
            return new Complex(re + other.re, im + other.im);
        }

        Complex minus(Complex other) {
            return new Complex(re - other.re, im - other.im);
        }

        Complex times(Complex other) {
            return new Complex(re * other.re - im * other.im, re * other.im + im * other.re);
        }

        Complex divide(Complex other) {
            double denominator = other.re * other.re + other.im * other.im;
            return new Complex((re * other.re + im * other.im) / denominator, (im * other.re - re * other.im) / denominator);
        }

        double abs() {
            return Math.hypot(re, im);
        }

        Complex exp() {
            double e = Math.exp(re);
            return new Complex(e * Math.cos(im), e * Math.sin(im));
        }

        /**
         * The principal value, of which the argument is in {@code (-π, π]}, also of a negative zero imaginary part.
         */
        Complex log() {
            return new Complex(Math.log(abs()), Math.atan2(im == 0 ? 0.0 : im, re));
        }

        /**
         * The principal value.
         */
        Complex sqrt() {
            double r = Math.sqrt((abs() + Math.abs(re)) / 2);
            if (r == 0) {
                return new Complex(0, 0);
            }
            return re >= 0 ? new Complex(r, im / (2 * r)) : new Complex(Math.abs(im) / (2 * r), Math.copySign(r, im == 0 ? 0.0 : im));
        }

        boolean isFinite() {
            return Double.isFinite(re) && Double.isFinite(im);
        }
    }
}

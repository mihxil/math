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
}

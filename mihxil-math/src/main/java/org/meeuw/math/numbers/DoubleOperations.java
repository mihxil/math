/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.math.numbers;

import ch.randelshofer.fastdoubleparser.JavaDoubleParser;

import java.math.*;
import java.util.OptionalInt;
import java.util.stream.Stream;

import org.meeuw.math.DoubleUtils;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.operators.BasicAlgebraicIntOperator;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.math.uncertainnumbers.ImmutableUncertainNumber;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

import static org.meeuw.math.DoubleUtils.uncertaintyForDouble;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class DoubleOperations implements UncertaintyNumberOperations<Double> {

    public static final DoubleOperations INSTANCE = new DoubleOperations();

    @Override
    public Double getFractionalUncertainty(Double value, Double uncertainty) {
        double u = Math.max(uncertainty, DoubleUtils.uncertaintyForDouble(value));
        return u  / (abs(value) + u); // add uncertainty to avoid division by zero.
    }

    @Override
    public Double sqr(Double v) {
        return v * v;
    }

    @Override
    public UncertainNumber<Double> sqrt(final Double radicand) {
        if (Double.isNaN(radicand)) {
            return uncertain(Double.NaN);
        }
        double d = Math.sqrt(radicand);
        if (Double.isNaN(d)) {
            throw new IllegalSqrtException("Illegal sqrt result " + d, Double.toString( radicand));
        }
        return uncertain(d);
    }

     @Override
    public UncertainNumber<Double> root(final Double radicand, int i) {
        if (Double.isNaN(radicand)) {
            return uncertain(Double.NaN);
        }
        double d = Math.pow(radicand, 1d/i);
        if (Double.isNaN(d)) {
            throw new IllegalSqrtException("Illegal root result " + d, Double.toString(radicand));
        }
        return uncertain(d);
    }

    @Override
    public Double abs(Double v) {
        return Math.abs(v);
    }

    @Override
    public UncertainNumber<Double> reciprocal(Double v) {
        return divide(1d, v);
    }

    @Override
    public Double negate(Double v) {
        return -1 * v;
    }

    @Override
    public Double multiply(Double n1, Double n2) {
        return n1 * n2;
    }

    @Override
    public Double multiply(Double... ns) {
        return Stream.of(ns).reduce(1d, (a, b) -> a * b);
    }

    @Override
    public UncertainNumber<Double> multiplyPrimitiveDouble(Double n2, double d) {
        return uncertain(n2 * d);
    }

    @Override
    public UncertainNumber<Double> divide(Double n1, Double n2) {
        if (n2 == 0d) {
            throw new ReciprocalException("division by zero",   n1 + " / " + n2);
        }
        return uncertain(n1 / n2);
    }

    @Override
    public UncertainNumber<Double> divide(Double n1, int n2) {
        if (n2 == 0) {
            throw new ReciprocalException("division by zero",  n1 + " / " + n2);
        }
        return uncertain(n1 / n2);
    }

    @Override
    public Double divideInt(Double n1, int n2) {
        return n1 / n2;
    }

    @Override
    public Double add(Double n1, Double n2) {
        return n1 + n2;
    }

    @Override
    public Double add(Double... ns) {
        return Stream.of(ns).reduce(0d, Double::sum);
    }

    @Override
    public Double pow(Double n1, int exponent) throws IllegalPowerException {
        if (n1 == 0d && exponent < 0) {
            throw new IllegalPowerException("Cannot take negative power of zero", BasicAlgebraicIntOperator.POWER.stringify("0", Integer.toString(exponent)));
        }
        return Math.pow(n1, exponent);
    }

    @Override
    public UncertainNumber<Double> exp(Double e) {
        return uncertain(Math.exp(e));
    }

    @Override
    public UncertainNumber<Double> pow(Double n1, Double exponent) {
        if (n1 == 0d && exponent < 0) {
            throw new IllegalPowerException("Cannot take negative power of zero", BasicAlgebraicIntOperator.POWER.stringify("0", Double.toString(exponent)));
        }
        return uncertain(Math.pow(n1, exponent));
    }

    @Override
    public boolean lt(Double n1, Double n2) {
        return n1 < n2;
    }

    @Override
    public boolean lt(Double n1, long i) {
        return n1 < i;
    }

    @Override
    public boolean lte(Double n1, Double n2) {
        return n1 <= n2;
    }

    @Override
    public boolean gte(Double n1, long i) {
        return n1 >= i;
    }

    @Override
    public boolean isFinite(Double n1) {
        return n1 != null && Double.isFinite(n1);
    }

    @Override
    public boolean isNaN(Double n1) {
        return Double.isNaN(n1);
    }

    @Override
    public int signum(Double aDouble) {
        return (int) Math.signum(aDouble);
    }

    @Override
    public BigDecimal bigDecimalValue(Double d) {
        return BigDecimal.valueOf(d);
    }

    @Override
    public UncertainNumber<Double> sin(Double aDouble) {
        return sin(aDouble, uncertaintyForDouble(aDouble));
    }

    @Override
    public UncertainNumber<Double> sin(Double aDouble, Double dN) {
        final double value = Math.sin(aDouble);
        final double delta = Math.abs(dN);
        if (!Double.isFinite(aDouble) || !Double.isFinite(value) || !Double.isFinite(delta)) {
            return uncertain(value, 1d + Math.abs(value));
        }
        if (delta == 0d) {
            return uncertain(value, 0d);
        }
        if (delta >= 2d * Math.PI) {
            return uncertain(value, 1d + Math.abs(value));
        }
        final double lower = aDouble - delta;
        final double upper = aDouble + delta;

        double minSin = Math.min(Math.sin(lower), Math.sin(upper));
        double maxSin = Math.max(Math.sin(lower), Math.sin(upper));

        final double piHalf = Math.PI / 2d;
        final double twoPi = 2d * Math.PI;

        final long firstMax = (long) Math.ceil((lower - piHalf) / twoPi);
        final long lastMax = (long) Math.floor((upper - piHalf) / twoPi);
        if (firstMax <= lastMax) {
            maxSin = 1d;
        }

        final long firstMin = (long) Math.ceil((lower + piHalf) / twoPi);
        final long lastMin = (long) Math.floor((upper + piHalf) / twoPi);
        if (firstMin <= lastMin) {
            minSin = -1d;
        }

        final double propagated = Math.max(Math.abs(maxSin - value), Math.abs(value - minSin));
        return uncertain(value, Math.min(propagated, 1d + Math.abs(value)));
    }

    @Override
    public UncertainNumber<Double> asin(Double aDouble) {
        inDomain(aDouble, BasicAlgebraicUnaryOperator.ASIN);
        double value = Math.asin(aDouble);
        double denominator = Math.sqrt(1d - (aDouble * aDouble));
        double derivative = Math.abs(1d / denominator);
        return uncertain(value, propagatedUncertainty(aDouble, derivative, value));
    }

    @Override
    public UncertainNumber<Double> cos(Double aDouble) {
        double value = Math.cos(aDouble);
        return uncertain(value,
            propagatedUncertainty(aDouble, Math.abs(Math.sin(aDouble)), value)
        );
    }

    @Override
    public UncertainNumber<Double> acos(Double aDouble) {
        inDomain(aDouble, BasicAlgebraicUnaryOperator.ACOS);
        double value = Math.acos(aDouble);
        double denominator = Math.sqrt(1d - (aDouble * aDouble));
        double derivative = Math.abs(1d / denominator);
        return uncertain(value, propagatedUncertainty(aDouble, derivative, value));
    }

    @Override
    public UncertainNumber<Double> tan(Double aDouble) {
        return uncertain(Math.tan(aDouble));
    }

    @Override
    public UncertainNumber<Double> atan2(Double y, Double x) {
        return uncertain(Math.atan2(y, x));
    }

    @Override
    public boolean isZero(Double aDouble) {
        return aDouble == 0d;
    }

    @Override
    public Double fromString(String s) {
        return JavaDoubleParser.parseDouble(s.trim());
    }

    @Override
    public Double zero() {
        return 0.0d;
    }

    @Override
    public int precision(Double coefficient) {
        return 17;
    }

    @Override
    public UncertainNumber<Double> ln(Double v) throws IllegalLogarithmException {
        if (v == 0) {
            throw new IllegalLogarithmException(IllegalLogarithmException.Reason.ZERO, "Can't take logarithm of zero", "ln(" + v + ")");
        }
        if (v < 0) {
            throw new IllegalLogarithmException(IllegalLogarithmException.Reason.NEGATIVE, "Can't take logarithm of negative", "ln(" + v + ")");
        }
        return uncertain(Math.log(v));
    }

    @Override
    public Double multiply(Double n1, int n2) {
        return n1 * n2;
    }

    @Override
    public Double multiply(Double n1, Factor factor) {
        return factor.apply(n1);
    }

    @Override
    public OptionalInt orderOfMagnitude(Double in) {
        if (in == null || in == 0) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) Math.floor(Math.log10(in)));
    }


    @Override
    public Double scaleByPowerOfTenExact(Double n1, int n2) {

        if (n1 == null) return null;
        if (Double.isNaN(n1) || Double.isInfinite(n1) || n1 == 0d) {
            return n1;
        }
       /* while (n2 > 0) {
            n1 *= 10;
            n2--;
        }
        while (n2 <0) {
            n1 /= 10;
            n2++;
        }
        return n1;
*/
        BigDecimal bd = BigDecimal.valueOf(n1).scaleByPowerOfTen(n2);
        return bd.doubleValue();
    }

    @Override
    public Double round(Double number, MathContext mathContext) {
        return BigDecimal.valueOf(number).round(mathContext).doubleValue();
    }

    @Override
    public Double multiply(Double n1, BigInteger n2) {
        return n1 * n2.longValueExact();
    }


    protected UncertainNumber<Double> uncertain(Double newValue) {
        return ImmutableUncertainNumber.of(
            newValue,
            () -> uncertaintyForDouble(newValue));
    }

    protected UncertainNumber<Double> uncertain(Double newValue, double propagatedUncertainty) {
        return ImmutableUncertainNumber.of(
            newValue,
            () -> Math.hypot(uncertaintyForDouble(newValue), propagatedUncertainty));
    }

    protected double propagatedUncertainty(Double argument, double absoluteDerivative, double result) {
        if (!Double.isFinite(argument) || !Double.isFinite(result)) {
            return 0d;
        }
        return Math.abs(absoluteDerivative) * uncertaintyForDouble(argument);
    }

    @Override
    public Double roundingUncertainty(Double aDouble) {
        return uncertaintyForDouble(aDouble);
    }



    /**
     * The uncertainty is propagated with the derivative {@code 1/√(1 - x²)}. That is infinite at -1 and 1, so the uncertainty is
     * limited to the whole range of the arcsine, π.
     */
    @Override
    public UncertainNumber<Double> asin(Double aDouble, Double dn) {
        inDomain(aDouble, BasicAlgebraicUnaryOperator.ASIN);
        final double value = Math.asin(aDouble);
        return uncertain(value, Math.min(Math.PI, Math.abs(dn) / Math.sqrt(1d - aDouble * aDouble)));
    }

    @Override
    public UncertainNumber<Double> cos(Double aDouble, Double dn) {
        double value = Math.cos(aDouble);
        return uncertain(value,
            Math.abs(Math.sin(aDouble)) * Math.abs(dn)
        );
    }

    /**
     * Like {@link #asin(Double, Double)}: the derivative is {@code -1/√(1 - x²)}.
     */
    @Override
    public UncertainNumber<Double> acos(Double aDouble, Double dn) {
        inDomain(aDouble, BasicAlgebraicUnaryOperator.ACOS);
        final double value = Math.acos(aDouble);
        return uncertain(value, Math.min(Math.PI, Math.abs(dn) / Math.sqrt(1d - aDouble * aDouble)));
    }

    /**
     * The uncertainty is propagated with the derivative {@code 1/cos²(x)}.
     */
    @Override
    public UncertainNumber<Double> tan(Double aDouble, Double dn) {
        final double value = Math.tan(aDouble);
        final double cosine = Math.cos(aDouble);
        return uncertain(value, Math.abs(dn) / (cosine * cosine));
    }

    /**
     * The uncertainties of {@code x} and {@code y} are propagated with the partial derivatives {@code -y/(x² + y²)} and
     * {@code x/(x² + y²)}, and combined as independent ones. In the origin the angle can be anything.
     */
    @Override
    public UncertainNumber<Double> atan2(Double y, Double dy, Double x, Double dx) {
        final double value = Math.atan2(y, x);
        final double denominator = x * x + y * y;
        if (denominator == 0d) {
            return uncertain(value, 1d + Math.abs(value));
        }
        return uncertain(value, Math.hypot(y / denominator * dx, x / denominator * dy));
    }
}

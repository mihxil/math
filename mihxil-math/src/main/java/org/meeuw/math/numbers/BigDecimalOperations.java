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

import ch.obermuhlner.math.big.BigDecimalMath;

import java.math.*;
import java.util.OptionalInt;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.meeuw.math.*;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.operators.*;
import org.meeuw.math.uncertainnumbers.ImmutableUncertainNumber;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

import static org.meeuw.configuration.ConfigurationService.withAspect;
import static org.meeuw.math.BigDecimalUtils.uncertaintyForBigDecimal;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class BigDecimalOperations implements UncertaintyNumberOperations<BigDecimal> {

    private static final MathContext FLOOR1 = new MathContext(1, RoundingMode.FLOOR);

    public static final BigDecimalOperations INSTANCE = new BigDecimalOperations();

    private BigDecimalOperations() {
    }


    @Override
    @Formula(value = "Δa / (abs(a + Δa))")
    public BigDecimal getFractionalUncertainty(@Symbol("a") BigDecimal value, @Symbol("Δa") BigDecimal uncertainty) {
        if (uncertainty.signum() == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal absoluteValue = value.abs();
        if (absoluteValue.signum() == 0) {
            return BigDecimal.ONE;
        }
        long valueMagnitude = (long) absoluteValue.precision() - absoluteValue.scale();
        long uncertaintyMagnitude = (long) uncertainty.precision() - uncertainty.scale();
        int precision = uncertaintyContext().getPrecision();

        if (valueMagnitude - uncertaintyMagnitude > precision + 1L) {
            return fractionalUncertaintyWhenValueDominates(absoluteValue, uncertainty);
        }
        if (uncertaintyMagnitude - valueMagnitude > precision + 1L) {
            return BigDecimal.ONE;
        }
        return uncertainty.divide(absoluteValue.add(uncertainty), uncertaintyContext()).stripTrailingZeros();
    }

    private BigDecimal fractionalUncertaintyWhenValueDominates(
        BigDecimal absoluteValue,
        BigDecimal uncertainty
    ) {
        BigDecimal significand = new BigDecimal(uncertainty.unscaledValue())
            .divide(new BigDecimal(absoluteValue.unscaledValue()), uncertaintyContext());
        long power = (long) absoluteValue.scale() - uncertainty.scale();
        long scale = (long) significand.scale() - power;
        if (scale > Integer.MAX_VALUE || scale < Integer.MIN_VALUE) {
            return BigDecimal.ZERO;
        }
        return significand.scaleByPowerOfTen((int) power).stripTrailingZeros();
    }

    @Override
    public BigDecimal sqr(BigDecimal v) {
        return v.multiply(v);
    }

    @Override
    public UncertainNumber<BigDecimal> sqrt(BigDecimal radicand) {
        //return uncertain(radicand.sqrt(mathContext)); // java 9
        try {
            return uncertain(BigDecimalUtils.sqrt(radicand, context()));
        } catch (ArithmeticException arithmeticException) {
            throw new IllegalSqrtException(arithmeticException, radicand.toString());
        }
    }


    @Override
    public UncertainNumber<BigDecimal> root(BigDecimal radicand, int i) {
        //return uncertain(radicand.sqrt(mathContext)); // java 9
        try {
            return uncertain(BigDecimalUtils.root(radicand, i, context()));
        } catch (ArithmeticException arithmeticException) {
            throw new IllegalSqrtException(arithmeticException, radicand.toString());
        }
    }

    @Override
    public BigDecimal abs(BigDecimal v) {
        return v.abs();
    }

    @Override
    public UncertainNumber<BigDecimal> reciprocal(BigDecimal v) {
        return uncertain(BigDecimal.ONE.divide(v, context()));
    }

    @Override
    public BigDecimal negate(BigDecimal v) {
        return v.negate();
    }

    @Override
    public BigDecimal multiply(BigDecimal n1, BigDecimal n2) {
        return n1.multiply(n2);
    }
    @Override
    public BigDecimal multiply(BigDecimal... ns) {
        return Stream.of(ns).reduce(BigDecimal.ONE, BigDecimal::multiply);
    }

    @Override
    public UncertainNumber<BigDecimal> multiplyPrimitiveDouble(BigDecimal n1, double de) {
        return uncertain(n1.multiply(BigDecimal.valueOf(de)));
    }

    @Override
    public UncertainNumber<BigDecimal> ln(BigDecimal bigDecimal) throws IllegalLogarithmException {
        try {
            return uncertain(BigDecimalMath.log(bigDecimal, context()));
        } catch(ArithmeticException a) {
            if (bigDecimal.signum() == 0) {
                throw new IllegalLogarithmException(IllegalLogarithmException.Reason.ZERO, a, "ln(" + bigDecimal + ")");
            } else {
                throw new IllegalLogarithmException(IllegalLogarithmException.Reason.NEGATIVE, a, "ln(" + bigDecimal + ")");
            }
        }
    }

    @Override
    public BigDecimal multiply(BigDecimal n1, int n2) {
        return n1.multiply(BigDecimal.valueOf(n2));
    }

    @Override
    public BigDecimal multiply(BigDecimal n1, Factor factor) {
        throw new UnsupportedOperationException();
    }


    /*
    @Override
    public Optional<SplitNumber<BigDecimal>> split(BigDecimal number) {
        BigDecimal stripped = number.stripTrailingZeros();
        BigInteger unscaled = stripped.unscaledValue().abs();
        int digits = unscaled.toString().length();
        int scale = stripped.scale();
        int exponent = digits - scale - 1;

        BigDecimal coefficient = number.scaleByPowerOfTen(-exponent);
        return Optional.of(new SplitNumber<>(this, coefficient, exponent));
    }
    */


    @Override
    public BigDecimal scaleByPowerOfTenExact(BigDecimal n1, int n2) {
        return n1.scaleByPowerOfTen(n2);
    }

    @Override
    public BigDecimal round(BigDecimal number, MathContext mathContext) {
        return number.round(mathContext);
    }

    @Override
    public OptionalInt orderOfMagnitude(BigDecimal in) {
        if (in == null || isZero(in)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(BigDecimalMath.log10(in, FLOOR1).intValue());
    }


    @Override
    public BigDecimal multiply(BigDecimal n1, BigInteger n2) {
        return n1.multiply(new BigDecimal(n2));
    }

    @Override
    public UncertainNumber<BigDecimal> divide(BigDecimal n1, BigDecimal n2) {
        try {
            return uncertain(n1.divide(n2, context()));
        } catch (ArithmeticException ae) {
            throw new DivisionByZeroException(n1, n2, ae);
        }
    }

    @Override
    public UncertainNumber<BigDecimal> divide(BigDecimal n1, int n2) {
        try {
            return uncertain(n1.divide(BigDecimal.valueOf(n2), context()));
        } catch (ArithmeticException ae) {
            throw new DivisionByZeroException(n1, n2, ae);
        }
    }

    @Override
    public BigDecimal divideInt(BigDecimal n1, int n2) {
        return n1.divide(new BigDecimal(n2), context());
    }


    protected UncertainNumber<BigDecimal> uncertain(BigDecimal newValue) {
        return ImmutableUncertainNumber.of(
            newValue,
            () -> uncertaintyForBigDecimal(newValue, context())
        );
    }

    protected UncertainNumber<BigDecimal> uncertain(BigDecimal newValue, BigDecimal propagatedUncertainty) {
        return ImmutableUncertainNumber.of(
            newValue,
            () -> {
                // the rounding uncertainty of the value itself, so in the context of the value, not of the uncertainty
                BigDecimal rounding = uncertaintyForBigDecimal(newValue, context());
                return withUncertaintyContext(() -> {
                    BigDecimal sumSquares = rounding.multiply(rounding, uncertaintyContext())
                        .add(
                            propagatedUncertainty.abs().multiply(propagatedUncertainty.abs(), uncertaintyContext()),
                            uncertaintyContext()
                        );
                    return BigDecimalUtils.sqrt(sumSquares, uncertaintyContext());
                });
            }
        );
    }

    protected BigDecimal propagatedUncertainty(BigDecimal argumentUncertainty, BigDecimal absoluteDerivative) {
        return withUncertaintyContext(() ->
            absoluteDerivative.abs().multiply(argumentUncertainty.abs(), uncertaintyContext())
        );
    }

    @Override
    public BigDecimal add(BigDecimal n1, BigDecimal n2) {
        return n1.add(n2);
    }

    @Override
    public BigDecimal add(BigDecimal... n) {
        return Stream.of(n).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public BigDecimal pow(BigDecimal n1, int exponent) {
        try {
            return n1.pow(exponent);
        } catch (ArithmeticException e) {
            throw new IllegalPowerException(e, BasicAlgebraicIntOperator.POWER.stringify(n1.toString(), "" + exponent));
        }
    }

    @Override
    public UncertainNumber<BigDecimal> exp(BigDecimal e) {
        try {
            return uncertain(BigDecimalMath.exp(e, context()));
        } catch (ArithmeticException ae){
            throw new OperationException(ae, "exp(" +e + ")");
        }
    }

    @Override
    public UncertainNumber<BigDecimal> pow(BigDecimal n1, BigDecimal exponent) throws IllegalPowerException {
        try {
            return uncertain(
                BigDecimalMath.pow(n1, exponent, context())
            );
        } catch (ArithmeticException ae) {
            throw new IllegalPowerException(ae.getMessage(), BasicAlgebraicBinaryOperator.POWER.stringify(n1.toString(), exponent.toString()),  ae);
        }
    }

    @Override
    public boolean lt(BigDecimal n1, BigDecimal n2) {
        return n1.compareTo(n2) < 0;
    }

    @Override
    public boolean lt(BigDecimal n1, long i) {
        return n1.compareTo(BigDecimal.valueOf(i)) < 0;
    }

    @Override
    public boolean lte(BigDecimal n1, BigDecimal n2) {
        return n1.compareTo(n2) <= 0;
    }

    @Override
    public boolean gte(BigDecimal n1, long i) {
        return n1.compareTo(BigDecimal.valueOf(i)) >= 0;
    }

    @Override
    public boolean isFinite(BigDecimal n1) {
        return true;
    }

    @Override
    public boolean isNaN(BigDecimal n1) {
        return false;
    }

    @Override
    public int signum(BigDecimal bigDecimal) {
        return bigDecimal.signum();
    }

    @Override
    public BigDecimal bigDecimalValue(BigDecimal bigDecimal) {
        return bigDecimal;
    }

    @Override
    public UncertainNumber<BigDecimal> sin(BigDecimal bigDecimal) {
        return uncertain(BigDecimalMath.sin(bigDecimal, context()));
    }

    @Override
    public UncertainNumber<BigDecimal> asin(BigDecimal bigDecimal) {
        inDomain(bigDecimal, BasicAlgebraicUnaryOperator.ASIN);
        return uncertain(BigDecimalMath.asin(bigDecimal, context()));
    }

    @Override
    public UncertainNumber<BigDecimal> cos(BigDecimal bigDecimal) {
        return uncertain(BigDecimalMath.cos(bigDecimal, context()));
    }

    @Override
    public UncertainNumber<BigDecimal> acos(BigDecimal bigDecimal) {
        inDomain(bigDecimal, BasicAlgebraicUnaryOperator.ACOS);
        return uncertain(BigDecimalMath.acos(bigDecimal, context()));
    }

    @Override
    public UncertainNumber<BigDecimal> tan(BigDecimal bigDecimal) {
        return uncertain(BigDecimalMath.tan(bigDecimal, context()));
    }

    @Override
    public UncertainNumber<BigDecimal> atan2(BigDecimal y, BigDecimal x) {
        return uncertain(BigDecimalMath.atan2(y, x, context()));
    }

    @Override
    public boolean isZero(BigDecimal bigDecimal) {
        return bigDecimal.equals(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal fromString(String s) {
        return new BigDecimal(s);
    }

    @Override
    public BigDecimal zero() {
        return BigDecimal.ZERO;
    }

    /**
     * @since 0.19
     */
    @Override
    public int precision(BigDecimal coefficient) {
        return coefficient.precision();
    }

    @Override
    public BigDecimal roundingUncertainty(BigDecimal bigDecimal) {
        return BigDecimalUtils.uncertaintyForBigDecimal(bigDecimal, context());
    }

    /**
     * The uncertainty is the absolute value of the derivative times the uncertainty of the argument, plus {@code Δa²/2}
     * for the second derivative, which is at most 1. That keeps the uncertainty from being zero where the derivative is
     * zero, like that of the sine of π/2. The rounding uncertainty of the value is added to it, in quadrature.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Example_formulae">Propagation of uncertainty, example formulae</a>
     * @see <a href="https://en.wikipedia.org/wiki/Taylor%27s_theorem#Estimates_for_the_remainder">Taylor's theorem, estimates for the remainder</a>
     */
    @Override
    @Formula(value = "abs(cos(a)) * Δa + Δa^2 / 2", property = "uncertainty", operation = "sin(a)")
    public UncertainNumber<BigDecimal> sin(@Symbol("a") BigDecimal bigDecimal, @Symbol("Δa") BigDecimal dN) {
        BigDecimal value = BigDecimalMath.sin(bigDecimal, context());
        BigDecimal derivative = BigDecimalMath.cos(bigDecimal, context()).abs();
        return uncertain(value, trigonometricUncertainty(dN, derivative));
    }

    /**
     * The uncertainty is the absolute value of the derivative times the uncertainty of the argument. The rounding uncertainty of the value is added to it, in quadrature.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Non-linear_combinations">Propagation of uncertainty, non-linear combinations</a>
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Derivatives">Inverse trigonometric functions, derivatives</a>
     */
    @Override
    @Formula(value = "Δa / sqrt(1 - a^2)", property = "uncertainty", operation = "asin(a)")
    public UncertainNumber<BigDecimal> asin(@Symbol("a") BigDecimal bigDecimal, @Symbol("Δa") BigDecimal dn) {
        inDomain(bigDecimal, BasicAlgebraicUnaryOperator.ASIN);
        BigDecimal value = BigDecimalMath.asin(bigDecimal, context());
        BigDecimal denominator = BigDecimalUtils.sqrt(
            BigDecimal.ONE.subtract(bigDecimal.multiply(bigDecimal, context()), context()),
            context()
        );
        return uncertain(value, inverseUncertainty(dn, denominator));
    }

    /**
     * The uncertainty of the arcsine or the arccosine: that of the argument, divided by {@code √(1 - a²)}. That is
     * infinite at -1 and 1, so it is limited to the whole range of those functions, π, like
     * {@link DoubleOperations#asin(Double, Double)}.
     */
    private BigDecimal inverseUncertainty(BigDecimal dn, BigDecimal denominator) {
        BigDecimal pi = BigDecimalMath.pi(context());
        if (dn.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (denominator.signum() == 0) {
            return pi;
        }
        return dn.abs().divide(denominator, context()).min(pi);
    }

    /**
     * The uncertainty is the absolute value of the derivative times the uncertainty of the argument, plus {@code Δa²/2}
     * for the second derivative, which is at most 1. That keeps the uncertainty from being zero where the derivative is
     * zero, like that of the cosine of π/2. The rounding uncertainty of the value is added to it, in quadrature.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Example_formulae">Propagation of uncertainty, example formulae</a>
     * @see <a href="https://en.wikipedia.org/wiki/Taylor%27s_theorem#Estimates_for_the_remainder">Taylor's theorem, estimates for the remainder</a>
     */
    @Override
    @Formula(value = "abs(sin(a)) * Δa + Δa^2 / 2", property = "uncertainty", operation = "cos(a)")
    public UncertainNumber<BigDecimal> cos(@Symbol("a") BigDecimal bigDecimal, @Symbol("Δa") BigDecimal dn) {
        BigDecimal value = BigDecimalMath.cos(bigDecimal, context());
        BigDecimal derivative = BigDecimalMath.sin(bigDecimal, context()).abs();
        return uncertain(value, trigonometricUncertainty(dn, derivative));
    }

    /**
     * {@code |f'(a)| Δa + Δa²/2}, for the sine and the cosine, whose second derivatives are at most 1.
     */
    private BigDecimal trigonometricUncertainty(BigDecimal dn, BigDecimal absoluteDerivative) {
        BigDecimal linear = propagatedUncertainty(dn, absoluteDerivative);
        return withUncertaintyContext(() ->
            linear.add(dn.multiply(dn, uncertaintyContext()).divide(BigDecimal.valueOf(2), uncertaintyContext()), uncertaintyContext())
        );
    }

    /**
     * The uncertainty is the absolute value of the derivative times the uncertainty of the argument. The rounding uncertainty of the value is added to it, in quadrature.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Non-linear_combinations">Propagation of uncertainty, non-linear combinations</a>
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Derivatives">Inverse trigonometric functions, derivatives</a>
     */
    @Override
    @Formula(value = "Δa / sqrt(1 - a^2)", property = "uncertainty", operation = "acos(a)")
    public UncertainNumber<BigDecimal> acos(@Symbol("a") BigDecimal bigDecimal, @Symbol("Δa") BigDecimal dn) {
        inDomain(bigDecimal, BasicAlgebraicUnaryOperator.ACOS);
        BigDecimal value = BigDecimalMath.acos(bigDecimal, context());
        BigDecimal denominator = BigDecimalUtils.sqrt(
            BigDecimal.ONE.subtract(bigDecimal.multiply(bigDecimal, context()), context()),
            context()
        );
        return uncertain(value, inverseUncertainty(dn, denominator));
    }

    /**
     * The uncertainty is the absolute value of the derivative times the uncertainty of the argument. The rounding uncertainty of the value is added to it, in quadrature.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Example_formulae">Propagation of uncertainty, example formulae</a>
     */
    @Override
    @Formula(value = "Δa / cos(a)^2", property = "uncertainty", operation = "tan(a)")
    public UncertainNumber<BigDecimal> tan(@Symbol("a") BigDecimal bigDecimal, @Symbol("Δa") BigDecimal dn) {
        BigDecimal value = BigDecimalMath.tan(bigDecimal, context());
        BigDecimal cosine = BigDecimalMath.cos(bigDecimal, context());
        BigDecimal derivative = BigDecimal.ONE.divide(cosine.multiply(cosine, context()), context()).abs();
        return uncertain(value, propagatedUncertainty(dn, derivative));
    }

    /**
     * The uncertainties of {@code y} and {@code x}, each times the absolute value of the partial derivative to it,
     * added in quadrature. The rounding uncertainty of the value is added to it, in quadrature. Its partial derivatives
     * are those of {@code atan(y / x)}, so its {@link Formula#operation() operation} is written like that, which can be
     * parsed.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Non-linear_combinations">Propagation of uncertainty, non-linear combinations</a>
     * @see <a href="https://en.wikipedia.org/wiki/Atan2#Derivative">Atan2, derivative</a>
     */
    @Override
    @Formula(value = "sqrt((y * Δx)^2 + (x * Δy)^2) / (x^2 + y^2)", property = "uncertainty", operation = "atan(y / x)")
    public UncertainNumber<BigDecimal> atan2(@Symbol("y") BigDecimal y, @Symbol("Δy") BigDecimal dy, @Symbol("x") BigDecimal x, @Symbol("Δx") BigDecimal dx) {
        BigDecimal value = BigDecimalMath.atan2(y, x, context());
        BigDecimal denominator = x.multiply(x, context()).add(y.multiply(y, context()), context());
        if (denominator.signum() == 0) {
            return uncertain(value, BigDecimal.ONE.add(value.abs()));
        }
        BigDecimal dfdx = y.negate().divide(denominator, context()).abs();
        BigDecimal dfdy = x.divide(denominator, context()).abs();
        BigDecimal propagatedX = propagatedUncertainty(dx, dfdx);
        BigDecimal propagatedY = propagatedUncertainty(dy, dfdy);
        BigDecimal propagated = withUncertaintyContext(() ->
            BigDecimalUtils.sqrt(
                propagatedX.multiply(propagatedX, uncertaintyContext())
                    .add(propagatedY.multiply(propagatedY, uncertaintyContext()), uncertaintyContext()),
                uncertaintyContext()
            )
        );
        return uncertain(value, propagated);
    }

    @Override
    public  <X> X withUncertaintyContext(Supplier<X> supplier) {
        return withAspect(MathContextConfiguration.class,
            (mc) -> mc.withContext(uncertaintyContext()), supplier);
    }

    public MathContext context() {
        return MathContextConfiguration.get().getContext();
    }

    /**
     * The values may have thousands of digits, as the operations on them are exact. Squares of those are far more
     * than an uncertainty needs, and make {@link BigDecimal#sqrt(MathContext)} very slow (before java 21 at least): they are rounded first.
     */
    @Override
    public BigDecimal productUncertainty(BigDecimal a, BigDecimal da, BigDecimal b, BigDecimal db) {
        int precision = uncertaintyContext().getPrecision();
        if (precision == 0) {
            return UncertaintyNumberOperations.super.productUncertainty(a, da, b, db);
        }
        MathContext rounding = new MathContext(precision + 10, RoundingMode.HALF_EVEN);
        return UncertaintyNumberOperations.super.productUncertainty(
            rounded(a, rounding), rounded(da, rounding), rounded(b, rounding), rounded(db, rounding));
    }

    private static BigDecimal rounded(BigDecimal value, MathContext context) {
        // the bit length is cheap, the precision is not
        return value.unscaledValue().bitLength() > 4L * context.getPrecision() ? value.round(context) : value;
    }

    public MathContext uncertaintyContext() {
        return MathContextConfiguration.get().getUncertaintyContext();
    }
}

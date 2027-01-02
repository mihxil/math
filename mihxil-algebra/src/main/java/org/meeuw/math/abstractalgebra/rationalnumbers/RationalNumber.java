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
package org.meeuw.math.abstractalgebra.rationalnumbers;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.complex.GaussianRational;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.numbers.*;
import org.meeuw.math.operators.BasicAlgebraicIntOperator;
import org.meeuw.math.text.FormatService;
import org.meeuw.math.validation.NotZero;

/**
 * A rational number is implemented using two {@link BigInteger big integers}, one for the numerator, one for denominator
 * @author Michiel Meeuwissen
 * @since 0.4
 * @see org.meeuw.math.abstractalgebra.rationalnumbers
 */
@Getter
public class RationalNumber extends Number
    implements
    ScalarFieldElement<RationalNumber, BigDecimalElement>,
    SignedNumber<RationalNumber>,
    Ordered<RationalNumber>,
    Quotient,
    ExactSquareRootElement<RationalNumber> {

    public static final RationalNumber ONE = new RationalNumber(BigInteger.ONE, BigInteger.ONE);
    public static final RationalNumber ZERO = new RationalNumber(BigInteger.ZERO, BigInteger.ONE);

    @Getter
    private final @NotNull BigInteger numerator;
    @Getter
    private final @NotNull @Positive BigInteger denominator;

    public static RationalNumber of(long numerator, @NotZero long denominator) {
        return new RationalNumber(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
    }

    public static RationalNumber of(@NotNull BigInteger numerator, @NotNull
        @NotZero BigInteger denominator) {
        return new RationalNumber(numerator, denominator);
    }

    public static RationalNumber of(@NotNull BigInteger numerator) {
        return new RationalNumber(numerator, BigInteger.ONE);
    }

    public static RationalNumber of(long longValue) {
        return of(longValue, 1);
    }


    /**
     * The (exact) rational number equal to the given {@link Fraction}.
     * @since 1.0
     */
    public static RationalNumber of(@NotNull Fraction fraction) {
        return of(fraction.getNumerator(), fraction.getDenominator());
    }

    public static RationalNumber of(BigDecimal bigDecimal) {
        bigDecimal = bigDecimal.stripTrailingZeros();
        if (bigDecimal.scale() < 0) {
            return of(bigDecimal.unscaledValue().multiply(BigInteger.TEN.pow(-bigDecimal.scale())));
        }
        return of(bigDecimal.unscaledValue(), BigInteger.TEN.pow(bigDecimal.scale()));
    }

    /**
     * @since 1.1
     */
    @Override
    public BigInteger quotientNumerator() {
        return numerator;
    }

    /**
     * @since 1.1
     */
    @Override
    public BigInteger quotientDenominator() {
        return denominator;
    }

    RationalNumber(@NonNull BigInteger numerator, @NonNull @NotZero BigInteger denominator) throws InvalidElementCreationException {
        if (denominator.equals(BigInteger.ZERO)) {
            throw new InvalidElementCreationException("Denominator cannot be zero");
        }
        BigInteger gcd = numerator.gcd(denominator);
        BigInteger anumerator = numerator.abs();
        BigInteger adenominator = denominator.abs();
        boolean nn = anumerator.equals(numerator);
        boolean dn = adenominator.equals(denominator);
        boolean positive = (nn && dn) || (!nn && !dn);
        this.numerator = positive ? anumerator.divide(gcd) : anumerator.divide(gcd).negate();
        this.denominator = adenominator.divide(gcd);
    }

    /**
     * Of a numerator and a positive denominator without common divisors, so they need not be divided by their greatest
     * common divisor, which is what takes the most time.
     */
    private RationalNumber(@NonNull BigInteger numerator, @NonNull @NotZero BigInteger denominator, boolean reduced) {
        assert reduced && denominator.signum() > 0 && numerator.gcd(denominator).equals(BigInteger.ONE) || numerator.signum() == 0 && denominator.equals(BigInteger.ONE);
        this.numerator = numerator;
        this.denominator = denominator;
    }

    private static RationalNumber reduced(BigInteger numerator, BigInteger denominator) {
        if (numerator.signum() == 0) {
            return ZERO;
        }
        return new RationalNumber(numerator, denominator, true);
    }

    @Override
    public @NonNull RationalNumbers getStructure() {
        return RationalNumbers.INSTANCE;
    }

    @Override
    public BigDecimalField getStructureOfElementaryFunctions() {
        return BigDecimalField.INSTANCE;
    }

    @Override
    public RationalNumber dividedBy(@NotZero BigInteger divisor) throws DivisionByZeroException {
        return new RationalNumber(
            numerator,
            denominator.multiply(divisor));
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public RationalNumber reciprocal() throws ReciprocalException {
        if (numerator.equals(BigInteger.ZERO)) {
            throw new DivisionByZeroException("Denominator cannot be zero", "reciprocal(" + this + ")");
        }
        return numerator.signum() < 0 ? reduced(denominator.negate(), numerator.negate()) : reduced(denominator, numerator);
    }

    @Override
    public RationalNumber pow(final int exponent) throws IllegalPowerException {
        if (exponent < 0) {
            final int positiveExponent = -1 * exponent;
            if (numerator.equals(BigInteger.ZERO)) {
                throw new IllegalPowerException("Cannot take negative exponent (" + exponent + ") of zero", BasicAlgebraicIntOperator.POWER.stringify(toString(), Integer.toString(exponent)));
            }
            return reciprocal().pow(positiveExponent);
        } else if (exponent == 0) {
            return ONE;
        } else {
            // powers of numbers without common divisors have none either
            return reduced(
                numerator.pow(exponent),
                denominator.pow(exponent));
        }
    }

    @Override
    public boolean isZero() {
        return numerator.equals(BigInteger.ZERO);
    }

    @Override
    public RationalNumber floor() {
        BigInteger[] division = numerator.divideAndRemainder(denominator);
        if (numerator.signum() < 0 && division[1].signum() != 0) {
            return RationalNumber.of(division[0].subtract(BigInteger.ONE));
        }
        return RationalNumber.of(division[0]);
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement sin() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.sin(bigDecimalValue()).getValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement asin() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.asin(bigDecimalValue()).getValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement cos() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.cos(bigDecimalValue()).getValue());
    }

    @Override
    public BigDecimalElement acos() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.acos(bigDecimalValue()).getValue());
    }

    /**
     * @since 1.1
     */
    @Override
    public BigDecimalElement atan() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.atan2(bigDecimalValue(), java.math.BigDecimal.ONE).getValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement tan() {
        return  BigDecimalElement.of(BigDecimalOperations.INSTANCE.tan(bigDecimalValue()).getValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement sqrt() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.sqrt(bigDecimalValue()).getValue());
    }

    /**
     * The square root, exactly: if numerator and denominator are squares of integers.
     *
     * @since 1.1
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value = "Only for squares of rational numbers")
    public RationalNumber exactSqrt() throws IllegalSqrtException {
        if (numerator.signum() < 0) {
            throw new IllegalSqrtException("Cannot take the square root of a negative number", "√(" + this + ")");
        }
        BigInteger n = numerator.sqrt();
        BigInteger d = denominator.sqrt();
        if (!n.multiply(n).equals(numerator) || !d.multiply(d).equals(denominator)) {
            throw new IllegalSqrtException("Not the square of a rational number", "√(" + this + ")");
        }
        return reduced(n, d);
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement exp() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.exp(bigDecimalValue()).getValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement ln() {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.ln(bigDecimalValue()).getValue());
    }

    @Override
    public RationalNumber sqr() {
        return reduced(numerator.multiply(numerator), denominator.multiply(denominator));
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public RationalNumber dividedBy(RationalNumber divisor) throws DivisionByZeroException {
        if (divisor.isZero()) {
            throw new DivisionByZeroException(this, divisor);
        }
        return new RationalNumber(
            numerator.multiply(divisor.denominator),
            denominator.multiply(divisor.numerator)
        );
    }

    @Override
    public RationalNumber plus(RationalNumber summand) {
        return sum(numerator, denominator, summand.numerator, summand.denominator);
    }

    /**
     * {@code a / b + c / d}, of fractions without common divisors, reduced with greatest common divisors of smaller
     * numbers than those of the numerator and denominator of the sum: with {@code g = gcd(b, d)}, it is
     * {@code t / (b / g · d)}, with {@code t = a · (d / g) + c · (b / g)}, and {@code t} can only have common divisors
     * with {@code g}, so it is reduced by {@code gcd(t, g)}. (Our own explanation.)
     */
    private static RationalNumber sum(BigInteger a, BigInteger b, BigInteger c, BigInteger d) {
        if (b.equals(BigInteger.ONE) && d.equals(BigInteger.ONE)) {
            return reduced(a.add(c), BigInteger.ONE);
        }
        BigInteger g = b.gcd(d);
        if (g.equals(BigInteger.ONE)) {
            return reduced(a.multiply(d).add(c.multiply(b)), b.multiply(d));
        }
        BigInteger bg = b.divide(g);
        BigInteger t = a.multiply(d.divide(g)).add(c.multiply(bg));
        BigInteger h = t.gcd(g);
        if (h.equals(BigInteger.ONE)) {
            return reduced(t, bg.multiply(d));
        }
        return reduced(t.divide(h), bg.multiply(d.divide(h)));
    }

    @Override
    public RationalNumber negation() {
        return reduced(numerator.negate(), denominator);
    }

    @Override
    @NonExact
    public BigDecimalElement root(int n) {
        return BigDecimalElement.of(BigDecimalOperations.INSTANCE.root(bigDecimalValue(), n).getValue());
    }

    @Override
    public RationalNumber minus(RationalNumber subtrahend) {
        return sum(numerator, denominator, subtrahend.numerator.negate(), subtrahend.denominator);
    }

    public BigDecimalElement toBigDecimalElement() {
        return BigDecimalElement.of(bigDecimalValue());
    }

    /**
     * The {@link Fraction} equal to this number.
     * @throws OverflowException if numerator or denominator do not fit in an {@code int}
     * @since 1.0
     */
    public Fraction toFraction() throws OverflowException {
        if (numerator.bitLength() > 31 || denominator.bitLength() > 31) {
            throw new OverflowException(this + " does not fit in a Fraction", toString());
        }
        return Fraction.of(numerator.intValue(), denominator.intValue());
    }

    @Override
    public int compareTo(@NonNull RationalNumber compare) {
        return numerator.multiply(compare.denominator)
            .compareTo(compare.numerator.multiply(denominator));
    }

    @Override
    public RationalNumber times(RationalNumber multiplier) {
        return product(numerator, denominator, multiplier.numerator, multiplier.denominator);
    }

    /**
     * {@code a / b · c / d}, of fractions without common divisors, reduced crosswise, with greatest common divisors of
     * smaller numbers than those of the numerator and denominator of the product: {@code gcd(a, d)} and
     * {@code gcd(c, b)}, as {@code a} and {@code b}, and {@code c} and {@code d}, have none already. (Our own
     * explanation.)
     */
    private static RationalNumber product(BigInteger a, BigInteger b, BigInteger c, BigInteger d) {
        if (a.signum() == 0 || c.signum() == 0) {
            return ZERO;
        }
        BigInteger g = a.gcd(d);
        BigInteger h = c.gcd(b);
        if (!g.equals(BigInteger.ONE)) {
            a = a.divide(g);
            d = d.divide(g);
        }
        if (!h.equals(BigInteger.ONE)) {
            c = c.divide(h);
            b = b.divide(h);
        }
        return reduced(a.multiply(c), b.multiply(d));
    }

    @Override
    public RationalNumber times(BigInteger multiplier) {
        return product(numerator, denominator, multiplier, BigInteger.ONE);
    }

    @Override
    @NonExact("Small numbers (< 100_000) are multiplied by 100_000, and the result will be divided by 100_000, to achieve better precision")
    public RationalNumber times(double multiplier) {
        double signum = Math.signum(multiplier);
        double abs = Math.abs(multiplier);
        if (abs >= 100_000d) {
            return times(Math.round(multiplier));
        } else {
            multiplier = 100_000 * abs * signum;
            return new RationalNumber(
                numerator.multiply(BigInteger.valueOf(Math.round(multiplier))),
                denominator.multiply(BigInteger.valueOf(100_000))
            );

        }
    }
    @Override
    public RationalNumber scaleByPowerOfTen(int n) {
        if (n == 0) {
            return this;
        }
        if (n > 0) {
            return new RationalNumber(
                numerator.multiply(BigInteger.TEN.pow(n)),
                denominator
            );
        } else {
            return new RationalNumber(
                numerator,
                denominator.multiply(BigInteger.TEN.pow(-1 * n))
            );
        }
     }



    @Override
    public int intValue() {
        return numerator.divide(denominator).intValue();
    }

    @Override
    public long longValue() {
        return numerator.divide(denominator).longValue();
    }

    @Override
    public float floatValue() {
        return (float) numerator.longValue() / denominator.longValue();
    }

    @Override
    public double doubleValue() {
        return bigDecimalValue().doubleValue();
    }
    @SuppressWarnings("unchecked")
    @Override
    public <F extends AlgebraicElement<F>> Optional<F> castDirectly(Class<F> clazz) {
        if (clazz.isAssignableFrom(BigDecimalElement.class)) {
            return Optional.of((F) BigDecimalElement.of(bigDecimalValue()));
        }
        if (clazz.isAssignableFrom(RealNumber.class)) {
            return Optional.of((F) RealNumber.of(doubleValue()));
        }
        if (clazz.isAssignableFrom(GaussianRational.class)) {
            return Optional.of((F) GaussianRational.of(this));
        }
        if (clazz.isAssignableFrom(Fraction.class)) {
            try {
                return Optional.of((F) toFraction());
            } catch (OverflowException oe) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return new BigDecimal(numerator).divide(new BigDecimal(denominator),
            MathContextConfiguration.get().getContext());
    }

    @Override
    public boolean isOne() {
        return this.equals(ONE);
    }

    /**
     * Whether this is an integer: whether its denominator, in lowest terms, is {@code 1}.
     *
     * @since 1.1
     */
    public boolean isInteger() {
        return denominator.equals(BigInteger.ONE);
    }

    @Override
    public int signum() {
        return numerator.signum();
    }

    @Override
    public RationalNumber abs() {
        return reduced(numerator.abs(), denominator);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        RationalNumber that = (RationalNumber) o;

        return numerator.equals(that.numerator) && denominator.equals(that.denominator);
    }

    @Override
    public int hashCode() {
        int result = numerator.hashCode();
        result = 31 * result + denominator.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return FormatService.toString(this);


    }


}

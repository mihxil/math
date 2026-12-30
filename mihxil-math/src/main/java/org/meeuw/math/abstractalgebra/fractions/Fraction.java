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
package org.meeuw.math.abstractalgebra.fractions;

import lombok.Getter;

import java.math.BigInteger;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.numbers.Quotient;
import org.meeuw.math.numbers.SignedNumber;
import org.meeuw.math.operators.BasicAlgebraicIntOperator;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.validation.NotZero;

/**
 * A lightweight rational number, backed by two {@code int}s. It is an element of {@link Fractions}.
 * <p>
 * This is meant for situations where numbers are small, like the exponents of dimensions or units. If you need
 * arbitrary precision, use {@code RationalNumber} (in {@code mihxil-algebra}), which is based on {@link java.math.BigInteger}.
 * <p>
 * Elements are always normalized (lowest terms, positive denominator). Every operation is exact; if the
 * result does not fit in an {@code int} an {@link OverflowException} is thrown, so results are never silently wrong.
 *
 * @since 1.0
 */
public final class Fraction extends Number
    implements ScalarFieldElement<Fraction, RealNumber>,
    SignedNumber<Fraction>,
    Ordered<Fraction>,
    Quotient {

    public static final Fraction ZERO = new Fraction(0, 1);
    public static final Fraction ONE = new Fraction(1, 1);

    @Getter
    private final int numerator;
    @Getter
    private final int denominator;

    /**
     * @since 1.1
     */
    @Override
    public BigInteger quotientNumerator() {
        return BigInteger.valueOf(numerator);
    }

    /**
     * @since 1.1
     */
    @Override
    public BigInteger quotientDenominator() {
        return BigInteger.valueOf(denominator);
    }

    private Fraction(int numerator, int denominator) {
        this.numerator = numerator;
        this.denominator = denominator;
    }

    public static Fraction of(long numerator, @NotZero long denominator) throws InvalidElementCreationException {
        if (denominator == 0) {
            throw new InvalidElementCreationException("Denominator cannot be zero");
        }
        long gcd = gcd(Math.abs(numerator), Math.abs(denominator));
        if (denominator < 0) {
            gcd = -gcd;
        }
        return create(numerator / gcd, denominator / gcd);
    }

    public static Fraction of(long value) {
        return create(value, 1);
    }

    private static Fraction create(long numerator, long denominator) {
        if (numerator < Integer.MIN_VALUE || numerator > Integer.MAX_VALUE || denominator > Integer.MAX_VALUE) {
            throw new OverflowException("Fraction " + numerator + "/" + denominator + " does not fit in an int", numerator + "/" + denominator);
        }
        if (numerator == 0) {
            return ZERO;
        }
        if (numerator == 1 && denominator == 1) {
            return ONE;
        }
        return new Fraction((int) numerator, (int) denominator);
    }

    @Override
    public @NonNull Fractions getStructure() {
        return Fractions.INSTANCE;
    }

    @Override
    public RealField getStructureOfElementaryFunctions() {
        return RealField.INSTANCE;
    }

    @Override
    public boolean isZero() {
        return numerator == 0;
    }

    @Override
    public boolean isOne() {
        return numerator == 1 && denominator == 1;
    }

    public boolean isInteger() {
        return denominator == 1;
    }

    @Override
    public Fraction plus(Fraction summand) {
        return of((long) numerator * summand.denominator + (long) summand.numerator * denominator,
            (long) denominator * summand.denominator);
    }

    @Override
    public Fraction minus(Fraction subtrahend) {
        return plus(subtrahend.negation());
    }

    @Override
    public Fraction negation() {
        return of(-(long) numerator, denominator);
    }

    @Override
    public Fraction times(Fraction multiplier) {
        return of((long) numerator * multiplier.numerator, (long) denominator * multiplier.denominator);
    }

    public Fraction times(long multiplier) {
        return of(numerator * multiplier, denominator);
    }

    @Override
    public Fraction times(BigInteger multiplier) {
        try {
            return times(multiplier.longValueExact());
        } catch (ArithmeticException e) {
            throw new OverflowException(e.getMessage(), this + "·" + multiplier);
        }
    }

    @Override
    public Fraction dividedBy(@NotZero BigInteger divisor) throws DivisionByZeroException {
        if (divisor.signum() == 0) {
            throw new DivisionByZeroException(this, divisor);
        }
        try {
            return of(numerator, denominator * divisor.longValueExact());
        } catch (ArithmeticException e) {
            throw new OverflowException(e.getMessage(), this + "/" + divisor);
        }
    }

    @Override
    @NonExact
    public Fraction times(double multiplier) {
        if (multiplier == Math.rint(multiplier)) {
            return times((long) multiplier);
        }
        throw new IllegalArgumentException("Cannot multiply a fraction exactly with " + multiplier);
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public Fraction dividedBy(Fraction divisor) throws DivisionByZeroException {
        if (divisor.isZero()) {
            throw new DivisionByZeroException(this, divisor);
        }
        return of((long) numerator * divisor.denominator, (long) denominator * divisor.numerator);
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public Fraction reciprocal() throws ReciprocalException {
        if (isZero()) {
            throw new DivisionByZeroException("Denominator cannot be zero", "reciprocal(" + this + ")");
        }
        return of(denominator, numerator);
    }

    @Override
    public Fraction sqr() {
        return times(this);
    }

    @Override
    public Fraction pow(int exponent) throws IllegalPowerException {
        if (exponent < 0) {
            if (isZero()) {
                throw new IllegalPowerException("Cannot take negative exponent (" + exponent + ") of zero", BasicAlgebraicIntOperator.POWER.stringify(toString(), Integer.toString(exponent)));
            }
            return reciprocal().pow(-exponent);
        }
        long n = 1;
        long d = 1;
        for (int i = 0; i < exponent; i++) {
            n = Math.multiplyExact(n, numerator);
            d = Math.multiplyExact(d, denominator);
        }
        return of(n, d);
    }

    @Override
    public Fraction floor() {
        return of(Math.floorDiv(numerator, denominator));
    }

    @Override
    public int signum() {
        return Integer.signum(numerator);
    }

    @Override
    public Fraction abs() {
        return numerator < 0 ? negation() : this;
    }

    @Override
    public int compareTo(@NonNull Fraction other) {
        return Long.compare((long) numerator * other.denominator, (long) other.numerator * denominator);
    }

    /**
     * Raises the given number to the power represented by this fraction: {@code base^(numerator/denominator)}.
     */
    public RealNumber powerOf(RealNumber base) {
        RealNumber result = base.pow(numerator);
        return denominator == 1 ? result : result.root(denominator);
    }

    /**
     * @throws ArithmeticException if this is not an integer
     */
    public int intValueExact() {
        if (denominator != 1) {
            throw new ArithmeticException(this + " is not an integer");
        }
        return numerator;
    }

    @Override
    public int intValue() {
        return numerator / denominator;
    }

    @Override
    public long longValue() {
        return intValue();
    }

    @Override
    public float floatValue() {
        return (float) numerator / denominator;
    }

    @Override
    public double doubleValue() {
        return (double) numerator / denominator;
    }

    /**
     * This value as a real number (a {@code double}, so with the uncertainty of one).
     */
    public RealNumber toRealNumber() {
        return DoubleElement.of(doubleValue());
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber sin() {
        return toRealNumber().sin();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber asin() {
        return toRealNumber().asin();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber cos() {
        return toRealNumber().cos();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber acos() {
        return toRealNumber().acos();
    }

    /**
     * @since 1.1
     */
    @Override
    public RealNumber atan() {
        return toRealNumber().atan();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber exp() {
        return toRealNumber().exp();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber ln() {
        return toRealNumber().ln();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber sqrt() {
        return toRealNumber().sqrt();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public RealNumber root(int n) {
        return toRealNumber().root(n);
    }

    @SuppressWarnings("unchecked")
    @Override
    public <F extends AlgebraicElement<F>> Optional<F> castDirectly(Class<F> clazz) {
        if (clazz.isAssignableFrom(RealNumber.class)) {
            return Optional.of((F) toRealNumber());
        }
        return Optional.empty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Fraction that && numerator == that.numerator && denominator == that.denominator;
    }

    @Override
    public int hashCode() {
        return 31 * numerator + denominator;
    }

    /**
     * Plain notation, e.g. {@code -3/2}.
     */
    @Override
    public String toString() {
        return denominator == 1 ? String.valueOf(numerator) : numerator + "/" + denominator;
    }

    /**
     * As an exponent, in unicode superscripts, e.g. {@code ³⁄₂}.
     */
    public String toSuperscript() {
        if (denominator == 1) {
            return TextUtils.superscript(numerator);
        }
        return TextUtils.superscript(numerator) + TextUtils.FRACTION_SLASH + TextUtils.subscript(denominator);
    }

    private static long gcd(long a, long b) {
        while (b != 0) {
            long remainder = a % b;
            a = b;
            b = remainder;
        }
        return a == 0 ? 1 : a;
    }
}

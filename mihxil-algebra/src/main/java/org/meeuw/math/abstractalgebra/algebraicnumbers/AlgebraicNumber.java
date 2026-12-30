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
package org.meeuw.math.abstractalgebra.algebraicnumbers;

import java.math.*;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.NonAlgebraic;
import org.meeuw.math.NonExact;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.Ordered;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.numbers.SignedNumber;

/**
 * A number of an {@link AlgebraicNumberField}, {@code c₀ + c₁ α + ... + cₙ₋₁ αⁿ⁻¹}, with rational coefficients, kept as
 * that polynomial in {@code α}, of lower degree than the minimal polynomial of {@code α}, so that every number has one
 * representation.
 * <p>
 * Numbers of different fields can only be combined if one of them is rational.
 *
 * @since 1.1
 */
public class AlgebraicNumber extends Number implements
    ScalarFieldElement<AlgebraicNumber, BigDecimalElement>,
    SignedNumber<AlgebraicNumber>,
    Ordered<AlgebraicNumber> {

    private final AlgebraicNumberField field;
    private final Polynomial<RationalNumber> polynomial;

    AlgebraicNumber(AlgebraicNumberField field, Polynomial<RationalNumber> polynomial) {
        this.field = field;
        this.polynomial = polynomial;
    }

    /**
     * The polynomial in {@code α} it is, with rational coefficients, of lower degree than the minimal polynomial.
     */
    public Polynomial<RationalNumber> getPolynomial() {
        return polynomial;
    }

    @Override
    public @NonNull AlgebraicNumberField getStructure() {
        return field;
    }

    @Override
    public BigDecimalField getStructureOfElementaryFunctions() {
        return BigDecimalField.INSTANCE;
    }

    /**
     * Whether it is a rational number: a polynomial in {@code α} of degree {@code 0} at most.
     */
    public boolean isRational() {
        return polynomial.degree() < 1;
    }

    /**
     * The rational number it is.
     *
     * @throws InvalidOperationException if it is not one
     */
    public RationalNumber toRational() {
        if (!isRational()) {
            throw new InvalidOperationException(this + " is not a rational number");
        }
        return polynomial.getCoefficient(0);
    }

    /**
     * The other number in this field: itself, if it is of this field, or else if it is rational.
     */
    private AlgebraicNumber here(AlgebraicNumber other) {
        if (other.field.equals(field)) {
            return other;
        }
        if (other.isRational()) {
            return field.element(other.toRational());
        }
        throw new InvalidElementException(other + " is not in " + field);
    }

    /**
     * The field of an operation on this and an other number: this one's, unless this is rational and the other is not.
     */
    private AlgebraicNumber common(AlgebraicNumber other) {
        if (!other.field.equals(field) && isRational() && !other.isRational()) {
            return other.field.element(toRational());
        }
        return this;
    }

    @Override
    public AlgebraicNumber plus(AlgebraicNumber summand) {
        AlgebraicNumber a = common(summand);
        return new AlgebraicNumber(a.field, a.polynomial.plus(a.here(summand).polynomial));
    }

    @Override
    public AlgebraicNumber minus(AlgebraicNumber subtrahend) {
        AlgebraicNumber a = common(subtrahend);
        return new AlgebraicNumber(a.field, a.polynomial.minus(a.here(subtrahend).polynomial));
    }

    @Override
    public AlgebraicNumber negation() {
        return new AlgebraicNumber(field, polynomial.negation());
    }

    @Override
    public AlgebraicNumber times(AlgebraicNumber multiplier) {
        AlgebraicNumber a = common(multiplier);
        return new AlgebraicNumber(a.field, a.field.reduce(a.polynomial.times(a.here(multiplier).polynomial)));
    }

    /**
     * This number times a rational number.
     */
    public AlgebraicNumber times(RationalNumber multiplier) {
        return new AlgebraicNumber(field, polynomial.times(multiplier));
    }

    /**
     * Multiplied by the {@link RationalNumber#times(double) rational approximation} of the double.
     */
    @Override
    @NonExact
    public AlgebraicNumber times(double multiplier) {
        return times(RationalNumber.ONE.times(multiplier));
    }

    @Override
    public AlgebraicNumber times(long multiplier) {
        return times(RationalNumber.of(multiplier));
    }

    @Override
    public AlgebraicNumber times(BigInteger multiplier) {
        return times(RationalNumber.of(multiplier));
    }

    @Override
    public AlgebraicNumber dividedBy(long divisor) {
        return times(RationalNumber.of(1, divisor));
    }

    @Override
    public AlgebraicNumber dividedBy(BigInteger divisor) {
        return times(RationalNumber.of(BigInteger.ONE, divisor));
    }

    /**
     * The inverse of the polynomial modulo the minimal polynomial, by the extended Euclidean algorithm: as the minimal
     * polynomial is irreducible, their greatest common divisor is {@code 1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Extended_Euclidean_algorithm#Simple_algebraic_field_extensions">Wikipedia:
     * Extended Euclidean algorithm, Simple algebraic field extensions</a>
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public AlgebraicNumber reciprocal() throws DivisionByZeroException {
        if (isZero()) {
            throw new DivisionByZeroException("Reciprocal of zero", "1/0");
        }
        Polynomial<RationalNumber> inverse = polynomial.extendedGcd(field.ring(field.getMinimalPolynomial())).s();
        return new AlgebraicNumber(field, field.reduce(inverse));
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public AlgebraicNumber dividedBy(AlgebraicNumber divisor) throws DivisionByZeroException {
        if (divisor.isZero()) {
            throw new DivisionByZeroException(this, divisor);
        }
        AlgebraicNumber a = common(divisor);
        return a.times(a.here(divisor).reciprocal());
    }

    @Override
    public boolean isZero() {
        return polynomial.degree() < 0;
    }

    @Override
    public boolean isOne() {
        return isRational() && toRational().isOne();
    }

    /**
     * Decided exactly: the values of the polynomial at the bounds of smaller and smaller intervals around {@code α}
     * bound its value, until they have the same sign. That ends, since a polynomial of lower degree than the minimal
     * polynomial, but {@code 0}, is not zero at {@code α}.
     */
    @Override
    public int signum() {
        if (isRational()) {
            return toRational().signum();
        }
        RationalNumber width = RationalNumber.ONE;
        while (true) {
            RationalNumber[] bounds = bounds(width);
            if (bounds[0].signum() > 0) {
                return 1;
            }
            if (bounds[1].signum() < 0) {
                return -1;
            }
            width = width.dividedBy(16);
        }
    }

    /**
     * Bounds of the value of the polynomial at {@code α}, by interval arithmetic, in an interval around {@code α} not
     * wider than {@code width}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Interval_arithmetic">Wikipedia: Interval arithmetic</a>
     */
    private RationalNumber[] bounds(RationalNumber width) {
        RationalNumber[] alpha = field.interval(width);
        RationalNumber low = RationalNumber.ZERO;
        RationalNumber high = RationalNumber.ZERO;
        for (int i = polynomial.degree(); i >= 0; i--) {
            // [low, high] · [α₀, α₁] + cᵢ
            RationalNumber a = low.times(alpha[0]);
            RationalNumber b = low.times(alpha[1]);
            RationalNumber c = high.times(alpha[0]);
            RationalNumber d = high.times(alpha[1]);
            RationalNumber min = min(min(a, b), min(c, d));
            RationalNumber max = max(max(a, b), max(c, d));
            low = min.plus(polynomial.getCoefficient(i));
            high = max.plus(polynomial.getCoefficient(i));
        }
        return new RationalNumber[]{low, high};
    }

    /**
     * The value, approximately, in a {@link MathContext}: with bounds of it that differ less than a unit in the last
     * place of it.
     */
    BigDecimal approximate(MathContext context) {
        if (isRational()) {
            return toRational().bigDecimalValue();
        }
        RationalNumber width = RationalNumber.ONE;
        RationalNumber precision = RationalNumber.of(BigInteger.ONE, BigInteger.TEN.pow(context.getPrecision() + 1));
        while (true) {
            RationalNumber[] bounds = bounds(width);
            RationalNumber smallest = min(bounds[0].abs(), bounds[1].abs());
            if (bounds[0].signum() == bounds[1].signum() && bounds[1].minus(bounds[0]).compareTo(smallest.times(precision)) <= 0) {
                RationalNumber middle = bounds[0].plus(bounds[1]).dividedBy(2);
                return new BigDecimal(middle.getNumerator()).divide(new BigDecimal(middle.getDenominator()), context);
            }
            width = width.dividedBy(16);
        }
    }

    private static RationalNumber min(RationalNumber a, RationalNumber b) {
        return a.compareTo(b) <= 0 ? a : b;
    }

    private static RationalNumber max(RationalNumber a, RationalNumber b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    BigDecimalElement bigDecimalElement() {
        return BigDecimalElement.of(bigDecimalValue());
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return approximate(ConfigurationService.getConfigurationAspect(MathContextConfiguration.class).getContext());
    }

    /**
     * The largest integer that is not bigger, exactly: that of an approximation, corrected with {@link #signum()}.
     */
    @Override
    public AlgebraicNumber floor() {
        BigInteger candidate = bigDecimalValue().setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        while (minus(field.element(RationalNumber.of(candidate))).signum() < 0) {
            candidate = candidate.subtract(BigInteger.ONE);
        }
        while (minus(field.element(RationalNumber.of(candidate.add(BigInteger.ONE)))).signum() >= 0) {
            candidate = candidate.add(BigInteger.ONE);
        }
        return field.element(RationalNumber.of(candidate));
    }

    @Override
    public AlgebraicNumber abs() {
        return signum() < 0 ? negation() : this;
    }

    @Override
    public int compareTo(@NonNull AlgebraicNumber compare) {
        return minus(compare).signum();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement sqrt() {
        return bigDecimalElement().sqrt();
    }

    @Override
    @NonExact
    public BigDecimalElement root(int n) {
        return bigDecimalElement().root(n);
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement sin() {
        return bigDecimalElement().sin();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement asin() {
        return bigDecimalElement().asin();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement cos() {
        return bigDecimalElement().cos();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement acos() {
        return bigDecimalElement().acos();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement atan() {
        return bigDecimalElement().atan();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement tan() {
        return bigDecimalElement().tan();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement exp() {
        return bigDecimalElement().exp();
    }

    @Override
    @NonExact
    @NonAlgebraic
    public BigDecimalElement ln() {
        return bigDecimalElement().ln();
    }

    @Override
    public int intValue() {
        return bigDecimalValue().intValue();
    }

    @Override
    public long longValue() {
        return bigDecimalValue().longValue();
    }

    @Override
    public float floatValue() {
        return bigDecimalValue().floatValue();
    }

    @Override
    public double doubleValue() {
        return bigDecimalValue().doubleValue();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <F extends AlgebraicElement<F>> Optional<F> castDirectly(Class<F> clazz) {
        if (clazz.isAssignableFrom(BigDecimalElement.class)) {
            return Optional.of((F) bigDecimalElement());
        }
        if (clazz.isAssignableFrom(RealNumber.class)) {
            return Optional.of((F) RealNumber.of(doubleValue()));
        }
        return Optional.empty();
    }

    /**
     * Equal if it is the same number: in the same field, or both rational.
     */
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof AlgebraicNumber that)) {
            return false;
        }
        if (isRational() && that.isRational()) {
            return toRational().equals(that.toRational());
        }
        return field.equals(that.field) && polynomial.equals(that.polynomial);
    }

    @Override
    public int hashCode() {
        return isRational() ? toRational().hashCode() : polynomial.hashCode();
    }

    /**
     * The polynomial in {@code α}, with the name of {@code α}, like {@code 1 + 2·√2}.
     */
    @Override
    public String toString() {
        return isRational() ? toRational().toString() : polynomial.toString();
    }
}

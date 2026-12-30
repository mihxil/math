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
import java.util.*;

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
import org.meeuw.math.text.TextUtils;

import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

/**
 * A number of an {@link AlgebraicNumberField}, {@code c₀ + c₁ α + ... + cₙ₋₁ αⁿ⁻¹}, with rational coefficients, kept as
 * that polynomial in {@code α}, of lower degree than the minimal polynomial of {@code α}, so that every number has one
 * representation.
 * <p>
 * Numbers of different fields are combined in their {@link AlgebraicNumberField#compositum(AlgebraicNumberField)
 * compositum}, so {@code √2 + √3} is a number of {@code ℚ(√2 + √3)}, and they are equal if they are the same number.
 *
 * @since 1.1
 */
public class AlgebraicNumber extends Number implements
    ScalarFieldElement<AlgebraicNumber, BigDecimalElement>,
    SignedNumber<AlgebraicNumber>,
    Ordered<AlgebraicNumber> {

    private final AlgebraicNumberField field;
    private final Polynomial<RationalNumber> polynomial;

    private Polynomial<RationalNumber> minimalPolynomial;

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
     * This number as a number of an other field, that contains it: one of which this field is known to be a part, like
     * its {@link AlgebraicNumberField#compositum(AlgebraicNumberField) compositum} with an other field. A rational number
     * is in every field.
     *
     * @throws InvalidElementException if it is not known to be in that field
     * @since 1.1
     */
    public AlgebraicNumber in(AlgebraicNumberField target) {
        if (field.equals(target)) {
            return this;
        }
        if (isRational()) {
            return target.element(toRational());
        }
        AlgebraicNumber image = target.image(field)
            .orElseThrow(() -> new InvalidElementException(this + " of " + field + " is not known to be in " + target));
        AlgebraicNumber result = target.zero();
        for (int i = polynomial.degree(); i >= 0; i--) {
            result = result.times(image).plus(target.element(polynomial.getCoefficient(i)));
        }
        return result;
    }

    /**
     * The minimal polynomial of this number, monic, which does not depend on the field it is a number of: the
     * polynomial of lowest degree with rational coefficients of which it is a root. Of {@code √2 + √3} it is
     * {@code x⁴ - 10 x² + 1}. It is the square-free part of its characteristic polynomial
     * {@code res_y(m(y), x - p(y))}, for {@code p(α)} this number, and {@code m} the minimal polynomial of {@code α},
     * which is a power of it.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Minimal_polynomial_(field_theory)">Wikipedia: Minimal polynomial (field
     * theory)</a>
     * @see <a href="https://en.wikipedia.org/wiki/Resultant">Wikipedia: Resultant</a>
     * @since 1.1
     */
    public Polynomial<RationalNumber> minimalPolynomial() {
        if (minimalPolynomial == null) {
            if (isRational()) {
                minimalPolynomial = RATIONAL_POLYNOMIALS.newElement(toRational().negation(), RationalNumber.ONE);
            } else {
                Polynomial<RationalNumber> m = field.getMinimalPolynomial();
                Polynomial<RationalNumber> p = RATIONAL_POLYNOMIALS.newElement(coefficients(polynomial));
                List<RationalNumber> points = new ArrayList<>();
                List<RationalNumber> values = new ArrayList<>();
                for (int x = 0; x <= m.degree(); x++) {
                    RationalNumber point = RationalNumber.of(x);
                    points.add(point);
                    values.add(m.resultant(RATIONAL_POLYNOMIALS.newElement(point).minus(p)));
                }
                Polynomial<RationalNumber> characteristic = RATIONAL_POLYNOMIALS.interpolate(points, values);
                minimalPolynomial = characteristic.squareFree().keySet().iterator().next().monic();
            }
        }
        return minimalPolynomial;
    }

    private static RationalNumber[] coefficients(Polynomial<RationalNumber> polynomial) {
        RationalNumber[] result = new RationalNumber[Math.max(polynomial.degree() + 1, 0)];
        for (int i = 0; i < result.length; i++) {
            result[i] = polynomial.getCoefficient(i);
        }
        return result;
    }

    /**
     * The non-negative square root, exactly: in this field, if it is in it, and otherwise in the
     * {@link AlgebraicNumberField#compositum(AlgebraicNumberField) compositum} of this field and that of the root, of
     * which the {@link AlgebraicNumberField#getRadicand() radicand} is this number. The root is the root of
     * {@code m(y²)}, for {@code m} the {@link #minimalPolynomial() minimal polynomial} of this number, that is nearest
     * to an approximation of it, with 60 digits (our choice). Of a rational number it is a rational number times
     * {@code √d}, for an integer {@code d} without square factors: {@code √8} is {@code 2 √2}.
     *
     * @throws IllegalSqrtException if it is negative
     * @since 1.1
     */
    public AlgebraicNumber squareRoot() {
        int signum = signum();
        if (signum < 0) {
            throw new IllegalSqrtException("Not a real number", "√(" + this + ")");
        }
        if (signum == 0) {
            return this;
        }
        if (isRational()) {
            AlgebraicNumber root = Terms.squareRoot(toRational());
            return root.in(field.compositum(root.getStructure()));
        }
        Polynomial<RationalNumber> m = minimalPolynomial();
        RationalNumber[] coefficients = new RationalNumber[2 * m.degree() + 1];
        Arrays.fill(coefficients, RationalNumber.ZERO);
        for (int i = 0; i <= m.degree(); i++) {
            coefficients[2 * i] = m.getCoefficient(i);
        }
        MathContext context = new MathContext(60);
        AlgebraicNumber root = AlgebraicNumberField.nearest(RATIONAL_POLYNOMIALS.newElement(coefficients),
            approximate(context).sqrt(context), context);
        AlgebraicNumberField rootField = root.getStructure();
        if (rootField.getDegree() > 2 || !rootField.getRadicand().isPresent()) {
            rootField.radicand(this);
        }
        return root.in(field.compositum(rootField));
    }

    /**
     * This number as a sum of rational numbers times products of powers of the generators of the fields it is made
     * of: those that are not a {@link AlgebraicNumberField#compositum(AlgebraicNumberField) compositum}. So
     * {@code √2 + √3}, rather than a polynomial in the generator of their compositum, and powers of square roots are
     * reduced with their {@link AlgebraicNumberField#getRadicand() radicand}. The key of the product {@code 1} is
     * empty; {@code 0} has no terms.
     *
     * @since 1.1
     */
    public Map<Map<AlgebraicNumber, Integer>, RationalNumber> terms() {
        return Terms.of(this);
    }

    /**
     * The field of an operation on this and an other number: of both, if they are of the same field, or if one is
     * rational, of the other, or else their compositum.
     */
    private AlgebraicNumberField common(AlgebraicNumber other) {
        if (other.field.equals(field) || other.isRational()) {
            return field;
        }
        if (isRational()) {
            return other.field;
        }
        return field.compositum(other.field);
    }

    @Override
    public AlgebraicNumber plus(AlgebraicNumber summand) {
        AlgebraicNumberField f = common(summand);
        return new AlgebraicNumber(f, in(f).polynomial.plus(summand.in(f).polynomial));
    }

    @Override
    public AlgebraicNumber minus(AlgebraicNumber subtrahend) {
        AlgebraicNumberField f = common(subtrahend);
        return new AlgebraicNumber(f, in(f).polynomial.minus(subtrahend.in(f).polynomial));
    }

    @Override
    public AlgebraicNumber negation() {
        return new AlgebraicNumber(field, polynomial.negation());
    }

    @Override
    public AlgebraicNumber times(AlgebraicNumber multiplier) {
        AlgebraicNumberField f = common(multiplier);
        return new AlgebraicNumber(f, f.reduce(in(f).polynomial.times(multiplier.in(f).polynomial)));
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
        return times(divisor.reciprocal());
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
     * Equal if it is the same number, also if it is in an other field.
     */
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof AlgebraicNumber that)) {
            return false;
        }
        if (isRational() || that.isRational()) {
            return isRational() && that.isRational() && toRational().equals(that.toRational());
        }
        if (field.equals(that.field)) {
            return polynomial.equals(that.polynomial);
        }
        if (!minimalPolynomial().equals(that.minimalPolynomial())) {
            return false;
        }
        // roots of the same irreducible polynomial, so equal if the same root, which is cheaper to find out than their
        // difference, in a compositum of the fields
        List<RationalNumber[]> intervals = AlgebraicNumberField.isolatingIntervals(minimalPolynomial());
        return rootIndex(intervals) == that.rootIndex(intervals);
    }

    /**
     * Which of the intervals it is in, of the real roots of its minimal polynomial. It is irrational, so not on the
     * rational bounds of one, and with bounds narrow enough it is inside one.
     */
    private int rootIndex(List<RationalNumber[]> intervals) {
        RationalNumber width = RationalNumber.ONE;
        while (true) {
            RationalNumber[] bounds = bounds(width);
            for (int i = 0; i < intervals.size(); i++) {
                if (bounds[0].compareTo(intervals.get(i)[0]) > 0 && bounds[1].compareTo(intervals.get(i)[1]) < 0) {
                    return i;
                }
            }
            width = width.dividedBy(16);
        }
    }

    /**
     * That of its {@link #minimalPolynomial()}, which does not depend on the field.
     */
    @Override
    public int hashCode() {
        return isRational() ? toRational().hashCode() : minimalPolynomial().hashCode();
    }

    /**
     * The polynomial in {@code α}, with the name of {@code α}, like {@code 1 + 2·√2}, or, if it is not just a polynomial
     * in a square root of a rational number, or one of degree more than 2, its {@link #terms()}, like
     * {@code √2 + √3}, or {@code √(1 + √2)}.
     */
    @Override
    public String toString() {
        if (isRational()) {
            return toRational().toString();
        }
        if (field.getParts().isEmpty() && (field.getDegree() > 2 && field.getRadicand().isEmpty() || Terms.isSquareRoot(field))) {
            return polynomial.toString();
        }
        StringBuilder result = new StringBuilder();
        for (Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber> term : terms().entrySet()) {
            RationalNumber c = term.getValue();
            if (!result.isEmpty()) {
                result.append(c.signum() < 0 ? " - " : " + ");
                c = c.abs();
            }
            List<String> factors = new ArrayList<>();
            for (Map.Entry<AlgebraicNumber, Integer> factor : term.getKey().entrySet()) {
                factors.add(generator(factor.getKey()) + (factor.getValue() > 1 ? TextUtils.superscript(factor.getValue()) : ""));
            }
            Collections.sort(factors);
            String product = String.join("·", factors);
            if (product.isEmpty()) {
                result.append(c);
            } else if (c.isOne()) {
                result.append(product);
            } else if (c.negation().isOne()) {
                result.append('-').append(product);
            } else {
                result.append(c).append('·').append(product);
            }
        }
        return result.toString();
    }

    /**
     * How a generator of a field that is not a compositum is written: as the square root of its radicand, or by the
     * name of the field.
     */
    private static String generator(AlgebraicNumber generator) {
        Optional<AlgebraicNumber> radicand = generator.getStructure().getRadicand();
        if (radicand.isPresent()) {
            String r = radicand.get().toString();
            return "√" + (r.matches("\\d+") ? r : "(" + r + ")");
        }
        return generator.getStructure().getRing().getVariable();
    }
}

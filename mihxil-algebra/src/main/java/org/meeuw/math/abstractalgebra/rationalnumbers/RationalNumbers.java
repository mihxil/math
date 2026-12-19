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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.complex.GaussianRationals;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.operators.*;
import org.meeuw.math.streams.StreamUtils;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

import static java.math.BigInteger.ONE;

/**
 * Implementation for the field of Rational Numbers, commonly referred to as ℚ
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 * @see org.meeuw.math.abstractalgebra.rationalnumbers
 * @see <a href="https://en.wikipedia.org/wiki/Rational_number">Wikipedia: Rational number</a>
 */
@Example(ScalarField.class)
@Singleton
public class RationalNumbers extends AbstractAlgebraicStructure<RationalNumber>
    implements ScalarField<RationalNumber, BigDecimalElement>, Streamable<RationalNumber>, Randomizable<RationalNumber> {

    public static final RationalNumbers INSTANCE = new RationalNumbers();

    private static final RationalNumber APPROX_PI = RationalNumber.of(new BigInteger(Utils.PI.replace(".", ""), 10), BigInteger.TEN.pow(Utils.PI.length() - 2));

    private RationalNumbers() {
        super(RationalNumber.class);
    }

    @Override
    @Synonym("0")
    public RationalNumber zero() {
        return RationalNumber.ZERO;
    }

    @Override
    @Synonym("1")
    public RationalNumber one() {
        return RationalNumber.ONE;
    }

    @Override
    public NavigableSet<AlgebraicComparisonOperator> getSupportedComparisonOperators() {
        return BasicComparisonOperator.ALL;
    }

    @Override
    public CompleteScalarField<BigDecimalElement> completedField() {
        return BigDecimalField.INSTANCE;
    }

    @Override
    public RationalNumber approx(BigDecimalElement bigDecimalElement) {
        return RationalNumber.of(bigDecimalElement.getValue());
    }

    @Override
    public BigDecimalElement complete(RationalNumber rationalNumber) {
        return BigDecimalElement.of(new BigDecimal(
            rationalNumber.getNumerator()).divide(new BigDecimal(rationalNumber.getDenominator()),
            ConfigurationService.getConfigurationAspect(MathContextConfiguration.class).getContext()
            ));
    }


    @Override
    public Set<AlgebraicStructure<?>> getSuperGroups() {
        return Collections.unmodifiableSet(new HashSet<AlgebraicStructure<?>>(Arrays.asList(
            BigDecimalField.INSTANCE,
            RealField.INSTANCE,
            GaussianRationals.INSTANCE
        )));
    }

    @Override
    public Stream<RationalNumber> stream() {
        return Stream.concat(
            Stream.of(zero()),
            StreamUtils.diagonalStream(
                (s) -> StreamUtils.reverseBigIntegerStream(BigInteger.valueOf(s), false),
                () -> StreamUtils.bigIntegerStream(ONE, false),
                (a, b) -> a.abs().gcd(b).equals(ONE) ? new RationalNumber(a.negate(), b) : null)
                .filter(Objects::nonNull)
                .flatMap(s -> Stream.of(s, s.negation()))
        );
    }

    @Override
    public RationalNumber nextRandom(Random random) {
        long numerator = random.nextLong();
        long denumator = 0L;
        while (denumator == 0L) {
            denumator = random.nextLong();
        }
        return RationalNumber.of(numerator, denumator);
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }

    @Override
    public int hashCode() {
        return 1;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof RationalNumbers;
    }

    @Override
    public String toString() {
        return "ℚ";
    }

    private static RationalNumber parseDecimal(String s, Matcher decimal) {
        final String integerPart = decimal.group(2);
        final String fraction = decimal.group(3);
        final String repeating = decimal.group(4).replace("\u0305", "");
        if (integerPart.isEmpty() && fraction.isEmpty() && repeating.isEmpty()) {
            throw new NotParsable("Invalid rational number: '" + s + "'");
        }
        // i.ffff(rrr) = (iffff + rrr / (10ᵏ - 1)) / 10ⁿ
        final BigInteger shifted = new BigInteger((integerPart.isEmpty() ? "0" : integerPart) + fraction);
        final BigInteger tenToN = BigInteger.TEN.pow(fraction.length());
        RationalNumber result;
        if (repeating.isEmpty()) {
            result = RationalNumber.of(shifted, tenToN);
        } else {
            final BigInteger nines = BigInteger.TEN.pow(repeating.length()).subtract(BigInteger.ONE);
            result = RationalNumber.of(shifted.multiply(nines).add(new BigInteger(repeating)), tenToN.multiply(nines));
        }
        return decimal.group(1) == null ? result : result.negation();
    }

    static Pattern PATTERN = Pattern.compile("^\\s*(?:(?:(-?\\d+)\\s+)?(-?\\d+)\\s*/\\s*(-?\\d+)|(-?\\d+))\\s*$");

    /**
     * In {@link org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration.Mode#INTEGER_AND_FRACTION} the integer part is directly followed by the superscripted numerator (e.g. {@code 2¹⁄₂}). Before unsuperscripting, a space must be inserted, otherwise the digits would merge.
     */
    static final Pattern INTEGER_BEFORE_SUPERSCRIPT = Pattern.compile("(\\d)(?=[⁰¹²³⁴⁵⁶⁷⁸⁹⁻])");

    /**
     * A decimal number, possibly with repeating digits at the end, which are {@link TextUtils#overLine(CharSequence) overlined} (as produced by
     * {@link org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration.Mode#DECIMAL_WITH_REPEAT}), e.g. {@code 0.16̅}.
     */
    static final Pattern DECIMAL = Pattern.compile("^\\s*(-)?(\\d*)\\.(\\d*)((?:\\d\u0305)*)\\s*$");

    /**
     * Parses a rational number. Accepted are integers ({@code 12}), fractions ({@code 1/3}, {@code ¹⁄₃}), mixed numbers ({@code 2 1/3}, {@code 2¹⁄₃}), and decimal numbers, possibly
     * with repeating digits overlined ({@code 0.25}, {@code 0.16̅}).
     */
    @Override
    public RationalNumber fromString(String s) {
        Matcher decimal = DECIMAL.matcher(s);
        if (decimal.matches()) {
            return parseDecimal(s, decimal);
        }
        s = INTEGER_BEFORE_SUPERSCRIPT.matcher(s).replaceAll("$1 ");
        s = TextUtils.unsuperscript(TextUtils.unsubscript(s));
        s = s.replace(TextUtils.FRACTION_SLASH, '/');
        Matcher m = PATTERN.matcher(s);
        if (!m.matches()) {
            throw new NotParsable("Invalid rational number: '" + s + "'");
        }
        if (m.group(4) != null) {
            // Just an integer
            return RationalNumber.of(new BigInteger(m.group(4)), BigInteger.ONE);
        } else if (m.group(1) != null && m.group(2) != null && m.group(3) != null) {
            // Mixed number: whole numerator/denominator
            BigInteger w = new BigInteger(m.group(1));
            BigInteger n = new BigInteger(m.group(2));
            BigInteger d = new BigInteger(m.group(3));
            BigInteger num = w.abs().multiply(d).add(n);
            if (w.signum() < 0) num = num.negate();
            return RationalNumber.of(num, d);
        } else if (m.group(2) != null && m.group(3) != null) {
            // Just a fraction
            return RationalNumber.of(new BigInteger(m.group(2)), new BigInteger(m.group(3)));
        } else {
            throw new NotParsable("Invalid rational number: " + s);
        }
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The field of rational numbers: fractions of two integers. Calculations are exact, since numerator and denominator can become arbitrarily big.",
            JavadocLinks.of(RationalNumbers.class)));
    }
}

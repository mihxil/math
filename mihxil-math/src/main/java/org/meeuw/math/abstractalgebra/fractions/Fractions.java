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

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

/**
 * The field of {@link Fraction}s: a lightweight (int based) implementation of the rational numbers ℚ, for numbers that are known to stay small.
 * <p>
 * The elements of this field are exact, but limited in size. Operations that would overflow an {@code int} throw
 * an {@link org.meeuw.math.exceptions.OverflowException}.
 *
 * @since 1.0
 * @see <a href="https://en.wikipedia.org/wiki/Rational_number">Wikipedia: Rational number</a>
 */
@Example(ScalarField.class)
@Singleton
public class Fractions extends AbstractAlgebraicStructure<Fraction>
    implements ScalarField<Fraction, RealNumber>, Streamable<Fraction>, Randomizable<Fraction> {

    public static final Fractions INSTANCE = new Fractions();

    private static final Pattern PATTERN = Pattern.compile("^\\s*(-?\\d+)\\s*(?:/\\s*(-?\\d+))?\\s*$");

    private Fractions() {
        super(Fraction.class);
    }

    @Override
    @Synonym("0")
    public Fraction zero() {
        return Fraction.ZERO;
    }

    @Override
    @Synonym("1")
    public Fraction one() {
        return Fraction.ONE;
    }

    @Override
    public CompleteScalarField<RealNumber> completedField() {
        return RealField.INSTANCE;
    }

    @Override
    public Fraction approx(RealNumber realNumber) {
        // continued fraction expansion, as long as the result fits
        double value = realNumber.doubleValue();
        long n0 = 0, d0 = 1, n1 = 1, d1 = 0;
        double x = value;
        for (int i = 0; i < 32; i++) {
            long a = (long) Math.floor(x);
            long n2 = a * n1 + n0;
            long d2 = a * d1 + d0;
            if (n2 > Integer.MAX_VALUE || n2 < Integer.MIN_VALUE || d2 > Integer.MAX_VALUE) {
                break;
            }
            n0 = n1; d0 = d1; n1 = n2; d1 = d2;
            double fraction = x - a;
            if (Math.abs(value - (double) n1 / d1) < Math.ulp(value) || fraction == 0) {
                break;
            }
            x = 1 / fraction;
        }
        return Fraction.of(n1, d1);
    }

    @Override
    public RealNumber complete(Fraction fraction) {
        return fraction.toRealNumber();
    }

    @Override
    public Set<AlgebraicStructure<?>> getSuperGroups() {
        return Collections.singleton(RealField.INSTANCE);
    }

    @Override
    public Stream<Fraction> stream() {
        return Stream.concat(
            Stream.of(zero()),
            Stream.iterate(2, s -> s + 1)
                .flatMap(sum -> IntStream.range(1, sum)
                    .filter(a -> gcd(a, sum - a) == 1)
                    .boxed()
                    .flatMap(a -> Stream.of(Fraction.of(a, sum - a), Fraction.of(-a, sum - a)))));
    }

    @Override
    public Fraction nextRandom(Random random) {
        return Fraction.of(random.nextInt(101) - 50, random.nextInt(10) + 1);
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }

    /**
     * Parses e.g. {@code 3}, {@code -3/2} or {@code ³⁄₂}.
     */
    @Override
    public Fraction fromString(String s) {
        String normalized = TextUtils.unsuperscript(TextUtils.unsubscript(s)).replace(TextUtils.FRACTION_SLASH, '/');
        Matcher m = PATTERN.matcher(normalized);
        if (!m.matches()) {
            throw new NotParsable("Invalid fraction: '" + s + "'");
        }
        long denominator = m.group(2) == null ? 1 : Long.parseLong(m.group(2));
        if (denominator == 0) {
            throw new NotParsable("Invalid fraction (zero denominator): '" + s + "'");
        }
        return Fraction.of(Long.parseLong(m.group(1)), denominator);
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The field of rational numbers, with elements stored as two ints. Exact, but limited in size: operations overflowing an int throw an exception.",
            JavadocLinks.of(Fractions.class)));
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a;
    }

    @Override
    public int hashCode() {
        return 2;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Fractions;
    }

    @Override
    public String toString() {
        return "ℚ₃₂";
    }
}

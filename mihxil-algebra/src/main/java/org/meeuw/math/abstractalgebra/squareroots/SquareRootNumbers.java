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
package org.meeuw.math.abstractalgebra.squareroots;

import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.operators.*;
import org.meeuw.math.text.JavadocLinks;

/**
 * The field of {@link SquareRootNumber}s: real numbers that are sums of rational multiples of square roots of
 * integers, like {@code (15 + 7√5)/4}. It contains the rational numbers, and is closed under addition,
 * multiplication and division, and calculations in it are exact. Square roots of its numbers are in it only
 * sometimes ({@link SquareRootNumber#exactSqrt()}): those of rational numbers are, and that of {@code 3 + 2√2},
 * {@code 1 + √2}, too, but that of {@code √2} is not.
 * <p>
 * It is the union of the multiquadratic fields {@code ℚ(√2, √3, √5, …)}, the smallest field that contains the
 * rational numbers and the square roots of all positive rational numbers.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Quadratic_field">Wikipedia: Quadratic field</a>
 * @see <a href="https://en.wikipedia.org/wiki/Square_root#Square_roots_of_positive_integers">Wikipedia: Square roots of positive integers</a>
 * @since 1.1
 */
@Singleton
public class SquareRootNumbers extends AbstractAlgebraicStructure<SquareRootNumber>
    implements ScalarField<SquareRootNumber, BigDecimalElement>, Streamable<SquareRootNumber>, Randomizable<SquareRootNumber> {

    public static final SquareRootNumbers INSTANCE = new SquareRootNumbers();

    private static final long[] RANDOM_RADICANDS = {1, 2, 3, 5, 6, 7, 10};

    /**
     * Those of a {@link Field}, and the {@link BasicAlgebraicUnaryOperator#SQRT square root}, though that is only in
     * the field for some elements, see {@link SquareRootNumber#exactSqrt()}.
     */
    public static final NavigableSet<AlgebraicUnaryOperator> UNARY_OPERATORS = CollectionUtils.navigableSet(
        Field.UNARY_OPERATORS,
        BasicAlgebraicUnaryOperator.SQRT
    );

    private SquareRootNumbers() {
        super(SquareRootNumber.class);
    }

    @Override
    @Synonym("0")
    public SquareRootNumber zero() {
        return SquareRootNumber.ZERO;
    }

    @Override
    @Synonym("1")
    public SquareRootNumber one() {
        return SquareRootNumber.ONE;
    }

    /**
     * The golden ratio, (1 + √5) / 2, exactly.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Golden_ratio">Wikipedia: Golden ratio</a>
     * @since 1.1
     */
    @Synonym("𝜑")
    public SquareRootNumber phi() {
        return one().plus(SquareRootNumber.of(5).exactSqrt()).dividedBy(2);
    }


    @Override
    public NavigableSet<AlgebraicComparisonOperator> getSupportedComparisonOperators() {
        return BasicComparisonOperator.ALL;
    }

    @Override
    public NavigableSet<AlgebraicUnaryOperator> getSupportedUnaryOperators() {
        return UNARY_OPERATORS;
    }

    @Override
    public CompleteScalarField<BigDecimalElement> completedField() {
        return BigDecimalField.INSTANCE;
    }

    /**
     * The rational number nearest to it, see {@link RationalNumbers#approx(BigDecimalElement)}.
     */
    @Override
    public SquareRootNumber approx(BigDecimalElement bigDecimalElement) {
        return SquareRootNumber.of(RationalNumbers.INSTANCE.approx(bigDecimalElement));
    }

    @Override
    public BigDecimalElement complete(SquareRootNumber squareRootNumber) {
        return squareRootNumber.bigDecimalElement();
    }

    @Override
    public Set<AlgebraicStructure<?>> getSuperGroups() {
        return Set.of(BigDecimalField.INSTANCE, RealField.INSTANCE);
    }

    /**
     * All of them, in levels: level {@code n} has those with coefficients among the first {@code n} rational
     * numbers of {@link RationalNumbers#stream()}, of the square roots of the first {@code n} square-free numbers,
     * which were not in an earlier level.
     */
    @Override
    public Stream<SquareRootNumber> stream() {
        return IntStream.iterate(1, n -> n + 1)
            .boxed()
            .flatMap(this::level);
    }

    private Stream<SquareRootNumber> level(int n) {
        List<RationalNumber> coefficients = RationalNumbers.INSTANCE.stream()
            .limit(n)
            .toList();
        List<BigInteger> radicands = Stream.iterate(BigInteger.ONE, i -> i.add(BigInteger.ONE))
            .filter(i -> SquareRootNumber.squareFree(i)[0].equals(BigInteger.ONE))
            .limit(n)
            .toList();
        return Stream.iterate(new int[n], Objects::nonNull, counters -> next(counters, n))
            .filter(counters -> counters[n - 1] != 0 || Arrays.stream(counters).anyMatch(i -> i == n - 1))
            .map(counters -> {
                SquareRootNumber result = zero();
                for (int i = 0; i < n; i++) {
                    result = result.plus(SquareRootNumber.of(coefficients.get(counters[i]), radicands.get(i)));
                }
                return result;
            });
    }

    /**
     * The next array of digits in base {@code base}, or {@code null} after the last one.
     */
    private static int[] next(int[] counters, int base) {
        int[] result = counters.clone();
        for (int i = 0; i < result.length; i++) {
            if (++result[i] < base) {
                return result;
            }
            result[i] = 0;
        }
        return null;
    }

    /**
     * Sums of up to three terms, with radicands from 1 to 10, and coefficients with small numerators and
     * denominators.
     */
    @Override
    public SquareRootNumber nextRandom(Random random) {
        SquareRootNumber result = zero();
        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            RationalNumber coefficient = RationalNumber.of(random.nextInt(41) - 20, 1 + random.nextInt(12));
            long radicand = RANDOM_RADICANDS[random.nextInt(RANDOM_RADICANDS.length)];
            result = result.plus(SquareRootNumber.of(coefficient, BigInteger.valueOf(radicand)));
        }
        return result;
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }

    @Override
    public int hashCode() {
        return SquareRootNumbers.class.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof SquareRootNumbers;
    }

    @Override
    public String toString() {
        return "ℚ(√)";
    }

    /**
     * A term: a sign, a rational coefficient (optional if there is a square root), and a square root.
     */
    private static final Pattern TERM = Pattern.compile(
        "\\s*([+\\-−])?\\s*(\\d+(?:\\s*/\\s*\\d+)?)?\\s*[·*⋅]?\\s*(?:(?:√|sqrt)\\s*\\(?\\s*(\\d+)\\s*\\)?)?\\s*(?:/\\s*(\\d+))?\\s*");

    /**
     * A sum in parentheses, divided by a number.
     */
    private static final Pattern DIVIDED = Pattern.compile("^\\s*\\((.*)\\)\\s*/\\s*(\\d+)\\s*$");

    /**
     * Reads what {@link SquareRootNumber#toString()} writes, like {@code (15 + 7√5)/4} or {@code 1 - √2}, and
     * rational numbers as {@link RationalNumbers#fromString(String)} does. {@code sqrt(5)} can be written for
     * {@code √5}.
     */
    @Override
    public SquareRootNumber fromString(String s) {
        try {
            return SquareRootNumber.of(RationalNumbers.INSTANCE.fromString(s));
        } catch (NotParsable notRational) {
            Matcher divided = DIVIDED.matcher(s);
            if (divided.matches()) {
                return sum(divided.group(1), s).dividedBy(Long.parseLong(divided.group(2)));
            }
            return sum(s, s);
        }
    }

    private SquareRootNumber sum(String sum, String original) {
        SquareRootNumber result = zero();
        Matcher term = TERM.matcher(sum);
        int position = 0;
        boolean any = false;
        while (position < sum.length()) {
            if (!term.find(position) || term.start() != position || term.end() == position
                || (term.group(2) == null && term.group(3) == null)
                || (any && term.group(1) == null)) {
                throw new NotParsable("Invalid square root number: '" + original + "'");
            }
            RationalNumber coefficient = term.group(2) == null ? RationalNumber.ONE : RationalNumbers.INSTANCE.fromString(term.group(2));
            if (term.group(4) != null) {
                coefficient = coefficient.dividedBy(BigInteger.valueOf(Long.parseLong(term.group(4))));
            }
            if (term.group(1) != null && !term.group(1).equals("+")) {
                coefficient = coefficient.negation();
            }
            BigInteger radicand = term.group(3) == null ? BigInteger.ONE : new BigInteger(term.group(3));
            result = result.plus(SquareRootNumber.of(coefficient, radicand));
            position = term.end();
            any = true;
        }
        if (!any) {
            throw new NotParsable("Invalid square root number: '" + original + "'");
        }
        return result;
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The field of sums of rational multiples of square roots, like (15 + 7√5)/4. Calculations are exact; square roots are in it only sometimes.",
            JavadocLinks.of(SquareRootNumbers.class)));
    }
}

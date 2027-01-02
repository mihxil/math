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

import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.polynomial.Factorization;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

/**
 * The field of all real algebraic numbers: the real roots of polynomials with rational coefficients. Its elements are
 * {@link AlgebraicNumber}s, of the {@link AlgebraicNumberField} that they are in, and numbers of different such fields
 * are calculated with in their {@link AlgebraicNumberField#compositum(AlgebraicNumberField) compositum}. This is the
 * structure of the real and imaginary parts of complex algebraic numbers.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Algebraic_number">Wikipedia: Algebraic number</a>
 * @since 1.1
 */
public class RealAlgebraicNumbers extends AbstractAlgebraicStructure<AlgebraicNumber>
    implements ScalarField<AlgebraicNumber, BigDecimalElement>, Randomizable<AlgebraicNumber>, Streamable<AlgebraicNumber> {

    @Example(ScalarField.class)
    public static final RealAlgebraicNumbers INSTANCE = new RealAlgebraicNumbers();

    /**
     * The numbers that {@link #nextRandom(Random)} makes numbers with: the square roots of 2 and 3, and the cube root of
     * 2. Our choice.
     */
    private static final AlgebraicNumber[] RANDOM_GENERATORS = {
        Terms.squareRoot(RationalNumber.of(2)),
        Terms.squareRoot(RationalNumber.of(3)),
        AlgebraicNumberField.CUBE_ROOT_OF_TWO.generator()
    };

    private RealAlgebraicNumbers() {
        super(AlgebraicNumber.class);
    }

    /**
     * Those of {@link ScalarField}, and {@link BasicAlgebraicUnaryOperator#SQRT}: the square root of a number that is not
     * negative is a real algebraic number, see {@link AlgebraicNumber#exactSqrt()}. Not of an
     * {@link AlgebraicNumberField}, as it is often in another one.
     */
    static final NavigableSet<AlgebraicUnaryOperator> UNARY_OPERATORS = CollectionUtils.navigableSet(ScalarField.UNARY_OPERATORS, BasicAlgebraicUnaryOperator.SQRT);

    /**
     * @since 1.1
     */
    @Override
    public NavigableSet<AlgebraicUnaryOperator> getSupportedUnaryOperators() {
        return UNARY_OPERATORS;
    }

    @Override
    @Synonym("0")
    public AlgebraicNumber zero() {
        return AlgebraicNumberField.RATIONALS.zero();
    }

    @Override
    @Synonym("1")
    public AlgebraicNumber one() {
        return AlgebraicNumberField.RATIONALS.one();
    }

    /**
     * A rational number, as an algebraic number.
     */
    public AlgebraicNumber of(RationalNumber rational) {
        return AlgebraicNumberField.RATIONALS.element(rational);
    }

    @Override
    public boolean multiplicationIsCommutative() {
        return true;
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }

    /**
     * All of them, each once, by the height {@code n + |a₀| + ... + |aₙ|} of their minimal polynomial
     * {@code aₙ xⁿ + ... + a₀} with integer coefficients without common divisor, and {@code aₙ > 0}, of which there are
     * finitely many for every height: the rational numbers, by the polynomials of degree 1, and the other ones as the
     * {@link AlgebraicNumberField#realRoots(Polynomial) real roots} of the irreducible ones.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Algebraic_number#Properties">Wikipedia: Algebraic number, the algebraic numbers are countable</a>
     */
    @Override
    public Stream<AlgebraicNumber> stream() {
        return LongStream.iterate(2, h -> h + 1)
            .boxed()
            .flatMap(this::ofHeight);
    }

    /**
     * The numbers of a height, which are calculated once, since a stream of pairs of them restarts it again and again.
     */
    private final Map<Long, List<AlgebraicNumber>> heights = new ConcurrentHashMap<>();

    private Stream<AlgebraicNumber> ofHeight(long height) {
        List<AlgebraicNumber> result = heights.get(height);
        if (result == null) {
            result = calculateHeight(height);
            heights.put(height, result);
        }
        return result.stream();
    }

    private List<AlgebraicNumber> calculateHeight(long height) {
        return IntStream.rangeClosed(1, (int) height - 1)
            .boxed()
            .flatMap(degree -> coefficients(degree + 1, height - degree)
                .filter(c -> c[degree] > 0)
                .filter(c -> Arrays.stream(c).mapToObj(BigInteger::valueOf).reduce(BigInteger.ZERO, BigInteger::gcd).equals(BigInteger.ONE))
                .flatMap(c -> roots(degree, c)))
            .toList();
    }

    private Stream<AlgebraicNumber> roots(int degree, long[] c) {
        if (degree == 1) {
            return Stream.of(of(RationalNumber.of(-c[0], c[1])));
        }
        if (c[0] == 0) {
            // divisible by x
            return Stream.empty();
        }
        RationalNumber[] coefficients = Arrays.stream(c).mapToObj(RationalNumber::of).toArray(RationalNumber[]::new);
        Polynomial<RationalNumber> polynomial = PolynomialRing.RATIONAL_POLYNOMIALS.newElement(coefficients);
        Map<Polynomial<RationalNumber>, Integer> factors = Factorization.of(polynomial).factors();
        if (factors.size() != 1 || factors.values().iterator().next() != 1) {
            return Stream.empty();
        }
        return AlgebraicNumberField.realRoots(polynomial).stream();
    }

    /**
     * All arrays of {@code length} integers of which the absolute values add up to {@code sum}.
     */
    private static Stream<long[]> coefficients(int length, long sum) {
        if (length == 1) {
            return sum == 0 ? Stream.of(new long[]{0}) : Stream.of(new long[]{sum}, new long[]{-sum});
        }
        return LongStream.rangeClosed(-sum, sum)
            .boxed()
            .flatMap(first -> coefficients(length - 1, sum - Math.abs(first))
                .map(rest -> {
                    long[] result = new long[length];
                    result[0] = first;
                    System.arraycopy(rest, 0, result, 1, length - 1);
                    return result;
                }));
    }

    @Override
    public CompleteScalarField<BigDecimalElement> completedField() {
        return BigDecimalField.INSTANCE;
    }

    /**
     * The rational number nearest to it, see {@link RationalNumbers#approx(BigDecimalElement)}.
     */
    @Override
    public AlgebraicNumber approx(BigDecimalElement bigDecimalElement) {
        return of(RationalNumbers.INSTANCE.approx(bigDecimalElement));
    }

    @Override
    public BigDecimalElement complete(AlgebraicNumber algebraicNumber) {
        return algebraicNumber.bigDecimalElement();
    }

    @Override
    public Set<AlgebraicStructure<?>> getSuperGroups() {
        return Set.of(BigDecimalField.INSTANCE, RealField.INSTANCE);
    }

    /**
     * A rational number, times one of a few {@link #RANDOM_GENERATORS}, plus a rational number.
     */
    @Override
    public AlgebraicNumber nextRandom(Random random) {
        AlgebraicNumber generator = RANDOM_GENERATORS[random.nextInt(RANDOM_GENERATORS.length)];
        return generator.times(RationalNumber.of(random.nextInt(11) - 5, 1 + random.nextInt(4)))
            .plus(of(RationalNumber.of(random.nextInt(11) - 5, 1 + random.nextInt(4))));
    }

    /**
     * Parses a rational number, or one times (real) {@code n}-th roots of them, like {@code 3/4}, {@code √2},
     * {@code 2√3}, {@code 2·√(1/2)}, {@code ∛2}, {@code ∜2}, {@code ⁵√2} or {@code √3·∛2}.
     */
    @Override
    public AlgebraicNumber fromString(String string) {
        AlgebraicNumber result = null;
        int depth = 0;
        int start = 0;
        String s = string.strip();
        for (int i = 0; i <= s.length(); i++) {
            char c = i < s.length() ? s.charAt(i) : '·';
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (depth == 0 && (c == '·' || c == '*') && (i == s.length() || i > start && s.substring(start, i).chars().anyMatch(RealAlgebraicNumbers::isRootSign) && s.substring(i + 1).chars().anyMatch(RealAlgebraicNumbers::isRootSign))) {
                AlgebraicNumber factor = factor(s.substring(start, i));
                result = result == null ? factor : result.times(factor);
                start = i + 1;
            }
        }
        return result;
    }

    private static boolean isRootSign(int c) {
        return c == '√' || c == '∛' || c == '∜';
    }

    /**
     * A rational number, or one times the {@code n}-th root of one.
     */
    private AlgebraicNumber factor(String string) {
        String s = string.strip();
        int root = -1;
        int n = 2;
        for (int i = 0; i < s.length() && root < 0; i++) {
            switch (s.charAt(i)) {
                case '√' -> root = i;
                case '∛' -> { root = i; n = 3; }
                case '∜' -> { root = i; n = 4; }
                default -> { }
            }
        }
        if (root < 0) {
            return of(RationalNumbers.INSTANCE.fromString(s));
        }
        int start = root;
        while (start > 0 && Character.isDigit(TextUtils.unsuperscript(s.charAt(start - 1))) && TextUtils.unsuperscript(s.charAt(start - 1)) != s.charAt(start - 1)) {
            start--;
        }
        if (start < root) {
            n = Integer.parseInt(TextUtils.unsuperscript(s.substring(start, root)));
        }
        String coefficient = s.substring(0, start).replace("·", "").replace("*", "").strip();
        String radicand = s.substring(root + 1).strip();
        if (radicand.startsWith("(") && radicand.endsWith(")")) {
            radicand = radicand.substring(1, radicand.length() - 1);
        }
        RationalNumber c = switch (coefficient) {
            case "" -> RationalNumber.ONE;
            case "-" -> RationalNumber.ONE.negation();
            default -> RationalNumbers.INSTANCE.fromString(coefficient);
        };
        return of(RationalNumbers.INSTANCE.fromString(radicand)).realRoot(n).times(c);
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The real algebraic numbers: the real roots of polynomials with rational coefficients, with exact arithmetic.",
            JavadocLinks.of(RealAlgebraicNumbers.class)));
    }

    @Override
    public @NonNull String toString() {
        return "𝔸ᵣ";
    }
}

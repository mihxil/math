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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Example;
import org.meeuw.math.Randomizable;
import org.meeuw.math.Synonym;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.polynomial.Factorization;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.exceptions.InvalidStructureCreationException;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

/**
 * The field {@code ℚ(α)} of the rational numbers extended with a real root {@code α} of an irreducible polynomial
 * {@code m} with rational coefficients, its minimal polynomial: the numbers {@code c₀ + c₁ α + ... + cₙ₋₁ αⁿ⁻¹}, with
 * rational coefficients {@code cᵢ}, of which {@code n} is the degree of {@code m}. They are calculated with exactly:
 * multiplied modulo {@code m}, as {@code m(α) = 0}, and divided by the inverse modulo {@code m}, which exists, as
 * {@code m} is irreducible.
 * <p>
 * Which root {@code α} is, is kept as an interval with rational bounds that contains only that root of {@code m}, found
 * with a Sturm sequence, and made smaller when that is needed to tell the sign of a number, or to approximate it.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Algebraic_number_field">Wikipedia: Algebraic number field</a>
 * @see <a href="https://en.wikipedia.org/wiki/Minimal_polynomial_(field_theory)">Wikipedia: Minimal polynomial (field
 * theory)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Sturm%27s_theorem">Wikipedia: Sturm's theorem</a>
 * @since 1.1
 */
public class AlgebraicNumberField extends AbstractAlgebraicStructure<AlgebraicNumber>
    implements ScalarField<AlgebraicNumber, BigDecimalElement>, Streamable<AlgebraicNumber>, Randomizable<AlgebraicNumber> {

    private static final Map<List<Object>, AlgebraicNumberField> INSTANCES = new ConcurrentHashMap<>();

    private static final Map<Set<AlgebraicNumberField>, AlgebraicNumberField> COMPOSITA = new ConcurrentHashMap<>();

    /**
     * The field of the real cube root of {@code 2}, the root of {@code x³ - 2}.
     */
    @Example(Field.class)
    public static final AlgebraicNumberField CUBE_ROOT_OF_TWO = of(
        PolynomialRing.RATIONAL_POLYNOMIALS.fromString("x^3 - 2"), 0);

    /**
     * The rational numbers, as the field of the root of {@code x}.
     */
    static final AlgebraicNumberField RATIONALS = of(PolynomialRing.RATIONAL_POLYNOMIALS.newElement(RationalNumber.ZERO, RationalNumber.ONE), 0);

    private final Polynomial<RationalNumber> minimal;
    private final int index;
    private final List<Polynomial<RationalNumber>> sturm;
    private final PolynomialRing<RationalNumber> ring;
    private final AlgebraicNumber zero;
    private final AlgebraicNumber one;

    /**
     * The interval {@code (lower, upper]} that contains {@code α} and no other root of the minimal polynomial. For a
     * minimal polynomial of degree 1, {@code α} is rational, and both are {@code α}.
     */
    private RationalNumber lower;
    private RationalNumber upper;

    /**
     * The coefficients of the minimal polynomial, times the least common multiple of their denominators, for
     * {@link #sign(BigInteger, BigInteger)}.
     */
    private BigInteger[] integerMinimal;

    /**
     * The fields that are known to be contained in this one, with what their {@link #generator()} is in this one.
     */
    private final Map<AlgebraicNumberField, AlgebraicNumber> embeddings = new ConcurrentHashMap<>();

    /**
     * If it is the compositum of two fields, those.
     */
    private volatile List<AlgebraicNumberField> parts = List.of();

    /**
     * If {@link #generator() α} is the {@link #rootIndex n}-th root of a number, that number.
     */
    private volatile AlgebraicNumber radicand;

    /**
     * The {@code n} of the {@link #radicand}: {@code 2} for a square root.
     */
    private volatile int rootIndex = 2;

    /**
     * How the numbers of a compositum are written in products of powers of the generators of its parts, once that is
     * calculated, see {@link Terms}.
     */
    volatile Terms.Basis basis;

    /**
     * The field of a real root of an irreducible polynomial.
     *
     * @param polynomial an irreducible polynomial with rational coefficients
     * @param index      which of its real roots, counted from {@code 0}, from small to large
     * @throws InvalidStructureCreationException if it is not irreducible, or has no such root
     */
    public static AlgebraicNumberField of(Polynomial<RationalNumber> polynomial, int index) {
        Polynomial<RationalNumber> monic = PolynomialRing.RATIONAL_POLYNOMIALS.newElement(coefficients(polynomial)).monic();
        return INSTANCES.computeIfAbsent(List.of(monic, index), k -> new AlgebraicNumberField(monic, index));
    }

    /**
     * The fields of the real roots of a polynomial with rational coefficients: of every root of every irreducible
     * factor of it, so not those with a rational root (which are the rational numbers themselves) and not those
     * without real roots.
     */
    public static List<AlgebraicNumber> realRoots(Polynomial<RationalNumber> polynomial) {
        List<AlgebraicNumber> result = new ArrayList<>();
        for (Polynomial<RationalNumber> factor : Factorization.of(polynomial).factors().keySet()) {
            if (factor.degree() < 2) {
                continue;
            }
            int count = rootCount(sturm(factor.monic()));
            for (int i = 0; i < count; i++) {
                result.add(of(factor, i).generator());
            }
        }
        return result;
    }

    private AlgebraicNumberField(Polynomial<RationalNumber> minimal, int index) {
        super(AlgebraicNumber.class);
        if (minimal.degree() < 1) {
            throw new InvalidStructureCreationException(minimal + " has no roots");
        }
        Factorization factorization = Factorization.of(minimal);
        if (factorization.factors().size() != 1 || factorization.factors().values().iterator().next() != 1) {
            throw new InvalidStructureCreationException(minimal + " is not irreducible: " + factorization);
        }
        this.minimal = minimal;
        this.index = index;
        this.sturm = sturm(minimal);
        this.ring = PolynomialRing.of(RationalNumbers.INSTANCE, name(minimal, index));
        List<RationalNumber[]> intervals = isolate(sturm, rootCount(sturm));
        if (index < 0 || index >= intervals.size()) {
            throw new InvalidStructureCreationException(minimal + " has no real root " + index + ", it has " + intervals.size());
        }
        this.lower = intervals.get(index)[0];
        this.upper = intervals.get(index)[1];
        this.zero = new AlgebraicNumber(this, ring.zero());
        this.one = new AlgebraicNumber(this, ring.one());
        int n = minimal.degree();
        if (n >= 2 && pure(minimal) && minimal.getCoefficient(0).signum() < 0 && index == (n % 2 == 0 ? 1 : 0)) {
            // the positive root of xⁿ - c
            this.radicand = element(minimal.getCoefficient(0).negation());
            this.rootIndex = n;
        }
    }

    /**
     * Whether the polynomial is {@code xⁿ + c}.
     */
    private static boolean pure(Polynomial<RationalNumber> polynomial) {
        for (int i = 1; i < polynomial.degree(); i++) {
            if (!polynomial.getCoefficient(i).isZero()) {
                return false;
            }
        }
        return true;
    }

    /**
     * The two fields of which this is the {@link #compositum(AlgebraicNumberField) compositum}, if it was made as one
     * (and did not contain one of them), and otherwise none.
     *
     * @since 1.1
     */
    public List<AlgebraicNumberField> getParts() {
        return parts;
    }

    /**
     * If {@link #generator() α} is known to be the real {@link #getRootIndex() n}-th root of a number (the positive one,
     * if {@code n} is even): that number. So {@code 2} for {@code ℚ(√2)}, and for {@code ℚ(∛2)}, and {@code 1 + √2}
     * for the field that {@link AlgebraicNumber#squareRoot()} of {@code 1 + √2} is in.
     *
     * @since 1.1
     */
    public Optional<AlgebraicNumber> getRadicand() {
        return Optional.ofNullable(radicand);
    }

    /**
     * The {@code n} of the root that {@link #generator() α} is of its {@link #getRadicand() radicand}, if it has one:
     * {@code 2} for {@code ℚ(√2)}, and {@code 3} for {@code ℚ(∛2)}.
     *
     * @since 1.1
     */
    public int getRootIndex() {
        return rootIndex;
    }

    void parts(AlgebraicNumberField a, AlgebraicNumberField b) {
        if (parts.isEmpty() && radicand == null) {
            parts = List.of(a, b);
        }
    }

    void radicand(AlgebraicNumber number, int n) {
        if (radicand == null && parts.isEmpty()) {
            rootIndex = n;
            radicand = number;
        }
    }

    /**
     * The real root of a polynomial nearest to a value, as the generator of its field, of the root of the
     * irreducible factor of which it is: so that {@code value} is that root, if it is one, when it is given precisely
     * enough to tell the roots apart.
     */
    static AlgebraicNumber nearest(Polynomial<RationalNumber> polynomial, BigDecimal value, MathContext context) {
        // the intervals of the real roots of its irreducible factors, with their Sturm sequences, of which those are
        // halved, until one is certainly the nearest, or they are as small as the precision: only for that one root a
        // field is made
        record Candidate(Polynomial<RationalNumber> factor, List<Polynomial<RationalNumber>> sturm, int index, RationalNumber[] interval) {
        }
        List<Candidate> candidates = new ArrayList<>();
        for (Polynomial<RationalNumber> factor : Factorization.of(polynomial).factors().keySet()) {
            if (factor.degree() < 2) {
                continue;
            }
            Polynomial<RationalNumber> monic = factor.monic();
            List<Polynomial<RationalNumber>> sturm = sturm(monic);
            List<RationalNumber[]> intervals = isolate(sturm, rootCount(sturm));
            for (int i = 0; i < intervals.size(); i++) {
                candidates.add(new Candidate(monic, sturm, i, intervals.get(i)));
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException(polynomial + " has no real roots");
        }
        RationalNumber x = RationalNumber.of(value);
        // smaller than the value is precise; our choice
        RationalNumber precision = RationalNumber.of(BigInteger.ONE, BigInteger.TEN.pow(Math.max(context.getPrecision() - 10, 10)));
        while (true) {
            // the largest distance of each to the value, and the smallest, of which those with a smallest distance
            // larger than the least largest one are not the nearest
            RationalNumber least = null;
            for (Candidate c : candidates) {
                RationalNumber far = max(x.minus(c.interval()[0]).abs(), x.minus(c.interval()[1]).abs());
                if (least == null || far.compareTo(least) < 0) {
                    least = far;
                }
            }
            RationalNumber bound = least;
            candidates.removeIf(c -> nearDistance(x, c.interval()).compareTo(bound) > 0);
            if (candidates.size() == 1 || candidates.stream().allMatch(c -> c.interval()[1].minus(c.interval()[0]).compareTo(precision) < 0)) {
                break;
            }
            for (Candidate c : candidates) {
                RationalNumber[] interval = c.interval();
                if (interval[1].minus(interval[0]).compareTo(precision) < 0) {
                    continue;
                }
                RationalNumber middle = interval[0].plus(interval[1]).dividedBy(2);
                if (variations(c.sturm(), interval[0]) - variations(c.sturm(), middle) == 1) {
                    interval[1] = middle;
                } else {
                    interval[0] = middle;
                }
            }
        }
        Candidate nearest = candidates.stream()
            .min(Comparator.comparing(c -> c.interval()[0].plus(c.interval()[1]).dividedBy(2).minus(x).abs()))
            .orElseThrow();
        return of(nearest.factor(), nearest.index()).generator();
    }

    private static RationalNumber max(RationalNumber a, RationalNumber b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    /**
     * The smallest distance of a number to an interval: zero if it is in it.
     */
    private static RationalNumber nearDistance(RationalNumber x, RationalNumber[] interval) {
        if (x.compareTo(interval[0]) >= 0 && x.compareTo(interval[1]) <= 0) {
            return RationalNumber.ZERO;
        }
        return x.compareTo(interval[0]) < 0 ? interval[0].minus(x) : x.minus(interval[1]);
    }

    /**
     * The smallest field that contains this one and the other: their compositum {@code ℚ(α, β)}, as a field
     * {@code ℚ(γ)} of a primitive element {@code γ = α + k β}, in which the {@link AlgebraicNumber numbers} of both can be
     * {@link AlgebraicNumber#in(AlgebraicNumberField) written}. If one of them contains the other, it is that one.
     * Numbers of different fields are calculated with in their compositum.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Compositum">Wikipedia: Compositum</a>
     * @see <a href="https://en.wikipedia.org/wiki/Primitive_element_theorem">Wikipedia: Primitive element theorem</a>
     * @since 1.1
     */
    public AlgebraicNumberField compositum(AlgebraicNumberField other) {
        if (equals(other) || other.getDegree() == 1 || image(other).isPresent()) {
            return this;
        }
        if (getDegree() == 1 || other.image(this).isPresent()) {
            return other;
        }
        return COMPOSITA.computeIfAbsent(Set.of(this, other), k -> Composita.of(this, other));
    }

    /**
     * What the {@link #generator()} of an other field is in this one, if this one is known to contain it: directly, or
     * via a field that it contains.
     */
    Optional<AlgebraicNumber> image(AlgebraicNumberField source) {
        AlgebraicNumber direct = embeddings.get(source);
        if (direct != null) {
            return Optional.of(direct);
        }
        for (Map.Entry<AlgebraicNumberField, AlgebraicNumber> e : embeddings.entrySet()) {
            Optional<AlgebraicNumber> via = e.getKey().image(source);
            if (via.isPresent()) {
                AlgebraicNumber image = via.get().in(this);
                embeddings.put(source, image);
                return Optional.of(image);
            }
        }
        return Optional.empty();
    }

    void embed(AlgebraicNumberField source, AlgebraicNumber image) {
        embeddings.put(source, image);
    }

    /**
     * The minimal polynomial of {@link #generator() α}, monic.
     */
    public Polynomial<RationalNumber> getMinimalPolynomial() {
        return minimal;
    }

    /**
     * Which of the real roots of the minimal polynomial {@link #generator() α} is, counted from {@code 0}, from small to
     * large.
     */
    public int getIndex() {
        return index;
    }

    /**
     * The degree of the field over the rational numbers, which is that of its minimal polynomial.
     */
    public int getDegree() {
        return minimal.degree();
    }

    /**
     * The root {@code α} of the minimal polynomial that generates the field.
     */
    @Synonym("α")
    public AlgebraicNumber generator() {
        if (minimal.degree() == 1) {
            return element(lower);
        }
        return new AlgebraicNumber(this, ring.newElement(RationalNumber.ZERO, RationalNumber.ONE));
    }

    /**
     * A rational number, as an element of this field.
     */
    public AlgebraicNumber element(RationalNumber rational) {
        return new AlgebraicNumber(this, ring.newElement(rational));
    }

    /**
     * The polynomial in {@code α}, with rational coefficients, as an element of the field: its remainder after division
     * by the minimal polynomial.
     */
    public AlgebraicNumber element(Polynomial<RationalNumber> polynomial) {
        return new AlgebraicNumber(this, reduce(polynomial));
    }

    Polynomial<RationalNumber> reduce(Polynomial<RationalNumber> polynomial) {
        return ring(polynomial).dividedWithRemainder(ring(minimal)).remainder();
    }

    /**
     * The coefficients of the minimal polynomial, if they are all integers, lowest first; {@code null} if not, or if not
     * calculated yet, see {@link #product}.
     */
    private volatile BigInteger[] integralMinimal;
    private volatile boolean integral = true;

    /**
     * The product of two polynomials, reduced modulo the minimal polynomial, as {@link #reduce} of it. If the minimal
     * polynomial, which is monic, has integer coefficients, with integers: both are integer polynomials divided by the
     * least common multiple of the denominators of their coefficients, of which the integer polynomials are multiplied
     * and reduced, which stays an integer polynomial, and then divided by the product of those, once. That is much
     * faster than with the fractions themselves, of which each sum and product is reduced by a gcd. Our choice.
     */
    Polynomial<RationalNumber> product(Polynomial<RationalNumber> a, Polynomial<RationalNumber> b) {
        BigInteger[] m = integralMinimal();
        if (m == null || a.degree() < 0 || b.degree() < 0) {
            return reduce(a.times(b));
        }
        BigInteger[] da = new BigInteger[1];
        BigInteger[] db = new BigInteger[1];
        BigInteger[] x = scaled(a, da);
        BigInteger[] y = scaled(b, db);
        BigInteger[] c = new BigInteger[x.length + y.length - 1];
        Arrays.fill(c, BigInteger.ZERO);
        for (int i = 0; i < x.length; i++) {
            if (x[i].signum() == 0) {
                continue;
            }
            for (int j = 0; j < y.length; j++) {
                c[i + j] = c[i + j].add(x[i].multiply(y[j]));
            }
        }
        int d = m.length - 1;
        for (int k = c.length - 1; k >= d; k--) {
            BigInteger top = c[k];
            if (top.signum() == 0) {
                continue;
            }
            for (int i = 0; i < d; i++) {
                if (m[i].signum() != 0) {
                    c[k - d + i] = c[k - d + i].subtract(top.multiply(m[i]));
                }
            }
            c[k] = BigInteger.ZERO;
        }
        BigInteger denominator = da[0].multiply(db[0]);
        RationalNumber[] result = new RationalNumber[Math.min(d, c.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = RationalNumber.of(c[i], denominator);
        }
        return ring.newElement(result);
    }

    private BigInteger[] integralMinimal() {
        if (integralMinimal == null && integral) {
            BigInteger[] result = new BigInteger[minimal.degree() + 1];
            for (int i = 0; i < result.length; i++) {
                RationalNumber c = minimal.getCoefficient(i);
                if (!c.getDenominator().equals(BigInteger.ONE)) {
                    integral = false;
                    return null;
                }
                result[i] = c.getNumerator();
            }
            integralMinimal = result;
        }
        return integralMinimal;
    }

    /**
     * The coefficients of the polynomial times the least common multiple of their denominators, which is put in
     * {@code denominator[0]}.
     */
    private static BigInteger[] scaled(Polynomial<RationalNumber> polynomial, BigInteger[] denominator) {
        BigInteger lcm = BigInteger.ONE;
        for (int i = 0; i <= polynomial.degree(); i++) {
            BigInteger q = polynomial.getCoefficient(i).getDenominator();
            lcm = lcm.divide(lcm.gcd(q)).multiply(q);
        }
        BigInteger[] result = new BigInteger[polynomial.degree() + 1];
        for (int i = 0; i < result.length; i++) {
            RationalNumber c = polynomial.getCoefficient(i);
            result[i] = c.getNumerator().multiply(lcm.divide(c.getDenominator()));
        }
        denominator[0] = lcm;
        return result;
    }

    Polynomial<RationalNumber> ring(Polynomial<RationalNumber> polynomial) {
        return polynomial.getStructure().equals(ring) ? polynomial : ring.newElement(coefficients(polynomial));
    }

    private static RationalNumber[] coefficients(Polynomial<RationalNumber> polynomial) {
        RationalNumber[] result = new RationalNumber[Math.max(polynomial.degree() + 1, 0)];
        for (int i = 0; i < result.length; i++) {
            result[i] = polynomial.getCoefficient(i);
        }
        return result;
    }

    PolynomialRing<RationalNumber> getRing() {
        return ring;
    }

    @Override
    @Synonym("0")
    public AlgebraicNumber zero() {
        return zero;
    }

    @Override
    @Synonym("1")
    public AlgebraicNumber one() {
        return one;
    }

    @Override
    public boolean multiplicationIsCommutative() {
        return true;
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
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
        return element(RationalNumbers.INSTANCE.approx(bigDecimalElement));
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
     * All of them, in levels: level {@code n} has the polynomials in {@code α} with coefficients among the first
     * {@code n} rational numbers of {@link RationalNumbers#stream()}, which were not in an earlier level.
     */
    @Override
    public Stream<AlgebraicNumber> stream() {
        return IntStream.iterate(1, n -> n + 1)
            .boxed()
            .flatMap(this::level);
    }

    private Stream<AlgebraicNumber> level(int n) {
        List<RationalNumber> coefficients = RationalNumbers.INSTANCE.stream()
            .limit(n)
            .toList();
        int degree = minimal.degree();
        return Stream.iterate(new int[degree], Objects::nonNull, counters -> next(counters, n))
            .filter(counters -> Arrays.stream(counters).anyMatch(i -> i == n - 1))
            .map(counters -> {
                RationalNumber[] c = new RationalNumber[degree];
                for (int i = 0; i < degree; i++) {
                    c[i] = coefficients.get(counters[i]);
                }
                return new AlgebraicNumber(this, ring.newElement(c));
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
     * Polynomials in {@code α} of up to the degree of the field, with coefficients with small numerators and
     * denominators.
     */
    @Override
    public AlgebraicNumber nextRandom(Random random) {
        RationalNumber[] coefficients = new RationalNumber[minimal.degree()];
        for (int i = 0; i < coefficients.length; i++) {
            coefficients[i] = random.nextInt(3) == 0 ? RationalNumber.ZERO : RationalNumber.of(random.nextInt(21) - 10, 1 + random.nextInt(6));
        }
        return new AlgebraicNumber(this, ring.newElement(coefficients));
    }

    /**
     * Parses a polynomial in {@code α}, like {@code 1 + 2α}, written with the name of {@code α} (see
     * {@link #toString()}), or a sum of rational numbers times roots of them, like {@code 1 + ∛2 - ¹⁄₂·∛4}, as
     * {@link AlgebraicNumber#toString()} writes them, if they are in this field.
     */
    @Override
    public AlgebraicNumber fromString(String string) {
        try {
            return element(ring.fromString(string));
        } catch (NotParsable notParsable) {
            AlgebraicNumber sum = zero;
            for (String term : string.strip().replace(" - ", " + -").split(" \\+ ")) {
                AlgebraicNumber value = RealAlgebraicNumbers.INSTANCE.fromString(term);
                // so that it is known whether this field contains that of the value, like ℚ(∛2) contains ℚ(∛4)
                compositum(value.getStructure());
                sum = sum.plus(value.in(this));
            }
            return sum;
        }
    }

    /**
     * The interval of rational numbers {@code (lower, upper]} that contains {@code α}, and is smaller than
     * {@code width}.
     */
    synchronized RationalNumber[] interval(RationalNumber width) {
        if (minimal.degree() > 1 && upper.minus(lower).compareTo(width) > 0) {
            int sign = sign(upper.getNumerator(), upper.getDenominator());
            while (upper.minus(lower).compareTo(width) > 0) {
                // (l / m + u / v) / 2 = (l v + u m) / (2 m v)
                BigInteger numerator = lower.getNumerator().multiply(upper.getDenominator()).add(upper.getNumerator().multiply(lower.getDenominator()));
                BigInteger denominator = lower.getDenominator().multiply(upper.getDenominator()).shiftLeft(1);
                RationalNumber middle = RationalNumber.of(numerator, denominator);
                if (sign(middle.getNumerator(), middle.getDenominator()) == sign) {
                    upper = middle;
                } else {
                    lower = middle;
                }
            }
        }
        return new RationalNumber[]{lower, upper};
    }

    /**
     * The sign of the minimal polynomial at {@code a / b}, for {@code b > 0}, see {@link #sign(BigInteger[], BigInteger, BigInteger)}.
     */
    private int sign(BigInteger a, BigInteger b) {
        if (integerMinimal == null) {
            integerMinimal = integerCoefficients(minimal);
        }
        return sign(integerMinimal, a, b);
    }

    /**
     * The coefficients of a polynomial ({@code x⁰} first) times the least common multiple of their denominators: those of
     * a positive multiple of it, with integer coefficients.
     */
    static BigInteger[] integerCoefficients(Polynomial<RationalNumber> polynomial) {
        BigInteger lcm = denominator(polynomial);
        BigInteger[] result = new BigInteger[polynomial.degree() + 1];
        for (int i = 0; i <= polynomial.degree(); i++) {
            RationalNumber c = polynomial.getCoefficient(i);
            result[i] = c.getNumerator().multiply(lcm.divide(c.getDenominator()));
        }
        return result;
    }

    /**
     * The least common multiple of the denominators of the coefficients of a polynomial.
     */
    static BigInteger denominator(Polynomial<RationalNumber> polynomial) {
        BigInteger lcm = BigInteger.ONE;
        for (int i = 0; i <= polynomial.degree(); i++) {
            BigInteger d = polynomial.getCoefficient(i).getDenominator();
            lcm = lcm.divide(lcm.gcd(d)).multiply(d);
        }
        return lcm;
    }

    /**
     * The sign of a polynomial with the integer coefficients ({@code x⁰} first) at {@code a / b}, for {@code b > 0}:
     * that of {@code bⁿ p(a / b) = Σ cᵢ aⁱ bⁿ⁻ⁱ}, calculated with integers only, which is faster than with rational
     * numbers, that are reduced after every operation.
     */
    static int sign(BigInteger[] coefficients, BigInteger a, BigInteger b) {
        int n = coefficients.length - 1;
        if (n < 0) {
            return 0;
        }
        BigInteger sum = coefficients[n];
        BigInteger power = BigInteger.ONE;
        for (int i = n - 1; i >= 0; i--) {
            power = power.multiply(b);
            sum = sum.multiply(a).add(coefficients[i].multiply(power));
        }
        return sum.signum();
    }

    synchronized RationalNumber[] interval() {
        return new RationalNumber[]{lower, upper};
    }

    /**
     * The Sturm sequence of a polynomial without repeated roots: the polynomial, its derivative, and the negated
     * remainders of the divisions of each by the next. As only their signs matter, each of them after the first is
     * multiplied by a positive number, so that it has integer coefficients without a common factor: they are calculated
     * as pseudo-remainders of integer polynomials, of which the divisor has a positive leading coefficient, so that
     * that is positive too, and no fractions arise, of which the numerators and denominators would grow large.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Sturm%27s_theorem">Wikipedia: Sturm's theorem</a>
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Pseudo-remainder_sequences">Wikipedia:
     * Polynomial greatest common divisor, Pseudo-remainder sequences</a>
     */
    static List<Polynomial<RationalNumber>> sturm(Polynomial<RationalNumber> polynomial) {
        List<Polynomial<RationalNumber>> result = new ArrayList<>();
        result.add(polynomial);
        BigInteger[] previous = primitive(integerCoefficients(polynomial));
        BigInteger[] next = primitive(integerCoefficients(polynomial.derivative()));
        while (next.length > 0) {
            result.add(polynomial(next));
            BigInteger[] divisor = next;
            if (divisor[divisor.length - 1].signum() < 0) {
                divisor = Arrays.stream(divisor).map(BigInteger::negate).toArray(BigInteger[]::new);
            }
            BigInteger[] remainder = primitive(pseudoRemainder(previous, divisor));
            previous = next;
            next = Arrays.stream(remainder).map(BigInteger::negate).toArray(BigInteger[]::new);
        }
        return result;
    }

    private static Polynomial<RationalNumber> polynomial(BigInteger[] coefficients) {
        return PolynomialRing.RATIONAL_POLYNOMIALS.newElement(Arrays.stream(coefficients).map(RationalNumber::of).toArray(RationalNumber[]::new));
    }

    /**
     * The coefficients divided by the (positive) greatest common divisor of them, without the zeros at the end.
     */
    private static BigInteger[] primitive(BigInteger[] coefficients) {
        int length = coefficients.length;
        while (length > 0 && coefficients[length - 1].signum() == 0) {
            length--;
        }
        BigInteger content = BigInteger.ZERO;
        for (int i = 0; i < length; i++) {
            content = content.gcd(coefficients[i]);
        }
        BigInteger[] result = new BigInteger[length];
        for (int i = 0; i < length; i++) {
            result[i] = coefficients[i].divide(content);
        }
        return result;
    }

    /**
     * The remainder of {@code lc(b)ᵏ a} divided by {@code b}, for some {@code k}, of integer coefficients (lowest first),
     * which needs no fractions.
     */
    private static BigInteger[] pseudoRemainder(BigInteger[] a, BigInteger[] b) {
        BigInteger[] r = a.clone();
        int m = b.length - 1;
        BigInteger leading = b[m];
        for (int i = r.length - 1; i >= m; i--) {
            BigInteger c = r[i];
            if (c.signum() == 0) {
                continue;
            }
            for (int j = 0; j <= i; j++) {
                r[j] = r[j].multiply(leading);
            }
            for (int j = 0; j <= m; j++) {
                r[i - m + j] = r[i - m + j].subtract(c.multiply(b[j]));
            }
        }
        return Arrays.copyOf(r, Math.min(r.length, m));
    }

    /**
     * The number of sign changes in the values of a Sturm sequence at {@code x}, of which zeros are skipped.
     */
    private static int variations(List<Polynomial<RationalNumber>> sturm, RationalNumber x) {
        int result = 0;
        int previous = 0;
        for (Polynomial<RationalNumber> p : sturm) {
            int sign = sign(integerCoefficients(p), x.getNumerator(), x.getDenominator());
            if (sign != 0) {
                if (previous != 0 && sign != previous) {
                    result++;
                }
                previous = sign;
            }
        }
        return result;
    }

    /**
     * The number of sign changes of a Sturm sequence at {@code -∞} minus those at {@code ∞}: the number of real roots.
     */
    private static int rootCount(List<Polynomial<RationalNumber>> sturm) {
        int atMinusInfinity = 0;
        int atInfinity = 0;
        int previousMinus = 0;
        int previousPlus = 0;
        for (Polynomial<RationalNumber> p : sturm) {
            int plus = p.getLeadingCoefficient().signum();
            int minus = p.degree() % 2 == 0 ? plus : -plus;
            if (previousPlus != 0 && plus != previousPlus) {
                atInfinity++;
            }
            if (previousMinus != 0 && minus != previousMinus) {
                atMinusInfinity++;
            }
            previousPlus = plus;
            previousMinus = minus;
        }
        return atMinusInfinity - atInfinity;
    }

    /**
     * Intervals {@code (lower, upper]}, from small to large, each of which contains one of the real roots of the
     * polynomial of the Sturm sequence, by bisection of an interval that contains them all: from minus to plus the
     * Cauchy bound, {@code 1 + max |cᵢ / cₙ|}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Geometrical_properties_of_polynomial_roots#Lagrange's_and_Cauchy's_bounds">Wikipedia:
     * Geometrical properties of polynomial roots, Lagrange's and Cauchy's bounds</a>
     */
    /**
     * Disjoint intervals, each with one of the real roots of an irreducible polynomial, from small to large.
     */
    static List<RationalNumber[]> isolatingIntervals(Polynomial<RationalNumber> irreducible) {
        List<Polynomial<RationalNumber>> sturm = sturm(irreducible);
        return isolate(sturm, rootCount(sturm));
    }

    private static List<RationalNumber[]> isolate(List<Polynomial<RationalNumber>> sturm, int count) {
        Polynomial<RationalNumber> polynomial = sturm.get(0);
        List<RationalNumber[]> result = new ArrayList<>();
        if (polynomial.degree() == 1) {
            RationalNumber root = polynomial.getCoefficient(0).negation().dividedBy(polynomial.getCoefficient(1));
            result.add(new RationalNumber[]{root, root});
            return result;
        }
        RationalNumber bound = RationalNumber.ZERO;
        for (int i = 0; i < polynomial.degree(); i++) {
            RationalNumber c = polynomial.getCoefficient(i).dividedBy(polynomial.getLeadingCoefficient()).abs();
            if (c.compareTo(bound) > 0) {
                bound = c;
            }
        }
        bound = bound.plus(RationalNumber.ONE);
        Deque<RationalNumber[]> todo = new ArrayDeque<>();
        todo.push(new RationalNumber[]{bound.negation(), bound});
        while (!todo.isEmpty()) {
            RationalNumber[] interval = todo.pop();
            int roots = variations(sturm, interval[0]) - variations(sturm, interval[1]);
            if (roots == 1) {
                result.add(interval);
            } else if (roots > 1) {
                RationalNumber middle = interval[0].plus(interval[1]).dividedBy(2);
                todo.push(new RationalNumber[]{middle, interval[1]});
                todo.push(new RationalNumber[]{interval[0], middle});
            }
        }
        result.sort(Comparator.comparing(i -> i[0]));
        assert result.size() == count;
        return result;
    }

    /**
     * The name of {@code α}: {@code √c} for the positive root of {@code x² - c}, {@code ∛c} for the real root of
     * {@code x³ - c}, and so on, and {@code α} otherwise.
     */
    private static String name(Polynomial<RationalNumber> minimal, int index) {
        int n = minimal.degree();
        if (n >= 2 && pure(minimal) && minimal.getCoefficient(0).signum() < 0 && index == (n % 2 == 0 ? 1 : 0)) {
            RationalNumber c = minimal.getCoefficient(0).negation();
            String radicand = c.getDenominator().equals(BigInteger.ONE) ? c.getNumerator().toString() : "(" + c + ")";
            return rootSign(n) + radicand;
        }
        return "α";
    }

    /**
     * The sign of an {@code n}-th root: {@code √}, {@code ∛}, {@code ∜}, and else {@code n} as a superscript before
     * {@code √}.
     */
    static String rootSign(int n) {
        return switch (n) {
            case 2 -> "√";
            case 3 -> "∛";
            case 4 -> "∜";
            default -> TextUtils.superscript(n) + "√";
        };
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The rational numbers extended with %s, the %s real root of %s, with exact arithmetic."
                .formatted(ring.getVariable(), ordinal(index + 1), minimal),
            JavadocLinks.of(AlgebraicNumberField.class)));
    }

    private static String ordinal(int n) {
        return switch (n) {
            case 1 -> "first";
            case 2 -> "second";
            case 3 -> "third";
            default -> n + "th";
        };
    }

    @Override
    public @NonNull String toString() {
        return "ℚ(" + ring.getVariable() + ")";
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AlgebraicNumberField that && minimal.equals(that.minimal) && index == that.index;
    }

    @Override
    public int hashCode() {
        return Objects.hash(minimal, index);
    }
}

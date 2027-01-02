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

import java.math.*;
import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.BigDecimalUtils;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.NonAlgebraic;
import org.meeuw.math.NonExact;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.numbers.SignedNumber;

/**
 * A real number that is a sum of rational multiples of square roots of integers, like {@code (15 + 7√5)/4} or
 * {@code 1 - √2 + √6/3}: an element of {@link SquareRootNumbers}, the field of such numbers.
 * <p>
 * It is kept as such a sum, of rational multiples of the square roots of square-free integers, like {@code 2√2}
 * rather than {@code √8}. Those square roots are linearly independent over the rational numbers, so every number has
 * only one such sum, and calculations with it are exact.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Square-free_integer">Wikipedia: Square-free integer</a>
 * @see <a href="https://en.wikipedia.org/wiki/Square_root#Square_roots_of_positive_integers">Wikipedia: Square roots of positive integers</a>
 * @since 1.1
 */
public class SquareRootNumber extends Number implements
    ScalarFieldElement<SquareRootNumber, BigDecimalElement>,
    SignedNumber<SquareRootNumber>,
    Ordered<SquareRootNumber>,
    ExactSquareRootElement<SquareRootNumber> {

    public static final SquareRootNumber ZERO = new SquareRootNumber(new TreeMap<>());
    public static final SquareRootNumber ONE = of(RationalNumber.ONE);

    /**
     * Below this, a number is factorized by trial division by all numbers, and above it, only if what is left of it
     * after dividing out the numbers up to it, is smaller than its cube, so has at most two prime factors.
     */
    private static final BigInteger TRIAL_DIVISION_LIMIT = BigInteger.valueOf(1_000_000);

    /**
     * The coefficients, by their square-free radicands, which are positive. The radicand of the rational part is 1.
     * No coefficient is zero.
     */
    private final SortedMap<BigInteger, RationalNumber> terms;

    private SquareRootNumber(SortedMap<BigInteger, RationalNumber> terms) {
        this.terms = Collections.unmodifiableSortedMap(terms);
    }

    /**
     * A rational number.
     */
    public static SquareRootNumber of(RationalNumber rational) {
        return of(rational, BigInteger.ONE);
    }

    /**
     * An integer.
     */
    public static SquareRootNumber of(long integer) {
        return of(RationalNumber.of(integer));
    }

    /**
     * {@code coefficient · √radicand}, like {@code 2√8}, which is {@code 4√2}.
     *
     * @throws IllegalSqrtException if the radicand is negative
     */
    public static SquareRootNumber of(RationalNumber coefficient, BigInteger radicand) {
        if (radicand.signum() < 0) {
            throw new IllegalSqrtException("Negative radicand", "√" + radicand);
        }
        SortedMap<BigInteger, RationalNumber> terms = new TreeMap<>();
        if (!coefficient.isZero() && radicand.signum() > 0) {
            BigInteger[] squareFree = squareFree(radicand);
            terms.put(squareFree[1], coefficient.times(squareFree[0]));
        }
        return new SquareRootNumber(terms);
    }

    /**
     * The square root of an integer, like {@code √8}, which is {@code 2√2}.
     *
     * @throws IllegalSqrtException if it is negative
     */
    public static SquareRootNumber sqrt(long radicand) {
        return of(RationalNumber.ONE, BigInteger.valueOf(radicand));
    }

    /**
     * The square root of a rational number: {@code √(a/b) = √(ab)/b}.
     *
     * @throws IllegalSqrtException if it is negative
     */
    public static SquareRootNumber sqrt(RationalNumber radicand) {
        return of(
            RationalNumber.of(BigInteger.ONE, radicand.getDenominator()),
            radicand.getNumerator().multiply(radicand.getDenominator())
        );
    }

    /**
     * The coefficients, by the square-free radicands of the square roots they are multiplied with. The rational part
     * has radicand 1.
     */
    public SortedMap<BigInteger, RationalNumber> getTerms() {
        return terms;
    }

    /**
     * Whether it is a rational number.
     */
    public boolean isRational() {
        return terms.isEmpty() || (terms.size() == 1 && terms.containsKey(BigInteger.ONE));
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
        return terms.getOrDefault(BigInteger.ONE, RationalNumber.ZERO);
    }

    @Override
    public @NonNull SquareRootNumbers getStructure() {
        return SquareRootNumbers.INSTANCE;
    }

    @Override
    public BigDecimalField getStructureOfElementaryFunctions() {
        return BigDecimalField.INSTANCE;
    }

    @Override
    public SquareRootNumber plus(SquareRootNumber summand) {
        SortedMap<BigInteger, RationalNumber> result = new TreeMap<>(terms);
        summand.terms.forEach((radicand, coefficient) -> add(result, radicand, coefficient));
        return new SquareRootNumber(result);
    }

    @Override
    public SquareRootNumber minus(SquareRootNumber subtrahend) {
        return plus(subtrahend.negation());
    }

    @Override
    public SquareRootNumber negation() {
        SortedMap<BigInteger, RationalNumber> result = new TreeMap<>();
        terms.forEach((radicand, coefficient) -> result.put(radicand, coefficient.negation()));
        return new SquareRootNumber(result);
    }

    /**
     * Term by term: {@code √a · √b = g √((a/g)(b/g))}, with {@code g} the greatest common divisor of {@code a} and
     * {@code b}, of which {@code (a/g)(b/g)} is square-free again.
     */
    @Override
    public SquareRootNumber times(SquareRootNumber multiplier) {
        SortedMap<BigInteger, RationalNumber> result = new TreeMap<>();
        terms.forEach((a, p) ->
            multiplier.terms.forEach((b, q) -> {
                BigInteger g = a.gcd(b);
                add(result, a.divide(g).multiply(b.divide(g)), p.times(q).times(g));
            })
        );
        return new SquareRootNumber(result);
    }

    public SquareRootNumber times(RationalNumber multiplier) {
        if (multiplier.isZero()) {
            return ZERO;
        }
        SortedMap<BigInteger, RationalNumber> result = new TreeMap<>();
        terms.forEach((radicand, coefficient) -> result.put(radicand, coefficient.times(multiplier)));
        return new SquareRootNumber(result);
    }

    /**
     * Multiplied by the {@link RationalNumber#times(double) rational approximation} of the double.
     */
    @Override
    @NonExact
    public SquareRootNumber times(double multiplier) {
        return times(RationalNumber.ONE.times(multiplier));
    }

    @Override
    public SquareRootNumber times(BigInteger multiplier) {
        return times(RationalNumber.of(multiplier));
    }

    @Override
    public SquareRootNumber times(long multiplier) {
        return times(RationalNumber.of(multiplier));
    }

    @Override
    public SquareRootNumber dividedBy(BigInteger divisor) {
        if (divisor.signum() == 0) {
            throw new DivisionByZeroException(this, divisor);
        }
        return times(RationalNumber.of(BigInteger.ONE, divisor));
    }

    @Override
    public SquareRootNumber dividedBy(long divisor) {
        if (divisor == 0) {
            throw new DivisionByZeroException(this, divisor);
        }
        return times(RationalNumber.of(1, divisor));
    }

    @Override
    public SquareRootNumber sqr() {
        return times(this);
    }

    /**
     * Multiplied by its conjugates, it becomes rational. For each number of a set of pairwise coprime numbers of
     * which the radicands are products (found with greatest common divisors only), it is multiplied by its conjugate
     * that has the opposite sign for the square roots of the radicands that number divides. The product no longer has
     * such square roots. Then the reciprocal is the product of the conjugates, divided by the rational number that
     * remains.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rationalisation_(mathematics)">Wikipedia: Rationalisation</a>
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public SquareRootNumber reciprocal() throws ReciprocalException {
        if (isZero()) {
            throw new DivisionByZeroException("Cannot take the reciprocal of zero", "reciprocal(" + this + ")");
        }
        SquareRootNumber product = this;
        SquareRootNumber conjugates = ONE;
        for (BigInteger generator : coprimeBase(product.terms.keySet())) {
            SquareRootNumber conjugate = product.conjugate(generator);
            conjugates = conjugates.times(conjugate);
            product = product.times(conjugate);
        }
        return conjugates.times(product.toRational().reciprocal());
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public SquareRootNumber dividedBy(SquareRootNumber divisor) throws DivisionByZeroException {
        if (divisor.isZero()) {
            throw new DivisionByZeroException(this, divisor);
        }
        return times(divisor.reciprocal());
    }

    /**
     * With the opposite sign for the square roots of the radicands that {@code generator} divides.
     */
    SquareRootNumber conjugate(BigInteger generator) {
        SortedMap<BigInteger, RationalNumber> result = new TreeMap<>();
        terms.forEach((radicand, coefficient) ->
            result.put(radicand, radicand.mod(generator).signum() == 0 ? coefficient.negation() : coefficient)
        );
        return new SquareRootNumber(result);
    }

    /**
     * The square root, exactly, if it is a {@link SquareRootNumber} too. That of a rational number always is; that of
     * something like {@code 3 + 2√2}, which is {@code 1 + √2}, sometimes.
     * <p>
     * For a number of a set of pairwise coprime numbers of which its radicands are products, {@code g}, it is written
     * as {@code u + v√g}, with {@code u} and {@code v} without square roots of multiples of {@code g}. If its square
     * root is {@code s + t√g}, then {@code s² + g t² = u} and {@code 2st = v}, so {@code s² = (u ± √(u² - g v²))/2},
     * of which the square root is taken in the same way. The result is checked by squaring it.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nested_radical#Denesting_nested_radicals">Wikipedia: Denesting nested radicals</a>
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value = "Only for elements of which the square root is in the field")
    public SquareRootNumber exactSqrt() throws IllegalSqrtException {
        if (signum() < 0) {
            throw new IllegalSqrtException("Cannot take the square root of a negative number", "√(" + this + ")");
        }
        return exactSqrt(2 * terms.size() + 2)
            .orElseThrow(() -> new IllegalSqrtException("The square root is not a sum of rational multiples of square roots", "√(" + this + ")"));
    }

    private Optional<SquareRootNumber> exactSqrt(int depth) {
        if (signum() < 0 || depth < 0) {
            return Optional.empty();
        }
        if (isRational()) {
            return Optional.of(sqrt(toRational()));
        }
        for (BigInteger g : coprimeBase(terms.keySet())) {
            SortedMap<BigInteger, RationalNumber> u = new TreeMap<>();
            SortedMap<BigInteger, RationalNumber> v = new TreeMap<>();
            terms.forEach((radicand, coefficient) -> {
                if (radicand.mod(g).signum() == 0) {
                    v.put(radicand.divide(g), coefficient);
                } else {
                    u.put(radicand, coefficient);
                }
            });
            SquareRootNumber uu = new SquareRootNumber(u);
            SquareRootNumber vv = new SquareRootNumber(v);
            Optional<SquareRootNumber> root = denest(uu, vv, g, depth);
            if (root.isPresent()) {
                return root;
            }
        }
        return Optional.empty();
    }

    private Optional<SquareRootNumber> denest(SquareRootNumber u, SquareRootNumber v, BigInteger g, int depth) {
        if (v.isZero()) {
            return Optional.empty();
        }
        SquareRootNumber gg = of(RationalNumber.of(g));
        Optional<SquareRootNumber> n = u.sqr().minus(v.sqr().times(gg)).exactSqrt(depth - 1);
        if (n.isEmpty() || n.get().terms.keySet().stream().anyMatch(r -> r.mod(g).signum() == 0)) {
            return Optional.empty();
        }
        for (SquareRootNumber s2 : List.of(u.plus(n.get()).dividedBy(2), u.minus(n.get()).dividedBy(2))) {
            Optional<SquareRootNumber> s = s2.exactSqrt(depth - 1);
            if (s.isPresent() && !s.get().isZero()) {
                SquareRootNumber t = v.dividedBy(s.get().times(2));
                SquareRootNumber root = s.get().plus(t.times(of(RationalNumber.ONE, g)));
                if (root.sqr().equals(this)) {
                    return Optional.of(root.abs());
                }
            }
        }
        return Optional.empty();
    }

    /**
     * The approximate square root, in the {@link BigDecimalField}. See {@link #exactSqrt()} for the exact one.
     */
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

    /**
     * @since 1.1
     */
    @Override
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

    BigDecimalElement bigDecimalElement() {
        return BigDecimalElement.of(bigDecimalValue());
    }

    @Override
    public boolean isZero() {
        return terms.isEmpty();
    }

    @Override
    public boolean isOne() {
        return equals(ONE);
    }

    /**
     * Decided exactly: it is approximated more and more precisely, until the approximation is further from zero than
     * it can be wrong. That ends, since only zero itself has no terms.
     */
    @Override
    public int signum() {
        if (terms.isEmpty()) {
            return 0;
        }
        if (isRational()) {
            return toRational().signum();
        }
        for (int precision = 20; ; precision *= 2) {
            MathContext context = new MathContext(precision);
            BigDecimal approximation = approximate(context);
            // Each of the three operations per term, and each addition, is wrong by at most half a unit in the last
            // place, relative to what it is applied to, which is not bigger than the sum of the sizes of the terms. That
            // of a term is at most |c|·r, since √r ≤ r.
            BigDecimal size = BigDecimal.ONE;
            for (Map.Entry<BigInteger, RationalNumber> term : terms.entrySet()) {
                size = size.add(term.getValue().abs().bigDecimalValue().multiply(new BigDecimal(term.getKey())));
            }
            BigDecimal error = size
                .multiply(BigDecimal.valueOf(terms.size() + 3))
                .scaleByPowerOfTen(1 - precision);
            if (approximation.abs().compareTo(error) > 0) {
                return approximation.signum();
            }
        }
    }

    private BigDecimal approximate(MathContext context) {
        BigDecimal result = BigDecimal.ZERO;
        for (Map.Entry<BigInteger, RationalNumber> term : terms.entrySet()) {
            RationalNumber coefficient = term.getValue();
            BigDecimal root = term.getKey().equals(BigInteger.ONE) ? BigDecimal.ONE : BigDecimalUtils.sqrt(new BigDecimal(term.getKey()), context);
            result = result.add(
                new BigDecimal(coefficient.getNumerator()).multiply(root, context).divide(new BigDecimal(coefficient.getDenominator()), context),
                context
            );
        }
        return result;
    }

    /**
     * The largest integer that is not bigger, exactly: that of an approximation, corrected with {@link #signum()}.
     */
    @Override
    public SquareRootNumber floor() {
        BigInteger candidate = bigDecimalValue().setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        while (minus(of(RationalNumber.of(candidate))).signum() < 0) {
            candidate = candidate.subtract(BigInteger.ONE);
        }
        while (minus(of(RationalNumber.of(candidate.add(BigInteger.ONE)))).signum() >= 0) {
            candidate = candidate.add(BigInteger.ONE);
        }
        return of(RationalNumber.of(candidate));
    }

    @Override
    public SquareRootNumber abs() {
        return signum() < 0 ? negation() : this;
    }

    @Override
    public int compareTo(@NonNull SquareRootNumber compare) {
        return minus(compare).signum();
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return approximate(ConfigurationService.getConfigurationAspect(MathContextConfiguration.class).getContext());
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

    @Override
    public boolean equals(Object o) {
        return o instanceof SquareRootNumber that && terms.equals(that.terms);
    }

    @Override
    public int hashCode() {
        return terms.hashCode();
    }

    /**
     * Like {@code (15 + 7√5)/4}: the terms with a common denominator. A rational number like the
     * {@link RationalNumber} it is.
     */
    @Override
    public String toString() {
        if (isRational()) {
            return toRational().toString();
        }
        BigInteger denominator = BigInteger.ONE;
        for (RationalNumber coefficient : terms.values()) {
            BigInteger d = coefficient.getDenominator();
            denominator = IntegerUtils.lcm(denominator, d);
        }
        StringBuilder numerator = new StringBuilder();
        for (Map.Entry<BigInteger, RationalNumber> term : terms.entrySet()) {
            BigInteger n = term.getValue().getNumerator().multiply(denominator).divide(term.getValue().getDenominator());
            if (numerator.isEmpty()) {
                if (n.signum() < 0) {
                    numerator.append("-");
                }
            } else {
                numerator.append(n.signum() < 0 ? " - " : " + ");
            }
            boolean rational = term.getKey().equals(BigInteger.ONE);
            if (rational || !n.abs().equals(BigInteger.ONE)) {
                numerator.append(n.abs());
            }
            if (!rational) {
                numerator.append("√").append(term.getKey());
            }
        }
        if (denominator.equals(BigInteger.ONE)) {
            return numerator.toString();
        }
        return (terms.size() > 1 ? "(" + numerator + ")" : numerator.toString()) + "/" + denominator;
    }

    private static void add(SortedMap<BigInteger, RationalNumber> terms, BigInteger radicand, RationalNumber coefficient) {
        RationalNumber sum = terms.getOrDefault(radicand, RationalNumber.ZERO).plus(coefficient);
        if (sum.isZero()) {
            terms.remove(radicand);
        } else {
            terms.put(radicand, sum);
        }
    }

    /**
     * A set of pairwise coprime numbers bigger than 1, of which each of the numbers is a product, found with greatest
     * common divisors only.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Coprime_integers">Wikipedia: Coprime integers</a>
     */
    static List<BigInteger> coprimeBase(Collection<BigInteger> numbers) {
        List<BigInteger> base = new ArrayList<>();
        for (BigInteger n : numbers) {
            if (!n.equals(BigInteger.ONE)) {
                base.add(n);
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            outer:
            for (int i = 0; i < base.size(); i++) {
                for (int j = i + 1; j < base.size(); j++) {
                    BigInteger a = base.get(i);
                    BigInteger b = base.get(j);
                    BigInteger g = a.gcd(b);
                    if (!g.equals(BigInteger.ONE)) {
                        base.remove(j);
                        base.remove(i);
                        for (BigInteger part : List.of(g, a.divide(g), b.divide(g))) {
                            if (!part.equals(BigInteger.ONE) && !base.contains(part)) {
                                base.add(part);
                            }
                        }
                        changed = true;
                        break outer;
                    }
                }
            }
        }
        Collections.sort(base);
        return base;
    }

    /**
     * {@code n} as {@code s² m}, with {@code m} square-free.
     *
     * @return {@code s} and {@code m}
     * @throws ArithmeticException if it is too big to factorize by trial division
     */
    static BigInteger[] squareFree(BigInteger n) {
        BigInteger square = BigInteger.ONE;
        BigInteger rest = n;
        BigInteger free = BigInteger.ONE;
        for (BigInteger p = BigInteger.TWO; p.multiply(p).compareTo(rest) <= 0 && p.compareTo(TRIAL_DIVISION_LIMIT) <= 0; p = p.add(BigInteger.ONE)) {
            int count = 0;
            while (rest.mod(p).signum() == 0) {
                rest = rest.divide(p);
                count++;
            }
            square = square.multiply(p.pow(count / 2));
            if (count % 2 == 1) {
                free = free.multiply(p);
            }
        }
        if (rest.compareTo(BigInteger.ONE) > 0) {
            BigInteger root = rest.sqrt();
            if (root.multiply(root).equals(rest)) {
                square = square.multiply(root);
            } else if (rest.compareTo(TRIAL_DIVISION_LIMIT.pow(3)) < 0) {
                // all its prime factors are bigger than the limit, so it has at most two, which are not the same
                free = free.multiply(rest);
            } else {
                throw new ArithmeticException("Too big to find the square-free part of: " + n);
            }
        }
        return new BigInteger[]{square, free};
    }
}

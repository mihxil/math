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
package org.meeuw.math.symbolic;

import java.math.BigInteger;
import java.util.*;

import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

/**
 * A polynomial in a number of variables (numbered from {@code 0}) with rational coefficients, calculated exactly, to
 * {@link #factor(MultivariatePolynomial) factor} it.
 * <p>
 * Its terms are ordered by their degree, and then lexicographically by their exponents (graded lexicographic order), so
 * that its {@link #leading() leading} term is the one with the highest degree.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Monomial_order#Graded_lexicographic_order">Wikipedia: Graded
 * lexicographic order</a>
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials">Wikipedia: Factorization of
 * polynomials</a>
 */
final class MultivariatePolynomial {

    /**
     * The largest number of which the divisors are tried, and the largest number of factors tried in one variable. Our
     * choice, to keep that cheap.
     */
    private static final BigInteger MAX_DIVIDED = BigInteger.valueOf(1_000_000_000_000L);
    private static final int MAX_CANDIDATES = 10_000;

    /**
     * Of how many points {@link #henselFactor()} takes the one of which the polynomial then has the fewest factors, and
     * how many points it tries to find those. Our choice.
     */
    private static final int HENSEL_POINTS = 3;
    private static final int MAX_HENSEL_ATTEMPTS = 50;

    /**
     * The values of the variables at which candidate factors {@code a v + b} are tried first, see {@link #factor()}:
     * primes, so different for each variable (our choice). A variable that is not in the polynomial has no effect.
     */
    private static final long[] POINT = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53};

    /**
     * The polynomial in one variable.
     */
    static MultivariatePolynomial of(Polynomial<RationalNumber> polynomial) {
        Map<Exponents, RationalNumber> terms = new HashMap<>();
        for (int i = 0; i <= polynomial.degree(); i++) {
            if (!polynomial.getCoefficient(i).isZero()) {
                terms.put(new Exponents(new int[]{i}), polynomial.getCoefficient(i));
            }
        }
        return new MultivariatePolynomial(1, terms);
    }

    /**
     * This polynomial in one variable, as a {@link Polynomial} of {@link PolynomialRing#RATIONAL_POLYNOMIALS}.
     */
    Polynomial<RationalNumber> univariate() {
        if (variables != 1) {
            throw new IllegalStateException(this + " is not a polynomial in one variable");
        }
        RationalNumber[] coefficients = new RationalNumber[degree(0) + 1];
        Arrays.fill(coefficients, RationalNumber.ZERO);
        terms.forEach((exponents, coefficient) -> coefficients[exponents.exponents()[0]] = coefficient);
        return PolynomialRing.RATIONAL_POLYNOMIALS.newElement(coefficients);
    }

    /**
     * The exponents of the variables of a term, with their sum, the degree of the term, which is calculated once, as
     * the terms are compared by it very often.
     */
    static final class Exponents implements Comparable<Exponents> {
        private final int[] exponents;
        private final int degree;

        Exponents(int[] exponents) {
            this.exponents = exponents;
            int sum = 0;
            for (int e : exponents) {
                sum += e;
            }
            this.degree = sum;
        }

        int[] exponents() {
            return exponents;
        }

        int degree() {
            return degree;
        }

        Exponents times(Exponents other) {
            int[] result = new int[exponents.length];
            for (int i = 0; i < result.length; i++) {
                result[i] = exponents[i] + other.exponents[i];
            }
            return new Exponents(result);
        }

        /**
         * This divided by {@code other}, if all exponents of {@code other} are not larger.
         */
        Optional<Exponents> dividedBy(Exponents other) {
            int[] result = new int[exponents.length];
            for (int i = 0; i < result.length; i++) {
                result[i] = exponents[i] - other.exponents[i];
                if (result[i] < 0) {
                    return Optional.empty();
                }
            }
            return Optional.of(new Exponents(result));
        }

        /**
         * Highest degree first, then lexicographically, highest first.
         */
        @Override
        public int compareTo(Exponents other) {
            int compared = Integer.compare(other.degree, degree);
            if (compared != 0) {
                return compared;
            }
            for (int i = 0; i < exponents.length; i++) {
                compared = Integer.compare(other.exponents[i], exponents[i]);
                if (compared != 0) {
                    return compared;
                }
            }
            return 0;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Exponents other && Arrays.equals(exponents, other.exponents);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(exponents);
        }

        @Override
        public String toString() {
            return Arrays.toString(exponents);
        }
    }

    /**
     * The polynomial as a number times polynomials (that are primitive, with integer coefficients, of which the leading
     * one is positive) to powers.
     */
    record Factorization(RationalNumber content, Map<MultivariatePolynomial, Integer> factors) {
    }

    private final int variables;
    private final SortedMap<Exponents, RationalNumber> terms;

    MultivariatePolynomial(int variables, Map<Exponents, RationalNumber> terms) {
        this.variables = variables;
        SortedMap<Exponents, RationalNumber> map = new TreeMap<>();
        terms.forEach((exponents, coefficient) -> {
            if (coefficient.signum() != 0) {
                map.put(exponents, coefficient);
            }
        });
        this.terms = Collections.unmodifiableSortedMap(map);
    }

    static MultivariatePolynomial constant(int variables, RationalNumber value) {
        return new MultivariatePolynomial(variables, Map.of(new Exponents(new int[variables]), value));
    }

    static MultivariatePolynomial variable(int variables, int variable, int exponent) {
        int[] exponents = new int[variables];
        exponents[variable] = exponent;
        return new MultivariatePolynomial(variables, Map.of(new Exponents(exponents), RationalNumber.ONE));
    }

    SortedMap<Exponents, RationalNumber> terms() {
        return terms;
    }

    int variables() {
        return variables;
    }

    boolean isZero() {
        return terms.isEmpty();
    }

    boolean isConstant() {
        return terms.isEmpty() || (terms.size() == 1 && terms.firstKey().degree() == 0);
    }

    Map.Entry<Exponents, RationalNumber> leading() {
        return Map.entry(terms.firstKey(), terms.get(terms.firstKey()));
    }

    int degree(int variable) {
        int degree = 0;
        for (Exponents exponents : terms.keySet()) {
            degree = Math.max(degree, exponents.exponents()[variable]);
        }
        return degree;
    }

    MultivariatePolynomial plus(MultivariatePolynomial other) {
        Map<Exponents, RationalNumber> result = new HashMap<>(terms);
        other.terms.forEach((exponents, coefficient) -> result.merge(exponents, coefficient, RationalNumber::plus));
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial times(MultivariatePolynomial other) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        terms.forEach((e1, c1) -> other.terms.forEach((e2, c2) -> result.merge(e1.times(e2), c1.times(c2), RationalNumber::plus)));
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial times(RationalNumber factor) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        terms.forEach((exponents, coefficient) -> result.put(exponents, coefficient.times(factor)));
        return new MultivariatePolynomial(variables, result);
    }

    /**
     * This divided by {@code divisor}, if that leaves no remainder: by dividing the leading terms, which in the order of
     * the terms only works out if it is divisible.
     */
    Optional<MultivariatePolynomial> dividedBy(MultivariatePolynomial divisor) {
        if (divisor.isZero()) {
            throw new ArithmeticException("Division by zero");
        }
        if (isZero()) {
            return Optional.of(this);
        }
        for (int v = 0; v < variables; v++) {
            if (divisor.degree(v) > degree(v)) {
                return Optional.empty();
            }
        }
        Map.Entry<Exponents, RationalNumber> leading = divisor.leading();
        // the remainder, of which the terms are subtracted from, in the order of the terms, so its first is the leading one
        TreeMap<Exponents, RationalNumber> remainder = new TreeMap<>(terms);
        Map<Exponents, RationalNumber> quotient = new HashMap<>();
        while (!remainder.isEmpty()) {
            Map.Entry<Exponents, RationalNumber> term = remainder.firstEntry();
            Optional<Exponents> exponents = term.getKey().dividedBy(leading.getKey());
            if (exponents.isEmpty()) {
                return Optional.empty();
            }
            RationalNumber coefficient = term.getValue().dividedBy(leading.getValue());
            quotient.put(exponents.get(), coefficient);
            for (Map.Entry<Exponents, RationalNumber> d : divisor.terms.entrySet()) {
                Exponents product = d.getKey().times(exponents.get());
                RationalNumber difference = remainder.getOrDefault(product, RationalNumber.ZERO).minus(d.getValue().times(coefficient));
                if (difference.signum() == 0) {
                    remainder.remove(product);
                } else {
                    remainder.put(product, difference);
                }
            }
        }
        return Optional.of(new MultivariatePolynomial(variables, quotient));
    }

    /**
     * The value for these values of the variables, of which there are at least as many as variables.
     */
    private RationalNumber value(long[] point) {
        if (point.length < variables) {
            throw new IllegalArgumentException("No values for all " + variables + " variables");
        }
        BigInteger numerator = BigInteger.ZERO;
        BigInteger denominator = BigInteger.ONE;
        for (Map.Entry<Exponents, RationalNumber> term : terms.entrySet()) {
            BigInteger product = BigInteger.ONE;
            int[] exponents = term.getKey().exponents();
            for (int v = 0; v < exponents.length; v++) {
                if (exponents[v] != 0) {
                    product = product.multiply(BigInteger.valueOf(point[v]).pow(exponents[v]));
                }
            }
            RationalNumber c = term.getValue();
            // numerator / denominator + product c
            numerator = numerator.multiply(c.getDenominator()).add(product.multiply(c.getNumerator()).multiply(denominator));
            denominator = denominator.multiply(c.getDenominator());
        }
        return RationalNumber.of(numerator, denominator);
    }

    /**
     * The value of the polynomial with these coefficients (of {@code x⁰} first) at {@code x}, by Horner's method.
     */
    private static RationalNumber valueOf(List<RationalNumber> coefficients, RationalNumber x) {
        RationalNumber result = RationalNumber.ZERO;
        for (int i = coefficients.size() - 1; i >= 0; i--) {
            result = result.times(x).plus(coefficients.get(i));
        }
        return result;
    }

    /**
     * The coefficients of the powers of {@code variable} (from {@code 0}), which are polynomials in the other variables.
     */
    List<MultivariatePolynomial> coefficients(int variable) {
        List<Map<Exponents, RationalNumber>> result = new ArrayList<>();
        for (int i = 0; i <= degree(variable); i++) {
            result.add(new HashMap<>());
        }
        terms.forEach((exponents, coefficient) -> {
            int[] rest = exponents.exponents().clone();
            int power = rest[variable];
            rest[variable] = 0;
            result.get(power).put(new Exponents(rest), coefficient);
        });
        return result.stream().map(m -> new MultivariatePolynomial(variables, m)).toList();
    }

    /**
     * The number by which this is divided to make it primitive, with integer coefficients without common divisors, and
     * with a positive leading coefficient.
     */
    RationalNumber content() {
        BigInteger numerators = BigInteger.ZERO;
        BigInteger denominators = BigInteger.ONE;
        for (RationalNumber coefficient : terms.values()) {
            numerators = numerators.gcd(coefficient.getNumerator());
            denominators = denominators.divide(denominators.gcd(coefficient.getDenominator())).multiply(coefficient.getDenominator());
        }
        RationalNumber content = RationalNumber.of(numerators, denominators);
        return leading().getValue().signum() < 0 ? content.negation() : content;
    }

    /**
     * The polynomial as a product of irreducible factors: its content, the powers of variables it can be divided by, its
     * {@link #squareFree(MultivariatePolynomial) square-free parts}, which give the repeated factors, and of those the
     * content as a polynomial in one of its variables, by factoring its coefficients (which have fewer variables). What
     * remains is factored by the algorithm of Zassenhaus, see
     * {@link org.meeuw.math.abstractalgebra.polynomial.Factorization}, like {@code x⁴ + 4 = (x² + 2 x + 2) (x² - 2 x + 2)},
     * and, if it has more variables, by {@link #henselFactor() Hensel lifting} from the factors for integer values of all
     * but one of them, like {@code x⁴ - y⁴ z⁴ = (x² + y² z²) (x + y z) (x - y z)}. Only if that is not known, because
     * the value has too many factors (more than 20, our choice), factors {@code a v + b} are looked for, of which
     * {@code a} divides its highest coefficient, and {@code b} its lowest, as polynomials in {@code v}, like in the
     * rational root theorem, and otherwise some of their factors may be not found. Those need the factorizations of
     * those coefficients, and so of theirs, which takes longer than Hensel lifting mostly does.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rational_root_theorem">Wikipedia: RationalNumber root theorem</a>
     * @see <a href="https://en.wikipedia.org/wiki/Gauss%27s_lemma_(polynomials)">Wikipedia: Gauss's lemma (polynomials)</a>
     */
    static Factorization factor(MultivariatePolynomial polynomial) {
        if (polynomial.isZero()) {
            return new Factorization(RationalNumber.ZERO, Map.of());
        }
        RationalNumber content = polynomial.content();
        MultivariatePolynomial rest = polynomial.times(RationalNumber.ONE.dividedBy(content));
        Map<MultivariatePolynomial, Integer> factors = new LinkedHashMap<>();
        // the powers of variables
        int[] minimal = null;
        for (Exponents exponents : rest.terms.keySet()) {
            if (minimal == null) {
                minimal = exponents.exponents().clone();
            } else {
                for (int v = 0; v < minimal.length; v++) {
                    minimal[v] = Math.min(minimal[v], exponents.exponents()[v]);
                }
            }
        }
        for (int v = 0; v < polynomial.variables; v++) {
            if (minimal[v] > 0) {
                factors.merge(variable(polynomial.variables, v, 1), minimal[v], Integer::sum);
            }
        }
        rest = rest.dividedBy(new MultivariatePolynomial(polynomial.variables, Map.of(new Exponents(minimal), RationalNumber.ONE))).orElseThrow();

        if (rest.isConstant()) {
            return new Factorization(content.times(rest.leading().getValue()), factors);
        }
        // its square-free parts, and the number they are multiplied by
        Map<MultivariatePolynomial, Integer> squareFree = squareFree(rest);
        MultivariatePolynomial product = constant(polynomial.variables, RationalNumber.ONE);
        for (Map.Entry<MultivariatePolynomial, Integer> part : squareFree.entrySet()) {
            for (int i = 0; i < part.getValue(); i++) {
                product = product.times(part.getKey());
            }
        }
        content = content.times(rest.dividedBy(product).orElseThrow().leading().getValue());

        for (Map.Entry<MultivariatePolynomial, Integer> part : squareFree.entrySet()) {
            int multiplicity = part.getValue();
            Deque<MultivariatePolynomial> queue = new ArrayDeque<>();
            queue.add(part.getKey());
            while (!queue.isEmpty()) {
                MultivariatePolynomial next = queue.pop();
                Optional<List<MultivariatePolynomial>> univariate = next.univariateFactors();
                if (univariate.isPresent()) {
                    // all irreducible factors at once, which is faster than one at a time
                    MultivariatePolynomial irreducibles = constant(polynomial.variables, RationalNumber.ONE);
                    for (MultivariatePolynomial p : univariate.get()) {
                        irreducibles = irreducibles.times(p);
                        factors.merge(p, multiplicity, Integer::sum);
                    }
                    RationalNumber c = next.dividedBy(irreducibles).orElseThrow().leading().getValue();
                    for (int i = 0; i < multiplicity; i++) {
                        content = content.times(c);
                    }
                    continue;
                }
                Optional<Map<MultivariatePolynomial, Integer>> homogeneous = next.homogeneousFactors();
                if (homogeneous.isPresent()) {
                    MultivariatePolynomial irreducibles = constant(polynomial.variables, RationalNumber.ONE);
                    for (Map.Entry<MultivariatePolynomial, Integer> p : homogeneous.get().entrySet()) {
                        for (int i = 0; i < p.getValue(); i++) {
                            irreducibles = irreducibles.times(p.getKey());
                        }
                        factors.merge(p.getKey(), multiplicity * p.getValue(), Integer::sum);
                    }
                    RationalNumber c = next.dividedBy(irreducibles).orElseThrow().leading().getValue();
                    for (int i = 0; i < multiplicity; i++) {
                        content = content.times(c);
                    }
                    continue;
                }
                // first the cheap factors of all coefficients, then by Hensel lifting, which also finds linear factors,
                // and only if that doesn't know, the factors a v + b, of which the candidates need factorizations of
                // coefficients, and those of theirs
                Optional<MultivariatePolynomial> factor = next.contentFactor();
                if (factor.isEmpty()) {
                    Hensel hensel = next.henselFactor();
                    factor = hensel.factor();
                    if (factor.isEmpty() && !hensel.irreducible()) {
                        factor = next.linearFactor();
                    }
                }
                if (factor.isEmpty()) {
                    factors.merge(next, multiplicity, Integer::sum);
                    continue;
                }
                MultivariatePolynomial other = next.dividedBy(factor.get()).orElseThrow();
                for (MultivariatePolynomial p : List.of(factor.get(), other)) {
                    RationalNumber c = p.content();
                    for (int i = 0; i < multiplicity; i++) {
                        content = content.times(c);
                    }
                    queue.push(p.times(RationalNumber.ONE.dividedBy(c)));
                }
            }
        }
        return new Factorization(content, factors);
    }

    /**
     * Its square-free decomposition: polynomials without repeated factors, with how often they occur, of which the
     * product (to those powers) is this one, but for a number. First its content as a polynomial in one of its variables
     * is taken out (and decomposed in the same way), and then its primitive part is decomposed by Yun's algorithm, by
     * greatest common divisors with its derivative.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Square-free_polynomial#Yun's_algorithm">Wikipedia: Square-free
     * polynomial, Yun's algorithm</a>
     */
    static Map<MultivariatePolynomial, Integer> squareFree(MultivariatePolynomial polynomial) {
        Map<MultivariatePolynomial, Integer> result = new LinkedHashMap<>();
        if (polynomial.isConstant()) {
            return result;
        }
        int v = polynomial.mainVariable();
        MultivariatePolynomial content = polynomial.content(v);
        if (!content.isConstant()) {
            squareFree(content).forEach((part, multiplicity) -> result.merge(part, multiplicity, Integer::sum));
            squareFree(polynomial.dividedBy(content).orElseThrow()).forEach((part, multiplicity) -> result.merge(part, multiplicity, Integer::sum));
            return result;
        }
        // Yun's algorithm
        MultivariatePolynomial derivative = polynomial.derivative(v);
        MultivariatePolynomial a = gcd(polynomial, derivative);
        MultivariatePolynomial b = polynomial.dividedBy(a).orElseThrow();
        MultivariatePolynomial c = derivative.dividedBy(a).orElseThrow();
        MultivariatePolynomial d = c.minus(b.derivative(v));
        int i = 1;
        while (!b.isConstant()) {
            a = gcd(b, d);
            if (!a.isConstant()) {
                result.merge(a, i, Integer::sum);
            }
            b = b.dividedBy(a).orElseThrow();
            c = d.dividedBy(a).orElseThrow();
            d = c.minus(b.derivative(v));
            i++;
        }
        return result;
    }

    /**
     * How often {@link #heuristicGcd} tries, with larger values, before it gives up. Our choice, like that of Char,
     * Geddes and Gonnet.
     */
    private static final int HEURISTIC_GCD_TRIES = 6;

    /**
     * The largest number of bits of the numbers with which {@link #heuristicGcd} calculates, about. Our choice: as each
     * variable that is evaluated makes the coefficients about {@code ξ} times larger, a lower limit, like {@code 20 000},
     * is soon reached, and then the much slower pseudo-remainders are used, while with this one, greatest common
     * divisors that reached that took 5 to 870 ms (measured by us).
     */
    private static final int HEURISTIC_GCD_MAX_BITS = 5_000_000;

    /**
     * The greatest common divisor of two polynomials, primitive, with a positive leading coefficient: by the
     * {@link ModularGcd modular algorithm}, or, if that doesn't find it, by the {@link #heuristicGcd heuristic
     * algorithm}, or, if that doesn't find it either, as polynomials in one of their variables,
     * the greatest common divisor of their contents (with fewer variables), times that of their primitive parts, by the
     * Euclidean algorithm with pseudo-remainders, keeping only the primitive parts of those.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Primitive_pseudo-remainder_sequence">Wikipedia:
     * Polynomial greatest common divisor, Primitive pseudo-remainder sequence</a>
     */
    static MultivariatePolynomial gcd(MultivariatePolynomial a, MultivariatePolynomial b) {
        if (a.isZero()) {
            return b.isZero() ? b : b.normalized();
        }
        if (b.isZero()) {
            return a.normalized();
        }
        if (a.isConstant() || b.isConstant()) {
            return constant(a.variables, RationalNumber.ONE);
        }
        Optional<MultivariatePolynomial> modular = ModularGcd.gcd(a.normalized(), b.normalized());
        if (modular.isPresent()) {
            return modular.get();
        }
        Optional<MultivariatePolynomial> heuristic = heuristicGcd(a.normalized(), b.normalized());
        if (heuristic.isPresent()) {
            return heuristic.get().normalized();
        }
        int v = a.mainVariable();
        if (b.degree(v) == 0) {
            return gcd(a.content(v), b);
        }
        MultivariatePolynomial contentA = a.content(v);
        MultivariatePolynomial contentB = b.content(v);
        MultivariatePolynomial content = gcd(contentA, contentB);
        // primitive, without a common number in the coefficients either, else those numbers grow at every step
        MultivariatePolynomial pa = a.dividedBy(contentA).orElseThrow().normalized();
        MultivariatePolynomial pb = b.dividedBy(contentB).orElseThrow().normalized();
        if (pa.degree(v) < pb.degree(v)) {
            MultivariatePolynomial swap = pa;
            pa = pb;
            pb = swap;
        }
        while (!pb.isZero()) {
            if (pb.degree(v) == 0) {
                pa = constant(a.variables, RationalNumber.ONE);
                break;
            }
            MultivariatePolynomial remainder = pa.pseudoRemainder(pb, v);
            pa = pb;
            pb = remainder.isZero() ? remainder : remainder.dividedBy(remainder.content(v)).orElseThrow().normalized();
        }
        return content.times(pa.dividedBy(pa.content(v)).orElseThrow()).normalized();
    }

    /**
     * The greatest common divisor of two primitive polynomials with integer coefficients, if the heuristic algorithm of
     * Char, Geddes and Gonnet finds it: one of their variables {@code v} is given an integer value
     * {@code ξ ≥ 2 min(‖a‖, ‖b‖) + 2} (of the largest absolute values of their coefficients), and the greatest common
     * divisor {@code γ} of what they then are, with one variable less, is found in the same way (or, without variables,
     * as that of integers), which is written in base {@code ξ}, with digits from {@code -ξ / 2} to {@code ξ / 2}
     * (coefficient by coefficient), that are the coefficients of the powers of {@code v} of a polynomial {@code g},
     * that, if its primitive part divides both, is their greatest common divisor. Else it is tried with larger values
     * of {@code ξ}, {@link #HEURISTIC_GCD_TRIES} times. This needs no remainders of polynomials, of which the
     * coefficients grow, and fewer calculations with them.
     *
     * @see <a href="https://doi.org/10.1016/S0747-7171(89)80004-5">Char, Geddes, Gonnet: GCDHEU: Heuristic polynomial GCD algorithm based on integer GCD computation (1989)</a>
     */
    static Optional<MultivariatePolynomial> heuristicGcd(MultivariatePolynomial a, MultivariatePolynomial b) {
        if (a.isConstant() || b.isConstant()) {
            return Optional.of(constant(a.variables, RationalNumber.ONE));
        }
        int v = -1;
        for (int i = 0; i < a.variables && v < 0; i++) {
            if (a.degree(i) > 0 || b.degree(i) > 0) {
                v = i;
            }
        }
        int maxDegree = Math.min(a.degree(v), b.degree(v));
        BigInteger xi = a.norm().min(b.norm()).shiftLeft(1).add(BigInteger.TWO);
        for (int attempt = 0; attempt < HEURISTIC_GCD_TRIES; attempt++) {
            if ((long) xi.bitLength() * Math.max(a.totalDegree(), b.totalDegree()) > HEURISTIC_GCD_MAX_BITS) {
                return Optional.empty();
            }
            Optional<MultivariatePolynomial> gamma = integerGcd(a.evaluated(v, xi), b.evaluated(v, xi));
            if (gamma.isPresent()) {
                Optional<MultivariatePolynomial> g = gamma.get().interpolated(v, xi, maxDegree);
                if (g.isPresent() && !g.get().isZero()) {
                    MultivariatePolynomial candidate = g.get().normalized();
                    if (a.dividedBy(candidate).isPresent() && b.dividedBy(candidate).isPresent()) {
                        return Optional.of(candidate);
                    }
                }
            }
            // by about the golden ratio, like Char, Geddes and Gonnet
            xi = xi.multiply(BigInteger.valueOf(73794)).divide(BigInteger.valueOf(27011));
        }
        return Optional.empty();
    }

    /**
     * The greatest common divisor of two polynomials with integer coefficients, with the greatest common divisor of their
     * integer contents, by {@link #heuristicGcd} for their primitive parts, if that finds it.
     */
    private static Optional<MultivariatePolynomial> integerGcd(MultivariatePolynomial a, MultivariatePolynomial b) {
        if (a.isZero() || b.isZero()) {
            return Optional.empty();
        }
        BigInteger contentA = a.integerContent();
        BigInteger contentB = b.integerContent();
        RationalNumber content = RationalNumber.of(contentA.gcd(contentB));
        if (a.isConstant() || b.isConstant()) {
            return Optional.of(constant(a.variables, content));
        }
        return heuristicGcd(a.normalized(), b.normalized()).map(g -> g.times(content));
    }

    /**
     * The greatest common divisor of the integer coefficients, positive.
     */
    private BigInteger integerContent() {
        BigInteger result = BigInteger.ZERO;
        for (RationalNumber coefficient : terms.values()) {
            result = result.gcd(coefficient.getNumerator());
        }
        return result;
    }

    /**
     * The largest absolute value of the (integer) coefficients.
     */
    private BigInteger norm() {
        BigInteger result = BigInteger.ZERO;
        for (RationalNumber coefficient : terms.values()) {
            result = result.max(coefficient.getNumerator().abs());
        }
        return result;
    }

    /**
     * The highest total degree of its terms.
     */
    int totalDegree() {
        int result = 0;
        for (Exponents exponents : terms.keySet()) {
            result = Math.max(result, exponents.degree());
        }
        return result;
    }

    /**
     * This polynomial with its variables in another order: variable {@code j} of the result is variable
     * {@code permutation[j]} of this.
     */
    MultivariatePolynomial permuted(int[] permutation) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            int[] permuted = new int[variables];
            for (int j = 0; j < variables; j++) {
                permuted[j] = exponents.exponents()[permutation[j]];
            }
            result.put(new Exponents(permuted), coefficient);
        });
        return new MultivariatePolynomial(variables, result);
    }

    /**
     * With {@code value} for {@code variable}.
     */
    private MultivariatePolynomial evaluated(int variable, BigInteger value) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        Map<Integer, BigInteger> powers = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            int[] rest = exponents.exponents().clone();
            int power = rest[variable];
            rest[variable] = 0;
            BigInteger p = powers.computeIfAbsent(power, value::pow);
            result.merge(new Exponents(rest), coefficient.times(RationalNumber.of(p)), RationalNumber::plus);
        });
        return new MultivariatePolynomial(variables, result);
    }

    /**
     * The polynomial of which the coefficients of the powers of {@code variable} are the digits of this one (with integer
     * coefficients, without that variable) in base {@code base}, coefficient by coefficient, from {@code -base / 2} to
     * {@code base / 2}: so that it is this one for {@code variable = base}. Empty if that has a higher degree than
     * {@code maxDegree}.
     */
    private Optional<MultivariatePolynomial> interpolated(int variable, BigInteger base, int maxDegree) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        Map<Exponents, BigInteger> rest = new HashMap<>();
        terms.forEach((exponents, coefficient) -> rest.put(exponents, coefficient.getNumerator()));
        BigInteger half = base.shiftRight(1);
        int power = 0;
        while (!rest.isEmpty()) {
            if (power > maxDegree) {
                return Optional.empty();
            }
            Iterator<Map.Entry<Exponents, BigInteger>> iterator = rest.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Exponents, BigInteger> entry = iterator.next();
                BigInteger digit = entry.getValue().mod(base);
                if (digit.compareTo(half) > 0) {
                    digit = digit.subtract(base);
                }
                if (digit.signum() != 0) {
                    int[] exponents = entry.getKey().exponents().clone();
                    exponents[variable] = power;
                    result.put(new Exponents(exponents), RationalNumber.of(digit));
                }
                BigInteger next = entry.getValue().subtract(digit).divide(base);
                if (next.signum() == 0) {
                    iterator.remove();
                } else {
                    entry.setValue(next);
                }
            }
            power++;
        }
        return Optional.of(new MultivariatePolynomial(variables, result));
    }

    /**
     * The remainder of {@code c a} divided by {@code b}, as polynomials in {@code variable}, for some {@code c}, a power
     * of the leading coefficient of {@code b}, so that no fractions of the other variables are needed.
     */
    private MultivariatePolynomial pseudoRemainder(MultivariatePolynomial b, int variable) {
        int degree = b.degree(variable);
        List<MultivariatePolynomial> coefficients = b.coefficients(variable);
        MultivariatePolynomial leading = coefficients.get(coefficients.size() - 1);
        MultivariatePolynomial remainder = this;
        while (!remainder.isZero() && remainder.degree(variable) >= degree) {
            List<MultivariatePolynomial> rc = remainder.coefficients(variable);
            MultivariatePolynomial lr = rc.get(rc.size() - 1);
            MultivariatePolynomial shift = variable(variables, variable, remainder.degree(variable) - degree);
            remainder = remainder.times(leading).minus(lr.times(shift).times(b));
        }
        return remainder;
    }

    /**
     * As a polynomial in {@code variable}, the greatest common divisor of its coefficients, which are polynomials in the
     * other variables.
     */
    MultivariatePolynomial content(int variable) {
        MultivariatePolynomial result = null;
        for (MultivariatePolynomial coefficient : coefficients(variable)) {
            if (!coefficient.isZero()) {
                result = result == null ? coefficient.normalized() : gcd(result, coefficient);
            }
        }
        return result;
    }

    /**
     * The derivative to {@code variable}.
     */
    MultivariatePolynomial derivative(int variable) {
        Map<Exponents, RationalNumber> result = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            int exponent = exponents.exponents()[variable];
            if (exponent > 0) {
                int[] lowered = exponents.exponents().clone();
                lowered[variable]--;
                result.merge(new Exponents(lowered), coefficient.times(RationalNumber.of(BigInteger.valueOf(exponent))), RationalNumber::plus);
            }
        });
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial minus(MultivariatePolynomial other) {
        return plus(other.times(RationalNumber.ONE.negation()));
    }

    /**
     * Primitive, with integer coefficients without common divisors, and a positive leading coefficient.
     */
    MultivariatePolynomial normalized() {
        return times(RationalNumber.ONE.dividedBy(content()));
    }

    /**
     * The variable of which it has the highest degree (the first of those), which it depends on if it isn't constant.
     */
    private int mainVariable() {
        int result = 0;
        for (int v = 1; v < variables; v++) {
            if (degree(v) > degree(result)) {
                result = v;
            }
        }
        return result;
    }

    /**
     * If this polynomial, which is not divisible by any of its variables, is homogeneous in two or more of them, its
     * irreducible factors, with how often they occur: those of it with the last of them {@code 1}, which has one
     * variable less, homogenized, as {@code f(x, y) = yᵈ f(x / y, 1)}, and homogenizing preserves irreducibility. So
     * {@code x²⁰ - y²⁰} is factored like {@code x²⁰ - 1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Homogeneous_polynomial#Homogenization">Wikipedia: Homogeneous polynomial, Homogenization</a>
     */
    private Optional<Map<MultivariatePolynomial, Integer>> homogeneousFactors() {
        List<Integer> occurring = occurring();
        if (occurring.size() < 2) {
            return Optional.empty();
        }
        int degree = totalDegree();
        for (Exponents exponents : terms.keySet()) {
            if (exponents.degree() != degree) {
                return Optional.empty();
            }
        }
        int v = occurring.get(occurring.size() - 1);
        Map<Exponents, RationalNumber> dehomogenized = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            int[] e = exponents.exponents().clone();
            e[v] = 0;
            dehomogenized.put(new Exponents(e), coefficient);
        });
        Map<MultivariatePolynomial, Integer> result = new LinkedHashMap<>();
        factor(new MultivariatePolynomial(variables, dehomogenized)).factors().forEach((factor, multiplicity) -> {
            int d = factor.totalDegree();
            Map<Exponents, RationalNumber> homogenized = new HashMap<>();
            factor.terms.forEach((exponents, coefficient) -> {
                int[] e = exponents.exponents().clone();
                e[v] = d - exponents.degree();
                homogenized.put(new Exponents(e), coefficient);
            });
            result.merge(new MultivariatePolynomial(variables, homogenized).normalized(), multiplicity, Integer::sum);
        });
        return Optional.of(result);
    }

    /**
     * The variables it depends on.
     */
    private List<Integer> occurring() {
        List<Integer> occurring = new ArrayList<>();
        for (int v = 0; v < variables; v++) {
            if (degree(v) > 0) {
                occurring.add(v);
            }
        }
        return occurring;
    }

    /**
     * A factor of all coefficients of this primitive polynomial, as polynomial in one of its variables, if it has one.
     */
    private Optional<MultivariatePolynomial> contentFactor() {
        List<Integer> occurring = occurring();
        if (occurring.size() > 1) {
            // a factor of all coefficients as polynomial in one variable
            for (int v : occurring) {
                MultivariatePolynomial smallest = coefficients(v).stream()
                    .filter(c -> !c.isZero())
                    .min(Comparator.comparingInt(c -> c.terms.size()))
                    .orElseThrow();
                for (MultivariatePolynomial factor : factor(smallest).factors().keySet()) {
                    if (!factor.isConstant() && dividedBy(factor).isPresent()) {
                        return Optional.of(factor);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * A factor {@code a v + b} of this primitive polynomial, of which {@code a} divides its highest coefficient, and
     * {@code b} its lowest, as polynomials in {@code v}, if it has one.
     */
    private Optional<MultivariatePolynomial> linearFactor() {
        for (int v : occurring()) {
            List<MultivariatePolynomial> coefficients = coefficients(v);
            if (coefficients.size() < 3) {
                continue;
            }
            Optional<List<MultivariatePolynomial>> as = divisors(coefficients.get(coefficients.size() - 1));
            Optional<List<MultivariatePolynomial>> bs = divisors(coefficients.get(0));
            if (as.isEmpty() || bs.isEmpty() || (long) as.get().size() * bs.get().size() > MAX_CANDIDATES) {
                continue;
            }
            // this as a polynomial in v, with the other variables the numbers of the point
            List<RationalNumber> image = new ArrayList<>();
            for (MultivariatePolynomial c : coefficients) {
                image.add(c.value(POINT));
            }
            for (MultivariatePolynomial a : as.get()) {
                MultivariatePolynomial av = a.times(variable(variables, v, 1));
                RationalNumber a0 = a.value(POINT);
                for (MultivariatePolynomial b : bs.get()) {
                    RationalNumber b0 = b.value(POINT);
                    for (int sign : new int[] {1, -1}) {
                        // if a v ± b divides it, it is 0 where a v ± b is, so also at the point, with v = ∓b / a: that is
                        // fast, and most candidates are not divisors
                        if (a0.signum() != 0 && valueOf(image, b0.times(RationalNumber.of(-sign)).dividedBy(a0)).signum() != 0) {
                            continue;
                        }
                        MultivariatePolynomial candidate = sign > 0 ? av.plus(b) : av.plus(b.times(RationalNumber.ONE.negation()));
                        if (dividedBy(candidate).isPresent()) {
                            return Optional.of(candidate);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * If only one variable occurs in this square-free polynomial, its irreducible factors, of
     * {@link org.meeuw.math.abstractalgebra.polynomial.Factorization#ofSquareFree}, with content {@code 1}.
     */
    private Optional<List<MultivariatePolynomial>> univariateFactors() {
        int occurring = -1;
        for (int v = 0; v < variables; v++) {
            if (degree(v) > 0) {
                if (occurring >= 0) {
                    return Optional.empty();
                }
                occurring = v;
            }
        }
        if (occurring < 0) {
            return Optional.empty();
        }
        int v = occurring;
        return Optional.of(org.meeuw.math.abstractalgebra.polynomial.Factorization.ofSquareFree(univariate(v)).factors().keySet().stream()
            .map(f -> {
                MultivariatePolynomial p = of(f, variables, v);
                return p.times(RationalNumber.ONE.dividedBy(p.content()));
            })
            .toList());
    }

    /**
     * A factor of this primitive, square-free polynomial, without factors of all its coefficients, if it has one, or
     * whether it is irreducible. In one variable by the algorithm of Zassenhaus (see
     * {@link org.meeuw.math.abstractalgebra.polynomial.Factorization}), and in more by Hensel lifting, like the algorithm
     * of Wang (EEZ) does: the other variables than one, {@code x}, get integer values {@code a}, for which its leading
     * coefficient in {@code x} is not zero, and it stays square-free, and of {@link #HENSEL_POINTS} of those the one of
     * which the polynomial in {@code x} then has the fewest factors is taken. If it has one, the polynomial is
     * irreducible, and it is too if none of the splits below can be lifted, as every factorization is, from a point
     * at which its degree stays the same and it stays square-free. Else the factors are split into two groups, and the products {@code g} and {@code h} of those are
     * lifted, variable by variable, to {@code G} and {@code H} with {@code G H = l f}, if they can: both are given the
     * leading coefficient {@code l} of {@code f} (in {@code x}), and their coefficients of {@code (y - a)ᵏ} are found by
     * solving {@code σ h + τ g = c} (by the extended Euclidean algorithm, in one variable, and for more variables in the
     * same way, variable by variable). The primitive part of {@code G} is then a factor. Unlike Wang's algorithm, this is
     * done with rational numbers, not modulo a power of a prime, and the leading coefficient is given to both, rather
     * than distributed over the factors, which is simpler (our choice). If the polynomial in {@code x} has more than 20
     * factors, or there are more than {@link #MAX_CANDIDATES} splits, or no point is found, it is not known.
     *
     * @see <a href="https://doi.org/10.1090/S0025-5718-1978-0568284-3">Wang: An improved multivariate polynomial factoring algorithm (1978)</a>
     * @see <a href="https://en.wikipedia.org/wiki/Hensel%27s_lemma">Wikipedia: Hensel's lemma</a>
     * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials">Wikipedia: Factorization of
     * polynomials</a>
     */
    private Hensel henselFactor() {
        List<Integer> occurring = new ArrayList<>();
        for (int v = 0; v < variables; v++) {
            int degree = degree(v);
            if (degree == 1) {
                // linear in v, and without factors not depending on it: irreducible
                return Hensel.IRREDUCIBLE;
            }
            if (degree > 0) {
                occurring.add(v);
            }
        }
        if (occurring.isEmpty()) {
            return Hensel.IRREDUCIBLE;
        }
        if (occurring.size() == 1) {
            int v = occurring.get(0);
            List<Polynomial<RationalNumber>> factors = new ArrayList<>(
                org.meeuw.math.abstractalgebra.polynomial.Factorization.ofSquareFree(univariate(v)).factors().keySet());
            return factors.size() > 1 ? new Hensel(Optional.of(of(factors.get(0), variables, v).normalized()), false) : Hensel.IRREDUCIBLE;
        }
        // the main variable, in which it has the highest degree
        int x = occurring.get(0);
        for (int v : occurring) {
            if (degree(v) > degree(x)) {
                x = v;
            }
        }
        List<Integer> others = new ArrayList<>(occurring);
        others.remove(Integer.valueOf(x));
        // the point with the fewest factors
        int[] point = null;
        List<Polynomial<RationalNumber>> factors = null;
        int found = 0;
        for (int attempt = 0; attempt < MAX_HENSEL_ATTEMPTS && found < HENSEL_POINTS; attempt++) {
            int[] candidate = point(attempt, others.size());
            Polynomial<RationalNumber> u = valueAt(x, others, candidate);
            if (u.degree() != degree(x)) {
                continue;
            }
            if (u.gcd(u.derivative()).degree() > 0) {
                continue;
            }
            found++;
            List<Polynomial<RationalNumber>> imageFactors = new ArrayList<>(
                org.meeuw.math.abstractalgebra.polynomial.Factorization.ofSquareFree(u).factors().keySet());
            if (factors == null || imageFactors.size() < factors.size()) {
                factors = imageFactors;
                point = candidate;
            }
            if (factors.size() == 1) {
                return Hensel.IRREDUCIBLE;
            }
        }
        if (factors == null) {
            return Hensel.UNKNOWN;
        }
        // the splits into two groups, with the first factor in the first, so each split once
        int r = factors.size();
        if (r > 20) {
            return Hensel.UNKNOWN;
        }
        int tried = 0;
        // modulo primes, and, if that is not known, with rational numbers, shifted to the point, so that it is at 0
        Optional<ModularHensel> modular = ModularHensel.of(this, x, others, point);
        MultivariatePolynomial shifted = null;
        for (int size = 1; size <= r / 2; size++) {
            for (int mask = 1; mask < (1 << r); mask++) {
                if (Integer.bitCount(mask) != size || (2 * size == r && (mask & 1) == 0)) {
                    continue;
                }
                if (++tried > MAX_CANDIDATES) {
                    return Hensel.UNKNOWN;
                }
                Polynomial<RationalNumber> g = PolynomialRing.RATIONAL_POLYNOMIALS.one();
                Polynomial<RationalNumber> h = PolynomialRing.RATIONAL_POLYNOMIALS.one();
                for (int i = 0; i < r; i++) {
                    if ((mask & (1 << i)) != 0) {
                        g = g.times(factors.get(i));
                    } else {
                        h = h.times(factors.get(i));
                    }
                }
                ModularHensel.Lifted modularly = modular.isPresent() ? modular.get().lift(g, h) : ModularHensel.Lifted.UNKNOWN;
                if (modularly.factor().isPresent()) {
                    return new Hensel(modularly.factor(), false);
                }
                if (modularly.known()) {
                    continue;
                }
                if (shifted == null) {
                    shifted = this;
                    for (int i = 0; i < others.size(); i++) {
                        shifted = shifted.shifted(others.get(i), point[i]);
                    }
                }
                Optional<MultivariatePolynomial> lifted = shifted.lifted(x, others, g, h);
                if (lifted.isPresent()) {
                    MultivariatePolynomial factor = lifted.get();
                    for (int i = 0; i < others.size(); i++) {
                        factor = factor.shifted(others.get(i), -point[i]);
                    }
                    factor = factor.normalized();
                    if (!factor.isConstant() && dividedBy(factor).isPresent() && !factor.equals(normalized())) {
                        return new Hensel(Optional.of(factor), false);
                    }
                }
            }
        }
        return Hensel.IRREDUCIBLE;
    }

    /**
     * What {@link #henselFactor()} found: a factor, or whether the polynomial is irreducible, or neither, if it is not
     * known.
     */
    private record Hensel(Optional<MultivariatePolynomial> factor, boolean irreducible) {
        static final Hensel IRREDUCIBLE = new Hensel(Optional.empty(), true);
        static final Hensel UNKNOWN = new Hensel(Optional.empty(), false);
    }


    /**
     * The how manieth point to try: first {@code 0}, then small integers, from {@code -k} to {@code k} for growing
     * {@code k}, in a fixed order (our choice, so that the factors are always found in the same way).
     */
    private static int[] point(int attempt, int size) {
        int[] result = new int[size];
        if (attempt == 0) {
            return result;
        }
        int range = 1 + attempt / 4;
        long seed = attempt * 2654435761L;
        for (int i = 0; i < size; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            result[i] = (int) Math.floorMod(seed >>> 33, 2L * range + 1) - range;
        }
        return result;
    }

    /**
     * The factor {@code G} of {@code l f}, for {@code l} the leading coefficient of this {@code f} in {@code x}, of
     * which the value for the {@code others} all {@code 0} is {@code g} (times a number), if it can be lifted from the
     * factorization {@code g h} of that value, see {@link #henselFactor()}: empty if {@code G H} is not {@code l f}.
     */
    private Optional<MultivariatePolynomial> lifted(int x, List<Integer> others, Polynomial<RationalNumber> g, Polynomial<RationalNumber> h) {
        List<MultivariatePolynomial> lcs = coefficients(x);
        MultivariatePolynomial l = lcs.get(lcs.size() - 1);
        MultivariatePolynomial target = times(l);
        RationalNumber l0 = l.atZero(others).leading().getValue();
        // both with leading coefficient l(0), so that their product is that of l f at 0
        MultivariatePolynomial big = of(g.times(l0.dividedBy(g.getLeadingCoefficient())), variables, x);
        MultivariatePolynomial small = of(h.times(l0.dividedBy(h.getLeadingCoefficient())), variables, x);
        int dg = big.degree(x);
        int dh = small.degree(x);
        for (int j = 0; j < others.size(); j++) {
            int y = others.get(j);
            List<Integer> lower = others.subList(0, j);
            List<Integer> higher = others.subList(j + 1, others.size());
            // l f, and l, with the variables after y 0
            MultivariatePolynomial f = target.atZero(higher);
            MultivariatePolynomial lj = l.atZero(higher);
            big = big.withLeading(x, dg, lj);
            small = small.withLeading(x, dh, lj);
            MultivariatePolynomial g0 = big.atZero(List.of(y));
            MultivariatePolynomial h0 = small.atZero(List.of(y));
            for (int k = 1; k <= f.degree(y); k++) {
                MultivariatePolynomial error = f.minus(big.times(small));
                if (error.isZero()) {
                    break;
                }
                List<MultivariatePolynomial> coefficients = error.coefficients(y);
                MultivariatePolynomial c = k < coefficients.size() ? coefficients.get(k) : constant(variables, RationalNumber.ZERO);
                for (int i = 0; i < k && i < coefficients.size(); i++) {
                    if (!coefficients.get(i).isZero()) {
                        // not a factorization
                        return Optional.empty();
                    }
                }
                if (c.isZero()) {
                    continue;
                }
                Optional<MultivariatePolynomial[]> solution = diophantine(g0, h0, c, x, lower, target.maxDegree(lower));
                if (solution.isEmpty()) {
                    return Optional.empty();
                }
                MultivariatePolynomial power = variable(variables, y, k);
                big = big.plus(solution.get()[0].times(power));
                small = small.plus(solution.get()[1].times(power));
            }
            if (!f.minus(big.times(small)).isZero()) {
                return Optional.empty();
            }
        }
        return Optional.of(big.dividedBy(big.content(x)).orElseThrow());
    }

    /**
     * {@code σ} and {@code τ} with {@code σ h + τ g = c} (so that {@code (g + σ) (h + τ)} is {@code g h + c}, but for
     * {@code σ τ}), with a degree of {@code σ} in {@code x} lower than that of {@code g}, for {@code g} and {@code h}
     * without common factors, in {@code x} and the variables {@code ys}: for none, by the extended Euclidean algorithm,
     * and else for the last of them, {@code y}, from the solution for {@code y = 0}, and those for the coefficients of
     * the powers of {@code y} of what is left, up to {@code degree}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_Diophantine_equation">Wikipedia: Polynomial Diophantine
     * equation</a>
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#B%C3%A9zout's_identity_and_extended_GCD_algorithm">Wikipedia:
     * Polynomial greatest common divisor, Bézout's identity and extended GCD algorithm</a>
     */
    private static Optional<MultivariatePolynomial[]> diophantine(MultivariatePolynomial g, MultivariatePolynomial h, MultivariatePolynomial c, int x, List<Integer> ys, int degree) {
        int variables = g.variables;
        if (ys.isEmpty()) {
            Polynomial<RationalNumber> ug = g.univariate(x);
            Polynomial<RationalNumber> uh = h.univariate(x);
            Polynomial<RationalNumber> uc = c.univariate(x);
            Polynomial.Bezout<RationalNumber> bezout = ug.extendedGcd(uh);
            if (bezout.gcd().degree() != 0) {
                return Optional.empty();
            }
            // s g + t h = 1, so t c h + s c g = c, and with σ = t c mod g
            Polynomial<RationalNumber> sigma = bezout.t().times(uc).dividedWithRemainder(ug).remainder();
            Polynomial<RationalNumber> tau = uc.minus(sigma.times(uh)).dividedWithRemainder(ug).quotient();
            return Optional.of(new MultivariatePolynomial[]{of(sigma, variables, x), of(tau, variables, x)});
        }
        int y = ys.get(ys.size() - 1);
        List<Integer> rest = ys.subList(0, ys.size() - 1);
        MultivariatePolynomial g0 = g.atZero(List.of(y));
        MultivariatePolynomial h0 = h.atZero(List.of(y));
        Optional<MultivariatePolynomial[]> first = diophantine(g0, h0, c.atZero(List.of(y)), x, rest, degree);
        if (first.isEmpty()) {
            return Optional.empty();
        }
        MultivariatePolynomial sigma = first.get()[0];
        MultivariatePolynomial tau = first.get()[1];
        for (int k = 1; k <= degree; k++) {
            MultivariatePolynomial error = c.minus(sigma.times(h)).minus(tau.times(g));
            if (error.isZero()) {
                break;
            }
            List<MultivariatePolynomial> coefficients = error.coefficients(y);
            if (k >= coefficients.size()) {
                continue;
            }
            MultivariatePolynomial ck = coefficients.get(k);
            if (ck.isZero()) {
                continue;
            }
            Optional<MultivariatePolynomial[]> next = diophantine(g0, h0, ck, x, rest, degree);
            if (next.isEmpty()) {
                return Optional.empty();
            }
            MultivariatePolynomial power = variable(variables, y, k);
            sigma = sigma.plus(next.get()[0].times(power));
            tau = tau.plus(next.get()[1].times(power));
        }
        return Optional.of(new MultivariatePolynomial[]{sigma, tau});
    }

    /**
     * The value for the {@code others} the numbers of {@code point}, a polynomial in {@code x}.
     */
    private Polynomial<RationalNumber> valueAt(int x, List<Integer> others, int[] point) {
        RationalNumber[] coefficients = new RationalNumber[degree(x) + 1];
        Arrays.fill(coefficients, RationalNumber.ZERO);
        terms.forEach((exponents, coefficient) -> {
            BigInteger value = BigInteger.ONE;
            for (int i = 0; i < others.size(); i++) {
                int e = exponents.exponents()[others.get(i)];
                if (e > 0) {
                    value = value.multiply(BigInteger.valueOf(point[i]).pow(e));
                }
            }
            int power = exponents.exponents()[x];
            coefficients[power] = coefficients[power].plus(coefficient.times(RationalNumber.of(value)));
        });
        return PolynomialRing.RATIONAL_POLYNOMIALS.newElement(coefficients);
    }

    /**
     * With {@code variable} replaced by {@code variable + value}.
     */
    private MultivariatePolynomial shifted(int variable, int value) {
        if (value == 0) {
            return this;
        }
        List<MultivariatePolynomial> coefficients = coefficients(variable);
        MultivariatePolynomial binomial = variable(variables, variable, 1).plus(constant(variables, RationalNumber.of(value)));
        // Horner's method
        MultivariatePolynomial result = constant(variables, RationalNumber.ZERO);
        for (int i = coefficients.size() - 1; i >= 0; i--) {
            result = result.times(binomial).plus(coefficients.get(i));
        }
        return result;
    }

    /**
     * With the variables {@code 0}.
     */
    private MultivariatePolynomial atZero(List<Integer> zeros) {
        if (zeros.isEmpty()) {
            return this;
        }
        Map<Exponents, RationalNumber> result = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            for (int v : zeros) {
                if (exponents.exponents()[v] != 0) {
                    return;
                }
            }
            result.put(exponents, coefficient);
        });
        return new MultivariatePolynomial(variables, result);
    }

    /**
     * With {@code leading} as the coefficient of {@code x} to the power {@code degree}.
     */
    private MultivariatePolynomial withLeading(int x, int degree, MultivariatePolynomial leading) {
        List<MultivariatePolynomial> coefficients = coefficients(x);
        MultivariatePolynomial power = variable(variables, x, degree);
        MultivariatePolynomial old = degree < coefficients.size() ? coefficients.get(degree) : constant(variables, RationalNumber.ZERO);
        return plus(leading.minus(old).times(power));
    }

    /**
     * The highest degree in one of the variables.
     */
    private int maxDegree(List<Integer> variables) {
        int result = 0;
        for (int v : variables) {
            result = Math.max(result, degree(v));
        }
        return result;
    }

    /**
     * This polynomial in only {@code variable}, as a {@link Polynomial} of {@link PolynomialRing#RATIONAL_POLYNOMIALS}.
     */
    private Polynomial<RationalNumber> univariate(int variable) {
        RationalNumber[] coefficients = new RationalNumber[degree(variable) + 1];
        Arrays.fill(coefficients, RationalNumber.ZERO);
        terms.forEach((exponents, coefficient) -> {
            for (int v = 0; v < variables; v++) {
                if (v != variable && exponents.exponents()[v] != 0) {
                    throw new IllegalStateException(this + " is not a polynomial in one variable");
                }
            }
            coefficients[exponents.exponents()[variable]] = coefficient;
        });
        return PolynomialRing.RATIONAL_POLYNOMIALS.newElement(coefficients);
    }

    /**
     * The polynomial in one variable as one in {@code variable} of {@code variables}.
     */
    private static MultivariatePolynomial of(Polynomial<RationalNumber> polynomial, int variables, int variable) {
        Map<Exponents, RationalNumber> terms = new HashMap<>();
        for (int i = 0; i <= polynomial.degree(); i++) {
            if (!polynomial.getCoefficient(i).isZero()) {
                int[] exponents = new int[variables];
                exponents[variable] = i;
                terms.put(new Exponents(exponents), polynomial.getCoefficient(i));
            }
        }
        return new MultivariatePolynomial(variables, terms);
    }

    /**
     * The divisors of a polynomial with integer coefficients, with a positive number, if there are not too many.
     */
    private static Optional<List<MultivariatePolynomial>> divisors(MultivariatePolynomial polynomial) {
        Factorization factorization = factor(polynomial);
        BigInteger number = factorization.content().getNumerator().abs();
        if (!factorization.content().getDenominator().equals(BigInteger.ONE) || number.compareTo(MAX_DIVIDED) > 0) {
            return Optional.empty();
        }
        List<MultivariatePolynomial> result = new ArrayList<>();
        for (BigInteger divisor : divisors(number)) {
            result.add(constant(polynomial.variables, RationalNumber.of(divisor)));
        }
        for (Map.Entry<MultivariatePolynomial, Integer> factor : factorization.factors().entrySet()) {
            List<MultivariatePolynomial> next = new ArrayList<>();
            for (MultivariatePolynomial divisor : result) {
                MultivariatePolynomial power = divisor;
                for (int i = 0; i <= factor.getValue(); i++) {
                    next.add(power);
                    power = power.times(factor.getKey());
                }
            }
            result = next;
            if (result.size() > MAX_CANDIDATES) {
                return Optional.empty();
            }
        }
        return Optional.of(result);
    }

    private static List<BigInteger> divisors(BigInteger n) {
        List<BigInteger> result = new ArrayList<>();
        long value = n.longValueExact();
        for (long d = 1; d * d <= value; d++) {
            if (value % d == 0) {
                result.add(BigInteger.valueOf(d));
                if (d * d != value) {
                    result.add(BigInteger.valueOf(value / d));
                }
            }
        }
        result.sort(Comparator.naturalOrder());
        return result;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof MultivariatePolynomial other && variables == other.variables && terms.equals(other.terms);
    }

    @Override
    public int hashCode() {
        return terms.hashCode();
    }

    @Override
    public String toString() {
        return terms.toString();
    }
}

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
     * The largest degree of the polynomial in one variable that a polynomial is substituted into, to factor it. Our
     * choice, to keep that cheap.
     */
    private static final int MAX_KRONECKER_DEGREE = 400;

    /**
     * A rational number, with a positive denominator, and no common divisors.
     */
    record Rational(BigInteger numerator, BigInteger denominator) {
        static final Rational ZERO = new Rational(BigInteger.ZERO, BigInteger.ONE);
        static final Rational ONE = new Rational(BigInteger.ONE, BigInteger.ONE);

        static Rational of(BigInteger numerator, BigInteger denominator) {
            if (denominator.signum() == 0) {
                throw new ArithmeticException("Division by zero");
            }
            if (denominator.signum() < 0) {
                numerator = numerator.negate();
                denominator = denominator.negate();
            }
            BigInteger gcd = numerator.gcd(denominator);
            if (gcd.signum() == 0) {
                return ZERO;
            }
            return new Rational(numerator.divide(gcd), denominator.divide(gcd));
        }

        static Rational of(BigInteger integer) {
            return new Rational(integer, BigInteger.ONE);
        }

        Rational plus(Rational other) {
            return of(numerator.multiply(other.denominator).add(other.numerator.multiply(denominator)), denominator.multiply(other.denominator));
        }

        Rational times(Rational other) {
            return of(numerator.multiply(other.numerator), denominator.multiply(other.denominator));
        }

        Rational dividedBy(Rational other) {
            return of(numerator.multiply(other.denominator), denominator.multiply(other.numerator));
        }

        Rational negation() {
            return new Rational(numerator.negate(), denominator);
        }

        int signum() {
            return numerator.signum();
        }

        boolean isOne() {
            return numerator.equals(BigInteger.ONE) && denominator.equals(BigInteger.ONE);
        }
    }

    /**
     * The exponents of the variables of a term.
     */
    record Exponents(int[] exponents) implements Comparable<Exponents> {

        int degree() {
            return Arrays.stream(exponents).sum();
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
            int compared = Integer.compare(other.degree(), degree());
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
    record Factorization(Rational content, Map<MultivariatePolynomial, Integer> factors) {
    }

    private final int variables;
    private final SortedMap<Exponents, Rational> terms;

    MultivariatePolynomial(int variables, Map<Exponents, Rational> terms) {
        this.variables = variables;
        SortedMap<Exponents, Rational> map = new TreeMap<>();
        terms.forEach((exponents, coefficient) -> {
            if (coefficient.signum() != 0) {
                map.put(exponents, coefficient);
            }
        });
        this.terms = Collections.unmodifiableSortedMap(map);
    }

    static MultivariatePolynomial constant(int variables, Rational value) {
        return new MultivariatePolynomial(variables, Map.of(new Exponents(new int[variables]), value));
    }

    static MultivariatePolynomial variable(int variables, int variable, int exponent) {
        int[] exponents = new int[variables];
        exponents[variable] = exponent;
        return new MultivariatePolynomial(variables, Map.of(new Exponents(exponents), Rational.ONE));
    }

    SortedMap<Exponents, Rational> terms() {
        return terms;
    }

    boolean isZero() {
        return terms.isEmpty();
    }

    boolean isConstant() {
        return terms.isEmpty() || (terms.size() == 1 && terms.firstKey().degree() == 0);
    }

    Map.Entry<Exponents, Rational> leading() {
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
        Map<Exponents, Rational> result = new HashMap<>(terms);
        other.terms.forEach((exponents, coefficient) -> result.merge(exponents, coefficient, Rational::plus));
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial times(MultivariatePolynomial other) {
        Map<Exponents, Rational> result = new HashMap<>();
        terms.forEach((e1, c1) -> other.terms.forEach((e2, c2) -> result.merge(e1.times(e2), c1.times(c2), Rational::plus)));
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial times(Rational factor) {
        Map<Exponents, Rational> result = new HashMap<>();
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
        Map.Entry<Exponents, Rational> leading = divisor.leading();
        MultivariatePolynomial remainder = this;
        Map<Exponents, Rational> quotient = new HashMap<>();
        while (!remainder.isZero()) {
            Map.Entry<Exponents, Rational> term = remainder.leading();
            Optional<Exponents> exponents = term.getKey().dividedBy(leading.getKey());
            if (exponents.isEmpty()) {
                return Optional.empty();
            }
            Rational coefficient = term.getValue().dividedBy(leading.getValue());
            quotient.put(exponents.get(), coefficient);
            remainder = remainder.plus(divisor.times(new MultivariatePolynomial(variables, Map.of(exponents.get(), coefficient.negation()))));
        }
        return Optional.of(new MultivariatePolynomial(variables, quotient));
    }

    /**
     * The coefficients of the powers of {@code variable} (from {@code 0}), which are polynomials in the other variables.
     */
    List<MultivariatePolynomial> coefficients(int variable) {
        List<Map<Exponents, Rational>> result = new ArrayList<>();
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
    Rational content() {
        BigInteger numerators = BigInteger.ZERO;
        BigInteger denominators = BigInteger.ONE;
        for (Rational coefficient : terms.values()) {
            numerators = numerators.gcd(coefficient.numerator());
            denominators = denominators.divide(denominators.gcd(coefficient.denominator())).multiply(coefficient.denominator());
        }
        Rational content = Rational.of(numerators, denominators);
        return leading().getValue().signum() < 0 ? content.negation() : content;
    }

    /**
     * The polynomial as a product of irreducible factors: its content, the powers of variables it can be divided by, its
     * {@link #squareFree(MultivariatePolynomial) square-free parts}, which give the repeated factors, and of those the
     * content as a polynomial in one of its variables, by factoring its coefficients (which have fewer variables), and
     * factors {@code a v + b}, of which {@code a} divides its highest coefficient, and {@code b} its lowest, as
     * polynomials in {@code v}, like in the rational root theorem. What remains, and is not linear in any of its
     * variables, is factored by {@link Zassenhaus} (after a Kronecker substitution, if it has more variables), like
     * {@code x⁴ + 4 = (x² + 2 x + 2) (x² - 2 x + 2)}. Only that is not done for polynomials too large for it (of which the
     * substitution would have a degree over 400, our choice), so some of their factors may be not found.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rational_root_theorem">Wikipedia: Rational root theorem</a>
     * @see <a href="https://en.wikipedia.org/wiki/Gauss%27s_lemma_(polynomials)">Wikipedia: Gauss's lemma (polynomials)</a>
     */
    static Factorization factor(MultivariatePolynomial polynomial) {
        if (polynomial.isZero()) {
            return new Factorization(Rational.ZERO, Map.of());
        }
        Rational content = polynomial.content();
        MultivariatePolynomial rest = polynomial.times(Rational.ONE.dividedBy(content));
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
        rest = rest.dividedBy(new MultivariatePolynomial(polynomial.variables, Map.of(new Exponents(minimal), Rational.ONE))).orElseThrow();

        if (rest.isConstant()) {
            return new Factorization(content.times(rest.leading().getValue()), factors);
        }
        // its square-free parts, and the number they are multiplied by
        Map<MultivariatePolynomial, Integer> squareFree = squareFree(rest);
        MultivariatePolynomial product = constant(polynomial.variables, Rational.ONE);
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
                Optional<MultivariatePolynomial> factor = next.factor();
                if (factor.isEmpty()) {
                    factor = next.kroneckerFactor();
                }
                if (factor.isEmpty()) {
                    factors.merge(next, multiplicity, Integer::sum);
                    continue;
                }
                MultivariatePolynomial other = next.dividedBy(factor.get()).orElseThrow();
                for (MultivariatePolynomial p : List.of(factor.get(), other)) {
                    Rational c = p.content();
                    for (int i = 0; i < multiplicity; i++) {
                        content = content.times(c);
                    }
                    queue.push(p.times(Rational.ONE.dividedBy(c)));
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
     * The greatest common divisor of two polynomials, primitive, with a positive leading coefficient: as polynomials in
     * one of their variables, the greatest common divisor of their contents (with fewer variables), times that of their
     * primitive parts, by the Euclidean algorithm with pseudo-remainders, keeping only the primitive parts of those.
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
            return constant(a.variables, Rational.ONE);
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
                pa = constant(a.variables, Rational.ONE);
                break;
            }
            MultivariatePolynomial remainder = pa.pseudoRemainder(pb, v);
            pa = pb;
            pb = remainder.isZero() ? remainder : remainder.dividedBy(remainder.content(v)).orElseThrow().normalized();
        }
        return content.times(pa.dividedBy(pa.content(v)).orElseThrow()).normalized();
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
        Map<Exponents, Rational> result = new HashMap<>();
        terms.forEach((exponents, coefficient) -> {
            int exponent = exponents.exponents()[variable];
            if (exponent > 0) {
                int[] lowered = exponents.exponents().clone();
                lowered[variable]--;
                result.merge(new Exponents(lowered), coefficient.times(Rational.of(BigInteger.valueOf(exponent))), Rational::plus);
            }
        });
        return new MultivariatePolynomial(variables, result);
    }

    MultivariatePolynomial minus(MultivariatePolynomial other) {
        return plus(other.times(Rational.ONE.negation()));
    }

    /**
     * Primitive, with integer coefficients without common divisors, and a positive leading coefficient.
     */
    MultivariatePolynomial normalized() {
        return times(Rational.ONE.dividedBy(content()));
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
     * A factor of this primitive polynomial, that is not a number or the polynomial itself, if one is found.
     */
    private Optional<MultivariatePolynomial> factor() {
        List<Integer> occurring = new ArrayList<>();
        for (int v = 0; v < variables; v++) {
            if (degree(v) > 0) {
                occurring.add(v);
            }
        }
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
        // a factor a v + b
        for (int v : occurring) {
            List<MultivariatePolynomial> coefficients = coefficients(v);
            if (coefficients.size() < 3) {
                continue;
            }
            Optional<List<MultivariatePolynomial>> as = divisors(coefficients.get(coefficients.size() - 1));
            Optional<List<MultivariatePolynomial>> bs = divisors(coefficients.get(0));
            if (as.isEmpty() || bs.isEmpty() || (long) as.get().size() * bs.get().size() > MAX_CANDIDATES) {
                continue;
            }
            for (MultivariatePolynomial a : as.get()) {
                MultivariatePolynomial av = a.times(variable(variables, v, 1));
                for (MultivariatePolynomial b : bs.get()) {
                    for (MultivariatePolynomial candidate : List.of(av.plus(b), av.plus(b.times(Rational.ONE.negation())))) {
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
     * A factor of this primitive, square-free polynomial, of which no factor is linear in one of its variables, if it has
     * one. By Kronecker's substitution: its variables are substituted by {@code t}, {@code t^D}, {@code t^(D²)}, ...,
     * with {@code D} larger than its degree in each of them, and that polynomial in {@code t} is factored by
     * {@link Zassenhaus}. As {@code D} is larger than the degree of every factor in each variable, the substitution of
     * every factor can be undone: the products of subsets of the factors in {@code t} are substituted back, and tried.
     * That argument, and this use of the substitution for factoring, are ours: the sources only give the substitution
     * (one-to-one for polynomials of lower degrees), and that Kronecker reduced factoring in more variables to factoring
     * in one.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Kronecker_substitution">Wikipedia: Kronecker substitution</a>
     * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials">Wikipedia: Factorization of
     * polynomials</a>
     */
    private Optional<MultivariatePolynomial> kroneckerFactor() {
        List<Integer> occurring = new ArrayList<>();
        int base = 0;
        for (int v = 0; v < variables; v++) {
            int degree = degree(v);
            if (degree == 1) {
                // linear in v, and without factors not depending on it: irreducible
                return Optional.empty();
            }
            if (degree > 0) {
                occurring.add(v);
                base = Math.max(base, degree + 1);
            }
        }
        if (occurring.isEmpty()) {
            return Optional.empty();
        }
        long limit = 1;
        for (int i = 0; i < occurring.size(); i++) {
            limit *= base;
            if (limit > MAX_KRONECKER_DEGREE + 1) {
                return Optional.empty();
            }
        }
        // the substitution
        Map<Exponents, Rational> substituted = new HashMap<>();
        for (Map.Entry<Exponents, Rational> term : terms.entrySet()) {
            int exponent = 0;
            int power = 1;
            for (int v : occurring) {
                exponent += term.getKey().exponents()[v] * power;
                power *= base;
            }
            substituted.merge(new Exponents(new int[]{exponent}), term.getValue(), Rational::plus);
        }
        MultivariatePolynomial univariate = new MultivariatePolynomial(1, substituted);
        // its irreducible factors, as often as they occur
        List<BigInteger[]> factors = new ArrayList<>();
        List<Integer> multiplicities = new ArrayList<>();
        for (Map.Entry<MultivariatePolynomial, Integer> part : squareFree(univariate).entrySet()) {
            int degree = part.getKey().degree(0);
            BigInteger[] coefficients = new BigInteger[degree + 1];
            Arrays.fill(coefficients, BigInteger.ZERO);
            part.getKey().terms.forEach((exponents, coefficient) -> coefficients[exponents.exponents()[0]] = coefficient.numerator());
            for (BigInteger[] factor : Zassenhaus.factor(coefficients)) {
                factors.add(factor);
                multiplicities.add(part.getValue());
            }
        }
        if (factors.size() == 1 && multiplicities.get(0) == 1) {
            return Optional.empty();
        }
        // the products of the subsets of them, by how often each factor is in it
        int[] counts = new int[factors.size()];
        for (int tried = 0; tried < MAX_CANDIDATES; tried++) {
            int i = 0;
            while (i < counts.length && counts[i] == multiplicities.get(i)) {
                counts[i] = 0;
                i++;
            }
            if (i == counts.length) {
                break;
            }
            counts[i]++;
            BigInteger[] product = {BigInteger.ONE};
            for (int j = 0; j < counts.length; j++) {
                for (int c = 0; c < counts[j]; c++) {
                    product = multiply(product, factors.get(j));
                }
            }
            Optional<MultivariatePolynomial> candidate = backSubstituted(product, occurring, base, limit);
            if (candidate.isPresent() && !candidate.get().isConstant() && dividedBy(candidate.get()).isPresent()) {
                MultivariatePolynomial factor = candidate.get().normalized();
                if (!factor.equals(normalized())) {
                    return Optional.of(factor);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<MultivariatePolynomial> backSubstituted(BigInteger[] univariate, List<Integer> occurring, int base, long limit) {
        Map<Exponents, Rational> result = new HashMap<>();
        for (int e = 0; e < univariate.length; e++) {
            if (univariate[e].signum() == 0) {
                continue;
            }
            if (e >= limit) {
                return Optional.empty();
            }
            int[] exponents = new int[variables];
            int rest = e;
            for (int v : occurring) {
                exponents[v] = rest % base;
                rest /= base;
            }
            result.put(new Exponents(exponents), Rational.of(univariate[e]));
        }
        return Optional.of(new MultivariatePolynomial(variables, result));
    }

    private static BigInteger[] multiply(BigInteger[] a, BigInteger[] b) {
        BigInteger[] result = new BigInteger[a.length + b.length - 1];
        Arrays.fill(result, BigInteger.ZERO);
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < b.length; j++) {
                result[i + j] = result[i + j].add(a[i].multiply(b[j]));
            }
        }
        return result;
    }

    /**
     * The divisors of a polynomial with integer coefficients, with a positive number, if there are not too many.
     */
    private static Optional<List<MultivariatePolynomial>> divisors(MultivariatePolynomial polynomial) {
        Factorization factorization = factor(polynomial);
        BigInteger number = factorization.content().numerator().abs();
        if (!factorization.content().denominator().equals(BigInteger.ONE) || number.compareTo(MAX_DIVIDED) > 0) {
            return Optional.empty();
        }
        List<MultivariatePolynomial> result = new ArrayList<>();
        for (BigInteger divisor : divisors(number)) {
            result.add(constant(polynomial.variables, Rational.of(divisor)));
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

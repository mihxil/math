/*
 *  Copyright 2027 Michiel Meeuwissen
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

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.polynomial.IntegerPolynomials;
import org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.symbolic.MultivariatePolynomial.Exponents;

import static org.meeuw.math.IntegerUtils.symmetricRemainder;

/**
 * The greatest common divisor of two polynomials with integer coefficients in any number of variables, by the modular
 * algorithm of Brown: modulo primes {@code p} (below {@code 2³¹}, so that their products fit in a {@code long}), and
 * there, with {@code y} the last of their variables, as polynomials in the others with coefficients in
 * {@code ℤ_p[y]}, of which the contents are taken out, for values of {@code y}, with one variable less, which are
 * interpolated (by Newton's method). Those of several primes are combined by the Chinese remainder theorem, until
 * that doesn't change anymore, and the result divides both. Images with a larger leading exponent (in the
 * lexicographic order of the variables) than another are discarded, as their prime or value is unlucky. Unlike the
 * heuristic algorithm, it needs no large integers, which take quadratic time to calculate the greatest common divisor
 * of, except those of the result itself.
 *
 * @see <a href="https://doi.org/10.1145/321662.321664">Brown: On Euclid's algorithm and the computation of polynomial greatest common divisors (1971)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Modular_GCD_algorithm">Wikipedia: Polynomial greatest common divisor, Modular GCD algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Chinese_remainder_theorem">Wikipedia: Chinese remainder theorem</a>
 * @see <a href="https://en.wikipedia.org/wiki/Newton_polynomial">Wikipedia: Newton polynomial</a>
 * @since 1.1
 */
final class ModularGcd {

    /**
     * How many primes are tried, at most, before it gives up. Our choice.
     */
    private static final int MAX_PRIMES = 200;

    /**
     * The largest prime that is used, {@code 2³¹ - 1}, the next ones are the primes below it.
     */
    private static final long FIRST_PRIME = 2147483647L;

    private ModularGcd() {
    }

    /**
     * The greatest common divisor of two primitive polynomials with integer coefficients, primitive, with a positive
     * leading coefficient, if it is found.
     */
    static Optional<MultivariatePolynomial> gcd(MultivariatePolynomial a, MultivariatePolynomial b) {
        int variables = a.variables();
        BigInteger la = lexLeading(a).getValue().getNumerator();
        BigInteger lb = lexLeading(b).getValue().getNumerator();
        // the leading coefficient of the greatest common divisor divides both
        BigInteger g = la.gcd(lb);
        Map<Exponents, BigInteger> combined = null;
        BigInteger modulus = null;
        int[] leading = null;
        long p = FIRST_PRIME;
        for (int tried = 0; tried < MAX_PRIMES; tried++, p = IntegerUtils.previousPrime(p)) {
            BigInteger prime = BigInteger.valueOf(p);
            if (la.mod(prime).signum() == 0 || lb.mod(prime).signum() == 0) {
                continue;
            }
            Map<Exponents, Long> image = gcd(reduced(a, p), reduced(b, p), variables, p);
            if (image.isEmpty()) {
                // unlucky
                continue;
            }
            int[] exponents = lexLeadingExponents(image);
            if (isConstant(exponents)) {
                return Optional.of(MultivariatePolynomial.constant(variables, RationalNumber.ONE));
            }
            image = times(image, g.mod(prime).longValue(), p);
            int compared = leading == null ? -1 : Arrays.compare(exponents, leading);
            if (compared > 0) {
                // an unlucky prime
                continue;
            }
            if (compared < 0) {
                // the first, or the others were unlucky
                combined = symmetric(image, p);
                modulus = prime;
                leading = exponents;
                continue;
            }
            Map<Exponents, BigInteger> next = chineseRemainder(combined, modulus, image, p);
            modulus = modulus.multiply(prime);
            if (next.equals(combined)) {
                MultivariatePolynomial candidate = polynomial(variables, next).normalized();
                if (divides(candidate, a) && divides(candidate, b)) {
                    return Optional.of(candidate);
                }
            }
            combined = next;
        }
        return Optional.empty();
    }

    /**
     * Whether the primitive polynomial {@code divisor} divides the primitive polynomial {@code polynomial}, both with
     * integer coefficients: with integers only, as the quotient then has integer coefficients too (Gauss's lemma), so
     * that it is not, as soon as a leading coefficient is not divisible.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Gauss%27s_lemma_(polynomials)">Wikipedia: Gauss's lemma (polynomials)</a>
     */
    static boolean divides(MultivariatePolynomial divisor, MultivariatePolynomial polynomial) {
        int variables = divisor.variables();
        int occurring = -1;
        int count = 0;
        for (int v = 0; v < variables; v++) {
            if (divisor.degree(v) > polynomial.degree(v)) {
                return false;
            }
            if (polynomial.degree(v) > 0) {
                occurring = v;
                count++;
            }
        }
        if (count == 1) {
            return IntegerPolynomials.divides(dense(divisor, occurring), dense(polynomial, occurring));
        }
        List<Map.Entry<Exponents, BigInteger>> terms = new ArrayList<>();
        divisor.terms().forEach((e, c) -> terms.add(Map.entry(e, c.getNumerator())));
        Exponents leading = terms.get(0).getKey();
        BigInteger lc = terms.get(0).getValue();
        TreeMap<Exponents, BigInteger> remainder = new TreeMap<>();
        polynomial.terms().forEach((e, c) -> remainder.put(e, c.getNumerator()));
        while (!remainder.isEmpty()) {
            Map.Entry<Exponents, BigInteger> term = remainder.firstEntry();
            Optional<Exponents> exponents = term.getKey().dividedBy(leading);
            if (exponents.isEmpty()) {
                return false;
            }
            BigInteger[] quotient = term.getValue().divideAndRemainder(lc);
            if (quotient[1].signum() != 0) {
                return false;
            }
            for (Map.Entry<Exponents, BigInteger> d : terms) {
                Exponents product = d.getKey().times(exponents.get());
                BigInteger difference = remainder.getOrDefault(product, BigInteger.ZERO).subtract(d.getValue().multiply(quotient[0]));
                if (difference.signum() == 0) {
                    remainder.remove(product);
                } else {
                    remainder.put(product, difference);
                }
            }
        }
        return true;
    }

    /**
     * The integer coefficients of a polynomial in one variable, of its power {@code 0} first.
     */
    private static BigInteger[] dense(MultivariatePolynomial polynomial, int variable) {
        BigInteger[] result = new BigInteger[polynomial.degree(variable) + 1];
        Arrays.fill(result, BigInteger.ZERO);
        polynomial.terms().forEach((e, c) -> result[e.exponents()[variable]] = c.getNumerator());
        return result;
    }

    /**
     * The greatest common divisor of two polynomials modulo {@code p}, with a leading coefficient {@code 1} in the
     * lexicographic order; empty if the values that were tried were unlucky.
     */
    private static Map<Exponents, Long> gcd(Map<Exponents, Long> a, Map<Exponents, Long> b, int variables, long p) {
        if (a.isEmpty()) {
            return monic(b, p);
        }
        if (b.isEmpty()) {
            return monic(a, p);
        }
        int y = -1;
        for (Exponents e : a.keySet()) {
            y = Math.max(y, last(e));
        }
        for (Exponents e : b.keySet()) {
            y = Math.max(y, last(e));
        }
        if (y < 0) {
            // both numbers
            return constant(variables);
        }
        // as polynomials in the other variables, with coefficients in ℤ_p[y]
        Map<Exponents, long[]> sa = split(a, y);
        Map<Exponents, long[]> sb = split(b, y);
        long[] ca = content(sa, p);
        long[] cb = content(sb, p);
        long[] c = ModularPolynomials.gcd(ca, cb, p);
        sa = dividedBy(sa, ca, p);
        sb = dividedBy(sb, cb, p);
        if (sa.size() == 1 && sa.keySet().iterator().next().degree() == 0 || sb.size() == 1 && sb.keySet().iterator().next().degree() == 0) {
            // a primitive part is 1
            return monic(joined(Map.of(new Exponents(new int[variables]), c), y), p);
        }
        long[] lcA = sa.get(lexLeadingExponents(sa.keySet()));
        long[] lcB = sb.get(lexLeadingExponents(sb.keySet()));
        long[] g = ModularPolynomials.gcd(lcA, lcB, p);
        int bound = Math.min(degree(sa), degree(sb)) + ModularPolynomials.degree(g);
        Map<Exponents, long[]> interpolated = null;
        long[] product = {1};
        int[] leading = null;
        int points = 0;
        for (long alpha = 1; alpha < p && alpha < 1L + 10L * (bound + 10); alpha++) {
            if (ModularPolynomials.value(lcA, alpha, p) == 0 || ModularPolynomials.value(lcB, alpha, p) == 0) {
                continue;
            }
            Map<Exponents, Long> image = gcd(valued(sa, alpha, p), valued(sb, alpha, p), variables, p);
            if (image.isEmpty()) {
                continue;
            }
            int[] exponents = lexLeadingExponents(image);
            if (isConstant(exponents)) {
                // the primitive parts have no common factor
                return monic(joined(Map.of(new Exponents(new int[variables]), c), y), p);
            }
            image = times(image, ModularPolynomials.value(g, alpha, p), p);
            int compared = leading == null ? -1 : Arrays.compare(exponents, leading);
            if (compared > 0) {
                continue;
            }
            if (compared < 0) {
                interpolated = new HashMap<>();
                product = new long[] {1};
                leading = exponents;
                points = 0;
            }
            // Newton: C + (image - C(α)) q / q(α), with q the product of y - αᵢ of the points so far
            long inverse = IntegerUtils.modInverse(ModularPolynomials.value(product, alpha, p), p);
            Set<Exponents> keys = new HashSet<>(interpolated.keySet());
            keys.addAll(image.keySet());
            for (Exponents e : keys) {
                long[] current = interpolated.getOrDefault(e, new long[0]);
                long difference = Math.floorMod(image.getOrDefault(e, 0L) - ModularPolynomials.value(current, alpha, p), p);
                if (difference != 0) {
                    long[] next = ModularPolynomials.plus(current, ModularPolynomials.times(product, difference * inverse % p, p), p);
                    if (next.length == 0) {
                        interpolated.remove(e);
                    } else {
                        interpolated.put(e, next);
                    }
                }
            }
            product = ModularPolynomials.times(product, new long[] {Math.floorMod(-alpha, p), 1}, p);
            points++;
            if (points > bound) {
                Map<Exponents, long[]> primitive = dividedBy(interpolated, content(interpolated, p), p);
                Map<Exponents, long[]> result = new HashMap<>();
                primitive.forEach((e, coefficient) -> result.put(e, ModularPolynomials.times(coefficient, c, p)));
                return monic(joined(result, y), p);
            }
        }
        return Map.of();
    }

    /**
     * The polynomial modulo {@code p}, of which the coefficients must be integers.
     */
    private static Map<Exponents, Long> reduced(MultivariatePolynomial polynomial, long p) {
        BigInteger prime = BigInteger.valueOf(p);
        Map<Exponents, Long> result = new HashMap<>();
        polynomial.terms().forEach((e, coefficient) -> {
            if (!coefficient.getDenominator().equals(BigInteger.ONE)) {
                throw new IllegalArgumentException("Not an integer: " + coefficient);
            }
            long value = coefficient.getNumerator().mod(prime).longValue();
            if (value != 0) {
                result.put(e, value);
            }
        });
        return result;
    }

    /**
     * As a polynomial in the other variables than {@code y} (of which the exponents are then {@code 0}), with
     * coefficients in {@code ℤ_p[y]}.
     */
    private static Map<Exponents, long[]> split(Map<Exponents, Long> polynomial, int y) {
        Map<Exponents, List<long[]>> powers = new HashMap<>();
        Map<Exponents, long[]> result = new HashMap<>();
        Map<Exponents, Integer> degrees = new HashMap<>();
        polynomial.forEach((e, coefficient) -> {
            int[] rest = e.exponents().clone();
            rest[y] = 0;
            degrees.merge(new Exponents(rest), e.exponents()[y], Math::max);
        });
        degrees.forEach((rest, degree) -> result.put(rest, new long[degree + 1]));
        polynomial.forEach((e, coefficient) -> {
            int[] rest = e.exponents().clone();
            rest[y] = 0;
            result.get(new Exponents(rest))[e.exponents()[y]] = coefficient;
        });
        return result;
    }

    /**
     * The inverse of {@link #split}.
     */
    private static Map<Exponents, Long> joined(Map<Exponents, long[]> polynomial, int y) {
        Map<Exponents, Long> result = new HashMap<>();
        polynomial.forEach((rest, coefficient) -> {
            for (int i = 0; i < coefficient.length; i++) {
                if (coefficient[i] != 0) {
                    int[] e = rest.exponents().clone();
                    e[y] = i;
                    result.put(new Exponents(e), coefficient[i]);
                }
            }
        });
        return result;
    }

    /**
     * The greatest common divisor of the coefficients, monic.
     */
    private static long[] content(Map<Exponents, long[]> polynomial, long p) {
        long[] result = new long[0];
        for (long[] coefficient : polynomial.values()) {
            result = ModularPolynomials.gcd(result, coefficient, p);
            if (result.length == 1) {
                break;
            }
        }
        return result;
    }

    private static Map<Exponents, long[]> dividedBy(Map<Exponents, long[]> polynomial, long[] divisor, long p) {
        if (divisor.length <= 1) {
            return polynomial;
        }
        Map<Exponents, long[]> result = new HashMap<>();
        polynomial.forEach((e, coefficient) -> result.put(e, ModularPolynomials.quotient(coefficient, divisor, p)));
        return result;
    }

    /**
     * The highest degree of the coefficients, in {@code y}.
     */
    private static int degree(Map<Exponents, long[]> polynomial) {
        int result = 0;
        for (long[] coefficient : polynomial.values()) {
            result = Math.max(result, ModularPolynomials.degree(coefficient));
        }
        return result;
    }

    /**
     * With {@code y = alpha}.
     */
    private static Map<Exponents, Long> valued(Map<Exponents, long[]> polynomial, long alpha, long p) {
        Map<Exponents, Long> result = new HashMap<>();
        polynomial.forEach((rest, coefficient) -> {
            long value = ModularPolynomials.value(coefficient, alpha, p);
            if (value != 0) {
                result.put(rest, value);
            }
        });
        return result;
    }

    private static Map<Exponents, Long> times(Map<Exponents, Long> polynomial, long factor, long p) {
        Map<Exponents, Long> result = new HashMap<>();
        polynomial.forEach((e, coefficient) -> result.put(e, coefficient * factor % p));
        return result;
    }

    /**
     * Divided by its leading coefficient, in the lexicographic order.
     */
    private static Map<Exponents, Long> monic(Map<Exponents, Long> polynomial, long p) {
        if (polynomial.isEmpty()) {
            return polynomial;
        }
        return times(polynomial, IntegerUtils.modInverse(polynomial.get(lexLeadingExponentsOf(polynomial.keySet())), p), p);
    }

    private static Map<Exponents, Long> constant(int variables) {
        return Map.of(new Exponents(new int[variables]), 1L);
    }

    /**
     * The symmetric representation, from {@code -p / 2} to {@code p / 2}.
     */
    static Map<Exponents, BigInteger> symmetric(Map<Exponents, Long> image, long p) {
        Map<Exponents, BigInteger> result = new HashMap<>();
        image.forEach((e, c) -> result.put(e, BigInteger.valueOf(symmetricRemainder(c, p))));
        return result;
    }

    /**
     * The coefficients that are {@code combined} modulo {@code modulus} and {@code image} modulo {@code p}, in the
     * symmetric representation modulo their product.
     */
    static Map<Exponents, BigInteger> chineseRemainder(Map<Exponents, BigInteger> combined, BigInteger modulus, Map<Exponents, Long> image, long p) {
        BigInteger product = modulus.multiply(BigInteger.valueOf(p));
        // modulus⁻¹ mod p
        long inverse = IntegerUtils.modInverse(modulus.mod(BigInteger.valueOf(p)).longValue(), p);
        Set<Exponents> keys = new HashSet<>(combined.keySet());
        keys.addAll(image.keySet());
        Map<Exponents, BigInteger> result = new HashMap<>();
        for (Exponents e : keys) {
            BigInteger u = combined.getOrDefault(e, BigInteger.ZERO);
            BigInteger value = symmetricRemainder(
                IntegerUtils.chineseRemainder(u, modulus, image.getOrDefault(e, 0L), p, inverse), product);
            if (value.signum() != 0) {
                result.put(e, value);
            }
        }
        return result;
    }

    static MultivariatePolynomial polynomial(int variables, Map<Exponents, BigInteger> coefficients) {
        Map<Exponents, RationalNumber> terms = new HashMap<>();
        coefficients.forEach((e, c) -> terms.put(e, RationalNumber.of(c)));
        return new MultivariatePolynomial(variables, terms);
    }

    private static Map.Entry<Exponents, RationalNumber> lexLeading(MultivariatePolynomial polynomial) {
        Exponents leading = lexLeadingExponentsOf(polynomial.terms().keySet());
        return Map.entry(leading, polynomial.terms().get(leading));
    }

    private static int[] lexLeadingExponents(Map<Exponents, Long> polynomial) {
        return lexLeadingExponentsOf(polynomial.keySet()).exponents();
    }

    private static Exponents lexLeadingExponents(Set<Exponents> exponents) {
        return lexLeadingExponentsOf(exponents);
    }

    private static Exponents lexLeadingExponentsOf(Collection<Exponents> exponents) {
        Exponents result = null;
        for (Exponents e : exponents) {
            if (result == null || Arrays.compare(e.exponents(), result.exponents()) > 0) {
                result = e;
            }
        }
        return result;
    }

    private static boolean isConstant(int[] exponents) {
        for (int e : exponents) {
            if (e != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * The last variable with a positive exponent, or {@code -1}.
     */
    private static int last(Exponents exponents) {
        int[] e = exponents.exponents();
        for (int v = e.length - 1; v >= 0; v--) {
            if (e[v] != 0) {
                return v;
            }
        }
        return -1;
    }
}

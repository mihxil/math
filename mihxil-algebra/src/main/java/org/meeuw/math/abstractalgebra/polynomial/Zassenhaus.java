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
package org.meeuw.math.abstractalgebra.polynomial;

import java.math.BigInteger;
import java.util.*;

import org.meeuw.math.abstractalgebra.integers.*;

/**
 * Factors square-free polynomials in one variable with integer coefficients into irreducible ones, by the algorithm of
 * Zassenhaus: it is factored modulo a small prime (by distinct-degree factorization, and the algorithm of
 * Cantor and Zassenhaus), those factors are lifted (by Hensel's lemma) modulo a power of that prime larger than twice
 * the leading coefficient times the Mignotte bound of the coefficients of its factors, and the products of subsets of
 * them, times the leading coefficient, are tried as factors. {@code xⁿ - 1} and {@code xⁿ + 1} are split into
 * cyclotomic polynomials directly, as modulo a prime they have very many factors.
 * <p>
 * It calculates with arrays of coefficients, lowest first: {@code long}s modulo the prime, and {@link BigInteger}s for
 * the integer coefficients, as that is much faster than with polynomials of elements (our choice).
 *
 * @see Factorization
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials#Factoring_univariate_polynomials_over_the_integers">Wikipedia:
 * Factorization of polynomials, Factoring univariate polynomials over the integers</a>
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials_over_finite_fields">Wikipedia: Factorization
 * of polynomials over finite fields</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cantor%E2%80%93Zassenhaus_algorithm">Wikipedia: Cantor–Zassenhaus
 * algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hensel%27s_lemma">Wikipedia: Hensel's lemma</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cyclotomic_polynomial">Wikipedia: Cyclotomic polynomial</a>
 * @since 1.1
 */
final class Zassenhaus {

    /**
     * How many primes are tried, and of how many good ones (for which the polynomial stays square-free) the one is
     * taken with the fewest factors. Our choice.
     */
    private static final int MAX_PRIMES = 60;
    private static final int GOOD_PRIMES = 5;

    /**
     * The first {@link #MAX_PRIMES} odd primes, {@code 3, 5, 7, ...}, by the sieve of Eratosthenes, once, rather than
     * finding them for every polynomial again.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Sieve_of_Eratosthenes">Wikipedia: Sieve of Eratosthenes</a>
     */
    private static final long[] ODD_PRIMES = oddPrimes(MAX_PRIMES);

    private static long[] oddPrimes(int count) {
        long[] result = new long[count];
        // the 60th odd prime is 283, so this is large enough
        boolean[] composite = new boolean[Math.max(64, count * 16)];
        int found = 0;
        for (int i = 3; found < count; i += 2) {
            if (!composite[i]) {
                result[found++] = i;
                for (int j = i * i; j < composite.length; j += 2 * i) {
                    composite[j] = true;
                }
            }
        }
        return result;
    }

    /**
     * The largest number of products of factors that are tried. Our choice, to keep that cheap: beyond it, what
     * remains is taken as one factor.
     */
    private static final int MAX_COMBINATIONS = 100_000;

    private static final PolynomialRing<IntegerElement> INTEGERS = PolynomialRing.INTEGER_POLYNOMIALS;

    private static final long[] ZERO = new long[0];

    private Zassenhaus() {
    }

    /**
     * The irreducible factors of a square-free, primitive polynomial with a positive leading coefficient: primitive, with
     * positive leading coefficients.
     */
    static List<Polynomial<IntegerElement>> factor(Polynomial<IntegerElement> f) {
        int n = f.degree();
        if (n <= 1) {
            return Collections.singletonList(f);
        }
        BigInteger[] coefficients = new BigInteger[n + 1];
        for (int i = 0; i <= n; i++) {
            coefficients[i] = f.getCoefficient(i).bigIntegerValue();
        }
        List<BigInteger[]> factors = cyclotomicFactors(coefficients).orElseGet(() -> factor(coefficients));
        List<Polynomial<IntegerElement>> result = new ArrayList<>();
        for (BigInteger[] factor : factors) {
            result.add(polynomial(factor));
        }
        return result;
    }

    /**
     * The polynomial divided by the greatest common divisor of its coefficients, with a positive leading coefficient.
     */
    static Polynomial<IntegerElement> primitive(Polynomial<IntegerElement> f) {
        BigInteger content = BigInteger.ZERO;
        for (int i = 0; i <= f.degree(); i++) {
            content = content.gcd(f.getCoefficient(i).bigIntegerValue());
        }
        if (f.getLeadingCoefficient().signum() < 0) {
            content = content.negate();
        }
        BigInteger divisor = content;
        return f.map(Integers.INSTANCE, c -> new IntegerElement(c.bigIntegerValue().divide(divisor)));
    }

    /**
     * Of {@code xⁿ - 1}, the cyclotomic polynomials {@code Φ_d} of the divisors {@code d} of {@code n}, and of
     * {@code xⁿ + 1}, those of the divisors of {@code 2 n} that don't divide {@code n}, which are irreducible.
     */
    private static Optional<List<BigInteger[]>> cyclotomicFactors(BigInteger[] f) {
        int n = f.length - 1;
        if (!f[n].equals(BigInteger.ONE) || f[0].abs().compareTo(BigInteger.ONE) != 0) {
            return Optional.empty();
        }
        for (int i = 1; i < n; i++) {
            if (f[i].signum() != 0) {
                return Optional.empty();
            }
        }
        boolean minus = f[0].signum() < 0;
        int m = minus ? n : 2 * n;
        Map<Integer, BigInteger[]> cyclotomic = new HashMap<>();
        List<BigInteger[]> result = new ArrayList<>();
        for (int d = 1; d <= m; d++) {
            if (m % d == 0 && (minus || n % d != 0)) {
                result.add(cyclotomic(d, cyclotomic));
            }
        }
        return Optional.of(result);
    }

    /**
     * The cyclotomic polynomial {@code Φ_d}: {@code x^d - 1} divided by {@code Φ_e} of the divisors {@code e < d} of
     * {@code d}.
     */
    private static BigInteger[] cyclotomic(int d, Map<Integer, BigInteger[]> cache) {
        BigInteger[] cached = cache.get(d);
        if (cached != null) {
            return cached;
        }
        BigInteger[] result = new BigInteger[d + 1];
        Arrays.fill(result, BigInteger.ZERO);
        result[0] = BigInteger.ONE.negate();
        result[d] = BigInteger.ONE;
        for (int e = 1; e < d; e++) {
            if (d % e == 0) {
                result = divideExactly(result, cyclotomic(e, cache)).orElseThrow();
            }
        }
        cache.put(d, result);
        return result;
    }

    private static List<BigInteger[]> factor(BigInteger[] f) {
        int n = f.length - 1;
        BigInteger lc = f[n];
        long bestPrime = 0;
        List<long[]> best = null;
        int good = 0;
        for (int tried = 0; tried < MAX_PRIMES && good < GOOD_PRIMES; tried++) {
            long p = ODD_PRIMES[tried];
            if (lc.mod(BigInteger.valueOf(p)).signum() == 0) {
                continue;
            }
            long[] fp = monic(reduce(f, p), p);
            if (gcd(fp, derivative(fp, p), p).length > 1) {
                continue;
            }
            good++;
            List<long[]> factors = factorModP(fp, p);
            if (best == null || factors.size() < best.size()) {
                best = factors;
                bestPrime = p;
            }
        }
        if (best == null || best.size() == 1) {
            return Collections.singletonList(f);
        }
        // the Mignotte bound: no coefficient of a factor is larger than 2^n times the euclidean norm, and the products
        // are of the leading coefficient times the factors
        BigInteger squares = BigInteger.ZERO;
        for (BigInteger c : f) {
            squares = squares.add(c.multiply(c));
        }
        BigInteger bound = BigInteger.TWO.pow(n).multiply(squares.sqrt().add(BigInteger.ONE)).multiply(lc).shiftLeft(1);
        BigInteger p = BigInteger.valueOf(bestPrime);
        BigInteger modulus = p;
        int k = 1;
        while (modulus.compareTo(bound) <= 0) {
            modulus = modulus.multiply(p);
            k++;
        }
        // monic modulo p^k
        BigInteger[] monic = times(f, lc.modInverse(modulus), modulus);
        List<BigInteger[]> lifted = lift(monic, best, bestPrime, k, modulus);
        return recombine(f, lifted, modulus);
    }

    /**
     * The factors of a monic, square-free polynomial modulo an odd prime, monic, by distinct-degree factorization, and
     * equal-degree factorization of its parts.
     */
    private static List<long[]> factorModP(long[] f, long p) {
        List<long[]> result = new ArrayList<>();
        long[] rest = f;
        long[] x = {0, 1};
        long[] h = x;
        BigInteger bigP = BigInteger.valueOf(p);
        Random random = new Random(f.length * 31L + p);
        for (int d = 1; 2 * d <= rest.length - 1; d++) {
            // h = x^(p^d) mod rest
            h = powMod(h, bigP, rest, p);
            long[] g = gcd(rest, minus(h, x, p), p);
            if (g.length > 1) {
                equalDegree(g, d, p, random, result);
                rest = divide(rest, g, p)[0];
                h = divide(h, rest, p)[1];
            }
        }
        if (rest.length > 1) {
            result.add(monic(rest, p));
        }
        return result;
    }

    /**
     * Splits a monic polynomial, that is a product of irreducible ones of degree {@code d}, into those (modulo an odd
     * prime {@code p}).
     */
    private static void equalDegree(long[] f, int d, long p, Random random, List<long[]> result) {
        int degree = f.length - 1;
        if (degree == d) {
            result.add(f);
            return;
        }
        BigInteger exponent = BigInteger.valueOf(p).pow(d).subtract(BigInteger.ONE).shiftRight(1);
        while (true) {
            long[] a = new long[degree];
            for (int i = 0; i < degree; i++) {
                a[i] = Math.floorMod(random.nextLong(), p);
            }
            a = trim(a);
            if (a.length < 2) {
                continue;
            }
            long[] g = gcd(f, minus(powMod(a, exponent, f, p), new long[]{1}, p), p);
            if (g.length > 1 && g.length < f.length) {
                equalDegree(g, d, p, random, result);
                equalDegree(monic(divide(f, g, p)[0], p), d, p, random, result);
                return;
            }
        }
    }

    /**
     * The factors modulo {@code p} of the polynomial {@code f}, that is monic modulo {@code p^k}, lifted to factors
     * modulo {@code p^k}, monic, with coefficients from {@code 0}.
     */
    private static List<BigInteger[]> lift(BigInteger[] f, List<long[]> factors, long p, int k, BigInteger modulus) {
        if (factors.size() == 1) {
            return Collections.singletonList(f);
        }
        List<long[]> a = factors.subList(0, factors.size() / 2);
        List<long[]> b = factors.subList(factors.size() / 2, factors.size());
        long[] g = new long[]{1};
        for (long[] factor : a) {
            g = times(g, factor, p);
        }
        long[] h = new long[]{1};
        for (long[] factor : b) {
            h = times(h, factor, p);
        }
        BigInteger[][] pair = liftPair(f, g, h, p, k);
        List<BigInteger[]> result = new ArrayList<>(lift(pair[0], a, p, k, modulus));
        result.addAll(lift(pair[1], b, p, k, modulus));
        return result;
    }

    /**
     * Lifts {@code f ≡ g h (mod p)}, with {@code g} and {@code h} monic and coprime, to {@code f ≡ G H (mod p^k)}, one
     * power of {@code p} at a time.
     */
    private static BigInteger[][] liftPair(BigInteger[] f, long[] g, long[] h, long p, int k) {
        // s g + t h = 1
        long[] t = extendedGcdT(g, h, p);
        BigInteger bigP = BigInteger.valueOf(p);
        BigInteger[] bigG = integers(g);
        BigInteger[] bigH = integers(h);
        BigInteger modulus = bigP;
        for (int j = 1; j < k; j++) {
            BigInteger[] product = times(bigG, bigH);
            long[] e = new long[f.length];
            for (int i = 0; i < f.length; i++) {
                BigInteger c = i < product.length ? f[i].subtract(product[i]) : f[i];
                e[i] = c.divide(modulus).mod(bigP).longValue();
            }
            e = trim(e);
            // a h + b g ≡ e (mod p), with deg a < deg g and deg b < deg h, so that (G + m a) (H + m b) ≡ f (mod m p)
            long[] a = divide(times(e, t, p), g, p)[1];
            long[] b = divide(minus(e, times(a, h, p), p), g, p)[0];
            bigG = plus(bigG, a, modulus);
            bigH = plus(bigH, b, modulus);
            modulus = modulus.multiply(bigP);
        }
        return new BigInteger[][]{bigG, bigH};
    }

    /**
     * The products of the leading coefficient and subsets of the lifted factors (fewest first), of which the primitive
     * parts divide {@code f}, and what remains.
     */
    private static List<BigInteger[]> recombine(BigInteger[] f, List<BigInteger[]> lifted, BigInteger modulus) {
        List<BigInteger[]> result = new ArrayList<>();
        List<BigInteger[]> remaining = new ArrayList<>(lifted);
        BigInteger[] rest = f;
        BigInteger half = modulus.shiftRight(1);
        int combinations = 0;
        int size = 1;
        search:
        while (2 * size <= remaining.size()) {
            int[] indices = new int[size];
            for (int i = 0; i < size; i++) {
                indices[i] = i;
            }
            while (true) {
                if (++combinations > MAX_COMBINATIONS) {
                    break search;
                }
                BigInteger lc = rest[rest.length - 1];
                // the constant coefficient first, which is cheaper
                BigInteger constant = lc;
                for (int i : indices) {
                    constant = constant.multiply(remaining.get(i)[0]).mod(modulus);
                }
                constant = symmetric(constant, modulus, half);
                Optional<BigInteger[]> quotient = Optional.empty();
                BigInteger[] product = null;
                // the product is lc / lc(g) times a factor g, which divides lc times rest
                if (constant.signum() != 0 && lc.multiply(rest[0]).remainder(constant).signum() == 0) {
                    product = new BigInteger[]{lc};
                    for (int i : indices) {
                        product = times(product, remaining.get(i), modulus);
                    }
                    for (int i = 0; i < product.length; i++) {
                        product[i] = symmetric(product[i], modulus, half);
                    }
                    product = primitive(product);
                    quotient = divideExactly(rest, product);
                }
                if (quotient.isPresent()) {
                    result.add(product);
                    rest = quotient.get();
                    for (int i = size - 1; i >= 0; i--) {
                        remaining.remove(indices[i]);
                    }
                    continue search;
                }
                // the next combination
                int i = size - 1;
                while (i >= 0 && indices[i] == remaining.size() - size + i) {
                    i--;
                }
                if (i < 0) {
                    break;
                }
                indices[i]++;
                for (int j = i + 1; j < size; j++) {
                    indices[j] = indices[j - 1] + 1;
                }
            }
            size++;
        }
        if (rest.length > 1) {
            result.add(primitive(rest));
        }
        return result;
    }

    private static BigInteger symmetric(BigInteger c, BigInteger modulus, BigInteger half) {
        return c.compareTo(half) > 0 ? c.subtract(modulus) : c;
    }

    // integer polynomials

    private static Polynomial<IntegerElement> polynomial(BigInteger[] coefficients) {
        IntegerElement[] elements = new IntegerElement[coefficients.length];
        for (int i = 0; i < elements.length; i++) {
            elements[i] = new IntegerElement(coefficients[i]);
        }
        return INTEGERS.newElement(elements);
    }

    private static BigInteger[] primitive(BigInteger[] f) {
        BigInteger content = BigInteger.ZERO;
        for (BigInteger c : f) {
            content = content.gcd(c);
        }
        if (f[f.length - 1].signum() < 0) {
            content = content.negate();
        }
        if (content.equals(BigInteger.ONE)) {
            return f;
        }
        BigInteger[] result = new BigInteger[f.length];
        for (int i = 0; i < f.length; i++) {
            result[i] = f[i].divide(content);
        }
        return result;
    }

    private static BigInteger[] times(BigInteger[] a, BigInteger[] b) {
        BigInteger[] result = new BigInteger[a.length + b.length - 1];
        Arrays.fill(result, BigInteger.ZERO);
        for (int i = 0; i < a.length; i++) {
            if (a[i].signum() != 0) {
                for (int j = 0; j < b.length; j++) {
                    result[i + j] = result[i + j].add(a[i].multiply(b[j]));
                }
            }
        }
        return result;
    }

    private static BigInteger[] times(BigInteger[] a, BigInteger[] b, BigInteger modulus) {
        BigInteger[] result = times(a, b);
        for (int i = 0; i < result.length; i++) {
            result[i] = result[i].mod(modulus);
        }
        return result;
    }

    private static BigInteger[] times(BigInteger[] a, BigInteger factor, BigInteger modulus) {
        BigInteger[] result = new BigInteger[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i].multiply(factor).mod(modulus);
        }
        return result;
    }

    /**
     * {@code a + m b}, of {@code b} modulo {@code p}.
     */
    private static BigInteger[] plus(BigInteger[] a, long[] b, BigInteger m) {
        BigInteger[] result = a.clone();
        for (int i = 0; i < b.length; i++) {
            if (b[i] != 0) {
                result[i] = result[i].add(m.multiply(BigInteger.valueOf(b[i])));
            }
        }
        return result;
    }

    private static BigInteger[] integers(long[] a) {
        BigInteger[] result = new BigInteger[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = BigInteger.valueOf(a[i]);
        }
        return result;
    }

    /**
     * {@code a} divided by {@code b}, if that leaves no remainder: every leading coefficient on the way must be
     * divisible by that of {@code b}.
     */
    private static Optional<BigInteger[]> divideExactly(BigInteger[] a, BigInteger[] b) {
        int m = a.length - 1;
        int n = b.length - 1;
        if (n > m) {
            return Optional.empty();
        }
        BigInteger[] rest = a.clone();
        BigInteger[] quotient = new BigInteger[m - n + 1];
        BigInteger lc = b[n];
        for (int i = m - n; i >= 0; i--) {
            BigInteger[] division = rest[i + n].divideAndRemainder(lc);
            if (division[1].signum() != 0) {
                return Optional.empty();
            }
            BigInteger q = division[0];
            quotient[i] = q;
            if (q.signum() != 0) {
                for (int j = 0; j <= n; j++) {
                    rest[i + j] = rest[i + j].subtract(q.multiply(b[j]));
                }
            }
        }
        for (int i = 0; i < n; i++) {
            if (rest[i].signum() != 0) {
                return Optional.empty();
            }
        }
        return Optional.of(quotient);
    }

    // polynomials modulo p, of which the coefficients are from 0 to p - 1, without zeros at the end (so that of 0 is
    // empty)

    private static long[] reduce(BigInteger[] f, long p) {
        BigInteger bigP = BigInteger.valueOf(p);
        long[] result = new long[f.length];
        for (int i = 0; i < f.length; i++) {
            result[i] = f[i].mod(bigP).longValue();
        }
        return trim(result);
    }

    private static long[] trim(long[] a) {
        int length = a.length;
        while (length > 0 && a[length - 1] == 0) {
            length--;
        }
        return length == a.length ? a : Arrays.copyOf(a, length);
    }

    private static long[] minus(long[] a, long[] b, long p) {
        long[] result = Arrays.copyOf(a, Math.max(a.length, b.length));
        for (int i = 0; i < b.length; i++) {
            result[i] = Math.floorMod(result[i] - b[i], p);
        }
        return trim(result);
    }

    private static long[] times(long[] a, long[] b, long p) {
        if (a.length == 0 || b.length == 0) {
            return ZERO;
        }
        long[] result = new long[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) {
            long c = a[i];
            if (c != 0) {
                for (int j = 0; j < b.length; j++) {
                    result[i + j] = (result[i + j] + c * b[j]) % p;
                }
            }
        }
        return trim(result);
    }

    private static long[] derivative(long[] a, long p) {
        if (a.length <= 1) {
            return ZERO;
        }
        long[] result = new long[a.length - 1];
        for (int i = 1; i < a.length; i++) {
            result[i - 1] = a[i] * (i % p) % p;
        }
        return trim(result);
    }

    private static long inverse(long a, long p) {
        return BigInteger.valueOf(a).modInverse(BigInteger.valueOf(p)).longValue();
    }

    private static long[] monic(long[] a, long p) {
        long inverse = inverse(a[a.length - 1], p);
        if (inverse == 1) {
            return a;
        }
        long[] result = new long[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] * inverse % p;
        }
        return result;
    }

    /**
     * The quotient and the remainder of {@code a} divided by {@code b}, which is not {@code 0}.
     */
    private static long[][] divide(long[] a, long[] b, long p) {
        int n = b.length - 1;
        if (a.length - 1 < n) {
            return new long[][]{ZERO, a};
        }
        long[] rest = a.clone();
        long[] quotient = new long[a.length - n];
        long inverse = inverse(b[n], p);
        for (int i = a.length - 1 - n; i >= 0; i--) {
            long q = rest[i + n] * inverse % p;
            quotient[i] = q;
            if (q != 0) {
                for (int j = 0; j <= n; j++) {
                    rest[i + j] = Math.floorMod(rest[i + j] - q * b[j], p);
                }
            }
        }
        return new long[][]{trim(quotient), trim(Arrays.copyOf(rest, n))};
    }

    /**
     * The greatest common divisor, monic (or {@code 0}).
     */
    private static long[] gcd(long[] a, long[] b, long p) {
        while (b.length > 0) {
            long[] r = divide(a, b, p)[1];
            a = b;
            b = r;
        }
        return a.length == 0 ? a : monic(a, p);
    }

    /**
     * The {@code t} of {@code s g + t h = 1}, of coprime {@code g} and {@code h}, by the extended Euclidean algorithm.
     */
    private static long[] extendedGcdT(long[] g, long[] h, long p) {
        long[] r0 = g;
        long[] r1 = h;
        long[] t0 = ZERO;
        long[] t1 = {1};
        while (r1.length > 0) {
            long[][] division = divide(r0, r1, p);
            long[] t2 = minus(t0, times(division[0], t1, p), p);
            r0 = r1;
            r1 = division[1];
            t0 = t1;
            t1 = t2;
        }
        // r0 is a constant, not 0
        long inverse = inverse(r0[0], p);
        return times(t0, new long[]{inverse}, p);
    }

    /**
     * {@code a^e} modulo {@code m}, by repeated squaring.
     */
    private static long[] powMod(long[] a, BigInteger e, long[] m, long p) {
        long[] result = {1};
        long[] base = divide(a, m, p)[1];
        for (int i = e.bitLength() - 1; i >= 0; i--) {
            result = divide(times(result, result, p), m, p)[1];
            if (e.testBit(i)) {
                result = divide(times(result, base, p), m, p)[1];
            }
        }
        return result;
    }
}

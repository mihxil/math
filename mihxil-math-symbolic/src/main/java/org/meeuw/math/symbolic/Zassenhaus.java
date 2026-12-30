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
 * Factors square-free polynomials in one variable with integer coefficients into irreducible ones, by the algorithm of
 * Zassenhaus: it is factored modulo a small prime (by distinct-degree factorization, and the algorithm of
 * Cantor and Zassenhaus), those factors are lifted (by Hensel's lemma) modulo a power of that prime larger than twice
 * the Mignotte bound of the coefficients of its factors, and the products of subsets of them are tried as factors.
 * <p>
 * Polynomials are arrays of their coefficients, that of {@code x⁰} first.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials#Factoring_univariate_polynomials_over_the_integers">Wikipedia:
 * Factorization of polynomials, Factoring univariate polynomials over the integers</a>
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials_over_finite_fields">Wikipedia: Factorization
 * of polynomials over finite fields</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cantor%E2%80%93Zassenhaus_algorithm">Wikipedia: Cantor–Zassenhaus
 * algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hensel%27s_lemma">Wikipedia: Hensel's lemma</a>
 */
final class Zassenhaus {

    /**
     * How many primes are tried, and of how many good ones (for which the polynomial stays square-free) the one is
     * taken with the fewest factors. Our choice.
     */
    private static final int MAX_PRIMES = 60;
    private static final int GOOD_PRIMES = 5;

    /**
     * The largest number of products of factors that are tried. Our choice, to keep that cheap: beyond it, what
     * remains is taken as one factor.
     */
    private static final int MAX_COMBINATIONS = 100_000;

    private Zassenhaus() {
    }

    /**
     * The irreducible factors of a square-free, primitive polynomial with a positive leading coefficient, primitive, with
     * positive leading coefficients.
     */
    static List<BigInteger[]> factor(BigInteger[] f) {
        int n = f.length - 1;
        if (n <= 1) {
            return Collections.singletonList(f);
        }
        BigInteger lc = f[n];
        // monic: lc^(n - 1) f(x / lc)
        BigInteger[] monic = new BigInteger[n + 1];
        for (int i = 0; i < n; i++) {
            monic[i] = f[i].multiply(lc.pow(n - 1 - i));
        }
        monic[n] = BigInteger.ONE;
        List<BigInteger[]> result = new ArrayList<>();
        for (BigInteger[] factor : factorMonic(monic)) {
            // back: h(lc x), primitive
            BigInteger[] back = new BigInteger[factor.length];
            BigInteger content = BigInteger.ZERO;
            for (int i = 0; i < factor.length; i++) {
                back[i] = factor[i].multiply(lc.pow(i));
                content = content.gcd(back[i]);
            }
            if (back[back.length - 1].signum() < 0) {
                content = content.negate();
            }
            for (int i = 0; i < back.length; i++) {
                back[i] = back[i].divide(content);
            }
            result.add(back);
        }
        return result;
    }

    private static List<BigInteger[]> factorMonic(BigInteger[] f) {
        int n = f.length - 1;
        long bestPrime = 0;
        List<long[]> best = null;
        int good = 0;
        BigInteger prime = BigInteger.TWO;
        for (int tried = 0; tried < MAX_PRIMES && good < GOOD_PRIMES; tried++) {
            prime = prime.nextProbablePrime();
            long p = prime.longValueExact();
            long[] fp = mod(f, p);
            if (degree(gcd(fp, derivative(fp, p), p)) > 0) {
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
        // the Mignotte bound: no coefficient of a factor is larger than 2^n times the euclidean norm
        BigInteger squares = BigInteger.ZERO;
        for (BigInteger c : f) {
            squares = squares.add(c.multiply(c));
        }
        BigInteger bound = BigInteger.TWO.pow(n).multiply(squares.sqrt().add(BigInteger.ONE)).shiftLeft(1);
        BigInteger p = BigInteger.valueOf(bestPrime);
        BigInteger modulus = p;
        int k = 1;
        while (modulus.compareTo(bound) <= 0) {
            modulus = modulus.multiply(p);
            k++;
        }
        List<BigInteger[]> lifted = lift(f, best, bestPrime, k);
        return recombine(f, lifted, modulus);
    }

    /**
     * The factors of a monic, square-free polynomial modulo {@code p}, monic.
     */
    static List<long[]> factorModP(long[] f, long p) {
        List<long[]> result = new ArrayList<>();
        long[] rest = f;
        long[] x = {0, 1};
        long[] h = x;
        Random random = new Random(degree(f) * 31L + p);
        for (int d = 1; 2 * d <= degree(rest); d++) {
            // h = x^(p^d) mod rest
            h = powMod(h, BigInteger.valueOf(p), rest, p);
            long[] g = gcd(rest, subtract(h, x, p), p);
            if (degree(g) > 0) {
                equalDegree(g, d, p, random, result);
                rest = divide(rest, g, p)[0];
                h = divide(h, rest, p)[1];
            }
        }
        if (degree(rest) > 0) {
            result.add(rest);
        }
        return result;
    }

    /**
     * Splits a monic polynomial, that is a product of irreducible ones of degree {@code d}, into those (modulo an odd
     * prime {@code p}).
     */
    private static void equalDegree(long[] f, int d, long p, Random random, List<long[]> result) {
        if (degree(f) == d) {
            result.add(f);
            return;
        }
        BigInteger exponent = BigInteger.valueOf(p).pow(d).subtract(BigInteger.ONE).shiftRight(1);
        while (true) {
            long[] a = new long[degree(f)];
            for (int i = 0; i < a.length; i++) {
                a[i] = Math.floorMod(random.nextLong(), p);
            }
            a = trim(a);
            if (degree(a) < 1) {
                continue;
            }
            long[] b = subtract(powMod(a, exponent, f, p), new long[]{1}, p);
            long[] g = gcd(f, b, p);
            if (degree(g) > 0 && degree(g) < degree(f)) {
                equalDegree(g, d, p, random, result);
                equalDegree(divide(f, g, p)[0], d, p, random, result);
                return;
            }
        }
    }

    /**
     * The factors modulo {@code p}, lifted to factors modulo {@code p^k}, monic, with coefficients from {@code 0}.
     */
    private static List<BigInteger[]> lift(BigInteger[] f, List<long[]> factors, long p, int k) {
        if (factors.size() == 1) {
            BigInteger modulus = BigInteger.valueOf(p).pow(k);
            BigInteger[] result = new BigInteger[f.length];
            for (int i = 0; i < f.length; i++) {
                result[i] = f[i].mod(modulus);
            }
            return Collections.singletonList(result);
        }
        List<long[]> a = factors.subList(0, factors.size() / 2);
        List<long[]> b = factors.subList(factors.size() / 2, factors.size());
        long[] g = new long[]{1};
        for (long[] factor : a) {
            g = multiply(g, factor, p);
        }
        long[] h = new long[]{1};
        for (long[] factor : b) {
            h = multiply(h, factor, p);
        }
        BigInteger[][] pair = liftPair(f, g, h, p, k);
        List<BigInteger[]> result = new ArrayList<>(lift(pair[0], a, p, k));
        result.addAll(lift(pair[1], b, p, k));
        return result;
    }

    /**
     * Lifts {@code f ≡ g h (mod p)}, with {@code g} and {@code h} monic and coprime, to {@code f ≡ G H (mod p^k)}, one
     * power of {@code p} at a time.
     */
    private static BigInteger[][] liftPair(BigInteger[] f, long[] g, long[] h, long p, int k) {
        long[][] bezout = extendedGcd(g, h, p);
        long[] t = bezout[2];
        BigInteger bp = BigInteger.valueOf(p);
        BigInteger[] bigG = big(g);
        BigInteger[] bigH = big(h);
        BigInteger modulus = bp;
        for (int j = 1; j < k; j++) {
            BigInteger[] difference = subtract(f, multiply(bigG, bigH));
            BigInteger[] e = new BigInteger[difference.length];
            for (int i = 0; i < e.length; i++) {
                e[i] = difference[i].divide(modulus);
            }
            long[] ep = mod(e, p);
            // a h + b g ≡ e (mod p), with deg a < deg g and deg b < deg h, so that (G + m a) (H + m b) ≡ f (mod m p)
            long[] a = divide(multiply(ep, t, p), g, p)[1];
            long[] b = divide(subtract(ep, multiply(a, h, p), p), g, p)[0];
            bigG = add(bigG, scale(big(a), modulus));
            bigH = add(bigH, scale(big(b), modulus));
            modulus = modulus.multiply(bp);
        }
        return new BigInteger[][]{bigG, bigH};
    }

    /**
     * The products of subsets of the lifted factors (fewest first) that divide {@code f}, and what remains.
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
                BigInteger[] product = {BigInteger.ONE};
                for (int i : indices) {
                    product = multiply(product, remaining.get(i));
                    for (int j = 0; j < product.length; j++) {
                        product[j] = product[j].mod(modulus);
                    }
                }
                for (int j = 0; j < product.length; j++) {
                    if (product[j].compareTo(half) > 0) {
                        product[j] = product[j].subtract(modulus);
                    }
                }
                Optional<BigInteger[]> quotient = divideExactly(rest, product);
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
            result.add(rest);
        }
        return result;
    }

    /**
     * {@code a} divided by the monic {@code b}, if that leaves no remainder.
     */
    private static Optional<BigInteger[]> divideExactly(BigInteger[] a, BigInteger[] b) {
        int n = a.length - 1;
        int m = b.length - 1;
        if (m > n || (b[0].signum() != 0 && a[0].signum() != 0 && a[0].mod(b[0].abs()).signum() != 0)) {
            return Optional.empty();
        }
        BigInteger[] remainder = a.clone();
        BigInteger[] quotient = new BigInteger[n - m + 1];
        for (int i = n; i >= m; i--) {
            BigInteger c = remainder[i];
            quotient[i - m] = c;
            if (c.signum() != 0) {
                for (int j = 0; j <= m; j++) {
                    remainder[i - m + j] = remainder[i - m + j].subtract(c.multiply(b[j]));
                }
            }
        }
        for (int i = 0; i < m; i++) {
            if (remainder[i].signum() != 0) {
                return Optional.empty();
            }
        }
        return Optional.of(quotient);
    }

    // polynomials with integer coefficients

    private static BigInteger[] big(long[] a) {
        BigInteger[] result = new BigInteger[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = BigInteger.valueOf(a[i]);
        }
        return result;
    }

    private static BigInteger[] trim(BigInteger[] a) {
        int n = a.length;
        while (n > 0 && a[n - 1].signum() == 0) {
            n--;
        }
        return n == a.length ? a : Arrays.copyOf(a, n);
    }

    private static BigInteger[] add(BigInteger[] a, BigInteger[] b) {
        BigInteger[] result = new BigInteger[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = (i < a.length ? a[i] : BigInteger.ZERO).add(i < b.length ? b[i] : BigInteger.ZERO);
        }
        return trim(result);
    }

    private static BigInteger[] subtract(BigInteger[] a, BigInteger[] b) {
        BigInteger[] result = new BigInteger[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = (i < a.length ? a[i] : BigInteger.ZERO).subtract(i < b.length ? b[i] : BigInteger.ZERO);
        }
        return result;
    }

    private static BigInteger[] multiply(BigInteger[] a, BigInteger[] b) {
        if (a.length == 0 || b.length == 0) {
            return new BigInteger[0];
        }
        BigInteger[] result = new BigInteger[a.length + b.length - 1];
        Arrays.fill(result, BigInteger.ZERO);
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < b.length; j++) {
                result[i + j] = result[i + j].add(a[i].multiply(b[j]));
            }
        }
        return result;
    }

    private static BigInteger[] scale(BigInteger[] a, BigInteger factor) {
        BigInteger[] result = new BigInteger[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i].multiply(factor);
        }
        return result;
    }

    // polynomials modulo p, with coefficients from 0 to p, and no trailing zeros

    private static long[] mod(BigInteger[] a, long p) {
        BigInteger bp = BigInteger.valueOf(p);
        long[] result = new long[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i].mod(bp).longValue();
        }
        return trim(result);
    }

    private static int degree(long[] a) {
        return a.length - 1;
    }

    private static long[] trim(long[] a) {
        int n = a.length;
        while (n > 0 && a[n - 1] == 0) {
            n--;
        }
        return n == a.length ? a : Arrays.copyOf(a, n);
    }

    private static long[] subtract(long[] a, long[] b, long p) {
        long[] result = new long[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = Math.floorMod((i < a.length ? a[i] : 0) - (i < b.length ? b[i] : 0), p);
        }
        return trim(result);
    }

    private static long[] multiply(long[] a, long[] b, long p) {
        if (a.length == 0 || b.length == 0) {
            return new long[0];
        }
        long[] result = new long[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) {
            if (a[i] == 0) {
                continue;
            }
            for (int j = 0; j < b.length; j++) {
                result[i + j] = (result[i + j] + a[i] * b[j]) % p;
            }
        }
        return trim(result);
    }

    private static long inverse(long a, long p) {
        return BigInteger.valueOf(a).modInverse(BigInteger.valueOf(p)).longValue();
    }

    /**
     * The quotient and the remainder.
     */
    private static long[][] divide(long[] a, long[] b, long p) {
        int m = degree(b);
        if (degree(a) < m) {
            return new long[][]{new long[0], a};
        }
        long inverse = inverse(b[m], p);
        long[] remainder = a.clone();
        long[] quotient = new long[degree(a) - m + 1];
        for (int i = degree(a); i >= m; i--) {
            long c = remainder[i] * inverse % p;
            quotient[i - m] = c;
            if (c != 0) {
                for (int j = 0; j <= m; j++) {
                    remainder[i - m + j] = Math.floorMod(remainder[i - m + j] - c * b[j], p);
                }
            }
        }
        return new long[][]{trim(quotient), trim(Arrays.copyOf(remainder, m))};
    }

    private static long[] monic(long[] a, long p) {
        if (a.length == 0) {
            return a;
        }
        long inverse = inverse(a[degree(a)], p);
        long[] result = new long[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] * inverse % p;
        }
        return result;
    }

    private static long[] gcd(long[] a, long[] b, long p) {
        while (b.length > 0) {
            long[] remainder = divide(a, b, p)[1];
            a = b;
            b = remainder;
        }
        return monic(a, p);
    }

    /**
     * The monic greatest common divisor {@code g} of {@code a} and {@code b}, and {@code s} and {@code t} with
     * {@code s a + t b = g}.
     */
    private static long[][] extendedGcd(long[] a, long[] b, long p) {
        long[] r0 = a, r1 = b;
        long[] s0 = {1}, s1 = {};
        long[] t0 = {}, t1 = {1};
        while (r1.length > 0) {
            long[][] division = divide(r0, r1, p);
            long[] q = division[0];
            long[] r = division[1];
            long[] s = subtract(s0, multiply(q, s1, p), p);
            long[] t = subtract(t0, multiply(q, t1, p), p);
            r0 = r1;
            r1 = r;
            s0 = s1;
            s1 = s;
            t0 = t1;
            t1 = t;
        }
        long inverse = inverse(r0[degree(r0)], p);
        long[] factor = {inverse};
        return new long[][]{multiply(r0, factor, p), multiply(s0, factor, p), multiply(t0, factor, p)};
    }

    private static long[] derivative(long[] a, long p) {
        if (a.length <= 1) {
            return new long[0];
        }
        long[] result = new long[a.length - 1];
        for (int i = 1; i < a.length; i++) {
            result[i - 1] = a[i] * i % p;
        }
        return trim(result);
    }

    /**
     * {@code a^exponent} modulo {@code m} (and {@code p}).
     */
    private static long[] powMod(long[] a, BigInteger exponent, long[] m, long p) {
        long[] result = {1};
        long[] base = divide(a, m, p)[1];
        for (int i = 0; i < exponent.bitLength(); i++) {
            if (exponent.testBit(i)) {
                result = divide(multiply(result, base, p), m, p)[1];
            }
            base = divide(multiply(base, base, p), m, p)[1];
        }
        return divide(result, m, p)[1];
    }
}

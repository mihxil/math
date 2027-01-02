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
package org.meeuw.math.abstractalgebra.polynomial;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Optional;

import org.meeuw.math.IntegerUtils;

/**
 * Polynomials in one variable modulo a prime {@code p}, as the arrays of their coefficients, of {@code x⁰} first, from
 * {@code 0} to {@code p - 1}, without zeros at the end, so that the zero polynomial is the empty array. For the modular
 * algorithms, like those of the greatest common divisor, the resultant, and factorization, which calculate with
 * polynomials modulo many primes. Products of coefficients must fit in a {@code long}, so {@code p} must be smaller
 * than {@code 2³¹}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Polynomial_ring#Polynomials_over_a_field">Wikipedia: Polynomial ring,
 * Polynomials over a field</a>
 * @since 1.1
 */
public final class ModularPolynomials {

    private static final long[] ZERO = new long[0];

    private ModularPolynomials() {
        // no instances
    }

    /**
     * @return the degree, and {@code -1} of the zero polynomial
     */
    public static int degree(long[] a) {
        return a.length - 1;
    }

    /**
     * @return the polynomial without the zeros at the end
     */
    public static long[] trimmed(long[] a) {
        int n = a.length;
        while (n > 0 && a[n - 1] == 0) {
            n--;
        }
        return n == a.length ? a : Arrays.copyOf(a, n);
    }

    /**
     * @return the polynomial with integer coefficients modulo {@code p}
     */
    public static long[] reduced(BigInteger[] coefficients, long p) {
        BigInteger prime = BigInteger.valueOf(p);
        long[] result = new long[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = coefficients[i].mod(prime).longValue();
        }
        return trimmed(result);
    }

    /**
     * @return its value at {@code x}, by the scheme of Horner
     */
    public static long value(long[] a, long x, long p) {
        long result = 0;
        long at = Math.floorMod(x, p);
        for (int i = a.length - 1; i >= 0; i--) {
            result = (result * at + a[i]) % p;
        }
        return result;
    }

    public static long[] plus(long[] a, long[] b, long p) {
        long[] result = new long[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = ((i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0)) % p;
        }
        return trimmed(result);
    }

    public static long[] minus(long[] a, long[] b, long p) {
        long[] result = new long[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = Math.floorMod((i < a.length ? a[i] : 0) - (i < b.length ? b[i] : 0), p);
        }
        return trimmed(result);
    }

    /**
     * @return the polynomial times a number
     */
    public static long[] times(long[] a, long factor, long p) {
        long f = Math.floorMod(factor, p);
        if (f == 0) {
            return ZERO;
        }
        long[] result = new long[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] * f % p;
        }
        return trimmed(result);
    }

    public static long[] times(long[] a, long[] b, long p) {
        if (a.length == 0 || b.length == 0) {
            return ZERO;
        }
        long[] result = new long[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) {
            long c = a[i];
            if (c == 0) {
                continue;
            }
            for (int j = 0; j < b.length; j++) {
                result[i + j] = (result[i + j] + c * b[j]) % p;
            }
        }
        return trimmed(result);
    }

    public static long[] derivative(long[] a, long p) {
        if (a.length <= 1) {
            return ZERO;
        }
        long[] result = new long[a.length - 1];
        for (int i = 1; i < a.length; i++) {
            result[i - 1] = a[i] * (i % p) % p;
        }
        return trimmed(result);
    }

    /**
     * @return the polynomial divided by its leading coefficient, which is then {@code 1}; of {@code 0} itself
     */
    public static long[] monic(long[] a, long p) {
        if (a.length == 0) {
            return a;
        }
        long inverse = IntegerUtils.modInverse(a[a.length - 1], p);
        return inverse == 1 ? a : times(a, inverse, p);
    }

    /**
     * The quotient and the remainder of {@code a} divided by {@code b}, by long division.
     *
     * @param b a polynomial that is not {@code 0}
     * @return {@code {quotient, remainder}}
     * @throws ArithmeticException if {@code b} is {@code 0}
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_long_division">Wikipedia: Polynomial long division</a>
     */
    public static long[][] divide(long[] a, long[] b, long p) {
        long[] divisor = trimmed(b);
        int n = degree(divisor);
        if (n < 0) {
            throw new ArithmeticException("Division by zero");
        }
        long[] rest = trimmed(a).clone();
        if (rest.length <= n) {
            return new long[][]{ZERO, rest};
        }
        long[] quotient = new long[rest.length - n];
        long inverse = IntegerUtils.modInverse(divisor[n], p);
        for (int i = rest.length - 1; i >= n; i--) {
            long c = rest[i] * inverse % p;
            if (c == 0) {
                continue;
            }
            quotient[i - n] = c;
            // c and the coefficients are below p < 2³¹, so this fits in a long, and needs only one remainder
            for (int j = 0; j <= n; j++) {
                rest[i - n + j] = Math.floorMod(rest[i - n + j] - c * divisor[j], p);
            }
        }
        return new long[][]{trimmed(quotient), trimmed(Arrays.copyOf(rest, n))};
    }

    public static long[] quotient(long[] a, long[] b, long p) {
        return divide(a, b, p)[0];
    }

    public static long[] remainder(long[] a, long[] b, long p) {
        return divide(a, b, p)[1];
    }

    /**
     * The greatest common divisor, monic, by the Euclidean algorithm; of two zeros the zero polynomial.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Euclidean_algorithm">Wikipedia:
     * Polynomial greatest common divisor, Euclidean algorithm</a>
     */
    public static long[] gcd(long[] a, long[] b, long p) {
        long[] x = trimmed(a);
        long[] y = trimmed(b);
        while (y.length > 0) {
            long[] r = remainder(x, y, p);
            x = y;
            y = r;
        }
        return monic(x, p);
    }

    /**
     * {@code s} and {@code t} with {@code s a + t b = 1}, by the extended Euclidean algorithm, or empty if {@code a}
     * and {@code b} have a common factor.
     *
     * @return {@code {s, t}}
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#B%C3%A9zout's_identity_and_extended_GCD_algorithm">Wikipedia:
     * Polynomial greatest common divisor, Bézout's identity and extended GCD algorithm</a>
     */
    public static Optional<long[][]> extendedGcd(long[] a, long[] b, long p) {
        long[] r0 = trimmed(a);
        long[] r1 = trimmed(b);
        long[] s0 = {1};
        long[] s1 = ZERO;
        long[] t0 = ZERO;
        long[] t1 = {1};
        while (r1.length > 0) {
            long[][] division = divide(r0, r1, p);
            long[] s2 = minus(s0, times(division[0], s1, p), p);
            long[] t2 = minus(t0, times(division[0], t1, p), p);
            r0 = r1;
            r1 = division[1];
            s0 = s1;
            s1 = s2;
            t0 = t1;
            t1 = t2;
        }
        if (r0.length != 1) {
            return Optional.empty();
        }
        long inverse = IntegerUtils.modInverse(r0[0], p);
        return Optional.of(new long[][]{times(s0, inverse, p), times(t0, inverse, p)});
    }

    /**
     * The inverse of {@code a} modulo {@code m}: the {@code s} of degree lower than {@code m} with
     * {@code s a ≡ 1 (mod m)}, or empty if they have a common factor.
     */
    public static Optional<long[]> inverse(long[] a, long[] m, long p) {
        return extendedGcd(remainder(a, m, p), m, p).map(st -> remainder(st[0], m, p));
    }

    /**
     * @return {@code aᵉ} modulo {@code m}, by repeated squaring
     */
    public static long[] powMod(long[] a, BigInteger e, long[] m, long p) {
        long[] result = remainder(new long[]{1}, m, p);
        long[] base = remainder(a, m, p);
        for (int i = e.bitLength() - 1; i >= 0; i--) {
            result = remainder(times(result, result, p), m, p);
            if (e.testBit(i)) {
                result = remainder(times(result, base, p), m, p);
            }
        }
        return result;
    }
}

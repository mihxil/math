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
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

/**
 * Polynomials in one variable with integer coefficients, as the arrays of their coefficients, of {@code x⁰} first.
 * For the algorithms that calculate with those instead of with fractions, of which the numerators and denominators
 * would grow large, like pseudo-remainder sequences, Sturm sequences, and factorization. Like
 * {@link ModularPolynomials}, of the same polynomials modulo a prime.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Pseudo-remainder_sequences">Wikipedia:
 * Polynomial greatest common divisor, Pseudo-remainder sequences</a>
 * @since 1.1
 */
public final class IntegerPolynomials {

    private IntegerPolynomials() {
        // no instances
    }

    /**
     * The least common multiple of the denominators of the coefficients of a polynomial.
     *
     * @param polynomial the polynomial
     * @return a positive integer, {@code 1} for the polynomial {@code 0}
     * @since 1.1
     */
    public static BigInteger denominator(Polynomial<RationalNumber> polynomial) {
        BigInteger result = BigInteger.ONE;
        for (RationalNumber c : polynomial.getCoefficients()) {
            result = IntegerUtils.lcm(result, c.getDenominator());
        }
        return result;
    }

    /**
     * The coefficients of a polynomial times the {@link #denominator(Polynomial) least common multiple of their
     * denominators}: those of a positive multiple of it, with integer coefficients.
     *
     * @param polynomial the polynomial
     * @return the coefficients, up to its degree
     * @since 1.1
     */
    public static BigInteger[] integerMultiple(Polynomial<RationalNumber> polynomial) {
        BigInteger denominator = denominator(polynomial);
        RationalNumber[] coefficients = polynomial.getCoefficients();
        BigInteger[] result = new BigInteger[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            RationalNumber c = coefficients[i];
            result[i] = c.getNumerator().multiply(denominator.divide(c.getDenominator()));
        }
        return result;
    }

    /**
     * The primitive part: the coefficients divided by their (positive) greatest common divisor, without the zeros at
     * the end. The signs stay the same, which matters e.g. in a Sturm sequence.
     *
     * @param coefficients the coefficients
     * @return the primitive part, empty for the polynomial {@code 0}
     * @see <a href="https://en.wikipedia.org/wiki/Primitive_part_and_content">Wikipedia: Primitive part and content</a>
     * @since 1.1
     */
    public static BigInteger[] primitive(BigInteger[] coefficients) {
        int length = coefficients.length;
        while (length > 0 && coefficients[length - 1].signum() == 0) {
            length--;
        }
        BigInteger content = BigInteger.ZERO;
        for (int i = 0; i < length; i++) {
            content = content.gcd(coefficients[i]);
        }
        if (content.equals(BigInteger.ONE)) {
            // nothing to divide, which is often so, and saves the divisions of large numbers
            return Arrays.copyOf(coefficients, length);
        }
        BigInteger[] result = new BigInteger[length];
        for (int i = 0; i < length; i++) {
            result[i] = coefficients[i].divide(content);
        }
        return result;
    }

    /**
     * The {@link #primitive(BigInteger[]) primitive part}, with a positive leading coefficient: the same for all
     * multiples of a polynomial.
     *
     * @param coefficients the coefficients
     * @return the primitive part, with a positive leading coefficient, empty for the polynomial {@code 0}
     * @since 1.1
     */
    public static BigInteger[] normalized(BigInteger[] coefficients) {
        BigInteger[] result = primitive(coefficients);
        if (result.length > 0 && result[result.length - 1].signum() < 0) {
            for (int i = 0; i < result.length; i++) {
                result[i] = result[i].negate();
            }
        }
        return result;
    }

    /**
     * The pseudo-remainder of {@code a} divided by {@code b}: the remainder of {@code lc(b)ᵏ a}, for some {@code k},
     * which needs no fractions. It is a positive multiple of the remainder if the leading coefficient of {@code b} is
     * positive.
     *
     * @param a the dividend
     * @param b the divisor, not {@code 0}, without zeros at the end
     * @return the pseudo-remainder, of a lower degree than {@code b}, possibly with zeros at the end
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Pseudo-remainder_sequences">Wikipedia:
     * Polynomial greatest common divisor, Pseudo-remainder sequences</a>
     * @since 1.1
     */
    public static BigInteger[] pseudoRemainder(BigInteger[] a, BigInteger[] b) {
        BigInteger[] r = a.clone();
        int m = b.length - 1;
        BigInteger leading = b[m];
        for (int i = r.length - 1; i >= m; i--) {
            BigInteger c = r[i];
            if (c.signum() == 0) {
                continue;
            }
            // r = lc(b) r - c xⁱ⁻ᵐ b, which makes the coefficient of xⁱ zero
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
     * {@code a} divided by {@code b}, if that leaves no remainder and the quotient has integer coefficients: every
     * leading coefficient on the way must be divisible by that of {@code b}.
     *
     * @param a the dividend
     * @param b the divisor, not {@code 0}, without zeros at the end
     * @return the quotient, or empty if {@code b} doesn't divide {@code a}
     * @since 1.1
     */
    public static Optional<BigInteger[]> divideExactly(BigInteger[] a, BigInteger[] b) {
        int m = a.length - 1;
        while (m >= 0 && a[m].signum() == 0) {
            m--;
        }
        int n = b.length - 1;
        if (m < 0) {
            return Optional.of(new BigInteger[0]);
        }
        if (n > m) {
            return Optional.empty();
        }
        BigInteger[] rest = Arrays.copyOf(a, m + 1);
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

    /**
     * Whether {@code divisor} divides {@code a}, with a quotient with integer coefficients, see {@link #divideExactly}.
     *
     * @since 1.1
     */
    public static boolean divides(BigInteger[] divisor, BigInteger[] a) {
        return divideExactly(a, divisor).isPresent();
    }
}

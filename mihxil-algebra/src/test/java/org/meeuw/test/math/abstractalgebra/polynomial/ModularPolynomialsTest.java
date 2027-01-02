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
package org.meeuw.test.math.abstractalgebra.polynomial;

import java.math.BigInteger;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.*;

class ModularPolynomialsTest {

    private static long[] random(Random random, int degree, long p) {
        long[] result = new long[degree + 1];
        for (int i = 0; i < result.length; i++) {
            result[i] = Math.floorMod(random.nextLong(), p);
        }
        return trimmed(result);
    }

    @Test
    void trimmedAndReduced() {
        assertThat(trimmed(new long[]{1, 2, 0, 0})).containsExactly(1, 2);
        assertThat(trimmed(new long[]{0, 0})).isEmpty();
        assertThat(reduced(new BigInteger[]{BigInteger.valueOf(-1), BigInteger.valueOf(8), BigInteger.valueOf(14)}, 7)).containsExactly(6, 1);
        assertThat(degree(new long[0])).isEqualTo(-1);
    }

    @Test
    void arithmetic() {
        long p = 7;
        // (x + 1)(x + 6) = x² + 7 x + 6 = x² + 6
        assertThat(times(new long[]{1, 1}, new long[]{6, 1}, p)).containsExactly(6, 0, 1);
        assertThat(plus(new long[]{3, 4}, new long[]{4, 3}, p)).isEmpty();
        assertThat(minus(new long[]{1}, new long[]{2, 1}, p)).containsExactly(6, 6);
        assertThat(times(new long[]{1, 2}, 7, p)).isEmpty();
        assertThat(times(new long[]{1, 2}, -1, p)).containsExactly(6, 5);
        // (x³)' = 3 x², and (x⁷)' = 7 x⁶ = 0
        assertThat(derivative(new long[]{0, 0, 0, 1}, p)).containsExactly(0, 0, 3);
        assertThat(derivative(new long[]{0, 0, 0, 0, 0, 0, 0, 1}, p)).isEmpty();
        assertThat(value(new long[]{1, 2, 3}, 2, p)).isEqualTo((1 + 4 + 12) % 7);
        assertThat(monic(new long[]{1, 2}, p)).containsExactly(4, 1);
    }

    @ParameterizedTest
    @ValueSource(longs = {2, 3, 7, 101, 2147483629L})
    void division(long p) {
        Random random = new Random(p);
        for (int i = 0; i < 50; i++) {
            long[] a = random(random, random.nextInt(8), p);
            long[] b = random(random, random.nextInt(5), p);
            if (b.length == 0) {
                continue;
            }
            long[][] qr = divide(a, b, p);
            // a = q b + r, with deg r < deg b
            assertThat(plus(times(qr[0], b, p), qr[1], p)).containsExactly(a);
            assertThat(degree(qr[1])).isLessThan(degree(b));
        }
        assertThatThrownBy(() -> divide(new long[]{1}, new long[]{0}, p)).isInstanceOf(ArithmeticException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {3, 7, 101, 2147483629L})
    void gcdAndExtendedGcd(long p) {
        Random random = new Random(p);
        for (int i = 0; i < 50; i++) {
            long[] c = monic(random(random, 1 + random.nextInt(3), p), p);
            long[] a = times(c, random(random, random.nextInt(4), p), p);
            long[] b = times(c, random(random, random.nextInt(4), p), p);
            long[] g = ModularPolynomials.gcd(a, b, p);
            if (a.length == 0 && b.length == 0) {
                assertThat(g).isEmpty();
                continue;
            }
            // monic, a common factor, and a multiple of c
            assertThat(g[g.length - 1]).isEqualTo(1);
            assertThat(remainder(a, g, p)).isEmpty();
            assertThat(remainder(b, g, p)).isEmpty();
            assertThat(remainder(g, c, p)).isEmpty();
            // of a / g and b / g: s (a / g) + t (b / g) = 1
            long[] ag = quotient(a, g, p);
            long[] bg = quotient(b, g, p);
            Optional<long[][]> st = extendedGcd(ag, bg, p);
            assertThat(st).isPresent();
            assertThat(plus(times(st.get()[0], ag, p), times(st.get()[1], bg, p), p)).containsExactly(1);
            if (degree(c) > 0) {
                assertThat(extendedGcd(a, b, p)).isEmpty();
            }
        }
    }

    @Test
    void inverseAndPowMod() {
        long p = 101;
        // x² + 1 = (x - 10)(x + 10) modulo 101, as 10² = 100 = -1
        long[] m = {1, 0, 1};
        long[] a = {2, 1};
        long[] inverse = inverse(a, m, p).orElseThrow();
        assertThat(remainder(times(inverse, a, p), m, p)).containsExactly(1);
        assertThat(inverse(new long[]{91, 1}, m, p)).isEmpty();
        // aᵉ modulo m, as repeated multiplication
        long[] modulus = {3, 5, 7, 1};
        long[] power = {1};
        for (int e = 0; e <= 20; e++) {
            assertThat(powMod(a, BigInteger.valueOf(e), modulus, p)).containsExactly(remainder(power, modulus, p));
            power = times(power, a, p);
        }
        assertThat(powMod(new long[]{1, 1}, BigInteger.valueOf(3), new long[]{0, 0, 0, 0, 1}, p)).containsExactly(1, 3, 3, 1);
    }
}

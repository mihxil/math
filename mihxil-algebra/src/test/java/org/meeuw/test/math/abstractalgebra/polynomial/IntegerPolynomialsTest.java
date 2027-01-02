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
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.polynomial.IntegerPolynomials.*;
import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

class IntegerPolynomialsTest {

    private static BigInteger[] of(long... coefficients) {
        return Arrays.stream(coefficients).mapToObj(BigInteger::valueOf).toArray(BigInteger[]::new);
    }

    @Test
    void integerMultipleAndDenominator() {
        // x² / 2 - 2 x / 3 + 1
        Polynomial<RationalNumber> p = RATIONAL_POLYNOMIALS.newElement(RationalNumber.ONE, RationalNumber.of(-2, 3), RationalNumber.of(1, 2));
        assertThat(denominator(p)).isEqualTo(BigInteger.valueOf(6));
        assertThat(integerMultiple(p)).containsExactly(of(6, -4, 3));
        assertThat(p.getCoefficients()).containsExactly(RationalNumber.ONE, RationalNumber.of(-2, 3), RationalNumber.of(1, 2));
        assertThat(integerMultiple(RATIONAL_POLYNOMIALS.zero())).isEmpty();
        assertThat(RATIONAL_POLYNOMIALS.zero().getCoefficients()).isEmpty();
    }

    @Test
    void primitiveAndNormalized() {
        assertThat(primitive(of(4, -6, 0))).containsExactly(of(2, -3));
        // the sign stays
        assertThat(primitive(of(4, -6))).containsExactly(of(2, -3));
        assertThat(normalized(of(4, -6))).containsExactly(of(-2, 3));
        assertThat(primitive(of(0, 0))).isEmpty();
        assertThat(normalized(of())).isEmpty();
    }

    @Test
    void pseudoRemainders() {
        // x² + 1 divided by 2 x + 1: 4 (x² + 1) = (2 x - 1)(2 x + 1) + 5
        assertThat(pseudoRemainder(of(1, 0, 1), of(1, 2))).containsExactly(of(5));
        // of a lower degree, the dividend itself
        assertThat(pseudoRemainder(of(3), of(1, 2))).containsExactly(of(3));
    }

    @Test
    void exactDivision() {
        // (x - 1)(2 x + 3) = 2 x² + x - 3
        assertThat(divideExactly(of(-3, 1, 2), of(-1, 1))).hasValueSatisfying(q -> assertThat(q).containsExactly(of(3, 2)));
        assertThat(divides(of(3, 2), of(-3, 1, 2))).isTrue();
        // x + 1 divided by 2 x + 1 is not integer
        assertThat(divides(of(1, 2), of(1, 1))).isFalse();
        // a remainder
        assertThat(divides(of(-1, 1), of(1, 1, 1))).isFalse();
        // of a higher degree
        assertThat(divides(of(1, 0, 1), of(1, 1))).isFalse();
        // 0 is divisible by anything
        assertThat(divides(of(1, 1), of(0, 0))).isTrue();
    }
}

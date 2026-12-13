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
package org.meeuw.test.math.abstractalgebra.fractions;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Provide;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.fractions.Fractions;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.OverflowException;
import org.meeuw.theories.abstractalgebra.FieldTheory;
import org.meeuw.theories.abstractalgebra.SignedNumberTheory;
import org.meeuw.theories.numbers.ScalarTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.abstractalgebra.fractions.Fraction.of;

/**
 * Tests for the lightweight, int based {@link Fraction}.
 */
class FractionsTest implements
    FieldTheory<Fraction>,
    ScalarTheory<Fraction>,
    SignedNumberTheory<Fraction> {

    @Override
    @Provide
    public Arbitrary<Fraction> elements() {
        return Arbitraries.randomValue(Fractions.INSTANCE::nextRandom)
            .injectDuplicates(0.1)
            .dontShrink();
    }

    @Test
    void normalization() {
        assertThat(of(2, 4)).isEqualTo(of(1, 2));
        assertThat(of(1, -2)).isEqualTo(of(-1, 2));
        assertThat(of(-1, -2)).isEqualTo(of(1, 2));
        assertThat(of(0, 5)).isEqualTo(Fraction.ZERO);
    }

    @Test
    void arithmetic() {
        assertThat(of(1, 2).plus(of(1, 3))).isEqualTo(of(5, 6));
        assertThat(of(1, 2).minus(of(1, 2))).isEqualTo(Fraction.ZERO);
        assertThat(of(2, 3).times(of(3, 4))).isEqualTo(of(1, 2));
        assertThat(of(1, 2).dividedBy(of(1, 4))).isEqualTo(of(2));
        assertThat(of(2, 3).pow(-2)).isEqualTo(of(9, 4));
    }

    @Test
    void floorAndCompare() {
        assertThat(of(5, 4).floor()).isEqualTo(of(1));
        assertThat(of(-5, 4).floor()).isEqualTo(of(-2));
        assertThat(of(1, 3)).isLessThan(of(1, 2));
    }

    @Test
    void strings() {
        assertThat(of(-3, 2).toString()).isEqualTo("-3/2");
        assertThat(of(3, 2).toSuperscript()).isEqualTo("³⁄₂");
        assertThat(Fractions.INSTANCE.fromString("-3/2")).isEqualTo(of(-3, 2));
        assertThat(Fractions.INSTANCE.fromString("³⁄₂")).isEqualTo(of(3, 2));
        assertThat(Fractions.INSTANCE.fromString(" 7 ")).isEqualTo(of(7));
    }

    @Test
    void powerOf() {
        assertThat(of(3, 2).powerOf(DoubleElement.exactly(4)).doubleValue()).isEqualTo(8d);
        assertThat(of(-1, 2).powerOf(DoubleElement.exactly(4)).doubleValue()).isEqualTo(0.5d);
    }

    @Test
    void approx() {
        assertThat(Fractions.INSTANCE.approx(DoubleElement.exactly(0.75))).isEqualTo(of(3, 4));
        assertThat(Fractions.INSTANCE.approx(DoubleElement.exactly(-2))).isEqualTo(of(-2));
    }

    @Test
    void overflowIsDetected() {
        Fraction big = of(Integer.MAX_VALUE);
        assertThatThrownBy(() -> big.plus(big)).isInstanceOf(OverflowException.class);
        assertThatThrownBy(() -> big.times(big)).isInstanceOf(OverflowException.class);
    }

    @Test
    void divisionByZero() {
        assertThatThrownBy(() -> of(1).dividedBy(Fraction.ZERO)).isInstanceOf(DivisionByZeroException.class);
        assertThatThrownBy(Fraction.ZERO::reciprocal).isInstanceOf(DivisionByZeroException.class);
    }

    @Test
    void rationalNumberConversion() {
        assertThat(RationalNumber.of(of(-3, 2))).isEqualTo(RationalNumber.of(-3, 2));
        assertThat(RationalNumber.of(-3, 2).toFraction()).isEqualTo(of(-3, 2));
        assertThat(RationalNumber.of(-3, 2).castDirectly(Fraction.class)).contains(of(-3, 2));
    }

    @Test
    void rationalNumberDoesNotFit() {
        RationalNumber big = RationalNumber.of(1L << 40, 3);
        assertThatThrownBy(big::toFraction).isInstanceOf(OverflowException.class);
        assertThat(big.castDirectly(Fraction.class)).isEmpty();
    }
}

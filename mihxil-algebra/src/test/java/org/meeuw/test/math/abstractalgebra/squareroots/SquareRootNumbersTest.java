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
package org.meeuw.test.math.abstractalgebra.squareroots;

import java.math.BigInteger;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber;
import org.meeuw.math.exceptions.IllegalSqrtException;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.theories.abstractalgebra.FieldTheory;
import org.meeuw.theories.abstractalgebra.SignedNumberTheory;
import org.meeuw.theories.numbers.ScalarTheory;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber.of;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber.sqrt;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers.INSTANCE;

@WithNumberConfiguration(rationals = "FRACTION")
class SquareRootNumbersTest implements
    FieldTheory<SquareRootNumber>,
    ScalarTheory<SquareRootNumber>,
    SignedNumberTheory<SquareRootNumber> {

    static final SquareRootNumber PHI = of(1).plus(sqrt(5)).dividedBy(2);

    @Test
    void squareFree() {
        assertThat(sqrt(8)).hasToString("2√2");
        assertThat(sqrt(12).times(sqrt(3))).isEqualTo(of(6));
        assertThat(sqrt(6).times(sqrt(10))).isEqualTo(sqrt(60)).hasToString("2√15");
        assertThat(sqrt(RationalNumber.of(3, 4))).hasToString("√3/2");
        assertThat(sqrt(0)).isEqualTo(of(0));
        assertThatThrownBy(() -> sqrt(-2)).isInstanceOf(IllegalSqrtException.class);
    }

    /**
     * The golden ratio is a root of {@code x² - x - 1}, and {@code 1/φ = φ - 1}.
     */
    @Test
    void goldenRatio() {
        assertThat(PHI).hasToString("(1 + √5)/2");
        assertThat(PHI.sqr().minus(PHI).minus(of(1))).isEqualTo(of(0));
        assertThat(PHI.reciprocal()).isEqualTo(PHI.minus(of(1)));
        assertThat(PHI.doubleValue()).isCloseTo((1 + Math.sqrt(5)) / 2, within(1e-15));
    }

    @Test
    void reciprocal() {
        SquareRootNumber x = of(1).plus(sqrt(2)).plus(sqrt(3)).plus(sqrt(30));
        assertThat(x.times(x.reciprocal())).isEqualTo(of(1));
        assertThat(sqrt(2).reciprocal()).hasToString("√2/2");
        assertThat(of(1).dividedBy(of(1).plus(sqrt(2)))).isEqualTo(sqrt(2).minus(of(1)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "3 + 2√2;           1 + √2",
        "9/4;               3/2",
        "2;                 √2",
        "5 + 2√6;           √2 + √3",
        "(3 + √5)/2;        (1 + √5)/2",
        "7 - 4√3;           2 - √3",
        "11 + 6√2 + 4√3 + 2√6; √2 + √3 + √6",
    })
    void exactSqrt(String square, String root) {
        SquareRootNumber x = INSTANCE.fromString(square);
        assertThat(x.exactSqrt()).isEqualTo(INSTANCE.fromString(root));
        assertThat(x.exactSqrt().sqr()).isEqualTo(x);
    }

    @Test
    void exactSqrtOfSquares() {
        SquareRootNumber x = of(1).plus(sqrt(2)).plus(sqrt(3));
        assertThat(x.sqr().exactSqrt()).isEqualTo(x);
        assertThat(PHI.sqr().exactSqrt()).isEqualTo(PHI);
    }

    @Test
    void notExactSqrt() {
        assertThatThrownBy(() -> sqrt(2).exactSqrt()).isInstanceOf(IllegalSqrtException.class);
        assertThatThrownBy(() -> of(25).plus(sqrt(500)).exactSqrt()).isInstanceOf(IllegalSqrtException.class);
        assertThatThrownBy(() -> of(-1).exactSqrt()).isInstanceOf(IllegalSqrtException.class);
    }

    @Test
    void order() {
        // √2 + √3 = 3.146..., π = 3.14159...
        assertThat(sqrt(2).plus(sqrt(3))).isGreaterThan(of(RationalNumber.of(314159, 100000)));
        // √2 + √3 = 3.1463 and √10 = 3.1623
        assertThat(sqrt(2).plus(sqrt(3)).compareTo(sqrt(10))).isNegative();
        // √2 + √3 + √5 = 5.3824 and √29 = 5.3852
        assertThat(sqrt(2).plus(sqrt(3)).plus(sqrt(5)).compareTo(sqrt(29))).isNegative();
        assertThat(sqrt(2).minus(of(RationalNumber.of(1414213562373095L, 1000000000000000L))).signum()).isEqualTo(1);
        assertThat(sqrt(2).minus(of(RationalNumber.of(1414213562373096L, 1000000000000000L))).signum()).isEqualTo(-1);
        assertThat(PHI.floor()).isEqualTo(of(1));
        assertThat(PHI.negation().floor()).isEqualTo(of(-2));
        assertThat(sqrt(4).floor()).isEqualTo(of(2));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "(15 + 7√5)/4",
        "1 - √2 + √6",
        "-√3/3",
        "2√2",
        "7",
        "(1 - 3√2 + 5√7)/6",
    })
    void string(String string) {
        assertThat(INSTANCE.fromString(string)).hasToString(string);
    }

    @Test
    void parse() {
        assertThat(INSTANCE.fromString("sqrt(5)")).isEqualTo(sqrt(5));
        assertThat(INSTANCE.fromString("1/2 + √5/2")).isEqualTo(PHI);
        assertThat(INSTANCE.fromString("√8")).hasToString("2√2");
        assertThatThrownBy(() -> INSTANCE.fromString("√")).isInstanceOf(NotParsable.class);
        assertThat(INSTANCE.fromString("2 √2")).isEqualTo(sqrt(8));
        assertThatThrownBy(() -> INSTANCE.fromString("√2 √3")).isInstanceOf(NotParsable.class);
        assertThatThrownBy(() -> INSTANCE.fromString("x")).isInstanceOf(NotParsable.class);
    }

    @Test
    void terms() {
        assertThat(PHI.getTerms()).containsExactly(
            entry(BigInteger.ONE, RationalNumber.of(1, 2)),
            entry(BigInteger.valueOf(5), RationalNumber.of(1, 2))
        );
        assertThat(PHI.isRational()).isFalse();
        assertThat(sqrt(9).isRational()).isTrue();
    }

    @Override
    @Provide
    public Arbitrary<SquareRootNumber> elements() {
        return Arbitraries.randomValue(INSTANCE::nextRandom)
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases(config -> {
                config.add(of(0));
                config.add(of(1));
                config.add(of(-1));
                config.add(sqrt(2));
                config.add(PHI);
            });
    }
}

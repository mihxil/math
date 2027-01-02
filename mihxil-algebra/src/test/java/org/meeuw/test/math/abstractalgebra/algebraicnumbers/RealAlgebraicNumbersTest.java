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
package org.meeuw.test.math.abstractalgebra.algebraicnumbers;

import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.exceptions.IllegalSqrtException;
import org.meeuw.math.operators.BasicFunction;
import org.meeuw.math.operators.SpecialFunction;

import static org.assertj.core.api.Assertions.*;

/**
 * Not with the theories, since its elements have the {@link org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField}
 * that they are in as structure. Those of {@link org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers} test the
 * arithmetic.
 */
class RealAlgebraicNumbersTest {

    static final RealAlgebraicNumbers structure = RealAlgebraicNumbers.INSTANCE;

    @Test
    void stream() {
        assertThat(structure.stream().limit(19)).map(AlgebraicNumber::toString).containsExactly(
            "0", "1", "-1", "2", "¹⁄₂", "-¹⁄₂", "-2", "3", "¹⁄₃", "-¹⁄₃", "-3",
            "-√2", "√2", "¹⁄₂ - ¹⁄₂·√5", "¹⁄₂ + ¹⁄₂·√5", "-¹⁄₂·√2", "¹⁄₂·√2", "-¹⁄₂ - ¹⁄₂·√5", "-¹⁄₂ + ¹⁄₂·√5");
    }

    @Test
    void fromString() {
        assertThat(structure.fromString("2·√2")).isEqualTo(structure.fromString("√8"));
        assertThat(structure.fromString("-1/2")).isEqualTo(structure.of(RationalNumber.of(-1, 2)));
    }

    /**
     * Numbers of different fields, of which the sums and products are in fields that are made in a different order,
     * are compared as roots of their minimal polynomials.
     */
    @Test
    void distributivity() {
        Random random = new Random(1);
        for (int i = 0; i < 20; i++) {
            AlgebraicNumber a = structure.nextRandom(random);
            AlgebraicNumber b = structure.nextRandom(random);
            AlgebraicNumber c = structure.nextRandom(random);
            assertThat(a.times(b.plus(c))).isEqualTo(a.times(b).plus(a.times(c)));
        }
    }

    /**
     * Real {@code n}-th roots, exactly, of rational and of other numbers: {@code (ⁿ√a)ⁿ = a}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "7 | 4  | 3 | 2 + √3",
        "5 | -2 | 6 | √3 - √2",
        "2 | 1  | 3 | ¹⁄₂·√6 + ¹⁄₂·√2",
            })
    void denestedSquareRoot(long a, long b, long c, String expected) {
        AlgebraicNumber radicand = structure.fromString(Long.toString(a)).plus(structure.fromString("√" + c).times(b));
        AlgebraicNumber root = radicand.squareRoot();
        assertThat(root.times(root)).isEqualTo(radicand);
        // as a sum of the terms, as the order of them is not fixed
        AlgebraicNumber sum = structure.zero();
        for (String term : expected.replace(" - ", " + -").split(" \\+ ")) {
            sum = sum.plus(structure.fromString(term));
        }
        assertThat(root).isEqualTo(sum);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2       | 3 | ∛2",
        "16      | 3 | 2·∛2",
        "-16     | 3 | -2·∛2",
        "27/8    | 3 | 1¹⁄₂",
        "1/2     | 3 | ¹⁄₂·∛4",
        "4       | 4 | √2",
        "8       | 6 | √2",
        "32      | 5 | 2",
        "2       | 4 | ∜2",
        "2       | 5 | ⁵√2",
        "√2      | 3 | ⁶√2",
        "-√2     | 3 | -⁶√2",
        "2·√2    | 3 | √2",
        "108     | 6 | √3·∛2",
        "12      | 6 | ⁶√3·∛2",
        "8       | 1 | 8",
        "0       | 4 | 0",
    })
    void realRoot(String radicand, int n, String expected) {
        AlgebraicNumber a = structure.fromString(radicand);
        AlgebraicNumber root = a.realRoot(n);
        assertThat(root.toString()).isEqualTo(expected);
        AlgebraicNumber power = structure.one();
        for (int i = 0; i < n; i++) {
            power = power.times(root);
        }
        assertThat(power).isEqualTo(a);
        assertThat(root.doubleValue()).isCloseTo(Math.signum(a.doubleValue()) * Math.pow(Math.abs(a.doubleValue()), 1.0 / n), within(1e-12));
        assertThat(structure.fromString(expected)).isEqualTo(root.toString().contains("(") ? structure.fromString(expected) : root);
    }

    @Test
    void realRootsCalculatedWith() {
        AlgebraicNumber cubeRoot = structure.fromString("∛2");
        assertThat(cubeRoot.times(structure.fromString("∛4"))).isEqualTo(structure.fromString("2"));
        assertThat(cubeRoot.reciprocal().toString()).isEqualTo("¹⁄₂·∛4");
        assertThat(cubeRoot.plus(structure.one()).times(cubeRoot.plus(structure.one())).toString()).isEqualTo("1 + 2·∛2 + ∛4");
        assertThat(cubeRoot.plus(structure.fromString("√2")).toString()).isEqualTo("∛2 + √2");
        assertThat(structure.fromString("⁵√32")).isEqualTo(structure.fromString("2"));
        assertThat(structure.fromString("3∜2").toString()).isEqualTo("3·∜2");
        assertThatThrownBy(() -> structure.fromString("-2").realRoot(4)).isInstanceOf(IllegalSqrtException.class);
        assertThatThrownBy(() -> structure.fromString("2").realRoot(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void conjugatesDiffer() {
        AlgebraicNumber sqrt2 = structure.fromString("√2");
        assertThat(sqrt2.negation()).isNotEqualTo(sqrt2);
        assertThat(sqrt2.negation().hashCode()).isEqualTo(sqrt2.hashCode());
        assertThat(sqrt2.plus(structure.fromString("√3")).minus(structure.fromString("√3"))).isEqualTo(sqrt2);
    }

    /**
     * Whether a function of another kind is supported, like {@link SpecialFunction#LAMBERTW}, of which the set of
     * {@link BasicFunction}s used to throw a {@code ClassCastException}.
     */
    @Test
    void supportedFunctions() {
        assertThat(structure.getSupportedFunctions()).contains(BasicFunction.ABS);
        assertThat(structure.getSupportedFunctions().contains(SpecialFunction.LAMBERTW)).isFalse();
    }
}

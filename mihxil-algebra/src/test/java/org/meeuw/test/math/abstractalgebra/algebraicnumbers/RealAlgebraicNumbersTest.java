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
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

import static org.assertj.core.api.Assertions.assertThat;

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

    @Test
    void conjugatesDiffer() {
        AlgebraicNumber sqrt2 = structure.fromString("√2");
        assertThat(sqrt2.negation()).isNotEqualTo(sqrt2);
        assertThat(sqrt2.negation().hashCode()).isEqualTo(sqrt2.hashCode());
        assertThat(sqrt2.plus(structure.fromString("√3")).minus(structure.fromString("√3"))).isEqualTo(sqrt2);
    }
}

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
package org.meeuw.test.math.abstractalgebra.complex;

import net.jqwik.api.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.theories.abstractalgebra.FieldTheory;

import static org.assertj.core.api.Assertions.assertThat;

class ComplexAlgebraicNumbersTest implements FieldTheory<ComplexAlgebraicNumber> {

    static final ComplexAlgebraicNumbers structure = ComplexAlgebraicNumbers.INSTANCE;
    static final RealAlgebraicNumbers reals = RealAlgebraicNumbers.INSTANCE;

    static AlgebraicNumber sqrt(int n) {
        return reals.of(RationalNumber.of(n)).squareRoot();
    }

    @Test
    void string() {
        assertThat(structure.i().toString()).isEqualTo("i");
        assertThat(ComplexAlgebraicNumber.of(sqrt(2), sqrt(3)).toString()).isEqualTo("√2 + √3i");
        assertThat(ComplexAlgebraicNumber.of(reals.zero(), sqrt(2).plus(reals.one())).toString()).isEqualTo("(1 + √2)i");
        assertThat(structure.toString()).isEqualTo("ℚ̄");
    }

    @Test
    void exact() {
        ComplexAlgebraicNumber z = ComplexAlgebraicNumber.of(reals.one(), reals.of(RationalNumber.of(2)));
        assertThat(z.sqr().toString()).isEqualTo("-3 + 4i");
        assertThat(z.reciprocal().toString()).isEqualTo("¹⁄₅ - ²⁄₅i");
        assertThat(ComplexAlgebraicNumber.of(sqrt(2), reals.zero()).times(ComplexAlgebraicNumber.of(sqrt(8), reals.zero())))
            .isEqualTo(structure.one().times(4));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-4     | 2i",
        "-1     | i",
        "2i     | 1 + i",
        "-2i    | 1 - i",
        "3 + 4i | 2 + i",
        "5 - 12i| 3 - 2i",
        "i      | ¹⁄₂·√2 + ¹⁄₂·√2i",
        "8      | 2·√2",
    })
    void sqrt(String square, String root) {
        ComplexAlgebraicNumber z = structure.fromString(square);
        ComplexAlgebraicNumber r = (ComplexAlgebraicNumber) BasicAlgebraicUnaryOperator.SQRT.apply(z);
        assertThat(r.toString()).isEqualTo(root);
        assertThat(r.sqr()).isEqualTo(z);
    }

    @Test
    void sqrtOfComplexNotInQuadraticField() {
        ComplexAlgebraicNumber z = structure.fromString("1 + 2i");
        ComplexAlgebraicNumber r = z.exactSqrt();
        assertThat(r.sqr()).isEqualTo(z);
        assertThat(r.getReal().signum()).isPositive();
    }

    @Property(tries = 20)
    void sqrtSquared(@ForAll("elements") ComplexAlgebraicNumber z) {
        ComplexAlgebraicNumber r = z.exactSqrt();
        assertThat(r.sqr()).isEqualTo(z);
        assertThat(r.getReal().signum() > 0 || (r.getReal().isZero() && r.getImaginary().signum() >= 0)).isTrue();
    }

    @Override
    public Arbitrary<ComplexAlgebraicNumber> elements() {
        return Arbitraries.randomValue(random -> ComplexAlgebraicNumber.of(
                reals.of(RationalNumber.of(random.nextInt(21) - 10, random.nextInt(5) + 1)),
                reals.of(RationalNumber.of(random.nextInt(21) - 10, random.nextInt(5) + 1))))
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases(config -> {
                config.add(structure.i());
                config.add(structure.one());
                config.add(structure.zero());
                config.add(ComplexAlgebraicNumber.of(sqrt(2), sqrt(3)));
            });
    }
}

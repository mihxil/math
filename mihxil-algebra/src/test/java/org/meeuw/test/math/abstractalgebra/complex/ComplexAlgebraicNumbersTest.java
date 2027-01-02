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
import static org.assertj.core.api.Assertions.offset;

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
    void conjugate() {
        ComplexAlgebraicNumber z = ComplexAlgebraicNumber.of(sqrt(2), reals.of(RationalNumber.of(3)));
        assertThat(z.conjugate().toString()).isEqualTo("√2 - 3i");
        assertThat(z.times(z.conjugate())).isEqualTo(structure.one().times(11));
        assertThat(structure.i().conjugate()).isEqualTo(structure.i().negation());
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

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-8      | 3 | 1 + √3i",
        "i       | 3 | ¹⁄₂·√3 + ¹⁄₂i",
        "-i      | 3 | ¹⁄₂·√3 - ¹⁄₂i",
        "2 + 11i | 3 | 2 + i",
        "-1      | 4 | ¹⁄₂·√2 + ¹⁄₂·√2i",
        "8       | 3 | 2",
        "-32     | 5 | ¹⁄₂ + ¹⁄₂·√5 + (√(2¹⁄₂ - ¹⁄₂·√5))i",
    })
    void exactRoot(String power, int n, String root) {
        ComplexAlgebraicNumber z = structure.fromString(power);
        ComplexAlgebraicNumber r = z.exactRoot(n);
        assertThat(r.pow(n)).isEqualTo(z);
        assertThat(r.toString()).isEqualTo(root);
    }

    /**
     * The cube roots of {@code ω = (-1 + √3 i) / 2} are not written with roots: the real part of the principal one is
     * {@code cos(2π / 9)}, a root of {@code 8 x³ - 6 x + 1}.
     */
    @Test
    void cubeRootOfUnity() {
        ComplexAlgebraicNumber omega = ComplexAlgebraicNumber.of(reals.of(RationalNumber.of(-1, 2)), sqrt(3).dividedBy(2));
        ComplexAlgebraicNumber r = omega.exactRoot(3);
        assertThat(r.pow(3)).isEqualTo(omega);
        assertThat(r.getReal().minimalPolynomial().toString()).isEqualTo("¹⁄₈ - ³⁄₄·x + x³");
        assertThat(r.getReal().doubleValue()).isCloseTo(Math.cos(2 * Math.PI / 9), offset(1e-12));
    }

    /**
     * Of Gaussian rationals: the cube roots of numbers with irrational parts, like {@code √2 + √3 i}, need fields of
     * a high degree, which takes long.
     */
    @Property(tries = 10)
    void cubeRootCubed(@ForAll("gaussianRationals") ComplexAlgebraicNumber z) {
        ComplexAlgebraicNumber r = z.exactRoot(3);
        assertThat(r.pow(3)).isEqualTo(z);
        // the principal root, with an argument in (-π / 3, π / 3]
        assertThat(z.isZero() || r.getReal().signum() > 0).isTrue();
    }

    @Provide
    Arbitrary<ComplexAlgebraicNumber> gaussianRationals() {
        return Arbitraries.randomValue(random -> ComplexAlgebraicNumber.of(
                reals.of(RationalNumber.of(random.nextInt(21) - 10, random.nextInt(5) + 1)),
                reals.of(RationalNumber.of(random.nextInt(21) - 10, random.nextInt(5) + 1))))
            .dontShrink();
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

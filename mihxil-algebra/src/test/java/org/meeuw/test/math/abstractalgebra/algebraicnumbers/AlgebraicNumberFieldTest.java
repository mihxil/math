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

import java.util.List;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.exceptions.InvalidStructureCreationException;
import org.meeuw.theories.abstractalgebra.FieldTheory;
import org.meeuw.theories.abstractalgebra.SignedNumberTheory;
import org.meeuw.theories.numbers.ScalarTheory;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField.CUBE_ROOT_OF_TWO;
import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

@WithNumberConfiguration(rationals = "FRACTION")
class AlgebraicNumberFieldTest implements
    FieldTheory<AlgebraicNumber>,
    ScalarTheory<AlgebraicNumber>,
    SignedNumberTheory<AlgebraicNumber> {

    static final AlgebraicNumber CUBE_ROOT = CUBE_ROOT_OF_TWO.generator();

    @Test
    void cubeRootOfTwo() {
        assertThat(CUBE_ROOT.times(CUBE_ROOT).times(CUBE_ROOT)).isEqualTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(2)));
        assertThat(CUBE_ROOT.reciprocal()).hasToString("¹⁄₂·α²");
        // (1 + α) (1 - α + α²) = 1 + α³ = 3
        AlgebraicNumber onePlus = CUBE_ROOT.plus(CUBE_ROOT_OF_TWO.one());
        assertThat(onePlus.reciprocal()).hasToString("¹⁄₃ - ¹⁄₃·α + ¹⁄₃·α²");
        assertThat(CUBE_ROOT.doubleValue()).isCloseTo(Math.cbrt(2), within(1e-15));
        assertThat(CUBE_ROOT.floor()).isEqualTo(CUBE_ROOT_OF_TWO.one());
        assertThat(CUBE_ROOT.compareTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(126, 100)))).isNegative();
        assertThat(CUBE_ROOT.compareTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(125, 100)))).isPositive();
    }

    /**
     * The golden ratio is a root of {@code x² - x - 1}, and {@code 1/φ = φ - 1}.
     */
    @Test
    void goldenRatio() {
        AlgebraicNumberField field = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 - x - 1"), 1);
        AlgebraicNumber phi = field.generator();
        assertThat(phi.reciprocal()).isEqualTo(phi.minus(field.one()));
        assertThat(phi.doubleValue()).isCloseTo((1 + Math.sqrt(5)) / 2, within(1e-15));
        // the other root is -1/φ
        AlgebraicNumber other = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 - x - 1"), 0).generator();
        assertThat(other.doubleValue()).isCloseTo((1 - Math.sqrt(5)) / 2, within(1e-15));
    }

    @Test
    void squareRoot() {
        AlgebraicNumberField field = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 - 2"), 1);
        AlgebraicNumber sqrt2 = field.generator();
        assertThat(field).hasToString("ℚ(√2)");
        assertThat(sqrt2.plus(field.one()).reciprocal()).hasToString("-1 + √2");
        assertThat(field.fromString("1 + 2√2")).isEqualTo(sqrt2.times(2).plus(field.one()));
    }

    @Test
    void realRoots() {
        // irreducible, by Eisenstein's criterion with 2, with three real roots
        List<AlgebraicNumber> roots = AlgebraicNumberField.realRoots(RATIONAL_POLYNOMIALS.fromString("x^5 - 4x + 2"));
        assertThat(roots).hasSize(3);
        assertThat(roots.get(0).doubleValue()).isCloseTo(-1.5185121527849, within(1e-12));
        assertThat(roots.get(1).doubleValue()).isCloseTo(0.5084994846573, within(1e-12));
        assertThat(roots.get(2).doubleValue()).isCloseTo(1.2435963905735, within(1e-12));
        // (x - 1) (x² + 1): rational roots, and those that are not real, are not among them
        assertThat(AlgebraicNumberField.realRoots(RATIONAL_POLYNOMIALS.fromString("x^3 - x^2 + x - 1"))).isEmpty();
    }

    @Test
    void reducible() {
        assertThatThrownBy(() -> AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 - 4"), 0))
            .isInstanceOf(InvalidStructureCreationException.class);
        assertThatThrownBy(() -> AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 + 1"), 0))
            .isInstanceOf(InvalidStructureCreationException.class);
    }

    @Override
    @Provide
    public Arbitrary<AlgebraicNumber> elements() {
        return Arbitraries.randomValue(CUBE_ROOT_OF_TWO::nextRandom)
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases(config -> {
                config.add(CUBE_ROOT_OF_TWO.zero());
                config.add(CUBE_ROOT_OF_TWO.one());
                config.add(CUBE_ROOT);
            });
    }
}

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
import org.meeuw.math.exceptions.InvalidElementException;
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
        assertThat(CUBE_ROOT.reciprocal()).hasToString("¹⁄₂·∛4");
        // (1 + α) (1 - α + α²) = 1 + α³ = 3
        AlgebraicNumber onePlus = CUBE_ROOT.plus(CUBE_ROOT_OF_TWO.one());
        assertThat(onePlus.reciprocal()).hasToString("¹⁄₃ - ¹⁄₃·∛2 + ¹⁄₃·∛4");
        assertThat(CUBE_ROOT.doubleValue()).isCloseTo(Math.cbrt(2), within(1e-15));
        assertThat(CUBE_ROOT.floor()).isEqualTo(CUBE_ROOT_OF_TWO.one());
        assertThat(CUBE_ROOT.compareTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(126, 100)))).isNegative();
        assertThat(CUBE_ROOT.compareTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(125, 100)))).isPositive();
    }

    /**
     * Products of numbers with fractions as coefficients, calculated with integers if the minimal polynomial has integer
     * coefficients, like {@code x³ - 2}, and with fractions if not, like {@code x³ - 3/2}:
     * {@code (1/2 + α/3) (2/5 - α²/7) = 1/5 + 2 α / 15 - α² / 14 - α³ / 21}.
     */
    @Test
    void productsWithFractions() {
        AlgebraicNumber alpha = CUBE_ROOT;
        AlgebraicNumber a = CUBE_ROOT_OF_TWO.element(RationalNumber.of(1, 2)).plus(alpha.times(RationalNumber.of(1, 3)));
        AlgebraicNumber b = CUBE_ROOT_OF_TWO.element(RationalNumber.of(2, 5)).minus(alpha.times(alpha).times(RationalNumber.of(1, 7)));
        // α³ = 2: 1/5 - 2/21 = 11/105
        assertThat(a.times(b)).isEqualTo(CUBE_ROOT_OF_TWO.element(RationalNumber.of(11, 105))
            .plus(alpha.times(RationalNumber.of(2, 15))).minus(alpha.times(alpha).times(RationalNumber.of(1, 14))));

        AlgebraicNumberField field = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.newElement(RationalNumber.of(-3), RationalNumber.ZERO, RationalNumber.ZERO, RationalNumber.of(2)), 0);
        AlgebraicNumber beta = field.generator();
        AlgebraicNumber c = field.element(RationalNumber.of(1, 2)).plus(beta.times(RationalNumber.of(1, 3)));
        AlgebraicNumber d = field.element(RationalNumber.of(2, 5)).minus(beta.times(beta).times(RationalNumber.of(1, 7)));
        // β³ = 3/2: 1/5 - 1/14 = 9/70
        assertThat(c.times(d)).isEqualTo(field.element(RationalNumber.of(9, 70))
            .plus(beta.times(RationalNumber.of(2, 15))).minus(beta.times(beta).times(RationalNumber.of(1, 14))));
        assertThat(c.times(d).doubleValue()).isCloseTo(c.doubleValue() * d.doubleValue(), within(1e-12));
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

    static AlgebraicNumber root(String polynomial, int index) {
        return AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString(polynomial), index).generator();
    }

    /**
     * Numbers of different fields are calculated with in their compositum.
     */
    @Test
    void compositum() {
        AlgebraicNumber sqrt2 = root("x^2 - 2", 1);
        AlgebraicNumber sqrt3 = root("x^2 - 3", 1);
        AlgebraicNumber sum = sqrt2.plus(sqrt3);
        assertThat(sum.getStructure().getDegree()).isEqualTo(4);
        assertThat(sum.minimalPolynomial()).isEqualTo(RATIONAL_POLYNOMIALS.fromString("x^4 - 10x^2 + 1"));
        assertThat(sum.doubleValue()).isCloseTo(Math.sqrt(2) + Math.sqrt(3), within(1e-15));
        assertThat(sum.minus(sqrt3)).isEqualTo(sqrt2);
        assertThat(sum.minus(sqrt3).hashCode()).isEqualTo(sqrt2.hashCode());
        assertThat(sqrt2.times(sqrt3).times(sqrt2.times(sqrt3)).toRational()).isEqualTo(RationalNumber.of(6));
        assertThat(sum.reciprocal().doubleValue()).isCloseTo(1 / (Math.sqrt(2) + Math.sqrt(3)), within(1e-15));
        assertThat(sqrt2).isLessThan(sqrt3);
        assertThat(sqrt2.getStructure().compositum(sqrt3.getStructure())).isSameAs(sum.getStructure());
        assertThat(sqrt2.in(sum.getStructure()).doubleValue()).isCloseTo(Math.sqrt(2), within(1e-15));

        AlgebraicNumber cubeRootPlusSqrt3 = CUBE_ROOT.plus(sqrt3);
        assertThat(cubeRootPlusSqrt3.getStructure().getDegree()).isEqualTo(6);
        assertThat(cubeRootPlusSqrt3.doubleValue()).isCloseTo(Math.cbrt(2) + Math.sqrt(3), within(1e-15));

        AlgebraicNumber sqrt5 = root("x^2 - 5", 1);
        AlgebraicNumber three = sum.plus(sqrt5);
        assertThat(three.getStructure().getDegree()).isEqualTo(8);
        // √2 is known to be in it, via ℚ(√2 + √3)
        assertThat(three.plus(sqrt2).getStructure()).isSameAs(three.getStructure());
        assertThat(three.minus(sqrt2).minus(sqrt3).minus(sqrt5).isZero()).isTrue();
    }

    /**
     * If one field contains the other, that is the compositum.
     */
    @Test
    void compositumContainsOther() {
        AlgebraicNumber sqrt2 = root("x^2 - 2", 1);
        AlgebraicNumber fourthRoot2 = root("x^4 - 2", 1);
        assertThat(sqrt2.getStructure().compositum(fourthRoot2.getStructure())).isSameAs(fourthRoot2.getStructure());
        assertThat(sqrt2.plus(fourthRoot2)).isEqualTo(fourthRoot2.plus(fourthRoot2.times(fourthRoot2)));
        assertThat(sqrt2.in(fourthRoot2.getStructure())).hasToString("√2");
        // the negative square root of 2 is -α² too
        assertThat(root("x^2 - 2", 0).plus(fourthRoot2).getStructure()).isSameAs(fourthRoot2.getStructure());
        assertThat(root("x^2 - 2", 0)).isEqualTo(fourthRoot2.times(fourthRoot2).negation());
        assertThatThrownBy(() -> fourthRoot2.in(sqrt2.getStructure())).isInstanceOf(InvalidElementException.class);
    }

    @Property(tries = 50)
    void compositumOfRandomNumbers(@ForAll("elements") AlgebraicNumber a, @ForAll("squareRootOfThree") AlgebraicNumber b) {
        AlgebraicNumber sum = a.plus(b);
        assertThat(sum.minus(b)).isEqualTo(a);
        assertThat(sum.doubleValue()).isCloseTo(a.doubleValue() + b.doubleValue(), within(1e-12 * (1 + Math.abs(sum.doubleValue()))));
        AlgebraicNumber product = a.times(b);
        assertThat(product.doubleValue()).isCloseTo(a.doubleValue() * b.doubleValue(), within(1e-12 * (1 + Math.abs(product.doubleValue()))));
        if (!b.isZero()) {
            assertThat(product.dividedBy(b)).isEqualTo(a);
        }
    }

    @Provide
    Arbitrary<AlgebraicNumber> squareRootOfThree() {
        AlgebraicNumberField field = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.fromString("x^2 - 3"), 1);
        return Arbitraries.randomValue(field::nextRandom).dontShrink();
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

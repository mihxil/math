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
package org.meeuw.test.math.abstractalgebra.galois;

import java.util.List;
import java.util.stream.LongStream;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.galois.GaloisElement;
import org.meeuw.math.abstractalgebra.galois.GaloisField;
import org.meeuw.math.abstractalgebra.integers.ModuloField;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.InvalidStructureCreationException;
import org.meeuw.math.exceptions.NotCombinableException;
import org.meeuw.theories.abstractalgebra.FieldTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GaloisFieldTest {

    @Test
    void gf4() {
        GaloisField gf4 = GaloisField.GF4;
        assertThat(gf4).hasToString("GF(2²)");
        assertThat(gf4.getCardinality().getValue().longValue()).isEqualTo(4);
        assertThat(gf4.stream().map(GaloisElement::toString).toList()).containsExactly("0", "1", "α", "α + 1");
        GaloisElement alpha = gf4.alpha();
        assertThat(alpha.sqr()).isEqualTo(alpha.plus(gf4.one()));
        assertThat(alpha.reciprocal()).isEqualTo(alpha.plus(gf4.one()));
        // characteristic 2
        assertThat(alpha.plus(alpha)).isEqualTo(gf4.zero());
        assertThat(gf4.getDescription().orElseThrow().text()).contains("α² = α + 1");
    }

    /**
     * The first irreducible polynomial of degree 8 modulo 2 is the one of AES, so this is its field.
     *
     * @see <a href="https://csrc.nist.gov/pubs/fips/197/final">FIPS 197 (AES), 4.2: {57} • {83} = {c1}</a>
     */
    @Test
    void aes() {
        GaloisField aes = GaloisField.of(2, 8);
        assertThat(aes.getModulus()).containsExactly(1, 1, 0, 1, 1, 0, 0, 0, 1);
        assertThat(aes).isSameAs(GaloisField.of(2, 1, 1, 0, 1, 1, 0, 0, 0, 1));
        assertThat(aes.element(0x57).times(aes.element(0x83)).getIndex()).isEqualTo(0xc1);
        assertThat(aes.element(0x57).plus(aes.element(0x83)).getIndex()).isEqualTo(0xd4);
    }

    @Test
    void anotherModulus() {
        // x⁸ + x⁴ + x³ + x² + 1, which is used for Reed-Solomon codes
        GaloisField other = GaloisField.of(2, 1, 0, 1, 1, 1, 0, 0, 0, 1);
        assertThat(other).isNotSameAs(GaloisField.of(2, 8));
        assertThat(other.alpha().pow(8).getIndex()).isEqualTo(0x1d);
    }

    @Test
    void primeFieldIsModuloField() {
        GaloisField gf7 = GaloisField.of(7, 1);
        ModuloField z7 = ModuloField.of(7);
        assertThat(gf7).hasToString("GF(7)");
        for (int a = 0; a < 7; a++) {
            for (int b = 0; b < 7; b++) {
                assertThat(gf7.element(a).times(gf7.element(b)).getIndex())
                    .isEqualTo(z7.element(a).times(z7.element(b)).getValue());
            }
        }
    }

    @Test
    void everyElementButZeroHasAReciprocal() {
        GaloisField gf27 = GaloisField.of(3, 3);
        assertThat(gf27.stream()
            .filter(e -> !e.isZero())
            .allMatch(e -> e.times(e.reciprocal()).equals(gf27.one())))
            .isTrue();
        assertThatThrownBy(() -> gf27.zero().reciprocal()).isInstanceOf(DivisionByZeroException.class);
    }

    @Test
    void multiplicativeGroupIsCyclic() {
        // some element generates all q - 1 elements but zero
        GaloisField gf25 = GaloisField.of(5, 2);
        assertThat(gf25.stream()
            .filter(e -> !e.isZero())
            .anyMatch(e -> LongStream.range(1, 24).noneMatch(k -> e.pow(k).equals(gf25.one()))))
            .isTrue();
    }

    @Test
    void scalars() {
        GaloisField gf9 = GaloisField.of(3, 2);
        GaloisElement alpha = gf9.alpha();
        assertThat(alpha.times(4)).isEqualTo(alpha);
        assertThat(alpha.times(2).dividedBy(2)).isEqualTo(alpha);
        assertThatThrownBy(() -> alpha.dividedBy(3)).isInstanceOf(DivisionByZeroException.class);
    }

    @Test
    void fromString() {
        GaloisField gf9 = GaloisField.of(3, 2);
        GaloisElement e = gf9.newElement(1, 2);
        assertThat(e).hasToString("2α + 1");
        assertThat(gf9.fromString("2α + 1")).isEqualTo(e);
        assertThat(gf9.fromString("2x+1")).isEqualTo(e);
        assertThat(gf9.fromString("α^2")).isEqualTo(gf9.alpha().sqr());
        assertThat(gf9.fromString("α²")).isEqualTo(gf9.alpha().sqr());
        assertThat(gf9.isValid("β")).isFalse();
        assertThat(gf9.isValid("")).isFalse();
    }

    @Test
    void newElementReduces() {
        GaloisField gf4 = GaloisField.GF4;
        assertThat(gf4.newElement(0, 0, 1)).isEqualTo(gf4.alpha().sqr());
        assertThat(gf4.newElement(3, -1)).isEqualTo(gf4.fromString("α + 1"));
    }

    @Test
    void illegal() {
        assertThatThrownBy(() -> GaloisField.of(4, 2)).isInstanceOf(InvalidStructureCreationException.class);
        assertThatThrownBy(() -> GaloisField.of(2, 0)).isInstanceOf(InvalidStructureCreationException.class);
        assertThatThrownBy(() -> GaloisField.of(2, 64)).isInstanceOf(InvalidStructureCreationException.class);
        // x² + 1 = (x + 1)² modulo 2
        assertThatThrownBy(() -> GaloisField.of(2, 1, 0, 1)).isInstanceOf(InvalidStructureCreationException.class);
        // not monic
        assertThatThrownBy(() -> GaloisField.of(3, 1, 0, 2)).isInstanceOf(InvalidStructureCreationException.class);
    }

    @Test
    void differentFields() {
        assertThatThrownBy(() -> GaloisField.GF4.one().plus(GaloisField.of(2, 3).one()))
            .isInstanceOf(NotCombinableException.class);
    }

    abstract static class AbstractTest implements FieldTheory<GaloisElement> {
        final GaloisField structure;

        AbstractTest(GaloisField structure) {
            this.structure = structure;
        }

        @Override
        @Provide
        public Arbitrary<GaloisElement> elements() {
            return Arbitraries.longs()
                .between(0, structure.getQ() - 1)
                .map(structure::element)
                .edgeCases(config -> {
                    config.add(structure.zero());
                    config.add(structure.one());
                    config.add(structure.alpha());
                })
                .injectDuplicates(0.1);
        }
    }

    static class GF4Test extends AbstractTest {
        GF4Test() {
            super(GaloisField.GF4);
        }
    }

    static class GF9Test extends AbstractTest {
        GF9Test() {
            super(GaloisField.of(3, 2));
        }
    }

    static class GF256Test extends AbstractTest {
        GF256Test() {
            super(GaloisField.of(2, 8));
        }
    }

    static class GF125Test extends AbstractTest {
        GF125Test() {
            super(GaloisField.of(5, 3));
        }
    }

    static class GF7Test extends AbstractTest {
        GF7Test() {
            super(GaloisField.of(7, 1));
        }
    }

    @Test
    void firstModuli() {
        assertThat(List.of(
            GaloisField.of(2, 3).getModulus(),
            GaloisField.of(3, 2).getModulus()
        )).containsExactly(
            new int[]{1, 1, 0, 1}, // x³ + x + 1
            new int[]{1, 0, 1}     // x² + 1
        );
    }
}

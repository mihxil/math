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
package org.meeuw.test.math.shapes.dim2;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

class AnnulusTest implements FigureTheory<RealNumber, RealNumber, Annulus<RealNumber, RealNumber>> {

    @Test
    void values() {
        Annulus<RealNumber, RealNumber> annulus = new Annulus<>(element(2), element(1));
        assertThatAlgebraically(annulus.area()).isEqTo(element(3 * Math.PI));
        assertThatAlgebraically(annulus.perimeter()).isEqTo(element(6 * Math.PI));
        assertThat(annulus.outline().paths()).hasSize(2);
    }

    @Test
    void noHole() {
        assertThatThrownBy(() -> new Annulus<>(element(1), element(2))).isInstanceOf(IllegalArgumentException.class);
    }


    @Override
    public Arbitrary<Annulus<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().between(0.05, 0.95))
            .as((r, t) -> new Annulus<>(element(r), element(r * t)));
    }
}

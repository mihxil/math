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

class ReuleauxTriangleTest implements FigureTheory<RealNumber, RealNumber, ReuleauxTriangle<RealNumber, RealNumber>> {

    @Test
    void values() {
        ReuleauxTriangle<RealNumber, RealNumber> reuleaux = new ReuleauxTriangle<>(element(1));
        assertThatAlgebraically(reuleaux.area()).isEqTo(element((Math.PI - Math.sqrt(3)) / 2));
        assertThatAlgebraically(reuleaux.perimeter()).isEqTo(element(Math.PI));
        // as wide in every direction: also from left to right
        assertThatAlgebraically(reuleaux.circumscribedRectangle().shape().width()).isEqTo(element(1));
        assertThatAlgebraically(reuleaux.circumscribedRectangle().shape().height()).isEqTo(element(1));
    }

    @Property
    void constantWidth(@ForAll(DATAPOINTS) ReuleauxTriangle<RealNumber, RealNumber> reuleaux) {
        var rectangle = reuleaux.circumscribedRectangle().shape();
        assertThatAlgebraically(rectangle.width()).isEqTo(reuleaux.width());
        assertThatAlgebraically(rectangle.height()).isEqTo(reuleaux.width());
    }


    @Override
    public Arbitrary<ReuleauxTriangle<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((s, angle) -> new ReuleauxTriangle<>(element(s), angle));
    }
}

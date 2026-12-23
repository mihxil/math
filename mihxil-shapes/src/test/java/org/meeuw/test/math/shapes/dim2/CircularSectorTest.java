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

class CircularSectorTest implements FigureTheory<RealNumber, RealNumber, CircularSector<RealNumber, RealNumber>> {

    @Test
    void quarter() {
        CircularSector<RealNumber, RealNumber> quarter = new CircularSector<>(element(2), Angle.degrees(90));
        assertThatAlgebraically(quarter.area()).isEqTo(element(Math.PI));
        assertThatAlgebraically(quarter.perimeter()).isEqTo(element(Math.PI + 4));
        assertThatAlgebraically(quarter.circumscribedRectangle().shape().width()).isEqTo(element(2 * Math.sqrt(2)));
    }


    @Override
    public Arbitrary<CircularSector<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.integers().between(1, 359).map(Angle::degrees), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((r, theta, angle) -> new CircularSector<>(element(r), theta, angle));
    }
}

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

class StadiumTest implements FigureTheory<RealNumber, RealNumber, Stadium<RealNumber, RealNumber>> {

    @Test
    void values() {
        Stadium<RealNumber, RealNumber> stadium = new Stadium<>(element(1), element(2));
        assertThatAlgebraically(stadium.area()).isEqTo(element(Math.PI + 4));
        assertThatAlgebraically(stadium.perimeter()).isEqTo(element(2 * Math.PI + 4));
        assertThatAlgebraically(stadium.circumscribedRectangle().shape().width()).isEqTo(element(4));
        assertThatAlgebraically(stadium.circumscribedRectangle().shape().height()).isEqTo(element(2));
    }

    @Test
    void circle() {
        Stadium<RealNumber, RealNumber> stadium = new Stadium<>(element(1), element(0));
        assertThatAlgebraically(stadium.area()).isEqTo(new Circle<>(element(1)).area());
    }


    @Override
    public Arbitrary<Stadium<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((r, a, angle) -> new Stadium<>(element(r), element(a), angle));
    }
}

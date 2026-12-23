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

class ParallelogramTest implements FigureTheory<RealNumber, RealNumber, Parallelogram<RealNumber, RealNumber>> {

    @Test
    void values() {
        Parallelogram<RealNumber, RealNumber> parallelogram = new Parallelogram<>(element(4), element(3), element(4));
        assertThatAlgebraically(parallelogram.area()).isEqTo(element(12));
        assertThatAlgebraically(parallelogram.perimeter()).isEqTo(element(18));
    }

    @Property
    void areaIsShoelaceOfVertices(@ForAll(DATAPOINTS) Parallelogram<RealNumber, RealNumber> figure) {
        assertThatAlgebraically(new ConvexPolygon<>(figure.vertices().toList()).area()).isEqTo(figure.area());
    }


    @Override
    public Arbitrary<Parallelogram<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(-100, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((a, h, d, angle) -> new Parallelogram<>(element(a), element(h), element(d), angle));
    }
}

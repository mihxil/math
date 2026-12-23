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

class KiteTest implements FigureTheory<RealNumber, RealNumber, Kite<RealNumber, RealNumber>> {

    @Test
    void values() {
        Kite<RealNumber, RealNumber> kite = new Kite<>(element(3), element(8), element(8));
        assertThatAlgebraically(kite.area()).isEqTo(element(44));
        assertThatAlgebraically(kite.perimeter()).isEqTo(element(2 * (5 + Math.sqrt(80))));
    }

    @Property
    void areaIsShoelaceOfVertices(@ForAll(DATAPOINTS) Kite<RealNumber, RealNumber> figure) {
        assertThatAlgebraically(new ConvexPolygon<>(figure.vertices().toList()).area()).isEqTo(figure.area());
    }


    @Override
    public Arbitrary<Kite<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((p1, p2, q, angle) -> new Kite<>(element(p1), element(p2), element(q), angle));
    }
}

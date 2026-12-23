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

class TrapezoidTest implements FigureTheory<RealNumber, RealNumber, Trapezoid<RealNumber, RealNumber>> {

    @Test
    void isosceles() {
        Trapezoid<RealNumber, RealNumber> trapezoid = Trapezoid.isosceles(element(10), element(4), element(4));
        assertThatAlgebraically(trapezoid.area()).isEqTo(element(28));
        assertThatAlgebraically(trapezoid.perimeter()).isEqTo(element(24));
    }

    @Property
    void areaIsShoelaceOfVertices(@ForAll(DATAPOINTS) Trapezoid<RealNumber, RealNumber> figure) {
        assertThatAlgebraically(new ConvexPolygon<>(figure.vertices().toList()).area()).isEqTo(figure.area());
    }


    @Override
    public Arbitrary<Trapezoid<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(-100, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((a, b, h, d, angle) -> new Trapezoid<>(element(a), element(b), element(h), element(d), angle));
    }
}

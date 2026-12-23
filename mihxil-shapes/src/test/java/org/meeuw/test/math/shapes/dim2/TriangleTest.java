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

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

class TriangleTest implements FigureTheory<RealNumber, RealNumber, Triangle<RealNumber, RealNumber>> {

    @Test
    void rightTriangle() {
        Triangle<RealNumber, RealNumber> triangle = new Triangle<>(element(3), element(4), element(5));
        assertThatAlgebraically(triangle.area()).isEqTo(element(6));
        assertThatAlgebraically(triangle.perimeter()).isEqTo(element(12));
        assertThatAlgebraically(triangle.circumradius()).isEqTo(element(2.5));
    }

    @Test
    void noTriangle() {
        assertThatThrownBy(() -> new Triangle<>(element(1), element(2), element(4))).isInstanceOf(IllegalArgumentException.class);
        // exactly on a line
        assertThatThrownBy(() -> new Triangle<>(RationalNumber.of(1), RationalNumber.of(2), RationalNumber.of(3))).isInstanceOf(IllegalArgumentException.class);
    }

    @Property
    void verticesAreOnCircumscribedCircle(@ForAll(DATAPOINTS) Triangle<RealNumber, RealNumber> triangle) {
        triangle.vertices().forEach(v -> assertThatAlgebraically(v.abs()).isEqTo(triangle.circumradius()));
    }

    @Property
    void sidesOfVertices(@ForAll(DATAPOINTS) Triangle<RealNumber, RealNumber> triangle) {
        var v = triangle.vertices().toList();
        assertThatAlgebraically(v.get(1).minus(v.get(0)).abs()).isEqTo(triangle.c());
        assertThatAlgebraically(v.get(2).minus(v.get(1)).abs()).isEqTo(triangle.a());
        assertThatAlgebraically(v.get(0).minus(v.get(2)).abs()).isEqTo(triangle.b());
    }

    @Property
    void areaIsShoelaceOfVertices(@ForAll(DATAPOINTS) Triangle<RealNumber, RealNumber> figure) {
        assertThatAlgebraically(new ConvexPolygon<>(figure.vertices().toList()).area()).isEqTo(figure.area());
    }


    @Override
    public Arbitrary<Triangle<RealNumber, RealNumber>> datapoints() {
        return Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.doubles().between(0.05, 0.95), Arbitraries.integers().between(0, 359).map(Angle::degrees))
            .as((a, b, t, angle) -> new Triangle<>(element(a), element(b), element(Math.abs(a - b) + t * (a + b - Math.abs(a - b))), angle));
    }
}

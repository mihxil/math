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
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

class ConvexPolygonTest implements FigureTheory<RealNumber, RealNumber, ConvexPolygon<RealNumber, RealNumber>> {

    @Test
    void square() {
        ConvexPolygon<RealNumber, RealNumber> square = ConvexPolygon.of(
            FieldVector2.of(0, 0), FieldVector2.of(1, 0), FieldVector2.of(0.5, 0.5), FieldVector2.of(1, 1), FieldVector2.of(0, 1), FieldVector2.of(0.5, 1));
        assertThat(square.numberOfEdges()).isEqualTo(4);
        assertThatAlgebraically(square.area()).isEqTo(element(1));
        assertThatAlgebraically(square.perimeter()).isEqTo(element(4));
    }

    @Test
    void onALine() {
        assertThatThrownBy(() -> ConvexPolygon.of(FieldVector2.of(0, 0), FieldVector2.of(1, 1), FieldVector2.of(2, 2)))
            .isInstanceOf(IllegalArgumentException.class);
    }


    @Override
    public Arbitrary<ConvexPolygon<RealNumber, RealNumber>> datapoints() {
        return Arbitraries.doubles().ofScale(3).between(-100, 100).list().ofSize(2).map(l -> FieldVector2.of(l.get(0), l.get(1)))
            .list().ofMinSize(3).ofMaxSize(12)
            .filter(points -> {
                try {
                    new ConvexPolygon<>(points);
                    return true;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            })
            .map(ConvexPolygon::new);
    }
}

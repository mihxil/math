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
package org.meeuw.test.math.shapes.dim3;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.*;

class FaceTest {

    static Stream<Polyhedron<?, ?>> polyhedra() {
        return Stream.concat(
            Stream.of(RectangularCuboid.of(2, 3, 4)),
            Stream.of(PlatonicSolidEnum.values()).map(type -> new PlatonicSolid<>(type, RealNumber.of(2.0)))
        );
    }

    @ParameterizedTest
    @MethodSource("polyhedra")
    void faces(Polyhedron<?, ?> polyhedron) {
        check(polyhedron);
    }

    private <C extends org.meeuw.math.abstractalgebra.CompleteScalarFieldElement<C>> void check(Polyhedron<?, C> polyhedron) {
        List<Face<C, C>> faces = polyhedron.faces().toList();
        List<Edge<C, C>> edges = polyhedron.edges().toList();
        assertThat(faces).hasSize(polyhedron.numberOfFaces());
        int vertexCount = 0;
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> vertices = face.vertices();
            vertexCount += vertices.size();
            FieldVector3<C, C> first = vertices.get(0);
            // the polyhedra are centered at the origin, so the normal points away from it
            assertThat(face.normal().dot(first).doubleValue()).isPositive();
            for (int i = 0; i < vertices.size(); i++) {
                FieldVector3<C, C> v = vertices.get(i);
                FieldVector3<C, C> next = vertices.get((i + 1) % vertices.size());
                // flat
                assertThat(face.normal().dot(v.minus(first)).doubleValue()).isCloseTo(0, within(1e-9));
                // in order around the face: consecutive vertices are joined by an edge
                assertThat(edges).anySatisfy(edge -> assertThat(
                    close(edge.from(), v) && close(edge.to(), next) || close(edge.from(), next) && close(edge.to(), v)).isTrue());
                // counterclockwise seen from outside: the turn agrees with the normal
                FieldVector3<C, C> afterNext = vertices.get((i + 2) % vertices.size());
                assertThat(next.minus(v).cross(afterNext.minus(next)).dot(face.normal()).doubleValue()).isPositive();
            }
        }
        // every edge is on two faces, and every face has as many edges as vertices
        assertThat(vertexCount).isEqualTo(2 * polyhedron.numberOfEdges());
    }

    static boolean close(FieldVector3<?, ?> a, FieldVector3<?, ?> b) {
        double distance = 0;
        for (int i = 0; i < 3; i++) {
            distance += Math.abs(a.get(i).doubleValue() - b.get(i).doubleValue());
        }
        return distance < 1e-9;
    }

    @Test
    void validation() {
        FieldVector3<RationalNumber, BigDecimalElement> o = FieldVector3.of(RationalNumber.ZERO, RationalNumber.ZERO, RationalNumber.ZERO);
        assertThatThrownBy(() -> new Face<>(List.of(o, o), o)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Face<>(null, o)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Face<>(List.of(o, o, o), null)).isInstanceOf(NullPointerException.class);
    }
}

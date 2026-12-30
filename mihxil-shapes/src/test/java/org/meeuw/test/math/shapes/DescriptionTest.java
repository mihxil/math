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
package org.meeuw.test.math.shapes;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;

class DescriptionTest {

    static Stream<Shape<?, ?, ?, ?>> shapes() {
        RealNumber one = RealNumber.of(1.0);
        return Stream.of(
            Stream.<Shape<?, ?, ?, ?>>of(
                new Circle<>(one),
                new Ellipse<>(one, RealNumber.of(2.0)),
                new Rectangle<>(one, one),
                new RegularPolygon<>(5, one),
                new RectangularCuboid<>(one, one, one),
                new Prism<>(5, one, one),
                new Antiprism<>(5, one),
                new Pyramid<>(5, one, one),
                new Sphere<>(one),
                new Cylinder<>(one, one),
                new Cone<>(one, one),
                new Bipyramid<>(5, one, one),
                new Trapezohedron<>(5, one),
                new Frustum<>(5, one, RealNumber.of(0.5), one),
                new ConicalFrustum<>(one, RealNumber.of(0.5), one),
                ConvexPolyhedron.of(
                    FieldVector3.of(0.0, 0.0, 0.0),
                    FieldVector3.of(1.0, 0.0, 0.0),
                    FieldVector3.of(0.0, 1.0, 0.0),
                    FieldVector3.of(0.0, 0.0, 1.0))
            ),
            Stream.of(PlatonicSolidEnum.values()).map(type -> new PlatonicSolid<>(type, one)),
            Stream.of(ArchimedeanSolidEnum.values()).map(type -> new ArchimedeanSolid<>(type, one)),
            Stream.of(CatalanSolidEnum.values()).map(type -> new CatalanSolid<>(type, one))
        ).flatMap(s -> s);
    }

    /**
     * Every shape has a name, and a link to a page about it.
     */
    @ParameterizedTest
    @MethodSource("shapes")
    void hasALink(Shape<?, ?, ?, ?> shape) {
        Description description = shape.getDescription();
        assertThat(description.text()).isNotBlank();
        assertThat(description.links()).isNotEmpty();
        // its own page first; then e.g. Visual Polyhedra, for the formulas of the Catalan solids
        assertThat(description.links().get(0).url()).startsWith("https://en.wikipedia.org/wiki/");
        assertThat(description.links()).allSatisfy(link -> assertThat(link.url()).startsWith("https://"));
    }

    @Test
    void ownPageFirst() {
        Description description = new CatalanSolid<>(CatalanSolidEnum.RHOMBIC_DODECAHEDRON, RealNumber.of(1.0)).getDescription();
        assertThat(description.text()).isEqualTo("Rhombic dodecahedron");
        assertThat(description.links().stream().map(Link::url)).containsExactly(
            "https://en.wikipedia.org/wiki/Rhombic_dodecahedron",
            "https://dmccooey.com/polyhedra/RhombicDodecahedron.html",
            "https://en.wikipedia.org/wiki/Catalan_solid");
    }

    @Test
    void nameOfTheClass() {
        assertThat(new RegularPolygon<>(5, RealNumber.of(1.0)).getDescription().text()).isEqualTo("Regular polygon");
        assertThat(new RectangularCuboid<>(RealNumber.of(1.0), RealNumber.of(1.0), RealNumber.of(1.0)).getDescription().text())
            .isEqualTo("Rectangular cuboid");
    }
}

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

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;

/**
 * Shapes follow the convention of elements: {@code equals} is {@code strictlyEquals}, or {@code eq} with loose equals.
 */
class ShapeEqualsTest {

    // equal within their uncertainties, but not strictly
    final RealNumber one = DoubleElement.of(1, 0.1);
    final RealNumber almostOne = DoubleElement.of(1.01, 0.1);

    @Test
    void strictByDefault() {
        assertThat(new Sphere<>(one)).isEqualTo(new Sphere<>(one));
        assertThat(new Sphere<>(one)).isNotEqualTo(new Sphere<>(almostOne));
        assertThat(new Circle<>(one)).isNotEqualTo(new Circle<>(almostOne));
        assertThat(new RectangularCuboid<>(one, one, one)).isNotEqualTo(new RectangularCuboid<>(one, one, almostOne));
    }

    @Test
    void looseEquals() {
        withLooseEquals(() -> {
            assertThat(new Sphere<>(one)).isEqualTo(new Sphere<>(almostOne)).hasSameHashCodeAs(new Sphere<>(almostOne));
            assertThat(new Circle<>(one)).isEqualTo(new Circle<>(almostOne));
            assertThat(new RectangularCuboid<>(one, one, one)).isEqualTo(new RectangularCuboid<>(one, one, almostOne));
            assertThat(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, one)).isEqualTo(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, almostOne));
        });
    }

    @Test
    void differentShapesAreNotEqual() {
        withLooseEquals(() -> {
            assertThat(new Sphere<>(one)).isNotEqualTo(new Circle<>(one));
            assertThat(new Sphere<>(one)).isNotEqualTo(null);
            assertThat(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, one)).isNotEqualTo(new PlatonicSolid<>(PlatonicSolidEnum.OCTAHEDRON, one));
            assertThat(new RectangularCuboid<>(one, one, one)).isNotEqualTo(new RectangularCuboid<>(one, almostOne.times(2), one));
        });
    }

    @Test
    void exactShapes() {
        RectangularCuboid<RationalNumber, ?> cuboid = RectangularCuboid.of(2, 3, 4);

        assertThat(cuboid).isEqualTo(RectangularCuboid.of(2, 3, 4)).hasSameHashCodeAs(RectangularCuboid.of(2, 3, 4));
        assertThat(cuboid).isNotEqualTo(RectangularCuboid.of(2, 4, 3));
    }

    @Test
    void regularPolygonsWithAnotherNumberOfSides() {
        assertThat(new RegularPolygon<>(5, one)).isNotEqualTo(new RegularPolygon<>(6, one));
        assertThat(new RegularPolygon<>(5, one).strictlyEquals(new RegularPolygon<>(6, one))).isFalse();
    }

    @Test
    void ellipsesWithAnotherAngle() {
        withLooseEquals(() ->
            assertThat(LocatedFigure.atOrigin(new Ellipse<>(one, almostOne.times(2)), Angle.degrees(30))).isNotEqualTo(LocatedFigure.atOrigin(new Ellipse<>(one, almostOne.times(2)), Angle.degrees(60)))
        );
    }
}

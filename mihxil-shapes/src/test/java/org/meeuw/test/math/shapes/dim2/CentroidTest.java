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

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

/**
 * The centroids of figures, compared with the formulas of
 * <a href="https://en.wikipedia.org/wiki/List_of_centroids">Wikipedia: List of centroids</a>.
 */
class CentroidTest {

    private static final double DELTA = 1e-9;

    /**
     * The centroid of a triangle is the average of its vertices.
     */
    @Test
    void triangle() {
        Triangle<RealNumber, RealNumber> triangle = new Triangle<>(element(3), element(4), element(5));
        double x = triangle.vertices().mapToDouble(v -> v.getX().doubleValue()).average().orElseThrow();
        double y = triangle.vertices().mapToDouble(v -> v.getY().doubleValue()).average().orElseThrow();
        assertCentroid(triangle.centroid(), x, y);
    }

    /**
     * A trapezoid with a base of 4, a top of 2 and a height of 3: the centroid is {@code h (b + 2t) / (3 (b + t))} = 4/3
     * above the base, from the bottom of the rectangle around it, at {@code y = 3/2}.
     */
    @Test
    void trapezoid() {
        Trapezoid<RealNumber, RealNumber> trapezoid = Trapezoid.isosceles(element(4), element(2), element(3));
        assertCentroid(trapezoid.centroid(), 0, 1.5 - 4d / 3);
    }

    /**
     * {@code 2 r sin α / 3α} from the center, with {@code α} half the angle, along the line in its middle.
     */
    @Test
    void circularSector() {
        for (int degrees : new int[]{30, 90, 180, 270}) {
            CircularSector<RealNumber, RealNumber> sector = new CircularSector<>(element(2), Angle.degrees(degrees));
            double alpha = Math.toRadians(degrees) / 2;
            assertCentroid(sector.centroid(), 0, -2 * 2 * Math.sin(alpha) / (3 * alpha));
        }
    }

    /**
     * {@code 4 r sin³ α / 3 (2α − sin 2α)} from the center of the circle, with {@code α} half the angle.
     */
    @Test
    void circularSegment() {
        for (int degrees : new int[]{30, 90, 180, 270}) {
            CircularSegment<RealNumber, RealNumber> segment = new CircularSegment<>(element(2), Angle.degrees(degrees));
            double alpha = Math.toRadians(degrees) / 2;
            assertCentroid(segment.centroid(), 0, -4 * 2 * Math.pow(Math.sin(alpha), 3) / (3 * (2 * alpha - Math.sin(2 * alpha))));
        }
    }

    /**
     * Figures symmetric around their origin.
     */
    @Test
    void symmetric() {
        assertCentroid(new Circle<>(element(2)).centroid(), 0, 0);
        assertCentroid(new Annulus<>(element(2), element(1)).centroid(), 0, 0);
        assertCentroid(new Stadium<>(element(2), element(1)).centroid(), 0, 0);
        assertCentroid(new ReuleauxTriangle<>(element(2)).centroid(), 0, 0);
        assertCentroid(new RegularPolygon<>(5, element(2)).centroid(), 0, 0);
        assertCentroid(new Rectangle<>(element(3), element(2)).centroid(), 0, 0);
    }

    /**
     * Turned around its centroid, a figure's centroid stays where it is, and the rest turns around it.
     */
    @Test
    void rotateAroundCentroid() {
        LocatedFigure<RealNumber, RealNumber, Triangle<RealNumber, RealNumber>> located =
            new LocatedFigure<>(new Triangle<>(element(3), element(4), element(5)), FieldVector2.of(element(10), element(20)), Angle.degrees(30));
        LocatedFigure<RealNumber, RealNumber, Triangle<RealNumber, RealNumber>> turned = located.rotate(Angle.degrees(90), located.shape().centroid());
        assertCentroid(turned.centroid(), located.centroid().getX().doubleValue(), located.centroid().getY().doubleValue());
        assertThat(turned.angle().degrees().doubleValue()).isCloseTo(120, within(DELTA));
        // and around its origin, the location stays
        assertThat(located.rotate(Angle.degrees(90)).location()).isEqualTo(located.location());
    }

    private static void assertCentroid(FieldVector2<RealNumber, RealNumber> centroid, double x, double y) {
        assertThat(centroid.getX().doubleValue()).as("x of " + centroid).isCloseTo(x, within(DELTA));
        assertThat(centroid.getY().doubleValue()).as("y of " + centroid).isCloseTo(y, within(DELTA));
    }
}

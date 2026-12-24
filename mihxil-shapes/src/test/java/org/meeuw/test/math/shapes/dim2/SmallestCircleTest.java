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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

/**
 * The circumscribed circle of a figure is the smallest circle around it.
 */
class SmallestCircleTest {

    /**
     * Compared to trying all circles on two of the points, and through three, for random points.
     */
    @Test
    void aroundRandomPoints() {
        Random random = new Random(1);
        for (int n = 1; n <= 12; n++) {
            for (int attempt = 0; attempt < 20; attempt++) {
                List<FieldVector2<RealNumber, RealNumber>> points = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    points.add(FieldVector2.of(random.nextGaussian() * 10, random.nextGaussian() * 5));
                }
                LocatedFigure<RealNumber, RealNumber, Circle<RealNumber, RealNumber>> circle = Circle.around(points.stream());
                assertThat(circle.shape().radius().doubleValue()).isCloseTo(bruteForce(points), within(1e-6));
            }
        }
    }

    /**
     * The smallest radius of a circle on two of the points, or through three, that contains them all.
     */
    private static double bruteForce(List<FieldVector2<RealNumber, RealNumber>> points) {
        double[][] p = points.stream().map(v -> new double[]{v.getX().doubleValue(), v.getY().doubleValue()}).toArray(double[][]::new);
        if (p.length == 1) {
            return 0;
        }
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                double[] center = {(p[i][0] + p[j][0]) / 2, (p[i][1] + p[j][1]) / 2};
                best = Math.min(best, containing(p, center, Math.hypot(p[i][0] - center[0], p[i][1] - center[1])));
                for (int k = j + 1; k < p.length; k++) {
                    double ax = p[i][0] - p[k][0], ay = p[i][1] - p[k][1], bx = p[j][0] - p[k][0], by = p[j][1] - p[k][1];
                    double d = 2 * (ax * by - ay * bx);
                    if (Math.abs(d) < 1e-12) {
                        continue;
                    }
                    double ux = (by * (ax * ax + ay * ay) - ay * (bx * bx + by * by)) / d;
                    double uy = (ax * (bx * bx + by * by) - bx * (ax * ax + ay * ay)) / d;
                    best = Math.min(best, containing(p, new double[]{p[k][0] + ux, p[k][1] + uy}, Math.hypot(ux, uy)));
                }
            }
        }
        return best;
    }

    private static double containing(double[][] p, double[] center, double radius) {
        for (double[] q : p) {
            if (Math.hypot(q[0] - center[0], q[1] - center[1]) > radius + 1e-9) {
                return Double.POSITIVE_INFINITY;
            }
        }
        return radius;
    }

    /**
     * An obtuse triangle has its longest side as diameter, and the circle through its vertices is larger.
     */
    @Test
    void obtuseTriangle() {
        Triangle<RealNumber, RealNumber> triangle = new Triangle<>(element(3), element(3), element(5));
        assertThat(triangle.circumscribedCircle().shape().radius().doubleValue()).isCloseTo(2.5, within(1e-9));
        assertThat(triangle.circumradius().doubleValue()).isGreaterThan(2.5);
        // and for one that is not obtuse, they are the same
        Triangle<RealNumber, RealNumber> acute = new Triangle<>(element(4), element(4), element(5));
        assertThat(acute.circumscribedCircle().shape().radius().doubleValue()).isCloseTo(acute.circumradius().doubleValue(), within(1e-9));
    }

    /**
     * A sector up to a right angle is in the circle through its center and the ends of its arc, up to half a circle in
     * the one on its chord, and beyond that in the circle it is part of.
     */
    @Test
    void sector() {
        // r / (2 cos(θ/2))
        assertThat(new CircularSector<>(element(1), Angle.degrees(60)).circumscribedCircle().shape().radius().doubleValue())
            .isCloseTo(1 / (2 * Math.cos(Math.toRadians(30))), within(1e-9));
        // r sin(θ/2)
        assertThat(new CircularSector<>(element(1), Angle.degrees(120)).circumscribedCircle().shape().radius().doubleValue())
            .isCloseTo(Math.sin(Math.toRadians(60)), within(1e-9));
        assertThat(new CircularSector<>(element(1), Angle.degrees(270)).circumscribedCircle().shape().radius().doubleValue())
            .isCloseTo(1, within(1e-9));
    }

    @Test
    void segment() {
        assertThat(new CircularSegment<>(element(1), Angle.degrees(120)).circumscribedCircle().shape().radius().doubleValue())
            .isCloseTo(Math.sin(Math.toRadians(60)), within(1e-9));
        assertThat(new CircularSegment<>(element(1), Angle.degrees(270)).circumscribedCircle().shape().radius().doubleValue())
            .isCloseTo(1, within(1e-9));
    }
}

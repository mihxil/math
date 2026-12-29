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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.DoubleUtils.*;

/**
 * The circumscribed sphere of a solid is the smallest sphere around it.
 */
class SmallestSphereTest {

    /**
     * Compared to trying all spheres on two of the points, and through three or four, for random points.
     */
    @Test
    void aroundRandomPoints() {
        Random random = new Random(1);
        for (int n = 1; n <= 9; n++) {
            for (int attempt = 0; attempt < 10; attempt++) {
                List<FieldVector3<RealNumber, RealNumber>> points = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    points.add(FieldVector3.of(random.nextGaussian() * 10, random.nextGaussian() * 5, random.nextGaussian() * 3));
                }
                LocatedSolid<RealNumber, RealNumber, Sphere<RealNumber, RealNumber>> sphere = Sphere.around(points.stream());
                assertThat(sphere.shape().radius().doubleValue()).isCloseTo(bruteForce(points), within(1e-6));
            }
        }
    }

    /**
     * The smallest radius of a sphere on two of the points, or through three or four, that contains them all.
     */
    private static double bruteForce(List<FieldVector3<RealNumber, RealNumber>> points) {
        double[][] p = points.stream().map(v -> new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()}).toArray(double[][]::new);
        if (p.length == 1) {
            return 0;
        }
        double best = Double.POSITIVE_INFINITY;
        int n = p.length;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                best = Math.min(best, containing(p, midpoint(p[i], p[j]), distance(p[i], midpoint(p[i], p[j]))));
                for (int k = j + 1; k < n; k++) {
                    double[] a = minus(p[i], p[k]), b = minus(p[j], p[k]), axb = cross(a, b);
                    double den = 2 * dot(axb, axb);
                    if (den > 1e-12) {
                        double[] u = cross(minus(times(b, dot(a, a)), times(a, dot(b, b))), axb);
                        double[] c = plus(p[k], times(u, 1 / den));
                        best = Math.min(best, containing(p, c, distance(c, p[k])));
                    }
                    for (int l = k + 1; l < n; l++) {
                        double[] r1 = minus(p[j], p[i]), r2 = minus(p[k], p[i]), r3 = minus(p[l], p[i]);
                        double det = dot(r1, cross(r2, r3));
                        if (Math.abs(det) < 1e-12) {
                            continue;
                        }
                        double[] o = times(plus(plus(times(cross(r2, r3), dot(r1, r1)), times(cross(r3, r1), dot(r2, r2))), times(cross(r1, r2), dot(r3, r3))), 1 / (2 * det));
                        double[] c = plus(p[i], o);
                        best = Math.min(best, containing(p, c, distance(c, p[i])));
                    }
                }
            }
        }
        return best;
    }

    private static double containing(double[][] p, double[] center, double radius) {
        for (double[] q : p) {
            if (distance(q, center) > radius + 1e-9) {
                return Double.POSITIVE_INFINITY;
            }
        }
        return radius;
    }
}

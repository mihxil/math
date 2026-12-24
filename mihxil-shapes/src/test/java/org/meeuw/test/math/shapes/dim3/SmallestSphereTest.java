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
                best = Math.min(best, containing(p, mid(p[i], p[j]), dist(p[i], mid(p[i], p[j]))));
                for (int k = j + 1; k < n; k++) {
                    double[] a = sub(p[i], p[k]), b = sub(p[j], p[k]), axb = cross(a, b);
                    double den = 2 * dot(axb, axb);
                    if (den > 1e-12) {
                        double[] u = cross(sub(mul(b, dot(a, a)), mul(a, dot(b, b))), axb);
                        double[] c = add(p[k], mul(u, 1 / den));
                        best = Math.min(best, containing(p, c, dist(c, p[k])));
                    }
                    for (int l = k + 1; l < n; l++) {
                        double[] r1 = sub(p[j], p[i]), r2 = sub(p[k], p[i]), r3 = sub(p[l], p[i]);
                        double det = dot(r1, cross(r2, r3));
                        if (Math.abs(det) < 1e-12) {
                            continue;
                        }
                        double[] o = mul(add(add(mul(cross(r2, r3), dot(r1, r1)), mul(cross(r3, r1), dot(r2, r2))), mul(cross(r1, r2), dot(r3, r3))), 1 / (2 * det));
                        double[] c = add(p[i], o);
                        best = Math.min(best, containing(p, c, dist(c, p[i])));
                    }
                }
            }
        }
        return best;
    }

    private static double containing(double[][] p, double[] center, double radius) {
        for (double[] q : p) {
            if (dist(q, center) > radius + 1e-9) {
                return Double.POSITIVE_INFINITY;
            }
        }
        return radius;
    }

    private static double[] mid(double[] p, double[] q) {
        return mul(add(p, q), 0.5);
    }

    private static double dist(double[] p, double[] q) {
        double[] d = sub(p, q);
        return Math.sqrt(dot(d, d));
    }

    private static double[] sub(double[] p, double[] q) {
        return new double[]{p[0] - q[0], p[1] - q[1], p[2] - q[2]};
    }

    private static double[] add(double[] p, double[] q) {
        return new double[]{p[0] + q[0], p[1] + q[1], p[2] + q[2]};
    }

    private static double[] mul(double[] p, double f) {
        return new double[]{p[0] * f, p[1] * f, p[2] * f};
    }

    private static double dot(double[] p, double[] q) {
        return p[0] * q[0] + p[1] * q[1] + p[2] * q[2];
    }

    private static double[] cross(double[] p, double[] q) {
        return new double[]{p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]};
    }
}

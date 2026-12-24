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
package org.meeuw.math.shapes.dim3;

import java.util.*;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

/**
 * The smallest sphere around points in space. It is determined by at most four of them, on it. Which ones is found
 * with Welzl's algorithm, like the smallest circle in the plane, in doubles, in an order that is shuffled (with a fixed
 * seed, so that it is always the same). The sphere itself is then calculated from those points, in their own field.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Bounding_sphere#Linear_programming">Wikipedia: Bounding sphere, Linear programming</a>
 * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem#Welzl's_algorithm">Wikipedia: Smallest-circle problem, Welzl's algorithm</a>
 * @since 1.1
 */
final class SmallestSphere {

    /**
     * How far, relative to the radius, a point may be outside a sphere and still count as on it: for rounding.
     */
    private static final double TOLERANCE = 1e-9;

    private SmallestSphere() {
    }

    /**
     * A sphere in doubles, and the points that determine it.
     */
    private record Candidate(double[] center, double radius, int[] on) {

        boolean contains(double[] p) {
            return distance(p, center) <= radius + TOLERANCE * Math.max(1, radius);
        }
    }

    /**
     * @param points at least one point
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, Sphere<C, C>> around(List<FieldVector3<C, C>> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("There is no sphere around no points");
        }
        return exact(points, on(points));
    }

    /**
     * Which points determine the smallest sphere around them, as their indices.
     */
    static <C extends CompleteScalarFieldElement<C>> int[] on(List<FieldVector3<C, C>> points) {
        double[][] p = points.stream()
            .map(v -> new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()})
            .toArray(double[][]::new);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < p.length; i++) {
            order.add(i);
        }
        Collections.shuffle(order, new Random(0));
        Candidate sphere = of(p, order.get(0));
        for (int a = 1; a < order.size(); a++) {
            int i = order.get(a);
            if (sphere.contains(p[i])) {
                continue;
            }
            // i is on the smallest sphere around the points up to a
            sphere = of(p, i);
            for (int b = 0; b < a; b++) {
                int j = order.get(b);
                if (sphere.contains(p[j])) {
                    continue;
                }
                // and so is j
                sphere = of(p, i, j);
                for (int c = 0; c < b; c++) {
                    int k = order.get(c);
                    if (sphere.contains(p[k])) {
                        continue;
                    }
                    // and k
                    sphere = of(p, i, j, k);
                    for (int d = 0; d < c; d++) {
                        int l = order.get(d);
                        if (!sphere.contains(p[l])) {
                            sphere = of(p, i, j, k, l);
                        }
                    }
                }
            }
        }
        return sphere.on();
    }

    private static Candidate of(double[][] p, int i) {
        return new Candidate(p[i], 0, new int[]{i});
    }

    private static Candidate of(double[][] p, int i, int j) {
        double[] center = {(p[i][0] + p[j][0]) / 2, (p[i][1] + p[j][1]) / 2, (p[i][2] + p[j][2]) / 2};
        return new Candidate(center, distance(p[i], center), new int[]{i, j});
    }

    /**
     * The smallest sphere through three points: around the circle through them, or, if they are on a line, around the
     * two furthest apart.
     */
    private static Candidate of(double[][] p, int i, int j, int k) {
        double[] a = minus(p[i], p[k]);
        double[] b = minus(p[j], p[k]);
        double[] axb = cross(a, b);
        double denominator = 2 * dot(axb, axb);
        double scale = Math.max(1, Math.max(Math.sqrt(dot(a, a)), Math.sqrt(dot(b, b))));
        if (denominator <= 1e-12 * Math.pow(scale, 4)) {
            return largest(of(p, i, j), of(p, i, k), of(p, j, k));
        }
        double[] u = cross(minus(times(b, dot(a, a)), times(a, dot(b, b))), axb);
        double[] offset = times(u, 1 / denominator);
        return new Candidate(plus(p[k], offset), Math.sqrt(dot(offset, offset)), new int[]{i, j, k});
    }

    /**
     * The sphere through four points, or, if they are in one plane, the smallest of the spheres through three or two
     * of them that contains them all.
     */
    private static Candidate of(double[][] p, int i, int j, int k, int l) {
        double[] r1 = minus(p[j], p[i]);
        double[] r2 = minus(p[k], p[i]);
        double[] r3 = minus(p[l], p[i]);
        double determinant = dot(r1, cross(r2, r3));
        double scale = Math.max(1, Math.max(Math.sqrt(dot(r1, r1)), Math.max(Math.sqrt(dot(r2, r2)), Math.sqrt(dot(r3, r3)))));
        if (Math.abs(determinant) <= 1e-12 * Math.pow(scale, 3)) {
            int[] all = {i, j, k, l};
            return List.of(of(p, i, j, k), of(p, i, j, l), of(p, i, k, l), of(p, j, k, l),
                    of(p, i, j), of(p, i, k), of(p, i, l), of(p, j, k), of(p, j, l), of(p, k, l)).stream()
                .filter(candidate -> Arrays.stream(all).allMatch(m -> candidate.contains(p[m])))
                .min(Comparator.comparingDouble(Candidate::radius))
                .orElseGet(() -> of(p, i, j, k));
        }
        double[] offset = times(plus(plus(
                times(cross(r2, r3), dot(r1, r1)),
                times(cross(r3, r1), dot(r2, r2))),
                times(cross(r1, r2), dot(r3, r3))),
            1 / (2 * determinant));
        return new Candidate(plus(p[i], offset), Math.sqrt(dot(offset, offset)), new int[]{i, j, k, l});
    }

    private static Candidate largest(Candidate... candidates) {
        return Arrays.stream(candidates).max(Comparator.comparingDouble(Candidate::radius)).orElseThrow();
    }

    /**
     * The sphere through the points with the given indices, as calculated by us:
     * <ul>
     * <li>one: a sphere of radius 0;</li>
     * <li>two: the ends of a diameter;</li>
     * <li>three: around the circle through them. With {@code a} and {@code b} two of them minus the third,
     * {@code c}, its center is {@code c + ((|a|² b - |b|² a) × (a × b)) / (2 |a × b|²)};</li>
     * <li>four: with {@code r₁}, {@code r₂} and {@code r₃} three of them minus the fourth, {@code p}, its center is
     * where it is as far from all, {@code p + (|r₁|² (r₂ × r₃) + |r₂|² (r₃ × r₁) + |r₃|² (r₁ × r₂)) / (2 r₁ · (r₂ × r₃))}.</li>
     * </ul>
     */
    private static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, Sphere<C, C>> exact(List<FieldVector3<C, C>> points, int[] on) {
        FieldVector3<C, C> first = points.get(on[0]);
        return switch (on.length) {
            case 1 -> new LocatedSolid<>(new Sphere<>(first.getX().getStructure().zero()), first);
            case 2 -> {
                FieldVector3<C, C> second = points.get(on[1]);
                yield new LocatedSolid<>(new Sphere<>(first.minus(second).abs().dividedBy(2)), first.plus(second).dividedBy(2));
            }
            case 3 -> {
                FieldVector3<C, C> c = points.get(on[2]);
                FieldVector3<C, C> a = first.minus(c);
                FieldVector3<C, C> b = points.get(on[1]).minus(c);
                FieldVector3<C, C> axb = a.cross(b);
                FieldVector3<C, C> offset = b.times(a.dot(a)).minus(a.times(b.dot(b))).cross(axb).dividedBy(axb.dot(axb).times(2));
                yield new LocatedSolid<>(new Sphere<>(offset.abs()), c.plus(offset));
            }
            default -> {
                FieldVector3<C, C> r1 = points.get(on[1]).minus(first);
                FieldVector3<C, C> r2 = points.get(on[2]).minus(first);
                FieldVector3<C, C> r3 = points.get(on[3]).minus(first);
                FieldVector3<C, C> offset = r2.cross(r3).times(r1.dot(r1))
                    .plus(r3.cross(r1).times(r2.dot(r2)))
                    .plus(r1.cross(r2).times(r3.dot(r3)))
                    .dividedBy(r1.dot(r2.cross(r3)).times(2));
                yield new LocatedSolid<>(new Sphere<>(offset.abs()), first.plus(offset));
            }
        };
    }

    private static double distance(double[] p, double[] q) {
        double[] d = minus(p, q);
        return Math.sqrt(dot(d, d));
    }

    private static double[] minus(double[] p, double[] q) {
        return new double[]{p[0] - q[0], p[1] - q[1], p[2] - q[2]};
    }

    private static double[] plus(double[] p, double[] q) {
        return new double[]{p[0] + q[0], p[1] + q[1], p[2] + q[2]};
    }

    private static double[] times(double[] p, double factor) {
        return new double[]{p[0] * factor, p[1] * factor, p[2] * factor};
    }

    private static double dot(double[] p, double[] q) {
        return p[0] * q[0] + p[1] * q[1] + p[2] * q[2];
    }

    private static double[] cross(double[] p, double[] q) {
        return new double[]{p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0]};
    }
}

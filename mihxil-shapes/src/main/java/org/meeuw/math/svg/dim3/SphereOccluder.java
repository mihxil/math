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
package org.meeuw.math.svg.dim3;

/**
 * The region of space hidden by a sphere: the points from which the line of sight to the viewer passes through the
 * sphere. The ends of the hidden part of a segment are found by sampling it, and then bisecting.
 *
 * @since 1.1
 */
final class SphereOccluder implements Occluder {

    private static final int SAMPLES = 128;
    private static final int BISECTIONS = 40;

    private final double[] center;
    private final double radius;
    /**
     * The eye, or {@code null} for a parallel projection.
     */
    private final double[] eye;
    /**
     * For a parallel projection: the direction to the viewer, of length 1.
     */
    private final double[] direction;
    private final double tolerance;

    /**
     * @param eye       the eye of a central projection, or {@code null}
     * @param direction for a parallel projection, the direction to the viewer
     */
    SphereOccluder(double[] center, double radius, double[] eye, double[] direction) {
        this.center = center;
        this.radius = radius;
        this.eye = eye;
        double length = direction == null ? 1 : Math.sqrt(dot(direction, direction));
        this.direction = direction == null ? null : new double[]{direction[0] / length, direction[1] / length, direction[2] / length};
        this.tolerance = 1e-9 * Math.max(radius, 1);
    }

    @Override
    public boolean hides(double[] point) {
        double[] start;
        double[] towards;
        double distance;
        if (eye != null) {
            // from the eye towards the point: hidden if the sphere is hit before it
            double[] w = minus(point, eye);
            distance = Math.sqrt(dot(w, w));
            if (distance == 0) {
                return false;
            }
            start = eye;
            towards = new double[]{w[0] / distance, w[1] / distance, w[2] / distance};
        } else {
            // from the point towards the viewer: hidden if the sphere is hit on the way
            start = point;
            towards = direction;
            distance = 0;
        }
        double[] f = minus(start, center);
        double b = dot(towards, f);
        double discriminant = b * b - (dot(f, f) - radius * radius);
        if (discriminant <= 0) {
            return false;
        }
        double root = Math.sqrt(discriminant);
        if (eye != null) {
            double first = -b - root;
            return first > 0 && first < distance - tolerance;
        } else {
            return -b + root > tolerance;
        }
    }

    @Override
    public double[] hidden(double[] from, double[] to) {
        int first = -1;
        int last = -1;
        for (int i = 0; i <= SAMPLES; i++) {
            if (hides(at(from, to, (double) i / SAMPLES))) {
                if (first < 0) {
                    first = i;
                }
                last = i;
            }
        }
        if (first < 0) {
            return null;
        }
        double start = first == 0 ? 0 : bisect(from, to, (double) (first - 1) / SAMPLES, (double) first / SAMPLES);
        double end = last == SAMPLES ? 1 : bisect(from, to, (double) (last + 1) / SAMPLES, (double) last / SAMPLES);
        return end - start > 1e-9 ? new double[]{start, end} : null;
    }

    /**
     * Where between {@code visible} and {@code hidden} (parameters along the segment) it becomes hidden.
     */
    private double bisect(double[] from, double[] to, double visible, double hidden) {
        for (int i = 0; i < BISECTIONS; i++) {
            double middle = (visible + hidden) / 2;
            if (hides(at(from, to, middle))) {
                hidden = middle;
            } else {
                visible = middle;
            }
        }
        return (visible + hidden) / 2;
    }

    private static double[] at(double[] from, double[] to, double t) {
        return new double[]{from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t, from[2] + (to[2] - from[2]) * t};
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}

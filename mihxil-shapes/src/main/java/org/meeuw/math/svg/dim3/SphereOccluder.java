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

import java.util.List;

import static org.meeuw.math.DoubleUtils.*;

/**
 * The region of space hidden by a sphere: the points from which the line of sight to the viewer passes through the
 * sphere. The ends of the hidden part of a segment are found by sampling it, and then bisecting, see
 * {@link Occluder#sampled}.
 *
 * @since 1.1
 */
final class SphereOccluder implements Occluder {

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
        double length = direction == null ? 1 : length(direction);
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
            distance = length(w);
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
    public List<double[]> hidden(double[] from, double[] to) {
        return Occluder.sampled(this, from, to);
    }
}

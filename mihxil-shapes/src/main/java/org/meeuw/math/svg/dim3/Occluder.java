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

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The region of space hidden by a convex solid: the points that the viewer sees behind (or in) it. For a convex solid
 * this region is convex too. It is bounded by the planes of the faces that turn to the viewer, and by the planes
 * through the viewer (or along the direction of view) and the edges of the outline, i.e. the edges between a face
 * that turns to the viewer and one that doesn't. All in doubles.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Hidden-line_removal">Wikipedia: Hidden-line removal</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cyrus%E2%80%93Beck_algorithm">Wikipedia: Cyrus–Beck algorithm</a>
 * @since 1.1
 */
final class Occluder {

    private static final double TOLERANCE = 1e-9;

    /**
     * The normals of the bounding planes, pointing out of the hidden region.
     */
    private final List<double[]> normals = new ArrayList<>();
    /**
     * A point on each bounding plane.
     */
    private final List<double[]> points = new ArrayList<>();
    private final double tolerance;

    /**
     * @param faces          the faces of the solid, as they are placed: their vertices in order, counterclockwise as
     *                       seen from outside
     * @param towardsViewer  for a point, a vector pointing to the viewer
     */
    Occluder(List<double[][]> faces, UnaryOperator<double[]> towardsViewer) {
        double[] center = new double[3];
        int count = 0;
        for (double[][] face : faces) {
            for (double[] v : face) {
                for (int i = 0; i < 3; i++) {
                    center[i] += v[i];
                }
                count++;
            }
        }
        for (int i = 0; i < 3; i++) {
            center[i] /= count;
        }
        double size = 0;
        for (double[][] face : faces) {
            for (double[] v : face) {
                size = Math.max(size, length(minus(v, center)));
            }
        }
        tolerance = TOLERANCE * Math.max(size, 1);

        boolean[] front = new boolean[faces.size()];
        double[][] faceNormals = new double[faces.size()][];
        for (int f = 0; f < faces.size(); f++) {
            double[][] face = faces.get(f);
            faceNormals[f] = cross(minus(face[1], face[0]), minus(face[2], face[1]));
            front[f] = dot(faceNormals[f], towardsViewer.apply(face[0])) > 0;
            if (front[f]) {
                normals.add(faceNormals[f]);
                points.add(face[0]);
            }
        }
        // the outline: edges between a face turned to the viewer and one that isn't
        for (int f = 0; f < faces.size(); f++) {
            if (!front[f]) {
                continue;
            }
            double[][] face = faces.get(f);
            for (int i = 0; i < face.length; i++) {
                double[] a = face[i];
                double[] b = face[(i + 1) % face.length];
                if (neighbourIsBack(faces, front, f, a, b)) {
                    double[] normal = cross(minus(b, a), towardsViewer.apply(a));
                    // pointing away from the solid
                    if (dot(normal, minus(center, a)) > 0) {
                        normal = new double[]{-normal[0], -normal[1], -normal[2]};
                    }
                    normals.add(normal);
                    points.add(a);
                }
            }
        }
    }

    private boolean neighbourIsBack(List<double[][]> faces, boolean[] front, int self, double[] a, double[] b) {
        for (int g = 0; g < faces.size(); g++) {
            if (g == self) {
                continue;
            }
            double[][] face = faces.get(g);
            boolean hasA = false;
            boolean hasB = false;
            for (double[] v : face) {
                hasA |= length(minus(v, a)) <= tolerance;
                hasB |= length(minus(v, b)) <= tolerance;
            }
            if (hasA && hasB) {
                return !front[g];
            }
        }
        return false;
    }

    /**
     * The part of the segment from {@code from} to {@code to} that is hidden, as the parameters (0 at {@code from}, 1
     * at {@code to}) of where it starts and ends, or {@code null} if no part of it of any length is hidden. Points on
     * the surface of the solid are not hidden.
     */
    double[] hidden(double[] from, double[] to) {
        double start = 0;
        double end = 1;
        double[] direction = minus(to, from);
        for (int i = 0; i < normals.size(); i++) {
            double[] normal = normals.get(i);
            double scale = length(normal);
            // the distance of from outside this plane, and how fast that changes along the segment
            double outside = dot(normal, minus(from, points.get(i))) / scale + tolerance;
            double change = dot(normal, direction) / scale;
            if (Math.abs(change) < 1e-15) {
                if (outside >= 0) {
                    return null;
                }
            } else {
                double t = -outside / change;
                if (change > 0) {
                    end = Math.min(end, t);
                } else {
                    start = Math.max(start, t);
                }
            }
            if (end - start <= TOLERANCE) {
                return null;
            }
        }
        return new double[]{start, end};
    }

    /**
     * Whether the point is hidden.
     */
    boolean hides(double[] point) {
        for (int i = 0; i < normals.size(); i++) {
            if (dot(normals.get(i), minus(point, points.get(i))) / length(normals.get(i)) + tolerance >= 0) {
                return false;
            }
        }
        return true;
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }
}

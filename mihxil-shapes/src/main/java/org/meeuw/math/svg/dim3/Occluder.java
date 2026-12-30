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

/**
 * The region of space a solid hides: the points the viewer sees behind (or in) it. For a convex solid this region is
 * convex too, so a segment crosses it at most once, but that of a solid with a hole, like a torus, it may cross more
 * often. All in doubles.
 *
 * @since 1.1
 */
interface Occluder {

    /**
     * The number of points at which a segment is sampled by {@link #sampled}. Our choice.
     */
    int SAMPLES = 128;

    /**
     * How often the ends of a hidden part are bisected by {@link #sampled}, after sampling. Our choice.
     */
    int BISECTIONS = 40;

    /**
     * The parts of the segment from {@code from} to {@code to} that are hidden, in order, each as the parameters (0 at
     * {@code from}, 1 at {@code to}) of where it starts and ends. None if no part of it of any length is hidden. Points
     * on the surface of the solid are not hidden.
     */
    List<double[]> hidden(double[] from, double[] to);

    /**
     * Whether the point is hidden.
     */
    boolean hides(double[] point);

    /**
     * The {@link #hidden(double[], double[]) hidden parts} of a segment, found by sampling it at {@value #SAMPLES} points
     * with {@link #hides(double[])}, and then bisecting the ends of each run of hidden points. So a hidden part shorter
     * than the distance between the samples may be missed.
     */
    static List<double[]> sampled(Occluder occluder, double[] from, double[] to) {
        List<double[]> result = new ArrayList<>();
        int first = -1;
        for (int i = 0; i <= SAMPLES + 1; i++) {
            boolean hidden = i <= SAMPLES && occluder.hides(at(from, to, (double) i / SAMPLES));
            if (hidden && first < 0) {
                first = i;
            } else if (!hidden && first >= 0) {
                int last = i - 1;
                double start = first == 0 ? 0 : bisect(occluder, from, to, (double) (first - 1) / SAMPLES, (double) first / SAMPLES);
                double end = last == SAMPLES ? 1 : bisect(occluder, from, to, (double) (last + 1) / SAMPLES, (double) last / SAMPLES);
                if (end - start > 1e-9) {
                    result.add(new double[]{start, end});
                }
                first = -1;
            }
        }
        return result;
    }

    /**
     * Where between {@code visible} and {@code hidden} (parameters along the segment) it becomes hidden.
     */
    private static double bisect(Occluder occluder, double[] from, double[] to, double visible, double hidden) {
        for (int i = 0; i < BISECTIONS; i++) {
            double middle = (visible + hidden) / 2;
            if (occluder.hides(at(from, to, middle))) {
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
}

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
 * The region of space a solid hides: the points the viewer sees behind (or in) it. For a convex solid this region is
 * convex too, so a segment crosses it at most once. All in doubles.
 *
 * @since 1.1
 */
interface Occluder {

    /**
     * The part of the segment from {@code from} to {@code to} that is hidden, as the parameters (0 at {@code from}, 1
     * at {@code to}) of where it starts and ends, or {@code null} if no part of it of any length is hidden. Points on
     * the surface of the solid are not hidden.
     */
    double[] hidden(double[] from, double[] to);

    /**
     * Whether the point is hidden.
     */
    boolean hides(double[] point);
}

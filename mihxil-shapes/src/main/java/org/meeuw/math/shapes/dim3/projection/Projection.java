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
package org.meeuw.math.shapes.dim3.projection;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

/**
 * Projects points in space on the paper (or screen), which is the plane {@code z = 0}. The {@code x} and {@code y}
 * coordinates are as in SVG: {@code x} to the right, {@code y} down. Positive {@code z} is towards the viewer.
 *
 * @param <E> the type of the coordinates
 * @param <C> the type of the completion of {@code E}
 * @see CentralProjection
 * @see ParallelProjection
 * @since 1.1
 */
@FunctionalInterface
public interface Projection<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> {

    /**
     * @param point a point in space
     * @return where the point ends up on the paper
     * @throws IllegalArgumentException if the point cannot be projected, e.g. because it is behind the eye
     */
    FieldVector2<E, C> project(FieldVector3<E, C> point);
}

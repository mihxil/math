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
 * The projection along the {@code z}-axis, perpendicular to the paper: the {@code z} coordinate is just dropped. This is
 * what a {@link CentralProjection} becomes when its eye moves infinitely far away. Things don't get smaller with distance,
 * and parallel lines stay parallel.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Orthographic_projection">Wikipedia: Orthographic projection</a>
 * @since 1.1
 */
public record ParallelProjection<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>() implements Projection<E, C> {

    @Override
    public FieldVector2<E, C> project(FieldVector3<E, C> point) {
        return FieldVector2.of(point.getX(), point.getY());
    }
}

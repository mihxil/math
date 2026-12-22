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

import static java.util.Objects.requireNonNull;

/**
 * The projection that a single eye sees, a.k.a. perspective projection: a point is projected where the line from the
 * eye to it crosses the paper. Things behind the paper ({@code z < 0}) come out smaller, things in front of it larger,
 * and parallel lines that are not parallel to the paper converge.
 * <p>
 * Only field operations are needed: a point {@code p} ends up at {@code e + (p - e) · e.z / (e.z - p.z)}, where
 * {@code e} is the eye. So, with e.g. rational numbers the result is exact.
 *
 * @param eye where the eye is. It must be in front of the paper, so its {@code z} must be positive.
 * @see <a href="https://en.wikipedia.org/wiki/Perspective_(graphical)">Wikipedia: Perspective (graphical)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Central_projection">Wikipedia: Central projection</a>
 * @since 1.1
 */
public record CentralProjection<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>(FieldVector3<E, C> eye) implements Projection<E, C> {

    public CentralProjection {
        requireNonNull(eye, "eye must not be null");
        if (eye.getZ().signum() <= 0) {
            throw new IllegalArgumentException("The eye must be in front of the paper (z > 0), but is at " + eye);
        }
    }

    /**
     * @throws IllegalArgumentException if the point is not in front of the eye ({@code z} not smaller than the eye's)
     */
    @Override
    public FieldVector2<E, C> project(FieldVector3<E, C> point) {
        E depth = eye.getZ().minus(point.getZ());
        if (depth.signum() <= 0) {
            throw new IllegalArgumentException("Cannot project " + point + ", which is not in front of the eye at " + eye);
        }
        E factor = eye.getZ().dividedBy(depth);
        return FieldVector2.of(
            eye.getX().plus(point.getX().minus(eye.getX()).times(factor)),
            eye.getY().plus(point.getY().minus(eye.getY()).times(factor))
        );
    }

    /**
     * @return the vector from the point to the {@link #eye()}
     */
    @Override
    public FieldVector3<E, C> towardsViewer(FieldVector3<E, C> point) {
        return eye.minus(point);
    }
}

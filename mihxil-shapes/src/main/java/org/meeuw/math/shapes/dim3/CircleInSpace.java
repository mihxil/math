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

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;

/**
 * A circle in space: around a {@code center}, with a {@code radius}, in the plane perpendicular to the {@code axis}, a
 * unit vector. Like a rim of a {@link Cylinder}, where it touches its {@link Solid#circumscribedSphere() circumscribed
 * sphere}.
 *
 * @param center the center
 * @param axis   the unit vector perpendicular to the plane of the circle
 * @param radius the radius
 * @since 1.1
 */
public record CircleInSpace<C extends CompleteScalarFieldElement<C>>(FieldVector3<C, C> center, FieldVector3<C, C> axis, C radius) {

    /**
     * The same circle, turned around the origin, and then moved.
     */
    public CircleInSpace<C> place(Rotation<C> rotation, FieldVector3<C, C> location) {
        return rotation.isOne() ?
            new CircleInSpace<>(center.plus(location), axis, radius) :
            new CircleInSpace<>(rotation.rotate(center).plus(location), rotation.rotate(axis), radius);
    }
}

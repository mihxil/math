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

import java.time.Duration;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

/**
 * What can be set for every solid that {@link SVGSolidsDocument} draws: the builders of {@link SVGPolyhedron},
 * {@link SVGSphere} and {@link SVGSolidOfRevolution} have these in common. So {@link SVGSolidsDocument#addSolid} can
 * draw any solid, with the same settings, and a drawing {@link SVGSolidsDocument#register registered} for another
 * kind of solid gives a builder like this. Each builder has some of its own too, like the number of
 * {@link SVGSolidOfRevolution.Builder#rulings(int) rulings} of a cylinder.
 *
 * @param <B> the builder itself
 * @since 1.1
 */
public interface SVGSolidBuilder<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    B extends SVGSolidBuilder<E, C, B>> {

    /**
     * How to draw what is behind the solid.
     */
    B hiddenEdges(SVGPolyhedron.HiddenEdges hiddenEdges);

    /**
     * How opaque what is farthest away is drawn: things fade with depth.
     */
    B farthestOpacity(double farthestOpacity);

    /**
     * The color to fill the solid with, or {@code null} not to fill it.
     */
    B fill(String fill);

    /**
     * How opaque the fill is.
     */
    B fillOpacity(double fillOpacity);

    /**
     * Whether the fill is shaded, as the light falls on it.
     */
    B shaded(boolean shaded);

    /**
     * Whether to draw the smallest sphere around the solid.
     */
    B circumscribedSphere(boolean circumscribedSphere);

    /**
     * Whether to draw the smallest upright rectangular cuboid around the solid.
     */
    B circumscribedCuboid(boolean circumscribedCuboid);

    /**
     * Whether dots show where the solid touches the sphere and the cuboid around it.
     */
    B touchingPoints(boolean touchingPoints);

    /**
     * The direction of the axis the solid turns around.
     */
    B axis(FieldVector3<E, C> axis);

    /**
     * The point of the solid, in its own coordinates, that the {@link #axis} goes through when it turns, or
     * {@code null} for its centroid. A sphere turning around another point than its center moves around it.
     */
    B turningPoint(FieldVector3<C, C> turningPoint);

    /**
     * If not {@code null}, the solid turns around once in this time.
     */
    B period(Duration period);

    /**
     * The number of positions per turn.
     */
    B frames(int frames);

    /**
     * Builds the drawing of the solid.
     */
    SVG3DGroup<E, C> build();
}

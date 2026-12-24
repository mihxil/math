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
package org.meeuw.math.shapes.dim2;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;

/**
 * A figure in the plane of which the edges are straight lines and arcs of circles, given by its {@link #outline()}.
 *
 * @since 1.1
 */
public interface OutlinedFigure<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends Figure<E, C> {

    /**
     * Its edges, around its own origin.
     */
    Outline<C> outline();

    /**
     * {@inheritDoc}
     * <p>
     * By default from its {@link #outline()}, see {@link Outline#centroid()}.
     *
     * @since 1.1
     */
    @Override
    default FieldVector2<C, C> centroid() {
        return outline().centroid();
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, the rectangle around the {@link Outline#extremes() extremes} of its outline, turned.
     */
    @Override
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {
        return Rectangle.around(outline().rotate(angle).extremes());
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, the smallest circle around its {@link #outline()}: around the points that determine the rectangle
     * around it, and the points of its arcs that stick out of that.
     */
    @Override
    default LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return SmallestCircle.around(outline());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The ends of its segments that are on it, and the points of its arcs furthest from its center. None if an arc of
     * it is on the circle.
     */
    @Override
    default Stream<FieldVector2<C, C>> circumscribedCircleTouches() {
        return SmallestCircle.touches(outline(), circumscribedCircle());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The {@link Outline#extremes() extremes} of its outline, turned, that are outermost.
     */
    @Override
    default List<FieldVector2<C, C>> circumscribedRectangleTouches(Angle angle) {
        return Touching.onSides(outline().rotate(angle).extremes());
    }
}

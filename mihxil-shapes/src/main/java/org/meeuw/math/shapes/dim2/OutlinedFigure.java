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

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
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
     * By default, the rectangle around the {@link Outline#extremes() extremes} of its outline, turned.
     */
    @Override
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {
        return Rectangle.around(outline().rotate(angle).extremes());
    }

    /**
     * {@inheritDoc}
     * <p>
     * By default, the circle around its {@link #circumscribedRectangle()}: not necessarily the smallest.
     */
    @Override
    default LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        LocatedFigure<C, C, Rectangle<C, C>> rectangle = circumscribedRectangle();
        return new LocatedFigure<>(new Circle<>(rectangle.shape().diagonal().dividedBy(2)), rectangle.location());
    }
}

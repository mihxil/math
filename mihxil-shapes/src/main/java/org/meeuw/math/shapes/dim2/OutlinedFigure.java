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

import java.util.Iterator;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;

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
     * Its edges, as it is located and turned.
     */
    Outline<C> outline();

    /**
     * {@inheritDoc}
     * <p>
     * By default, the rectangle around the {@link Outline#extremes() extremes} of its outline.
     */
    @Override
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle() {
        Iterator<FieldVector2<C, C>> points = outline().extremes().iterator();
        FieldVector2<C, C> first = points.next();
        C minX = first.getX();
        C maxX = minX;
        C minY = first.getY();
        C maxY = minY;
        while (points.hasNext()) {
            FieldVector2<C, C> p = points.next();
            minX = AbstractFigure.min(minX, p.getX());
            maxX = AbstractFigure.max(maxX, p.getX());
            minY = AbstractFigure.min(minY, p.getY());
            maxY = AbstractFigure.max(maxY, p.getY());
        }
        return new LocatedFigure<>(
            new Rectangle<>(maxX.minus(minX), maxY.minus(minY)),
            FieldVector2.of(minX.plus(maxX).dividedBy(2), minY.plus(maxY).dividedBy(2))
        );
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

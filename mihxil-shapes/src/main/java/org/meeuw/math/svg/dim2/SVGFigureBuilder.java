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
package org.meeuw.math.svg.dim2;

import java.time.Duration;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.w3c.dom.Element;

/**
 * What can be set for every figure that {@link SVGFiguresDocument} draws: the builders of {@link SVGCircle},
 * {@link SVGEllipse}, {@link SVGPolygon}, {@link SVGRegularPolygon} and {@link SVGOutlinedFigure} have these in
 * common. So {@link SVGFiguresDocument#addFigure} can draw any figure, with the same settings, and a drawing
 * {@link SVGFiguresDocument#register registered} for another kind of figure gives a builder like this. Each builder
 * has some of its own too, like whether the {@link SVGPolygon.Builder#firstVertex(Boolean) first vertex} of a polygon
 * is shown.
 *
 * @param <B> the builder itself
 * @since 1.1
 */
public interface SVGFigureBuilder<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    B extends SVGFigureBuilder<E, C, B>> {

    /**
     * Where the origin of the figure is placed, or {@code null} for the origin.
     */
    B location(FieldVector2<E, C> location);

    /**
     * How far the figure is turned around its origin, or {@code null} for not at all.
     */
    B angle(Angle angle);

    /**
     * Whether the smallest circle around the figure is drawn.
     */
    B circumscribedCircle(boolean circumscribedCircle);

    /**
     * Whether the upright rectangle around the figure is drawn.
     */
    B circumscribedRectangle(boolean circumscribedRectangle);

    /**
     * Sets more attributes on the circumscribed circle.
     */
    B circumscribedCircleAttributes(Consumer<Element> circumscribedCircleAttributes);

    /**
     * Sets more attributes on the circumscribed rectangle.
     */
    B circumscribedRectangleAttributes(Consumer<Element> circumscribedRectangleAttributes);

    /**
     * If not {@code null}, the figure turns in this time.
     */
    B period(Duration period);

    /**
     * The color to fill the figure with, or {@code null} not to fill it.
     */
    B fill(String fill);

    /**
     * How opaque the fill is, from 0 to 1, or {@code null} for entirely.
     */
    B fillOpacity(Double fillOpacity);

    /**
     * Whether dots show where the figure touches its circumscribed circle and rectangle.
     */
    B touchingPoints(boolean touchingPoints);

    /**
     * The point of the figure, around its own origin, that it turns around, or {@code null} for its centroid.
     */
    B turningPoint(FieldVector2<C, C> turningPoint);

    /**
     * Builds the drawing of the figure.
     */
    SVGFigure<E, C, ?> build();
}

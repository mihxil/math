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
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.dim2.Outline;
import org.meeuw.math.shapes.dim2.OutlinedFigure;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws a figure by its {@link OutlinedFigure#outline() outline}, as an SVG {@code <path>} of lines and arcs. The parts
 * enclosed by an even number of paths, like the hole of an annulus, are not filled.
 *
 * @see <a href="https://www.w3.org/TR/SVG2/paths.html">SVG 2: Paths</a>
 * @since 1.1
 */
public class SVGOutlinedFigure<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends SVGFigure<E, C, OutlinedFigure<E, C>> {

    /**
     * Completed by lombok. It has the settings that all figures have, so that they can be set for any figure, see
     * {@link SVGFiguresDocument#addFigure}.
     *
     * @since 1.1
     */
    public static class Builder<
        E extends ScalarFieldElement<E, C>,
        C extends CompleteScalarFieldElement<C>> implements SVGFigureBuilder<E, C, Builder<E, C>> {
    }

    @lombok.Builder
    private SVGOutlinedFigure(OutlinedFigure<E, C> figure, FieldVector2<E, C> location, Angle angle, boolean circumscribedCircle, boolean circumscribedRectangle, Consumer<Element> circumscribedCircleAttributes, Consumer<Element> circumscribedRectangleAttributes, Duration period, String fill, Double fillOpacity, boolean touchingPoints, FieldVector2<C, C> turningPoint) {
        super(figure, location, angle, circumscribedCircle, circumscribedRectangle, circumscribedCircleAttributes, circumscribedRectangleAttributes, period, fill, fillOpacity, touchingPoints, turningPoint);
    }

    @Override
    void fillShape(SVGFiguresDocument<E, C> svgDocument, Element g) {
        Element path = createElement(g.getOwnerDocument(), "path");
        path.setAttribute("d", d(shape.outline()));
        path.setAttribute("stroke", svgDocument.stroke());
        path.setAttribute("stroke-width", "1");
        path.setAttribute("fill-rule", "evenodd");
        g.appendChild(path);
    }

    /**
     * The {@code d} attribute of the path: per path, a move to its start, a line or an arc per segment, and a close.
     */
    static <C extends CompleteScalarFieldElement<C>> String d(Outline<C> outline) {
        StringBuilder d = new StringBuilder();
        for (Outline.Path<C> path : outline.paths()) {
            d.append("M ").append(point(path.start()));
            for (Outline.Segment<C> segment : path.segments()) {
                if (segment instanceof Outline.Arc<C> arc) {
                    double r = arc.radius().doubleValue();
                    // with the y-axis down, an increasing angle is the positive direction of SVG: sweep flag 1
                    d.append(" A ").append(r).append(" ").append(r).append(" 0 ")
                        .append(arc.large() ? 1 : 0).append(" ")
                        .append(arc.increasing() ? 1 : 0).append(" ")
                        .append(point(arc.end()));
                } else {
                    d.append(" L ").append(point(segment.end()));
                }
            }
            d.append(" Z ");
        }
        return d.toString().trim();
    }

    private static String point(FieldVector2<?, ?> p) {
        return p.getX().doubleValue() + " " + p.getY().doubleValue();
    }
}

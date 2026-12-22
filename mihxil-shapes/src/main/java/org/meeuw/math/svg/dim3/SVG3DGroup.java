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

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.svg.SVGDocument;
import org.meeuw.math.svg.SVGGroup;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * An {@link SVGGroup} of a {@link SVGSolidsDocument}, the three-dimensional counterpart of
 * {@link org.meeuw.math.svg.dim2.SVG2DGroup}.
 *
 * @since 1.1
 */
public interface SVG3DGroup<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> extends SVGGroup<E, C> {

    @Override
    default void fill(SVGDocument<E, C> svgDocument, Element g) {
        if (svgDocument instanceof SVGSolidsDocument<E, C> solidsDocument) {
            fill(solidsDocument, g);
        } else {
            throw new IllegalArgumentException(this + " can only be drawn in a " + SVGSolidsDocument.class.getSimpleName());
        }
    }

    void fill(SVGSolidsDocument<E, C> svgDocument, Element g);

    /**
     * Appends a line between the projections of two points in space.
     * @return the new line
     */
    static <C extends CompleteScalarFieldElement<C>> Element line(SVGSolidsDocument<?, C> svgDocument, Element g, FieldVector3<C, C> from, FieldVector3<C, C> to) {
        FieldVector2<C, C> projectedFrom = svgDocument.projection().project(from);
        FieldVector2<C, C> projectedTo = svgDocument.projection().project(to);
        Element line = createElement(g.getOwnerDocument(), "line");
        line.setAttribute("x1", coordinate(projectedFrom.getX().doubleValue()));
        line.setAttribute("y1", coordinate(projectedFrom.getY().doubleValue()));
        line.setAttribute("x2", coordinate(projectedTo.getX().doubleValue()));
        line.setAttribute("y2", coordinate(projectedTo.getY().doubleValue()));
        g.appendChild(line);
        return line;
    }

    /**
     * Formats a coordinate for SVG: rounded to 2 decimals, which is plenty for a drawing, and keeps the documents small.
     *
     * @since 1.1
     */
    static String coordinate(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}

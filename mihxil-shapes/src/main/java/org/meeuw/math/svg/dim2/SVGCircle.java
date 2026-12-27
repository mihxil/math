package org.meeuw.math.svg.dim2;

import java.time.Duration;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.Circle;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;


public class SVGCircle<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends SVGFigure<E, C, Circle<E, C>> {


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
    private SVGCircle(Circle<E, C> circle, FieldVector2<E, C> location, Angle angle, boolean circumscribedCircle, boolean circumscribedRectangle, Consumer<Element> circumscribedCircleAttributes, Consumer<Element> circumscribedRectangleAttributes, Duration period, String fill, Double fillOpacity, boolean touchingPoints, FieldVector2<C, C> turningPoint) {
        super(circle, location, angle, circumscribedCircle, circumscribedRectangle, circumscribedCircleAttributes, circumscribedRectangleAttributes, period, fill, fillOpacity, touchingPoints, turningPoint);
    }

    @Override
    public void fillShape(SVGFiguresDocument<E, C> svgDocument, Element g) {
        Element circleElement = createElement(g.getOwnerDocument(), "circle");
        circleElement.setAttribute("stroke", svgDocument.stroke());
        circleElement.setAttribute("stroke-width", "1");

        circleElement.setAttribute("r", String.valueOf(shape.radius().doubleValue()));

        g.appendChild(circleElement);

        //g.appendChild(info(doc, circle.times(0.1)));

    }
}

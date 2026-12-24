package org.meeuw.math.svg.dim2;

import java.time.Duration;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.shapes.dim2.Ellipse;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

public class SVGEllipse<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends SVGFigure<E, C, Ellipse<E, C>> {


    private final boolean subscribedCircle;

    @lombok.Builder
    private SVGEllipse(Ellipse<E, C> ellipse, boolean circumscribedCircle, boolean circumscribedRectangle, Consumer<Element> circumscribedCircleAttributes, Consumer<Element> circumscribedRectangleAttributes, Duration period, String fill, Double fillOpacity) {
        super(ellipse, circumscribedCircle, circumscribedRectangle, circumscribedCircleAttributes, circumscribedRectangleAttributes, period, fill, fillOpacity);
        this.subscribedCircle = circumscribedCircle;
    }

    @Override
    public void fillShape(SVGFiguresDocument<E, C> svgDocument, Element g) {
        Element element = createElement(g.getOwnerDocument(), "ellipse");
        element.setAttribute("stroke", svgDocument.stroke());
        element.setAttribute("stroke-width", "1");

        element.setAttribute("rx", String.valueOf(shape.radiusx().doubleValue()));
        element.setAttribute("ry", String.valueOf(shape.radiusy().doubleValue()));
        if (! shape.angle().isZero()) {
            element.setAttribute("transform", "rotate(" + shape.angle().degrees() + ")");
        }

        g.appendChild(element);

        if (subscribedCircle) {
            g.appendChild(g.getOwnerDocument().createComment("Circumscribed circle of " + shape));
            Element circumscribed = circumscribedCircle(g.getOwnerDocument(), svgDocument, shape);
            g.appendChild(circumscribed);
        }

    }
}

package org.meeuw.math.svg.dim2;

import java.time.Duration;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.svg.SVG;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

public class SVGRegularPolygon<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> extends SVGPolygon<E, C, RegularPolygon<E, C>> {

    private final boolean inscribedCircle;

    /**
     * Settings for only regular polygons, to pass to {@link SVGFiguresDocument#addFigure}: they are ignored for any
     * other kind.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Consumer<SVGFigureBuilder<E, C, ?>> regularPolygonSettings(
        Consumer<RegularPolygonBuilder<E, C>> settings) {
        return builder -> {
            if (builder instanceof RegularPolygonBuilder<?, ?>) {
                settings.accept((RegularPolygonBuilder<E, C>) builder);
            }
        };
    }

    /**
     * Completed by lombok. It has the settings that all figures have, so that they can be set for any figure, see
     * {@link SVGFiguresDocument#addFigure}.
     *
     * @since 1.1
     */
    public static class RegularPolygonBuilder<
        E extends ScalarFieldElement<E, C>,
        C extends CompleteScalarFieldElement<C>> implements SVGFigureBuilder<E, C, RegularPolygonBuilder<E, C>> {
    }

    @lombok.Builder(builderMethodName = "regularPolygonBuilder", builderClassName = "RegularPolygonBuilder")
    private SVGRegularPolygon(
        RegularPolygon<E, C> polygon,
        FieldVector2<E, C> location,
        Angle angle,
        boolean circumscribedCircle,
        boolean inscribedCircle,
        boolean circumscribedRectangle,
        Consumer<Element> circumscribedCircleAttributes,
        Consumer<Element> circumscribedRectangleAttributes,
        Duration period,
        String fill, Double fillOpacity,
        Boolean firstVertex,
        boolean touchingPoints, FieldVector2<C, C> turningPoint) {
        super(polygon, location, angle, circumscribedCircle, circumscribedRectangle, circumscribedCircleAttributes, circumscribedRectangleAttributes, period, fill, fillOpacity, firstVertex, touchingPoints, turningPoint);
        this.inscribedCircle = inscribedCircle;
    }

    @Override
    public void fillShape(SVGFiguresDocument<E, C> svgDocument, org.w3c.dom.Element g) {
        super.fillShape(svgDocument, g);
        if (inscribedCircle) {
            g.appendChild(g.getOwnerDocument().createComment("Inscribed circle of " + shape));
            Element inscribed = inscribedCircle(g.getOwnerDocument(), svgDocument, shape);
            g.appendChild(inscribed);
        }
    }

    protected static Element inscribedCircle(Document doc, SVGFiguresDocument<?, ?> svgDocument, RegularPolygon<?, ?> shape) {
        Circle<?, ?> circle = shape.inscribedCircle();
        Element inscribed = createElement(doc, "circle");
        inscribed.setAttribute("r", "" + circle.radius().doubleValue());
        // so that it can be styled, e.g. to stand out against another background
        inscribed.setAttribute("class", SVG.INSCRIBED);
        inscribed.setAttribute("stroke", svgDocument.stroke());
        inscribed.setAttribute("stroke-opacity", "0.3");
        inscribed.setAttribute("stroke-dasharray", "1,1");
        inscribed.setAttribute("stroke-width", "0.2");
        inscribed.setAttribute("fill", "none");

        doc.getDocumentElement().appendChild(inscribed);

        return inscribed;
    }
}

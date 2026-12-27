package org.meeuw.math.svg.dim2;

import lombok.Getter;

import java.time.Duration;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.dim2.Polygon;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

public class SVGPolygon<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    S extends Polygon<E, C>> extends SVGFigure<E, C, S> {

    /**
     * Whether a red dot shows the first vertex, which shows how the polygon is turned. Left out of the builder, it is
     * {@code true}, as it always was before this was a setting.
     *
     * @since 1.1
     */
    @Getter
    private final boolean firstVertex;

    @lombok.Builder
    protected SVGPolygon(S polygon, FieldVector2<E, C> location, Angle angle, boolean circumscribedCircle, boolean circumscribedRectangle, Consumer<Element> circumscribedCircleAttributes, Consumer<Element> circumscribedRectangleAttributes, Duration period, String fill, Double fillOpacity, Boolean firstVertex, boolean touchingPoints, FieldVector2<C, C> turningPoint) {
        super(polygon, location, angle, circumscribedCircle, circumscribedRectangle, circumscribedCircleAttributes, circumscribedRectangleAttributes, period, fill, fillOpacity, touchingPoints, turningPoint);
        this.firstVertex = firstVertex == null || firstVertex;
    }

    @Override
    void fillShape(SVGFiguresDocument<E, C> svgDocument, Element g) {

        Element element = createElement(g.getOwnerDocument(), "polygon");
        g.appendChild(element);

        StringBuilder points = new StringBuilder();
        shape.vertices().forEach(v -> {
            if (!points.isEmpty()) {
                points.append(" ");
            }
            points.append(v.getX().doubleValue()).append(",").append(v.getY().doubleValue());
        });
        element.setAttribute("points", points.toString());
        element.setAttribute("stroke", svgDocument.stroke());
        element.setAttribute("stroke-width", "1");

        if (firstVertex) {
            g.appendChild(g.getOwnerDocument().createComment("Dot showing the first vertex"));

            FieldVector2<?, ?> firstPoint = shape.vertices().findFirst().get();

            Element dot = createElement(g.getOwnerDocument(), "circle");
            dot.setAttribute("cx", String.valueOf(firstPoint.getX().doubleValue()));
            dot.setAttribute("cy", String.valueOf(firstPoint.getY().doubleValue()));
            dot.setAttribute("r", "1.1");
            dot.setAttribute("fill", "#ff0000");
            g.appendChild(dot);
        }
    }
    /**
     * Settings for only polygons (not regular polygons, see {@link SVGRegularPolygon#regularPolygonSettings}), to pass
     * to {@link SVGFiguresDocument#addFigure}: they are ignored for any other kind.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Consumer<SVGFigureBuilder<E, C, ?>> settings(
        Consumer<Builder<E, C, ?>> settings) {
        return builder -> {
            if (builder instanceof Builder<?, ?, ?>) {
                settings.accept((Builder<E, C, ?>) builder);
            }
        };
    }

    /**
     * Completed by lombok. It has the settings that all figures have, so that they can be set for any figure, see
     * {@link SVGFiguresDocument#addFigure}.
     */
    public static class Builder<
        E extends ScalarFieldElement<E, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Polygon<E, C>> implements SVGFigureBuilder<E, C, Builder<E, C, S>> {

        public Builder<E, C, S> polygon(S polygon) {
            this.polygon = polygon;
            return this;
        }
    }
}

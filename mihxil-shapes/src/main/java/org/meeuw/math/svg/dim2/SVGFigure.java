package org.meeuw.math.svg.dim2;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.svg.SVG;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws a {@link Figure}, {@link LocatedFigure placed}: turned by an angle around its own origin, and moved to a
 * location. Optionally with what is around it, and turning.
 */
public abstract class SVGFigure<
   E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    F extends Figure<E, C>>
    implements SVG2DGroup<E, C> {

    protected final F shape;

    /**
     * The figure, as it is placed.
     *
     * @since 1.1
     */
    protected final LocatedFigure<E, C, F> located;

    private final boolean circumscribedCircle;
    private final boolean circumscribedRectangle;


    private final Consumer<Element> circumscribedCircleAttributes;

    private final Consumer<Element> circumscribedRectangleAttributes;


    /**
     * If not {@code null}, the figure turns around its {@link #turningPoint} in this time, using SVG (SMIL) animation.
     *
     * @since 1.1
     */
    private final Duration period;

    /**
     * For how many moments of a turn the circumscribed rectangle, which stays upright, is calculated. The browser
     * interpolates between them.
     */
    private static final int FRAMES = 72;

    /**
     * The color the figure is filled with, or {@code null} for none. It is set on a group around the figure only, so
     * that it can be changed afterwards, e.g. with CSS, without drawing it again.
     *
     * @since 1.1
     */
    private final String fill;

    /**
     * How opaque the fill is, from 0 to 1, or {@code null} for entirely: less lets what is behind it, like the grid,
     * still show.
     *
     * @since 1.1
     */
    private final Double fillOpacity;

    /**
     * Whether dots show where the figure touches its circumscribed circle and rectangle, if they are drawn.
     *
     * @since 1.1
     */
    private final boolean touchingPoints;

    /**
     * The point of the figure, given around its own origin, that it turns around if it {@link #period turns}: it stays
     * where it is. If {@code null}, its {@link Figure#centroid() centroid}, as a figure that is free turns.
     *
     * @since 1.1
     */
    private final FieldVector2<C, C> turningPoint;

    /**
     * @param shape       the figure
     * @param location    where its origin is placed, or {@code null} for the origin
     * @param angle       how far it is turned around its origin, or {@code null} for not at all
     * @param period      if not {@code null}, the figure turns around the turning point in this time, starting at the
     *                    angle
     * @param fill        the color to fill the figure with, or {@code null} for none
     * @param fillOpacity how opaque the fill is, from 0 to 1, or {@code null} for entirely
     * @param touchingPoints whether dots show where the figure touches its circumscribed circle and rectangle
     * @param turningPoint the point of the figure, around its own origin, that it turns around, or {@code null} for its
     *                     centroid
     * @since 1.1
     */
    protected SVGFigure(F shape, FieldVector2<E, C> location, Angle angle, boolean circumscribedCircle, boolean circumscribedRectangle, Consumer<Element> circumscribedCircleAttributes,  Consumer<Element> circumscribedRectangleAttributes, Duration period, String fill, Double fillOpacity, boolean touchingPoints, FieldVector2<C, C> turningPoint) {
        if (fillOpacity != null && (fillOpacity < 0 || fillOpacity > 1)) {
            throw new IllegalArgumentException("The opacity of the fill must be from 0 to 1, but is " + fillOpacity);
        }
        if (period != null && (period.isNegative() || period.isZero())) {
            throw new IllegalArgumentException("The period of a turn must be positive, but is " + period);
        }
        this.period = period;
        this.fill = fill;
        this.fillOpacity = fillOpacity;
        this.touchingPoints = touchingPoints;
        // only worked out if it turns
        this.turningPoint = period == null ? null : turningPoint == null ? shape.centroid() : turningPoint;
        this.shape = shape;
        this.located = new LocatedFigure<>(shape, location == null ? FieldVector2.origin(shape.field()) : location, angle);
        this.circumscribedCircle = circumscribedCircle;
        this.circumscribedRectangle = circumscribedRectangle;
        this.circumscribedCircleAttributes = circumscribedCircleAttributes == null ? e -> {} : circumscribedCircleAttributes;
        this.circumscribedRectangleAttributes = circumscribedRectangleAttributes == null ? e -> {} : circumscribedRectangleAttributes;
    }

    /**
     * The figure, as it is placed.
     *
     * @since 1.1
     */
    public LocatedFigure<E, C, F> located() {
        return located;
    }

    /**
     * Draws the figure, and what is around it. The figure and its circumscribed circle are in a group that is moved
     * and turned to where it is placed, and in that, if it turns, in a group that turns; the circumscribed rectangle
     * stays upright, and changes with it.
     */
    @Override
    public final void fill(SVGFiguresDocument<E, C> svgDocument, Element g) {
        Element placed = g;
        FieldVector2<E, C> location = located.location();
        if (!location.isZero() || !located.angle().isZero()) {
            placed = createElement(g.getOwnerDocument(), "g");
            StringJoiner transform = new StringJoiner(" ");
            if (!location.isZero()) {
                transform.add("translate(" + format(location.getX().doubleValue()) + "," + format(location.getY().doubleValue()) + ")");
            }
            if (!located.angle().isZero()) {
                // with the y-axis down, a positive angle turns the same way as an SVG rotation
                transform.add("rotate(" + located.angle().degrees().doubleValue() + ")");
            }
            placed.setAttribute("transform", transform.toString());
            g.appendChild(placed);
        }
        Element turning = placed;
        if (period != null) {
            // a group of its own: an animated transform replaces the transform of its element
            turning = createElement(g.getOwnerDocument(), "g");
            placed.appendChild(turning);
        }
        // the color only on a group, so that it can be changed without drawing again
        Element filled = createElement(g.getOwnerDocument(), "g");
        filled.setAttribute("fill", fill == null ? "none" : fill);
        if (fill != null && fillOpacity != null) {
            filled.setAttribute("fill-opacity", String.valueOf(fillOpacity));
        }
        turning.appendChild(filled);
        fillShape(svgDocument, filled);
        if (circumscribedCircle) {
            turning.appendChild(g.getOwnerDocument().createComment("Circumscribed circle of " + shape));
            Element circumscribed = circumscribedCircle( g.getOwnerDocument(), svgDocument, shape);
            turning.appendChild(circumscribed);
            if (touchingPoints) {
                // they turn with the figure
                for (FieldVector2<C, C> point : shape.circumscribedCircleTouches().toList()) {
                    turning.appendChild(dot(g.getOwnerDocument(), point, svgDocument.stroke()));
                }
            }
        }
        if (period != null) {
            Element rotate = createElement(g.getOwnerDocument(), "animateTransform");
            rotate.setAttribute("attributeName", "transform");
            rotate.setAttribute("type", "rotate");
            // around the turning point, in the coordinates of the figure itself
            String around = format(turningPoint.getX().doubleValue()) + " " + format(turningPoint.getY().doubleValue());
            rotate.setAttribute("from", "0 " + around);
            rotate.setAttribute("to", "360 " + around);
            rotate.setAttribute("dur", seconds());
            rotate.setAttribute("repeatCount", "indefinite");
            turning.appendChild(rotate);
        }
        if (circumscribedRectangle) {
            g.appendChild(g.getOwnerDocument().createComment("Circumscribed rectangle of " + shape));
            Element circumscribed = circumscribedRectangle(g.getOwnerDocument(), svgDocument);
            if (period != null) {
                animateRectangle(circumscribed);
            }
            g.appendChild(circumscribed);
            if (touchingPoints) {
                rectangleTouches(g);
            }
        }
    }

    /**
     * A dot where the figure touches what is drawn around it, in its color.
     */
    private static Element dot(Document doc, FieldVector2<?, ?> point, String color) {
        Element dot = createElement(doc, "circle");
        dot.setAttribute("cx", format(point.getX().doubleValue()));
        dot.setAttribute("cy", format(point.getY().doubleValue()));
        dot.setAttribute("r", "1.2");
        dot.setAttribute("class", SVG.CIRCUMSCRIBED);
        dot.setAttribute("stroke", "none");
        dot.setAttribute("fill", color);
        dot.setAttribute("fill-opacity", "0.6");
        return dot;
    }

    /**
     * The dots where the figure touches the sides of the upright rectangle around it: if it turns, they move along
     * them, calculated for a number of moments of the turn, like the rectangle.
     */
    private void rectangleTouches(Element g) {
        List<FieldVector2<C, C>> touches = located.circumscribedRectangleTouches();
        List<List<FieldVector2<C, C>>> frames = new ArrayList<>();
        if (period != null) {
            for (int i = 0; i < FRAMES; i++) {
                frames.add(turned(i).circumscribedRectangleTouches());
            }
        }
        for (int side = 0; side < touches.size(); side++) {
            Element dot = dot(g.getOwnerDocument(), touches.get(side), "blue");
            if (period != null) {
                int s = side;
                animate(dot, "cx", frames.stream().map(f -> format(f.get(s).getX().doubleValue())).toList());
                animate(dot, "cy", frames.stream().map(f -> format(f.get(s).getY().doubleValue())).toList());
            }
            g.appendChild(dot);
        }
    }

    /**
     * The figure at frame {@code i} of a turn: turned around the turning point.
     */
    private LocatedFigure<C, C, Figure<C, C>> turned(int i) {
        return located.rotate(Angle.turns(RationalNumber.of(i, FRAMES)), turningPoint);
    }

    private String seconds() {
        return period.toMillis() / 1000d + "s";
    }

    /**
     * Lets the upright rectangle around the turning figure change with it: it is calculated for a number of moments of
     * the turn.
     */
    private void animateRectangle(Element rect) {
        List<String> x = new ArrayList<>();
        List<String> y = new ArrayList<>();
        List<String> width = new ArrayList<>();
        List<String> height = new ArrayList<>();
        for (int i = 0; i < FRAMES; i++) {
            LocatedFigure<C, C, Rectangle<C, C>> around = turned(i).circumscribedRectangle();
            Rectangle<C, C> rectangle = around.shape();
            x.add(format(rectangle.width().doubleValue() / -2 + around.location().getX().doubleValue()));
            y.add(format(rectangle.height().doubleValue() / -2 + around.location().getY().doubleValue()));
            width.add(format(rectangle.width().doubleValue()));
            height.add(format(rectangle.height().doubleValue()));
        }
        animate(rect, "x", x);
        animate(rect, "y", y);
        animate(rect, "width", width);
        animate(rect, "height", height);
    }

    private static String format(double value) {
        // adding 0.0 turns -0.0 into 0.0, so that what rounds to 0 is not written as -0.000
        return String.format(Locale.ROOT, "%.3f", Math.round(value * 1000) / 1000d + 0.0);
    }

    /**
     * An {@code <animate>} of the values during a turn, back to the first at the end.
     */
    private void animate(Element element, String attribute, List<String> values) {
        Element animate = createElement(element.getOwnerDocument(), "animate");
        animate.setAttribute("attributeName", attribute);
        animate.setAttribute("dur", seconds());
        animate.setAttribute("repeatCount", "indefinite");
        StringJoiner joined = new StringJoiner(";");
        values.forEach(joined::add);
        joined.add(values.get(0));
        animate.setAttribute("values", joined.toString());
        element.appendChild(animate);
    }

    abstract void fillShape(SVGFiguresDocument<E, C>  svgDocument, Element g);

    /**
     * The circle around the figure, around its own origin: it is drawn in the group that is placed and turns.
     */
    protected Element circumscribedCircle(Document doc, SVGFiguresDocument<E, C>  svgDocument,  Figure<E, C> shape) {

        var circleLocatedShape = shape.circumscribedCircle();

        Circle<?, ?> circle = circleLocatedShape.shape();
        FieldVector2<?, ?> offset = circleLocatedShape.location();
        Element circumscribed = createElement(doc, "circle");
        circumscribed.setAttribute("r", "" + circle.radius().doubleValue());
        circumscribed.setAttribute("cx", "" + offset.getX().doubleValue());
        circumscribed.setAttribute("cy", "" + offset.getY().doubleValue());
        // so that it can be styled, e.g. to stand out against another background
        circumscribed.setAttribute("class", SVG.CIRCUMSCRIBED);
        circumscribed.setAttribute("stroke", svgDocument.stroke());
        circumscribed.setAttribute("stroke-opacity", "0.3");
        circumscribed.setAttribute("stroke-dasharray", "1,1");
        circumscribed.setAttribute("stroke-width", "0.2");
        circumscribed.setAttribute("fill", "none");
        circumscribedCircleAttributes.accept(circumscribed);

        return circumscribed;
    }

    /**
     * The upright rectangle around the figure as it is placed.
     */
    protected Element circumscribedRectangle(Document doc, SVGFiguresDocument<E, C> svgDocument) {

        var circumscribedRectangle = located.circumscribedRectangle();

        Rectangle<?, ?> rect = circumscribedRectangle.shape();
        FieldVector2<?, ?> offset = circumscribedRectangle.location();
        Element circumscribed = createElement(doc, "rect");
        circumscribed.setAttribute("x", "" + (rect.width().doubleValue() / -2 + offset.getX().doubleValue()));
        circumscribed.setAttribute("y", "" + (rect.height().doubleValue() / -2 + offset.getY().doubleValue()));
        circumscribed.setAttribute("height", "" + rect.height().doubleValue());
        circumscribed.setAttribute("width", "" + rect.width().doubleValue());
        circumscribed.setAttribute("class", SVG.CIRCUMSCRIBED);
        circumscribed.setAttribute("stroke", "blue");
        circumscribed.setAttribute("stroke-opacity", "0.3");
        circumscribed.setAttribute("stroke-dasharray", "2,1");
        circumscribed.setAttribute("stroke-width", "0.6");
        circumscribed.setAttribute("fill", "none");
        circumscribedRectangleAttributes.accept(circumscribed);

        return circumscribed;
    }

}

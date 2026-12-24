package org.meeuw.test.math.shapes.dim2;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import java.util.logging.Logger;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;


import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.test.math.shapes.ShapeTheory;

import static org.assertj.core.api.Assertions.within;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;


public interface FigureTheory<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>,  F extends Figure<E, C>> extends ShapeTheory<F> {


     /**
     * For any non-null reference values x and y, x.equals(y)
     * should return true if and only if y.equals(x) returns true.
     */
    @Property
    default void timesTwoAndTimesAHalf(@ForAll(DATAPOINTS) F x) {
        assertThat(x.times(2).times(0.5)).isEqualTo(x);
        assertThat(x.times(2).times(0.5).eq(x)).isTrue();
    }

    @Property
    default void timesRandom(@ForAll(DATAPOINTS) F x, @ForAll(RANDOMS) Random random) {
        E multiplier = x.field().nextRandom(random).abs();
        Figure<E, C> multiplied = x.times(multiplier);
        info("%s x %s = %s", x, multiplier, multiplied);
        // only approximately the same for uncertain numbers
        withLooseEquals(() -> assertThat(multiplied.times(multiplier.inverse())).isEqualTo(x));
    }


    @Property
    default void info(@ForAll(DATAPOINTS) F x) {
        Logger log = log();
        x.info().forEach(e -> log.info(e.key() + ": " + e.descriptionString()));
    }

    /**
     * The centroid is within the rectangle around the figure, and turned around it, it stays where it is.
     */
    @Property
    default void centroid(@ForAll(DATAPOINTS) F x) {
        FieldVector2<C, C> centroid = x.centroid();
        LocatedFigure<C, C, Rectangle<C, C>> around = x.circumscribedRectangle();
        // a figure may have a negative size, like a circle of a negative radius
        double width = Math.abs(around.shape().width().doubleValue());
        double height = Math.abs(around.shape().height().doubleValue());
        double margin = 1e-9 * Math.max(1, width + height);
        assertThat(Math.abs(centroid.getX().doubleValue() - around.location().getX().doubleValue()))
            .as("x of %s of %s", centroid, x).isLessThanOrEqualTo(width / 2 + margin);
        assertThat(Math.abs(centroid.getY().doubleValue() - around.location().getY().doubleValue()))
            .as("y of %s of %s", centroid, x).isLessThanOrEqualTo(height / 2 + margin);
        LocatedFigure<C, C, Figure<C, C>> turned = new LocatedFigure<>(x, FieldVector2.origin(x.field())).rotate(Angle.degrees(37), centroid);
        assertThat(turned.centroid().minus(centroid).abs().doubleValue()).as("turned %s", x).isLessThanOrEqualTo(margin);
    }

    @Property
    default void showCircumscribedCircle(@ForAll(DATAPOINTS) F x) {
        LocatedFigure<C ,C,  Circle<C, C>> circumscribed = x.circumscribedCircle();
        info("Circumscribed of %s is %s", x, circumscribed);
    }

    /**
     * The circumscribed circle is the smallest circle around the figure: it contains all of its boundary, touches it,
     * and is as large as the smallest circle around points densely along that boundary.
     */
    @Property
    default void circumscribedCircleIsSmallest(@ForAll(DATAPOINTS) F x) {
        List<FieldVector2<C, C>> boundary = boundary(x);
        if (boundary.isEmpty()) {
            return;
        }
        LocatedFigure<C, C, Circle<C, C>> circle = x.circumscribedCircle();
        double radius = circle.shape().radius().doubleValue();
        double furthest = boundary.stream().mapToDouble(p -> p.minus(circle.location()).abs().doubleValue()).max().orElseThrow();
        assertThat(furthest).as("the furthest point of %s from %s", x, circle).isCloseTo(radius, within(1e-6 * Math.max(1, radius)));
        // the boundary of curved figures is only sampled, so the circle around those points may be a bit smaller
        assertThat(Circle.around(boundary.stream()).shape().radius().doubleValue())
            .as("the smallest circle around %s", x)
            .isCloseTo(radius, within(1e-3 * Math.max(1, radius)));
    }

    /**
     * Where a figure touches its circumscribed circle is on it, and where it touches its circumscribed rectangle, turned,
     * is on its sides: that of the smallest x, the largest x, the smallest y and the largest y.
     */
    @Property
    default void touches(@ForAll(DATAPOINTS) F x, @ForAll(RANDOMS) Random random) {
        LocatedFigure<C, C, Circle<C, C>> circle = x.circumscribedCircle();
        double radius = circle.shape().radius().doubleValue();
        x.circumscribedCircleTouches().forEach(p ->
            assertThat(p.minus(circle.location()).abs().doubleValue()).as("%s on %s of %s", p, circle, x)
                .isCloseTo(radius, within(1e-6 * Math.max(1, radius))));

        Angle angle = Angle.degrees(random.nextInt(360));
        List<FieldVector2<C, C>> touches = x.circumscribedRectangleTouches(angle);
        if (touches.isEmpty()) {
            return;
        }
        assertThat(touches).hasSize(4);
        LocatedFigure<C, C, Rectangle<C, C>> rectangle = x.circumscribedRectangle(angle);
        double cx = rectangle.location().getX().doubleValue();
        double cy = rectangle.location().getY().doubleValue();
        double w = rectangle.shape().width().doubleValue() / 2;
        double h = rectangle.shape().height().doubleValue() / 2;
        double tolerance = 1e-6 * Math.max(1, Math.max(w, h));
        assertThat(touches.get(0).getX().doubleValue()).as("left of %s turned %s", x, angle).isCloseTo(cx - w, within(tolerance));
        assertThat(touches.get(1).getX().doubleValue()).as("right of %s turned %s", x, angle).isCloseTo(cx + w, within(tolerance));
        assertThat(touches.get(2).getY().doubleValue()).as("top of %s turned %s", x, angle).isCloseTo(cy - h, within(tolerance));
        assertThat(touches.get(3).getY().doubleValue()).as("bottom of %s turned %s", x, angle).isCloseTo(cy + h, within(tolerance));
    }

    /**
     * Points on the boundary of a figure: the vertices of a polygon, or points densely along an outline. None for
     * others.
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector2<C, C>> boundary(Figure<?, C> figure) {
        List<FieldVector2<C, C>> result = new ArrayList<>();
        if (figure instanceof Polygon<?, C> polygon) {
            polygon.vertices().forEach(result::add);
        } else if (figure instanceof OutlinedFigure<?, C> outlined) {
            for (Outline.Path<C> path : outlined.outline().paths()) {
                result.add(path.start());
                for (Outline.Segment<C> segment : path.segments()) {
                    if (segment instanceof Outline.Arc<C> arc) {
                        C step = arc.to().minus(arc.from()).dividedBy(256);
                        C angle = arc.from();
                        for (int i = 0; i <= 256; i++) {
                            result.add(arc.point(angle));
                            angle = angle.plus(step);
                        }
                    } else {
                        result.add(segment.end());
                    }
                }
            }
        }
        return result;
    }

    @Property
    default void showCircumscribedRectangle(@ForAll(DATAPOINTS) F x) {
        LocatedFigure<C, C, Rectangle<C, C>> circumscribed = x.circumscribedRectangle();
        info("Circumscribed rectangle of %s is %s", x, circumscribed);
    }

    @Property
    default void isExact(@ForAll(DATAPOINTS) F x) {
        info("%s is exact: %s", x, x.isExact());
        if (! x.field().elementsAreUncertain()) {
            assertThat(x.isExact()).isTrue();
        }
    }

    @Property
    default void rotateDegrees(@ForAll(DATAPOINTS) F x) {
        LocatedFigure<E, C, F> placed = LocatedFigure.atOrigin(x, Angle.degrees(30));
        assertThat(placed.rotate(Angle.degrees(360))).isEqualTo(placed);
        assertThat(placed.shape()).isSameAs(x);
    }

    /**
     * Turned a quarter further, the rectangle around a figure is as wide as it was high, and the other way around. A
     * half further, it is the same again.
     */
    @Property
    default void circumscribedRectangleTurned(@ForAll(DATAPOINTS) F x, @ForAll(RANDOMS) Random random) {
        Angle angle = Angle.degrees(random.nextInt(360));
        Rectangle<C, C> rectangle = x.circumscribedRectangle(angle).shape();
        Rectangle<C, C> quarter = x.circumscribedRectangle(angle.plus(Angle.degrees(90))).shape();
        Rectangle<C, C> half = x.circumscribedRectangle(angle.plus(Angle.degrees(180))).shape();
        info("Turned %s, %s is in %s", angle, x, rectangle);
        assertThat(quarter.width().doubleValue()).isCloseTo(rectangle.height().doubleValue(), within(1e-6 * (1 + Math.abs(rectangle.height().doubleValue()))));
        assertThat(quarter.height().doubleValue()).isCloseTo(rectangle.width().doubleValue(), within(1e-6 * (1 + Math.abs(rectangle.width().doubleValue()))));
        assertThat(half.width().doubleValue()).isCloseTo(rectangle.width().doubleValue(), within(1e-6 * (1 + Math.abs(rectangle.width().doubleValue()))));
        assertThat(half.height().doubleValue()).isCloseTo(rectangle.height().doubleValue(), within(1e-6 * (1 + Math.abs(rectangle.height().doubleValue()))));
        // and at least as large as the figure
        assertThat(Math.abs(rectangle.area().doubleValue())).isGreaterThanOrEqualTo(Math.abs(x.area().doubleValue()) * (1 - 1e-6));
    }







}

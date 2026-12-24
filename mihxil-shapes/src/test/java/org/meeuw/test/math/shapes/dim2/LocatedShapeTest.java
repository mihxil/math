package org.meeuw.test.math.shapes.dim2;

import lombok.extern.java.Log;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.dim2.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

@Log
public class LocatedShapeTest {

    final Circle<RealNumber, RealNumber> circle = new Circle<>(element(5.0));

    @Test
    void atOriginShape() {
        var located = LocatedFigure.atOrigin(circle);
        assertThat(located.shape()).isSameAs(circle);
    }

    @Test
    void atOriginLocation() {
        var located = LocatedFigure.atOrigin(circle);
        assertThat(located.location().isZero()).isTrue();
    }

    @Test
    void atOriginToString() {
        var located = LocatedFigure.atOrigin(circle);
        log.info("Located shape: " + located);
        // At origin, no " at " suffix
        assertThat(located.toString()).doesNotContain(" at ");
    }

    @Test
    void withLocationToString() {
        var location = FieldVector2.of(element(1.0), element(2.0));
        var located = new LocatedFigure<>(circle, location);
        log.info("Located shape at offset: " + located);
        assertThat(located.toString()).contains(" at ");
    }

    @Test
    void equalsAndHashCode() {
        var a = LocatedFigure.atOrigin(circle);
        var b = LocatedFigure.atOrigin(circle);
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    /**
     * Turned a quarter, a rectangle lies the other way, and so does the rectangle around it, which is moved with it.
     */
    @Test
    void turnedAndMoved() {
        var rectangle = new Rectangle<>(element(2.0), element(1.0));
        var located = new LocatedFigure<>(rectangle, FieldVector2.of(element(10.0), element(20.0)), Angle.degrees(90));
        var around = located.circumscribedRectangle();
        assertThat(around.shape().width().doubleValue()).isCloseTo(1, within(1e-9));
        assertThat(around.shape().height().doubleValue()).isCloseTo(2, within(1e-9));
        assertThat(around.location().getX().doubleValue()).isCloseTo(10, within(1e-9));
        assertThat(around.location().getY().doubleValue()).isCloseTo(20, within(1e-9));
        assertThat(located.shape()).isSameAs(rectangle);
        assertThat(located.toString()).startsWith("Rectangle{2x1} turned " + Angle.degrees(90) + " at ");
    }

    /**
     * With the y-axis down, a positive angle turns the x-axis to the y-axis.
     */
    @Test
    void place() {
        var located = new LocatedFigure<>(circle, FieldVector2.of(element(10.0), element(20.0)), Angle.degrees(90));
        FieldVector2<RealNumber, RealNumber> placed = located.place(FieldVector2.of(element(1.0), element(0.0)));
        assertThat(placed.getX().doubleValue()).isCloseTo(10, within(1e-9));
        assertThat(placed.getY().doubleValue()).isCloseTo(21, within(1e-9));
    }

    /**
     * The circle around a triangle is not around its origin: placed, its center turns with it.
     */
    @Test
    void circumscribedCircle() {
        var triangle = new Triangle<>(element(3.0), element(4.0), element(5.0));
        var own = triangle.circumscribedCircle();
        var located = LocatedFigure.atOrigin(triangle, Angle.degrees(180));
        var placed = located.circumscribedCircle();
        assertThat(placed.shape().radius().doubleValue()).isCloseTo(own.shape().radius().doubleValue(), within(1e-9));
        assertThat(placed.location().getX().doubleValue()).isCloseTo(-own.location().getX().doubleValue(), within(1e-9));
        assertThat(placed.location().getY().doubleValue()).isCloseTo(-own.location().getY().doubleValue(), within(1e-9));
    }

    /**
     * The arcs of an outline turn too: a stadium turned a quarter is as wide as it was high.
     */
    @Test
    void outlineTurned() {
        var stadium = new Stadium<>(element(1.0), element(2.0));
        var around = stadium.circumscribedRectangle(Angle.degrees(90)).shape();
        assertThat(around.width().doubleValue()).isCloseTo(2, within(1e-9));
        assertThat(around.height().doubleValue()).isCloseTo(4, within(1e-9));
    }

    /**
     * The info about the rectangle around it is about the figure as it is placed.
     */
    @Test
    void info() {
        var rectangle = new Rectangle<>(element(2.0), element(1.0));
        var located = LocatedFigure.atOrigin(rectangle, Angle.degrees(90));
        String around = located.info().filter(i -> i.key() == Info.Key.CIRCUMSCRIBED_RECTANGLE).findFirst().orElseThrow().descriptionString();
        assertThat(around).isEqualTo(located.circumscribedRectangle().shape().parametersString());
        assertThat(around).isNotEqualTo(rectangle.circumscribedRectangle().shape().parametersString());
    }

    @Test
    void rotate() {
        var located = LocatedFigure.atOrigin(circle, Angle.degrees(30));
        assertThat(located.rotate(Angle.degrees(60)).angle()).isEqualTo(Angle.degrees(90));
        assertThat(located.rotate(Angle.degrees(60))).isNotEqualTo(located);
    }
}

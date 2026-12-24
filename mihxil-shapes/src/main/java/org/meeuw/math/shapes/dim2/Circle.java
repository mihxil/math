package org.meeuw.math.shapes.dim2;

import jakarta.validation.constraints.Min;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.Formula;
import org.meeuw.math.NonExact;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.areExact;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A circle as a two-dimensional shape, defined by its radius only.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Circle">Wikipedia: Circle</a>
 * @since 0.15
 */

public class Circle<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Figure<E, C> {

    @Symbol("r")
    private final E radius;
    private final ScalarField<E, C> field;

    /**
     */
    public Circle(@Min(0) E radius) {
        this.radius = radius;
        this.field = radius.getStructure();
    }

    @Override
    public Stream<Info> info() {
        return Stream.concat(
            Figure.super.info(),
            Stream.of(
                new Info(Info.Key.RADIUS, Suppliers.wrap(this::radius)),
                new Info(Info.Key.DIAMETER, Suppliers.wrap(this::diameter))
            )
        );
    }


    @Override
    public Circle<E, C> times(E multiplier) {
        return new Circle<>(radius.times(multiplier));
    }
    @Override
    public Circle<E, C> dividedBy(@NotZero long divisor) {
        return new Circle<>(radius.dividedBy(divisor));
    }

    @Override
    public Circle<E, C> times(long multiplier) {
        return new Circle<>(radius.times(multiplier));
    }

    @Override
    public Circle<E, C> times(double multiplier) {
        return new Circle<>(radius.times(multiplier));
    }

    public E radius() {
        return radius;
    }

    @Override
    @NonExact("Area can only be computed well for complete scalar fields")
    @Formula("pi * r^2")
    public C area() {
        return field.pi().times(radius.sqr().complete());
    }

    @Override
    public Circle<C, C> complete() {
        return new Circle<>(radius.complete());
    }

    /**
     * {@inheritDoc}
     * <p>
     * For a circle, the circumscribed rectangle is a square with the diameter as side length, at the origin, however
     * it is turned.
     */
    @Override
    public LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {
        C diameter = diameter().complete();
        return atOrigin(
            new Rectangle<>(diameter, diameter)
        );
    }

    /**
     * {@inheritDoc}
     * <p>
     * For a circle, the circumscribed circle is the circle itself, at the origin.
     */
    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return atOrigin(new Circle<>(radius.complete()));
    }

    /**
     * The smallest circle around the given points, located at its center. It goes through two of them, at the ends of
     * a diameter, or three.
     *
     * @param points at least one point
     * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem">Wikipedia: Smallest-circle problem</a>
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> LocatedFigure<C, C, Circle<C, C>> around(Stream<FieldVector2<C, C>> points) {
        return SmallestCircle.around(points.toList());
    }

    /**
     * {@inheritDoc}
     * <p>
     * However it is turned, the points left, right, above and below its center.
     */
    @Override
    public List<FieldVector2<C, C>> circumscribedRectangleTouches(Angle angle) {
        C r = radius.complete();
        C zero = r.getStructure().zero();
        return List.of(FieldVector2.of(r.negation(), zero), FieldVector2.of(r, zero), FieldVector2.of(zero, r.negation()), FieldVector2.of(zero, r));
    }

    public LocatedFigure<E, C, Circle<E, C>> exactCircumscribedCircle() {
        return atOrigin(new Circle<>(radius));
    }

    @Override
    public ScalarField<E, C> field() {
        return field;
    }

    @Formula("2 * r")
    public E diameter() {
        return radius.times(2);
    }

    @Override
    @Formula("2 * pi * r")
    public C perimeter() {
        return field.pi().times(radius.times(2).complete());
    }


    @Override
    public String toString() {
        return "Circle{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return radius.toString();
    }

    @Override
    public boolean isExact() {
        return Figure.super.isExact() || areExact(radius);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Circle::radius);
    }

    @Override
    public boolean eq(Figure<E, C> other) {
        if (!(other instanceof Circle<E, C> circle)) {
            return false;
        }
        return  this.radius.eq(circle.radius);
    }


    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return radius.hashCode();
    }
}

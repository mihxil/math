package org.meeuw.math.shapes.dim2;

import jakarta.validation.constraints.Min;

import java.util.Iterator;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.areExact;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * Represents a rectangle defined by its width and height, both of which must be non-negative scalar.
 * This class provides methods to perform various geometric calculations such as rotation, area, perimeter,
 * diagonal length, and aspect ratio.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Rectangle">Wikipedia: Rectangle</a>
 * @since 0.15
 */
public class Rectangle<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> implements Polygon<E, C> {

    @Symbol("w")
    protected final E width;
    @Symbol("h")
    protected final E height;

    protected final ScalarField<E, C> field;


    /**
     *  @param width  the width of the rectangle, it must be non-negative
     *  @param height the height of the rectangle, it must be non-negative
     */
    public Rectangle(@Min(0) E width, @Min(0) E height) {
        this.width = width;
        this.height = height;
        this.field = width.getStructure();
    }


    public static Rectangle<RealNumber, RealNumber> of(double width, double height) {
        return new Rectangle<>(RealNumber.of(width), RealNumber.of(height));
    }

    public static Rectangle<RationalNumber, BigDecimalElement> of(long width, long height) {
        return new Rectangle<>(RationalNumber.of(width), RationalNumber.of(height));
    }

    public E width() {
        return width;
    }

    public E height() {
        return height;
    }

    /**
     * Checks if the rectangle is vertical, meaning its width is smaller than its height.
     *
     * @return true if the rectangle is vertical, false otherwise
     */
    public boolean vertical() {
        return width.lt(height);
    }

    /**
     * {@inheritDoc}
     * <p>
     * Not turned, that is the rectangle itself. Turned by {@code a}, it is {@code w |cos a| + h |sin a|} wide and
     * {@code w |sin a| + h |cos a|} high.
     */
    @Override
    public LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {
        if (angle.isZero() || angle.isStraight()) {
            return LocatedFigure.atOrigin(complete());
        }
        if (angle.plus(angle).isStraight()) {
            // a quarter of a turn, either way
            return LocatedFigure.atOrigin(new Rectangle<>(height.complete(), width.complete()));
        }
        C a = angle.radians(field.completedField());
        C sin = a.sin().abs();
        C cos = a.cos().abs();
        C cWidth = width.complete();
        C cHeight = height.complete();
        return LocatedFigure.atOrigin(new Rectangle<>(
            cWidth.times(cos).plus(cHeight.times(sin)),
            cWidth.times(sin).plus(cHeight.times(cos))
        ));
    }

    public LocatedFigure<E, C, Rectangle<E, C>> exactCircumscribedRectangle() {
        return LocatedFigure.atOrigin(this);
    }

    /**
     * The rectangle, with its sides parallel to the axes, around the given points, located at its center.
     *
     * @param points at least one point
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> LocatedFigure<C, C, Rectangle<C, C>> around(Stream<FieldVector2<C, C>> points) {
        Iterator<FieldVector2<C, C>> iterator = points.iterator();
        FieldVector2<C, C> first = iterator.next();
        C minX = first.getX();
        C maxX = minX;
        C minY = first.getY();
        C maxY = minY;
        while (iterator.hasNext()) {
            FieldVector2<C, C> p = iterator.next();
            minX = AbstractFigure.min(minX, p.getX());
            maxX = AbstractFigure.max(maxX, p.getX());
            minY = AbstractFigure.min(minY, p.getY());
            maxY = AbstractFigure.max(maxY, p.getY());
        }
        return new LocatedFigure<>(
            new Rectangle<>(maxX.minus(minX), maxY.minus(minY)),
            FieldVector2.of(minX.plus(maxX).dividedBy(2), minY.plus(maxY).dividedBy(2))
        );
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        C radius = diagonal().dividedBy(2);
        Circle<C, C> circle = new Circle<>(radius);
        return atOrigin(circle);
    }

    @Override
    public ScalarField<E, C> field() {
        return field;
    }

    /**
     *
     * Calculates the area of the rectangle by multiplying its width and height.
     */
    @Override
    @Formula("w * h")
    public C area() {
        return exactArea().complete();
    }

    @Formula("w * h")
    public E exactArea() {
        return  width.times(height);
    }

    @Override
    public Rectangle<C, C> complete() {
        return new Rectangle<>(width.complete(), height.complete());
    }

    /**
     * Calculates the perimeter of the rectangle by summing twice the width and twice the height.
     * The result is returned as a long to accommodate larger values.
     *
     * @return the perimeter of the rectangle
     */
    @Override
    @Formula("2 * (w + h)")
    public C perimeter() {
        return exactPerimeter().complete();
    }

    @Formula("2 * (w + h)")
    public E exactPerimeter() {
        return width.times(2).plus(height.times(2));
    }

    /**
     * Calculates the diagonal length of the rectangle using the Pythagorean theorem.
     * The diagonal is computed as the square root of the sum of the squares of the width and height.
     *
     * @return the length of the diagonal
     * @see <a href="https://en.wikipedia.org/wiki/Rectangle#Formulae">Wikipedia: Rectangle, Formulae</a>
     */
    @Formula("sqrt(w^2 + h^2)")
    public C diagonal() {
        return  width.sqr().plus(height.sqr()).sqrt();
    }

    /**
     * The {@link #diagonal()}, exactly: in the field of the sides, if it has the square root, like
     * {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}, which always has it if the sides are
     * rational.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if the square root is not in the field
     * @since 1.1
     */
    @Formula("sqrt(w^2 + h^2)")
    public E exactDiagonal() {
        return ExactSquareRootElement.exactSqrt(width.sqr().plus(height.sqr()));
    }

    /**
     * Checks if the rectangle is a square, meaning its width and height are equal.
     *
     * @return true if the rectangle is a square, false otherwise
     */
    public boolean isSquare() {
        return width.eq(height);
    }

    /**
     * Returns the aspect ratio of the rectangle in the format "width:height".
     * The values are reduced to their simplest form using the greatest common divisor ({@link IntegerUtils#gcd(int, int) GCD}).
     *
     * @return a string representing the aspect ratio
     */
    public String aspectRatio() {
        long gcd = IntegerUtils.gcd(width.longValue(), height.longValue());
        return String.format("%s:%s", width.dividedBy(gcd).longValue(), height.dividedBy(gcd).longValue());
    }

    /**
     * Returns the aspect ratio of the rectangle in the format "width:height".
     * The values are reduced to their simplest form using the greatest common divisor ({@link IntegerUtils#gcd(int, int) GCD}).
     *
     * @return a string representing the aspect ratio
     * @since 0.19
     */
    public RationalNumber aspectRational() {
        return RationalNumber.of(width.bigIntegerValue(), height.bigIntegerValue());
    }


    @Override
    public String toString() {
        return "Rectangle{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return width() + "x" +  height();
    }

    @Override
    public boolean eq(Figure<E, C> other) {
        if (!(other instanceof Rectangle<E, C> rectangle)) {
            return false;
        }
        return  this.width.eq(rectangle.width) && this.height.eq(rectangle.height);
    }

    @Override
    public Rectangle<E, C> times(E multiplier) {
        return new Rectangle<>(
            width.times(multiplier),
            height.times(multiplier)
        );
    }

    @Override
    public Rectangle<E, C> dividedBy(@NotZero long divisor) {
        return new Rectangle<>(
            width.dividedBy(divisor),
            height.dividedBy(divisor)
        );
    }

    @Override
    public Rectangle<E, C> times(long multiplier) {
        return new Rectangle<>(
            width.times(multiplier),
            height.times(multiplier)
        );
    }

    @Override
    public Rectangle<E, C> times(double multiplier) {
         return new Rectangle<>(
            width.times(multiplier),
            height.times(multiplier)
        );
    }


    @SuppressWarnings("unchecked")
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return width.hashCode()  + 31 * height.hashCode() + 13 * field.hashCode();
    }

    @Override
    public int numberOfEdges() {
        return 4;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        return exactVertices().map(FieldVector2::complete);
    }

    public Stream<FieldVector2<E, C>> exactVertices() {
        E halfWidth = width.dividedBy(2);
        E halfHeight = height.dividedBy(2);
        return Stream.of(
            FieldVector2.of(halfWidth.negation(), halfHeight.negation()),
            FieldVector2.of(halfWidth, halfHeight.negation()),
            FieldVector2.of(halfWidth, halfHeight),
            FieldVector2.of(halfWidth.negation(), halfHeight)
        );
    }

    public FieldVector2<E, C> asVector() {
        return FieldVector2.of(width, height);
    }

    @Override
    public boolean isExact() {
        return Polygon.super.isExact() || areExact(width, height);
    }



    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Rectangle::width, Rectangle::height);
    }


}

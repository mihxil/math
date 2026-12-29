package org.meeuw.math.shapes.dim2;

import jakarta.validation.constraints.Min;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.checkerframework.checker.units.qual.radians;
import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dihedral.DihedralGroup;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;

import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.areExact;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * Regular polygon with n sides, all of equal length.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon">Wikipedia: Regular polygon</a>
 */
public  class RegularPolygon<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> implements Polygon<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E size;
    private final ScalarField<E, C> field;


    /**
     *
     * @param n Number of sides
     * @param size Length of each side
     */
    public RegularPolygon(@Min(3) int n, E size) {
        this.n = n;
        this.size = size;
        this.field = size.getStructure();
    }


    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> RegularPolygon<C, C> withCircumScribedRadius(int n, E radius) {
        return new RegularPolygon<>(n,
            radius.complete().times(2).times(radius.getStructure().pi().dividedBy(n).sin())
        );
    }

    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> RegularPolygon<E, C> withCircumScribedRadiusFloor(int n, E radius) {

        return new RegularPolygon<>(n,
            radius.complete().times(2).times(radius.getStructure().pi().dividedBy(n).sin()).floor().approx(radius.getStructure())
        );
    }

    public E size() {
        return size;
    }
    public int n() {
        return n;
    }
    @Override
    @Formula("n * a")
    public C perimeter() {
        return exactPerimeter().complete();
    }

    @Formula("n * a")
    public E exactPerimeter() {
        return size.times(n);
    }

    @Override
    @Formula("n * a^2 * cot(pi / n) / 4")
    public C area() {
        return field.pi().dividedBy(n).cot()
            .times(size.sqr().complete()).times(n).dividedBy(4);
    }

    @Override
    public RegularPolygon<C, C> complete() {
        return new RegularPolygon<>(n, size.complete());
    }

    public DihedralGroup dihedralGroup() {
        return DihedralGroup.of(n);
    }
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> RegularPolygon<E, C> of(DihedralGroup group, E size) {
        return new RegularPolygon<>(group.getN(), size);
    }

    /**
     * Its center, the origin.
     *
     * @since 1.1
     */
    @Override
    public FieldVector2<C, C> centroid() {
        return FieldVector2.origin(field.completedField());
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return atOrigin(new Circle<>(circumscribedRadius()));
    }

    @Override
    public ScalarField<E, C> field() {
        return field;
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Angles">Wikipedia: Regular polygon, Angles</a>
     */
    @Formula("(n - 2) * pi / n")
    public C interiorAngle() {
        return field.pi().times(n - 2).dividedBy(n);
    }

    /**
     * The apothem. The source gives twice that, the distance from a side to the opposite one.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon">Wikipedia: Regular polygon</a>
     */
    @Formula("a * cot(pi / n) / 2")
    public C inscribedRadius() {
        return field.pi().dividedBy(n).cot().times(size.complete()).dividedBy(2);
    }

    public Circle<C, C> inscribedCircle() {
        return new Circle<>(inscribedRadius());
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Circumradius">Wikipedia: Regular polygon, Circumradius</a>
     */
    @Formula("a / (2 * sin(pi / n))")
    public C circumscribedRadius() {
        return size.complete().dividedBy(field.pi().dividedBy(n).sin().times(2));
    }


    @Override
    public String toString() {
        return parametersString() + (size.isOne() ? "" : ", size: %s".formatted(size));
    }

    /**
     * Schläfli symbol
     */
    @Override
    public String parametersString() {
        return String.format("{%d}", n);
    }


    @Override
    public boolean eq(Figure<E, C> other) {
        if (!(other instanceof RegularPolygon<E, C> ngon)) {
            return false;
        }
        return this.size.eq(ngon.size) && this.n == ngon.n;
    }

    @Override
    public RegularPolygon<E, C> times(E multiplier) {
        E newSize = size.times(multiplier);
        return new RegularPolygon<>(n, newSize);
    }

    @Override
    public RegularPolygon<E, C> dividedBy(@NotZero long divisor) {
        E newSize = size.dividedBy(divisor);
        return new RegularPolygon<>(n, newSize);
    }

    @Override
    public RegularPolygon<E, C> times(long multiplier) {
        return new RegularPolygon<>(n, size.times(multiplier));
    }

    @Override
    public RegularPolygon<E, C> times(double multiplier) {
        return new RegularPolygon<>(n, size.times(multiplier));
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return size.hashCode() + 31 * n + 13 * field.hashCode();
    }

    @Override
    public int numberOfEdges() {
        return n;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C radius = circumscribedRadius();
        C step = field.pi().times(2).dividedBy(n);
        C offset;
        if (n % 2 == 1) {
            offset = field.pi().dividedBy(2).negation();
        } else if (n % 4 == 0) {
            offset = field.pi().dividedBy(n).negation();
        } else {
            offset = field.zero().complete();
        }
        return IntStream.range(0, n)
            .mapToObj(i -> {
                @radians C angle = offset.plus(step.times(i));
                return FieldVector2.of(
                    angle.cos().times(radius), angle.sin().times(radius)
                );
            });
    }


    @Override
    public boolean isExact() {
        return Polygon.super.isExact() || areExact(size);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, RegularPolygon::n, RegularPolygon::size);
    }

}

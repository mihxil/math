package org.meeuw.math.shapes.dim3;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.UncertainUtils;
import org.meeuw.math.validation.NotZero;

/**
 * A sphere, defined by its radius.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Sphere">Wikipedia: Sphere</a>
 */
@Getter
public class Sphere<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> implements Solid<F, C> {

    @Symbol("r")
    private final F radius;
    private final ScalarField<F, C> field;

    public Sphere(F radius) {
        this.radius = radius;
        this.field = radius.getStructure();
    }

    /**
     * {@code 4/3 π r³}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Sphere#Enclosed_volume">Wikipedia: Sphere, Enclosed volume</a>
     */
    @Formula("4 * pi * r^3 / 3")
    @Override
    public C volume() {
        return radius.pow(3).complete().times(field.pi().times(4)).dividedBy(3);
    }
    @Formula("4 * pi * r^2")
    @Override
    public C surfaceArea() {
        return radius.sqr().complete().times(field.pi()).times(4);
    }

    /**
     * The smallest sphere around the given points, located at its center. It goes through two, three or four of them.
     *
     * @param points at least one point
     * @see <a href="https://en.wikipedia.org/wiki/Bounding_sphere">Wikipedia: Bounding sphere</a>
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, Sphere<C, C>> around(Stream<FieldVector3<C, C>> points) {
        return SmallestSphere.around(points.toList());
    }

    /**
     * The sphere itself.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return LocatedSolid.atOrigin(complete());
    }

    /**
     * The cube with edges of twice the radius, however it is turned.
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        C diameter = radius.complete().times(2);
        return LocatedSolid.atOrigin(new RectangularCuboid<>(diameter, diameter, diameter));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The middle of each face of the cube, at a radius from the center along an axis, however it is turned.
     *
     * @since 1.1
     */
    @Override
    public List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        C r = radius.complete();
        C zero = r.getStructure().zero();
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            for (C value : List.of(r.negation(), r)) {
                result.add(FieldVector3.of(axis == 0 ? value : zero, axis == 1 ? value : zero, axis == 2 ? value : zero));
            }
        }
        return result;
    }

    @Override
    public Sphere<C, C> complete() {
        return new Sphere<>(radius.complete());
    }

    @Override
    public ScalarField<F, C> field() {
        return field;
    }

    @Override
    public boolean eq(Solid<F, C> other) {
        if (!(other instanceof Sphere<F, C> o)) {
            return false;
        }
        return this.radius.eq(o.radius);
    }

    @Override
    public Sphere<F, C> times(F multiplier) {
        return new Sphere<>(radius.times(multiplier));
    }

    @Override
    public Sphere<F, C> dividedBy(@NotZero long divisor) {
        return new Sphere<>(radius.dividedBy(divisor));
    }



    @Override
    public Sphere<F, C> times(long multiplier) {
        return new Sphere<>(radius.times(multiplier));
    }

    @Override
    public Sphere<F, C> times(double multiplier) {
        return new Sphere<>(radius.times(multiplier));
    }

    @Override
    public String toString() {
        return "Sphere{radius=" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return radius.toString();
    }

    /**
     * See {@link Shape#equals(Shape, Object)}.
     */
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return radius.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return UncertainUtils.strictlyEqual(this, o, Sphere::radius);
    }

}

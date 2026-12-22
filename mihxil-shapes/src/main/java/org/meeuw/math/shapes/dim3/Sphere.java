package org.meeuw.math.shapes.dim3;

import lombok.Getter;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.UncertainUtils;
import org.meeuw.math.validation.NotZero;

@Getter
public class Sphere<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> implements Solid<F, C> {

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
    @Override
    public C volume() {
        return radius.pow(3).complete().times(field.pi().times(4)).dividedBy(3);
    }
    @Override
    public C surfaceArea() {
        return radius.sqr().complete().times(field.pi()).times(4);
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

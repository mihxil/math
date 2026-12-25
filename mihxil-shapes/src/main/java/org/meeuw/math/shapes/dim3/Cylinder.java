/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.math.shapes.dim3;

import java.util.List;
import java.util.stream.Stream;

import lombok.Getter;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A right circular cylinder: two circles of the same {@link #radius()}, one {@link #height()} above the other, joined
 * by a curved side. It stands upright: the circles are horizontal, and the y-axis (pointing down) is its axis, so the
 * top circle is at {@code y = -height/2}, and the bottom one at {@code y = height/2}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Cylinder">Wikipedia: Cylinder</a>
 * @since 1.1
 */
@Getter
public class Cylinder<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Solid<E, C> {

    @Symbol("r")
    private final E radius;
    @Symbol("h")
    private final E height;

    /**
     * @param radius the radius of the circles
     * @param height the distance between the circles
     */
    public Cylinder(E radius, E height) {
        this.radius = radius;
        this.height = height;
    }

    /**
     * Through both circles: its radius is {@code √(r² + (h/2)²)}.
     */
    /**
     * As wide and deep as the circle, and as high as the solid.
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        return Polyhedra.cuboidAroundTwoCircles(radius.complete(), radius.complete(), height.complete(), orientation);
    }

    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        C r = radius.complete();
        C halfHeight = height.complete().dividedBy(2);
        return LocatedSolid.atOrigin(new Sphere<>(r.sqr().plus(halfHeight.sqr()).sqrt()));
    }

    /**
     * {@inheritDoc}
     * <p>
     * None: it touches it along its circles.
     */
    @Override
    public Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        return Touching.pointsOnSphere(circumscribedSphere(), rims());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Its two circles.
     */
    @Override
    public Stream<CircleInSpace<C>> circumscribedSphereTouchingCircles() {
        return Touching.circlesOnSphere(circumscribedSphere(), rims());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Where its circles reach furthest, turned.
     */
    @Override
    public List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        return Touching.onFaces(rims(), orientation);
    }

    private List<CircleInSpace<C>> rims() {
        return Touching.rims(radius.complete(), radius.complete(), height.complete());
    }

    /**
     * {@code π r² h}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cylinder#Volume">Wikipedia: Cylinder, Volume</a>
     */
    @Formula("pi * r^2 * h")
    @Override
    public C volume() {
        return radius.sqr().times(height).complete().times(field().pi());
    }

    /**
     * {@code 2 π r (r + h)}: the two circles and the side.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cylinder#Surface_area">Wikipedia: Cylinder, Surface area</a>
     */
    @Formula("2 * pi * r * (r + h)")
    @Override
    public C surfaceArea() {
        return radius.times(radius.plus(height)).complete().times(field().pi()).times(2);
    }

    @Override
    public Cylinder<C, C> complete() {
        return new Cylinder<>(radius.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return radius.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Cylinder<E, C> o && radius.eq(o.radius) && height.eq(o.height);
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
        return Cylinder.class.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Cylinder::radius, Cylinder::height);
    }

    @Override
    public Cylinder<E, C> times(E multiplier) {
        return new Cylinder<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public Cylinder<E, C> dividedBy(@NotZero long divisor) {
        return new Cylinder<>(radius.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Cylinder<E, C> times(long multiplier) {
        return new Cylinder<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public Cylinder<E, C> times(double multiplier) {
        return new Cylinder<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Cylinder{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return "radius: " + radius + ", height: " + height;
    }
}

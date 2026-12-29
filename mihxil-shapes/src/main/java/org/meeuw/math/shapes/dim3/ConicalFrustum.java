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
 * A frustum of a right circular {@link Cone}: a cone of which the top is cut off, parallel to the base. The base is a
 * circle with {@link #radius()}, the top one with {@link #topRadius()}, {@link #height()} above it. Like the cone it
 * stands upright: the base at {@code y = height/2}, the top at {@code y = -height/2} (y points down). With a top radius
 * equal to the radius it is a {@link Cylinder}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Frustum">Wikipedia: Frustum</a>
 * @since 1.1
 */
@Getter
public class ConicalFrustum<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Solid<E, C> {

    @Symbol("r1")
    private final E radius;
    @Symbol("r2")
    private final E topRadius;
    @Symbol("h")
    private final E height;

    /**
     * @param radius    the radius of the base
     * @param topRadius the radius of the top
     * @param height    the distance between the base and the top
     */
    public ConicalFrustum(E radius, E topRadius, E height) {
        this.radius = radius;
        this.topRadius = topRadius;
        this.height = height;
    }

    /**
     * The distance between the circles, along the side.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Frustum#Surface_area">Wikipedia: Frustum, Surface area</a>
     */
    @Formula("sqrt((r1 - r2)^2 + h^2)")
    public C slantHeight() {
        return height.sqr().plus(radius.minus(topRadius).sqr()).complete().sqrt();
    }

    /**
     * As wide and deep as the widest circle, and as high as the solid.
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        return Polyhedra.cuboidAroundTwoCircles(radius.complete(), topRadius.complete(), height.complete(), orientation);
    }

    /**
     * Through both circles, or, if one of them is far wider, around that one.
     */
    /**
     * At {@code h (R² + 2Rr + 3r²) / (4 (R² + Rr + r²))} above the base, with {@code R} the {@link #radius()} and
     * {@code r} the {@link #topRadius()}: calculated by us, by integrating over the height. With {@code r = 0} it is the
     * quarter of the height of a {@link Cone#centroid() cone}, and with {@code r = R} the middle of a cylinder.
     *
     * @since 1.1
     */
    @Override
    public FieldVector3<C, C> centroid() {
        C big = radius.complete();
        C small = topRadius.complete();
        C h = height.complete();
        C above = big.sqr().plus(big.times(small).times(2)).plus(small.sqr().times(3)).times(h)
            .dividedBy(big.sqr().plus(big.times(small)).plus(small.sqr()).times(4));
        C zero = field().completedField().zero();
        return FieldVector3.of(zero, h.dividedBy(2).minus(above), zero);
    }

    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return Polyhedra.sphereAroundTwoCircles(radius.complete(), topRadius.complete(), height.complete());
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
     * Both circles, or, if one of them is far wider, that one.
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
        return Touching.rims(radius.complete(), topRadius.complete(), height.complete());
    }

    /**
     * {@code π h (r₁² + r₁ r₂ + r₂²) / 3}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Frustum#Volume">Wikipedia: Frustum, Volume</a>
     */
    @Formula("pi * h * (r1^2 + r1 * r2 + r2^2) / 3")
    @Override
    public C volume() {
        C r = radius.complete();
        C t = topRadius.complete();
        return r.sqr().plus(r.times(t)).plus(t.sqr()).times(height.complete()).times(field().pi()).dividedBy(3);
    }

    /**
     * {@code π (r₁² + r₂² + (r₁ + r₂) s)}, with {@code s} the {@link #slantHeight() slant height}: the circles and the
     * side.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Frustum#Surface_area">Wikipedia: Frustum, Surface area</a>
     */
    @Formula("pi * (r1^2 + r2^2 + (r1 + r2) * sqrt((r1 - r2)^2 + h^2))")
    @Override
    public C surfaceArea() {
        C r = radius.complete();
        C t = topRadius.complete();
        return r.sqr().plus(t.sqr()).plus(r.plus(t).times(slantHeight())).times(field().pi());
    }

    @Override
    public ConicalFrustum<C, C> complete() {
        return new ConicalFrustum<>(radius.complete(), topRadius.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return radius.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof ConicalFrustum<E, C> o && radius.eq(o.radius) && topRadius.eq(o.topRadius) && height.eq(o.height);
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
        return ConicalFrustum.class.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, ConicalFrustum::radius, ConicalFrustum::topRadius, ConicalFrustum::height);
    }

    @Override
    public ConicalFrustum<E, C> times(E multiplier) {
        return new ConicalFrustum<>(radius.times(multiplier), topRadius.times(multiplier), height.times(multiplier));
    }

    @Override
    public ConicalFrustum<E, C> dividedBy(@NotZero long divisor) {
        return new ConicalFrustum<>(radius.dividedBy(divisor), topRadius.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public ConicalFrustum<E, C> times(long multiplier) {
        return new ConicalFrustum<>(radius.times(multiplier), topRadius.times(multiplier), height.times(multiplier));
    }

    @Override
    public ConicalFrustum<E, C> times(double multiplier) {
        return new ConicalFrustum<>(radius.times(multiplier), topRadius.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "ConicalFrustum{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return "radius: " + radius + ", top radius: " + topRadius + ", height: " + height;
    }
}

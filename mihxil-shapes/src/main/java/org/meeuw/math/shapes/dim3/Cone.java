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
 * A right circular cone: a circle with {@link #radius()}, and an apex {@link #height()} above its center. Like
 * {@link Pyramid}, it stands upright: the base is horizontal at {@code y = height/2}, and the apex is above it at
 * {@code y = -height/2} (the y-axis points down).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Cone">Wikipedia: Cone</a>
 * @since 1.1
 */
@Getter
public class Cone<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Solid<E, C> {

    @Symbol("r")
    private final E radius;
    @Symbol("h")
    private final E height;

    /**
     * @param radius the radius of the base
     * @param height the distance of the apex to the base
     */
    public Cone(E radius, E height) {
        this.radius = radius;
        this.height = height;
    }

    /**
     * The distance of the apex to the circle of the base: {@code √(r² + h²)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cone#Slant_height">Wikipedia: Cone, Slant height</a>
     */
    @Formula("sqrt(r^2 + h^2)")
    public C slantHeight() {
        return radius.sqr().plus(height.sqr()).complete().sqrt();
    }

    /**
     * Through the apex and the circle of the base, or, for a flat cone, around the base.
     */
    /**
     * As wide and deep as the circle, and as high as the solid.
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        return Polyhedra.cuboidAroundTwoCircles(radius.complete(), field().completedField().zero(), height.complete(), orientation);
    }

    /**
     * A quarter of the height from the base to the apex: at {@code y = height/4}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_centroids">Wikipedia: List of centroids</a>
     * @since 1.1
     */
    @Override
    public FieldVector3<C, C> centroid() {
        C zero = field().completedField().zero();
        return FieldVector3.of(zero, height.complete().dividedBy(4), zero);
    }

    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return Polyhedra.sphereAroundApexAndBase(radius.complete(), height.complete());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The apex, unless the cone is so flat that the sphere is around the base only.
     */
    @Override
    public Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        return Touching.pointsOnSphere(circumscribedSphere(), rims());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The circle of the base.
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
        return Touching.rims(radius.complete(), field().completedField().zero(), height.complete());
    }

    /**
     * {@code π r² h / 3}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cone#Volume">Wikipedia: Cone, Volume</a>
     */
    @Formula("pi * r^2 * h / 3")
    @Override
    public C volume() {
        return radius.sqr().times(height).complete().times(field().pi()).dividedBy(3);
    }

    /**
     * {@code π r (r + s)}, with {@code s} the {@link #slantHeight() slant height}: the base and the side.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cone#Surface_area">Wikipedia: Cone, Surface area</a>
     */
    @Formula("pi * r * (r + sqrt(r^2 + h^2))")
    @Override
    public C surfaceArea() {
        return radius.complete().times(radius.complete().plus(slantHeight())).times(field().pi());
    }

    @Override
    public Cone<C, C> complete() {
        return new Cone<>(radius.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return radius.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Cone<E, C> o && radius.eq(o.radius) && height.eq(o.height);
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
        return Cone.class.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Cone::radius, Cone::height);
    }

    @Override
    public Cone<E, C> times(E multiplier) {
        return new Cone<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public Cone<E, C> dividedBy(@NotZero long divisor) {
        return new Cone<>(radius.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Cone<E, C> times(long multiplier) {
        return new Cone<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public Cone<E, C> times(double multiplier) {
        return new Cone<>(radius.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Cone{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return "radius: " + radius + ", height: " + height;
    }
}

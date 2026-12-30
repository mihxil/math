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

import lombok.Getter;

import java.util.*;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.Uncertain;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A ring torus, centered at the origin, around the y-axis (like a {@link Cylinder}): the points at the distance
 * {@code r}, its minor radius, from the circle of radius {@code R}, its major radius, around the y-axis in the plane
 * {@code y = 0}. The major radius must be larger than the minor one, so that it has a hole, and does not intersect
 * itself, like a horn torus ({@code R = r}) or a spindle torus ({@code R < r}).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Torus#Geometry">Wikipedia: Torus, Geometry</a>
 * @since 1.1
 */
@Getter
public class Torus<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> implements Solid<F, C> {

    /**
     * The radius of the circle the middle of the tube goes around.
     */
    @Symbol("R")
    private final F majorRadius;
    /**
     * The radius of the tube.
     */
    @Symbol("r")
    private final F minorRadius;
    private final ScalarField<F, C> field;

    /**
     * @param majorRadius the distance of the middle of the tube to the axis
     * @param minorRadius the radius of the tube: positive, and smaller than the major radius
     * @throws IllegalArgumentException if the minor radius is not positive, or not smaller than the major radius
     */
    public Torus(F majorRadius, F minorRadius) {
        if (!minorRadius.isPositive() || !mayBeLess(minorRadius, majorRadius)) {
            throw new IllegalArgumentException("The minor radius " + minorRadius + " must be positive, and smaller than the major radius " + majorRadius);
        }
        this.majorRadius = majorRadius;
        this.minorRadius = minorRadius;
        this.field = majorRadius.getStructure();
    }

    /**
     * Whether {@code a} is less than {@code b}, or may be, if they are uncertain and equal within their uncertainty. To
     * reject only tori that certainly are not ring tori.
     */
    private static <E extends ScalarFieldElement<E, ?>> boolean mayBeLess(E a, E b) {
        int compare = a.compareTo(b);
        return compare < 0 || (compare == 0 && !(exact(a) && exact(b)));
    }

    private static boolean exact(Object value) {
        return !(value instanceof Uncertain uncertain) || uncertain.isExact();
    }

    /**
     * {@code 2 π² R r²}: the area of the circle of the tube, times the length of the circle its middle goes around.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Torus#Geometry">Wikipedia: Torus, Geometry</a>
     */
    @Formula("2 * pi^2 * R * r^2")
    @Override
    public C volume() {
        return majorRadius.times(minorRadius.sqr()).complete().times(field.pi().sqr().times(2));
    }

    /**
     * {@code 4 π² R r}: the circumference of the tube, times the length of the circle its middle goes around.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Torus#Geometry">Wikipedia: Torus, Geometry</a>
     */
    @Formula("4 * pi^2 * R * r")
    @Override
    public C surfaceArea() {
        return majorRadius.times(minorRadius).complete().times(field.pi().sqr().times(4));
    }

    /**
     * One: a torus is the simplest solid with a hole.
     */
    @Override
    public int holes() {
        return 1;
    }

    /**
     * The sphere of radius {@code R + r} around its center.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return LocatedSolid.atOrigin(new Sphere<>(outerRadius()));
    }

    /**
     * {@inheritDoc}
     * <p>
     * Its outer equator, of radius {@code R + r}.
     */
    @Override
    public Stream<CircleInSpace<C>> circumscribedSphereTouchingCircles() {
        C zero = outerRadius().getStructure().zero();
        C one = outerRadius().getStructure().one();
        return Stream.of(new CircleInSpace<>(FieldVector3.of(zero, zero, zero), FieldVector3.of(zero, one, zero), outerRadius()));
    }

    /**
     * {@inheritDoc}
     * <p>
     * A torus is the circle of radius {@code R} widened by a ball of radius {@code r}. With its axis turned to the unit
     * vector {@code a}, that circle reaches {@code R √(1 - aᵢ²)} from the center along the axis {@code i}, so the torus
     * {@code R √(1 - aᵢ²) + r} (calculated by us).
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        FieldVector3<C, C> axis = axis(orientation);
        List<C> sizes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            sizes.add(majorRadius.complete().times(inPlane(axis.get(i))).plus(minorRadius.complete()).times(2));
        }
        return LocatedSolid.atOrigin(new RectangularCuboid<>(sizes.get(0), sizes.get(1), sizes.get(2)));
    }

    /**
     * {@inheritDoc}
     * <p>
     * Along the axis {@code i}, the point of the circle of radius {@code R} furthest that way, {@code R} times the unit
     * vector along {@code eᵢ - aᵢ a}, plus {@code r eᵢ}. If the axis {@code a} is along {@code eᵢ}, the torus touches the
     * face along a circle, of which the middle is {@code r eᵢ} (calculated by us).
     */
    @Override
    public List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        FieldVector3<C, C> axis = axis(orientation);
        C zero = axis.getX().getStructure().zero();
        C one = axis.getX().getStructure().one();
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            FieldVector3<C, C> unit = FieldVector3.of(i == 0 ? one : zero, i == 1 ? one : zero, i == 2 ? one : zero);
            FieldVector3<C, C> point = unit.times(minorRadius.complete());
            C length = inPlane(axis.get(i));
            if (length.doubleValue() > 1e-12) {
                FieldVector3<C, C> direction = unit.minus(axis.times(axis.get(i))).dividedBy(length);
                point = point.plus(direction.times(majorRadius.complete()));
            }
            result.add(point.negation());
            result.add(point);
        }
        return result;
    }

    /**
     * {@code √(1 - a²)}: the length of the part of a unit vector along an axis that is perpendicular to the axis of the
     * torus, of which {@code a} is the component along it.
     */
    private C inPlane(C a) {
        C square = a.getStructure().one().minus(a.sqr());
        return square.doubleValue() <= 0 ? a.getStructure().zero() : square.sqrt();
    }

    private FieldVector3<C, C> axis(Rotation<C> orientation) {
        C zero = majorRadius.complete().getStructure().zero();
        C one = majorRadius.complete().getStructure().one();
        return orientation.rotate(FieldVector3.of(zero, one, zero));
    }

    private C outerRadius() {
        return majorRadius.plus(minorRadius).complete();
    }

    @Override
    public Torus<C, C> complete() {
        return new Torus<>(majorRadius.complete(), minorRadius.complete());
    }

    @Override
    public ScalarField<F, C> field() {
        return field;
    }

    @Override
    public boolean eq(Solid<F, C> other) {
        return other instanceof Torus<F, C> o && majorRadius.eq(o.majorRadius) && minorRadius.eq(o.minorRadius);
    }

    @Override
    public Torus<F, C> times(F multiplier) {
        return new Torus<>(majorRadius.times(multiplier), minorRadius.times(multiplier));
    }

    @Override
    public Torus<F, C> dividedBy(@NotZero long divisor) {
        return new Torus<>(majorRadius.dividedBy(divisor), minorRadius.dividedBy(divisor));
    }

    @Override
    public Torus<F, C> times(long multiplier) {
        return new Torus<>(majorRadius.times(multiplier), minorRadius.times(multiplier));
    }

    @Override
    public Torus<F, C> times(double multiplier) {
        return new Torus<>(majorRadius.times(multiplier), minorRadius.times(multiplier));
    }

    @Override
    public String toString() {
        return "Torus{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return majorRadius + ", " + minorRadius;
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
        return Objects.hash(majorRadius, minorRadius);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Torus::majorRadius, Torus::minorRadius);
    }
}

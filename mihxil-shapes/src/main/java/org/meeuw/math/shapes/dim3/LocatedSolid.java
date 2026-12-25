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

import lombok.EqualsAndHashCode;

import org.meeuw.functional.Suppliers;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Located;

import static org.meeuw.math.abstractalgebra.dim3.FieldVector3.origin;

/**
 * Solids only have a size, and are defined around the origin. Placed, a solid is turned by an
 * {@link #orientation() orientation} around that origin, and then moved to a {@link #location()}, so that it can be
 * anywhere in space. This is the three-dimensional counterpart of {@link org.meeuw.math.shapes.dim2.LocatedFigure}.
 *
 * @since 1.1
 */
@EqualsAndHashCode
public class LocatedSolid<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>, S extends Solid<F, C>>
    implements Located<F, C, S> {

    private final S shape;
    private final FieldVector3<F, C> location;
    private final Rotation<C> orientation;

    public LocatedSolid(S shape, FieldVector3<F, C> location) {
        this(shape, location, null);
    }

    /**
     * @param shape       the solid
     * @param location    where its origin is placed
     * @param orientation how it is turned around its origin, or {@code null} for not at all
     */
    public LocatedSolid(S shape, FieldVector3<F, C> location, Rotation<C> orientation) {
        this.shape = shape;
        this.location = location;
        this.orientation = orientation == null ? RotationGroup.of(shape.field().completedField()).one() : orientation;
    }

    public static <
        F extends ScalarFieldElement<F, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Solid<F, C>> LocatedSolid<F, C, S> atOrigin(S shape) {
        return new LocatedSolid<>(shape, origin(shape.field()));
    }

    /**
     * A located solid with the origin as location, turned by the given rotation.
     */
    public static <
        F extends ScalarFieldElement<F, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Solid<F, C>> LocatedSolid<F, C, S> atOrigin(S shape, Rotation<C> orientation) {
        return new LocatedSolid<>(shape, origin(shape.field()), orientation);
    }

    @Override
    public S shape() {
        return shape;
    }

    public FieldVector3<F, C> location() {
        return location;
    }

    /**
     * How the solid is turned around its own origin, before it is moved to its {@link #location()}: an element of the
     * {@link RotationGroup rotation group}, which is {@link Rotation#isOne() one} if it is not turned.
     */
    public Rotation<C> orientation() {
        return orientation;
    }

    /**
     * The same solid at the same location, turned further around its own origin: first as it was, then by the given
     * rotation.
     */
    public LocatedSolid<F, C, S> rotate(Rotation<C> rotation) {
        return new LocatedSolid<>(shape, location, rotation.times(orientation));
    }

    /**
     * The same solid, turned further around a point of it: that point stays where it is.
     *
     * @param around the point, given around the solid's own origin, like its {@link Solid#centroid() centroid}
     * @since 1.1
     */
    public <S2 extends Solid<C, C>> LocatedSolid<C, C, S2> rotate(Rotation<C> rotation, FieldVector3<C, C> around) {
        LocatedSolid<C, C, S2> complete = complete();
        LocatedSolid<C, C, S2> turned = complete.rotate(rotation);
        FieldVector3<C, C> shift = place(around).minus(turned.place(around));
        return new LocatedSolid<>(turned.shape(), turned.location().plus(shift), turned.orientation());
    }

    /**
     * The {@link Solid#centroid() centroid} of the solid as it is placed.
     *
     * @since 1.1
     */
    public FieldVector3<C, C> centroid() {
        return place(shape.centroid());
    }

    /**
     * Where a point of the solid, given around its own origin, is when the solid is placed: turned, and moved to the
     * location.
     */
    public FieldVector3<C, C> place(FieldVector3<C, C> point) {
        return (orientation.isOne() ? point : orientation.rotate(point)).plus(location.complete());
    }

    @SuppressWarnings("unchecked")
    public <S2 extends Solid<C, C>> LocatedSolid<C, C, S2> complete() {
        S2 complete = (S2) shape().complete();
        return new LocatedSolid<>(complete, location.complete(), orientation);
    }

    /**
     * The rectangular cuboid, with its faces parallel to the axes, around the solid as it is placed.
     *
     * @see Solid#circumscribedCuboid(Rotation)
     */
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid() {
        LocatedSolid<C, C, RectangularCuboid<C, C>> cuboid = shape.circumscribedCuboid(orientation);
        return new LocatedSolid<>(cuboid.shape(), cuboid.location().plus(location.complete()));
    }

    /**
     * The sphere around the solid as it is placed.
     *
     * @see Solid#circumscribedSphere()
     */
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        LocatedSolid<C, C, Sphere<C, C>> sphere = shape.circumscribedSphere();
        return new LocatedSolid<>(sphere.shape(), place(sphere.location()));
    }

    /**
     * Where the solid, as it is placed, touches its {@link #circumscribedSphere() circumscribed sphere}.
     *
     * @see Solid#circumscribedSphereTouches()
     * @since 1.1
     */
    public Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        return shape.circumscribedSphereTouches().map(this::place);
    }

    /**
     * The circles along which the solid, as it is placed, touches its {@link #circumscribedSphere() circumscribed
     * sphere}.
     *
     * @see Solid#circumscribedSphereTouchingCircles()
     * @since 1.1
     */
    public Stream<CircleInSpace<C>> circumscribedSphereTouchingCircles() {
        return shape.circumscribedSphereTouchingCircles().map(c -> c.place(orientation, location.complete()));
    }

    /**
     * Where the solid, as it is placed, touches its {@link #circumscribedCuboid() circumscribed cuboid}: a point on each
     * of its faces.
     *
     * @see Solid#circumscribedCuboidTouches(Rotation)
     * @since 1.1
     */
    public List<FieldVector3<C, C>> circumscribedCuboidTouches() {
        return shape.circumscribedCuboidTouches(orientation).stream().map(p -> p.plus(location.complete())).toList();
    }

    public String parametersString() {
        return shape.parametersString() + "," + location;
    }

    /**
     * The solid, and if it is moved, where to. Not how it is turned: a matrix says little at a glance.
     */
    @Override
    public String toString() {
        String placement = placementString();
        return shape() + (placement.isEmpty() ? "" : " " + placement);
    }

    /**
     * What there is to know about the solid, with the rectangular cuboid around it as it is placed.
     */
    @Override
    public Stream<Info> info() {
        return shape.info().map(i -> i.key() == Info.Key.CIRCUMSCRIBED_CUBOID ?
            new Info(i.key(), Suppliers.wrap(() -> circumscribedCuboid().shape().parametersString())) : i);
    }

    /**
     * Where the solid is placed. Its orientation is not written: a rotation in space is not easily read.
     */
    @Override
    public String placementString() {
        return location.isZero() ? "" : "at " + location();
    }
}

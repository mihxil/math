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
package org.meeuw.math.shapes.dim2;

import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim2.Rotation2;
import org.meeuw.math.shapes.*;

import static org.meeuw.math.abstractalgebra.dim2.FieldVector2.origin;


/**
 * A {@link Figure} placed in the plane. A figure itself only has a size, and is defined around its own origin: e.g.
 * {@link Polygon#vertices()} returns the vertices of the polygon around the origin. Placed, it is turned by an
 * {@link #angle()} around that origin, and then moved to a {@link #location()}.
 * <p>
 * This, for example, is also needed by calls like {@link Figure#circumscribedRectangle()}, which returns a rectangle
 * that may not be exactly centered at the origin, and by {@link #circumscribedRectangle()}, which depends on how the
 * figure is turned.
 */
@EqualsAndHashCode
public class LocatedFigure<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>, S extends Figure<F, C>>
    implements Located<F, C, S> {

    private final S shape;
    private final FieldVector2<F, C> location;
    private final Angle angle;

    public LocatedFigure(S shape, FieldVector2<F, C> location) {
        this(shape, location, Angle.ZERO);
    }

    /**
     * @param shape    the figure
     * @param location where its origin is placed
     * @param angle    how far it is turned around its origin, or {@code null} for not at all
     * @since 1.1
     */
    public LocatedFigure(S shape, FieldVector2<F, C> location, Angle angle) {
        this.shape = shape;
        this.location = location;
        this.angle = angle == null ? Angle.ZERO : angle;
    }

    /**
     * A located shape with the origin as location, not turned.
     */
    public static <
        F extends ScalarFieldElement<F, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Figure<F, C>> LocatedFigure<F, C, S> atOrigin(S shape) {
        return atOrigin(shape, Angle.ZERO);
    }

    /**
     * A located shape with the origin as location, turned by the given angle.
     *
     * @since 1.1
     */
    public static <
        F extends ScalarFieldElement<F, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Figure<F, C>> LocatedFigure<F, C, S> atOrigin(S shape, Angle angle) {
        return new LocatedFigure<>(shape, origin(shape.field()), angle);
    }

    @Override
    public S shape() {
        return shape;
    }

    public FieldVector2<F, C> location() {
        return location;
    }

    /**
     * How far the figure is turned around its own origin, before it is moved to its {@link #location()}.
     *
     * @since 1.1
     */
    public Angle angle() {
        return angle;
    }

    /**
     * The same figure at the same location, turned further around its own origin.
     *
     * @since 1.1
     */
    public LocatedFigure<F, C, S> rotate(Angle rotation) {
        return new LocatedFigure<>(shape, location, angle.plus(rotation));
    }

    /**
     * The same figure, turned further around a point of it: that point stays where it is.
     *
     * @param around the point, given around the figure's own origin, like its {@link Figure#centroid() centroid}
     * @since 1.1
     */
    public <S2 extends Figure<C, C>> LocatedFigure<C, C, S2> rotate(Angle rotation, FieldVector2<C, C> around) {
        LocatedFigure<C, C, S2> complete = complete();
        LocatedFigure<C, C, S2> turned = complete.rotate(rotation);
        // where the point is now, minus where it would be turned
        FieldVector2<C, C> shift = place(around).minus(turned.place(around));
        return new LocatedFigure<>(turned.shape(), turned.location().plus(shift), turned.angle());
    }

    /**
     * The {@link Figure#centroid() centroid} of the figure as it is placed.
     *
     * @since 1.1
     */
    public FieldVector2<C, C> centroid() {
        return place(shape.centroid());
    }

    /**
     * How the figure is turned, as an element of the rotation group.
     *
     * @since 1.1
     */
    public Rotation2<C> rotation() {
        return angle.rotation(shape.field().completedField());
    }

    /**
     * Where a point of the figure, given around its own origin, is when the figure is placed: turned, and moved to the
     * location.
     *
     * @since 1.1
     */
    public FieldVector2<C, C> place(FieldVector2<C, C> point) {
        return (angle.isZero() ? point : rotation().apply(point)).plus(location.complete());
    }

    @SuppressWarnings("unchecked")
    public <S2 extends Figure<C, C>> LocatedFigure<C, C, S2> complete() {
        S2 complete = (S2) shape().complete();
        return new LocatedFigure<>(complete, location.complete(), angle);
    }

    /**
     * The rectangle, with its sides parallel to the axes, around the figure as it is placed.
     *
     * @see Figure#circumscribedRectangle(Angle)
     * @since 1.1
     */
    public LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle() {
        LocatedFigure<C, C, Rectangle<C, C>> rectangle = shape.circumscribedRectangle(angle);
        return new LocatedFigure<>(rectangle.shape(), rectangle.location().plus(location.complete()));
    }

    /**
     * The circle around the figure as it is placed.
     *
     * @see Figure#circumscribedCircle()
     * @since 1.1
     */
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        LocatedFigure<C, C, Circle<C, C>> circle = shape.circumscribedCircle();
        return new LocatedFigure<>(circle.shape(), place(circle.location()));
    }

    /**
     * Where the figure, as it is placed, touches its {@link #circumscribedCircle() circumscribed circle}.
     *
     * @see Figure#circumscribedCircleTouches()
     * @since 1.1
     */
    public Stream<FieldVector2<C, C>> circumscribedCircleTouches() {
        return shape.circumscribedCircleTouches().map(this::place);
    }

    /**
     * Where the figure, as it is placed, touches its {@link #circumscribedRectangle() circumscribed rectangle}: a point
     * on each of its sides.
     *
     * @see Figure#circumscribedRectangleTouches(Angle)
     * @since 1.1
     */
    public List<FieldVector2<C, C>> circumscribedRectangleTouches() {
        return shape.circumscribedRectangleTouches(angle).stream().map(p -> p.plus(location.complete())).toList();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The rectangle around it is that around the figure as it is placed.
     */
    @Override
    public Stream<Info> info() {
        return shape.info().map(i -> i.key() == Info.Key.CIRCUMSCRIBED_RECTANGLE ?
            new Info(i.key(), Suppliers.wrap(() -> circumscribedRectangle().shape().parametersString())) : i);
    }

    public String parametersString() {
        return shape.parametersString() + "," + location + (angle.isZero() ? "" : "," + angle);
    }

    /**
     * The figure, and if it is turned or moved, how: like {@code Rectangle{2x1} turned 30° at (1, 2)}.
     */
    @Override
    public String toString() {
        String placement = placementString();
        return shape() + (placement.isEmpty() ? "" : " " + placement);
    }

    @Override
    public String placementString() {
        return ((angle.isZero() ? "" : "turned " + angle) + (location.isZero() ? "" : " at " + location())).trim();
    }
}

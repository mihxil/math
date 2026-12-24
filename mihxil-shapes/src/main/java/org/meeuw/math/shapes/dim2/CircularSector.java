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

import lombok.Getter;

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.Outline.*;

/**
 * A circular sector: the part of a disk between two of its radii, with the angle between them. Its center, the corner
 * between the radii, is at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Circular_sector">Wikipedia: Circular sector</a>
 * @since 1.1
 */
@Getter
public class CircularSector<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, CircularSector<E, C>> implements OutlinedFigure<E, C> {

    /**
     * The radius of the circle it is part of.
     */
    @Symbol("r")
    private final E radius;

    /**
     * The angle between its two radii (for a segment, between those to the ends of its chord).
     */
    private final Angle centralAngle;

    public CircularSector(E radius, Angle centralAngle) {
        super(radius.getStructure());
        if (!radius.isPositive() || centralAngle.isZero()) {
            throw new IllegalArgumentException("The radius " + radius + " and the angle " + centralAngle + " must be positive");
        }
        this.centralAngle = centralAngle;
        this.radius = radius;
    }

    @Override
    protected CircularSector<E, C> with(UnaryOperator<E> scale) {
        return new CircularSector<>(scale.apply(radius), centralAngle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("radius", radius);
        result.put("central angle", centralAngle);
        return result;
    }

    @Override
    public CircularSector<C, C> complete() {
        return new CircularSector<>(radius.complete(), centralAngle);
    }

    @Override
    @Formula("r * (theta + 2)")
    public C perimeter() {
        return radius.complete().times(theta().plus(field.completedField().one().times(2)));
    }

    @Override
    @Formula("theta * r^2 / 2")
    public C area() {
        return theta().times(radius.complete().sqr()).dividedBy(2);
    }

    @Override
    public Outline<C> outline() {
        Arc<C> arc = arc();
        return new Outline<>(List.of(new Path<>(FieldVector2.origin(field.completedField()), List.of(new Line<>(arc.start()), arc))));
    }

    /**
     * Its {@link #centralAngle() central angle}, in radians.
     */
    @Symbol("theta")
    public C theta() {
        return centralAngle.radians(field.completedField());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Up to half a circle, the smallest circle around its center and the ends of its arc, which contains the arc too:
     * up to a right angle, that is the circle through those three points, and up to half a circle, the one with the
     * chord as diameter. Beyond half a circle, it is the circle it is part of, since that is the smallest circle around
     * an arc of more than half a circle. Calculated by us.
     */
    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        Arc<C> arc = arc();
        if (theta().doubleValue() >= Math.PI) {
            return LocatedFigure.atOrigin(new Circle<>(radius.complete()));
        }
        return Circle.around(Stream.of(FieldVector2.origin(field.completedField()), arc.start(), arc.end()));
    }

    /**
     * Its arc: symmetric around the line up from the center.
     */
    private Arc<C> arc() {
        C up = field.pi().dividedBy(2).negation();
        C half = theta().dividedBy(2);
        return new Arc<>(FieldVector2.origin(field.completedField()), radius.complete(), up.minus(half), up.plus(half));
    }
}

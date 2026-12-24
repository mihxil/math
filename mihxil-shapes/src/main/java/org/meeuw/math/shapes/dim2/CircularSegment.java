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
 * A circular segment: the part of a disk cut off by a chord, given by the angle between the radii to the ends of the
 * chord. The center of the circle it is part of is at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Circular_segment">Wikipedia: Circular segment</a>
 * @since 1.1
 */
@Getter
public class CircularSegment<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, CircularSegment<E, C>> implements OutlinedFigure<E, C> {

    /**
     * The radius of the circle it is part of.
     */
    @Symbol("r")
    private final E radius;

    /**
     * The angle between its two radii (for a segment, between those to the ends of its chord).
     */
    private final Angle centralAngle;

    public CircularSegment(E radius, Angle centralAngle) {
        super(radius.getStructure());
        if (!radius.isPositive() || centralAngle.isZero()) {
            throw new IllegalArgumentException("The radius " + radius + " and the angle " + centralAngle + " must be positive");
        }
        this.centralAngle = centralAngle;
        this.radius = radius;
    }

    @Override
    protected CircularSegment<E, C> with(UnaryOperator<E> scale) {
        return new CircularSegment<>(scale.apply(radius), centralAngle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("radius", radius);
        result.put("central angle", centralAngle);
        return result;
    }

    @Override
    public CircularSegment<C, C> complete() {
        return new CircularSegment<>(radius.complete(), centralAngle);
    }

    @Override
    @Formula("r * theta + 2 * r * sin(theta / 2)")
    public C perimeter() {
        C r = radius.complete();
        return r.times(theta()).plus(r.times(2).times(theta().dividedBy(2).sin()));
    }

    @Override
    @Formula("r^2 * (theta - sin(theta)) / 2")
    public C area() {
        return radius.complete().sqr().times(theta().minus(theta().sin())).dividedBy(2);
    }

    @Override
    public Outline<C> outline() {
        Arc<C> arc = arc();
        return new Outline<>(List.of(new Path<>(arc.start(), List.of(arc))));
    }

    /**
     * Its {@link #centralAngle() central angle}, in radians.
     */
    /**
     * {@inheritDoc}
     * <p>
     * Up to half a circle, the circle with its chord as diameter, which contains the arc too. Beyond half a circle, it
     * is the circle it is part of, since that is the smallest circle around an arc of more than half a circle.
     * Calculated by us.
     */
    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        Arc<C> arc = arc();
        if (theta().doubleValue() >= Math.PI) {
            return LocatedFigure.atOrigin(new Circle<>(radius.complete()));
        }
        return Circle.around(Stream.of(arc.start(), arc.end()));
    }

    @Symbol("theta")
    public C theta() {
        return centralAngle.radians(field.completedField());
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

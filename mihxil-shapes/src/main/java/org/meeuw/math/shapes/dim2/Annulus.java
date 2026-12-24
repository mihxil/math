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
 * An annulus: the ring between two circles around the same center, the origin. Its perimeter is the length of both
 * its edges. Like a circle, it looks the same however it is turned, so it has no angle.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Annulus_(mathematics)">Wikipedia: Annulus</a>
 * @since 1.1
 */
@Getter
public class Annulus<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Annulus<E, C>> implements OutlinedFigure<E, C> {

    /**
     * The radius of the outer circle.
     */
    @Symbol("R")
    private final E outerRadius;
    /**
     * The radius of the inner circle, the hole.
     */
    @Symbol("r")
    private final E innerRadius;

    public Annulus(E outerRadius, E innerRadius) {
        super(outerRadius.getStructure(), Angle.ZERO);
        if (!innerRadius.isPositive() || !mayBeLess(innerRadius, outerRadius)) {
            throw new IllegalArgumentException("The inner radius " + innerRadius + " must be positive, and smaller than the outer radius " + outerRadius);
        }
        this.outerRadius = outerRadius;
        this.innerRadius = innerRadius;
    }

    /**
     * The same annulus, with its radii changed. Turned, it is the same.
     */
    @Override
    protected Annulus<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Annulus<>(scale.apply(outerRadius), scale.apply(innerRadius));
    }

    @Override
    public Annulus<E, C> rotate(Angle rotation) {
        return this; // an annulus is invariant under rotation
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("outerRadius", outerRadius);
        result.put("innerRadius", innerRadius);
        return result;
    }

    @Override
    public Annulus<C, C> complete() {
        return new Annulus<>(outerRadius.complete(), innerRadius.complete());
    }

    @Override
    @Formula("2 * pi * (R + r)")
    public C perimeter() {
        return field.pi().times(outerRadius.plus(innerRadius).complete()).times(2);
    }

    @Override
    @Formula("pi * (R^2 - r^2)")
    public C area() {
        return field.pi().times(outerRadius.sqr().minus(innerRadius.sqr()).complete());
    }

    @Override
    public Outline<C> outline() {
        return new Outline<>(List.of(circle(outerRadius.complete()), circle(innerRadius.complete())));
    }

    private Path<C> circle(C r) {
        C pi = field.pi();
        FieldVector2<C, C> center = FieldVector2.origin(field.completedField());
        C zero = field.completedField().zero();
        Arc<C> first = new Arc<>(center, r, zero, pi);
        return new Path<>(first.start(), List.of(first, new Arc<>(center, r, pi, pi.times(2))));
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return LocatedFigure.atOrigin(new Circle<>(outerRadius.complete()));
    }
}

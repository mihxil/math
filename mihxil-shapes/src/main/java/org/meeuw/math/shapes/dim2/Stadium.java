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
 * A stadium: a rectangle with half disks on two opposite sides, given by their radius and the length of the straight
 * sides. Its center is at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Stadium_(geometry)">Wikipedia: Stadium</a>
 * @since 1.1
 */
@Getter
public class Stadium<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Stadium<E, C>> implements OutlinedFigure<E, C> {

    /**
     * The radius of the half disks, half the width.
     */
    @Symbol("r")
    private final E radius;
    /**
     * The length of the straight sides.
     */
    @Symbol("a")
    private final E length;

    public Stadium(E radius, E length, Angle angle) {
        super(radius.getStructure(), angle);
        if (!radius.isPositive() || length.isNegative()) {
            throw new IllegalArgumentException("The radius " + radius + " must be positive, and the length " + length + " not negative");
        }
        this.radius = radius;
        this.length = length;
    }

    public Stadium(E radius, E length) {
        this(radius, length, Angle.ZERO);
    }

    @Override
    protected Stadium<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Stadium<>(scale.apply(radius), scale.apply(length), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("radius", radius);
        result.put("length", length);
        return result;
    }

    @Override
    public Stadium<C, C> complete() {
        return new Stadium<>(radius.complete(), length.complete(), angle);
    }

    @Override
    @Formula("2 * (pi * r + a)")
    public C perimeter() {
        return field.pi().times(radius.complete()).plus(length.complete()).times(2);
    }

    @Override
    @Formula("pi * r^2 + 2 * r * a")
    public C area() {
        return field.pi().times(radius.complete().sqr()).plus(radius.times(length).times(2).complete());
    }

    @Override
    public Outline<C> outline() {
        C r = radius.complete();
        C half = length.complete().dividedBy(2);
        C pi = field.pi();
        C quarter = pi.dividedBy(2);
        Arc<C> right = new Arc<>(turned(half, r.getStructure().zero()), r, turn().minus(quarter), turn().plus(quarter));
        Arc<C> left = new Arc<>(turned(half.negation(), r.getStructure().zero()), r, turn().plus(quarter), turn().plus(quarter).plus(pi));
        return new Outline<>(List.of(new Path<>(
            turned(half.negation(), r.negation()),
            List.of(new Line<>(right.start()), right, new Line<>(left.start()), left)
        )));
    }

    /**
     * How far it is turned, in radians.
     */
    private C turn() {
        return angle.radians(field.completedField());
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return LocatedFigure.atOrigin(new Circle<>(radius.plus(length.dividedBy(2)).complete()));
    }
}

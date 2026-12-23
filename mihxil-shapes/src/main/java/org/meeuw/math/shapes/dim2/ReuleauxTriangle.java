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
 * A Reuleaux triangle: three arcs, each around a corner of an equilateral triangle, joining the other two. It is as
 * wide in every direction: its width. Its center is at the origin, and a corner at the top.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Reuleaux_triangle">Wikipedia: Reuleaux triangle</a>
 * @since 1.1
 */
@Getter
public class ReuleauxTriangle<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, ReuleauxTriangle<E, C>> implements OutlinedFigure<E, C> {

    /**
     * Its width, the side of the triangle.
     */
    @Symbol("s")
    private final E width;

    public ReuleauxTriangle(E width, Angle angle) {
        super(width.getStructure(), angle);
        if (!width.isPositive()) {
            throw new IllegalArgumentException("The width must be positive: " + width);
        }
        this.width = width;
    }

    public ReuleauxTriangle(E width) {
        this(width, Angle.ZERO);
    }

    @Override
    protected ReuleauxTriangle<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new ReuleauxTriangle<>(scale.apply(width), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("width", width);
        return result;
    }

    @Override
    public ReuleauxTriangle<C, C> complete() {
        return new ReuleauxTriangle<>(width.complete(), angle);
    }

    @Override
    @Formula("pi * s")
    public C perimeter() {
        return field.pi().times(width.complete());
    }

    @Override
    @Formula("(pi - sqrt(3)) * s^2 / 2")
    public C area() {
        return field.pi().minus(field.completedField().one().times(3).sqrt()).times(width.complete().sqr()).dividedBy(2);
    }

    @Override
    public Outline<C> outline() {
        C s = width.complete();
        C pi = field.pi();
        C sixth = pi.dividedBy(6);
        List<Segment<C>> arcs = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            // around corner k, the arc opposite of it
            C direction = pi.times(2L * k).dividedBy(3).minus(pi.dividedBy(2)).plus(turn());
            C opposite = direction.plus(pi);
            arcs.add(new Arc<>(corner(k), s, opposite.minus(sixth), opposite.plus(sixth)));
        }
        return new Outline<>(List.of(new Path<>(((Arc<C>) arcs.get(0)).start(), arcs)));
    }

    /**
     * How far it is turned, in radians.
     */
    private C turn() {
        return angle.radians(field.completedField());
    }

    /**
     * The radius of the circle through its corners.
     */
    public C circumradius() {
        return width.complete().dividedBy(field.completedField().one().times(3).sqrt());
    }

    private FieldVector2<C, C> corner(int k) {
        C pi = field.pi();
        C direction = pi.times(2L * k).dividedBy(3).minus(pi.dividedBy(2)).plus(turn());
        C r = circumradius();
        return FieldVector2.of(direction.cos().times(r), direction.sin().times(r));
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return LocatedFigure.atOrigin(new Circle<>(circumradius()));
    }
}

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
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;

/**
 * A kite, given by the two parts in which its vertical diagonal, its axis, is divided by the horizontal one, and the
 * length of that horizontal diagonal. It is placed with the center of the rectangle around it at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Kite_(geometry)">Wikipedia: Kite</a>
 * @since 1.1
 */
@Getter
public class Kite<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Kite<E, C>> implements Polygon<E, C> {

    /**
     * The part of the vertical diagonal above the horizontal one.
     */
    @Symbol("p1")
    private final E top;
    /**
     * The part of the vertical diagonal below the horizontal one.
     */
    @Symbol("p2")
    private final E bottom;
    /**
     * The length of the horizontal diagonal.
     */
    @Symbol("q")
    private final E width;

    public Kite(E top, E bottom, E width, Angle angle) {
        super(top.getStructure(), angle);
        if (!top.isPositive() || !bottom.isPositive() || !width.isPositive()) {
            throw new IllegalArgumentException("Lengths must be positive: " + top + ", " + bottom + ", " + width);
        }
        this.top = top;
        this.bottom = bottom;
        this.width = width;
    }

    public Kite(E top, E bottom, E width) {
        this(top, bottom, width, Angle.ZERO);
    }

    @Override
    protected Kite<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Kite<>(scale.apply(top), scale.apply(bottom), scale.apply(width), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("top", top);
        result.put("bottom", bottom);
        result.put("width", width);
        return result;
    }

    @Override
    public Kite<C, C> complete() {
        return new Kite<>(top.complete(), bottom.complete(), width.complete(), angle);
    }

    @Override
    @Formula("2 * (sqrt(p1^2 + q^2 / 4) + sqrt(p2^2 + q^2 / 4))")
    public C perimeter() {
        C quarter = width.complete().sqr().dividedBy(4);
        return top.complete().sqr().plus(quarter).sqrt().plus(bottom.complete().sqr().plus(quarter).sqrt()).times(2);
    }

    @Override
    @Formula("(p1 + p2) * q / 2")
    public C area() {
        return top.plus(bottom).times(width).dividedBy(2).complete();
    }

    @Override
    public int numberOfEdges() {
        return 4;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C half = width.complete().dividedBy(2);
        C zero = half.getStructure().zero();
        return centered(List.of(
            FieldVector2.of(zero, top.complete().negation()), FieldVector2.of(half, zero),
            FieldVector2.of(zero, bottom.complete()), FieldVector2.of(half.negation(), zero)
        )).stream();
    }
}

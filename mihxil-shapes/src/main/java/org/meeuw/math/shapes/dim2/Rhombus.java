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
 * A rhombus, given by its two diagonals, the one horizontal, the other vertical. Its center is at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Rhombus">Wikipedia: Rhombus</a>
 * @since 1.1
 */
@Getter
public class Rhombus<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Rhombus<E, C>> implements Polygon<E, C> {

    /**
     * The length of the horizontal diagonal.
     */
    @Symbol("p")
    private final E p;
    /**
     * The length of the vertical diagonal.
     */
    @Symbol("q")
    private final E q;

    public Rhombus(E p, E q, Angle angle) {
        super(p.getStructure(), angle);
        if (!p.isPositive() || !q.isPositive()) {
            throw new IllegalArgumentException("Lengths must be positive: " + p + ", " + q);
        }
        this.p = p;
        this.q = q;
    }

    public Rhombus(E p, E q) {
        this(p, q, Angle.ZERO);
    }

    @Override
    protected Rhombus<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Rhombus<>(scale.apply(p), scale.apply(q), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("p", p);
        result.put("q", q);
        return result;
    }

    @Override
    public Rhombus<C, C> complete() {
        return new Rhombus<>(p.complete(), q.complete(), angle);
    }

    @Override
    @Formula("2 * sqrt(p^2 + q^2)")
    public C perimeter() {
        return p.complete().sqr().plus(q.complete().sqr()).sqrt().times(2);
    }

    @Override
    @Formula("p * q / 2")
    public C area() {
        return p.times(q).dividedBy(2).complete();
    }

    @Override
    public int numberOfEdges() {
        return 4;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C halfP = p.complete().dividedBy(2);
        C halfQ = q.complete().dividedBy(2);
        C zero = halfP.getStructure().zero();
        return Stream.of(
            turned(halfP, zero), turned(zero, halfQ), turned(halfP.negation(), zero), turned(zero, halfQ.negation())
        );
    }
}

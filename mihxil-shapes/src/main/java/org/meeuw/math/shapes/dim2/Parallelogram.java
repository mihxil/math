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
 * A parallelogram, given by the length of its base, its height, and how far its top side is shifted along the base.
 * It is placed with the center of the rectangle around it at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Parallelogram">Wikipedia: Parallelogram</a>
 * @since 1.1
 */
@Getter
public class Parallelogram<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Parallelogram<E, C>> implements Polygon<E, C> {

    /**
     * The length of the bottom (and top) side.
     */
    @Symbol("a")
    private final E base;
    /**
     * The distance between the bottom and the top side.
     */
    @Symbol("h")
    private final E height;
    /**
     * How far the top side is shifted to the right of the bottom side.
     */
    @Symbol("d")
    private final E offset;

    public Parallelogram(E base, E height, E offset, Angle angle) {
        super(base.getStructure(), angle);
        if (!base.isPositive() || !height.isPositive()) {
            throw new IllegalArgumentException("Lengths must be positive: " + base + ", " + height);
        }
        this.base = base;
        this.height = height;
        this.offset = offset;
    }

    public Parallelogram(E base, E height, E offset) {
        this(base, height, offset, Angle.ZERO);
    }

    @Override
    protected Parallelogram<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Parallelogram<>(scale.apply(base), scale.apply(height), scale.apply(offset), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("base", base);
        result.put("height", height);
        result.put("offset", offset);
        return result;
    }

    @Override
    public Parallelogram<C, C> complete() {
        return new Parallelogram<>(base.complete(), height.complete(), offset.complete(), angle);
    }

    @Override
    @Formula("2 * (a + sqrt(d^2 + h^2))")
    public C perimeter() {
        return base.complete().plus(offset.complete().sqr().plus(height.complete().sqr()).sqrt()).times(2);
    }

    @Override
    @Formula("a * h")
    public C area() {
        return base.times(height).complete();
    }

    @Override
    public int numberOfEdges() {
        return 4;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C a = base.complete();
        C h = height.complete().negation();
        C d = offset.complete();
        C zero = a.getStructure().zero();
        return centered(List.of(
            FieldVector2.of(zero, zero), FieldVector2.of(a, zero), FieldVector2.of(a.plus(d), h), FieldVector2.of(d, h)
        )).stream();
    }
}

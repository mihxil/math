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
 * A trapezoid, given by its bottom and top sides, which are parallel, its height, and how far the top side starts to
 * the right of the bottom side. It is placed with the center of the rectangle around it at the origin.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Trapezoid">Wikipedia: Trapezoid</a>
 * @since 1.1
 */
@Getter
public class Trapezoid<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Trapezoid<E, C>> implements Polygon<E, C> {

    /**
     * The length of the bottom side.
     */
    @Symbol("a")
    private final E base;
    /**
     * The length of the top side.
     */
    @Symbol("b")
    private final E top;
    /**
     * The distance between the bottom and the top side.
     */
    @Symbol("h")
    private final E height;
    /**
     * How far the top side starts to the right of the bottom side.
     */
    @Symbol("d")
    private final E offset;

    public Trapezoid(E base, E top, E height, E offset, Angle angle) {
        super(base.getStructure(), angle);
        if (!base.isPositive() || !top.isPositive() || !height.isPositive()) {
            throw new IllegalArgumentException("Lengths must be positive: " + base + ", " + top + ", " + height);
        }
        this.base = base;
        this.top = top;
        this.height = height;
        this.offset = offset;
    }

    public Trapezoid(E base, E top, E height, E offset) {
        this(base, top, height, offset, Angle.ZERO);
    }

    /**
     * An isosceles trapezoid: with its top side in the middle above its bottom side.
     */
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Trapezoid<E, C> isosceles(E base, E top, E height) {
        return new Trapezoid<>(base, top, height, base.minus(top).dividedBy(2));
    }

    @Override
    protected Trapezoid<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Trapezoid<>(scale.apply(base), scale.apply(top), scale.apply(height), scale.apply(offset), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("base", base);
        result.put("top", top);
        result.put("height", height);
        result.put("offset", offset);
        return result;
    }

    @Override
    public Trapezoid<C, C> complete() {
        return new Trapezoid<>(base.complete(), top.complete(), height.complete(), offset.complete(), angle);
    }

    @Override
    @Formula("a + b + sqrt(d^2 + h^2) + sqrt((a - b - d)^2 + h^2)")
    public C perimeter() {
        C h2 = height.complete().sqr();
        return base.plus(top).complete()
            .plus(offset.complete().sqr().plus(h2).sqrt())
            .plus(base.minus(top).minus(offset).complete().sqr().plus(h2).sqrt());
    }

    @Override
    @Formula("(a + b) * h / 2")
    public C area() {
        return base.plus(top).times(height).dividedBy(2).complete();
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
            FieldVector2.of(zero, zero), FieldVector2.of(a, zero), FieldVector2.of(d.plus(top.complete()), h), FieldVector2.of(d, h)
        )).stream();
    }
}

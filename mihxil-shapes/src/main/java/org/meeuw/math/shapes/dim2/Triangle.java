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
import org.meeuw.math.shapes.Shape;


/**
 * A triangle, given by the lengths of its three sides. It is placed with the center of its circumscribed circle at the
 * origin, and its side {@code c} at the bottom. Its area is given by Heron's formula; the radius of its circumscribed
 * circle ({@code abc} divided by four times the area), the place of its vertices, and of the center of that circle, are
 * calculated by us.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Triangle">Wikipedia: Triangle</a>
 * @see <a href="https://en.wikipedia.org/wiki/Heron%27s_formula">Wikipedia: Heron's formula</a>
 * @since 1.1
 */
@Getter
public class Triangle<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, Triangle<E, C>> implements Polygon<E, C> {

    @Symbol("a")
    private final E a;
    @Symbol("b")
    private final E b;
    @Symbol("c")
    private final E c;

    /**
     * @throws IllegalArgumentException if there is no triangle with these sides: if one is not shorter than the other
     * two together
     */
    public Triangle(E a, E b, E c) {
        super(a.getStructure());
        if (!a.isPositive() || !b.isPositive() || !c.isPositive()
            || !Shape.mayBeLess(c, a.plus(b)) || !Shape.mayBeLess(a, b.plus(c)) || !Shape.mayBeLess(b, a.plus(c))) {
            throw new IllegalArgumentException("There is no triangle with sides " + a + ", " + b + " and " + c);
        }
        this.a = a;
        this.b = b;
        this.c = c;
    }

    @Override
    protected Triangle<E, C> with(UnaryOperator<E> scale) {
        return new Triangle<>(scale.apply(a), scale.apply(b), scale.apply(c));
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("a", a);
        result.put("b", b);
        result.put("c", c);
        return result;
    }

    @Override
    public Triangle<C, C> complete() {
        return new Triangle<>(a.complete(), b.complete(), c.complete());
    }

    @Override
    @Formula("a + b + c")
    public C perimeter() {
        return a.plus(b).plus(c).complete();
    }

    @Override
    @Formula("sqrt((a + b + c) * (-a + b + c) * (a - b + c) * (a + b - c)) / 4")
    public C area() {
        return a.plus(b).plus(c)
            .times(b.plus(c).minus(a))
            .times(a.minus(b).plus(c))
            .times(a.plus(b).minus(c))
            .complete().sqrt().dividedBy(4);
    }

    /**
     * The radius of its circumscribed circle in the narrow sense: through all three vertices, around the origin. For
     * an obtuse triangle that is larger than its {@link #circumscribedCircle()}, the smallest circle around it. It is
     * the product of the sides divided by four times the {@link #area()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Circumcircle#Other_properties">Wikipedia: Circumcircle, Other properties</a>
     */
    @Formula("a * b * c / sqrt((a + b + c) * (-a + b + c) * (a - b + c) * (a + b - c))")
    public C circumradius() {
        return a.times(b).times(c).complete().dividedBy(area().times(4));
    }

    /**
     * The {@link #area()}, exactly: in the field of the sides, if it has the square root, like
     * {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}, which always has it if the sides are
     * rational.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if the square root is not in the field
     * @see <a href="https://en.wikipedia.org/wiki/Heron%27s_formula">Wikipedia: Heron's formula</a>
     * @since 1.1
     */
    @Formula("sqrt((a + b + c) * (-a + b + c) * (a - b + c) * (a + b - c)) / 4")
    public E exactArea() {
        return ExactSquareRootElement.exactSqrt(
            a.plus(b).plus(c)
                .times(b.plus(c).minus(a))
                .times(a.minus(b).plus(c))
                .times(a.plus(b).minus(c))
        ).dividedBy(4);
    }

    /**
     * The {@link #circumradius()}, exactly, like {@link #exactArea()}.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if the square root is not in the field
     * @since 1.1
     */
    @Formula("a * b * c / sqrt((a + b + c) * (-a + b + c) * (a - b + c) * (a + b - c))")
    public E exactCircumradius() {
        return a.times(b).times(c).dividedBy(exactArea().times(4));
    }

    /**
     * {@inheritDoc}
     * <p>
     * For a triangle that is not obtuse, that is the circle through its vertices, around the origin. For an obtuse one,
     * it has the longest side as its diameter.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem#Characterization">Wikipedia: Smallest-circle problem, Characterization</a>
     */
    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return Circle.around(vertices());
    }

    @Override
    public int numberOfEdges() {
        return 3;
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C ca = a.complete();
        C cb = b.complete();
        C cc = c.complete();
        // the first vertex at the origin, the second on the x-axis, and the third above them (where y < 0)
        C x = cb.sqr().plus(cc.sqr()).minus(ca.sqr()).dividedBy(cc.times(2));
        C y = cb.sqr().minus(x.sqr()).sqrt().negation();
        // the center of the circumscribed circle, as far from all three
        C ux = cc.dividedBy(2);
        C uy = x.sqr().plus(y.sqr()).minus(cc.times(x)).dividedBy(y.times(2));
        return Stream.of(
            FieldVector2.of(ux.negation(), uy.negation()),
            FieldVector2.of(cc.minus(ux), uy.negation()),
            FieldVector2.of(x.minus(ux), y.minus(uy))
        );
    }
}

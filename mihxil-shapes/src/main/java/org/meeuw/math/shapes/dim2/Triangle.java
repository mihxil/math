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

import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;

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
    public Triangle(E a, E b, E c, Angle angle) {
        super(a.getStructure(), angle);
        if (!a.isPositive() || !b.isPositive() || !c.isPositive()
            || !mayBeLess(c, a.plus(b)) || !mayBeLess(a, b.plus(c)) || !mayBeLess(b, a.plus(c))) {
            throw new IllegalArgumentException("There is no triangle with sides " + a + ", " + b + " and " + c);
        }
        this.a = a;
        this.b = b;
        this.c = c;
    }

    public Triangle(E a, E b, E c) {
        this(a, b, c, Angle.ZERO);
    }

    @Override
    protected Triangle<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new Triangle<>(scale.apply(a), scale.apply(b), scale.apply(c), angle);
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
        return new Triangle<>(a.complete(), b.complete(), c.complete(), angle);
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
     * The radius of its circumscribed circle.
     */
    public C circumradius() {
        return a.times(b).times(c).complete().dividedBy(area().times(4));
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return atOrigin(new Circle<>(circumradius()));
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
            turned(ux.negation(), uy.negation()),
            turned(cc.minus(ux), uy.negation()),
            turned(x.minus(ux), y.minus(uy))
        );
    }
}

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

import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;

/**
 * A regular star polygon <code>{n/m}</code>: {@code n} points on a circle, each joined to the {@code m}th next, like the
 * pentagram <code>{5/2}</code>. With {@code m} 1 it is a {@link RegularPolygon}. Its center is at the origin, and its
 * first point at the top.
 * <p>
 * Its perimeter is the length of its {@code n} edges, and its area that of the star they enclose: {@code 2 n} triangles
 * between the center, a point, and the inner corners next to it, of which the distance to the center is
 * {@code R cos(π m / n) / cos(π (m - 1) / n)}. Both are calculated by us.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Star_polygon">Wikipedia: Star polygon</a>
 * @since 1.1
 */
@Getter
public class StarPolygon<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, StarPolygon<E, C>> implements Polygon<E, C> {

    /**
     * The number of points.
     */
    @Symbol("n")
    private final int n;

    /**
     * Each point is joined to the {@code m}th next.
     */
    @Symbol("m")
    private final int m;

    /**
     * The radius of the circle through its points.
     */
    @Symbol("R")
    private final E radius;

    /**
     * @throws IllegalArgumentException unless {@code n} is at least 3, {@code m} at least 1 and less than half of
     * {@code n}, and they have no common divisor
     */
    public StarPolygon(int n, int m, E radius) {
        super(radius.getStructure());
        if (n < 3 || m < 1 || 2 * m >= n || gcd(n, m) != 1) {
            throw new IllegalArgumentException("There is no regular star polygon {" + n + "/" + m + "}");
        }
        if (!radius.isPositive()) {
            throw new IllegalArgumentException("The radius must be positive: " + radius);
        }
        this.n = n;
        this.m = m;
        this.radius = radius;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    @Override
    protected StarPolygon<E, C> with(UnaryOperator<E> scale) {
        return new StarPolygon<>(n, m, scale.apply(radius));
    }

    @Override
    protected Map<String, Object> parameters() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("n", n);
        result.put("m", m);
        result.put("radius", radius);
        return result;
    }

    /**
     * Its Schläfli symbol, and its radius.
     */
    @Override
    public String parametersString() {
        return "{" + n + "/" + m + "}, radius: " + radius;
    }

    @Override
    public StarPolygon<C, C> complete() {
        return new StarPolygon<>(n, m, radius.complete());
    }

    @Override
    @Formula("2 * n * R * sin(pi * m / n)")
    public C perimeter() {
        return field.pi().times(m).dividedBy(n).sin().times(radius.complete()).times(2L * n);
    }

    @Override
    @Formula("n * R^2 * sin(pi / n) * cos(pi * m / n) / cos(pi * (m - 1) / n)")
    public C area() {
        C pi = field.pi();
        return radius.complete().sqr().times(n)
            .times(pi.dividedBy(n).sin())
            .times(pi.times(m).dividedBy(n).cos())
            .dividedBy(pi.times(m - 1).dividedBy(n).cos());
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return atOrigin(new Circle<>(radius.complete()));
    }

    @Override
    public int numberOfEdges() {
        return n;
    }

    /**
     * {@inheritDoc}
     * <p>
     * In the order in which they are joined.
     */
    /**
     * Its center, the origin: it is symmetric around it.
     *
     * @since 1.1
     */
    @Override
    public FieldVector2<C, C> centroid() {
        return FieldVector2.origin(field.completedField());
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        C pi = field.pi();
        C r = radius.complete();
        return IntStream.range(0, n).mapToObj(k -> {
            C a = pi.times(2L * k * m).dividedBy(n).minus(pi.dividedBy(2));
            return FieldVector2.of(a.cos().times(r), a.sin().times(r));
        });
    }
}

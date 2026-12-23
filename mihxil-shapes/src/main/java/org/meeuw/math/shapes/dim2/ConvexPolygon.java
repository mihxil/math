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

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;

/**
 * The convex hull of points in the plane: the smallest convex polygon around them, found with Andrew's monotone chain
 * algorithm. Its area is calculated with the shoelace formula, exactly if the coordinates are, and its perimeter by
 * adding up its edges. It stays where its points are.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Convex_polygon">Wikipedia: Convex polygon</a>
 * @see <a href="https://en.wikipedia.org/wiki/Convex_hull_algorithms">Wikipedia: Convex hull algorithms</a>
 * @see <a href="https://en.wikipedia.org/wiki/Shoelace_formula">Wikipedia: Shoelace formula</a>
 * @since 1.1
 */
public class ConvexPolygon<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractFigure<E, C, ConvexPolygon<E, C>> implements Polygon<E, C> {

    private final List<FieldVector2<E, C>> hull;

    /**
     * @param points the points, of which those on the hull are its vertices
     * @throws IllegalArgumentException if they are all on one line
     */
    public ConvexPolygon(Collection<FieldVector2<E, C>> points, Angle angle) {
        super(points.iterator().next().getX().getStructure(), angle);
        this.hull = hull(points);
        if (hull.size() < 3) {
            throw new IllegalArgumentException("The points are on one line: " + points);
        }
    }

    public ConvexPolygon(Collection<FieldVector2<E, C>> points) {
        this(points, Angle.ZERO);
    }

    @SafeVarargs
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> ConvexPolygon<E, C> of(FieldVector2<E, C>... points) {
        return new ConvexPolygon<>(Arrays.asList(points));
    }

    /**
     * The vertices of the hull, counterclockwise as drawn (with the y-axis down), without points on its edges.
     */
    public List<FieldVector2<E, C>> hull() {
        return hull;
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> List<FieldVector2<E, C>> hull(Collection<FieldVector2<E, C>> points) {
        List<FieldVector2<E, C>> sorted = new ArrayList<>(points);
        // by the values themselves: uncertain values that overlap may compare as equal, which is no order to sort by
        sorted.sort(Comparator.<FieldVector2<E, C>>comparingDouble(p -> p.getX().doubleValue()).thenComparingDouble(p -> p.getY().doubleValue()));
        List<FieldVector2<E, C>> lower = half(sorted);
        Collections.reverse(sorted);
        List<FieldVector2<E, C>> upper = half(sorted);
        List<FieldVector2<E, C>> result = new ArrayList<>(lower.subList(0, lower.size() - 1));
        result.addAll(upper.subList(0, upper.size() - 1));
        return List.copyOf(result);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> List<FieldVector2<E, C>> half(List<FieldVector2<E, C>> sorted) {
        List<FieldVector2<E, C>> result = new ArrayList<>();
        for (FieldVector2<E, C> p : sorted) {
            while (result.size() >= 2 && cross(result.get(result.size() - 2), result.get(result.size() - 1), p).doubleValue() <= 0) {
                result.remove(result.size() - 1);
            }
            result.add(p);
        }
        return result;
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> E cross(FieldVector2<E, C> o, FieldVector2<E, C> a, FieldVector2<E, C> b) {
        return a.getX().minus(o.getX()).times(b.getY().minus(o.getY()))
            .minus(a.getY().minus(o.getY()).times(b.getX().minus(o.getX())));
    }

    @Override
    protected ConvexPolygon<E, C> with(UnaryOperator<E> scale, Angle angle) {
        return new ConvexPolygon<>(hull.stream().map(p -> FieldVector2.of(scale.apply(p.getX()), scale.apply(p.getY()))).toList(), angle);
    }

    @Override
    protected Map<String, Object> parameters() {
        return Map.of("vertices", hull);
    }

    /**
     * Whether the other is a convex polygon with the same vertices, in the same order, but not necessarily starting at
     * the same one.
     */
    @Override
    public boolean eq(Figure<E, C> other) {
        if (!(other instanceof ConvexPolygon<E, C> polygon) || !angle.equals(polygon.angle) || hull.size() != polygon.hull.size()) {
            return false;
        }
        int n = hull.size();
        for (int start = 0; start < n; start++) {
            boolean all = true;
            for (int i = 0; i < n && all; i++) {
                all = hull.get(i).eq(polygon.hull.get((start + i) % n));
            }
            if (all) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int hashCode() {
        // consistent with eq, which does not depend on where the vertices start
        return Objects.hash(ConvexPolygon.class, field, hull.size());
    }

    @Override
    public ConvexPolygon<C, C> complete() {
        return new ConvexPolygon<>(hull.stream().map(FieldVector2::complete).toList(), angle);
    }

    /**
     * By the shoelace formula: half the sum of the cross products of the successive vertices.
     */
    @Override
    public C area() {
        E sum = null;
        for (int i = 0; i < hull.size(); i++) {
            FieldVector2<E, C> p = hull.get(i);
            FieldVector2<E, C> q = hull.get((i + 1) % hull.size());
            E term = p.getX().times(q.getY()).minus(q.getX().times(p.getY()));
            sum = sum == null ? term : sum.plus(term);
        }
        return sum.abs().dividedBy(2).complete();
    }

    @Override
    public C perimeter() {
        C sum = null;
        for (int i = 0; i < hull.size(); i++) {
            C edge = hull.get((i + 1) % hull.size()).minus(hull.get(i)).abs();
            sum = sum == null ? edge : sum.plus(edge);
        }
        return sum;
    }

    @Override
    public int numberOfEdges() {
        return hull.size();
    }

    @Override
    public Stream<FieldVector2<C, C>> vertices() {
        return hull.stream().map(p -> turned(p.getX().complete(), p.getY().complete()));
    }
}

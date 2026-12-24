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

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;

/**
 * Where a figure touches what is drawn around it, from points on its boundary that may.
 *
 * @since 1.1
 */
final class Touching {

    /**
     * How far, relative to the size, a point may be off and still count as touching: for rounding.
     */
    private static final double TOLERANCE = 1e-9;

    private Touching() {
    }

    /**
     * The points that are on the circle, each once.
     */
    static <C extends CompleteScalarFieldElement<C>> Stream<FieldVector2<C, C>> onCircle(LocatedFigure<C, C, Circle<C, C>> circle, Stream<FieldVector2<C, C>> points) {
        double radius = circle.shape().radius().doubleValue();
        double tolerance = TOLERANCE * Math.max(1, radius);
        List<FieldVector2<C, C>> result = new ArrayList<>();
        points
            .filter(p -> Math.abs(p.minus(circle.location()).abs().doubleValue() - radius) <= tolerance)
            .forEach(p -> {
                if (result.stream().noneMatch(q -> q.minus(p).abs().doubleValue() <= tolerance)) {
                    result.add(p);
                }
            });
        return result.stream();
    }

    /**
     * For each side of the upright rectangle around the points, where they touch it: the smallest and largest
     * {@code x}, and the smallest and largest {@code y}. Where several touch a side, like along a line, the middle of
     * them.
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector2<C, C>> onSides(Stream<FieldVector2<C, C>> points) {
        List<FieldVector2<C, C>> all = points.toList();
        if (all.isEmpty()) {
            return List.of();
        }
        ToDoubleFunction<FieldVector2<C, C>> x = p -> p.getX().doubleValue();
        ToDoubleFunction<FieldVector2<C, C>> y = p -> p.getY().doubleValue();
        return List.of(side(all, x, false), side(all, x, true), side(all, y, false), side(all, y, true));
    }

    private static <C extends CompleteScalarFieldElement<C>> FieldVector2<C, C> side(List<FieldVector2<C, C>> points, ToDoubleFunction<FieldVector2<C, C>> coordinate, boolean largest) {
        double extreme = points.stream().mapToDouble(coordinate).reduce(largest ? Math::max : Math::min).orElseThrow();
        double size = points.stream().mapToDouble(p -> Math.abs(coordinate.applyAsDouble(p))).max().orElseThrow();
        double tolerance = TOLERANCE * Math.max(1, size);
        List<FieldVector2<C, C>> touching = points.stream().filter(p -> Math.abs(coordinate.applyAsDouble(p) - extreme) <= tolerance).toList();
        if (touching.size() == 1) {
            return touching.get(0);
        }
        // the middle of the outermost of them, along the side
        ToDoubleFunction<FieldVector2<C, C>> along = p -> coordinate.applyAsDouble(FieldVector2.of(p.getY(), p.getX()));
        FieldVector2<C, C> first = touching.stream().min((a, b) -> Double.compare(along.applyAsDouble(a), along.applyAsDouble(b))).orElseThrow();
        FieldVector2<C, C> last = touching.stream().max((a, b) -> Double.compare(along.applyAsDouble(a), along.applyAsDouble(b))).orElseThrow();
        return first.plus(last).dividedBy(2);
    }
}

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
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;

/**
 * The smallest circle around points in the plane. It is determined by at most three of them, on it: two at the ends
 * of a diameter, or three of which the triangle is not obtuse. Which ones is found with Welzl's algorithm, in doubles,
 * in an order that is shuffled (with a fixed seed, so that it is always the same), in which it takes expected linear
 * time. The circle itself is then calculated from those points, in their own field.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem#Characterization">Wikipedia: Smallest-circle problem, Characterization</a>
 * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem#Welzl's_algorithm">Wikipedia: Smallest-circle problem, Welzl's algorithm</a>
 * @since 1.1
 */
final class SmallestCircle {

    /**
     * How far, relative to the radius, a point may be outside a circle and still count as on it: for rounding.
     */
    private static final double TOLERANCE = 1e-9;

    private SmallestCircle() {
    }

    /**
     * A circle in doubles, and the points that determine it.
     */
    private record Candidate(double x, double y, double radius, int[] on) {

        boolean contains(double[] p) {
            return Math.hypot(p[0] - x, p[1] - y) <= radius + TOLERANCE * Math.max(1, radius);
        }
    }

    /**
     * @param points at least one point
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedFigure<C, C, Circle<C, C>> around(List<FieldVector2<C, C>> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("There is no circle around no points");
        }
        return exact(points, on(points));
    }

    /**
     * The smallest circle around an outline: around its {@link Outline#extremes() extremes}, and the points of its arcs
     * that stick out of that, until none do. For a point, the furthest point of an arc is where the line from the point
     * through the center of the arc meets it, if the arc reaches that far round; otherwise it is one of its ends. This
     * converges, but may take some steps. Calculated by us.
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedFigure<C, C, Circle<C, C>> around(Outline<C> outline) {
        List<FieldVector2<C, C>> points = new ArrayList<>(outline.extremes().toList());
        List<Outline.Arc<C>> arcs = outline.paths().stream()
            .flatMap(path -> path.segments().stream())
            .<Outline.Arc<C>>mapMulti((segment, result) -> {
                if (segment instanceof Outline.Arc<C> arc) {
                    result.accept(arc);
                }
            })
            .toList();
        LocatedFigure<C, C, Circle<C, C>> circle = around(points);
        for (int step = 0; step < 100; step++) {
            double radius = circle.shape().radius().doubleValue();
            boolean grown = false;
            for (Outline.Arc<C> arc : arcs) {
                FieldVector2<C, C> furthest = furthest(arc, circle.location());
                if (furthest != null && furthest.minus(circle.location()).abs().doubleValue() > radius + TOLERANCE * Math.max(1, radius)) {
                    points.add(furthest);
                    grown = true;
                }
            }
            if (!grown) {
                break;
            }
            circle = around(points);
        }
        return circle;
    }

    /**
     * Where an outline touches the circle around it: the ends of its segments, and the points of its arcs furthest
     * from the center of the circle, that are on it. None if an arc is on the circle: then it touches it all along
     * that.
     */
    static <C extends CompleteScalarFieldElement<C>> Stream<FieldVector2<C, C>> touches(Outline<C> outline, LocatedFigure<C, C, Circle<C, C>> circle) {
        double radius = circle.shape().radius().doubleValue();
        double tolerance = TOLERANCE * Math.max(1, radius);
        List<FieldVector2<C, C>> candidates = new ArrayList<>();
        for (Outline.Path<C> path : outline.paths()) {
            candidates.add(path.start());
            for (Outline.Segment<C> segment : path.segments()) {
                candidates.add(segment.end());
                if (segment instanceof Outline.Arc<C> arc) {
                    if (arc.center().minus(circle.location()).abs().doubleValue() <= tolerance
                        && Math.abs(arc.radius().doubleValue() - radius) <= tolerance) {
                        return Stream.empty();
                    }
                    FieldVector2<C, C> furthest = furthest(arc, circle.location());
                    if (furthest != null) {
                        candidates.add(furthest);
                    }
                }
            }
        }
        return Touching.onCircle(circle, candidates.stream());
    }

    /**
     * The point of the arc furthest from the given point, if that is not one of its ends, which are among the
     * {@link Outline#extremes() extremes} already. {@code null} too if the point is the center of the arc, from which
     * all its points are as far.
     */
    private static <C extends CompleteScalarFieldElement<C>> FieldVector2<C, C> furthest(Outline.Arc<C> arc, FieldVector2<C, C> from) {
        FieldVector2<C, C> away = arc.center().minus(from);
        double length = away.abs().doubleValue();
        if (length <= TOLERANCE * Math.max(1, arc.radius().doubleValue())) {
            return null;
        }
        double angle = Math.atan2(away.getY().doubleValue(), away.getX().doubleValue());
        double low = Math.min(arc.from().doubleValue(), arc.to().doubleValue());
        double high = Math.max(arc.from().doubleValue(), arc.to().doubleValue());
        // the same direction, at or after the start of the arc
        double turns = Math.ceil((low - angle) / (2 * Math.PI));
        if (angle + turns * 2 * Math.PI > high) {
            return null;
        }
        return arc.center().plus(away.times(arc.radius()).dividedBy(away.abs()));
    }

    /**
     * Which points determine the smallest circle around them, as their indices.
     */
    static <C extends CompleteScalarFieldElement<C>> int[] on(List<FieldVector2<C, C>> points) {
        double[][] p = points.stream().map(v -> new double[]{v.getX().doubleValue(), v.getY().doubleValue()}).toArray(double[][]::new);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < p.length; i++) {
            order.add(i);
        }
        Collections.shuffle(order, new Random(0));
        Candidate circle = of(p, order.get(0));
        for (int a = 1; a < order.size(); a++) {
            int i = order.get(a);
            if (circle.contains(p[i])) {
                continue;
            }
            // i is on the smallest circle around the points up to a
            circle = of(p, i);
            for (int b = 0; b < a; b++) {
                int j = order.get(b);
                if (circle.contains(p[j])) {
                    continue;
                }
                // and so is j
                circle = of(p, i, j);
                for (int c = 0; c < b; c++) {
                    int k = order.get(c);
                    if (!circle.contains(p[k])) {
                        circle = of(p, i, j, k);
                    }
                }
            }
        }
        return circle.on();
    }

    private static Candidate of(double[][] p, int i) {
        return new Candidate(p[i][0], p[i][1], 0, new int[]{i});
    }

    private static Candidate of(double[][] p, int i, int j) {
        double x = (p[i][0] + p[j][0]) / 2;
        double y = (p[i][1] + p[j][1]) / 2;
        return new Candidate(x, y, Math.hypot(p[i][0] - x, p[i][1] - y), new int[]{i, j});
    }

    /**
     * Through three points, or, if they are on a line, around the two furthest apart.
     */
    private static Candidate of(double[][] p, int i, int j, int k) {
        double ax = p[i][0] - p[k][0];
        double ay = p[i][1] - p[k][1];
        double bx = p[j][0] - p[k][0];
        double by = p[j][1] - p[k][1];
        double d = 2 * (ax * by - ay * bx);
        double scale = Math.max(1, Math.max(Math.hypot(ax, ay), Math.hypot(bx, by)));
        if (Math.abs(d) <= 1e-12 * scale * scale) {
            return largest(of(p, i, j), of(p, i, k), of(p, j, k));
        }
        double a2 = ax * ax + ay * ay;
        double b2 = bx * bx + by * by;
        double ux = (by * a2 - ay * b2) / d;
        double uy = (ax * b2 - bx * a2) / d;
        return new Candidate(p[k][0] + ux, p[k][1] + uy, Math.hypot(ux, uy), new int[]{i, j, k});
    }

    private static Candidate largest(Candidate... candidates) {
        return Arrays.stream(candidates).max(Comparator.comparingDouble(Candidate::radius)).orElseThrow();
    }

    /**
     * The circle through the points with the given indices: one (a circle of radius 0), the two ends of a diameter, or
     * three. For three, the center is where the perpendicular bisectors meet, as calculated by us: relative to the
     * third point {@code c}, with {@code a} and {@code b} the others minus {@code c}, it is
     * {@code (b_y |a|² - a_y |b|², a_x |b|² - b_x |a|²) / (2 (a_x b_y - a_y b_x))}.
     */
    private static <C extends CompleteScalarFieldElement<C>> LocatedFigure<C, C, Circle<C, C>> exact(List<FieldVector2<C, C>> points, int[] on) {
        FieldVector2<C, C> first = points.get(on[0]);
        return switch (on.length) {
            case 1 -> new LocatedFigure<>(new Circle<>(first.getX().getStructure().zero()), first);
            case 2 -> {
                FieldVector2<C, C> second = points.get(on[1]);
                yield new LocatedFigure<>(new Circle<>(first.minus(second).abs().dividedBy(2)), first.plus(second).dividedBy(2));
            }
            default -> {
                FieldVector2<C, C> c = points.get(on[2]);
                FieldVector2<C, C> a = first.minus(c);
                FieldVector2<C, C> b = points.get(on[1]).minus(c);
                C a2 = a.getX().sqr().plus(a.getY().sqr());
                C b2 = b.getX().sqr().plus(b.getY().sqr());
                C d = a.getX().times(b.getY()).minus(a.getY().times(b.getX())).times(2);
                FieldVector2<C, C> u = FieldVector2.of(
                    b.getY().times(a2).minus(a.getY().times(b2)).dividedBy(d),
                    a.getX().times(b2).minus(b.getX().times(a2)).dividedBy(d));
                yield new LocatedFigure<>(new Circle<>(u.abs()), c.plus(u));
            }
        };
    }
}

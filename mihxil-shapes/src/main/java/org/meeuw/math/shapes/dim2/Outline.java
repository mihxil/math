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
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarField;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim2.Rotation2;
import org.meeuw.math.shapes.Angle;

/**
 * The outline of a figure in the plane: closed paths of straight lines and arcs of circles. A figure with a hole, like
 * an {@link Annulus}, has a path for each edge.
 * <p>
 * As in drawings, the y-axis points down, and an angle of an arc increases from the x-axis to the y-axis.
 *
 * @param paths the closed paths
 * @since 1.1
 */
public record Outline<C extends CompleteScalarFieldElement<C>>(List<Path<C>> paths) {

    /**
     * A closed path: from its start, along its segments, and back to the start in a straight line.
     */
    public record Path<C extends CompleteScalarFieldElement<C>>(FieldVector2<C, C> start, List<Segment<C>> segments) {
    }

    /**
     * A part of a path, from where the previous one ended.
     */
    public sealed interface Segment<C extends CompleteScalarFieldElement<C>> permits Line, Arc {
        FieldVector2<C, C> end();
    }

    /**
     * A straight line to a point.
     */
    public record Line<C extends CompleteScalarFieldElement<C>>(FieldVector2<C, C> end) implements Segment<C> {
    }

    /**
     * An arc of a circle around a center, from one angle to another, in radians.
     */
    public record Arc<C extends CompleteScalarFieldElement<C>>(FieldVector2<C, C> center, C radius, C from, C to) implements Segment<C> {

        public FieldVector2<C, C> point(C angle) {
            return center.plus(FieldVector2.of(angle.cos().times(radius), angle.sin().times(radius)));
        }

        public FieldVector2<C, C> start() {
            return point(from);
        }

        @Override
        public FieldVector2<C, C> end() {
            return point(to);
        }

        /**
         * Whether it goes the long way round, more than half a circle.
         */
        public boolean large() {
            return Math.abs(to.doubleValue() - from.doubleValue()) > Math.PI;
        }

        /**
         * Whether its angle increases.
         */
        public boolean increasing() {
            return to.compareTo(from) > 0;
        }

        /**
         * The points of the arc furthest in each of the four directions (left, right, up and down), if it reaches so
         * far round.
         */
        Stream<FieldVector2<C, C>> extremes() {
            C quarter = radius.getStructure().pi().dividedBy(2);
            double low = Math.min(from.doubleValue(), to.doubleValue()) / quarter.doubleValue();
            double high = Math.max(from.doubleValue(), to.doubleValue()) / quarter.doubleValue();
            List<FieldVector2<C, C>> result = new ArrayList<>();
            for (long k = (long) Math.ceil(low); k <= (long) Math.floor(high); k++) {
                result.add(point(quarter.times(k)));
            }
            return result.stream();
        }
    }

    /**
     * The centroid of what the outline encloses: its moments divided by its area, each the integral of a form along
     * the outline (Green's theorem): {@code ½ (x dy − y dx)} for the area, {@code x²/2 dy} and {@code −y²/2 dx} for the
     * moments. Along a straight line and along an arc they have a closed form, so it is exact. For an outline that
     * doesn't cross itself, with a hole going the other way round. The closed forms are calculated by us.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Green%27s_theorem#Area_calculation">Wikipedia: Green's theorem, Area calculation</a>
     * @see <a href="https://en.wikipedia.org/wiki/Centroid#By_geometric_decomposition">Wikipedia: Centroid, By geometric decomposition</a>
     * @since 1.1
     */
    public FieldVector2<C, C> centroid() {
        C zero = paths.get(0).start().getX().getStructure().zero();
        // the area, and the moments of x and y
        List<C> sums = new ArrayList<>(List.of(zero, zero, zero));
        for (Path<C> path : paths) {
            FieldVector2<C, C> at = path.start();
            for (Segment<C> segment : path.segments()) {
                add(sums, segment instanceof Arc<C> arc ? arc(arc) : line(at, segment.end()));
                at = segment.end();
            }
            add(sums, line(at, path.start()));
        }
        return FieldVector2.of(sums.get(1).dividedBy(sums.get(0)), sums.get(2).dividedBy(sums.get(0)));
    }

    private static <C extends CompleteScalarFieldElement<C>> void add(List<C> sums, List<C> terms) {
        for (int i = 0; i < sums.size(); i++) {
            sums.set(i, sums.get(i).plus(terms.get(i)));
        }
    }

    /**
     * The area and the moments along a straight line from {@code p} to {@code q}.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<C> line(FieldVector2<C, C> p, FieldVector2<C, C> q) {
        C px = p.getX();
        C py = p.getY();
        C qx = q.getX();
        C qy = q.getY();
        C area = px.times(qy).minus(qx.times(py)).dividedBy(2);
        C x = qy.minus(py).times(px.sqr().plus(px.times(qx)).plus(qx.sqr())).dividedBy(6);
        C y = qx.minus(px).times(py.sqr().plus(py.times(qy)).plus(qy.sqr())).dividedBy(6).negation();
        return List.of(area, x, y);
    }

    /**
     * The area and the moments along an arc: the differences of their antiderivatives at its ends.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<C> arc(Arc<C> arc) {
        List<C> to = antiderivatives(arc, arc.to());
        List<C> from = antiderivatives(arc, arc.from());
        return List.of(to.get(0).minus(from.get(0)), to.get(1).minus(from.get(1)), to.get(2).minus(from.get(2)));
    }

    /**
     * With {@code x = cx + r cos t} and {@code y = cy + r sin t}: {@code ½ (cx r sin t − cy r cos t + r² t)},
     * {@code r/2 (cx² sin t + cx r (t + sin t cos t) + r² (sin t − sin³ t / 3))} and
     * {@code r/2 (−cy² cos t + cy r (t − sin t cos t) + r² (−cos t + cos³ t / 3))}.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<C> antiderivatives(Arc<C> arc, C t) {
        C r = arc.radius();
        C cx = arc.center().getX();
        C cy = arc.center().getY();
        C sin = t.sin();
        C cos = t.cos();
        C area = cx.times(r).times(sin).minus(cy.times(r).times(cos)).plus(r.sqr().times(t)).dividedBy(2);
        C x = cx.sqr().times(sin)
            .plus(cx.times(r).times(t.plus(sin.times(cos))))
            .plus(r.sqr().times(sin.minus(sin.sqr().times(sin).dividedBy(3))))
            .times(r).dividedBy(2);
        C y = cy.sqr().times(cos).negation()
            .plus(cy.times(r).times(t.minus(sin.times(cos))))
            .plus(r.sqr().times(cos.sqr().times(cos).dividedBy(3).minus(cos)))
            .times(r).dividedBy(2);
        return List.of(area, x, y);
    }

    /**
     * The same outline, turned around the origin.
     *
     * @since 1.1
     */
    public Outline<C> rotate(Angle angle) {
        if (angle.isZero() || paths.isEmpty()) {
            return this;
        }
        CompleteScalarField<C> field = paths.get(0).start().getX().getStructure();
        Rotation2<C> rotation = angle.rotation(field);
        C radians = angle.radians(field);
        return new Outline<>(paths.stream().map(path -> new Path<>(
            rotation.apply(path.start()),
            path.segments().stream().<Segment<C>>map(segment -> segment instanceof Arc<C> arc ?
                new Arc<>(rotation.apply(arc.center()), arc.radius(), arc.from().plus(radians), arc.to().plus(radians)) :
                new Line<>(rotation.apply(segment.end()))
            ).toList()
        )).toList());
    }

    /**
     * Points that determine the rectangle around the outline: the starts and ends of its segments, and the points
     * furthest round of its arcs.
     */
    public Stream<FieldVector2<C, C>> extremes() {
        return paths.stream().flatMap(path -> Stream.concat(
            Stream.of(path.start()),
            path.segments().stream().flatMap(s -> s instanceof Arc<C> arc ? Stream.concat(Stream.of(arc.end()), arc.extremes()) : Stream.of(s.end()))
        ));
    }
}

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

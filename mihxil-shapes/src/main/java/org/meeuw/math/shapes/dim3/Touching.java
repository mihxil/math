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
package org.meeuw.math.shapes.dim3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

/**
 * Where a solid touches what is drawn around it, from points on its surface that may, like its vertices.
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
     * The points that are on the sphere, each once.
     */
    static <C extends CompleteScalarFieldElement<C>> Stream<FieldVector3<C, C>> onSphere(LocatedSolid<C, C, Sphere<C, C>> sphere, Stream<FieldVector3<C, C>> points) {
        double radius = sphere.shape().radius().doubleValue();
        double tolerance = TOLERANCE * Math.max(1, radius);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        points
            .filter(p -> Math.abs(p.minus(sphere.location()).abs().doubleValue() - radius) <= tolerance)
            .forEach(p -> {
                if (result.stream().noneMatch(q -> q.minus(p).abs().doubleValue() <= tolerance)) {
                    result.add(p);
                }
            });
        return result.stream();
    }

    /**
     * For each face of the upright rectangular cuboid around the points, where they touch it: the smallest and largest
     * {@code x}, {@code y} and {@code z}. Where several touch a face, like along an edge or a face, the middle of them.
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> onFaces(Stream<FieldVector3<C, C>> points) {
        List<FieldVector3<C, C>> all = points.toList();
        if (all.isEmpty()) {
            return List.of();
        }
        double size = all.stream().mapToDouble(p -> p.abs().doubleValue()).max().orElseThrow();
        double tolerance = TOLERANCE * Math.max(1, size);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (Function<FieldVector3<C, C>, C> axis : List.<Function<FieldVector3<C, C>, C>>of(FieldVector3::getX, FieldVector3::getY, FieldVector3::getZ)) {
            for (boolean largest : new boolean[]{false, true}) {
                double extreme = all.stream().mapToDouble(p -> axis.apply(p).doubleValue()).reduce(largest ? Math::max : Math::min).orElseThrow();
                List<FieldVector3<C, C>> touching = all.stream().filter(p -> Math.abs(axis.apply(p).doubleValue() - extreme) <= tolerance).toList();
                FieldVector3<C, C> sum = touching.get(0);
                for (int i = 1; i < touching.size(); i++) {
                    sum = sum.plus(touching.get(i));
                }
                result.add(sum.dividedBy(touching.size()));
            }
        }
        return result;
    }
}

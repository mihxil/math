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
import org.meeuw.math.abstractalgebra.dim3.Rotation;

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

    /**
     * The two horizontal circles of a solid made by turning a line around the y-axis, which points down, like a
     * {@link Cylinder}, a {@link Cone} or a {@link ConicalFrustum}: the bottom one, with the given radius, at
     * {@code y = height/2}, and the top one at {@code y = -height/2}. One may have radius zero, like the apex of a
     * cone.
     */
    static <C extends CompleteScalarFieldElement<C>> List<CircleInSpace<C>> rims(C radius, C topRadius, C height) {
        C zero = radius.getStructure().zero();
        C one = radius.getStructure().one();
        FieldVector3<C, C> axis = FieldVector3.of(zero, one, zero);
        C halfHeight = height.dividedBy(2);
        return List.of(
            new CircleInSpace<>(FieldVector3.of(zero, halfHeight, zero), axis, radius),
            new CircleInSpace<>(FieldVector3.of(zero, halfHeight.negation(), zero), axis, topRadius));
    }

    /**
     * Of the circles, those of radius zero, which are points, that are on the sphere.
     */
    static <C extends CompleteScalarFieldElement<C>> Stream<FieldVector3<C, C>> pointsOnSphere(LocatedSolid<C, C, Sphere<C, C>> sphere, List<CircleInSpace<C>> circles) {
        return onSphere(sphere, circles.stream().filter(c -> isPoint(c, sphere)).map(CircleInSpace::center));
    }

    /**
     * Of the circles, the others that are on the sphere. Their axes go through the center of the sphere, so all of
     * a circle is on it if one point of it is.
     */
    static <C extends CompleteScalarFieldElement<C>> Stream<CircleInSpace<C>> circlesOnSphere(LocatedSolid<C, C, Sphere<C, C>> sphere, List<CircleInSpace<C>> circles) {
        double radius = sphere.shape().radius().doubleValue();
        double tolerance = TOLERANCE * Math.max(1, radius);
        return circles.stream()
            .filter(c -> !isPoint(c, sphere))
            .filter(c -> {
                double distance = c.center().minus(sphere.location()).abs().doubleValue();
                double r = c.radius().doubleValue();
                return Math.abs(Math.sqrt(distance * distance + r * r) - radius) <= tolerance;
            });
    }

    private static <C extends CompleteScalarFieldElement<C>> boolean isPoint(CircleInSpace<C> circle, LocatedSolid<C, C, Sphere<C, C>> sphere) {
        return Math.abs(circle.radius().doubleValue()) <= TOLERANCE * Math.max(1, sphere.shape().radius().doubleValue());
    }

    /**
     * For each face of the upright rectangular cuboid around the convex hull of the circles, turned by the
     * orientation, where it touches it, like {@link #onFaces(Stream)}. A circle with axis {@code a} reaches furthest in
     * the direction {@code e} at its center plus its radius times the unit vector along {@code e - (e·a) a}, the part of
     * {@code e} in its plane, or with all of it, if {@code e} is along the axis, its center: calculated by us. Where
     * several circles reach as far, the middle of their points.
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> onFaces(List<CircleInSpace<C>> circles, Rotation<C> orientation) {
        C zero = circles.get(0).radius().getStructure().zero();
        List<CircleInSpace<C>> turned = circles.stream().map(c -> c.place(orientation, FieldVector3.of(zero, zero, zero))).toList();
        double size = turned.stream().mapToDouble(c -> c.center().abs().doubleValue() + Math.abs(c.radius().doubleValue())).max().orElseThrow();
        double tolerance = TOLERANCE * Math.max(1, size);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            for (boolean largest : new boolean[]{false, true}) {
                int k = axis;
                int sign = largest ? 1 : -1;
                List<FieldVector3<C, C>> furthest = turned.stream().map(c -> {
                    // the part of the direction in the plane of the circle: e - (e·a) a, with e = sign times the unit vector k
                    FieldVector3<C, C> inPlane = unit(zero, k, sign).minus(c.axis().times(c.axis().get(k).times(sign)));
                    double length = inPlane.abs().doubleValue();
                    return length <= tolerance ? c.center() : c.center().plus(inPlane.times(c.radius().dividedBy(inPlane.abs())));
                }).toList();
                double extreme = furthest.stream().mapToDouble(p -> sign * p.get(k).doubleValue()).max().orElseThrow();
                List<FieldVector3<C, C>> touching = furthest.stream().filter(p -> Math.abs(sign * p.get(k).doubleValue() - extreme) <= tolerance).toList();
                FieldVector3<C, C> sum = touching.get(0);
                for (int i = 1; i < touching.size(); i++) {
                    sum = sum.plus(touching.get(i));
                }
                result.add(sum.dividedBy(touching.size()));
            }
        }
        return result;
    }

    private static <C extends CompleteScalarFieldElement<C>> FieldVector3<C, C> unit(C zero, int axis, int sign) {
        C value = zero.getStructure().one().times(sign);
        return FieldVector3.of(axis == 0 ? value : zero, axis == 1 ? value : zero, axis == 2 ? value : zero);
    }
}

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

import java.util.*;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.Uncertain;
import org.meeuw.math.validation.NotZero;

/**
 * The convex hull of a number of points: the smallest convex polyhedron that contains them all. Its
 * {@link #exactVertices() vertices} are those points that are corners of it; the others are left out. Unlike the
 * other polyhedra it is not centered: its vertices are where the points are.
 * <p>
 * The faces are found by trying every plane through three points, so this is meant for a modest number of points.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Convex_hull">Wikipedia: Convex hull</a>
 * @since 1.1
 */
public class ConvexPolyhedron<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    private final List<FieldVector3<E, C>> exactVertices;
    private final List<FieldVector3<C, C>> vertices;
    private final List<Face<C, C>> faces;

    /**
     * @param points the points, at least 4, not all in one plane
     * @throws IllegalArgumentException if the points are all in one plane
     */
    public ConvexPolyhedron(Collection<FieldVector3<E, C>> points) {
        List<FieldVector3<E, C>> exact = List.copyOf(points);
        List<FieldVector3<C, C>> completed = exact.stream().map(FieldVector3::complete).toList();
        List<Face<C, C>> found = Polyhedra.faces(completed, Polyhedra.allTriples(completed.size()));
        if (found.size() < 4) {
            throw new IllegalArgumentException("The points don't span a solid: " + points);
        }
        Set<FieldVector3<C, C>> corners = Collections.newSetFromMap(new IdentityHashMap<>());
        found.forEach(face -> corners.addAll(face.vertices()));
        List<FieldVector3<E, C>> keptExact = new ArrayList<>();
        List<FieldVector3<C, C>> kept = new ArrayList<>();
        for (int i = 0; i < exact.size(); i++) {
            if (corners.contains(completed.get(i))) {
                keptExact.add(exact.get(i));
                kept.add(completed.get(i));
            }
        }
        this.exactVertices = List.copyOf(keptExact);
        this.vertices = List.copyOf(kept);
        this.faces = List.copyOf(found);
    }

    /**
     * The convex hull of the given points.
     */
    @SafeVarargs
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> ConvexPolyhedron<E, C> of(FieldVector3<E, C>... points) {
        return new ConvexPolyhedron<>(List.of(points));
    }

    /**
     * The vertices, in the order of the points they were given as.
     */
    public Stream<FieldVector3<E, C>> exactVertices() {
        return exactVertices.stream();
    }

    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        return vertices.stream();
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        return Polyhedra.edges(faces).stream();
    }

    @Override
    public Stream<Face<C, C>> faces() {
        return faces.stream();
    }

    @Override
    public int numberOfVertices() {
        return vertices.size();
    }

    @Override
    public int numberOfEdges() {
        return numberOfVertices() + numberOfFaces() - 2;
    }

    @Override
    public int numberOfFaces() {
        return faces.size();
    }

    /**
     * A sphere around the average of the vertices, through the farthest one. That contains the polyhedron, but is not
     * necessarily the smallest sphere that does.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        FieldVector3<C, C> sum = vertices.get(0);
        for (int i = 1; i < vertices.size(); i++) {
            sum = sum.plus(vertices.get(i));
        }
        FieldVector3<C, C> center = sum.dividedBy(vertices.size());
        C radius = vertices.stream().map(v -> v.minus(center).abs())
            .max(Comparator.comparingDouble(C::doubleValue))
            .orElseThrow();
        return new LocatedSolid<>(new Sphere<>(radius), center);
    }

    @Override
    public ConvexPolyhedron<C, C> complete() {
        return new ConvexPolyhedron<>(vertices);
    }

    @Override
    public ScalarField<E, C> field() {
        return exactVertices.get(0).getX().getStructure();
    }

    /**
     * Whether the other is a convex polyhedron with the same vertices, in any order.
     */
    @Override
    public boolean eq(Solid<E, C> other) {
        if (!(other instanceof ConvexPolyhedron<E, C> o) || o.exactVertices.size() != exactVertices.size()) {
            return false;
        }
        return exactVertices.stream().allMatch(v -> o.exactVertices.stream().anyMatch(w ->
            v.getX().eq(w.getX()) && v.getY().eq(w.getY()) && v.getZ().eq(w.getZ())));
    }

    /**
     * See {@link Shape#equals(Shape, Object)}.
     */
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return exactVertices.size();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        if (!(o instanceof ConvexPolyhedron<?, ?> other) || other.exactVertices.size() != exactVertices.size()) {
            return false;
        }
        return exactVertices.stream().allMatch(v -> other.exactVertices.stream().anyMatch(w ->
            strictlyEqual(v.getX(), w.getX()) && strictlyEqual(v.getY(), w.getY()) && strictlyEqual(v.getZ(), w.getZ())));
    }

    private static boolean strictlyEqual(Object a, Object b) {
        return a instanceof Uncertain uncertain ? uncertain.strictlyEquals(b) : a.equals(b);
    }

    @Override
    public ConvexPolyhedron<E, C> times(E multiplier) {
        return new ConvexPolyhedron<>(exactVertices.stream().map(v -> v.times(multiplier)).toList());
    }

    @Override
    public ConvexPolyhedron<E, C> dividedBy(@NotZero long divisor) {
        return new ConvexPolyhedron<>(exactVertices.stream().map(v -> v.dividedBy(field().one().times(divisor))).toList());
    }

    @Override
    public ConvexPolyhedron<E, C> times(long multiplier) {
        return new ConvexPolyhedron<>(exactVertices.stream().map(v -> v.times(field().one().times(multiplier))).toList());
    }

    @Override
    public ConvexPolyhedron<E, C> times(double multiplier) {
        return new ConvexPolyhedron<>(exactVertices.stream().map(v -> v.times(field().one().times(multiplier))).toList());
    }

    @Override
    public String toString() {
        return "ConvexPolyhedron{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return exactVertices.toString();
    }
}

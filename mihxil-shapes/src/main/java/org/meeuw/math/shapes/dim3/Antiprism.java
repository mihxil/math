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

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A uniform antiprism: two regular {@link #n()}-gons with edge {@link #edge()}, the one turned half a side with respect
 * to the other, joined by a band of equilateral triangles. All edges are equal. Like a {@link Prism}, it stands upright;
 * with 3 sides it is the octahedron.
 * <p>
 * Its {@link #height()} follows from the edge: each side edge spans half a side of the polygons horizontally, so
 * {@code height² = edge² - (2 R sin(π / 2n))²}, with {@code R} the {@link #circumradius()} (calculated by us). The volume
 * and surface area are calculated from the faces, and their formulas are checked against that.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Antiprism">Wikipedia: Antiprism</a>
 * @since 1.1
 */
@Getter
public class Antiprism<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E edge;

    /**
     * @param n    the number of sides of the polygons, at least 3
     * @param edge the length of all edges
     */
    public Antiprism(int n, E edge) {
        if (n < 3) {
            throw new IllegalArgumentException("An antiprism needs a polygon of at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
    }

    /**
     * The vertices: those of the polygon at the top ({@code y = -height/2}), turned half a side, and then those of the
     * one at the bottom.
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C half = height().dividedBy(2);
        List<FieldVector3<C, C>> result = new ArrayList<>(Polyhedra.regularPolygon(n, circumradius(), half.negation(), 1));
        result.addAll(Polyhedra.regularPolygon(n, circumradius(), half, 0));
        return result.stream();
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        List<FieldVector3<C, C>> v = vertices().toList();
        return IntStream.range(0, n).boxed().flatMap(i -> Stream.of(
            new Edge<>(v.get(i), v.get((i + 1) % n)),
            new Edge<>(v.get(n + i), v.get(n + (i + 1) % n)),
            new Edge<>(v.get(i), v.get(n + i)),
            new Edge<>(v.get(i), v.get(n + (i + 1) % n))
        ));
    }

    /**
     * The distance of the vertices of the polygons to the axis.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Circumradius">Wikipedia: Regular polygon, Circumradius</a>
     */
    @Formula("a / (2 * sin(pi / n))")
    public C circumradius() {
        C e = edge.complete();
        return e.dividedBy(e.getStructure().pi().dividedBy(n).sin().times(2));
    }

    /**
     * The distance between the polygons. The source has the vertices on a circle with radius 1; we scaled that to the
     * {@link #circumradius()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Antiprism#Right_antiprism">Wikipedia: Antiprism, Right antiprism</a>
     */
    @Formula("a * sqrt(2 * (cos(pi / n) - cos(2 * pi / n))) / (2 * sin(pi / n))")
    public C height() {
        C e = edge.complete();
        C horizontal = circumradius().times(e.getStructure().pi().dividedBy(2L * n).sin()).times(2);
        return e.sqr().minus(horizontal.sqr()).sqrt();
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#volume()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Antiprism#Volume_and_surface_area">Wikipedia: Antiprism, Volume and surface area</a>
     */
    @Formula("n * sqrt(4 * cos(pi / (2 * n))^2 - 1) * sin(3 * pi / (2 * n)) * a^3 / (12 * sin(pi / n)^2)")
    @Override
    public C volume() {
        return Polyhedron.super.volume();
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#surfaceArea()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Antiprism#Volume_and_surface_area">Wikipedia: Antiprism, Volume and surface area</a>
     */
    @Formula("n * (cot(pi / n) + sqrt(3)) * a^2 / 2")
    @Override
    public C surfaceArea() {
        return Polyhedron.super.surfaceArea();
    }

    @Override
    public int numberOfVertices() {
        return 2 * n;
    }

    @Override
    public int numberOfEdges() {
        return 4 * n;
    }

    @Override
    public int numberOfFaces() {
        return 2 * n + 2;
    }

    @Override
    public Antiprism<C, C> complete() {
        return new Antiprism<>(n, edge.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Antiprism<E, C> antiprism && n == antiprism.n && edge.eq(antiprism.edge);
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
        return n;
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Antiprism::n, Antiprism::edge);
    }

    @Override
    public Antiprism<E, C> times(E multiplier) {
        return new Antiprism<>(n, edge.times(multiplier));
    }

    @Override
    public Antiprism<E, C> dividedBy(@NotZero long divisor) {
        return new Antiprism<>(n, edge.dividedBy(divisor));
    }

    @Override
    public Antiprism<E, C> times(long multiplier) {
        return new Antiprism<>(n, edge.times(multiplier));
    }

    @Override
    public Antiprism<E, C> times(double multiplier) {
        return new Antiprism<>(n, edge.times(multiplier));
    }

    @Override
    public String toString() {
        return "Antiprism{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gon, edge: " + edge;
    }
}

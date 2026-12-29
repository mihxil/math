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
 * A frustum of a right {@link Pyramid}: a pyramid of which the top is cut off, parallel to the base. Two regular
 * {@link #n()}-gons, the base with edge {@link #edge()} and the top with edge {@link #topEdge()}, {@link #height()} apart,
 * joined by trapezoids. Like the pyramid it stands upright: the base at {@code y = height/2}, the top at
 * {@code y = -height/2} (y points down). With a top edge equal to the edge it is a {@link Prism}. The surface area is
 * calculated from the faces.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Frustum">Wikipedia: Frustum</a>
 * @since 1.1
 */
@Getter
public class Frustum<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a1")
    private final E edge;
    @Symbol("a2")
    private final E topEdge;
    @Symbol("h")
    private final E height;

    /**
     * @param n       the number of sides of the polygons, at least 3
     * @param edge    the length of the edges of the base
     * @param topEdge the length of the edges of the top
     * @param height  the distance between the base and the top
     */
    public Frustum(int n, E edge, E topEdge, E height) {
        if (n < 3) {
            throw new IllegalArgumentException("A frustum needs polygons of at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
        this.topEdge = topEdge;
        this.height = height;
    }

    /**
     * The vertices: those of the base ({@code y = height/2}), and then those of the top, right above them.
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C half = height.complete().dividedBy(2);
        List<FieldVector3<C, C>> result = new ArrayList<>(Polyhedra.regularPolygon(n, circumradius(edge.complete()), half, 0));
        result.addAll(Polyhedra.regularPolygon(n, circumradius(topEdge.complete()), half.negation(), 0));
        return result.stream();
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        List<FieldVector3<C, C>> v = vertices().toList();
        return IntStream.range(0, n).boxed().flatMap(i -> Stream.of(
            new Edge<>(v.get(i), v.get((i + 1) % n)),
            new Edge<>(v.get(n + i), v.get(n + (i + 1) % n)),
            new Edge<>(v.get(i), v.get(n + i))
        ));
    }

    /**
     * Through the vertices of the base and the top, or, if one of them is far wider, around that one.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return Polyhedra.sphereAroundTwoCircles(circumradius(edge.complete()), circumradius(topEdge.complete()), height.complete());
    }

    /**
     * {@code h (A₁ + A₂ + √(A₁ A₂)) / 3}, with {@code A₁} and {@code A₂} the areas of the base and the top, which for
     * regular polygons is the formula.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Frustum#Volume">Wikipedia: Frustum, Volume</a>
     */
    @Formula("n * h * (a1^2 + a1 * a2 + a2^2) * cot(pi / n) / 12")
    @Override
    public C volume() {
        C base = area(edge.complete());
        C top = area(topEdge.complete());
        return base.plus(top).plus(base.times(top).sqrt()).times(height.complete()).dividedBy(3);
    }

    /**
     * The distance of the vertices of a regular polygon with this edge to its center.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Circumradius">Wikipedia: Regular polygon, Circumradius</a>
     */
    private C circumradius(C e) {
        return e.dividedBy(e.getStructure().pi().dividedBy(n).sin().times(2));
    }

    /**
     * The area of a regular polygon with this edge: {@code n a² / (4 tan(π / n))}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Area">Wikipedia: Regular polygon, Area</a>
     */
    private C area(C e) {
        return e.sqr().times(n).dividedBy(e.getStructure().pi().dividedBy(n).tan().times(4));
    }

    @Override
    public int numberOfVertices() {
        return 2 * n;
    }

    @Override
    public int numberOfEdges() {
        return 3 * n;
    }

    @Override
    public int numberOfFaces() {
        return n + 2;
    }

    @Override
    public Frustum<C, C> complete() {
        return new Frustum<>(n, edge.complete(), topEdge.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Frustum<E, C> o && n == o.n && edge.eq(o.edge) && topEdge.eq(o.topEdge) && height.eq(o.height);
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
        return strictlyEqual(this, o, Frustum::n, Frustum::edge, Frustum::topEdge, Frustum::height);
    }

    @Override
    public Frustum<E, C> times(E multiplier) {
        return new Frustum<>(n, edge.times(multiplier), topEdge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Frustum<E, C> dividedBy(@NotZero long divisor) {
        return new Frustum<>(n, edge.dividedBy(divisor), topEdge.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Frustum<E, C> times(long multiplier) {
        return new Frustum<>(n, edge.times(multiplier), topEdge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Frustum<E, C> times(double multiplier) {
        return new Frustum<>(n, edge.times(multiplier), topEdge.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Frustum{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gon, edge: " + edge + ", top edge: " + topEdge + ", height: " + height;
    }
}

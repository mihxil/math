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
 * A right prism on a regular polygon: two regular {@link #n()}-gons with edge {@link #edge()}, one {@link #height()}
 * above the other, joined by rectangles. It stands upright: the polygons are horizontal, and the y-axis (pointing down)
 * is its axis. With a height equal to the edge it is a uniform prism, of which all edges are equal; with 4 sides, that
 * is the cube.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Prism_(geometry)">Wikipedia: Prism</a>
 * @since 1.1
 */
@Getter
public class Prism<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E edge;
    @Symbol("h")
    private final E height;

    /**
     * @param n      the number of sides of the polygons, at least 3
     * @param edge   the length of the edges of the polygons
     * @param height the distance between the polygons
     */
    public Prism(int n, E edge, E height) {
        if (n < 3) {
            throw new IllegalArgumentException("A prism needs a polygon of at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
        this.height = height;
    }

    /**
     * The uniform prism: all edges have the same length.
     */
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Prism<E, C> uniform(int n, E edge) {
        return new Prism<>(n, edge, edge);
    }

    /**
     * The vertices: those of the polygon at the top ({@code y = -height/2}) and then those of the one at the bottom.
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C half = height.complete().dividedBy(2);
        List<FieldVector3<C, C>> result = new ArrayList<>(Polyhedra.regularPolygon(n, circumradius(), half.negation(), 0));
        result.addAll(Polyhedra.regularPolygon(n, circumradius(), half, 0));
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
     * The area of one of the polygons.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Area">Wikipedia: Regular polygon, Area</a>
     */
    @Symbol("A")
    @Formula("n * a^2 * cot(pi / n) / 4")
    public C baseArea() {
        C e = edge.complete();
        return e.sqr().times(n).dividedBy(e.getStructure().pi().dividedBy(n).tan().times(4));
    }

    /**
     * The base area times the height.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Prism_(geometry)#Volume">Wikipedia: Prism, Volume</a>
     */
    @Formula("A * h")
    @Override
    public C volume() {
        return baseArea().times(height.complete());
    }

    /**
     * The two polygons and the {@code n} rectangles of the sides.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Prism_(geometry)#Surface_area">Wikipedia: Prism, Surface area</a>
     */
    @Formula("2 * A + n * a * h")
    @Override
    public C surfaceArea() {
        return baseArea().times(2).plus(edge.times(height).times(n).complete());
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
    public Prism<C, C> complete() {
        return new Prism<>(n, edge.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Prism<E, C> prism && n == prism.n && edge.eq(prism.edge) && height.eq(prism.height);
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
        return strictlyEqual(this, o, Prism::n, Prism::edge, Prism::height);
    }

    @Override
    public Prism<E, C> times(E multiplier) {
        return new Prism<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Prism<E, C> dividedBy(@NotZero long divisor) {
        return new Prism<>(n, edge.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Prism<E, C> times(long multiplier) {
        return new Prism<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Prism<E, C> times(double multiplier) {
        return new Prism<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Prism{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gon, edge: " + edge + ", height: " + height;
    }
}

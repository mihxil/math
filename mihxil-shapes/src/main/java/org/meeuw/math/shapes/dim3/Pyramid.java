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
 * A right pyramid on a regular polygon: a regular {@link #n()}-gon with edge {@link #edge()}, and an apex
 * {@link #height()} straight above its center. The polygon is horizontal at the bottom, and the origin is halfway the
 * height. With 3 sides and a height of {@code edge √(2/3)} it is the tetrahedron.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Pyramid_(geometry)">Wikipedia: Pyramid</a>
 * @since 1.1
 */
@Getter
public class Pyramid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E edge;
    @Symbol("h")
    private final E height;

    /**
     * @param n      the number of sides of the base, at least 3
     * @param edge   the length of the edges of the base
     * @param height the distance of the apex to the base
     */
    public Pyramid(int n, E edge, E height) {
        if (n < 3) {
            throw new IllegalArgumentException("A pyramid needs a base of at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
        this.height = height;
    }

    /**
     * The vertices: those of the base ({@code y = height/2}, y points down), and then the apex.
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C half = height.complete().dividedBy(2);
        List<FieldVector3<C, C>> result = new ArrayList<>(Polyhedra.regularPolygon(n, circumradius(), half, 0));
        C zero = half.getStructure().zero();
        result.add(FieldVector3.of(zero, half.negation(), zero));
        return result.stream();
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        List<FieldVector3<C, C>> v = vertices().toList();
        return IntStream.range(0, n).boxed().flatMap(i -> Stream.of(
            new Edge<>(v.get(i), v.get((i + 1) % n)),
            new Edge<>(v.get(i), v.get(n))
        ));
    }

    /**
     * Through the apex and the vertices of the base, or, for a flat pyramid, around the base.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return Polyhedra.sphereAroundApexAndBase(circumradius(), height.complete());
    }

    /**
     * The distance of the vertices of the base to its center.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Circumradius">Wikipedia: Regular polygon, Circumradius</a>
     */
    @Formula("a / (2 * sin(pi / n))")
    public C circumradius() {
        C e = edge.complete();
        return e.dividedBy(e.getStructure().pi().dividedBy(n).sin().times(2));
    }

    /**
     * The distance of the middle of the sides of the base to its center.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Apothem">Wikipedia: Apothem</a>
     */
    @Formula("a / (2 * tan(pi / n))")
    public C apothem() {
        C e = edge.complete();
        return e.dividedBy(e.getStructure().pi().dividedBy(n).tan().times(2));
    }

    /**
     * The area of the base: half its perimeter times its {@link #apothem()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Area">Wikipedia: Regular polygon, Area</a>
     */
    @Symbol("A")
    @Formula("n * a^2 * cot(pi / n) / 4")
    public C baseArea() {
        return apothem().times(edge.complete()).times(n).dividedBy(2);
    }

    /**
     * The height of the triangles, from the middle of a side of the base to the apex: by Pythagoras, from the height
     * and the {@link #apothem()}.
     */
    @Symbol("s")
    @Formula("sqrt(h^2 + (a / (2 * tan(pi / n)))^2)")
    public C slantHeight() {
        return height.complete().sqr().plus(apothem().sqr()).sqrt();
    }

    /**
     * One third of the base area times the height.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pyramid_(geometry)#Volume">Wikipedia: Pyramid, Volume</a>
     */
    @Formula("A * h / 3")
    @Override
    public C volume() {
        return baseArea().times(height.complete()).dividedBy(3);
    }

    /**
     * The base and the {@code n} triangles of the sides, of which the height is the {@link #slantHeight()}. Calculated by
     * us.
     */
    @Formula("A + n * a * s / 2")
    @Override
    public C surfaceArea() {
        return baseArea().plus(slantHeight().times(edge.complete()).times(n).dividedBy(2));
    }

    @Override
    public int numberOfVertices() {
        return n + 1;
    }

    @Override
    public int numberOfEdges() {
        return 2 * n;
    }

    @Override
    public int numberOfFaces() {
        return n + 1;
    }

    @Override
    public Pyramid<C, C> complete() {
        return new Pyramid<>(n, edge.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Pyramid<E, C> pyramid && n == pyramid.n && edge.eq(pyramid.edge) && height.eq(pyramid.height);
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
        return strictlyEqual(this, o, Pyramid::n, Pyramid::edge, Pyramid::height);
    }

    @Override
    public Pyramid<E, C> times(E multiplier) {
        return new Pyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Pyramid<E, C> dividedBy(@NotZero long divisor) {
        return new Pyramid<>(n, edge.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Pyramid<E, C> times(long multiplier) {
        return new Pyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Pyramid<E, C> times(double multiplier) {
        return new Pyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Pyramid{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gon, edge: " + edge + ", height: " + height;
    }
}

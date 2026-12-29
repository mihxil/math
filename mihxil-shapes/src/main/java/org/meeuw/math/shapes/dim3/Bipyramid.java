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
 * A right bipyramid: two {@link Pyramid pyramids} on the same regular {@link #n()}-gon with edge {@link #edge()}, the one
 * pointing up, the other down, {@link #height()} from apex to apex. It stands upright, with the polygon horizontal
 * through the origin. With 4 sides and a height of {@code edge √2} it is the octahedron. It is the dual of the
 * {@link Prism}. The volume and surface area are calculated from the faces, and their formulas are checked against that.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Bipyramid">Wikipedia: Bipyramid</a>
 * @since 1.1
 */
@Getter
public class Bipyramid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E edge;
    @Symbol("h")
    private final E height;

    /**
     * @param n      the number of sides of the polygon, at least 3
     * @param edge   the length of the edges of the polygon
     * @param height the distance between the apices
     */
    public Bipyramid(int n, E edge, E height) {
        if (n < 3) {
            throw new IllegalArgumentException("A bipyramid needs a polygon of at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
        this.height = height;
    }

    /**
     * The vertices: those of the polygon ({@code y = 0}), and then the apex at the top ({@code y = -height/2}, y points
     * down) and the one at the bottom.
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C half = height.complete().dividedBy(2);
        C zero = half.getStructure().zero();
        List<FieldVector3<C, C>> result = new ArrayList<>(Polyhedra.regularPolygon(n, circumradius(), zero, 0));
        result.add(FieldVector3.of(zero, half.negation(), zero));
        result.add(FieldVector3.of(zero, half, zero));
        return result.stream();
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        List<FieldVector3<C, C>> v = vertices().toList();
        return IntStream.range(0, n).boxed().flatMap(i -> Stream.of(
            new Edge<>(v.get(i), v.get((i + 1) % n)),
            new Edge<>(v.get(i), v.get(n)),
            new Edge<>(v.get(i), v.get(n + 1))
        ));
    }

    /**
     * The distance of the vertices of the polygon to the axis.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Regular_polygon#Circumradius">Wikipedia: Regular polygon, Circumradius</a>
     */
    @Formula("a / (2 * sin(pi / n))")
    public C circumradius() {
        C e = edge.complete();
        return e.dividedBy(e.getStructure().pi().dividedBy(n).sin().times(2));
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#volume()}. Our {@code h} is from apex to apex, twice that of
     * the source, which is from the base to either apex.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Bipyramid#Definition_and_properties">Wikipedia: Bipyramid, Definition and properties</a>
     */
    @Formula("n * h * a^2 * cot(pi / n) / 12")
    @Override
    public C volume() {
        return Polyhedron.super.volume();
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#surfaceArea()}. The formula is calculated by us: {@code 2n}
     * triangles with base {@code a}, of which the height follows by Pythagoras from half {@code h} and the apothem of the
     * polygon, {@code a cot(π / n) / 2}.
     */
    @Formula("n * a * sqrt(h^2 + (a * cot(pi / n))^2) / 2")
    @Override
    public C surfaceArea() {
        return Polyhedron.super.surfaceArea();
    }

    @Override
    public int numberOfVertices() {
        return n + 2;
    }

    @Override
    public int numberOfEdges() {
        return 3 * n;
    }

    @Override
    public int numberOfFaces() {
        return 2 * n;
    }

    @Override
    public Bipyramid<C, C> complete() {
        return new Bipyramid<>(n, edge.complete(), height.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Bipyramid<E, C> o && n == o.n && edge.eq(o.edge) && height.eq(o.height);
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
        return strictlyEqual(this, o, Bipyramid::n, Bipyramid::edge, Bipyramid::height);
    }

    @Override
    public Bipyramid<E, C> times(E multiplier) {
        return new Bipyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Bipyramid<E, C> dividedBy(@NotZero long divisor) {
        return new Bipyramid<>(n, edge.dividedBy(divisor), height.dividedBy(divisor));
    }

    @Override
    public Bipyramid<E, C> times(long multiplier) {
        return new Bipyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public Bipyramid<E, C> times(double multiplier) {
        return new Bipyramid<>(n, edge.times(multiplier), height.times(multiplier));
    }

    @Override
    public String toString() {
        return "Bipyramid{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gon, edge: " + edge + ", height: " + height;
    }
}

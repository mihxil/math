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

import lombok.AccessLevel;
import lombok.Getter;

import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A trapezohedron: the dual of the uniform {@link Antiprism} with {@link #n()} sides, of {@code 2n} kites, with the
 * given length of its shortest edges ({@link #edge()}). It stands upright, like the antiprism. With 3 sides it is the
 * cube; with 5, the shape of a ten-sided die. The volume and surface area are calculated from its faces, and their
 * formulas are checked against that.
 * <p>
 * Those formulas were derived by us, as there seem to be none published. With {@code s = sin(π / 2n)}, and the
 * antiprism of edge 1 reciprocated in the unit sphere: the apices are at height {@code 2 / h}, with {@code h} the
 * height of the antiprism, and the other vertices zigzag around the middle. The edges of that zigzag are the shortest,
 * {@code 16 s² / √(4 cos²(π / 2n) - 1)}. All faces are kites at the same distance from the center, the reciprocal of
 * the circumradius of the antiprism, so the volume is a third of that times the surface area; the area of a kite is
 * half the product of its diagonals. Scaled so that the shortest edges are {@link #edge()}, that gives the formulas of
 * {@link #volume()} and {@link #surfaceArea()}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Trapezohedron">Wikipedia: Trapezohedron</a>
 * @since 1.1
 */
@Getter
public class Trapezohedron<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    @Symbol("n")
    private final int n;
    @Symbol("a")
    private final E edge;

    /**
     * Calculated when first needed.
     */
    @Getter(AccessLevel.NONE)
    private ConvexPolyhedron<C, C> hull;

    /**
     * @param n    the number of sides of the antiprism of which it is the dual, at least 3
     * @param edge the length of the shortest edges
     */
    public Trapezohedron(int n, E edge) {
        if (n < 3) {
            throw new IllegalArgumentException("A trapezohedron needs at least 3 sides, not " + n);
        }
        this.n = n;
        this.edge = edge;
    }

    /**
     * The vertices: one for every face of the antiprism, the reciprocal of its plane in a sphere around the center.
     * Then scaled so that the shortest edges are {@link #edge()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Dual_polyhedron#Polar_reciprocation">Wikipedia: Polar reciprocation</a>
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        return hull().vertices();
    }

    @Override
    public Stream<Face<C, C>> faces() {
        return hull().faces();
    }

    /**
     * The edges, of the faces. There are two lengths: those of the {@code 2n} edges at the top and the bottom, and
     * those of the zigzag around the middle.
     */
    @Override
    public Stream<Edge<C, C>> edges() {
        return hull().edges();
    }

    private ConvexPolyhedron<C, C> hull() {
        ConvexPolyhedron<C, C> result = hull;
        if (result == null) {
            C one = edge.complete().getStructure().one();
            result = Polyhedra.dual(new Antiprism<>(n, one), edge.complete());
            this.hull = result;
        }
        return result;
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#volume()}. The formula is derived by us, see the class.
     */
    @Formula("n * (1 + 2 * cos(pi / n)) * a^3 / (48 * sin(pi / (2 * n))^3)")
    @Override
    public C volume() {
        return Polyhedron.super.volume();
    }

    /**
     * Calculated from the faces, see {@link Polyhedron#surfaceArea()}. The formula is derived by us, see the class.
     */
    @Formula("n * a^2 * sqrt((1 + 2 * cos(pi / n)) * (3 - 2 * cos(pi / n))) / (4 * sin(pi / (2 * n))^2)")
    @Override
    public C surfaceArea() {
        return Polyhedron.super.surfaceArea();
    }

    @Override
    public int numberOfVertices() {
        return 2 * n + 2;
    }

    @Override
    public int numberOfEdges() {
        return 4 * n;
    }

    @Override
    public int numberOfFaces() {
        return 2 * n;
    }

    @Override
    public Trapezohedron<C, C> complete() {
        return new Trapezohedron<>(n, edge.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return edge.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof Trapezohedron<E, C> o && n == o.n && edge.eq(o.edge);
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
        return strictlyEqual(this, o, Trapezohedron::n, Trapezohedron::edge);
    }

    @Override
    public Trapezohedron<E, C> times(E multiplier) {
        return new Trapezohedron<>(n, edge.times(multiplier));
    }

    @Override
    public Trapezohedron<E, C> dividedBy(@NotZero long divisor) {
        return new Trapezohedron<>(n, edge.dividedBy(divisor));
    }

    @Override
    public Trapezohedron<E, C> times(long multiplier) {
        return new Trapezohedron<>(n, edge.times(multiplier));
    }

    @Override
    public Trapezohedron<E, C> times(double multiplier) {
        return new Trapezohedron<>(n, edge.times(multiplier));
    }

    @Override
    public String toString() {
        return "Trapezohedron{" + parametersString() + "}";
    }

    @Override
    public String parametersString() {
        return n + "-gonal, shortest edge: " + edge;
    }
}

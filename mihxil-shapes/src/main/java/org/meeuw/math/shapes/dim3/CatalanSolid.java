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

import java.util.Optional;
import java.util.stream.Stream;

import org.meeuw.math.Formulas;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * A {@link CatalanSolidEnum Catalan solid}, with a given length of its shortest edges ({@link #size()}). Its volume and
 * surface area are calculated from its faces.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Catalan_solid">Wikipedia: Catalan solid</a>
 * @since 1.1
 */
@Getter
public class CatalanSolid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    private final CatalanSolidEnum type;
    @Symbol("a")
    private final E size;

    /**
     * Calculated when first needed.
     */
    @Getter(AccessLevel.NONE)
    private ConvexPolyhedron<C, C> hull;

    /**
     * @param type which one
     * @param size the length of the edges
     */
    public CatalanSolid(CatalanSolidEnum type, E size) {
        this.type = type;
        this.size = size;
    }

    /**
     * The vertices, with the solid centered at the origin: one for every face of the {@link CatalanSolidEnum#dual()
     * dual} Archimedean solid, the reciprocal of its plane in a sphere around the center. Then scaled so that the
     * shortest edges are {@link #size()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Dual_polyhedron#Polar_reciprocation">Wikipedia: Polar reciprocation</a>
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        return hull().vertices();
    }

    /**
     * The faces, of the convex hull of the vertices.
     */
    @Override
    public Stream<Face<C, C>> faces() {
        return hull().faces();
    }

    /**
     * The edges, of the faces. Unlike those of the Archimedean solids, they are not all of the same length.
     */
    @Override
    public Stream<Edge<C, C>> edges() {
        return hull().edges();
    }

    private ConvexPolyhedron<C, C> hull() {
        ConvexPolyhedron<C, C> result = hull;
        if (result == null) {
            C one = size.complete().getStructure().one();
            result = Polyhedra.dual(new ArchimedeanSolid<>(type.dual(), one), size.complete());
            this.hull = result;
        }
        return result;
    }

    @Override
    public int numberOfVertices() {
        return type.vertices();
    }

    @Override
    public int numberOfEdges() {
        return type.edges();
    }

    @Override
    public int numberOfFaces() {
        return type.faces();
    }

    @Override
    public CatalanSolid<C, C> complete() {
        return new CatalanSolid<>(type, size.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return size.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof CatalanSolid<E, C> solid && type == solid.type && size.eq(solid.size);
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
        return type.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, CatalanSolid::type, CatalanSolid::size);
    }

    @Override
    public CatalanSolid<E, C> times(E multiplier) {
        return new CatalanSolid<>(type, size.times(multiplier));
    }

    @Override
    public CatalanSolid<E, C> dividedBy(@NotZero long divisor) {
        return new CatalanSolid<>(type, size.dividedBy(divisor));
    }

    @Override
    public CatalanSolid<E, C> times(long multiplier) {
        return new CatalanSolid<>(type, size.times(multiplier));
    }

    @Override
    public CatalanSolid<E, C> times(double multiplier) {
        return new CatalanSolid<>(type, size.times(multiplier));
    }

    @Override
    public String toString() {
        return String.format("%s, shortest edge: %s", Shape.name(type.name()), size);
    }

    /**
     * Its name, and the links about this one, and about all of its kind.
     */
    @Override
    public Description getDescription() {
        return Description.of(Shape.name(type.name()), JavadocLinks.merge(JavadocLinks.of(type), JavadocLinks.of(getClass())));
    }

    /**
     * The formulas are on the {@link #type() kind} of solid, in the length {@code a} of its shortest edges, the
     * {@link #size()}.
     */
    @Override
    public Optional<Formulas.Known> formula(String method) {
        return Formulas.of(type, method);
    }

    @Override
    public String parametersString() {
        return type.name();
    }
}

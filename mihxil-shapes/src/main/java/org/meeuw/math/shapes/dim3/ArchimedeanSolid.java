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

import java.util.*;
import java.util.stream.Stream;

import org.meeuw.math.Formulas;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.shapes.dim3.Polyhedra.Permutations.*;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * An {@link ArchimedeanSolidEnum Archimedean solid}, with a given edge length ({@link #size()}). Its volume and surface
 * area are calculated from its faces.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Archimedean_solid">Wikipedia: Archimedean solid</a>
 * @since 1.1
 */
@Getter
public class ArchimedeanSolid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    private final ArchimedeanSolidEnum type;
    @Symbol("a")
    private final E size;

    /**
     * @param type which one
     * @param size the length of the edges
     */
    public ArchimedeanSolid(ArchimedeanSolidEnum type, E size) {
        this.type = type;
        this.size = size;
    }

    /**
     * The vertices, with the solid centered at the origin. These are the coordinates in the articles on Wikipedia (see
     * {@link ArchimedeanSolidEnum}), scaled to the edge length {@link #size()}. Two are calculated by us:
     * <ul>
     *     <li>the truncated icosahedron, of which the article gives no coordinates, by cutting off the corners of an
     *     icosahedron at a third of each edge</li>
     *     <li>the snub dodecahedron, of which the article's coordinates are not sourced, from coordinates with
     *     {@code ξ} the real root of {@code ξ³ - 2ξ = φ}, {@code α = ξ - 1/ξ} and {@code β = ξφ + φ² + φ/ξ}: the even
     *     permutations, with an even number of plus signs, of {@code (2α, 2, 2β)}, {@code (α + β/φ + φ, -αφ + β + 1/φ,
     *     α/φ + βφ - 1)}, {@code (-α/φ + βφ + 1, -α + β/φ - φ, αφ + β - 1/φ)}, {@code (-α/φ + βφ - 1, α - β/φ - φ,
     *     αφ + β + 1/φ)} and {@code (α + β/φ - φ, αφ - β + 1/φ, α/φ + βφ + 1)}. They are tested to give 60 vertices on
     *     one sphere, with 150 equal edges and 92 faces.</li>
     * </ul>
     * The snub cube uses the tribonacci constant, the real root of {@code t³ = t² + t + 1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Truncation_(geometry)">Wikipedia: Truncation</a>
     * @see <a href="https://en.wikipedia.org/wiki/Generalizations_of_Fibonacci_numbers#Tribonacci_numbers">Wikipedia: Tribonacci numbers</a>
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        List<FieldVector3<C, C>> unit = unitVertices(size.complete());
        C scale = size.complete().dividedBy(Polyhedra.shortestDistance(unit));
        return unit.stream().map(v -> v.times(scale));
    }

    private List<FieldVector3<C, C>> unitVertices(C any) {
        C one = any.getStructure().one();
        C zero = any.getStructure().zero();
        C two = one.times(2);
        C sqrt2 = two.sqrt();
        C phi = one.plus(one.times(5).sqrt()).dividedBy(2);
        C phi2 = phi.sqr();
        C phiInverse = phi.minus(one);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        switch (type) {
            // with an even number of minus signs, i.e. an odd number of plus signs
            case TRUNCATED_TETRAHEDRON -> result.addAll(Polyhedra.permutations(one.times(3), one, one, ALL, plus -> plus % 2 == 1));
            case CUBOCTAHEDRON -> result.addAll(Polyhedra.permutations(one, one, zero, ALL, plus -> true));
            case TRUNCATED_CUBE -> result.addAll(Polyhedra.permutations(sqrt2.minus(one), one, one, ALL, plus -> true));
            case TRUNCATED_OCTAHEDRON -> result.addAll(Polyhedra.permutations(zero, one, two, ALL, plus -> true));
            case RHOMBICUBOCTAHEDRON -> result.addAll(Polyhedra.permutations(one.plus(sqrt2), one, one, ALL, plus -> true));
            case TRUNCATED_CUBOCTAHEDRON -> result.addAll(Polyhedra.permutations(one, one.plus(sqrt2), one.plus(sqrt2.times(2)), ALL, plus -> true));
            case SNUB_CUBE -> {
                C nineteen = one.times(19);
                C root33 = one.times(33).sqrt().times(3);
                C t = one.plus(nineteen.plus(root33).root(3)).plus(nineteen.minus(root33).root(3)).dividedBy(3);
                result.addAll(Polyhedra.permutations(one, t.inverse(), t, EVEN, plus -> plus % 2 == 0));
                result.addAll(Polyhedra.permutations(one, t.inverse(), t, ODD, plus -> plus % 2 == 1));
            }
            case ICOSIDODECAHEDRON -> {
                result.addAll(Polyhedra.permutations(zero, zero, phi, EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(one.dividedBy(2), phi.dividedBy(2), phi2.dividedBy(2), EVEN, plus -> true));
            }
            case TRUNCATED_DODECAHEDRON -> {
                result.addAll(Polyhedra.permutations(zero, phiInverse, two.plus(phi), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phiInverse, phi, phi.times(2), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phi, two, phi.plus(one), EVEN, plus -> true));
            }
            case TRUNCATED_ICOSAHEDRON -> {
                PlatonicSolid<C, C> icosahedron = new PlatonicSolid<>(PlatonicSolidEnum.ICOSAHEDRON, one);
                icosahedron.edges().forEach(edge -> {
                    FieldVector3<C, C> third = edge.asVector().dividedBy(one.times(3));
                    result.add(edge.from().plus(third));
                    result.add(edge.to().minus(third));
                });
            }
            case RHOMBICOSIDODECAHEDRON -> {
                result.addAll(Polyhedra.permutations(one, one, phi2.times(phi), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phi2, phi, phi.times(2), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(two.plus(phi), zero, phi2, EVEN, plus -> true));
            }
            case TRUNCATED_ICOSIDODECAHEDRON -> {
                result.addAll(Polyhedra.permutations(phiInverse, phiInverse, phi.plus(one.times(3)), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phiInverse.times(2), phi, phi.times(2).plus(one), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phiInverse, phi2, phi.times(3).minus(one), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phi.times(2).minus(one), two, two.plus(phi), EVEN, plus -> true));
                result.addAll(Polyhedra.permutations(phi, one.times(3), phi.times(2), EVEN, plus -> true));
            }
            case SNUB_DODECAHEDRON -> {
                C root = phi.minus(one.times(5).dividedBy(27)).sqrt().dividedBy(2);
                C xi = phi.dividedBy(2).plus(root).root(3).plus(phi.dividedBy(2).minus(root).root(3));
                C a = xi.minus(xi.inverse());
                C b = xi.times(phi).plus(phi2).plus(phi.dividedBy(xi));
                for (List<C> v : List.of(
                    List.of(a.times(2), two, b.times(2)),
                    List.of(a.plus(b.dividedBy(phi)).plus(phi), a.times(phi).negation().plus(b).plus(phiInverse), a.dividedBy(phi).plus(b.times(phi)).minus(one)),
                    List.of(a.dividedBy(phi).negation().plus(b.times(phi)).plus(one), a.negation().plus(b.dividedBy(phi)).minus(phi), a.times(phi).plus(b).minus(phiInverse)),
                    List.of(a.dividedBy(phi).negation().plus(b.times(phi)).minus(one), a.minus(b.dividedBy(phi)).minus(phi), a.times(phi).plus(b).plus(phiInverse)),
                    List.of(a.plus(b.dividedBy(phi)).minus(phi), a.times(phi).minus(b).plus(phiInverse), a.dividedBy(phi).plus(b.times(phi)).plus(one))
                )) {
                    result.addAll(Polyhedra.permutations(v.get(0), v.get(1), v.get(2), EVEN, plus -> plus % 2 == 0));
                }
            }
            default -> throw new IllegalStateException("Unknown " + type);
        }
        return Polyhedra.distinct(result);
    }

    /**
     * The edges: all have the same length, the shortest distance between vertices.
     */
    @Override
    public Stream<Edge<C, C>> edges() {
        return Polyhedra.shortestEdges(vertices().toList()).stream();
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
    public ArchimedeanSolid<C, C> complete() {
        return new ArchimedeanSolid<>(type, size.complete());
    }

    @Override
    public ScalarField<E, C> field() {
        return size.getStructure();
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof ArchimedeanSolid<E, C> solid && type == solid.type && size.eq(solid.size);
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
        return strictlyEqual(this, o, ArchimedeanSolid::type, ArchimedeanSolid::size);
    }

    @Override
    public ArchimedeanSolid<E, C> times(E multiplier) {
        return new ArchimedeanSolid<>(type, size.times(multiplier));
    }

    @Override
    public ArchimedeanSolid<E, C> dividedBy(@NotZero long divisor) {
        return new ArchimedeanSolid<>(type, size.dividedBy(divisor));
    }

    @Override
    public ArchimedeanSolid<E, C> times(long multiplier) {
        return new ArchimedeanSolid<>(type, size.times(multiplier));
    }

    @Override
    public ArchimedeanSolid<E, C> times(double multiplier) {
        return new ArchimedeanSolid<>(type, size.times(multiplier));
    }

    @Override
    public String toString() {
        return String.format("%s, edge size: %s", Shape.name(type.name()), size);
    }

    /**
     * Its name, and the links about this one, and about all of its kind.
     */
    @Override
    public Description getDescription() {
        return Description.of(Shape.name(type.name()), JavadocLinks.merge(JavadocLinks.of(type), JavadocLinks.of(getClass())));
    }

    /**
     * The formulas are on the {@link #type() kind} of solid, in the length {@code a} of its edge, the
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

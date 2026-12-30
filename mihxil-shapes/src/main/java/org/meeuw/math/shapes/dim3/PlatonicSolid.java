package org.meeuw.math.shapes.dim3;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.meeuw.math.Formulas;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.uncertainnumbers.UncertainUtils;
import org.meeuw.math.validation.NotZero;

/**
 * A {@link PlatonicSolidEnum Platonic solid}, with a given edge length.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Platonic_solid">Wikipedia: Platonic solid</a>
 */
@Getter
public class PlatonicSolid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements Polyhedron<E, C> {

    private final PlatonicSolidEnum type;
    private final ScalarField<E, C> field;
    @Symbol("a")
    private final E size;


    public PlatonicSolid(PlatonicSolidEnum type, E size) {
        this.type = type;
        this.size = size;
        this.field = size.getStructure();
    }

    /**
     * The vertices, with the solid centered at the origin. These are the usual coordinates (see the links), scaled to the
     * edge length {@link #size()}. The dodecahedron and the icosahedron need the golden ratio, i.e. a square root, so the
     * coordinates are in the complete field.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Platonic_solid#Cartesian_coordinates">Wikipedia: Platonic solid, Cartesian coordinates</a>
     * @since 1.1
     */
    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        C edge = size.complete();
        C one = edge.getStructure().one();
        C zero = edge.getStructure().zero();
        C phi = one.plus(one.times(5).sqrt()).dividedBy(2);
        C inversePhi = phi.minus(one);
        List<FieldVector3<C, C>> unit = new ArrayList<>();
        C unitEdge;
        switch (type) {
            case TETRAHEDRON -> {
                unit.add(FieldVector3.of(one, one, one));
                unit.add(FieldVector3.of(one, one.negation(), one.negation()));
                unit.add(FieldVector3.of(one.negation(), one, one.negation()));
                unit.add(FieldVector3.of(one.negation(), one.negation(), one));
                unitEdge = one.times(8).sqrt();
            }
            case CUBE -> {
                unit.addAll(signs(one, one, one));
                unitEdge = one.times(2);
            }
            case OCTAHEDRON -> {
                unit.addAll(signs(one, zero, zero));
                unit.addAll(signs(zero, one, zero));
                unit.addAll(signs(zero, zero, one));
                unitEdge = one.times(2).sqrt();
            }
            case DODECAHEDRON -> {
                unit.addAll(signs(one, one, one));
                unit.addAll(signs(zero, inversePhi, phi));
                unit.addAll(signs(inversePhi, phi, zero));
                unit.addAll(signs(phi, zero, inversePhi));
                unitEdge = inversePhi.times(2);
            }
            case ICOSAHEDRON -> {
                unit.addAll(signs(zero, one, phi));
                unit.addAll(signs(one, phi, zero));
                unit.addAll(signs(phi, zero, one));
                unitEdge = one.times(2);
            }
            default -> throw new IllegalStateException("Unknown " + type);
        }
        C scale = edge.dividedBy(unitEdge);
        return unit.stream().map(v -> v.times(scale));
    }

    /**
     * The edges: the pairs of {@link #vertices()} at a distance of {@link #size()}. That distance is compared as a
     * double, with a relative tolerance of 1e-9, since the coordinates may be uncertain.
     * @since 1.1
     */
    @Override
    public Stream<Edge<C, C>> edges() {
        List<FieldVector3<C, C>> vertices = vertices().toList();
        double edge = size.doubleValue();
        List<Edge<C, C>> edges = new ArrayList<>();
        for (int i = 0; i < vertices.size(); i++) {
            for (int j = i + 1; j < vertices.size(); j++) {
                double distance = vertices.get(j).minus(vertices.get(i)).abs().doubleValue();
                if (Math.abs(distance - edge) <= 1e-9 * edge) {
                    edges.add(new Edge<>(vertices.get(i), vertices.get(j)));
                }
            }
        }
        return edges.stream();
    }

    /**
     * All vectors with these coordinates and any signs: 8, or fewer if some coordinates are zero.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> signs(C x, C y, C z) {
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (C sx : x.isZero() ? List.of(x) : List.of(x, x.negation())) {
            for (C sy : y.isZero() ? List.of(y) : List.of(y, y.negation())) {
                for (C sz : z.isZero() ? List.of(z) : List.of(z, z.negation())) {
                    result.add(FieldVector3.of(sx, sy, sz));
                }
            }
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

    public C dihedralAngle() {
        var p = type.p();
        var q = type.q();
        return
            ((field.pi().dividedBy(q)).cos())
                .dividedBy(
                    field.pi().dividedBy(p).sin()
                ).asin().times(2);
    }

    public C inradius() {
        var theta = dihedralAngle();
        return field.complete(size()).dividedBy(2).dividedBy(
            field.pi().dividedBy(type.p()).tan()
        ).times(theta.dividedBy(2).tan());
    }

    public C circumradius() {
        var theta = dihedralAngle();
        return size().complete().dividedBy(2).times(
            field.pi().dividedBy(type.q()).tan()
        ).times(theta.dividedBy(2).tan());
    }

    /**
     * The formulas are on the {@link #type() kind} of Platonic solid, in its edge {@code a}, the {@link #size()}. Those
     * of the exact methods, like {@link #exactVolume()}, are those of the others, like {@link #volume()}.
     */
    @Override
    public Optional<Formulas.Known> formula(String method) {
        if (method.startsWith(EXACT) && method.length() > EXACT.length()) {
            String rest = method.substring(EXACT.length());
            method = Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
        }
        return Formulas.of(type, method);
    }

    private static final String EXACT = "exact";

    /**
     * The {@link #volume()}, exactly, in the field of the {@link #size() edge}, if it has the square roots needed,
     * like {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}. The formulas are on the
     * {@link #type()}.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if a square root is not in the field
     * @since 1.1
     */
    public E exactVolume() {
        E a3 = size.sqr().times(size);
        return switch (type) {
            case TETRAHEDRON -> a3.dividedBy(root(2).times(6));
            case CUBE -> a3;
            case OCTAHEDRON -> root(2).times(a3).dividedBy(3);
            case DODECAHEDRON -> integer(15).plus(root(5).times(7)).times(a3).dividedBy(4);
            case ICOSAHEDRON -> integer(3).plus(root(5)).times(5).times(a3).dividedBy(12);
        };
    }

    /**
     * The {@link #surfaceArea()}, exactly, like {@link #exactVolume()}. That of the dodecahedron needs the square root
     * of {@code 25 + 10√5}, which is not in {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if a square root is not in the field
     * @since 1.1
     */
    public E exactSurfaceArea() {
        E a2 = size.sqr();
        return switch (type) {
            case TETRAHEDRON -> root(3).times(a2);
            case CUBE -> a2.times(6);
            case OCTAHEDRON -> root(3).times(2).times(a2);
            case DODECAHEDRON -> ExactSquareRootElement.exactSqrt(integer(25).plus(root(5).times(10))).times(3).times(a2);
            case ICOSAHEDRON -> root(3).times(5).times(a2);
        };
    }

    /**
     * The {@link #inradius()}, exactly, like {@link #exactVolume()}. That of the dodecahedron needs the square root of
     * {@code √5 φ⁵ / 20}, which is not in {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if a square root is not in the field
     * @since 1.1
     */
    public E exactInradius() {
        return switch (type) {
            case TETRAHEDRON -> size.dividedBy(root(24));
            case CUBE -> size.dividedBy(2);
            case OCTAHEDRON -> root(6).times(size).dividedBy(6);
            case DODECAHEDRON -> ExactSquareRootElement.exactSqrt(root(5).times(phi().pow(5)).dividedBy(20)).times(size);
            case ICOSAHEDRON -> phi().sqr().times(size).dividedBy(root(3).times(2));
        };
    }

    /**
     * The {@link #circumradius()}, exactly, like {@link #exactVolume()}. That of the icosahedron needs the square root
     * of {@code φ² + 1}, which is not in {@link org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers}.
     *
     * @throws org.meeuw.math.exceptions.IllegalSqrtException if a square root is not in the field
     * @since 1.1
     */
    public E exactCircumradius() {
        return switch (type) {
            case TETRAHEDRON -> root(6).times(size).dividedBy(4);
            case CUBE -> root(3).times(size).dividedBy(2);
            case OCTAHEDRON -> root(2).times(size).dividedBy(2);
            case DODECAHEDRON -> root(3).times(integer(1).plus(root(5))).times(size).dividedBy(4);
            case ICOSAHEDRON -> ExactSquareRootElement.exactSqrt(phi().sqr().plus(integer(1))).times(size).dividedBy(2);
        };
    }

    private E integer(long n) {
        return field.one().times(n);
    }

    private E root(long n) {
        return ExactSquareRootElement.exactSqrt(integer(n));
    }

    /**
     * The golden ratio, {@code (1 + √5)/2}.
     */
    private E phi() {
        return integer(1).plus(root(5)).dividedBy(2);
    }

    @Override
    public C volume() {
        return inradius().times(surfaceArea()).dividedBy(3);
    }

    @Override
    public C surfaceArea() {
        return size().complete().dividedBy(2).sqr().times((long) numberOfFaces() * type.p())
            .dividedBy(field.pi().dividedBy(type.p()).tan());
    }

    @Override
    public PlatonicSolid<C, C> complete() {
        return new PlatonicSolid<>(type, size.complete());
    }

    @Override
    public boolean eq(Solid<E, C> other) {
        return other instanceof PlatonicSolid<E, C> solid && type == solid.type && size.eq(solid.size);
    }

    @Override
    public PlatonicSolid<E, C> times(E multiplier) {
        return new PlatonicSolid<>(type, size.times(multiplier));
    }

    @Override
    public PlatonicSolid<E, C> dividedBy(@NotZero long divisor) {
        return new PlatonicSolid<>(type, size.dividedBy(divisor));
    }

    @Override
    public PlatonicSolid<E, C> times(long multiplier) {
        return new PlatonicSolid<>(type, size.times(multiplier));
    }

    @Override
    public PlatonicSolid<E, C> times(double multiplier) {
        return new PlatonicSolid<>(type, size.times(multiplier));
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

    @Override
    public String parametersString() {
        return type.name();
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
        return 31 * type.ordinal() + size.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return UncertainUtils.strictlyEqual(this, o, PlatonicSolid::type, PlatonicSolid::size);
    }
}

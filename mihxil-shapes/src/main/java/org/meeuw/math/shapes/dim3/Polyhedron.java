package org.meeuw.math.shapes.dim3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.Info;

/**
 * A solid bounded by flat faces. Like a {@link org.meeuw.math.shapes.dim2.Polygon}, it is usually centered at the origin,
 * and its {@link #vertices()} and {@link #edges()} are given relative to that (a {@link ConvexPolyhedron} is where its
 * points are). Use a {@link LocatedSolid} to place it elsewhere.
 */
public interface Polyhedron<
    F extends ScalarFieldElement<F, C>,
    C extends CompleteScalarFieldElement<C>> extends Solid<F, C> {

    /**
     * Returns the number of vertices of this polyhedron.
     * @since 1.1 (was {@code vertices()})
     */
    int numberOfVertices();

    /**
     * Returns the number of edges of this polyhedron.
     * @since 1.1 (was {@code edges()})
     */
    int numberOfEdges();

    /**
     * Returns the number of faces of this polyhedron.
     * @since 1.1 (was {@code faces()})
     */
    int numberOfFaces();

    default int eulerCharacteristic() {
        return numberOfVertices() - numberOfEdges() + numberOfFaces();
    }

    /**
     * The coordinates of the vertices, relative to the origin of the polyhedron.
     * @since 1.1
     */
    Stream<FieldVector3<C, C>> vertices();

    /**
     * The edges, between {@link #vertices()}.
     * @since 1.1
     */
    Stream<Edge<C, C>> edges();

    /**
     * The faces. The default implementation finds them from the {@link #vertices()} and {@link #edges()}, assuming the
     * polyhedron is convex (all polyhedra in this package are): every plane through two adjacent edges that has all
     * other vertices on one side contains a face. Which side a vertex is on is decided in doubles, with a relative
     * tolerance of 1e-9.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Convex_hull">Wikipedia: Convex hull</a>
     * @since 1.1
     */
    default Stream<Face<C, C>> faces() {
        List<FieldVector3<C, C>> vertices = vertices().toList();
        return Polyhedra.faces(vertices, Polyhedra.pathsOfTwoEdges(vertices, edges().toList())).stream();
    }

    /**
     * The volume. The default implementation calculates it from the {@link #faces()}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polyhedron#Volume">Wikipedia: Polyhedron, Volume</a>
     * @since 1.1
     */
    @Override
    default C volume() {
        return Polyhedra.volume(faces().toList());
    }

    /**
     * The surface area. The default implementation adds the areas of the {@link #faces()}.
     *
     * @since 1.1
     */
    @Override
    default C surfaceArea() {
        return Polyhedra.surfaceArea(faces().toList());
    }

    /**
     * The default implementation is the smallest sphere around its vertices, see {@link Sphere#around(Stream)}. For
     * the ones of which all vertices lie on one sphere around the center, like the Platonic and Archimedean solids,
     * prisms, antiprisms and cuboids, that is that sphere.
     */
    @Override
    default LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return Sphere.around(vertices());
    }

    /**
     * {@inheritDoc}
     * <p>
     * From the {@link #faces()}: the average of the centroids of the tetrahedra between the origin and (a fan of
     * triangles of) each face, each weighed by its signed volume, as for the {@link #volume()}. The centroid of a
     * tetrahedron is the average of its vertices.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Centroid#By_geometric_decomposition">Wikipedia: Centroid, By geometric decomposition</a>
     * @see <a href="https://en.wikipedia.org/wiki/Centroid#Of_a_tetrahedron_and_n-dimensional_simplex">Wikipedia: Centroid, Of a tetrahedron and n-dimensional simplex</a>
     * @since 1.1
     */
    @Override
    default FieldVector3<C, C> centroid() {
        return Polyhedra.centroid(faces().toList());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The vertices on it.
     */
    @Override
    default Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        return Touching.onSphere(circumscribedSphere(), vertices());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Its outermost vertices, turned.
     */
    @Override
    default List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        return Touching.onFaces(orientation.isOne() ? vertices() : vertices().map(orientation::rotate));
    }

    /**
     * The default implementation takes the smallest and largest coordinates of the vertices, turned.
     */
    @Override
    default LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        List<FieldVector3<C, C>> vertices = orientation.isOne() ? vertices().toList() : vertices().map(orientation::rotate).toList();
        Comparator<C> order = Comparator.comparingDouble(C::doubleValue);
        List<Function<FieldVector3<C, C>, C>> axes = List.of(FieldVector3::getX, FieldVector3::getY, FieldVector3::getZ);
        List<C> sizes = new ArrayList<>();
        List<C> centers = new ArrayList<>();
        for (var axis : axes) {
            C min = vertices.stream().map(axis).min(order).orElseThrow();
            C max = vertices.stream().map(axis).max(order).orElseThrow();
            sizes.add(max.minus(min));
            centers.add(min.plus(max).dividedBy(2));
        }
        return new LocatedSolid<>(
            new RectangularCuboid<>(sizes.get(0), sizes.get(1), sizes.get(2)),
            FieldVector3.of(centers.get(0), centers.get(1), centers.get(2)));
    }

    @Override
    default Stream<Info> info() {
        return Stream.concat(
            Solid.super.info(),
            Stream.of(
                new Info(Info.Key.VERTICES, this::numberOfVertices),
                new Info(Info.Key.EDGES, this::numberOfEdges),
                new Info(Info.Key.FACES, this::numberOfFaces)
            )
        );
    }


    @Override
    boolean eq(Solid<F, C> other);

    @Override
    String toString();
}

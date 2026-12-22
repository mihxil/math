package org.meeuw.math.shapes.dim3;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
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

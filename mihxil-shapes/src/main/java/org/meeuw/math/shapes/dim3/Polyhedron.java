package org.meeuw.math.shapes.dim3;

import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Info;

/**
 * A solid bounded by flat faces. Like a {@link org.meeuw.math.shapes.dim2.Polygon}, it is centered at the origin, and its
 * {@link #vertices()} and {@link #edges()} are given relative to that. Use a {@link LocatedSolid} to place it elsewhere.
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
     * The coordinates of the vertices, with the polyhedron centered at the origin.
     * @since 1.1
     */
    Stream<FieldVector3<C, C>> vertices();

    /**
     * The edges, between {@link #vertices()}.
     * @since 1.1
     */
    Stream<Edge<C, C>> edges();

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

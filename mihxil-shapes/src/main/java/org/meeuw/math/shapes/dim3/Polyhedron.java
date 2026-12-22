package org.meeuw.math.shapes.dim3;

import java.util.*;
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

    /**
     * The faces. The default implementation finds them from the {@link #vertices()}, assuming the polyhedron is
     * convex (all polyhedra in this package are): every plane through three vertices that has all other vertices on
     * one side contains a face. Which side a vertex is on is decided in doubles, with a relative tolerance of 1e-9.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Convex_hull">Wikipedia: Convex hull</a>
     * @since 1.1
     */
    default Stream<Face<C, C>> faces() {
        List<FieldVector3<C, C>> vertices = vertices().toList();
        int n = vertices.size();
        double size = vertices.stream().mapToDouble(v -> v.abs().doubleValue()).max().orElse(1);
        double tolerance = 1e-9 * size * size * size;
        List<Face<C, C>> faces = new ArrayList<>();
        Set<Set<Integer>> found = new HashSet<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                for (int k = j + 1; k < n; k++) {
                    FieldVector3<C, C> origin = vertices.get(i);
                    FieldVector3<C, C> normal = vertices.get(j).minus(origin).cross(vertices.get(k).minus(origin));
                    double[] sides = new double[n];
                    boolean anyAbove = false;
                    boolean anyBelow = false;
                    for (int m = 0; m < n; m++) {
                        sides[m] = normal.dot(vertices.get(m).minus(origin)).doubleValue();
                        anyAbove |= sides[m] > tolerance;
                        anyBelow |= sides[m] < -tolerance;
                    }
                    if (anyAbove && anyBelow || !anyAbove && !anyBelow) {
                        // not a face, or three vertices on one line
                        continue;
                    }
                    Set<Integer> onPlane = new TreeSet<>();
                    for (int m = 0; m < n; m++) {
                        if (Math.abs(sides[m]) <= tolerance) {
                            onPlane.add(m);
                        }
                    }
                    if (found.add(onPlane)) {
                        FieldVector3<C, C> outward = anyAbove ? normal.negation() : normal;
                        faces.add(new Face<>(aroundFace(onPlane.stream().map(vertices::get).toList(), outward), outward));
                    }
                }
            }
        }
        return faces.stream();
    }

    /**
     * Orders the vertices of a face counterclockwise, as seen from the tip of its normal.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> aroundFace(List<FieldVector3<C, C>> vertices, FieldVector3<C, C> normal) {
        double[] center = new double[3];
        for (FieldVector3<C, C> v : vertices) {
            for (int i = 0; i < 3; i++) {
                center[i] += v.get(i).doubleValue() / vertices.size();
            }
        }
        double[] n = {normal.getX().doubleValue(), normal.getY().doubleValue(), normal.getZ().doubleValue()};
        double[] u = minus(vertices.get(0), center);
        double[] w = {n[1] * u[2] - n[2] * u[1], n[2] * u[0] - n[0] * u[2], n[0] * u[1] - n[1] * u[0]};
        List<FieldVector3<C, C>> result = new ArrayList<>(vertices);
        result.sort(Comparator.comparingDouble(v -> {
            double[] d = minus(v, center);
            return Math.atan2(d[0] * w[0] + d[1] * w[1] + d[2] * w[2], d[0] * u[0] + d[1] * u[1] + d[2] * u[2]);
        }));
        return result;
    }

    private static double[] minus(FieldVector3<?, ?> v, double[] center) {
        return new double[] {
            v.getX().doubleValue() - center[0],
            v.getY().doubleValue() - center[1],
            v.getZ().doubleValue() - center[2]
        };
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

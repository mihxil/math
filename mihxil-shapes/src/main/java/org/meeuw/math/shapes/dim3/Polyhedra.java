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

import java.util.*;
import java.util.function.IntPredicate;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;

/**
 * Calculations shared by the {@link Polyhedron}s. Deciding what lies on which side of a plane, and what is an edge, is
 * done in doubles, with a relative tolerance; the results are in the exact (or uncertain) coordinates.
 *
 * @since 1.1
 */
final class Polyhedra {

    private static final double TOLERANCE = 1e-9;

    private Polyhedra() {
    }

    /**
     * The faces of the convex hull of the points.
     *
     * @param points  the points
     * @param triples the triples of indices of points to try as the plane of a face. Every face must contain at least one.
     * @see <a href="https://en.wikipedia.org/wiki/Convex_hull">Wikipedia: Convex hull</a>
     */
    static <C extends CompleteScalarFieldElement<C>> List<Face<C, C>> faces(List<FieldVector3<C, C>> points, Iterable<int[]> triples) {
        double[][] p = points.stream().map(Polyhedra::doubles).toArray(double[][]::new);
        double size = size(p);
        List<Face<C, C>> faces = new ArrayList<>();
        Set<Set<Integer>> found = new HashSet<>();
        for (int[] triple : triples) {
            double[] origin = p[triple[0]];
            double[] normal = cross(minus(p[triple[1]], origin), minus(p[triple[2]], origin));
            double length = Math.sqrt(dot(normal, normal));
            if (length <= TOLERANCE * size * size) {
                // on one line
                continue;
            }
            double tolerance = TOLERANCE * size * length;
            boolean anyAbove = false;
            boolean anyBelow = false;
            Set<Integer> onPlane = new TreeSet<>();
            for (int m = 0; m < p.length; m++) {
                double side = dot(normal, minus(p[m], origin));
                if (side > tolerance) {
                    anyAbove = true;
                } else if (side < -tolerance) {
                    anyBelow = true;
                } else {
                    onPlane.add(m);
                }
            }
            if (anyAbove && anyBelow || !found.add(onPlane)) {
                continue;
            }
            if (anyAbove) {
                normal = new double[]{-normal[0], -normal[1], -normal[2]};
            }
            List<Integer> outline = outline(p, onPlane, normal, size);
            FieldVector3<C, C> a = points.get(outline.get(0));
            FieldVector3<C, C> exactNormal = points.get(outline.get(1)).minus(a).cross(points.get(outline.get(2)).minus(a));
            faces.add(new Face<>(outline.stream().map(points::get).toList(), exactNormal));
        }
        return faces;
    }

    /**
     * All triples of indices up to {@code n}.
     */
    static Iterable<int[]> allTriples(int n) {
        List<int[]> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                for (int k = j + 1; k < n; k++) {
                    result.add(new int[]{i, j, k});
                }
            }
        }
        return result;
    }

    /**
     * The triples of vertices joined by two edges. Every face contains such a triple, and there are far fewer of
     * them than of all triples.
     */
    static <C extends CompleteScalarFieldElement<C>> Iterable<int[]> pathsOfTwoEdges(List<FieldVector3<C, C>> vertices, List<Edge<C, C>> edges) {
        double[][] p = vertices.stream().map(Polyhedra::doubles).toArray(double[][]::new);
        double size = size(p);
        List<List<Integer>> neighbours = new ArrayList<>();
        vertices.forEach(v -> neighbours.add(new ArrayList<>()));
        for (Edge<C, C> edge : edges) {
            int from = indexOf(p, doubles(edge.from()), size);
            int to = indexOf(p, doubles(edge.to()), size);
            neighbours.get(from).add(to);
            neighbours.get(to).add(from);
        }
        List<int[]> result = new ArrayList<>();
        for (int j = 0; j < neighbours.size(); j++) {
            List<Integer> n = neighbours.get(j);
            for (int a = 0; a < n.size(); a++) {
                for (int b = a + 1; b < n.size(); b++) {
                    result.add(new int[]{n.get(a), j, n.get(b)});
                }
            }
        }
        return result;
    }

    /**
     * The edges of the faces: the pairs of consecutive vertices.
     */
    static <C extends CompleteScalarFieldElement<C>> List<Edge<C, C>> edges(List<Face<C, C>> faces) {
        Map<FieldVector3<C, C>, Integer> index = new IdentityHashMap<>();
        Set<List<Integer>> found = new HashSet<>();
        List<Edge<C, C>> edges = new ArrayList<>();
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> v = face.vertices();
            for (int i = 0; i < v.size(); i++) {
                FieldVector3<C, C> from = v.get(i);
                FieldVector3<C, C> to = v.get((i + 1) % v.size());
                int a = index.computeIfAbsent(from, x -> index.size());
                int b = index.computeIfAbsent(to, x -> index.size());
                if (found.add(List.of(Math.min(a, b), Math.max(a, b)))) {
                    edges.add(new Edge<>(from, to));
                }
            }
        }
        return edges;
    }

    /**
     * The edges between the vertices that are closest to each other. For polyhedra of which all edges have the same
     * length, these are all edges.
     */
    static <C extends CompleteScalarFieldElement<C>> List<Edge<C, C>> shortestEdges(List<FieldVector3<C, C>> vertices) {
        double[][] p = vertices.stream().map(Polyhedra::doubles).toArray(double[][]::new);
        double shortest = shortestDistance(p);
        List<Edge<C, C>> edges = new ArrayList<>();
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                if (Math.abs(distance(p[i], p[j]) - shortest) <= TOLERANCE * shortest) {
                    edges.add(new Edge<>(vertices.get(i), vertices.get(j)));
                }
            }
        }
        return edges;
    }

    /**
     * The (exact) distance between the two vertices that are closest to each other.
     */
    static <C extends CompleteScalarFieldElement<C>> C shortestDistance(List<FieldVector3<C, C>> vertices) {
        double[][] p = vertices.stream().map(Polyhedra::doubles).toArray(double[][]::new);
        int bestI = 0;
        int bestJ = 1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                double d = distance(p[i], p[j]);
                if (d < best) {
                    best = d;
                    bestI = i;
                    bestJ = j;
                }
            }
        }
        return vertices.get(bestJ).minus(vertices.get(bestI)).abs();
    }

    /**
     * The volume enclosed by the faces, as the sum of the signed volumes of the tetrahedra between the origin and (a fan
     * of triangles of) each face.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polyhedron#Volume">Wikipedia: Polyhedron, Volume</a>
     */
    static <C extends CompleteScalarFieldElement<C>> C volume(List<Face<C, C>> faces) {
        C sum = null;
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> v = face.vertices();
            for (int i = 1; i + 1 < v.size(); i++) {
                C term = v.get(0).dot(v.get(i).cross(v.get(i + 1)));
                sum = sum == null ? term : sum.plus(term);
            }
        }
        return sum.dividedBy(6);
    }

    /**
     * The centroid of what the faces enclose: that of the tetrahedra of {@link #volume(List)}, each the average of the
     * origin and the 3 vertices of the triangle, weighed by its signed volume.
     */
    static <C extends CompleteScalarFieldElement<C>> FieldVector3<C, C> centroid(List<Face<C, C>> faces) {
        C volumes = null;
        FieldVector3<C, C> sum = null;
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> v = face.vertices();
            for (int i = 1; i + 1 < v.size(); i++) {
                C volume = v.get(0).dot(v.get(i).cross(v.get(i + 1)));
                FieldVector3<C, C> moment = v.get(0).plus(v.get(i)).plus(v.get(i + 1)).times(volume);
                volumes = volumes == null ? volume : volumes.plus(volume);
                sum = sum == null ? moment : sum.plus(moment);
            }
        }
        // the origin adds nothing to the sum of the 4 vertices
        return sum.dividedBy(volumes.times(4));
    }

    /**
     * The total area of the faces. The area of a polygon is half the length of the sum of the cross products of its
     * consecutive vertices.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polygon#Area">Wikipedia: Polygon, Area</a>
     */
    static <C extends CompleteScalarFieldElement<C>> C surfaceArea(List<Face<C, C>> faces) {
        C sum = null;
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> v = face.vertices();
            FieldVector3<C, C> vectorArea = v.get(v.size() - 1).cross(v.get(0));
            for (int i = 0; i + 1 < v.size(); i++) {
                vectorArea = vectorArea.plus(v.get(i).cross(v.get(i + 1)));
            }
            C area = vectorArea.abs();
            sum = sum == null ? area : sum.plus(area);
        }
        return sum.dividedBy(2);
    }

    /**
     * The vertices of a regular polygon parallel to the x-z plane (so horizontal: y points down).
     *
     * @param circumradius the distance of the vertices to the center
     * @param y            the height of the polygon
     * @param angle        the angle of the first vertex, in units of half the angle between vertices
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> regularPolygon(int n, C circumradius, C y, int angle) {
        C pi = circumradius.getStructure().pi();
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            C theta = pi.times(2L * i + angle).dividedBy(n);
            result.add(FieldVector3.of(circumradius.times(theta.cos()), y, circumradius.times(theta.sin())));
        }
        return result;
    }

    /**
     * The points with the given coordinates, permuted and with signs as given. A zero coordinate gets only one sign.
     *
     * @param permutations which permutations: even ones (cyclic), odd ones, or all
     * @param plusSigns    which numbers of plus signs (of 3, counting only nonzero coordinates) to take
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> permutations(C x, C y, C z, Permutations permutations, IntPredicate plusSigns) {
        List<List<C>> orders = new ArrayList<>();
        if (permutations != Permutations.ODD) {
            orders.add(List.of(x, y, z));
            orders.add(List.of(y, z, x));
            orders.add(List.of(z, x, y));
        }
        if (permutations != Permutations.EVEN) {
            orders.add(List.of(x, z, y));
            orders.add(List.of(y, x, z));
            orders.add(List.of(z, y, x));
        }
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (List<C> o : orders) {
            for (int signs = 0; signs < 8; signs++) {
                List<C> coordinates = new ArrayList<>();
                int plus = 0;
                boolean skip = false;
                for (int i = 0; i < 3; i++) {
                    boolean negative = (signs & (1 << i)) != 0;
                    C c = o.get(i);
                    if (c.isZero()) {
                        skip |= negative;
                        coordinates.add(c);
                    } else {
                        plus += negative ? 0 : 1;
                        coordinates.add(negative ? c.negation() : c);
                    }
                }
                if (!skip && plusSigns.test(plus)) {
                    result.add(FieldVector3.of(coordinates.get(0), coordinates.get(1), coordinates.get(2)));
                }
            }
        }
        return distinct(result);
    }

    enum Permutations {
        EVEN, ODD, ALL
    }

    /**
     * The points without (numerical) duplicates.
     */
    static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> distinct(List<FieldVector3<C, C>> points) {
        List<FieldVector3<C, C>> result = new ArrayList<>();
        List<double[]> seen = new ArrayList<>();
        double size = size(points.stream().map(Polyhedra::doubles).toArray(double[][]::new));
        for (FieldVector3<C, C> point : points) {
            double[] d = doubles(point);
            if (seen.stream().noneMatch(s -> distance(s, d) <= TOLERANCE * size)) {
                seen.add(d);
                result.add(point);
            }
        }
        return result;
    }

    /**
     * Orders the points of a face counterclockwise, as seen from the tip of its normal, leaving out those that are not
     * corners: on an edge, or inside the face.
     */
    private static List<Integer> outline(double[][] p, Set<Integer> onPlane, double[] normal, double size) {
        double[] center = new double[3];
        for (int i : onPlane) {
            for (int c = 0; c < 3; c++) {
                center[c] += p[i][c] / onPlane.size();
            }
        }
        int farthest = onPlane.stream().max(Comparator.comparingDouble(i -> distance(p[i], center))).orElseThrow();
        double[] u = minus(p[farthest], center);
        double[] w = cross(normal, u);
        List<Integer> result = new ArrayList<>(onPlane);
        result.sort(Comparator
            .comparingDouble((Integer i) -> {
                double[] d = minus(p[i], center);
                return Math.atan2(dot(d, w), dot(d, u));
            })
            .thenComparing(i -> -distance(p[i], center)));
        double length = Math.sqrt(dot(normal, normal));
        boolean removed = true;
        while (removed && result.size() > 3) {
            removed = false;
            for (int i = 0; i < result.size(); i++) {
                double[] a = p[result.get((i + result.size() - 1) % result.size())];
                double[] b = p[result.get(i)];
                double[] c = p[result.get((i + 1) % result.size())];
                if (dot(cross(minus(b, a), minus(c, b)), normal) <= TOLERANCE * size * size * length) {
                    result.remove(i);
                    removed = true;
                    break;
                }
            }
        }
        return result;
    }

    private static int indexOf(double[][] p, double[] v, double size) {
        for (int i = 0; i < p.length; i++) {
            if (distance(p[i], v) <= TOLERANCE * size) {
                return i;
            }
        }
        throw new IllegalArgumentException("Not a vertex: " + Arrays.toString(v));
    }

    static double[] doubles(FieldVector3<?, ?> v) {
        return new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()};
    }

    private static double size(double[][] p) {
        double size = 0;
        for (double[] v : p) {
            size = Math.max(size, Math.sqrt(dot(v, v)));
        }
        return size == 0 ? 1 : size;
    }

    private static double shortestDistance(double[][] p) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < p.length; i++) {
            for (int j = i + 1; j < p.length; j++) {
                best = Math.min(best, distance(p[i], p[j]));
            }
        }
        return best;
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double distance(double[] a, double[] b) {
        double[] d = minus(a, b);
        return Math.sqrt(dot(d, d));
    }

    /**
     * The smallest sphere around a solid with a circular (or regular polygonal) base with the given radius, and an apex
     * the given height above its center, standing upright like {@link Pyramid} and {@link Cone}: the base at
     * {@code y = height/2}, the apex at {@code y = -height/2}. If the base is wide enough, that is the sphere around
     * the base, which contains the apex. Otherwise it goes through the apex and the base, with its center on the axis
     * at {@code y}: {@code (y + h/2)² = r² + (h/2 - y)²}, so {@code y = r² / 2h} (calculated by us).
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, Sphere<C, C>> sphereAroundApexAndBase(C radius, C height) {
        return sphereAroundTwoCircles(radius, radius.getStructure().zero(), height);
    }

    /**
     * The rectangular cuboid, with its faces parallel to the axes, around the convex hull of two circles on one axis,
     * like {@link #sphereAroundTwoCircles(CompleteScalarFieldElement, CompleteScalarFieldElement, CompleteScalarFieldElement)}:
     * the bottom one with the given radius at {@code y = height/2}, the top one at {@code y = -height/2}, turned by the
     * orientation. Turned, the axis is the unit vector {@code a}, and a circle of radius {@code ρ} reaches
     * {@code ρ √(1 - aᵢ²)} from its center along the axis {@code i} (calculated by us).
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, RectangularCuboid<C, C>> cuboidAroundTwoCircles(C radius, C topRadius, C height, Rotation<C> orientation) {
        if (orientation.isOne()) {
            C diameter = (radius.compareTo(topRadius) >= 0 ? radius : topRadius).times(2);
            return LocatedSolid.atOrigin(new RectangularCuboid<>(diameter, height, diameter));
        }
        C zero = radius.getStructure().zero();
        C one = radius.getStructure().one();
        FieldVector3<C, C> axis = orientation.rotate(FieldVector3.of(zero, one, zero));
        C halfHeight = height.dividedBy(2);
        List<C> sizes = new ArrayList<>();
        List<C> centers = new ArrayList<>();
        for (C a : List.of(axis.getX(), axis.getY(), axis.getZ())) {
            C square = one.minus(a.sqr());
            C reach = square.doubleValue() <= 0 ? zero : square.sqrt();
            C bottom = halfHeight.times(a);
            C top = bottom.negation();
            C min = min(bottom.minus(radius.times(reach)), top.minus(topRadius.times(reach)));
            C max = max(bottom.plus(radius.times(reach)), top.plus(topRadius.times(reach)));
            sizes.add(max.minus(min));
            centers.add(min.plus(max).dividedBy(2));
        }
        return new LocatedSolid<>(
            new RectangularCuboid<>(sizes.get(0), sizes.get(1), sizes.get(2)),
            FieldVector3.of(centers.get(0), centers.get(1), centers.get(2)));
    }

    private static <C extends CompleteScalarFieldElement<C>> C min(C a, C b) {
        return a.doubleValue() <= b.doubleValue() ? a : b;
    }

    private static <C extends CompleteScalarFieldElement<C>> C max(C a, C b) {
        return a.doubleValue() >= b.doubleValue() ? a : b;
    }

    /**
     * The smallest sphere around two horizontal circles (or regular polygons) on one axis, standing upright like
     * {@link Frustum} and {@link ConicalFrustum}: the bottom one with the given radius at {@code y = height/2}, the top
     * one at {@code y = -height/2}. Its center is on the axis at the {@code y} that is as far from both: {@code r₁² +
     * (h/2 - y)² = r₂² + (h/2 + y)²}, so {@code y = (r₁² - r₂²) / 2h}. If that is beyond one of the circles, the sphere
     * around that circle contains the other (calculated by us). With a top radius of 0 the top is an apex.
     */
    static <C extends CompleteScalarFieldElement<C>> LocatedSolid<C, C, Sphere<C, C>> sphereAroundTwoCircles(C radius, C topRadius, C height) {
        C zero = radius.getStructure().zero();
        C halfHeight = height.dividedBy(2);
        C difference = radius.sqr().minus(topRadius.sqr());
        if (difference.doubleValue() >= height.sqr().doubleValue()) {
            return new LocatedSolid<>(new Sphere<>(radius), FieldVector3.of(zero, halfHeight, zero));
        }
        if (-difference.doubleValue() >= height.sqr().doubleValue()) {
            return new LocatedSolid<>(new Sphere<>(topRadius), FieldVector3.of(zero, halfHeight.negation(), zero));
        }
        C y = difference.dividedBy(height.times(2));
        return new LocatedSolid<>(new Sphere<>(radius.sqr().plus(halfHeight.minus(y).sqr()).sqrt()), FieldVector3.of(zero, y, zero));
    }

    /**
     * The dual of a polyhedron around the origin: a vertex for every face, the reciprocal of its plane in a sphere
     * around the origin. A plane {@code n · x = d} has as reciprocal {@code n / d}. The convex hull of those is scaled
     * so that its shortest edges have the given length.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Dual_polyhedron#Polar_reciprocation">Wikipedia: Polar reciprocation</a>
     */
    static <C extends CompleteScalarFieldElement<C>> ConvexPolyhedron<C, C> dual(Polyhedron<?, C> polyhedron, C shortestEdge) {
        List<FieldVector3<C, C>> points = polyhedron.faces()
            .map(face -> face.normal().dividedBy(face.normal().dot(face.vertices().get(0))))
            .toList();
        ConvexPolyhedron<C, C> hull = new ConvexPolyhedron<>(points);
        C shortest = hull.edges().map(Edge::length).reduce((a, b) -> a.compareTo(b) <= 0 ? a : b).orElseThrow();
        return hull.times(shortestEdge.dividedBy(shortest));
    }
}

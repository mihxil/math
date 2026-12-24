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
package org.meeuw.test.math.shapes.dim3;

import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Checks all kinds of polyhedra the same way.
 */
class PolyhedronTest {

    static Stream<Polyhedron<?, ?>> polyhedra() {
        return Stream.of(
            Stream.<Polyhedron<?, ?>>of(
                RectangularCuboid.of(2, 3, 4),
                Prism.uniform(3, RationalNumber.of(2)),
                new Prism<>(6, RealNumber.of(2.0), RealNumber.of(1.0)),
                new Antiprism<>(3, RealNumber.of(2.0)),
                new Antiprism<>(5, RationalNumber.of(1)),
                new Pyramid<>(4, RationalNumber.of(2), RationalNumber.of(3)),
                new Pyramid<>(7, RealNumber.of(1.0), RealNumber.of(1.0)),
                new Bipyramid<>(3, RealNumber.of(2.0), RealNumber.of(3.0)),
                new Bipyramid<>(5, RationalNumber.of(1), RationalNumber.of(1)),
                new Trapezohedron<>(3, RealNumber.of(2.0)),
                new Trapezohedron<>(5, RealNumber.of(2.0)),
                new Trapezohedron<>(8, RealNumber.of(1.0)),
                new Frustum<>(4, RealNumber.of(2.0), RealNumber.of(1.0), RealNumber.of(1.5)),
                new Frustum<>(6, RationalNumber.of(1), RationalNumber.of(3), RationalNumber.of(1)),
                // a top much smaller than the base, and low: the sphere around the base contains the top
                new Frustum<>(5, RealNumber.of(4.0), RealNumber.of(1.0), RealNumber.of(0.5)),
                cubeWithExtraPoints()
            ),
            Stream.of(PlatonicSolidEnum.values()).map(type -> new PlatonicSolid<>(type, RealNumber.of(2.0))),
            Stream.of(ArchimedeanSolidEnum.values()).map(type -> new ArchimedeanSolid<>(type, RealNumber.of(2.0))),
            Stream.of(CatalanSolidEnum.values()).map(type -> new CatalanSolid<>(type, RealNumber.of(2.0)))
        ).flatMap(s -> s);
    }

    @ParameterizedTest
    @MethodSource("polyhedra")
    void polyhedron(Polyhedron<?, ?> polyhedron) {
        check(polyhedron);
    }

    private <C extends CompleteScalarFieldElement<C>> void check(Polyhedron<?, C> polyhedron) {
        List<FieldVector3<C, C>> vertices = polyhedron.vertices().toList();
        List<Edge<C, C>> edges = polyhedron.edges().toList();
        List<Face<C, C>> faces = polyhedron.faces().toList();

        assertThat(vertices).hasSize(polyhedron.numberOfVertices());
        assertThat(edges).hasSize(polyhedron.numberOfEdges());
        assertThat(faces).hasSize(polyhedron.numberOfFaces());
        assertThat(polyhedron.eulerCharacteristic()).isEqualTo(2);
        for (int i = 0; i < vertices.size(); i++) {
            for (int j = i + 1; j < vertices.size(); j++) {
                assertThat(close(vertices.get(i), vertices.get(j))).as("%s and %s", vertices.get(i), vertices.get(j)).isFalse();
            }
        }
        for (Edge<C, C> edge : edges) {
            assertThat(vertices).anyMatch(v -> close(v, edge.from()));
            assertThat(vertices).anyMatch(v -> close(v, edge.to()));
        }

        double[] center = new double[3];
        vertices.forEach(v -> {
            for (int i = 0; i < 3; i++) {
                center[i] += v.get(i).doubleValue() / vertices.size();
            }
        });
        int corners = 0;
        for (Face<C, C> face : faces) {
            List<FieldVector3<C, C>> v = face.vertices();
            corners += v.size();
            double outwards = 0;
            for (int i = 0; i < 3; i++) {
                outwards += face.normal().get(i).doubleValue() * (v.get(0).get(i).doubleValue() - center[i]);
            }
            assertThat(outwards).isPositive();
            for (int i = 0; i < v.size(); i++) {
                FieldVector3<C, C> a = v.get(i);
                FieldVector3<C, C> b = v.get((i + 1) % v.size());
                FieldVector3<C, C> c = v.get((i + 2) % v.size());
                // flat
                assertThat(face.normal().dot(a.minus(v.get(0))).doubleValue()).isCloseTo(0, within(1e-9));
                // consecutive vertices are joined by an edge
                assertThat(edges).anyMatch(edge -> close(edge.from(), a) && close(edge.to(), b) || close(edge.from(), b) && close(edge.to(), a));
                // counterclockwise seen from outside, and convex
                assertThat(b.minus(a).cross(c.minus(b)).dot(face.normal()).doubleValue()).isPositive();
            }
        }
        // every edge is on two faces
        assertThat(corners).isEqualTo(2 * polyhedron.numberOfEdges());
    }

    /**
     * The archimedean solids: all edges of the same length, all vertices on one sphere around the origin, and the
     * faces around every vertex as the vertex configuration says.
     */
    @ParameterizedTest
    @EnumSource(ArchimedeanSolidEnum.class)
    void archimedean(ArchimedeanSolidEnum type) {
        ArchimedeanSolid<RealNumber, RealNumber> solid = new ArchimedeanSolid<>(type, RealNumber.of(2.0));
        assertThat(solid.edges()).allSatisfy(edge -> assertThat(edge.length().doubleValue()).isCloseTo(2.0, within(1e-9)));
        List<FieldVector3<RealNumber, RealNumber>> vertices = solid.vertices().toList();
        double radius = vertices.get(0).abs().doubleValue();
        assertThat(vertices).allSatisfy(v -> assertThat(v.abs().doubleValue()).isCloseTo(radius, within(1e-9)));

        List<Face<RealNumber, RealNumber>> faces = solid.faces().toList();
        List<Integer> configuration = Stream.of(type.vertexConfiguration().split("\\.")).map(Integer::valueOf).sorted().toList();
        for (FieldVector3<RealNumber, RealNumber> vertex : vertices) {
            List<Integer> around = faces.stream()
                .filter(face -> face.vertices().stream().anyMatch(v -> close(v, vertex)))
                .map(face -> face.vertices().size())
                .sorted()
                .toList();
            assertThat(around).isEqualTo(configuration);
        }
    }

    /**
     * The Catalan solids: the shortest edges as long as asked, the faces as the face configuration says and all of the
     * same area, and all edges touching one sphere around the origin (the midsphere, which they share with their duals).
     */
    @ParameterizedTest
    @EnumSource(CatalanSolidEnum.class)
    void catalan(CatalanSolidEnum type) {
        CatalanSolid<RealNumber, RealNumber> solid = new CatalanSolid<>(type, RealNumber.of(2.0));
        assertThat(solid.edges().mapToDouble(e -> e.length().doubleValue()).min().orElseThrow()).isCloseTo(2.0, within(1e-9));

        int sides = type.faceConfiguration().split("\\.").length;
        List<Face<RealNumber, RealNumber>> faces = solid.faces().toList();
        assertThat(faces).allSatisfy(face -> assertThat(face.vertices()).hasSize(sides));
        double area = area(faces.get(0)).doubleValue();
        assertThat(faces).allSatisfy(face -> assertThat(area(face).doubleValue()).isCloseTo(area, within(1e-9)));

        List<Double> distances = solid.edges().map(edge -> {
            FieldVector3<RealNumber, RealNumber> direction = edge.asVector();
            return edge.from().cross(direction).abs().doubleValue() / direction.abs().doubleValue();
        }).toList();
        assertThat(distances).allSatisfy(d -> assertThat(d).isCloseTo(distances.get(0), within(1e-9)));
    }

    /**
     * The two Catalan solids with rhombi as faces, of which all edges are equally long, and the volume is known.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_dodecahedron">Wikipedia: Rhombic dodecahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_triacontahedron">Wikipedia: Rhombic triacontahedron</a>
     */
    @Test
    void rhombic() {
        CatalanSolid<RealNumber, RealNumber> dodecahedron = new CatalanSolid<>(CatalanSolidEnum.RHOMBIC_DODECAHEDRON, RealNumber.of(2.0));
        assertThat(dodecahedron.edges()).allSatisfy(e -> assertThat(e.length().doubleValue()).isCloseTo(2.0, within(1e-9)));
        assertThat(dodecahedron.volume().doubleValue()).isCloseTo(16 * Math.sqrt(3) / 9 * 8, within(1e-9));

        CatalanSolid<RealNumber, RealNumber> triacontahedron = new CatalanSolid<>(CatalanSolidEnum.RHOMBIC_TRIACONTAHEDRON, RealNumber.of(2.0));
        assertThat(triacontahedron.edges()).allSatisfy(e -> assertThat(e.length().doubleValue()).isCloseTo(2.0, within(1e-9)));
        assertThat(triacontahedron.volume().doubleValue()).isCloseTo(4 * Math.sqrt(5 + 2 * Math.sqrt(5)) * 8, within(1e-9));
    }

    /**
     * A bipyramid on a square with a height of {@code edge √2} is the octahedron, and a trapezohedron with 3 sides is
     * the cube. The volume of a frustum is that of the convex hull of its vertices, and with equal polygons it is a
     * prism.
     */
    @Test
    void bipyramidTrapezohedronAndFrustum() {
        RealNumber two = RealNumber.of(2.0);
        Bipyramid<RealNumber, RealNumber> bipyramid = new Bipyramid<>(4, two, RealNumber.of(2 * Math.sqrt(2)));
        assertThat(bipyramid.edges()).allSatisfy(e -> assertThat(e.length().doubleValue()).isCloseTo(2.0, within(1e-9)));
        assertThat(bipyramid.volume().doubleValue())
            .isCloseTo(new PlatonicSolid<>(PlatonicSolidEnum.OCTAHEDRON, two).volume().doubleValue(), within(1e-9));

        Trapezohedron<RealNumber, RealNumber> cube = new Trapezohedron<>(3, two);
        assertThat(cube.edges()).allSatisfy(e -> assertThat(e.length().doubleValue()).isCloseTo(2.0, within(1e-9)));
        assertThat(cube.volume().doubleValue()).isCloseTo(8, within(1e-9));
        Trapezohedron<RealNumber, RealNumber> d10 = new Trapezohedron<>(5, two);
        assertThat(d10.faces()).allSatisfy(face -> assertThat(face.vertices()).hasSize(4));
        assertThat(d10.edges().mapToDouble(e -> e.length().doubleValue()).min().orElseThrow()).isCloseTo(2.0, within(1e-9));

        Frustum<RealNumber, RealNumber> frustum = new Frustum<>(5, two, RealNumber.of(1.0), RealNumber.of(1.5));
        assertThat(frustum.volume().doubleValue())
            .isCloseTo(new ConvexPolyhedron<>(frustum.vertices().toList()).volume().doubleValue(), within(1e-9));
        assertThat(new Frustum<>(6, two, two, RealNumber.of(3.0)).volume().doubleValue())
            .isCloseTo(new Prism<>(6, two, RealNumber.of(3.0)).volume().doubleValue(), within(1e-9));
        assertThat(frustum.toString()).isEqualTo("Frustum{5-gon, edge: 2, top edge: 1, height: 1.5}");
        assertThat(frustum.times(2).dividedBy(2)).isEqualTo(frustum);
    }

    /**
     * The volume and surface area calculated from the faces agree with the formulas, and with the Platonic solids.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cuboctahedron#Mensuration_and_other_metric_properties">Cuboctahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_octahedron#As_an_Archimedean_solid">Truncated octahedron</a>
     */
    /**
     * The circumscribed sphere contains all vertices, and touches at least one; the circumscribed cuboid too, touching
     * every face of it.
     */
    @ParameterizedTest
    @MethodSource("polyhedra")
    void circumscribed(Polyhedron<?, ?> polyhedron) {
        checkCircumscribed(polyhedron);
    }

    private <C extends CompleteScalarFieldElement<C>> void checkCircumscribed(Polyhedron<?, C> polyhedron) {
        LocatedSolid<C, C, Sphere<C, C>> sphere = polyhedron.circumscribedSphere();
        double radius = sphere.shape().radius().doubleValue();
        List<Double> distances = polyhedron.vertices()
            .map(v -> v.minus(sphere.location()).abs().doubleValue())
            .toList();
        assertThat(distances).allSatisfy(d -> assertThat(d).isLessThanOrEqualTo(radius + 1e-9));
        assertThat(Collections.max(distances)).isCloseTo(radius, within(1e-9));

        LocatedSolid<C, C, RectangularCuboid<C, C>> cuboid = polyhedron.circumscribedCuboid();
        double[] center = {cuboid.location().getX().doubleValue(), cuboid.location().getY().doubleValue(), cuboid.location().getZ().doubleValue()};
        double[] half = {cuboid.shape().width().doubleValue() / 2, cuboid.shape().height().doubleValue() / 2, cuboid.shape().depth().doubleValue() / 2};
        List<double[]> vertices = polyhedron.vertices()
            .map(v -> new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()})
            .toList();
        for (int axis = 0; axis < 3; axis++) {
            int a = axis;
            assertThat(vertices.stream().mapToDouble(v -> v[a]).min().orElseThrow()).isCloseTo(center[a] - half[a], within(1e-9));
            assertThat(vertices.stream().mapToDouble(v -> v[a]).max().orElseThrow()).isCloseTo(center[a] + half[a], within(1e-9));
        }
    }

    @Test
    void circumscribedSpheres() {
        // all vertices on it
        PlatonicSolid<RealNumber, RealNumber> cube = new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RealNumber.of(2.0));
        assertThat(cube.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(Math.sqrt(3), within(1e-9));
        assertThat(cube.circumscribedSphere().location().isZero()).isTrue();

        // a high pyramid: through the apex and the base, centered below the middle (y points down)
        Pyramid<RationalNumber, BigDecimalElement> high = new Pyramid<>(4, RationalNumber.of(2), RationalNumber.of(4));
        double r2 = 2; // the vertices of the base are √2 from its center
        assertThat(high.circumscribedSphere().location().getY().doubleValue()).isCloseTo(r2 / 8, within(1e-9));
        assertThat(high.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(r2 / 8 + 2, within(1e-9));

        // a flat one: around the base
        Pyramid<RationalNumber, BigDecimalElement> flat = new Pyramid<>(4, RationalNumber.of(4), RationalNumber.of(1));
        assertThat(flat.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(Math.sqrt(8), within(1e-9));
        assertThat(flat.circumscribedSphere().location().getY().doubleValue()).isCloseTo(0.5, within(1e-9));

        // a corner of a cube: the sphere through all four vertices would be centered at (1, 1, 1), outside it, so the
        // smallest is around the circle through the three that are not the corner, centered at (2/3, 2/3, 2/3)
        ConvexPolyhedron<RationalNumber, BigDecimalElement> hull = ConvexPolyhedron.of(
            p(0, 0, 0), p(2, 0, 0), p(0, 2, 0), p(0, 0, 2));
        assertThat(hull.circumscribedSphere().location().getX().doubleValue()).isCloseTo(2.0 / 3, within(1e-9));
        assertThat(hull.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(Math.sqrt(8.0 / 3), within(1e-9));
    }

    @Test
    void volumesAndAreas() {
        RealNumber two = RealNumber.of(2.0);
        assertSame(Prism.uniform(4, two).volume(), new PlatonicSolid<>(PlatonicSolidEnum.CUBE, two).volume());
        assertSame(Prism.uniform(4, two).surfaceArea(), new PlatonicSolid<>(PlatonicSolidEnum.CUBE, two).surfaceArea());
        assertSame(new Antiprism<>(3, two).volume(), new PlatonicSolid<>(PlatonicSolidEnum.OCTAHEDRON, two).volume());
        assertSame(new Antiprism<>(3, two).surfaceArea(), new PlatonicSolid<>(PlatonicSolidEnum.OCTAHEDRON, two).surfaceArea());
        Pyramid<RealNumber, RealNumber> tetrahedron = new Pyramid<>(3, two, two.times(RealNumber.of(2.0 / 3).sqrt()));
        assertSame(tetrahedron.volume(), new PlatonicSolid<>(PlatonicSolidEnum.TETRAHEDRON, two).volume());
        assertSame(tetrahedron.surfaceArea(), new PlatonicSolid<>(PlatonicSolidEnum.TETRAHEDRON, two).surfaceArea());

        for (Polyhedron<RealNumber, RealNumber> p : List.<Polyhedron<RealNumber, RealNumber>>of(
            new Prism<>(5, two, RealNumber.of(3.0)), new Pyramid<>(6, two, RealNumber.of(3.0)))) {
            List<Face<RealNumber, RealNumber>> faces = p.faces().toList();
            Polyhedron<RealNumber, RealNumber> fromFaces = new ConvexPolyhedron<>(p.vertices().toList());
            assertSame(p.volume(), fromFaces.volume());
            assertSame(p.surfaceArea(), fromFaces.surfaceArea());
            assertThat(faces).hasSize(fromFaces.numberOfFaces());
        }

        // a = 2
        assertThat(new ArchimedeanSolid<>(ArchimedeanSolidEnum.CUBOCTAHEDRON, two).volume().doubleValue())
            .isCloseTo(5 * Math.sqrt(2) / 3 * 8, within(1e-9));
        assertThat(new ArchimedeanSolid<>(ArchimedeanSolidEnum.TRUNCATED_OCTAHEDRON, two).volume().doubleValue())
            .isCloseTo(8 * Math.sqrt(2) * 8, within(1e-9));
        assertThat(new ArchimedeanSolid<>(ArchimedeanSolidEnum.TRUNCATED_OCTAHEDRON, two).surfaceArea().doubleValue())
            .isCloseTo((6 + 12 * Math.sqrt(3)) * 4, within(1e-9));
    }

    private static void assertSame(RealNumber a, RealNumber b) {
        assertThat(a.doubleValue()).isCloseTo(b.doubleValue(), within(1e-9));
    }

    @Test
    void antiprismHeight() {
        // with 3 sides, the octahedron: the distance between opposite faces is a √(2/3)
        assertThat(new Antiprism<>(3, RealNumber.of(1.0)).height().doubleValue()).isCloseTo(Math.sqrt(2.0 / 3), within(1e-12));
    }

    /**
     * A cube of edge 2, with points inside it, on its faces and on its edges: they are left out.
     */
    static ConvexPolyhedron<RationalNumber, BigDecimalElement> cubeWithExtraPoints() {
        List<FieldVector3<RationalNumber, BigDecimalElement>> points = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            points.add(p((i & 1) == 0 ? -1 : 1, (i & 2) == 0 ? -1 : 1, (i & 4) == 0 ? -1 : 1));
        }
        points.add(p(0, 0, 0));
        points.add(p(0, 0, 1));
        points.add(p(1, 1, 0));
        points.add(p(1, 1, 1));
        return new ConvexPolyhedron<>(points);
    }

    @Test
    void convexHull() {
        ConvexPolyhedron<RationalNumber, BigDecimalElement> cube = cubeWithExtraPoints();
        assertThat(cube.numberOfVertices()).isEqualTo(8);
        assertThat(cube.numberOfFaces()).isEqualTo(6);
        assertThat(cube.exactVertices()).hasSize(8);
        assertThat(cube.volume().doubleValue()).isCloseTo(8, within(1e-12));
        assertThat(cube.surfaceArea().doubleValue()).isCloseTo(24, within(1e-12));
        assertThat(cube.times(RationalNumber.of(2)).volume().doubleValue()).isCloseTo(64, within(1e-12));
        assertThat(cube.times(2).volume().doubleValue()).isCloseTo(64, within(1e-12));
        assertThat(cube.times(0.5).volume().doubleValue()).isCloseTo(1, within(1e-12));
        assertThat(cube.dividedBy(2).volume().doubleValue()).isCloseTo(1, within(1e-12));
        assertThat(cube.complete().numberOfVertices()).isEqualTo(8);
        assertThat(cube.field()).isEqualTo(RationalNumber.of(1).getStructure());
        assertThat(cube.toString()).startsWith("ConvexPolyhedron{[");

        ConvexPolyhedron<RationalNumber, BigDecimalElement> same = ConvexPolyhedron.of(
            p(1, 1, 1), p(-1, -1, -1), p(1, -1, 1), p(-1, 1, -1), p(1, 1, -1), p(-1, -1, 1), p(1, -1, -1), p(-1, 1, 1));
        assertThat(cube.eq(same)).isTrue();
        assertThat(cube.strictlyEquals(same)).isTrue();
        assertThat(cube).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(cube.eq(cube.times(2))).isFalse();
        assertThat(cube.strictlyEquals(cube.times(2))).isFalse();
        assertThat(cube.eq(RectangularCuboid.of(2, 2, 2))).isFalse();

        // a tetrahedron
        ConvexPolyhedron<RationalNumber, BigDecimalElement> tetrahedron = ConvexPolyhedron.of(p(0, 0, 0), p(1, 0, 0), p(0, 1, 0), p(0, 0, 1));
        assertThat(tetrahedron.numberOfFaces()).isEqualTo(4);
        assertThat(tetrahedron.volume().doubleValue()).isCloseTo(1.0 / 6, within(1e-12));

        assertThatThrownBy(() -> ConvexPolyhedron.of(p(0, 0, 0), p(1, 0, 0), p(0, 1, 0), p(1, 1, 0)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void atLeastATriangle() {
        assertThatThrownBy(() -> new Prism<>(2, RealNumber.of(1.0), RealNumber.of(1.0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Antiprism<>(2, RealNumber.of(1.0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Pyramid<>(2, RealNumber.of(1.0), RealNumber.of(1.0))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shapes() {
        RationalNumber two = RationalNumber.of(2);
        RationalNumber three = RationalNumber.of(3);
        Prism<RationalNumber, BigDecimalElement> prism = new Prism<>(5, two, three);
        assertThat(prism.times(two)).isEqualTo(new Prism<>(5, RationalNumber.of(4), RationalNumber.of(6)));
        assertThat(prism.times(2)).isEqualTo(prism.times(two)).hasSameHashCodeAs(prism.times(two));
        assertThat(prism.times(2).dividedBy(2)).isEqualTo(prism);
        assertThat(prism.times(1.0)).isEqualTo(prism);
        assertThat(prism.eq(new Prism<>(6, two, three))).isFalse();
        assertThat(prism.eq(new Pyramid<>(5, two, three))).isFalse();
        assertThat(prism.strictlyEquals(new Prism<>(5, two, three))).isTrue();
        assertThat(prism.complete().n()).isEqualTo(5);
        assertThat(prism.field()).isEqualTo(two.getStructure());
        assertThat(prism.toString()).isEqualTo("Prism{5-gon, edge: 2, height: 3}");

        Pyramid<RationalNumber, BigDecimalElement> pyramid = new Pyramid<>(5, two, three);
        assertThat(pyramid.times(two)).isEqualTo(new Pyramid<>(5, RationalNumber.of(4), RationalNumber.of(6)));
        assertThat(pyramid.times(2).dividedBy(2)).isEqualTo(pyramid).hasSameHashCodeAs(pyramid);
        assertThat(pyramid.times(1.0)).isEqualTo(pyramid);
        assertThat(pyramid.eq(prism)).isFalse();
        assertThat(pyramid.strictlyEquals(new Pyramid<>(5, two, three))).isTrue();
        assertThat(pyramid.complete().n()).isEqualTo(5);
        assertThat(pyramid.field()).isEqualTo(two.getStructure());
        assertThat(pyramid.toString()).isEqualTo("Pyramid{5-gon, edge: 2, height: 3}");

        Antiprism<RationalNumber, BigDecimalElement> antiprism = new Antiprism<>(5, two);
        assertThat(antiprism.times(two)).isEqualTo(new Antiprism<>(5, RationalNumber.of(4)));
        assertThat(antiprism.times(2).dividedBy(2)).isEqualTo(antiprism).hasSameHashCodeAs(antiprism);
        assertThat(antiprism.times(1.0)).isEqualTo(antiprism);
        assertThat(antiprism.eq(prism)).isFalse();
        assertThat(antiprism.strictlyEquals(new Antiprism<>(5, two))).isTrue();
        assertThat(antiprism.complete().n()).isEqualTo(5);
        assertThat(antiprism.field()).isEqualTo(two.getStructure());
        assertThat(antiprism.toString()).isEqualTo("Antiprism{5-gon, edge: 2}");

        ArchimedeanSolid<RationalNumber, BigDecimalElement> cuboctahedron = new ArchimedeanSolid<>(ArchimedeanSolidEnum.CUBOCTAHEDRON, two);
        assertThat(cuboctahedron.times(two)).isEqualTo(new ArchimedeanSolid<>(ArchimedeanSolidEnum.CUBOCTAHEDRON, RationalNumber.of(4)));
        assertThat(cuboctahedron.times(2).dividedBy(2)).isEqualTo(cuboctahedron).hasSameHashCodeAs(cuboctahedron);
        assertThat(cuboctahedron.times(1.0)).isEqualTo(cuboctahedron);
        assertThat(cuboctahedron.eq(prism)).isFalse();
        assertThat(cuboctahedron.strictlyEquals(new ArchimedeanSolid<>(ArchimedeanSolidEnum.CUBOCTAHEDRON, two))).isTrue();
        assertThat(cuboctahedron.complete().type()).isEqualTo(ArchimedeanSolidEnum.CUBOCTAHEDRON);
        assertThat(cuboctahedron.field()).isEqualTo(two.getStructure());
        assertThat(cuboctahedron.toString()).isEqualTo("CUBOCTAHEDRON, edge size: 2");
        assertThat(cuboctahedron.parametersString()).isEqualTo("CUBOCTAHEDRON");
    }

    static FieldVector3<RationalNumber, BigDecimalElement> p(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    /**
     * Half the length of the sum of the cross products of consecutive vertices.
     */
    static RealNumber area(Face<RealNumber, RealNumber> face) {
        List<FieldVector3<RealNumber, RealNumber>> v = face.vertices();
        FieldVector3<RealNumber, RealNumber> sum = v.get(v.size() - 1).cross(v.get(0));
        for (int i = 0; i + 1 < v.size(); i++) {
            sum = sum.plus(v.get(i).cross(v.get(i + 1)));
        }
        return sum.abs().dividedBy(2);
    }

    static boolean close(FieldVector3<?, ?> a, FieldVector3<?, ?> b) {
        double distance = 0;
        for (int i = 0; i < 3; i++) {
            distance += Math.abs(a.get(i).doubleValue() - b.get(i).doubleValue());
        }
        return distance < 1e-9;
    }
}

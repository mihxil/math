package org.meeuw.test.math.shapes.dim3;

import lombok.extern.java.Log;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.dim3.Edge;
import org.meeuw.math.shapes.dim3.RectangularCuboid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

@Log
public class RectangularCuboidTest {

    final RectangularCuboid<RealNumber, RealNumber> cuboid = new RectangularCuboid<>(
        element(2.0), element(3.0), element(4.0));

    final RectangularCuboid<RealNumber, RealNumber> cube = new RectangularCuboid<>(
        element(3.0), element(3.0), element(3.0));

    @Test
    void volume() {
        assertThatAlgebraically(cuboid.volume()).isEqTo(element(24.0));
    }

    @Test
    void cubeVolume() {
        assertThatAlgebraically(cube.volume()).isEqTo(element(27.0));
    }

    @Test
    void surfaceArea() {
        // 2*(w*h + w*d + h*d) = 2*(6 + 8 + 12) = 52
        assertThatAlgebraically(cuboid.surfaceArea()).isEqTo(element(52.0));
    }

    @Test
    void cubeSurfaceArea() {
        // 6 * s^2 = 6 * 9 = 54
        assertThatAlgebraically(cube.surfaceArea()).isEqTo(element(54.0));
    }

    @Test
    void vertices() {
        assertThat(cuboid.numberOfVertices()).isEqualTo(8);
    }

    @Test
    void edges() {
        assertThat(cuboid.numberOfEdges()).isEqualTo(12);
    }

    @Test
    void faces() {
        assertThat(cuboid.numberOfFaces()).isEqualTo(6);
    }

    @Test
    void eulerCharacteristic() {
        assertThat(cuboid.eulerCharacteristic()).isEqualTo(2);
    }

    @Test
    void tostring() {
        log.info("Cuboid: " + cuboid);
        assertThat(cuboid.toString()).contains("2").contains("3").contains("4");
    }

    @Test
    void widthHeightDepth() {
        assertThatAlgebraically(cuboid.width()).isEqTo(element(2.0));
        assertThatAlgebraically(cuboid.height()).isEqTo(element(3.0));
        assertThatAlgebraically(cuboid.depth()).isEqTo(element(4.0));
    }

    @Test
    void eq() {
        assertThat(cuboid.eq(
            new RectangularCuboid<>(element(2.0), element(3.0), element(4.0)))
        ).isTrue();
    }

    @Test
    void exactVertices() {
        RectangularCuboid<RationalNumber, BigDecimalElement> exact = RectangularCuboid.of(2, 3, 4);

        RationalNumber one = RationalNumber.ONE;
        RationalNumber threeHalves = RationalNumber.of(3, 2);
        RationalNumber two = RationalNumber.of(2);
        assertThat(exact.exactVertices()).containsExactly(
            FieldVector3.of(one.negation(), threeHalves.negation(), two.negation()),
            FieldVector3.of(one, threeHalves.negation(), two.negation()),
            FieldVector3.of(one.negation(), threeHalves, two.negation()),
            FieldVector3.of(one, threeHalves, two.negation()),
            FieldVector3.of(one.negation(), threeHalves.negation(), two),
            FieldVector3.of(one, threeHalves.negation(), two),
            FieldVector3.of(one.negation(), threeHalves, two),
            FieldVector3.of(one, threeHalves, two));
        assertThat(exact.vertices()).hasSize(8);
    }

    @Test
    void exactEdges() {
        RectangularCuboid<RationalNumber, BigDecimalElement> exact = RectangularCuboid.of(2, 3, 4);
        List<Edge<RationalNumber, BigDecimalElement>> edges = exact.exactEdges().toList();

        assertThat(edges).hasSize(12);
        // four along each axis, as long as the cuboid is in that direction
        assertThat(edges.stream().map(e -> e.asVector().toString()))
            .containsOnly("(2,0,0)", "(0,3,0)", "(0,0,4)")
            .filteredOn("(0,3,0)"::equals).hasSize(4);
        assertThat(exact.edges()).hasSize(12);
        assertThat(exact.info().map(Info::key)).contains(Info.Key.VERTICES, Info.Key.EDGES, Info.Key.FACES);
    }
}

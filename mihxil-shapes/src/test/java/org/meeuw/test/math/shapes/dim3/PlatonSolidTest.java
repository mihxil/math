package org.meeuw.test.math.shapes.dim3;

import lombok.extern.java.Log;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber;
import org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers;
import org.meeuw.math.exceptions.IllegalSqrtException;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.dim3.Edge;
import org.meeuw.math.shapes.dim3.PlatonicSolid;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.shapes.dim3.PlatonicSolidEnum.*;

@Log
public class PlatonSolidTest {

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static PlatonicSolid<RealNumber, RealNumber>[] platonics() {
        return new PlatonicSolid[]{
            new PlatonicSolid<>(TETRAHEDRON, RealNumber.of(2.0)),
            new PlatonicSolid<>(CUBE, RealNumber.of(2.0)),
            new PlatonicSolid<>(OCTAHEDRON, RealNumber.of(2.0)),
            new PlatonicSolid<>(DODECAHEDRON, RealNumber.of(2.0)),
            new PlatonicSolid<>(ICOSAHEDRON, RealNumber.of(2.0))
        };
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void dihedralAngle(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        log.info("Dihedral angle of %s: %s".formatted(platonicSolid, Math.toDegrees(platonicSolid.dihedralAngle().doubleValue())));
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void area(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        log.info("Area of %s: %s".formatted(platonicSolid, platonicSolid.surfaceArea()));
        if (platonicSolid.type() == TETRAHEDRON) {
            assertThat(platonicSolid.surfaceArea().doubleValue()).isEqualTo(6.928203230275511);
        }
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void volume(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        log.info("Volume of %s: %s".formatted(platonicSolid, platonicSolid.volume()));
        if (platonicSolid.type() == TETRAHEDRON) {
            assertThat(platonicSolid.volume().doubleValue()).isEqualTo(0.9428090415820645);
        }
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void inradius(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        log.info("Inradius of %s: %s".formatted(platonicSolid, platonicSolid.inradius()));
        if (platonicSolid.type() == TETRAHEDRON) {
            assertThat(platonicSolid.inradius().doubleValue()).isEqualTo(0.40824829046386335);
        }
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void circumradius(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        log.info("circumradiusius of %s: %s".formatted(platonicSolid, platonicSolid.circumradius()));
        if (platonicSolid.type() == TETRAHEDRON) {
            assertThat(platonicSolid.circumradius().doubleValue()).isEqualTo(1.2247448713915894);
        }
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void verticesAndEdges(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        List<FieldVector3<RealNumber, RealNumber>> vertices = platonicSolid.vertices().toList();
        List<Edge<RealNumber, RealNumber>> edges = platonicSolid.edges().toList();

        assertThat(vertices).hasSize(platonicSolid.numberOfVertices()).doesNotHaveDuplicates();
        assertThat(edges).hasSize(platonicSolid.numberOfEdges());
        assertThat(platonicSolid.eulerCharacteristic()).isEqualTo(2);
        for (Edge<RealNumber, RealNumber> edge : edges) {
            assertThat(edge.length().doubleValue()).isCloseTo(platonicSolid.size().doubleValue(), within(1e-12));
        }
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void verticesAreOnTheCircumscribedSphere(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        double circumradius = platonicSolid.circumradius().doubleValue();
        double[] center = new double[3];
        platonicSolid.vertices().forEach(v -> {
            assertThat(v.abs().doubleValue()).isCloseTo(circumradius, within(1e-12));
            center[0] += v.getX().doubleValue();
            center[1] += v.getY().doubleValue();
            center[2] += v.getZ().doubleValue();
        });
        assertThat(center).containsExactly(new double[] {0, 0, 0}, within(1e-12));
    }

    @ParameterizedTest
    @MethodSource("platonics")
    void info(PlatonicSolid<RealNumber, RealNumber> platonicSolid) {
        assertThat(platonicSolid.info().map(Info::key)).contains(Info.Key.VERTICES, Info.Key.EDGES, Info.Key.FACES);
    }

    @Test
    void exact() {
        SquareRootNumbers field = SquareRootNumbers.INSTANCE;
        PlatonicSolid<SquareRootNumber, BigDecimalElement> tetrahedron = new PlatonicSolid<>(TETRAHEDRON, SquareRootNumber.of(1));
        assertThatAlgebraically(tetrahedron.exactVolume()).isEqTo(field.fromString("√2/12"));
        assertThatAlgebraically(tetrahedron.exactSurfaceArea()).isEqTo(field.fromString("√3"));
        assertThatAlgebraically(tetrahedron.exactInradius()).isEqTo(field.fromString("√6/12"));
        assertThatAlgebraically(tetrahedron.exactCircumradius()).isEqTo(field.fromString("√6/4"));

        PlatonicSolid<SquareRootNumber, BigDecimalElement> dodecahedron = new PlatonicSolid<>(DODECAHEDRON, SquareRootNumber.of(2));
        assertThatAlgebraically(dodecahedron.exactVolume()).isEqTo(field.fromString("30 + 14√5"));
        assertThatAlgebraically(dodecahedron.exactCircumradius()).isEqTo(field.fromString("(√3 + √15)/2"));
        assertThatThrownBy(dodecahedron::exactSurfaceArea).isInstanceOf(IllegalSqrtException.class);
        assertThatThrownBy(dodecahedron::exactInradius).isInstanceOf(IllegalSqrtException.class);

        PlatonicSolid<SquareRootNumber, BigDecimalElement> icosahedron = new PlatonicSolid<>(ICOSAHEDRON, SquareRootNumber.sqrt(3));
        assertThatAlgebraically(icosahedron.exactVolume()).isEqTo(field.fromString("(15√3 + 5√15)/4"));
        assertThatAlgebraically(icosahedron.exactInradius()).isEqTo(field.fromString("(3 + √5)/4"));
        assertThatThrownBy(icosahedron::exactCircumradius).isInstanceOf(IllegalSqrtException.class);

        for (PlatonicSolid<SquareRootNumber, BigDecimalElement> solid : List.of(tetrahedron, dodecahedron, icosahedron)) {
            assertThat(solid.exactVolume().doubleValue()).isCloseTo(solid.volume().doubleValue(), within(1e-12));
        }
    }

    @Test
    void rationalCubeIsExact() {
        PlatonicSolid<RationalNumber, BigDecimalElement> cube = new PlatonicSolid<>(CUBE, RationalNumber.of(1, 2));
        assertThatAlgebraically(cube.exactVolume()).isEqTo(RationalNumber.of(1, 8));
        assertThatAlgebraically(cube.exactInradius()).isEqTo(RationalNumber.of(1, 4));
        // √3 / 4 is not rational
        assertThatThrownBy(cube::exactCircumradius).isInstanceOf(IllegalSqrtException.class);
    }

    @Test
    void rationalCube() {
        PlatonicSolid<RationalNumber, BigDecimalElement> cube = new PlatonicSolid<>(CUBE, RationalNumber.of(2));

        assertThat(cube.vertices().map(FieldVector3::toString))
            .containsExactlyInAnyOrder("(1,1,1)", "(1,1,-1)", "(1,-1,1)", "(1,-1,-1)", "(-1,1,1)", "(-1,1,-1)", "(-1,-1,1)", "(-1,-1,-1)");
        assertThat(cube.edges()).hasSize(12);
    }

}

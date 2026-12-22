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
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.dim3.Edge;
import org.meeuw.math.shapes.dim3.PlatonicSolid;

import static org.assertj.core.api.Assertions.within;
import static org.meeuw.assertj.Assertions.assertThat;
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
    void rationalCube() {
        PlatonicSolid<RationalNumber, BigDecimalElement> cube = new PlatonicSolid<>(CUBE, RationalNumber.of(2));

        assertThat(cube.vertices().map(FieldVector3::toString))
            .containsExactlyInAnyOrder("(1,1,1)", "(1,1,-1)", "(1,-1,1)", "(1,-1,-1)", "(-1,1,1)", "(-1,1,-1)", "(-1,-1,1)", "(-1,-1,-1)");
        assertThat(cube.edges()).hasSize(12);
    }

}

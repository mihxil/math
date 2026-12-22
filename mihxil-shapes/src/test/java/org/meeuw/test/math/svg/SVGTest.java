package org.meeuw.test.math.svg;

import lombok.extern.java.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.time.Duration;

import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

// tag::imports[]
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.text.configuration.NumberConfiguration;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;

import static org.meeuw.math.svg.SVGDocument.default2DDocument;
import static org.meeuw.math.svg.SVGDocument.default3DDocument;


// end::imports[]

@Log
@WithNumberConfiguration
public class SVGTest {

    Rectangle<RationalNumber, BigDecimalElement> size = Rectangle.of(206, 206);
    Rectangle<RationalNumber, BigDecimalElement> spacing = Rectangle.of(10, 10);
    File dest = new File(System.getProperty("user.dir"), "../docs/shapes");

    private static RationalNumber element(double value) {
        return RationalNumber.of(BigDecimal.valueOf(value));
    }

    @BeforeEach
    void setUp() {
        ConfigurationService.defaultConfiguration(c -> {
            c.configure(UncertaintyConfiguration.class, ac -> {
                return ac.withNotation(UncertaintyConfiguration.Notation.ROUND_VALUE);
            }).configure(NumberConfiguration.class, nc -> {
                return nc.withMaximalPrecision(2);
            });
        });
    }

    // tag::regularPolygons[]
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20})
    void regularPolygons(int n ) throws Exception {

        RegularPolygon<RationalNumber, BigDecimalElement> polygon =
            RegularPolygon.withCircumScribedRadiusFloor(n, RationalNumber.of(100));

        var document = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing(spacing))
            .addInfo()
            .addRegularPolygon(polygon, s -> s
                .circumscribedCircle(true)
                .circumscribedRectangle(true)
                .inscribedCircle(true)
            )
            ;

        try (FileOutputStream fos = new FileOutputStream(new File(dest,  n +"-gon.svg"))) {
            SVG.marshal(document, new StreamResult(fos));
        }
    }

    @Test
    void rotatedPolygon() throws Exception {
        try (FileOutputStream fos = new FileOutputStream(new File(dest,   "rotated-3-gon.svg"))) {
            SVG.marshal(default2DDocument()
                .withSize(size)
                .addGrid(b -> b.spacing(spacing))
                .addInfo()
                .addRegularPolygon(
                    new RegularPolygon<>(3, element(size.width().doubleValue() / 2))
                        .rotate(Angle.degrees(10)),
                    s -> s
                        .circumscribedCircle(true)
                        .circumscribedRectangle(true)
                        .inscribedCircle(true)
                ), new StreamResult(fos));
        }
    }

    // end::regularPolygons[]


    // tag::otherShapes[]
    @Test
    void rectangle() throws Exception {
        Rectangle<RationalNumber, BigDecimalElement> rectangle = new RotatedRectangle<>(
            RationalNumber.of(100),
            RationalNumber.of(170))
            .rotate(Angle.degrees(10));

        var svg = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing( spacing))
            .addInfo()
            .addPolygon(rectangle, s -> {
                s.circumscribedCircle(true);
                s.circumscribedRectangle(true);

            });
        try (FileOutputStream fos = new FileOutputStream(new File(dest,  "rectangle.svg"))) {
            SVG.marshal(svg.buildDocument(), new StreamResult(fos));
        }
    }

    @Test
    void circle() throws Exception {
        try (FileOutputStream fos = new FileOutputStream(new File(dest,  "circle.svg"))) {
            SVG.marshal(default2DDocument()
                .withSize(size)
                .addGrid(b -> b.spacing(spacing))
                .addInfo()
                .addCircle(new Circle<>(RationalNumber.of(100)), s -> s
                    .circumscribedRectangle(true)
                    .circumscribedRectangleAttributes(e -> {
                        e.setAttribute("stroke", "red");
                        }
                    )
                )
                .buildDocument(),
                new StreamResult(fos)
            );
        }
    }

    @Test
    void ellipse() throws Exception {
        Ellipse<RationalNumber, BigDecimalElement> ellipse = new Ellipse<>(
            RationalNumber.of(100),
            RationalNumber.of (80),
            Angle.degrees(45));

        var document = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing(spacing))
            .addInfo()
            .addEllipse(ellipse, s -> s
                .circumscribedCircle(true)
                .circumscribedRectangle(true)
            );
        try (FileOutputStream fos = new FileOutputStream(new File(dest,  "ellipse.svg"))) {
          SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::otherShapes[]

    // tag::solids[]
    @Test
    void cuboid() throws Exception {
        var cuboid = new LocatedSolid<>(
            RectangularCuboid.of(60, 40, 30),
            FieldVector3.of(RationalNumber.of(30), RationalNumber.of(-20), RationalNumber.ZERO));

        var document = default3DDocument()
            .withSize(RectangularCuboid.of(206, 206, 100))
            // an eye above and to the left
            .withProjection(new CentralProjection<>(eye(-120, -120, 220)))
            .addGrid(b -> b.spacing(RectangularCuboid.of(20, 20, 20)))
            .addInfo()
            .addPolyhedron(cuboid, s -> s.vertices(true));

        try (FileOutputStream fos = new FileOutputStream(new File(dest, "cuboid.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }

    @Test
    void platonicSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        // edge lengths chosen so that they all have about the same circumradius
        int[] edges = {50, 40, 45, 25, 35};
        PlatonicSolidEnum[] types = PlatonicSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            document.addPolyhedron(new LocatedSolid<>(
                new PlatonicSolid<>(types[i], RationalNumber.of(edges[i])),
                FieldVector3.of(RationalNumber.of(-160 + 80 * i), RationalNumber.ZERO, RationalNumber.ZERO)), s -> {});
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "platonic-solids.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }

    @Test
    void turningPlatonicSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        int[] edges = {50, 40, 45, 25, 35};
        PlatonicSolidEnum[] types = PlatonicSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            document.addPolyhedron(new LocatedSolid<>(
                new PlatonicSolid<>(types[i], RationalNumber.of(edges[i])),
                FieldVector3.of(RationalNumber.of(-160 + 80 * i), RationalNumber.ZERO, RationalNumber.ZERO)), s -> s
                // once around in 20 seconds, around a slightly tilted axis
                .period(Duration.ofSeconds(20))
                .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(5), RationalNumber.ZERO))
            );
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "platonic-solids-turning.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::solids[]

    static FieldVector3<BigDecimalElement, BigDecimalElement> eye(long x, long y, long z) {
        return FieldVector3.of(BigDecimalElement.of(x), BigDecimalElement.of(y), BigDecimalElement.of(z));
    }
}

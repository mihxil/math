package org.meeuw.test.math.svg;

import lombok.extern.java.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim2.SVGRegularPolygon;
import org.meeuw.math.svg.dim3.*;
import org.meeuw.math.text.configuration.NumberConfiguration;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.svg.SVGDocument.default2DDocument;
import static org.meeuw.math.svg.SVGDocument.default3DDocument;
import static org.meeuw.math.svg.dim3.SVGPolyhedron.HiddenEdges.DOTTED;

// tag::imports[]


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
            .addFigure(polygon, SVGRegularPolygon.regularPolygonSettings(s -> s
                .circumscribedCircle(true)
                .circumscribedRectangle(true)
                .inscribedCircle(true)
            ))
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
                .addFigure(
                    new RegularPolygon<>(3, element(size.width().doubleValue() / 2)),
                    SVGRegularPolygon.regularPolygonSettings(s -> s
                        .angle(Angle.degrees(10))
                        .circumscribedCircle(true)
                        .circumscribedRectangle(true)
                        .inscribedCircle(true)
                )), new StreamResult(fos));
        }
    }

    // end::regularPolygons[]


    // tag::otherShapes[]
    @Test
    void rectangle() throws Exception {
        Rectangle<RationalNumber, BigDecimalElement> rectangle = new Rectangle<>(
            RationalNumber.of(100),
            RationalNumber.of(170));

        var svg = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing( spacing))
            .addInfo()
            .addFigure(rectangle, s -> {
                s.angle(Angle.degrees(10));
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
                .addFigure(new Circle<>(RationalNumber.of(100)), s -> s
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
            RationalNumber.of (80));

        var document = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing(spacing))
            .addInfo()
            .addFigure(ellipse, s -> s
                .angle(Angle.degrees(45))
                .circumscribedCircle(true)
                .circumscribedRectangle(true)
            );
        try (FileOutputStream fos = new FileOutputStream(new File(dest,  "ellipse.svg"))) {
          SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::otherShapes[]

    static Stream<Arguments> moreFigures() {
        RationalNumber r = RationalNumber.of(80);
        return Stream.of(
            Arguments.of("triangle", new Triangle<>(RationalNumber.of(120), RationalNumber.of(150), RationalNumber.of(170)), Angle.ZERO),
            Arguments.of("parallelogram", new Parallelogram<>(RationalNumber.of(110), RationalNumber.of(90), RationalNumber.of(50)), Angle.ZERO),
            Arguments.of("rhombus", new Rhombus<>(RationalNumber.of(160), RationalNumber.of(100)), Angle.degrees(20)),
            Arguments.of("trapezoid", Trapezoid.isosceles(RationalNumber.of(160), RationalNumber.of(80), RationalNumber.of(90)), Angle.ZERO),
            Arguments.of("kite", new Kite<>(RationalNumber.of(50), RationalNumber.of(110), RationalNumber.of(120)), Angle.ZERO),
            Arguments.of("pentagram", new StarPolygon<>(5, 2, r), Angle.ZERO),
            Arguments.of("heptagram", new StarPolygon<>(7, 3, r), Angle.ZERO),
            Arguments.of("convex-polygon", ConvexPolygon.of(
                FieldVector2.of(RationalNumber.of(-80), RationalNumber.of(-20)),
                FieldVector2.of(RationalNumber.of(-10), RationalNumber.of(-70)),
                FieldVector2.of(RationalNumber.of(70), RationalNumber.of(-40)),
                FieldVector2.of(RationalNumber.of(0), RationalNumber.of(0)),
                FieldVector2.of(RationalNumber.of(60), RationalNumber.of(60)),
                FieldVector2.of(RationalNumber.of(-50), RationalNumber.of(70))), Angle.ZERO),
            Arguments.of("annulus", new Annulus<>(r, RationalNumber.of(45)), Angle.ZERO),
            Arguments.of("circular-sector", new CircularSector<>(r, Angle.degrees(120)), Angle.ZERO),
            Arguments.of("circular-segment", new CircularSegment<>(r, Angle.degrees(240)), Angle.ZERO),
            Arguments.of("stadium", new Stadium<>(RationalNumber.of(45), RationalNumber.of(80)), Angle.degrees(30)),
            Arguments.of("reuleaux-triangle", new ReuleauxTriangle<>(RationalNumber.of(140)), Angle.ZERO)
        );
    }

    /**
     * A figure that turns: the figure and its circumscribed circle turn, the circumscribed rectangle changes with it.
     */
    @Test
    void turningFigure() throws Exception {
        var document = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing(spacing))
            .addInfo(b -> b.period(Duration.ofSeconds(10)))
            .addFigure(new Stadium<>(RationalNumber.of(35), RationalNumber.of(80)), b -> b
                .circumscribedCircle(true)
                .circumscribedRectangle(true)
                .period(Duration.ofSeconds(10))
            );
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "stadium-turning.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
        StringWriter writer = new StringWriter();
        SVG.marshal(document.buildDocument(), new StreamResult(writer));
        assertThat(writer.toString()).contains("<animateTransform", "type=\"rotate\"", "attributeName=\"width\"", "id=\"turning-info\"", "attributeName=\"display\"");
    }

    /**
     * A turning figure turns around its centroid, unless another turning point is given.
     */
    @Test
    void turningPoint() throws Exception {
        Triangle<RationalNumber, BigDecimalElement> triangle = new Triangle<>(RationalNumber.of(3), RationalNumber.of(4), RationalNumber.of(5));
        String centroid = String.format(Locale.ROOT, "%.3f %.3f", triangle.centroid().getX().doubleValue(), triangle.centroid().getY().doubleValue());
        assertThat(centroid).isNotEqualTo("0.000 0.000");
        assertThat(turning(triangle, null)).contains("from=\"0 " + centroid + "\"", "to=\"360 " + centroid + "\"");
        assertThat(turning(triangle, FieldVector2.origin(BigDecimalField.INSTANCE)))
            .contains("from=\"0 0.000 0.000\"").doesNotContain(centroid);
    }

    private String turning(Triangle<RationalNumber, BigDecimalElement> triangle,
                           FieldVector2<BigDecimalElement, BigDecimalElement> turningPoint) throws Exception {
        var document = default2DDocument().withSize(size)
            .addFigure(triangle, b -> b.circumscribedRectangle(true).period(Duration.ofSeconds(10)).turningPoint(turningPoint));
        StringWriter writer = new StringWriter();
        SVG.marshal(document.buildDocument(), new StreamResult(writer));
        return writer.toString();
    }

    /**
     * The figures of straight lines and arcs, and the polygons, other than the regular ones.
     */
    @ParameterizedTest
    @MethodSource("moreFigures")
    void moreFigures(String name, Figure<RationalNumber, BigDecimalElement> figure, Angle angle) throws Exception {
        var document = default2DDocument()
            .withSize(size)
            .addGrid(b -> b.spacing(spacing))
            .addInfo();
        if (figure instanceof OutlinedFigure<RationalNumber, BigDecimalElement> outlined) {
            document.addFigure(outlined, b -> b.angle(angle).circumscribedCircle(true).circumscribedRectangle(true));
        } else {
            document.addFigure((Polygon<RationalNumber, BigDecimalElement>) figure, b -> b.angle(angle).circumscribedCircle(true).circumscribedRectangle(true));
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, name + ".svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }

    // tag::cuboid[]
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
            .addSolid(cuboid, SVGPolyhedron.settings(s -> s.vertices(true)));

        try (FileOutputStream fos = new FileOutputStream(new File(dest, "cuboid.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::cuboid[]

    // tag::platonicSolids[]
    @Test
    void platonicSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        // edge lengths chosen so that they all have about the same circumradius
        int[] edges = {50, 40, 45, 25, 35};
        PlatonicSolidEnum[] types = PlatonicSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            document.addSolid(new LocatedSolid<>(
                new PlatonicSolid<>(types[i], RationalNumber.of(edges[i])),
                FieldVector3.of(RationalNumber.of(-160 + 80 * i), RationalNumber.ZERO, RationalNumber.ZERO),
                // turned a bit, to show some depth
                turned(point(1, 2, 0), 30)), s -> {}
            );
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "platonic-solids.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::platonicSolids[]

    // tag::turningPlatonicSolids[]
    @Test
    void turningPlatonicSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        int[] edges = {50, 40, 45, 25, 35};
        PlatonicSolidEnum[] types = PlatonicSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            document.addSolid(new LocatedSolid<>(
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
    // end::turningPlatonicSolids[]

    // tag::archimedeanSolids[]
    @Test
    void archimedeanSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 260, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        ArchimedeanSolidEnum[] types = ArchimedeanSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            // the edge length that gives a circumradius of about 32
            double circumradius = new ArchimedeanSolid<>(types[i], RealNumber.of(1.0)).vertices().findFirst().orElseThrow().abs().doubleValue();
            document.addSolid(new LocatedSolid<>(
                new ArchimedeanSolid<>(types[i], RationalNumber.of(Math.round(320 / circumradius), 10)),
                FieldVector3.of(RationalNumber.of(-160 + 80 * (i % 5)), RationalNumber.of(-80 + 80 * (i / 5)), RationalNumber.ZERO),
                turned(point(1, 2, 0), 30)), s -> {}
            );
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "archimedean-solids.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::archimedeanSolids[]

    // tag::catalanSolids[]
    @Test
    void catalanSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 260, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        CatalanSolidEnum[] types = CatalanSolidEnum.values();
        for (int i = 0; i < types.length; i++) {
            // the shortest edge that gives a circumradius of about 32. The vertices are not all equally far away.
            double circumradius = new CatalanSolid<>(types[i], RealNumber.of(1.0)).vertices().mapToDouble(v -> v.abs().doubleValue()).max().orElseThrow();
            document.addSolid(new LocatedSolid<>(
                new CatalanSolid<>(types[i], RationalNumber.of(Math.round(320 / circumradius), 10)),
                FieldVector3.of(RationalNumber.of(-160 + 80 * (i % 5)), RationalNumber.of(-80 + 80 * (i / 5)), RationalNumber.ZERO),
                turned(point(1, 2, 0), 30)), s -> {}
            );
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "catalan-solids.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::catalanSolids[]

    // tag::turningSolids[]
    @Test
    void turningSolids() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        RationalNumber thirty = RationalNumber.of(30);
        List<Polyhedron<RationalNumber, BigDecimalElement>> solids = List.of(
            new Prism<>(6, RationalNumber.of(25), RationalNumber.of(40)),
            new Antiprism<>(5, thirty),
            new Pyramid<>(4, RationalNumber.of(45), RationalNumber.of(45)),
            new Pyramid<>(8, RationalNumber.of(20), RationalNumber.of(50)),
            // a gem: the convex hull of some points
            ConvexPolyhedron.of(
                point(0, -20, 0), point(25, -5, 0), point(-25, -5, 0), point(0, -5, 25), point(0, -5, -25),
                point(18, -12, 18), point(-18, -12, -18), point(18, -12, -18), point(-18, -12, 18),
                point(0, 30, 0))
        );
        for (int i = 0; i < solids.size(); i++) {
            document.addSolid(new LocatedSolid<>(
                solids.get(i),
                FieldVector3.of(RationalNumber.of(-160 + 80 * i), RationalNumber.ZERO, RationalNumber.ZERO)),
                s -> s
                    .period(Duration.ofSeconds(20))
                    .frames(36)
                    .hiddenEdges(DOTTED)
                    .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(5), RationalNumber.ZERO))

            );
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "solids-turning.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::turningSolids[]

    // tag::bipyramidsAndFrusta[]
    @Test
    void bipyramidsAndFrusta() throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(340, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        List<Polyhedron<RationalNumber, BigDecimalElement>> polyhedra = List.of(
            new Bipyramid<>(5, RationalNumber.of(30), RationalNumber.of(60)),
            // the shape of a ten-sided die
            new Trapezohedron<>(5, RationalNumber.of(20)),
            new Frustum<>(6, RationalNumber.of(30), RationalNumber.of(15), RationalNumber.of(40))
        );
        for (int i = 0; i < polyhedra.size(); i++) {
            document.addSolid(new LocatedSolid<>(polyhedra.get(i), point(-120 + 80 * i, 0, 0)), s -> s
                .period(Duration.ofSeconds(20))
                .frames(36)
                .fill("#cc9966")
                .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(5), RationalNumber.ZERO)));
        }
        document.addSolid(new LocatedSolid<>(
            new ConicalFrustum<>(RationalNumber.of(30), RationalNumber.of(15), RationalNumber.of(40)), point(120, 0, 0)), SVGSolidOfRevolution.settings(s -> s
            .period(Duration.ofSeconds(20))
            .frames(36)
            .fill("#cc9966")
            .rulings(12)
            .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(5), RationalNumber.ZERO))));
        try (FileOutputStream fos = new FileOutputStream(new File(dest, "bipyramids-and-frusta.svg"))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::bipyramidsAndFrusta[]

    // tag::filledSolids[]
    @Test
    void filledSolids() throws Exception {
        filledSolids("filled-solids.svg", new ArchimedeanSolid<>(ArchimedeanSolidEnum.TRUNCATED_ICOSAHEDRON, RationalNumber.of(13)), 30, s -> {});
    }
    // end::filledSolids[]

    // tag::filledSolidsTurning[]
    @Test
    void filledSolidsTurning() throws Exception {
        filledSolids("filled-solids-turning.svg", new ArchimedeanSolid<>(ArchimedeanSolidEnum.TRUNCATED_ICOSAHEDRON, RationalNumber.of(13)), 0, s -> s.period(Duration.ofSeconds(20)).frames(36));
    }
    // end::filledSolidsTurning[]

    // tag::filledSolidsHelper[]
    void filledSolids(String file, Polyhedron<RationalNumber, BigDecimalElement> middle, int degrees, Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> how) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(420, 120, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 1000)));
        List<Polyhedron<RationalNumber, BigDecimalElement>> solids = List.of(
            new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(40)),
            new PlatonicSolid<>(PlatonicSolidEnum.ICOSAHEDRON, RationalNumber.of(35)),
            middle,
            new Prism<>(6, RationalNumber.of(25), RationalNumber.of(40)),
            ConvexPolyhedron.of(
                point(0, -20, 0), point(25, -5, 0), point(-25, -5, 0), point(0, -5, 25), point(0, -5, -25),
                point(18, -12, 18), point(-18, -12, -18), point(18, -12, -18), point(-18, -12, 18),
                point(0, 30, 0))
        );
        String[] colors = {"#3366cc", "#dc3912", "#ff9900", "#109618", "#990099"};
        for (int i = 0; i < solids.size(); i++) {
            String color = colors[i];
            document.addSolid(new LocatedSolid<>(
                solids.get(i),
                FieldVector3.of(RationalNumber.of(-160 + 80 * i), RationalNumber.ZERO, RationalNumber.ZERO),
                turned(point(1, 2, 0), degrees)), SVGPolyhedron.settings(s -> how.accept(s
                .fill(color)
                .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(2), RationalNumber.ZERO)))));
        }
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::filledSolidsHelper[]

    // tag::spheres[]
    @Test
    void spheres() throws Exception {
        spheres("spheres.svg", s -> {}, p -> {});
        spheres("spheres-filled.svg", s -> s.fill("#cc6644"), p -> p.fill("#6699cc"));
        spheres("spheres-turning.svg", s -> s.period(Duration.ofSeconds(20)), p -> {});
    }
    // end::spheres[]

    // tag::spheresHelper[]
    /**
     * A sphere, with a tilted axis, in front of a cube and partly behind it.
     */
    void spheres(String file,
                 Consumer<SVGSphere.Builder<RationalNumber, BigDecimalElement>> sphere,
                 Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> polyhedron) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(200, 140, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 600)));
        document.addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(40)), point(-30, 0, 0)), SVGSphere.settings(s -> sphere.accept(s
            .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(-3), RationalNumber.of(1))))));
        document.addSolid(new LocatedSolid<>(
            new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(60)), point(35, 10, -40), turned(point(1, 2, 0), 30)), SVGPolyhedron.settings(p -> polyhedron.accept(p
            .axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(2), RationalNumber.ZERO)))));
        document.addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(15)), point(45, 5, 40)), SVGSphere.settings(sphere));
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::spheresHelper[]

    // tag::ellipsoids[]
    @Test
    void ellipsoids() throws Exception {
        ellipsoids("ellipsoids.svg", e -> {});
        ellipsoids("ellipsoids-filled.svg", e -> e.fill("#66aa88"));
        ellipsoids("ellipsoids-turning.svg", e -> e.period(Duration.ofSeconds(20)));
    }
    // end::ellipsoids[]

    // tag::ellipsoidsHelper[]
    /**
     * A turned ellipsoid, partly behind a sphere, and a flat one in front of a cube.
     */
    void ellipsoids(String file, Consumer<SVGEllipsoid.Builder<RationalNumber, BigDecimalElement>> ellipsoid) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(200, 140, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 600)));
        document.addSolid(new LocatedSolid<>(
            new Ellipsoid<>(RationalNumber.of(50), RationalNumber.of(30), RationalNumber.of(20)), point(-25, 0, 0), turned(point(1, 2, 0), 40)),
            SVGEllipsoid.settings(e -> ellipsoid.accept(e.axis(FieldVector3.of(RationalNumber.of(1), RationalNumber.of(2), RationalNumber.ZERO)))));
        document.addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(15)), point(10, 20, 40)), b -> {});
        document.addSolid(new LocatedSolid<>(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(40)), point(55, -20, -40)), b -> {});
        document.addSolid(new LocatedSolid<>(
            new Ellipsoid<>(RationalNumber.of(25), RationalNumber.of(8), RationalNumber.of(25)), point(55, 30, 20)), SVGEllipsoid.settings(ellipsoid));
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::ellipsoidsHelper[]

    // tag::tori[]
    @Test
    void tori() throws Exception {
        tori("tori.svg", t -> {});
        tori("tori-filled.svg", t -> t.fill("#cc9944"));
        tori("tori-turning.svg", t -> t.period(Duration.ofSeconds(20)));
        tori("tori-turning-filled.svg", t -> t.period(Duration.ofSeconds(20)).fill("#cc9944"));
    }
    // end::tori[]

    // tag::toriHelper[]
    /**
     * A tilted torus, with a sphere in its hole, and a cube behind it, and a small one in front.
     */
    void tori(String file, Consumer<SVGTorus.Builder<RationalNumber, BigDecimalElement>> torus) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(200, 140, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 600)));
        document.addSolid(new LocatedSolid<>(
            new Torus<>(RationalNumber.of(45), RationalNumber.of(15)), point(-20, 0, 0), turned(point(1, 0, 0), 60)),
            SVGTorus.settings(torus));
        document.addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(22)), point(-20, 0, 0)), b -> {});
        document.addSolid(new LocatedSolid<>(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(40)), point(55, -20, -60)), b -> {});
        document.addSolid(new LocatedSolid<>(
            new Torus<>(RationalNumber.of(14), RationalNumber.of(5)), point(60, 40, 30), turned(point(1, 1, 0), 30)), SVGTorus.settings(torus));
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::toriHelper[]

    // tag::cylindersAndCones[]
    @Test
    void cylindersAndCones() throws Exception {
        cylindersAndCones("cylinders-and-cones.svg", s -> {});
        cylindersAndCones("cylinders-and-cones-filled.svg", s -> s.fill("#6699cc"));
        cylindersAndCones("cylinders-and-cones-turning.svg", s -> s.period(Duration.ofSeconds(20)));
    }
    // end::cylindersAndCones[]

    // tag::cylindersAndConesHelper[]
    /**
     * A cylinder and a cone, tilted, with a sphere in front of them.
     */
    void cylindersAndCones(String file, Consumer<SVGSolidOfRevolution.Builder<RationalNumber, BigDecimalElement>> how) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(200, 140, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 600)));
        FieldVector3<RationalNumber, BigDecimalElement> axis = FieldVector3.of(RationalNumber.of(1), RationalNumber.ZERO, RationalNumber.of(1));
        document.addSolid(new LocatedSolid<>(new Cylinder<>(RationalNumber.of(25), RationalNumber.of(70)), point(-45, 0, -20), turned(axis, 25)),
            SVGSolidOfRevolution.settings(s -> how.accept(s.axis(axis).rulings(12))));
        document.addSolid(new LocatedSolid<>(new Cone<>(RationalNumber.of(30), RationalNumber.of(70)), point(45, 0, -20), turned(axis, -30)),
            SVGSolidOfRevolution.settings(s -> how.accept(s.axis(axis).rulings(12))));
        document.addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(20)), point(-15, 25, 40)), s -> {});
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::cylindersAndConesHelper[]

    // tag::overlappingSolids[]
    @Test
    void overlappingSolids() throws Exception {
        overlappingSolids("overlapping-solids.svg", s -> {});
        overlappingSolids("overlapping-solids-filled.svg", s -> s.fill("#6699cc"));
    }
    // end::overlappingSolids[]

    // tag::overlappingSolidsHelper[]
    /**
     * Solids standing still hide each other.
     */
    void overlappingSolids(String file, Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> how) throws Exception {
        var document = default3DDocument()
            .withSize(RectangularCuboid.of(200, 140, 100))
            .withProjection(new CentralProjection<>(eye(0, 0, 600)));
        Rotation<BigDecimalElement> turned = turned(point(1, 2, 0), 30);
        document.addSolid(new LocatedSolid<>(
            new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(60)), point(-35, -10, -60), turned), SVGPolyhedron.settings(how));
        document.addSolid(new LocatedSolid<>(
            new PlatonicSolid<>(PlatonicSolidEnum.ICOSAHEDRON, RationalNumber.of(35)), point(10, 15, 20), turned), SVGPolyhedron.settings(how));
        document.addSolid(new LocatedSolid<>(
            new ArchimedeanSolid<>(ArchimedeanSolidEnum.TRUNCATED_OCTAHEDRON, RationalNumber.of(20)), point(50, -25, -30), turned), SVGPolyhedron.settings(how));
        try (FileOutputStream fos = new FileOutputStream(new File(dest, file))) {
            SVG.marshal(document.buildDocument(), new StreamResult(fos));
        }
    }
    // end::overlappingSolidsHelper[]

    // tag::point[]
    static FieldVector3<RationalNumber, BigDecimalElement> point(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }
    // end::point[]

    // tag::turned[]
    /**
     * A rotation by a number of degrees around an axis, to place a solid with.
     */
    static Rotation<BigDecimalElement> turned(FieldVector3<RationalNumber, BigDecimalElement> axis, int degrees) {
        return RotationGroup.of(BigDecimalField.INSTANCE).rotation(axis.complete(), Angle.degrees(degrees).radians(BigDecimalField.INSTANCE));
    }
    // end::turned[]

    // tag::eye[]
    static FieldVector3<BigDecimalElement, BigDecimalElement> eye(long x, long y, long z) {
        return FieldVector3.of(BigDecimalElement.of(x), BigDecimalElement.of(y), BigDecimalElement.of(z));
    }
    // end::eye[]
}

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
package org.meeuw.math.demo;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;

import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.SVGInfo;
import org.meeuw.math.svg.SVGMetadata;
import org.meeuw.math.svg.dim3.*;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.configuration.AngleConfiguration;

import static org.meeuw.math.svg.SVGDocument.default2DDocument;
import static org.meeuw.math.svg.SVGDocument.default3DDocument;

/**
 * Draws a figure in the plane, or a solid in space, as SVG, for the shapes demo: a type, chosen from {@link #types()},
 * and its parameters, all as strings, so that they can be passed straight from the form. It calculates with {@link RealNumber}s: exact numbers, like
 * rational numbers with big decimals, are many times slower, which matters in the browser.
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And it is a REST service of a server ({@code mihxil-demo-server}), by its JAX-RS annotations, with the
 * same methods, and their parameters by name. cheerpj has no JAX-RS, so it ignores the annotations, which are only
 * needed while compiling.
 *
 * @since 1.1
 */
@Path("shapes")
public class Shapes {

    /**
     * The media type of an SVG document.
     */
    public static final String SVG_MEDIA_TYPE = "image/svg+xml";

    /**
     * The size of the drawing.
     */
    static final RectangularCuboid<RealNumber, RealNumber> SIZE = new RectangularCuboid<>(RealNumber.of(200), RealNumber.of(160), RealNumber.of(100));

    /**
     * The axis the solid is turned around, if none is given: tilted, so that more of it is seen than straight on.
     */
    static final String AXIS = "1, 2, 0";

    /**
     * The distance of the eye to the drawing, if not given: three times its width. Our choice: close enough to see the
     * perspective, and far enough to not distort it much.
     */
    static final double EYE = 600;

    /**
     * How many times the distance between the lines of the grid in space fits in each of its sides. Our choice.
     */
    static final int GRID = 8;

    /**
     * Where the light comes from, if not given: the upper left, in front (y points down).
     */
    static final String LIGHT = "-1, -1, 1";

    /**
     * Which part of the height the shape fills, leaving room for its lines.
     */
    static final double MARGIN = 0.96;

    /**
     * The number of frames of a turn. Half the default, since drawing in the browser is slow, and the animation
     * interpolates between them.
     */
    static final int FRAMES = 36;

    /**
     * For how many moments of a turn what changes in the info about a solid is calculated: every 20°, fewer than it is
     * drawn at, as that takes time, and the numbers change little in between. Our choice.
     */
    static final int INFO_FRAMES = 18;

    /**
     * Only for JAX-RS, which makes an instance to call the methods on, though they are static.
     */
    public Shapes() {
    }

    /**
     * A type of solid, and which parameters it uses.
     *
     * @param name       the value to pass to {@link #svg} (or, for a figure in the plane, to {@link #figure})
     * @param label      how to show it
     * @param group      which kind of shape it is
     * @param dimensions 2 for a figure in the plane, 3 for a solid
     * @param sides      whether it uses the number of sides
     * @param height     whether it uses the height
     * @param heightLabel what the height is relative to: e.g. the edge, or the radius
     * @param seed       whether it is made from random points, of which the seed can be chosen
     * @param ratioLabel what a second ratio is, like the offset of the top side of a parallelogram relative to its base,
     *                   or {@code null} if it has none
     * @param ratioMin   the smallest that ratio can be
     * @param round      whether it looks the same however it is turned, like a circle: then turning it shows nothing, and
     *                   it is its own circumscribed circle
     * @param links      more about it, from its {@link org.meeuw.math.shapes.Shape#getDescription() description}
     */
    public record Type(String name, String label, String group, int dimensions, boolean sides, boolean height, String heightLabel, boolean seed, String ratioLabel, double ratioMin, boolean round, boolean polygon, List<Link> links) implements Json.Writable {

        Type(String name, String label, String group, int dimensions, boolean sides, boolean height, String heightLabel) {
            this(name, label, group, dimensions, sides, height, heightLabel, false);
        }

        Type(String name, String label, String group, int dimensions, boolean sides, boolean height, String heightLabel, boolean seed) {
            this(name, label, group, dimensions, sides, height, heightLabel, seed, null, 0);
        }

        Type(String name, String label, String group, int dimensions, boolean sides, boolean height, String heightLabel, boolean seed, String ratioLabel, double ratioMin) {
            this(name, label, group, dimensions, sides, height, heightLabel, seed, ratioLabel, ratioMin, ROUND.contains(name), polygon(name, dimensions), links(name, dimensions));
        }

        @Override
        public Map<String, Object> fields() {
            return Json.fields("name", name, "label", label, "group", group, "dimensions", dimensions, "sides", sides, "height", height, "heightLabel", heightLabel, "seed", seed, "ratioLabel", ratioLabel, "ratioMin", ratioMin, "round", round, "polygon", polygon, "links", links);
        }

        /**
         * Whether a shape of this type is a polygon in the plane: then a dot can show its first vertex.
         */
        private static boolean polygon(String name, int dimensions) {
            RealNumber one = RealNumber.of(1.0);
            return dimensions == 2 && figure(name, one, one, RealNumber.of(RATIO), 5, 0) instanceof Polygon<?, ?>;
        }

        /**
         * The links of the description of a shape of this type.
         */
        private static List<Link> links(String name, int dimensions) {
            RealNumber one = RealNumber.of(1.0);
            return (dimensions == 2 ? figure(name, one, one, RealNumber.of(RATIO), 5, 0) : solid(name, one, one, 5)).getDescription().links();
        }
    }

    /**
     * All types of shapes that can be drawn, as JSON.
     */
    @GET
    @Path("types")
    @Produces(MediaType.APPLICATION_JSON)
    public static String types() {
        return Json.of(typeList());
    }

    static List<Type> typeList() {
        List<Type> result = new ArrayList<>();
        result.add(new Type("CIRCLE", "Circle", "Figures in the plane", 2, false, false, null));
        result.add(new Type("ELLIPSE", "Ellipse", "Figures in the plane", 2, false, true, "Other radius / radius"));
        result.add(new Type("RECTANGLE", "Rectangle", "Figures in the plane", 2, false, true, "Height / width"));
        result.add(new Type("REGULAR_POLYGON", "Regular polygon", "Figures in the plane", 2, true, false, null));
        result.add(new Type("STAR_POLYGON", "Regular star polygon", "Figures in the plane", 2, true, false, null));
        result.add(new Type("TRIANGLE", "Triangle", "Figures in the plane", 2, false, true, "Height / base", false, "Offset / base", -10));
        result.add(new Type("PARALLELOGRAM", "Parallelogram", "Figures in the plane", 2, false, true, "Height / base", false, "Offset / base", -10));
        result.add(new Type("RHOMBUS", "Rhombus", "Figures in the plane", 2, false, true, "Other diagonal / diagonal"));
        result.add(new Type("TRAPEZOID", "Isosceles trapezoid", "Figures in the plane", 2, false, true, "Height / base", false, "Top / base", 0.1));
        result.add(new Type("KITE", "Kite", "Figures in the plane", 2, false, true, "Tail / width", false, "Top / width", 0.1));
        result.add(new Type("CONVEX_POLYGON", "Convex hull of random points", "Figures in the plane", 2, true, false, null, true));
        result.add(new Type("ANNULUS", "Annulus", "Figures in the plane", 2, false, true, "Width / inner radius"));
        result.add(new Type("CIRCULAR_SECTOR", "Circular sector", "Figures in the plane", 2, false, true, "Arc / radius"));
        result.add(new Type("CIRCULAR_SEGMENT", "Circular segment", "Figures in the plane", 2, false, true, "Arc / radius"));
        result.add(new Type("STADIUM", "Stadium", "Figures in the plane", 2, false, true, "Length / radius"));
        result.add(new Type("REULEAUX_TRIANGLE", "Reuleaux triangle", "Figures in the plane", 2, false, false, null));
        for (PlatonicSolidEnum type : PlatonicSolidEnum.values()) {
            result.add(new Type(type.name(), label(type.name()), "Platonic solids", 3, false, false, null));
        }
        for (ArchimedeanSolidEnum type : ArchimedeanSolidEnum.values()) {
            result.add(new Type(type.name(), label(type.name()), "Archimedean solids", 3, false, false, null));
        }
        for (CatalanSolidEnum type : CatalanSolidEnum.values()) {
            result.add(new Type(type.name(), label(type.name()), "Catalan solids", 3, false, false, null));
        }
        result.add(new Type("PRISM", "Prism", "Other polyhedra", 3, true, true, "Height / edge"));
        result.add(new Type("ANTIPRISM", "Antiprism", "Other polyhedra", 3, true, false, null));
        result.add(new Type("PYRAMID", "Pyramid", "Other polyhedra", 3, true, true, "Height / edge"));
        result.add(new Type("BIPYRAMID", "Bipyramid", "Other polyhedra", 3, true, true, "Height / edge"));
        result.add(new Type("TRAPEZOHEDRON", "Trapezohedron", "Other polyhedra", 3, true, false, null));
        result.add(new Type("FRUSTUM", "Frustum (top half the base)", "Other polyhedra", 3, true, true, "Height / edge"));
        result.add(new Type("SPHERE", "Sphere", "Round solids", 3, false, false, null));
        result.add(new Type("CYLINDER", "Cylinder", "Round solids", 3, false, true, "Height / radius"));
        result.add(new Type("CONE", "Cone", "Round solids", 3, false, true, "Height / radius"));
        result.add(new Type("CONICAL_FRUSTUM", "Frustum of a cone (top half the base)", "Round solids", 3, false, true, "Height / radius"));
        return result;
    }

    private static String label(String name) {
        String lower = name.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    /**
     * Draws the solid, as large as fits: its {@link Solid#circumscribedSphere() circumscribed sphere} fills the height
     * of the drawing, also when it is turned.
     *
     * @param type        the {@link Type#name() name} of a type
     * @param height      for the types that have a height, how high they are relative to their edge or radius
     * @param sides       the number of sides, for the polyhedra that have one, like prisms
     * @param angle       how far (in degrees) it is turned around a tilted axis
     * @param hiddenEdges how to draw what is behind it: a {@link SVGPolyhedron.HiddenEdges}
     * @param fill        the color to fill it with, like {@code #6699cc}, or empty not to fill it
     * @param period      the number of seconds it takes to turn around once, or empty (or 0) to stand still
     * @param axis        the axis it turns around, as {@code x, y, z}, or empty for {@link #AXIS}
     * @param eye         the distance of the eye, right in front of the middle of the drawing, or empty for {@link #EYE}
     * @param light       the direction the light comes from, as {@code x, y, z}, or empty for {@link #LIGHT}
     * @param lightColor  the color of the light, like {@code #ffcc88}, or empty for white
     * @param info        whether to write what it is in the corner, with its volume and surface area, {@code true} or
     *                    {@code false}
     * @param grid        whether to draw a grid on the back, the floor and the left side of the space, {@code true} or
     *                    {@code false}
     * @param circumscribedSphere whether to draw the sphere around it
     * @param circumscribedCuboid whether to draw the rectangular cuboid around it, upright
     * @param touching    whether dots show where it touches the sphere and the cuboid around it
     * @param turnAround  the point the axis it turns around goes through, which is in the middle of the drawing:
     *                    {@code origin}, or empty for the origin without the solid moved, so that it fills the drawing best
     *                    when it stands still, or else its center of gravity
     * @return the SVG document, as a string
     */
    @GET
    @Path("solid")
    @Produces(SVG_MEDIA_TYPE)
    public static String svg(
        @QueryParam("type") String type,
        @QueryParam("height") String height,
        @QueryParam("sides") String sides,
        @QueryParam("angle") String angle,
        @QueryParam("hiddenEdges") @DefaultValue("dashed") String hiddenEdges,
        @QueryParam("fill") String fill,
        @QueryParam("period") String period,
        @QueryParam("axis") String axis,
        @QueryParam("eye") String eye,
        @QueryParam("light") String light,
        @QueryParam("lightColor") String lightColor,
        @QueryParam("info") String info,
        @QueryParam("grid") String grid,
        @QueryParam("circumscribedSphere") String circumscribedSphere,
        @QueryParam("circumscribedCuboid") String circumscribedCuboid,
        @QueryParam("touching") String touching,
        @QueryParam("turnAround") String turnAround) throws TransformerException {
        try (var reset = inDegrees()) {
            return drawSolid(type, height, sides, angle, hiddenEdges, fill, period, axis, eye, light, lightColor, info, grid, circumscribedSphere, circumscribedCuboid, touching, turnAround);
        }
    }

    private static String drawSolid(String type, String height, String sides, String angle, String hiddenEdges, String fill, String period,
                             String axis, String eye, String light, String lightColor, String info, String grid,
                             String circumscribedSphere, String circumscribedCuboid, String touching, String turnAround) throws TransformerException {
        boolean touches = Boolean.parseBoolean(touching);
        // null for the default, the centroid
        FieldVector3<RealNumber, RealNumber> around = "origin".equals(turnAround) || blank(turnAround) ? FieldVector3.origin(RealField.INSTANCE) : null;
        // a sphere is its own circumscribed sphere
        boolean sphere = Boolean.parseBoolean(circumscribedSphere) && !"SPHERE".equals(type);
        boolean cuboid = Boolean.parseBoolean(circumscribedCuboid);
        double proportion = blank(height) ? 1 : Double.parseDouble(height.trim());
        int n = blank(sides) ? 5 : Integer.parseInt(sides.trim());
        double startAngle = blank(angle) ? 0 : Double.parseDouble(angle.trim());
        SVGPolyhedron.HiddenEdges hidden = SVGPolyhedron.HiddenEdges.valueOf(hiddenEdges.trim().toUpperCase(Locale.ROOT));
        String color = blank(fill) ? null : fill.trim();
        Duration turn = period(period);
        FieldVector3<RealNumber, RealNumber> turnAxis = direction(axis, AXIS, "The axis");
        double distance = blank(eye) ? EYE : Double.parseDouble(eye.trim());
        if (!(distance > 0)) {
            throw new IllegalArgumentException("The eye must be in front of the drawing, at a positive distance, but it is " + eye);
        }

        // tag::solid[]
        var unit = solid(type, RealNumber.of(1), RealNumber.of(proportion), n);
        var document = default3DDocument(RealField.INSTANCE)
            .withSize(SIZE)
            .withMetadata(metadata(unit.getDescription()))
            .withProjection(new CentralProjection<>(real(new double[]{0, 0, distance})))
            .withLight(direction(light, LIGHT, "The light"));
        if (!blank(lightColor)) {
            document = document.withLightColor(lightColor.trim());
        }
        // the size that fills the drawing: as large as the unit solid fits
        // turned around the axis, it turns further from there
        Rotation<RealNumber> orientation = startAngle == 0 ? null : RotationGroup.of(RealField.INSTANCE).rotation(turnAxis, RealNumber.of(Math.toRadians(startAngle)));
        double fitting = fittingRadius(distance);
        // the point it turns around, of the unit solid, which is put in the middle
        FieldVector3<RealNumber, RealNumber> middle = around == null ? unit.centroid() : around;
        double scale = fitting / reach(unit.circumscribedSphere(), middle);
        if (Boolean.parseBoolean(grid)) {
            // a cube around the sphere the solid fits in, with as many lines in each direction
            RealNumber side = RealNumber.of(2 * fitting);
            RealNumber spacing = RealNumber.of(2 * fitting / GRID);
            document.addGrid(b -> b
                .size(new RectangularCuboid<>(side, side, side))
                .spacing(new RectangularCuboid<>(spacing, spacing, spacing)));
        }
        RealNumber s = RealNumber.of(scale);
        RealNumber h = RealNumber.of(scale * proportion);
        // moved so that the point it turns around is in the middle
        FieldVector3<RealNumber, RealNumber> shift = (orientation == null ? middle : orientation.rotate(middle)).times(s).negation();
        switch (type) {
            case "SPHERE" -> document.addSphere(new LocatedSolid<>(new Sphere<>(s), shift, orientation), b -> b
                .axis(turnAxis).hiddenEdges(hidden).fill(color).period(turn).frames(FRAMES).circumscribedCuboid(cuboid).touchingPoints(touches));
            case "CYLINDER" -> document.addCylinder(new LocatedSolid<>(new Cylinder<>(s, h), shift, orientation), revolution(turnAxis, hidden, color, turn, sphere, cuboid, touches, around));
            case "CONE" -> document.addCone(new LocatedSolid<>(new Cone<>(s, h), shift, orientation), revolution(turnAxis, hidden, color, turn, sphere, cuboid, touches, around));
            case "CONICAL_FRUSTUM" -> document.addConicalFrustum(new LocatedSolid<>(conicalFrustum(s, h), shift, orientation), revolution(turnAxis, hidden, color, turn, sphere, cuboid, touches, around));
            default -> document.addPolyhedron(new LocatedSolid<>(polyhedron(type, s, h, n), shift, orientation), b -> b
                .axis(turnAxis).hiddenEdges(hidden).fill(color).period(turn).frames(FRAMES).circumscribedSphere(sphere).circumscribedCuboid(cuboid).touchingPoints(touches).turningPoint(around));
        }
        // end::solid[]
        if (Boolean.parseBoolean(info)) {
            // about the solid of size 1, which the height and the sides are relative to, and not about how large it is drawn
            // in a darker shade of the color of the solid, if it is filled
            document.addInfo(b -> b.shapes(List.of(LocatedSolid.atOrigin(unit, orientation))).period(turn).axis(turnAxis).frames(INFO_FRAMES).color(SVGInfo.colorFor(color)));
        }
        return marshal(document.buildDocument(), unit.centroid().abs().doubleValue() < CLOSE);
    }

    /**
     * Draws a figure in the plane, on a grid, with what is known about it. It is as large as fits: its
     * {@link Figure#circumscribedCircle() circumscribed circle} fills the height of the drawing.
     *
     * @param type                   the {@link Type#name() name} of a type with 2 {@link Type#dimensions()}
     * @param height                 the second radius of an ellipse relative to the first, or the height of a
     *                               rectangle relative to its width
     * @param sides                  the number of sides of a regular polygon
     * @param ratio                  the second ratio of the {@link Type#ratioLabel() type}, like the offset of the top
     *                               side of a parallelogram relative to its base, or empty for {@value #RATIO}
     * @param seed                   the seed of the random points, of a convex hull, or empty for 0
     * @param angle                  how far (in degrees) it is turned
     * @param fill                   the color to fill it with, like {@code #6699cc}, or empty not to fill it
     * @param opaque                 whether the fill is opaque, or else lets through what is behind it
     * @param period                 the number of seconds it takes to turn around once, or empty (or 0) to stand still
     * @param circumscribedCircle    whether to draw the smallest circle around it, {@code true} or {@code false}
     * @param circumscribedRectangle whether to draw the smallest upright rectangle around it
     * @param inscribedCircle        whether to draw the largest circle in it, for a regular polygon
     * @param firstVertex            whether a dot shows the first vertex of a polygon
     * @param touching               whether dots show where it touches the circle and the rectangle around it
     * @param info                   whether to write what it is in the corner, with its area, perimeter, ...
     * @param grid                   whether to draw a grid
     * @param turnAround             what it turns around if it turns, which is in the middle of the drawing:
     *                               {@code origin}, or empty for the origin without the figure moved, so that it fills
     *                               the drawing best when it stands still, or else its center of gravity
     * @return the SVG document, as a string
     */
    @GET
    @Path("figure")
    @Produces(SVG_MEDIA_TYPE)
    public static String figure(
        @QueryParam("type") String type,
        @QueryParam("height") String height,
        @QueryParam("ratio") String ratio,
        @QueryParam("sides") String sides,
        @QueryParam("seed") String seed,
        @QueryParam("angle") String angle,
        @QueryParam("fill") String fill,
        @QueryParam("opaque") String opaque,
        @QueryParam("period") String period,
        @QueryParam("circumscribedCircle") String circumscribedCircle,
        @QueryParam("circumscribedRectangle") String circumscribedRectangle,
        @QueryParam("inscribedCircle") String inscribedCircle,
        @QueryParam("firstVertex") String firstVertex,
        @QueryParam("touching") String touching,
        @QueryParam("info") String info,
        @QueryParam("grid") String grid,
        @QueryParam("turnAround") String turnAround) throws TransformerException {
        try (var reset = inDegrees()) {
            return drawFigure(type, height, ratio, sides, seed, angle, fill, opaque, period, circumscribedCircle, circumscribedRectangle, inscribedCircle, firstVertex, touching, info, grid, turnAround);
        }
    }

    private static String drawFigure(String type, String height, String ratio, String sides, String seed, String angle, String fill, String opaque, String period,
                                String circumscribedCircle, String circumscribedRectangle, String inscribedCircle, String firstVertex, String touching,
                                String info, String grid, String turnAround) throws TransformerException {
        double proportion = blank(height) ? 1 : Double.parseDouble(height.trim());
        RealNumber second = RealNumber.of(blank(ratio) ? RATIO : Double.parseDouble(ratio.trim()));
        String color = blank(fill) ? null : fill.trim();
        int n = blank(sides) ? 5 : Integer.parseInt(sides.trim());
        long randomSeed = blank(seed) ? 0 : Long.parseLong(seed.trim());
        // also parts of degrees, for a snapshot of a turning figure
        // a round figure is not turned: that would show nothing
        boolean round = ROUND.contains(type);
        Angle turned = blank(angle) || round ? Angle.ZERO : Angle.turns(RationalNumber.of(new BigDecimal(angle.trim())).dividedBy(360));
        Duration turn = round ? null : period(period);
        Figure<RealNumber, RealNumber> unitFigure = figure(type, RealNumber.of(1), RealNumber.of(proportion), second, n, randomSeed);
        LocatedFigure<RealNumber, RealNumber, Figure<RealNumber, RealNumber>> placed = LocatedFigure.atOrigin(unitFigure, turned);
        LocatedFigure<RealNumber, RealNumber, Circle<RealNumber, RealNumber>> unit = placed.circumscribedCircle();
        // null for the default, the centroid
        FieldVector2<RealNumber, RealNumber> around = "origin".equals(turnAround) || blank(turnAround) ? FieldVector2.origin(RealField.INSTANCE) : null;
        // the point it turns around, which is put in the middle
        FieldVector2<RealNumber, RealNumber> middle = placed.place(around == null ? unitFigure.centroid() : around);
        double scale = MARGIN * Math.min(SIZE.width().doubleValue(), SIZE.height().doubleValue()) / 2
            / (unit.location().minus(middle).abs().doubleValue() + unit.shape().radius().doubleValue());
        RealNumber s = RealNumber.of(scale);
        FieldVector2<RealNumber, RealNumber> shift = middle.times(s).negation();
        Double opacity = Boolean.parseBoolean(opaque) ? null : FILL_OPACITY;
        // a round figure is its own circumscribed circle
        boolean circle = Boolean.parseBoolean(circumscribedCircle) && !round;
        boolean rectangle = Boolean.parseBoolean(circumscribedRectangle);
        boolean dot = Boolean.parseBoolean(firstVertex);
        boolean touches = Boolean.parseBoolean(touching);
        // tag::figure[]
        var document = default2DDocument(RealField.INSTANCE)
            .withSize(new Rectangle<>(RealNumber.of(SIZE.width().doubleValue()), RealNumber.of(SIZE.height().doubleValue())))
            .withMetadata(metadata(unitFigure.getDescription()));
        if (Boolean.parseBoolean(grid)) {
            document.addGrid(b -> b.spacing(new Rectangle<>(RealNumber.of(10), RealNumber.of(10))));
        }
        if (Boolean.parseBoolean(info)) {
            // about the figure of size 1, which the height is relative to, and not about how large it is drawn
            // in a darker shade of the color of the figure, if it is filled
            document.addInfo(b -> b.shapes(List.of(placed)).period(turn).color(SVGInfo.colorFor(color)));
        }
        Figure<RealNumber, RealNumber> figure = unitFigure.times(s);
        if (figure instanceof Circle<RealNumber, RealNumber> c) {
            document.addCircle(c, b -> b.location(shift).angle(turned).circumscribedRectangle(rectangle).touchingPoints(touches).turningPoint(around).period(turn).fill(color).fillOpacity(opacity));
        } else if (figure instanceof Ellipse<RealNumber, RealNumber> ellipse) {
            document.addEllipse(ellipse, b -> b.location(shift).angle(turned).circumscribedCircle(circle).circumscribedRectangle(rectangle).touchingPoints(touches).turningPoint(around).period(turn).fill(color).fillOpacity(opacity));
        } else if (figure instanceof RegularPolygon<RealNumber, RealNumber> polygon) {
            document.addRegularPolygon(polygon, b -> b.location(shift).angle(turned)
                .circumscribedCircle(circle).circumscribedRectangle(rectangle).inscribedCircle(Boolean.parseBoolean(inscribedCircle)).firstVertex(dot).touchingPoints(touches).turningPoint(around).period(turn).fill(color).fillOpacity(opacity));
        } else if (figure instanceof OutlinedFigure<RealNumber, RealNumber> outlined) {
            document.addOutlinedFigure(outlined, b -> b.location(shift).angle(turned).circumscribedCircle(circle).circumscribedRectangle(rectangle).touchingPoints(touches).turningPoint(around).period(turn).fill(color).fillOpacity(opacity));
        } else {
            document.addPolygon((Polygon<RealNumber, RealNumber>) figure, b -> b.location(shift).angle(turned).circumscribedCircle(circle).circumscribedRectangle(rectangle).firstVertex(dot).touchingPoints(touches).turningPoint(around).period(turn).fill(color).fillOpacity(opacity));
        }
        // end::figure[]
        return marshal(document.buildDocument(), unitFigure.centroid().abs().doubleValue() < CLOSE);
    }

    /**
     * How close, relative to the size of the unit shape, its center of gravity must be to its origin to be the same
     * point. Our choice, for rounding.
     */
    static final double CLOSE = 1e-9;

    /**
     * The document as a string. Whether turning around the origin is the same as around the center of gravity is set
     * on it, as {@code data-centroid-at-origin}, so that the choice between them need only be offered if it is not.
     */
    private static String marshal(org.w3c.dom.Document document, boolean centroidAtOrigin) throws TransformerException {
        document.getDocumentElement().setAttribute("data-centroid-at-origin", String.valueOf(centroidAtOrigin));
        StringWriter writer = new StringWriter();
        SVG.marshal(document, new StreamResult(writer));
        return writer.toString();
    }

    /**
     * How far the solid can reach from the point it turns around: the distance of the center of its circumscribed
     * sphere to that, plus its radius.
     */
    static double reach(LocatedSolid<RealNumber, RealNumber, Sphere<RealNumber, RealNumber>> sphere, FieldVector3<RealNumber, RealNumber> around) {
        return sphere.location().minus(around).abs().doubleValue() + sphere.shape().radius().doubleValue();
    }

    /**
     * The radius of a sphere at the origin of which the projection fills the height of the drawing (less a margin for
     * the lines): seen from the eye at distance {@code D}, a sphere with radius {@code r} looks like a circle with
     * radius {@code r D / √(D² - r²)}. Calculated by us.
     */
    static double fittingRadius(double eye) {
        double target = MARGIN * Math.min(SIZE.width().doubleValue(), SIZE.height().doubleValue()) / 2;
        return target * eye / Math.sqrt(eye * eye + target * target);
    }

    /**
     * Three numbers, like {@code 1, 2, 0}, or the default if empty.
     */
    static double[] vector(String text, String defaultValue, String name) {
        String[] parts = (blank(text) ? defaultValue : text).trim().split("[\\s,;]+");
        if (parts.length != 3) {
            throw new IllegalArgumentException(name + " needs three numbers, x, y and z, like " + defaultValue + ", but is '" + text + "'");
        }
        double[] result = new double[3];
        for (int i = 0; i < 3; i++) {
            result[i] = Double.parseDouble(parts[i]);
        }
        return result;
    }

    /**
     * Like {@link #vector}, but it must not be zero, since it is a direction.
     */
    static FieldVector3<RealNumber, RealNumber> direction(String text, String defaultValue, String name) {
        double[] v = vector(text, defaultValue, name);
        if (dot(v, v) == 0) {
            throw new IllegalArgumentException(name + " has no direction: " + text);
        }
        return real(v);
    }

    private static FieldVector3<RealNumber, RealNumber> real(double[] v) {
        return FieldVector3.of(RealNumber.of(v[0]), RealNumber.of(v[1]), RealNumber.of(v[2]));
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }



    static Solid<RealNumber, RealNumber> solid(String type, RealNumber size, RealNumber height, int sides) {
        return switch (type) {
            case "SPHERE" -> new Sphere<>(size);
            case "CYLINDER" -> new Cylinder<>(size, height);
            case "CONE" -> new Cone<>(size, height);
            case "CONICAL_FRUSTUM" -> conicalFrustum(size, height);
            default -> polyhedron(type, size, height, sides);
        };
    }

    /**
     * What the drawing says about itself: its title, and that it comes from this demo. The page replaces the source by
     * its own address when the drawing is downloaded, so that it leads back to this very shape.
     */
    static SVGMetadata metadata(Description description) {
        return SVGMetadata.EMPTY.withTitle(description.text()).withSource(SVGMetadata.DEMO);
    }

    /**
     * A frustum of a cone, of which the top is half as wide as the base.
     */
    static ConicalFrustum<RealNumber, RealNumber> conicalFrustum(RealNumber radius, RealNumber height) {
        return new ConicalFrustum<>(radius, radius.dividedBy(2), height);
    }

    /**
     * The default of the second ratio of a figure: e.g. the top side of a parallelogram is shifted half its base. Our
     * choice.
     */
    static final double RATIO = 0.5;

    /**
     * The figures that look the same however they are turned.
     */
    static final Set<String> ROUND = Set.of("CIRCLE", "ANNULUS");

    /**
     * How opaque a figure in the plane is filled: only a little, so that the grid still shows through it, and it is
     * still seen what is part of it. Our choice.
     */
    static final double FILL_OPACITY = 0.2;

    static Figure<RealNumber, RealNumber> figure(String type, RealNumber size, RealNumber height, RealNumber ratio, int sides, long seed) {
        return switch (type) {
            case "CIRCLE" -> new Circle<>(size);
            case "ELLIPSE" -> new Ellipse<>(size, height);
            case "RECTANGLE" -> new Rectangle<>(size, height);
            case "REGULAR_POLYGON" -> new RegularPolygon<>(sides, size);
            case "STAR_POLYGON" -> new StarPolygon<>(sides, starStep(sides), size);
            // the top above a point of the base (or of its extension): from there, the sides follow by Pythagoras
            case "TRIANGLE" -> new Triangle<>(
                size.times(height.sqr().plus(ratio.minus(1).sqr()).sqrt()),
                size.times(height.sqr().plus(ratio.sqr()).sqrt()),
                size);
            case "PARALLELOGRAM" -> new Parallelogram<>(size, height.times(size), ratio.times(size));
            case "RHOMBUS" -> new Rhombus<>(size, height.times(size));
            case "TRAPEZOID" -> Trapezoid.isosceles(size, ratio.times(size), height.times(size));
            case "KITE" -> new Kite<>(ratio.times(size), height.times(size), size);
            case "CONVEX_POLYGON" -> convexPolygon(sides, seed, size);
            case "ANNULUS" -> new Annulus<>(size.times(height.plus(1)), size);
            case "CIRCULAR_SECTOR" -> new CircularSector<>(size, radians(height));
            case "CIRCULAR_SEGMENT" -> new CircularSegment<>(size, radians(height));
            case "STADIUM" -> new Stadium<>(size, height.times(size));
            case "REULEAUX_TRIANGLE" -> new ReuleauxTriangle<>(size);
            default -> throw new IllegalArgumentException("Not a figure in the plane: " + type);
        };
    }

    /**
     * Angles are written in degrees here, like they are chosen: e.g. how far a figure is turned, in its info.
     */
    static ConfigurationService.Reset inDegrees() {
        return ConfigurationService.setConfiguration(b -> b.configure(AngleConfiguration.class, c -> c.withUnit(AngleConfiguration.Unit.DEGREES)));
    }

    /**
     * How long a turn takes, from a number of seconds, or {@code null} to stand still.
     */
    static Duration period(String seconds) {
        return blank(seconds) || Double.parseDouble(seconds.trim()) <= 0 ? null : Duration.ofMillis(Math.round(Double.parseDouble(seconds.trim()) * 1000));
    }

    /**
     * The largest step {@code m} for a regular star polygon <code>{n/m}</code>: less than half of {@code n}, and without
     * common divisor. For 3, 4 and 6 points that is 1: a regular polygon.
     */
    static int starStep(int n) {
        for (int m = (n - 1) / 2; m > 1; m--) {
            if (BigInteger.valueOf(n).gcd(BigInteger.valueOf(m)).intValue() == 1) {
                return m;
            }
        }
        return 1;
    }

    /**
     * The convex hull of a number of random points, in a square with sides twice the size. The same ones each time for
     * the same seed.
     */
    static ConvexPolygon<RealNumber, RealNumber> convexPolygon(int points, long seed, RealNumber size) {
        Random random = new Random(seed);
        List<FieldVector2<RealNumber, RealNumber>> list = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            list.add(FieldVector2.of(size.times(random.nextDouble() * 2 - 1), size.times(random.nextDouble() * 2 - 1)));
        }
        return new ConvexPolygon<>(list);
    }

    /**
     * An angle in radians, as a fraction of a turn.
     *
     * @throws IllegalArgumentException if it is not less than a whole turn
     */
    static Angle radians(RealNumber radians) {
        double turns = radians.doubleValue() / (2 * Math.PI);
        if (turns <= 0 || turns >= 1) {
            throw new IllegalArgumentException("The arc must be shorter than the whole circle: less than 2π times the radius, but is " + radians);
        }
        return Angle.turns(RationalNumber.of(BigDecimal.valueOf(turns)));
    }

    private static Consumer<SVGSolidOfRevolution.Builder<RealNumber, RealNumber>> revolution(
        FieldVector3<RealNumber, RealNumber> axis, SVGPolyhedron.HiddenEdges hidden, String color, Duration turn, boolean sphere, boolean cuboid,
        boolean touches, FieldVector3<RealNumber, RealNumber> around) {
        return b -> b.axis(axis).hiddenEdges(hidden).fill(color).period(turn).frames(FRAMES).rulings(12)
            .circumscribedSphere(sphere).circumscribedCuboid(cuboid).touchingPoints(touches).turningPoint(around);
    }

    static Polyhedron<RealNumber, RealNumber> polyhedron(String type, RealNumber size, RealNumber height, int sides) {
        return switch (type) {
            case "PRISM" -> new Prism<>(sides, size, height);
            case "ANTIPRISM" -> new Antiprism<>(sides, size);
            case "PYRAMID" -> new Pyramid<>(sides, size, height);
            case "BIPYRAMID" -> new Bipyramid<>(sides, size, height);
            case "TRAPEZOHEDRON" -> new Trapezohedron<>(sides, size);
            case "FRUSTUM" -> new Frustum<>(sides, size, size.dividedBy(2), height);
            default -> {
                for (PlatonicSolidEnum platonic : PlatonicSolidEnum.values()) {
                    if (platonic.name().equals(type)) {
                        yield new PlatonicSolid<>(platonic, size);
                    }
                }
                for (ArchimedeanSolidEnum archimedean : ArchimedeanSolidEnum.values()) {
                    if (archimedean.name().equals(type)) {
                        yield new ArchimedeanSolid<>(archimedean, size);
                    }
                }
                yield new CatalanSolid<>(CatalanSolidEnum.valueOf(type), size);
            }
        };
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}

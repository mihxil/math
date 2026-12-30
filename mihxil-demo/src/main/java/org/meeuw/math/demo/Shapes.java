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

import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.*;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.svg.*;
import org.meeuw.math.svg.dim2.SVGPolygon;
import org.meeuw.math.svg.dim2.SVGRegularPolygon;
import org.meeuw.math.svg.dim3.SVGPolyhedron;
import org.meeuw.math.svg.dim3.SVGSolidOfRevolution;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.configuration.AngleConfiguration;

import static org.meeuw.math.svg.SVGDocument.default2DDocument;
import static org.meeuw.math.svg.SVGDocument.default3DDocument;
import static org.meeuw.math.text.TextUtils.isBlank;

/**
 * Draws a figure in the plane, or a solid in space, as SVG, for the shapes demo: a type, chosen from {@link #types()},
 * and its parameters, all as strings, so that they can be passed straight from the form. It calculates with {@link RealNumber}s: exact numbers, like
 * rational numbers with big decimals, are many times slower, which matters in the browser.
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And a server ({@code mihxil-demo-server}) offers the same methods as a REST service. Both pass what to
 * draw as one string, a query like {@code type=CUBE&height=1.5&info=true}, of named {@link Parameters}: so a call stays
 * readable, and new parameters need no other changes than in the {@link Parameters}.
 *
 * @since 1.1
 */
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
     * The number of lines along the side of a cylinder, cone or conical frustum, which show it turn. Our choice.
     */
    static final int RULINGS = 12;

    private Shapes() {
    }

    /**
     * What to draw, and how: the parameters of {@link #svg(Parameters)} and {@link #figure(Parameters)}, by name. Some
     * are only for solids, some only for figures in the plane; the others ignore them. What is not given has its
     * default. Make them with the {@link #builder()}, or read them from a query, with {@link #parse(String)}.
     *
     * @param type                   the {@link Type#name() name} of a type
     * @param height                 for the types that have a height, how high they are relative to their edge or
     *                               radius; the second radius of an ellipse, or semi-axis of an ellipsoid, relative to the
     *                               first; the radius of the hole of a torus relative to that of its tube. Defaults to 1
     * @param ratio                  the second ratio of the {@link Type#ratioLabel() type}, like the offset of the top
     *                               side of a parallelogram relative to its base, or the third semi-axis of an ellipsoid
     *                               relative to the first. Defaults to {@value #RATIO}
     * @param sides                  the number of sides, for the shapes that have one, like prisms and regular polygons,
     *                               or the number of random points of a convex hull. Defaults to 5
     * @param seed                   the seed of the random points of a convex hull. Defaults to 0
     * @param angle                  how far (in degrees) it is turned: a solid around its {@link #axis}. Defaults to 0
     * @param hiddenEdges            how to draw what is behind a solid. Defaults to {@link SVGPolyhedron.HiddenEdges#DASHED}
     * @param fill                   the color to fill it with, like {@code #6699cc}, or {@code null} (the default) not to
     *                               fill it
     * @param opaque                 whether the fill of a figure is opaque, or else lets through what is behind it
     * @param period                 the number of seconds it takes to turn around once, or {@code null} (or 0) to stand
     *                               still
     * @param axis                   the axis a solid turns around, as {@code x, y, z}. Defaults to {@value #AXIS}
     * @param eye                    the distance of the eye, right in front of the middle of the drawing of a solid.
     *                               Defaults to {@value #EYE}
     * @param light                  the direction the light comes from, as {@code x, y, z}. Defaults to {@value #LIGHT}
     * @param lightColor             the color of the light, like {@code #ffcc88}, or {@code null} for white
     * @param info                   whether to write what it is in the corner, with its volume and surface area, or its
     *                               area and perimeter, ...
     * @param formulas               whether that info has the formulas too. See {@link #formulas(Parameters)} for them
     *                               apart
     * @param grid                   whether to draw a grid; for a solid on the back, the floor and the left side of the
     *                               space
     * @param circumscribedSphere    whether to draw the sphere around a solid
     * @param circumscribedCuboid    whether to draw the rectangular cuboid around a solid, upright
     * @param circumscribedCircle    whether to draw the smallest circle around a figure
     * @param circumscribedRectangle whether to draw the smallest upright rectangle around a figure
     * @param inscribedCircle        whether to draw the largest circle in a regular polygon
     * @param firstVertex            whether a dot shows the first vertex of a polygon
     * @param touching               whether dots show where it touches what is drawn around it
     * @param turnAround             what it turns around, which is in the middle of the drawing: {@code origin}, or
     *                               {@code null} for the origin without the shape moved, so that it fills the drawing best
     *                               when it stands still, or else ({@code centroid}) its center of gravity
     */
    @lombok.Builder
    public record Parameters(
        String type,
        Double height,
        Double ratio,
        Integer sides,
        Long seed,
        BigDecimal angle,
        SVGPolyhedron.HiddenEdges hiddenEdges,
        String fill,
        boolean opaque,
        Double period,
        String axis,
        Double eye,
        String light,
        String lightColor,
        boolean info,
        boolean formulas,
        boolean grid,
        boolean circumscribedSphere,
        boolean circumscribedCuboid,
        boolean circumscribedCircle,
        boolean circumscribedRectangle,
        boolean inscribedCircle,
        boolean firstVertex,
        boolean touching,
        String turnAround) {

        /**
         * Fills in the defaults of what is not given.
         */
        public Parameters {
            if (isBlank(type)) {
                throw new IllegalArgumentException("Which type of shape to draw is not given");
            }
            height = height == null ? 1.0 : height;
            ratio = ratio == null ? RATIO : ratio;
            sides = sides == null ? 5 : sides;
            seed = seed == null ? 0L : seed;
            angle = angle == null ? BigDecimal.ZERO : angle;
            hiddenEdges = hiddenEdges == null ? SVGPolyhedron.HiddenEdges.DASHED : hiddenEdges;
            fill = isBlank(fill) ? null : fill.trim();
            eye = eye == null ? EYE : eye;
            if (!(eye > 0)) {
                throw new IllegalArgumentException("The eye must be in front of the drawing, at a positive distance, but it is " + eye);
            }
            lightColor = isBlank(lightColor) ? null : lightColor.trim();
            turnAround = isBlank(turnAround) ? null : turnAround.trim();
        }

        /**
         * Reads them from a query, like {@code type=CUBE&height=1.5&info=true}, as a form sends it: the names and values
         * URL-encoded, separated by {@code &}. An empty value is the default, and a name without a value, like
         * {@code info}, is {@code true}.
         *
         * @throws IllegalArgumentException if a name is unknown, or a value is not what it should be
         */
        public static Parameters parse(String query) {
            Builder builder = builder();
            for (String pair : (query == null ? "" : query).split("&")) {
                if (pair.isEmpty()) {
                    continue;
                }
                int equals = pair.indexOf('=');
                String name = decode(equals < 0 ? pair : pair.substring(0, equals));
                String value = equals < 0 ? "true" : decode(pair.substring(equals + 1)).trim();
                if (value.isEmpty()) {
                    continue;
                }
                try {
                    set(builder, name, value);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("The " + name + " must be a number, but is '" + value + "'");
                }
            }
            return builder.build();
        }

        private static void set(Builder builder, String name, String value) {
            switch (name) {
                case "type" -> builder.type(value);
                case "height" -> builder.height(Double.parseDouble(value));
                case "ratio" -> builder.ratio(Double.parseDouble(value));
                case "sides" -> builder.sides(Integer.parseInt(value));
                case "seed" -> builder.seed(Long.parseLong(value));
                case "angle" -> builder.angle(new BigDecimal(value));
                case "hiddenEdges" -> builder.hiddenEdges(SVGPolyhedron.HiddenEdges.valueOf(value.toUpperCase(Locale.ROOT)));
                case "fill" -> builder.fill(value);
                case "opaque" -> builder.opaque(Boolean.parseBoolean(value));
                case "period" -> builder.period(Double.parseDouble(value));
                case "axis" -> builder.axis(value);
                case "eye" -> builder.eye(Double.parseDouble(value));
                case "light" -> builder.light(value);
                case "lightColor" -> builder.lightColor(value);
                case "info" -> builder.info(Boolean.parseBoolean(value));
                case "formulas" -> builder.formulas(Boolean.parseBoolean(value));
                case "grid" -> builder.grid(Boolean.parseBoolean(value));
                case "circumscribedSphere" -> builder.circumscribedSphere(Boolean.parseBoolean(value));
                case "circumscribedCuboid" -> builder.circumscribedCuboid(Boolean.parseBoolean(value));
                case "circumscribedCircle" -> builder.circumscribedCircle(Boolean.parseBoolean(value));
                case "circumscribedRectangle" -> builder.circumscribedRectangle(Boolean.parseBoolean(value));
                case "inscribedCircle" -> builder.inscribedCircle(Boolean.parseBoolean(value));
                case "firstVertex" -> builder.firstVertex(Boolean.parseBoolean(value));
                case "touching" -> builder.touching(Boolean.parseBoolean(value));
                case "turnAround" -> builder.turnAround(value);
                default -> throw new IllegalArgumentException("Unknown parameter '" + name + "'");
            }
        }

        private static String decode(String text) {
            return URLDecoder.decode(text, StandardCharsets.UTF_8);
        }

        /**
         * How long it takes to turn around once, or {@code null} if it stands still.
         */
        Duration turn() {
            return period == null || period <= 0 ? null : Duration.ofMillis(Math.round(period * 1000));
        }

        /**
         * The point it turns around, of the shape of size 1: the origin, or {@code null} for its center of gravity.
         */
        boolean aroundOrigin() {
            return turnAround == null || "origin".equals(turnAround);
        }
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
            return (dimensions == 2 ? figure(name, one, one, RealNumber.of(RATIO), 5, 0) : solid(name, one, one, RealNumber.of(RATIO), 5)).getDescription().links();
        }
    }

    /**
     * All types of shapes that can be drawn, as JSON.
     */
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
        result.add(new Type("ELLIPSOID", "Ellipsoid", "Round solids", 3, false, true, "Semi-axis b / a", false, "Semi-axis c / a", 0.1));
        result.add(new Type("TORUS", "Torus", "Round solids", 3, false, true, "Hole / tube radius"));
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
     * @param query the {@link Parameters}, as a query, like {@code type=CUBE&period=10&info=true}, see
     *              {@link Parameters#parse(String)}
     * @return the SVG document, as a string
     */
    public static String svg(String query) throws TransformerException {
        return svg(Parameters.parse(query));
    }

    /**
     * Draws the solid of the {@link Parameters#type() type}, as large as fits: its
     * {@link Solid#circumscribedSphere() circumscribed sphere} fills the height of the drawing, also when it is turned.
     *
     * @return the SVG document, as a string
     */
    public static String svg(Parameters parameters) throws TransformerException {
        try (var reset = AngleConfiguration.inDegrees()) {
            return drawSolid(parameters);
        }
    }

    private static String drawSolid(Parameters p) throws TransformerException {
        String type = p.type();
        // null for the default, the centroid
        FieldVector3<RealNumber, RealNumber> around = p.aroundOrigin() ? FieldVector3.origin(RealField.INSTANCE) : null;
        // a sphere is its own circumscribed sphere
        boolean sphere = p.circumscribedSphere() && !"SPHERE".equals(type);
        double proportion = p.height();
        double third = p.ratio();
        int n = p.sides();
        double startAngle = p.angle().doubleValue();
        String color = p.fill();
        Duration turn = p.turn();
        FieldVector3<RealNumber, RealNumber> turnAxis = direction(p.axis(), AXIS, "The axis");
        double distance = p.eye();

        // tag::solid[]
        var unit = solid(type, RealNumber.of(1), RealNumber.of(proportion), RealNumber.of(third), n);
        var document = default3DDocument(RealField.INSTANCE)
            .withSize(SIZE)
            .withMetadata(metadata(unit.getDescription()))
            .withProjection(new CentralProjection<>(FieldVector3.of(0, 0, distance)))
            .withLight(direction(p.light(), LIGHT, "The light"));
        if (p.lightColor() != null) {
            document = document.withLightColor(p.lightColor());
        }
        // the size that fills the drawing: as large as the unit solid fits
        // turned around the axis, it turns further from there
        Rotation<RealNumber> orientation = startAngle == 0 ? null : RotationGroup.of(RealField.INSTANCE).rotation(turnAxis, RealNumber.of(Math.toRadians(startAngle)));
        double fitting = fittingRadius(distance);
        // the point it turns around, of the unit solid, which is put in the middle
        FieldVector3<RealNumber, RealNumber> middle = around == null ? unit.centroid() : around;
        double scale = fitting / reach(unit.circumscribedSphere(), middle);
        if (p.grid()) {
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
        document.addSolid(new LocatedSolid<>(solid(type, s, h, RealNumber.of(scale * third), n), shift, orientation), b -> {
            b.axis(turnAxis)
                .hiddenEdges(p.hiddenEdges())
                .fill(color)
                .period(turn)
                .frames(FRAMES)
                .circumscribedSphere(sphere)
                .circumscribedCuboid(p.circumscribedCuboid())
                .touchingPoints(p.touching())
                .turningPoint(around);
            if (b instanceof SVGSolidOfRevolution.Builder<?, ?> revolution) {
                // lines along the side, which show it turn
                revolution.rulings(RULINGS);
            }
        });

        if (p.info()) {
            // about the solid of size 1, which the height and the sides are relative to, and not about how large it is drawn
            // in a darker shade of the color of the solid, if it is filled
            document.addInfo(b -> b
                .shapes(List.of(LocatedSolid.atOrigin(unit, orientation)))
                .period(turn)
                .axis(turnAxis)
                .frames(INFO_FRAMES)
                .formulas(p.formulas())
                .color(SVGInfo.colorFor(color)))
            ;
        }
        // end::solid[]
        return marshal(document.buildDocument(), unit.centroid().abs().doubleValue() < CLOSE);
    }

    /**
     * Draws a figure in the plane, with what is known about it.
     *
     * @param query the {@link Parameters}, as a query, like {@code type=TRIANGLE&height=0.75&grid=true}, see
     *              {@link Parameters#parse(String)}
     * @return the SVG document, as a string
     */
    public static String figure(String query) throws TransformerException {
        return figure(Parameters.parse(query));
    }

    /**
     * Draws a figure in the plane, of a {@link Parameters#type() type} with 2 {@link Type#dimensions()}, with what is
     * known about it. It is as large as fits: its {@link Figure#circumscribedCircle() circumscribed circle} fills the
     * height of the drawing.
     *
     * @return the SVG document, as a string
     */
    public static String figure(Parameters parameters) throws TransformerException {
        try (var reset = AngleConfiguration.inDegrees()) {
            return drawFigure(parameters);
        }
    }

    private static String drawFigure(Parameters p) throws TransformerException {
        String type = p.type();
        double proportion = p.height();
        RealNumber second = RealNumber.of(p.ratio());
        String color = p.fill();
        int n = p.sides();
        long randomSeed = p.seed();
        // also parts of degrees, for a snapshot of a turning figure
        // a round figure is not turned: that would show nothing
        boolean round = ROUND.contains(type);
        Angle turned = round ? Angle.ZERO : Angle.turns(RationalNumber.of(p.angle()).dividedBy(360));
        Duration turn = round ? null : p.turn();
        Figure<RealNumber, RealNumber> unitFigure = figure(type, RealNumber.of(1), RealNumber.of(proportion), second, n, randomSeed);
        LocatedFigure<RealNumber, RealNumber, Figure<RealNumber, RealNumber>> placed = LocatedFigure.atOrigin(unitFigure, turned);
        LocatedFigure<RealNumber, RealNumber, Circle<RealNumber, RealNumber>> unit = placed.circumscribedCircle();
        // null for the default, the centroid
        FieldVector2<RealNumber, RealNumber> around = p.aroundOrigin() ? FieldVector2.origin(RealField.INSTANCE) : null;
        // the point it turns around, which is put in the middle
        FieldVector2<RealNumber, RealNumber> middle = placed.place(around == null ? unitFigure.centroid() : around);
        double scale = MARGIN * Math.min(SIZE.width().doubleValue(), SIZE.height().doubleValue()) / 2
            / (unit.location().minus(middle).abs().doubleValue() + unit.shape().radius().doubleValue());
        RealNumber s = RealNumber.of(scale);
        FieldVector2<RealNumber, RealNumber> shift = middle.times(s).negation();
        Double opacity = p.opaque() ? null : FILL_OPACITY;
        // a round figure is its own circumscribed circle
        boolean circle = p.circumscribedCircle() && !round;
        // tag::figure[]
        var document = default2DDocument(RealField.INSTANCE)
            .withSize(new Rectangle<>(RealNumber.of(SIZE.width().doubleValue()), RealNumber.of(SIZE.height().doubleValue())))
            .withMetadata(metadata(unitFigure.getDescription()));
        if (p.grid()) {
            document.addGrid(b -> b.spacing(new Rectangle<>(RealNumber.of(10), RealNumber.of(10))));
        }
        if (p.info()) {
            // about the figure of size 1, which the height is relative to, and not about how large it is drawn
            // in a darker shade of the color of the figure, if it is filled
            document.addInfo(b -> b.shapes(List.of(placed)).period(turn).formulas(p.formulas()).color(SVGInfo.colorFor(color)));
        }
        document.addFigure(unitFigure.times(s), b -> {
            b.location(shift)
                .angle(turned)
                .circumscribedCircle(circle)
                .circumscribedRectangle(p.circumscribedRectangle())
                .touchingPoints(p.touching())
                .turningPoint(around)
                .period(turn)
                .fill(color)
                .fillOpacity(opacity);
            if (b instanceof SVGRegularPolygon.RegularPolygonBuilder<?, ?> polygon) {
                polygon.inscribedCircle(p.inscribedCircle())
                    .firstVertex(p.firstVertex());
            } else if (b instanceof SVGPolygon.Builder<?, ?, ?> polygon) {
                polygon.firstVertex(p.firstVertex());
            }
        });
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
        String[] parts = (isBlank(text) ? defaultValue : text).trim().split("[\\s,;]+");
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
        FieldVector3<RealNumber, RealNumber> direction = FieldVector3.of(v[0], v[1], v[2]);
        if (direction.isZero()) {
            throw new IllegalArgumentException(name + " has no direction: " + text);
        }
        return direction;
    }



    /**
     * The formulas of what is known about a shape of the type, of size 1, like it is drawn by {@link #figure} and
     * {@link #svg}: to show them apart from the drawing, where they take a lot of room.
     *
     * @param query the {@link Parameters}, as a query, see {@link Parameters#parse(String)}: of which only the type,
     *              height, ratio, sides and seed matter
     * @return XHTML, with the formulas in MathML; an empty {@code div} if there are none
     */
    public static String formulas(String query) {
        return formulas(Parameters.parse(query));
    }

    /**
     * The formulas of what is known about a shape of the type, of size 1, like it is drawn by {@link #figure} and
     * {@link #svg}: to show them apart from the drawing, where they take a lot of room. Of the parameters only the type,
     * height, ratio, sides and seed matter.
     *
     * @return XHTML, with the formulas in MathML; an empty {@code div} if there are none
     */
    public static String formulas(Parameters p) {
        try (var reset = AngleConfiguration.inDegrees()) {
            RealNumber one = RealNumber.of(1);
            RealNumber proportion = RealNumber.of(p.height());
            RealNumber ratio = RealNumber.of(p.ratio());
            boolean flat = typeList().stream().anyMatch(t -> t.name().equals(p.type()) && t.dimensions() == 2);
            return SVGInfo.formulasXhtml(flat
                ? figure(p.type(), one, proportion, ratio, p.sides(), p.seed())
                : solid(p.type(), one, proportion, ratio, p.sides()));
        }
    }

    /**
     * @param third the third size, of those that have one, like the third semi-axis of an ellipsoid
     */
    static Solid<RealNumber, RealNumber> solid(String type, RealNumber size, RealNumber height, RealNumber third, int sides) {
        return switch (type) {
            case "SPHERE" -> new Sphere<>(size);
            case "ELLIPSOID" -> new Ellipsoid<>(size, height, third);
            // the height is the radius of the hole, so that any positive one gives a ring torus
            case "TORUS" -> new Torus<>(size.plus(height), size);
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
            case "CIRCULAR_SECTOR" -> new CircularSector<>(size, Angle.radians(height));
            case "CIRCULAR_SEGMENT" -> new CircularSegment<>(size, Angle.radians(height));
            case "STADIUM" -> new Stadium<>(size, height.times(size));
            case "REULEAUX_TRIANGLE" -> new ReuleauxTriangle<>(size);
            default -> throw new IllegalArgumentException("Not a figure in the plane: " + type);
        };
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
}

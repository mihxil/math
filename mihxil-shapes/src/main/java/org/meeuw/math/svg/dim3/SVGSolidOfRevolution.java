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
package org.meeuw.math.svg.dim3;

import java.time.Duration;
import java.util.function.Consumer;
import java.util.*;
import java.util.function.UnaryOperator;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;
import static org.meeuw.math.svg.dim3.Drawing.*;

/**
 * Draws a {@link Cylinder}, a {@link Cone} or a {@link ConicalFrustum}: solids made by turning a line around an axis.
 * Like the {@link SVGPolyhedron polyhedra} they stand upright, and can be turned around an {@link #axis}, or slowly
 * turn.
 * <p>
 * Drawn are the circles of the base (and of the top, unless it is a cone), the outline of the side (the two lines along it
 * that the lines of sight touch), and a number of {@link #rulings}: lines along the side. The part of a circle that is
 * seen is where the side turns to the viewer, and if the circle's flat face turns to the viewer, the rest of it too.
 * What is behind the solid is drawn as {@link #hiddenEdges} says, and everything fades with depth like the edges of a
 * polyhedron. With a {@link #fill} color the faces are filled, the side shaded in strips, between every two of its
 * {@link #points}, each by a gradient across it: it is equally bright along its rulings, also those of a cone, which meet
 * at its apex.
 * <p>
 * When it stands still, the solid hides other solids, and is hidden by them, like a polyhedron.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Solid_of_revolution">Wikipedia: Solid of revolution</a>
 * @see <a href="https://en.wikipedia.org/wiki/Ruled_surface">Wikipedia: Ruled surface</a>
 * @since 1.1
 */
@lombok.Builder
public class SVGSolidOfRevolution<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVGSolidGroup<E, C> {

    /**
     * Settings for only solids of revolution (cylinders, cones and conical frusta), to pass to
     * {@link SVGSolidsDocument#addSolid}: they are ignored for any other kind.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Consumer<SVGSolidBuilder<E, C, ?>> settings(
        Consumer<Builder<E, C>> settings) {
        return builder -> {
            if (builder instanceof Builder<?, ?>) {
                settings.accept((Builder<E, C>) builder);
            }
        };
    }

    /**
     * Completed by lombok. It has the settings that all solids have, so that they can be set for any solid, see
     * {@link SVGSolidsDocument#addSolid}.
     *
     * @since 1.1
     */
    public static class Builder<
        E extends ScalarFieldElement<E, C>,
        C extends CompleteScalarFieldElement<C>> implements SVGSolidBuilder<E, C, Builder<E, C>> {
    }


    /**
     * The number of faces of the polyhedron that stands in for the solid when it hides others.
     */
    private static final int OCCLUDER_SIDES = 72;

    /**
     * A {@link Cylinder}, a {@link Cone} or a {@link ConicalFrustum}, located in space.
     */
    private final LocatedSolid<E, C, ? extends Solid<E, C>> solid;

    /**
     * The number of lines along the side, evenly around the axis. Defaults to 0.
     */
    private final int rulings;

    /**
     * The number of points of each circle (or arc of it). Defaults to 24.
     */
    @lombok.Builder.Default
    private final int points = 24;

    /**
     * How to draw what is behind the solid. Defaults to {@link SVGPolyhedron.HiddenEdges#DASHED}.
     */
    @lombok.Builder.Default
    private final SVGPolyhedron.HiddenEdges hiddenEdges = SVGPolyhedron.HiddenEdges.DASHED;

    /**
     * The opacity of the farthest parts. Defaults to 0.2, our choice: clearly lighter than the front, but still easy to follow.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.2;

    /**
     * The color to fill the faces with, any SVG color, like {@code #6699cc}, or {@code null} (the default) not to fill them.
     * It is set once, on the group of the solid (as its {@code fill}), and the faces inherit it, with their shading
     * laid over them. So it can be changed afterwards, e.g. with CSS, without calculating anything again.
     */
    private final String fill;

    /**
     * The opacity of the fill. Defaults to 0.6, but the fill is opaque if what is behind is {@link SVGPolyhedron.HiddenEdges#HIDDEN}.
     */
    @lombok.Builder.Default
    private final double fillOpacity = 0.6;

    /**
     * Whether the fill is shaded. Defaults to {@code true}.
     */
    @lombok.Builder.Default
    private final boolean shaded = true;

    /**
     * Whether to draw the sphere around the solid, see {@link LocatedSolid#circumscribedSphere()}.
     *
     * @since 1.1
     */
    private final boolean circumscribedSphere;

    /**
     * Whether to draw the rectangular cuboid around the solid, with its sides parallel to the axes, see
     * {@link LocatedSolid#circumscribedCuboid()}. When the solid turns, it changes with it.
     *
     * @since 1.1
     */
    private final boolean circumscribedCuboid;

    /**
     * Whether to draw dots where the solid touches its circumscribed sphere and cuboid, if they are drawn: in front of
     * the solid, or behind it.
     *
     * @since 1.1
     */
    private final boolean touchingPoints;

    /**
     * The point of the solid, given around its own origin, that the {@link #axis} goes through when it turns: it stays
     * where it is. If {@code null}, its {@link Solid#centroid() centroid}, as a solid that is free turns.
     *
     * @since 1.1
     */
    private final FieldVector3<C, C> turningPoint;

    /**
     * The direction of the axis to turn around, through the {@link #turningPoint}. Defaults to the
     * y-axis, which is the axis of the solid itself, if it is not turned. It turns from its
     * {@link LocatedSolid#orientation() orientation}.
     */
    private final FieldVector3<E, C> axis;

    /**
     * If not {@code null}, the solid turns around the {@link #axis} once in this time.
     */
    private final Duration period;

    /**
     * The number of positions per turn. Defaults to 72.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    /**
     * A line to draw, in space.
     *
     * @param seen positive if it is not behind the solid. While turning, it is hidden from the moment this changes
     *             sign on, also between frames.
     */
    private record Line(List<double[]> points, double seen) {
        boolean hidden() {
            return !(seen > 0);
        }
    }

    /**
     * A face to fill: its outline in space, and the brightness at each point of it: a gradient from {@code from} to
     * {@code to}, with the {@code stops} (offset, brightness) along it. If {@code along} is given, the brightness is
     * the same along the line from {@code from} to it (a ruling of the side), so the gradient goes perpendicular to
     * that. The side is shaded in {@code strips}, one between every two points of its arc, as no single gradient can
     * shade a cone: its brightness is the same along the lines to its apex, which are not parallel. Only the strips are
     * shaded then, and the face is only filled.
     */
    private record Face(List<double[]> outline, double[] from, double[] to, double[] along, List<double[]> stops, double facing, List<Face> strips) {
        /**
         * Whether it is turned towards the viewer: {@code facing} is positive.
         */
        boolean front() {
            return facing > 0;
        }
    }

    /**
     * Everything at one position. The same lines and faces in every frame, so that they can be animated.
     */
    private record Frame(List<Line> lines, List<Face> faces) {
    }

    /**
     * The solid turned and placed in space, in doubles.
     */
    private record Placed(double[] bottom, double[] top, double[] up, double[] u, double[] v, double bottomRadius,
                          double topRadius, double height) {

        double[] at(double[] center, double radius, double theta) {
            double c = Math.cos(theta) * radius;
            double s = Math.sin(theta) * radius;
            return new double[]{
                center[0] + c * u[0] + s * v[0],
                center[1] + c * u[1] + s * v[1],
                center[2] + c * u[2] + s * v[2]};
        }

        double[] radial(double theta) {
            return at(new double[3], 1, theta);
        }

        /**
         * The normal of the side (not of length 1), at the line along it at {@code theta}.
         */
        double[] sideNormal(double theta) {
            double[] radial = radial(theta);
            double slope = bottomRadius - topRadius;
            return new double[]{
                height * radial[0] + slope * up[0],
                height * radial[1] + slope * up[1],
                height * radial[2] + slope * up[2]};
        }
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(solid.toString()));
        color(g, fill);
        Element behind = Circumscribed.behind(g);
        if (frames < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + frames);
        }
        Projection<C, C> projection = svgDocument.projection();
        double[] light = svgDocument.lightDirection();
        int count = period == null ? 1 : frames;
        List<Frame> frameList = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            frameList.add(frame(placed(2 * Math.PI * f / count), projection, light));
        }
        List<Occluder> occluders = period == null ? svgDocument.occluders(this) : List.of();
        String stroke = svgDocument.stroke();
        // as for polyhedra: the back faces, the lines behind the front faces, the front faces, the other lines
        faces(g, frameList, false, projection, svgDocument.shade());
        lines(g, frameList, true, projection, occluders, stroke);
        faces(g, frameList, true, projection, svgDocument.shade());
        lines(g, frameList, false, projection, occluders, stroke);
        Circumscribed.draw(svgDocument, behind, g, solid, circumscribedSphere, circumscribedCuboid, touchingPoints, axis == null ? null : axis.complete(), turningPoint, period, frames);
    }

    /**
     * Draws the lines that are behind the solid ({@code back}), or those that aren't. When turning, a line that is
     * sometimes behind the solid and sometimes not is drawn twice, each visible when it should be.
     */
    private void lines(Element g, List<Frame> frameList, boolean back, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        if (back && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
            return;
        }
        int lineCount = frameList.get(0).lines().size();
        for (int l = 0; l < lineCount; l++) {
            int index = l;
            List<Line> lines = frameList.stream().map(f -> f.lines().get(index)).toList();
            if (frameList.size() == 1) {
                Line line = lines.get(0);
                if (line.hidden() != back) {
                    continue;
                }
                List<double[]> linePoints = occluders.isEmpty() ? line.points() : densify(line.points());
                for (List<double[]> part : split(linePoints, occluders, line.hidden())) {
                    boolean hidden = line.hidden() || occluders.stream().anyMatch(o -> o.hides(middle(part)));
                    if (hidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                        continue;
                    }
                    polyline(g, part, projection, stroke, opacity(part), hidden);
                }
                continue;
            }
            if (lines.stream().noneMatch(line -> line.hidden() == back)) {
                continue;
            }
            Element polyline = polyline(g, lines.get(0).points(), projection, stroke, opacity(lines.get(0).points()), back);
            animate(polyline, "points", lines.stream().map(line -> points(line.points(), projection, one())).toList());
            animate(polyline, "stroke-opacity", lines.stream().map(line -> format(opacity(line.points()), 2)).toList());
            // behind the solid while 'seen' is not positive
            discreteBySign(polyline, "visibility", lines.stream().map(Line::seen).toList(),
                back ? "hidden" : "visible", back ? "visible" : "hidden", period);
        }
    }

    /**
     * Adds an animation, if the values change.
     */
    private void animate(Element element, String attribute, List<String> values) {
        if (values.stream().distinct().count() > 1) {
            Drawing.animate(element, attribute, values, period, false);
        }
    }

    private Element polyline(Element g, List<double[]> points3, Projection<C, C> projection, String stroke, double opacity, boolean hidden) {
        Element polyline = createElement(g.getOwnerDocument(), "polyline");
        polyline.setAttribute("points", points(points3, projection, one()));
        polyline.setAttribute("fill", "none");
        polyline.setAttribute("stroke", stroke);
        polyline.setAttribute("stroke-width", "1");
        polyline.setAttribute("stroke-opacity", format(opacity, 2));
        if (points3.size() == 2) {
            // a straight line on the side, of which the ends stay where they are on the solid
            pathLength(polyline, points3);
        }
        if (hidden) {
            switch (hiddenEdges) {
                case DASHED -> polyline.setAttribute("stroke-dasharray", "3,2");
                case DOTTED -> polyline.setAttribute("stroke-dasharray", "1,2");
                default -> { }
            }
        }
        if (!polyline.hasAttribute("stroke-dasharray")) {
            Drawing.roundEnds(polyline);
        }
        g.appendChild(polyline);
        return polyline;
    }

    /**
     * Fills the faces turned to the viewer ({@code front}), or those that aren't.
     */
    private void faces(Element g, List<Frame> frameList, boolean front, Projection<C, C> projection, Shade shade) {
        if (fill == null) {
            return;
        }
        int faceCount = frameList.get(0).faces().size();
        for (int i = 0; i < faceCount; i++) {
            int index = i;
            List<Face> faces = frameList.stream().map(f -> f.faces().get(index)).toList();
            if (faces.stream().noneMatch(face -> face.front() == front)) {
                continue;
            }
            // the face in the color of the solid, inherited from its group, and the shading over it
            Element group = faceGroup(g, hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN ? 1 : fillOpacity);
            Element polygon = createElement(g.getOwnerDocument(), "polygon");
            polygon.setAttribute("points", points(faces.get(0).outline(), projection, one()));
            polygon.setAttribute("stroke", "none");
            if (frameList.size() > 1) {
                animate(polygon, "points", faces.stream().map(face -> points(face.outline(), projection, one())).toList());
                discreteBySign(group, "visibility", faces.stream().map(Face::facing).toList(),
                    front ? "visible" : "hidden", front ? "hidden" : "visible", period);
            }
            group.appendChild(polygon);
            if (shaded) {
                int stripCount = faces.get(0).strips().size();
                if (stripCount == 0) {
                    shadow(g, group, polygon, faces, projection, shade);
                } else {
                    for (int s = 0; s < stripCount; s++) {
                        int strip = s;
                        List<Face> strips = faces.stream().map(face -> face.strips().get(strip)).toList();
                        Element stripPolygon = createElement(g.getOwnerDocument(), "polygon");
                        stripPolygon.setAttribute("points", points(strips.get(0).outline(), projection, one()));
                        stripPolygon.setAttribute("stroke", "none");
                        if (frameList.size() > 1) {
                            animate(stripPolygon, "points", strips.stream().map(face -> points(face.outline(), projection, one())).toList());
                        }
                        shadow(g, group, stripPolygon, strips, projection, shade);
                    }
                }
            }
        }
    }

    /**
     * Adds the shading layer to the group of a face: the polygon, with the {@link #gradient}.
     */
    private void shadow(Element g, Element group, Element polygon, List<Face> faces, Projection<C, C> projection, Shade shade) {
        Element shadow = (Element) polygon.cloneNode(true);
        gradient(g, shadow, faces, projection, shade);
        group.appendChild(shadow);
        shade.blend(shadow);
    }

    /**
     * Fills the polygon with the shading along the face: a gradient as the light {@link Shade shades} it, e.g. of
     * {@link Drawing#SHADOW}, more opaque where the face is darker.
     */
    private void gradient(Element g, Element polygon, List<Face> faces, Projection<C, C> projection, Shade shade) {
        Element gradient = createElement(g.getOwnerDocument(), "linearGradient");
        String id = "shade-" + (g.getOwnerDocument().getElementsByTagName("linearGradient").getLength()
            + g.getElementsByTagName("linearGradient").getLength());
        gradient.setAttribute("id", id);
        gradient.setAttribute("gradientUnits", "userSpaceOnUse");
        String[] attributes = {"x1", "y1", "x2", "y2"};
        for (int a = 0; a < attributes.length; a++) {
            int index = a;
            List<String> values = faces.stream().map(face -> {
                double[] p = index < 2 ? project(face.from(), projection, one()) : gradientEnd(face, projection);
                return SVG3DGroup.coordinate(p[index % 2]);
            }).toList();
            gradient.setAttribute(attributes[a], values.get(0));
            if (faces.size() > 1) {
                animate(gradient, attributes[a], values);
            }
        }
        int stopCount = faces.get(0).stops().size();
        for (int s = 0; s < stopCount; s++) {
            int index = s;
            Element stop = createElement(g.getOwnerDocument(), "stop");
            List<String> offsets = faces.stream().map(face -> format(face.stops().get(index)[0], 4)).toList();
            List<String> values = faces.stream().map(face -> shade.value(face.stops().get(index)[1])).toList();
            stop.setAttribute("offset", offsets.get(0));
            shade.shade(stop, true, faces.get(0).stops().get(index)[1]);
            if (faces.size() > 1) {
                animate(stop, "offset", offsets);
                animate(stop, shade.attribute(true), values);
            }
            gradient.appendChild(stop);
        }
        defs(g).appendChild(gradient);
        polygon.setAttribute("fill", "url(#" + id + ")");
    }

    /**
     * Where the gradient of a face ends, on the paper: at {@code to}, or, if the brightness is the same along a line,
     * as far from that line as {@code to}, straight from {@code from}.
     */
    private double[] gradientEnd(Face face, Projection<C, C> projection) {
        double[] to = project(face.to(), projection, one());
        if (face.along() == null) {
            return to;
        }
        double[] from = project(face.from(), projection, one());
        double[] along = project(face.along(), projection, one());
        double[] line = {along[0] - from[0], along[1] - from[1]};
        double length2 = line[0] * line[0] + line[1] * line[1];
        if (length2 < 1e-12) {
            return to;
        }
        double[] d = {to[0] - from[0], to[1] - from[1]};
        double t = (d[0] * line[0] + d[1] * line[1]) / length2;
        return new double[]{to[0] - t * line[0], to[1] - t * line[1]};
    }

    /**
     * Calculates what to draw at one position.
     */
    private Frame frame(Placed placed, Projection<C, C> projection, double[] light) {
        double[] eye = eye(projection);
        double[] w = eye != null ? minus(eye, placed.bottom()) : doubles(projection.towardsViewer(solid.location().complete()));
        // where the side turns to the viewer: h (radial·w) + (rb - rt)(up·w) [- h rb, if central] > 0
        double h = placed.height();
        double a = h * dot(placed.u(), w);
        double b = h * dot(placed.v(), w);
        double constant = (placed.bottomRadius() - placed.topRadius()) * dot(placed.up(), w) - (eye != null ? h * placed.bottomRadius() : 0);
        double amplitude = Math.sqrt(a * a + b * b);
        double phase = Math.atan2(b, a);
        double halfWidth;
        if (amplitude <= 1e-12 * Math.max(Math.abs(constant), 1)) {
            halfWidth = constant > 0 ? Math.PI : 0;
        } else {
            double cos = -constant / amplitude;
            halfWidth = cos <= -1 ? Math.PI : cos >= 1 ? 0 : Math.acos(cos);
        }
        double frontFrom = phase - halfWidth;
        double frontTo = phase + halfWidth;
        double backTo = phase + 2 * Math.PI - halfWidth;

        // positive if the base, or the top, is turned to the viewer
        double bottomFacing = -dot(placed.up(), eye != null ? minus(eye, placed.bottom()) : w);
        double topFacing = dot(placed.up(), eye != null ? minus(eye, placed.top()) : w);
        boolean cone = placed.topRadius() == 0;

        List<Line> lines = new ArrayList<>();
        List<Face> faces = new ArrayList<>();
        // the arcs at the front are always seen, those at the back only when their circle is turned to the viewer
        lines.add(new Line(arc(placed, placed.bottom(), placed.bottomRadius(), frontFrom, frontTo), 1));
        lines.add(new Line(arc(placed, placed.bottom(), placed.bottomRadius(), frontTo, backTo), bottomFacing));
        if (!cone) {
            lines.add(new Line(arc(placed, placed.top(), placed.topRadius(), frontFrom, frontTo), 1));
            lines.add(new Line(arc(placed, placed.top(), placed.topRadius(), frontTo, backTo), topFacing));
        }
        // the outline of the side; if there is none, the lines have no length
        boolean outline = halfWidth > 0 && halfWidth < Math.PI;
        for (double theta : new double[]{frontFrom, frontTo}) {
            double[] from = placed.at(placed.bottom(), placed.bottomRadius(), theta);
            lines.add(new Line(List.of(from, outline ? placed.at(placed.top(), placed.topRadius(), theta) : from), 1));
        }
        for (int r = 0; r < rulings; r++) {
            double theta = 2 * Math.PI * r / rulings;
            double[] foot = placed.at(placed.bottom(), placed.bottomRadius(), theta);
            lines.add(new Line(List.of(
                foot,
                placed.at(placed.top(), placed.topRadius(), theta)), dot(placed.sideNormal(theta), eye != null ? minus(eye, foot) : w)));
        }

        if (fill != null) {
            faces.add(side(placed, frontTo, backTo, -1, light));
            faces.add(side(placed, frontFrom, frontTo, 1, light));
            faces.add(cap(placed, placed.bottom(), placed.bottomRadius(), new double[]{-placed.up()[0], -placed.up()[1], -placed.up()[2]}, bottomFacing, light));
            if (!cone) {
                faces.add(cap(placed, placed.top(), placed.topRadius(), placed.up(), topFacing, light));
            }
        }
        return new Frame(lines, faces);
    }

    /**
     * The part of the side between the angles: the arc of the base, and back along the arc of the top (or the apex).
     * It is shaded in strips, between every two points of the arc, each by a gradient across it, from the one ruling
     * to the other.
     */
    private Face side(Placed placed, double from, double to, double front, double[] light) {
        boolean cone = placed.topRadius() == 0;
        List<double[]> bottomArc = arc(placed, placed.bottom(), placed.bottomRadius(), from, to);
        List<double[]> topArc = cone ? null : arc(placed, placed.top(), placed.topRadius(), from, to);
        List<double[]> outline = new ArrayList<>(bottomArc);
        if (cone) {
            outline.add(placed.top());
        } else {
            List<double[]> reversed = new ArrayList<>(topArc);
            Collections.reverse(reversed);
            outline.addAll(reversed);
        }
        double[] brightness = new double[points];
        for (int i = 0; i < points; i++) {
            brightness[i] = brightness(placed.sideNormal(from + (to - from) * i / (points - 1)), light);
        }
        List<Face> strips = new ArrayList<>();
        for (int i = 0; i < points - 1; i++) {
            double[] top = cone ? placed.top() : topArc.get(i);
            List<double[]> strip = cone ?
                List.of(bottomArc.get(i), bottomArc.get(i + 1), top) :
                List.of(bottomArc.get(i), bottomArc.get(i + 1), topArc.get(i + 1), top);
            // the gradient goes across the middle of the strip, which narrows towards the apex of a cone
            double[] nextTop = cone ? placed.top() : topArc.get(i + 1);
            strips.add(new Face(strip, halfway(bottomArc.get(i), top), halfway(bottomArc.get(i + 1), nextTop), top,
                List.of(new double[]{0, brightness[i]}, new double[]{1, brightness[i + 1]}), front, List.of()));
        }
        return new Face(outline, bottomArc.get(0), bottomArc.get(bottomArc.size() - 1), null, List.of(), front, strips);
    }

    /**
     * A flat face: a circle, of one brightness.
     */
    private Face cap(Placed placed, double[] center, double radius, double[] normal, double front, double[] light) {
        List<double[]> outline = arc(placed, center, radius, 0, 2 * Math.PI);
        double brightness = brightness(normal, light);
        List<double[]> stops = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            stops.add(new double[]{(double) i / (points - 1), brightness});
        }
        return new Face(outline, center, add(center, placed.u()), null, stops, front, List.of());
    }

    private List<double[]> arc(Placed placed, double[] center, double radius, double from, double to) {
        List<double[]> result = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            result.add(placed.at(center, radius, from + (to - from) * i / (points - 1)));
        }
        return result;
    }

    /**
     * More points on a straight line, so that the parts hidden by other solids are found.
     */
    private List<double[]> densify(List<double[]> line) {
        if (line.size() != 2) {
            return line;
        }
        List<double[]> result = new ArrayList<>();
        double[] from = line.get(0);
        double[] to = line.get(1);
        for (int i = 0; i < points; i++) {
            double t = (double) i / (points - 1);
            result.add(new double[]{from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t, from[2] + (to[2] - from[2]) * t});
        }
        return result;
    }

    /**
     * The solid turned by its {@link LocatedSolid#orientation() orientation}, then by the angle around the
     * {@link #axis}, and placed at its location.
     */
    private Placed placed(double angle) {
        double bottomRadius;
        double topRadius;
        double height;
        if (solid.shape() instanceof Cylinder<E, C> cylinder) {
            bottomRadius = cylinder.radius().doubleValue();
            topRadius = bottomRadius;
            height = cylinder.height().doubleValue();
        } else if (solid.shape() instanceof Cone<E, C> cone) {
            bottomRadius = cone.radius().doubleValue();
            topRadius = 0;
            height = cone.height().doubleValue();
        } else if (solid.shape() instanceof ConicalFrustum<E, C> frustum) {
            bottomRadius = frustum.radius().doubleValue();
            topRadius = frustum.topRadius().doubleValue();
            height = frustum.height().doubleValue();
        } else {
            throw new IllegalArgumentException("Only cylinders, cones and their frusta can be drawn, not " + solid.shape());
        }
        double[] k = normalize(axis == null ? new double[]{0, 1, 0} : doubles(axis));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        // where the orientation turns the axes to
        Rotation<C> orientation = solid.orientation();
        C one = orientation.getStructure().getField().one();
        C zero = orientation.getStructure().getField().zero();
        List<FieldVector3<C, C>> units = List.of(FieldVector3.of(one, zero, zero), FieldVector3.of(zero, one, zero), FieldVector3.of(zero, zero, one));
        double[][] axes = new double[3][];
        for (int i = 0; i < 3; i++) {
            FieldVector3<C, C> turned = orientation.rotate(units.get(i));
            axes[i] = doubles(turned);
        }
        UnaryOperator<double[]> rotate = q -> {
            double[] p = new double[3];
            for (int i = 0; i < 3; i++) {
                p[i] = q[0] * axes[0][i] + q[1] * axes[1][i] + q[2] * axes[2][i];
            }
            double[] kxp = cross(k, p);
            double kp = dot(k, p) * (1 - cos);
            return new double[]{
                p[0] * cos + kxp[0] * sin + k[0] * kp,
                p[1] * cos + kxp[1] * sin + k[1] * kp,
                p[2] * cos + kxp[2] * sin + k[2] * kp};
        };
        // so that the turning point stays where it is: where the orientation alone puts it, minus where it is turned
        double[] around = doubles(turningPoint == null ? solid.shape().centroid() : turningPoint);
        double[] oriented = new double[3];
        for (int i = 0; i < 3; i++) {
            oriented[i] = around[0] * axes[0][i] + around[1] * axes[1][i] + around[2] * axes[2][i];
        }
        double[] location = add(doubles(solid.location().complete()), minus(oriented, rotate.apply(around)));
        return new Placed(
            add(location, rotate.apply(new double[]{0, height / 2, 0})),
            add(location, rotate.apply(new double[]{0, -height / 2, 0})),
            rotate.apply(new double[]{0, -1, 0}),
            rotate.apply(new double[]{1, 0, 0}),
            rotate.apply(new double[]{0, 0, 1}),
            bottomRadius, topRadius, height);
    }

    /**
     * The opacity of a line: the average of its points, from 1 at the nearest point of the solid, to
     * {@link #farthestOpacity} at the farthest.
     */
    private double opacity(List<double[]> points3) {
        Placed placed = placed(0);
        double[] center = doubles(solid.location().complete());
        double radius = Math.max(placed.bottomRadius(), placed.topRadius());
        double reach = Math.sqrt(radius * radius + placed.height() * placed.height() / 4);
        double sum = 0;
        for (double[] p : points3) {
            double fraction = (center[2] + reach - p[2]) / (2 * reach);
            sum += 1 - (1 - farthestOpacity) * Math.min(1, Math.max(0, fraction));
        }
        return sum / points3.size();
    }

    private C one() {
        return solid.location().complete().getX().getStructure().one();
    }

    @Override
    public double distance(Projection<C, C> projection) {
        double[] eye = eye(projection);
        double[] c = doubles(solid.location().complete());
        return eye != null ? Math.sqrt(dot(minus(eye, c), minus(eye, c))) : -c[2];
    }

    /**
     * If standing still, it hides others like a prism (or pyramid) of many sides would.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        if (period != null) {
            return null;
        }
        Placed placed = placed(0);
        double[] center = doubles(solid.location().complete());
        List<double[][]> faces = new ArrayList<>();
        double[][] bottom = new double[OCCLUDER_SIDES][];
        double[][] top = new double[OCCLUDER_SIDES][];
        for (int i = 0; i < OCCLUDER_SIDES; i++) {
            double theta = 2 * Math.PI * i / OCCLUDER_SIDES;
            bottom[i] = placed.at(placed.bottom(), placed.bottomRadius(), theta);
            top[i] = placed.at(placed.top(), placed.topRadius(), theta);
        }
        faces.add(bottom);
        boolean cone = placed.topRadius() == 0;
        if (!cone) {
            faces.add(top);
        }
        for (int i = 0; i < OCCLUDER_SIDES; i++) {
            int next = (i + 1) % OCCLUDER_SIDES;
            faces.add(cone
                ? new double[][]{bottom[i], bottom[next], placed.top()}
                : new double[][]{bottom[i], bottom[next], top[next], top[i]});
        }
        List<double[][]> outward = faces.stream().map(face -> {
            double[] normal = cross(minus(face[1], face[0]), minus(face[2], face[1]));
            if (dot(normal, minus(face[0], center)) < 0) {
                double[][] reversed = face.clone();
                Collections.reverse(Arrays.asList(reversed));
                return reversed;
            }
            return face;
        }).toList();
        double[] eye = eye(projection);
        double[] towards = eye == null ? doubles(projection.towardsViewer(solid.location().complete())) : null;
        return new ConvexOccluder(outward, p -> eye != null ? minus(eye, p) : towards);
    }

    private static double[] halfway(double[] a, double[] b) {
        return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
    }

    private static double[] add(double[] a, double[] b) {
        return new double[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }
}

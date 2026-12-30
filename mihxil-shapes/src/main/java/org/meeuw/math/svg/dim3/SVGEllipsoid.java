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
import java.util.*;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.dim3.Ellipsoid;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;

import static org.meeuw.math.DoubleUtils.*;
import static org.meeuw.math.svg.SVG.createElement;
import static org.meeuw.math.svg.dim3.Drawing.*;

/**
 * Draws an {@link Ellipsoid}: its outline, and a number of {@link #meridians} and {@link #parallels} around its own
 * y-axis, like {@link SVGSphere} draws a sphere.
 * <p>
 * An ellipsoid is a sphere of radius 1 stretched along its axes, by its semi-axes, and turned. That map keeps lines
 * lines, and so lines of sight that touch it: so what is seen of it is calculated on that sphere, seen from the eye
 * mapped back to it, and then stretched and turned. The outline is a circle on the sphere, and so an ellipse on the
 * ellipsoid. With a {@link #fill} color it is filled, shaded by a radial gradient towards the light.
 * <p>
 * With a {@link #period}, it turns around the {@link #axis}. Unlike a sphere, its outline changes while it turns, so all
 * of the turn is animated, in {@link #frames} steps.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ellipsoid#Parametric_representation">Wikipedia: Ellipsoid, Parametric representation</a>
 * @since 1.1
 */
@lombok.Builder
public class SVGEllipsoid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVGSolidGroup<E, C> {

    /**
     * Settings for only ellipsoids, to pass to {@link SVGSolidsDocument#addSolid}: they are ignored for any other kind.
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
     */
    public static class Builder<
        E extends ScalarFieldElement<E, C>,
        C extends CompleteScalarFieldElement<C>> implements SVGSolidBuilder<E, C, Builder<E, C>> {
    }

    private static final int OUTLINE_POINTS = 72;

    private final LocatedSolid<E, C, Ellipsoid<E, C>> ellipsoid;

    /**
     * The number of ellipses through the ends of its own y-axis. Defaults to 6, i.e. every 30°.
     */
    @lombok.Builder.Default
    private final int meridians = 6;

    /**
     * The number of ellipses across its own y-axis, evenly spaced (in latitude) between its ends. Defaults to 5.
     */
    @lombok.Builder.Default
    private final int parallels = 5;

    /**
     * The number of points of each arc. Defaults to 24.
     */
    @lombok.Builder.Default
    private final int points = 24;

    /**
     * How to draw the parts of the meridians and parallels that are behind it. Defaults to
     * {@link SVGPolyhedron.HiddenEdges#DASHED}.
     */
    @lombok.Builder.Default
    private final SVGPolyhedron.HiddenEdges hiddenEdges = SVGPolyhedron.HiddenEdges.DASHED;

    /**
     * The opacity of the farthest parts. Defaults to 0.2, like that of a sphere.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.2;

    /**
     * The color to fill it with, any SVG color, or {@code null} (the default) not to fill it. It is set once, on the
     * group of the solid, so it can be changed afterwards.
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
     * Whether to draw the sphere around it, see {@link LocatedSolid#circumscribedSphere()}.
     */
    private final boolean circumscribedSphere;

    /**
     * Whether to draw the rectangular cuboid around it, with its sides parallel to the axes. When it turns, it changes
     * with it.
     */
    private final boolean circumscribedCuboid;

    /**
     * Whether to draw dots where it touches its circumscribed sphere and cuboid, if they are drawn.
     */
    private final boolean touchingPoints;

    /**
     * The axis it turns around, with a {@link #period}. Defaults to the y-axis.
     */
    private final FieldVector3<E, C> axis;

    /**
     * The point, given around its own center, that the axis it turns around goes through. If {@code null}, its center.
     */
    private final FieldVector3<C, C> turningPoint;

    /**
     * If not {@code null}, it turns around once in this time.
     */
    private final Duration period;

    /**
     * The number of positions per turn. Defaults to 72.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    /**
     * Where the ellipsoid is at a moment: its center, and its axes (of length 1) times its semi-axes. A point {@code q} of
     * the sphere of radius 1 is at {@code center + Σ qᵢ sᵢ axisᵢ}.
     */
    private record Placed(double[] center, double[][] axes, double[] semiAxes) {

        double[] toSpace(double[] q) {
            double[] p = center.clone();
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    p[j] += q[i] * semiAxes[i] * axes[i][j];
                }
            }
            return p;
        }

        /**
         * A point in space, on the sphere of radius 1 that it is stretched from.
         */
        double[] toSphere(double[] p) {
            return fromSphereDirection(minus(p, center));
        }

        /**
         * A direction in space, on that sphere.
         */
        double[] fromSphereDirection(double[] d) {
            return new double[]{dot(d, axes[0]) / semiAxes[0], dot(d, axes[1]) / semiAxes[1], dot(d, axes[2]) / semiAxes[2]};
        }

        List<double[]> toSpace(List<double[]> qs) {
            return qs.stream().map(this::toSpace).toList();
        }

        /**
         * How far it reaches from its center along z, towards the viewer.
         */
        double depth() {
            double sum = 0;
            for (int i = 0; i < 3; i++) {
                double d = semiAxes[i] * axes[i][2];
                sum += d * d;
            }
            return Math.sqrt(sum);
        }
    }

    /**
     * An arc of a circle on the sphere of radius 1, in space: its points, and whether it is behind the ellipsoid.
     */
    private record Arc(List<double[]> points, boolean hidden) {
    }

    /**
     * How a circle on the sphere of radius 1 is seen in a frame: around which angle of it it is seen, how far to either
     * side, and so its visible and its hidden arc.
     */
    private record Seen(Circle circle, Placed placed, double phase, double halfWidth, Arc[] arcs) {

        /**
         * Whether it is seen whole, or not at all: then one of its arcs is all of it, and the other none.
         */
        boolean whole() {
            return halfWidth <= 0 || halfWidth >= Math.PI;
        }

        /**
         * Whether the visible ({@code which} 0) or the hidden (1) arc is none of it.
         */
        boolean empty(int which) {
            return which == 0 ? halfWidth <= 0 : halfWidth >= Math.PI;
        }
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(ellipsoid.toString()));
        color(g, fill);
        Element behind = Circumscribed.behind(g);
        if (frames < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + frames);
        }
        Projection<C, C> projection = svgDocument.projection();
        List<Occluder> occluders = period == null ? svgDocument.occluders(this) : List.of();
        int count = period == null ? 1 : frames;
        List<Placed> placed = new ArrayList<>();
        // per frame, per circle (first the parallels, then the meridians): how it is seen
        List<List<Seen>> frameArcs = new ArrayList<>();
        List<List<double[]>> outlines = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            Placed p = placed(2 * Math.PI * f / count);
            placed.add(p);
            double[][] view = view(p, projection);
            List<Seen> arcs = new ArrayList<>();
            for (int c = 0; c < parallels + meridians; c++) {
                Circle circle = c < parallels ?
                    parallel(Math.PI * (c + 1) / (parallels + 1) - Math.PI / 2) :
                    meridian(Math.PI * (c - parallels) / meridians);
                arcs.add(arcs(circle, p, view));
            }
            frameArcs.add(arcs);
            List<double[]> outline = p.toSpace(outline(view).points(OUTLINE_POINTS));
            outlines.add(outlines.isEmpty() ? outline : align(outline, outlines.get(outlines.size() - 1)));
        }
        String stroke = svgDocument.stroke();
        // from back to front
        if (hiddenEdges != SVGPolyhedron.HiddenEdges.HIDDEN && hiddenEdges != SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, frameArcs, placed, 1, projection, occluders, stroke);
        }
        if (fill != null) {
            fill(g, outlines, projection, svgDocument.lightDirection(), svgDocument.shade());
        }
        if (hiddenEdges == SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, frameArcs, placed, 1, projection, occluders, stroke);
        }
        draw(g, frameArcs, placed, 0, projection, occluders, stroke);
        if (count == 1) {
            for (List<double[]> part : split(outlines.get(0), occluders, false)) {
                polyline(g, part, projection, stroke, opacity(part, placed.get(0)), occluders.stream().anyMatch(o -> o.hides(middle(part))));
            }
        } else {
            Element line = polyline(g, outlines.get(0), projection, stroke, opacity(outlines.get(0), placed.get(0)), false);
            animate(line, "points", outlines.stream().map(o -> points(o, projection, one())).toList());
            List<String> opacities = new ArrayList<>();
            for (int f = 0; f < count; f++) {
                opacities.add(format(opacity(outlines.get(f), placed.get(f)), 2));
            }
            animate(line, "stroke-opacity", opacities);
        }
        Circumscribed.draw(svgDocument, behind, g, ellipsoid, circumscribedSphere, circumscribedCuboid, touchingPoints,
            axis == null ? null : axis.complete(), turningPoint, period, frames);
    }

    /**
     * Draws the visible ({@code which} 0) or hidden (1) arcs of all circles. When turning, an arc is animated from
     * frame to frame.
     */
    private void draw(Element g, List<List<Seen>> frameArcs, List<Placed> placed, int which, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        int circles = frameArcs.get(0).size();
        for (int c = 0; c < circles; c++) {
            Seen seen = frameArcs.get(0).get(c);
            Arc arc = seen.arcs()[which];
            if (frameArcs.size() == 1) {
                if (seen.empty(which)) {
                    continue;
                }
                // standing still: split where other solids hide it
                for (List<double[]> part : split(arc.points(), occluders, arc.hidden())) {
                    boolean hidden = arc.hidden() || occluders.stream().anyMatch(o -> o.hides(middle(part)));
                    if (hidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                        continue;
                    }
                    polyline(g, part, projection, stroke, opacity(part, placed.get(0)), hidden);
                }
            } else {
                int circle = c;
                List<Seen> frames = frameArcs.stream().map(f -> f.get(circle)).toList();
                List<String> values = new ArrayList<>();
                List<Double> times = new ArrayList<>();
                animation(frames, which, projection, values, times);
                Element line = polyline(g, arc.points(), projection, stroke, opacity(arc.points(), placed.get(0)), arc.hidden());
                line.setAttribute("points", values.get(0));
                Drawing.animate(line, "points", values, times, period);
                List<String> opacities = new ArrayList<>();
                for (int f = 0; f < frames.size(); f++) {
                    opacities.add(format(opacity(frames.get(f).arcs()[which].points(), placed.get(f)), 2));
                }
                animate(line, "stroke-opacity", opacities);
            }
        }
    }

    /**
     * The points of an arc in each frame, and when. Where a circle is seen whole, or not at all, like a meridian seen
     * face on, the arc that is seen of it shrinks to nothing on one side, and then grows again on the other side. So
     * in such a frame it has two values, at the same moment: the one the arc of the frame before shrinks to, and the one
     * the arc of the frame after grows from. They look the same, nothing, or all of the circle from another point, so
     * the jump between them is not seen.
     */
    private void animation(List<Seen> frames, int which, Projection<C, C> projection, List<String> values, List<Double> times) {
        int count = frames.size();
        for (int f = 0; f < count; f++) {
            Seen seen = frames.get(f);
            double time = (double) f / count;
            if (!seen.whole()) {
                values.add(points(seen.arcs()[which].points(), projection, one()));
                times.add(time);
                continue;
            }
            if (!frames.get(Math.floorMod(f - 1, count)).whole()) {
                values.add(points(whole(seen, which, phase(frames, f, -1)), projection, one()));
                times.add(time);
            }
            values.add(points(whole(seen, which, phase(frames, f, 1)), projection, one()));
            times.add(time);
        }
        values.add(values.get(0));
        times.add(1.0);
    }

    /**
     * The angle around which the circle is seen in the nearest frame before ({@code step} -1) or after (1) the given
     * one in which it is not seen whole, or 0 if there is none.
     */
    private static double phase(List<Seen> frames, int frame, int step) {
        for (int i = 1; i < frames.size(); i++) {
            Seen seen = frames.get(Math.floorMod(frame + step * i, frames.size()));
            if (!seen.whole()) {
                return seen.phase();
            }
        }
        return 0;
    }

    /**
     * The arc of a circle seen whole, or not at all, as it matches the arc of a frame in which it was seen around the
     * given angle: all of the circle, from where that arc had its gap, or nothing, where that arc shrank to.
     */
    private List<double[]> whole(Seen seen, int which, double phase) {
        // where what is seen of it is in the middle, or behind it
        double middle = which == 0 ? phase : phase + Math.PI;
        List<double[]> points = seen.empty(which)
            ? Collections.nCopies(this.points, seen.circle().at(middle))
            : sample(seen.circle(), middle - Math.PI, middle + Math.PI);
        return seen.placed().toSpace(points);
    }

    private Element polyline(Element g, List<double[]> points3, Projection<C, C> projection, String stroke, double opacity, boolean hidden) {
        Element polyline = createElement(g.getOwnerDocument(), "polyline");
        polyline.setAttribute("points", points(points3, projection, one()));
        polyline.setAttribute("fill", "none");
        polyline.setAttribute("stroke", stroke);
        polyline.setAttribute("stroke-width", "1");
        polyline.setAttribute("stroke-opacity", format(opacity, 2));
        if (hidden) {
            switch (hiddenEdges) {
                case DASHED -> polyline.setAttribute("stroke-dasharray", "3,2");
                case DOTTED -> polyline.setAttribute("stroke-dasharray", "1,2");
                default -> { }
            }
        }
        if (!polyline.hasAttribute("stroke-dasharray")) {
            roundEnds(polyline);
        }
        g.appendChild(polyline);
        return polyline;
    }

    /**
     * Fills the outline in the color of the ellipsoid, inherited from its group, and, if {@link #shaded}, lays a radial
     * gradient over it as the light shades it, like {@link SVGSphere} does.
     */
    private void fill(Element g, List<List<double[]>> outlines, Projection<C, C> projection, double[] light, Shade shade) {
        Element group = faceGroup(g, hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN ? 1 : fillOpacity);
        Element polygon = createElement(g.getOwnerDocument(), "polygon");
        polygon.setAttribute("points", points(outlines.get(0), projection, one()));
        polygon.setAttribute("stroke", "none");
        animate(polygon, "points", outlines.stream().map(o -> points(o, projection, one())).toList());
        group.appendChild(polygon);
        if (shaded) {
            Element gradient = createElement(g.getOwnerDocument(), "radialGradient");
            String id = "ellipsoid-shade-" + (g.getOwnerDocument().getElementsByTagName("radialGradient").getLength()
                + g.getElementsByTagName("radialGradient").getLength());
            gradient.setAttribute("id", id);
            gradient.setAttribute("cx", "0.5");
            gradient.setAttribute("cy", "0.5");
            gradient.setAttribute("r", "0.5");
            gradient.setAttribute("fx", format(0.5 + 0.5 * light[0], 2));
            gradient.setAttribute("fy", format(0.5 + 0.5 * light[1], 2));
            gradient.appendChild(stop(g, "0", 1, shade));
            gradient.appendChild(stop(g, "1", AMBIENT, shade));
            defs(g).appendChild(gradient);
            Element shadow = (Element) polygon.cloneNode(true);
            shadow.setAttribute("fill", "url(#" + id + ")");
            group.appendChild(shadow);
            shade.blend(shadow);
        }
    }

    private static Element stop(Element g, String offset, double brightness, Shade shade) {
        Element stop = createElement(g.getOwnerDocument(), "stop");
        stop.setAttribute("offset", offset);
        shade.shade(stop, true, brightness);
        return stop;
    }

    /**
     * How the viewer sees the sphere of radius 1 that the ellipsoid is stretched from: the eye on it, or, for a parallel
     * projection, {@code null} and the direction towards the viewer on it.
     */
    private double[][] view(Placed p, Projection<C, C> projection) {
        double[] eye = eye(projection);
        if (eye != null) {
            return new double[][]{p.toSphere(eye), null};
        }
        return new double[][]{null, p.fromSphereDirection(doubles(projection.towardsViewer(ellipsoid.location().complete())))};
    }

    /**
     * The visible and the hidden arc of a circle on the sphere of radius 1, in space. For the eye {@code e} on the sphere,
     * a point {@code q} of it is seen if {@code q·e > 1}; for the direction {@code w} towards the viewer, if
     * {@code q·w > 0}. Along the circle that is a cosine, so it is seen on one arc. Like {@link SVGSphere}, calculated
     * by us.
     */
    private Seen arcs(Circle circle, Placed p, double[][] view) {
        double[] w = view[0] != null ? view[0] : view[1];
        double constant = dot(circle.center(), w) - (view[0] != null ? 1 : 0);
        double a = circle.radius() * dot(circle.u(), w);
        double b = circle.radius() * dot(circle.v(), w);
        double amplitude = Math.sqrt(a * a + b * b);
        double phase = Math.atan2(b, a);
        double halfWidth;
        if (amplitude <= 1e-12 * Math.max(Math.abs(constant), 1)) {
            halfWidth = constant > 0 ? Math.PI : 0;
        } else {
            double cos = -constant / amplitude;
            halfWidth = cos <= -1 ? Math.PI : cos >= 1 ? 0 : Math.acos(cos);
        }
        List<double[]> visible = sample(circle, phase - halfWidth, phase + halfWidth);
        List<double[]> hidden = sample(circle, phase + halfWidth, phase + 2 * Math.PI - halfWidth);
        return new Seen(circle, p, phase, halfWidth, new Arc[]{new Arc(p.toSpace(visible), false), new Arc(p.toSpace(hidden), true)});
    }

    /**
     * The outline on the sphere of radius 1: where the lines of sight touch it. See {@link Drawing#outline}.
     */
    private static Circle outline(double[][] view) {
        double[] w = view[0] != null ? view[0] : view[1];
        double distance = length(w);
        double[] unit = {w[0] / distance, w[1] / distance, w[2] / distance};
        double[][] perpendicular = perpendicular(unit);
        if (view[0] == null) {
            return new Circle(new double[]{0, 0, 0}, 1, perpendicular[0], perpendicular[1]);
        }
        double shift = 1 / distance;
        return new Circle(new double[]{shift * unit[0], shift * unit[1], shift * unit[2]},
            Math.sqrt(Math.max(0, 1 - shift * shift)), perpendicular[0], perpendicular[1]);
    }

    /**
     * The same closed line, starting at another of its points, or the other way around, so that its points are as close
     * as possible to those of the previous frame. Otherwise, where the basis the outline is calculated in turns over,
     * the animation would move its points across the drawing, to their place in the next frame.
     */
    private static List<double[]> align(List<double[]> outline, List<double[]> previous) {
        int count = outline.size() - 1;
        int bestShift = 0;
        int bestDirection = 1;
        double best = Double.POSITIVE_INFINITY;
        for (int direction : new int[]{1, -1}) {
            for (int shift = 0; shift < count; shift++) {
                double sum = 0;
                for (int i = 0; i < count && sum < best; i++) {
                    double[] d = minus(outline.get(Math.floorMod(shift + direction * i, count)), previous.get(i));
                    sum += dot(d, d);
                }
                if (sum < best) {
                    best = sum;
                    bestShift = shift;
                    bestDirection = direction;
                }
            }
        }
        List<double[]> result = new ArrayList<>();
        for (int i = 0; i <= count; i++) {
            result.add(outline.get(Math.floorMod(bestShift + bestDirection * i, count)));
        }
        return result;
    }

    private List<double[]> sample(Circle circle, double from, double to) {
        List<double[]> result = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            result.add(circle.at(from + (to - from) * i / (points - 1)));
        }
        return result;
    }

    /**
     * A circle of latitude of the sphere of radius 1, around its y-axis.
     */
    private static Circle parallel(double latitude) {
        return new Circle(new double[]{0, Math.sin(latitude), 0}, Math.cos(latitude), new double[]{1, 0, 0}, new double[]{0, 0, 1});
    }

    /**
     * A great circle of the sphere of radius 1 through the ends of its y-axis.
     */
    private static Circle meridian(double longitude) {
        return new Circle(new double[]{0, 0, 0}, 1, new double[]{0, 1, 0}, new double[]{Math.cos(longitude), 0, Math.sin(longitude)});
    }

    /**
     * Where it is when it has turned by the angle around the {@link #axis}, through the {@link #turningPoint}, like
     * {@link SVGSolidOfRevolution} turns.
     */
    private Placed placed(double angle) {
        Ellipsoid<E, C> shape = ellipsoid.shape();
        double[] semiAxes = {shape.radiusx().doubleValue(), shape.radiusy().doubleValue(), shape.radiusz().doubleValue()};
        double[] k = normalize(axis == null ? new double[]{0, 1, 0} : doubles(axis));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        Rotation<C> orientation = ellipsoid.orientation();
        C one = one();
        C zero = one.getStructure().zero();
        List<FieldVector3<C, C>> units = List.of(FieldVector3.of(one, zero, zero), FieldVector3.of(zero, one, zero), FieldVector3.of(zero, zero, one));
        double[][] oriented = new double[3][];
        for (int i = 0; i < 3; i++) {
            FieldVector3<C, C> turned = orientation.rotate(units.get(i));
            oriented[i] = doubles(turned);
        }
        double[][] axes = new double[3][];
        for (int i = 0; i < 3; i++) {
            axes[i] = turn(oriented[i], k, cos, sin);
        }
        // so that the turning point stays where it is
        double[] around = turningPoint == null ? new double[]{0, 0, 0} : doubles(turningPoint);
        double[] at = new double[3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                at[j] += around[i] * oriented[i][j];
            }
        }
        double[] center = plus(doubles(ellipsoid.location().complete()), minus(at, turn(at, k, cos, sin)));
        return new Placed(center, axes, semiAxes);
    }

    /**
     * Turns {@code p} around {@code k} (of length 1), by Rodrigues' rotation formula.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rodrigues%27_rotation_formula">Wikipedia: Rodrigues' rotation formula</a>
     */
    private static double[] turn(double[] p, double[] k, double cos, double sin) {
        double[] kxp = cross(k, p);
        double kp = dot(k, p) * (1 - cos);
        return new double[]{
            p[0] * cos + kxp[0] * sin + k[0] * kp,
            p[1] * cos + kxp[1] * sin + k[1] * kp,
            p[2] * cos + kxp[2] * sin + k[2] * kp};
    }

    /**
     * The opacity of a line: the average of its points, from 1 at the nearest point of the ellipsoid, to
     * {@link #farthestOpacity} at the farthest.
     */
    private double opacity(List<double[]> points3, Placed p) {
        double depth = p.depth();
        double sum = 0;
        for (double[] q : points3) {
            double fraction = (p.center()[2] + depth - q[2]) / (2 * depth);
            sum += 1 - (1 - farthestOpacity) * Math.min(1, Math.max(0, fraction));
        }
        return sum / points3.size();
    }

    private void animate(Element element, String attribute, List<String> values) {
        if (values.stream().distinct().count() > 1) {
            Drawing.animate(element, attribute, values, period, false);
        }
    }

    private C one() {
        return ellipsoid.location().complete().getX().getStructure().one();
    }

    @Override
    public double distance(Projection<C, C> projection) {
        double[] eye = eye(projection);
        double[] c = doubles(ellipsoid.location().complete());
        return eye != null ? length(minus(eye, c)) : -c[2];
    }

    /**
     * If standing still, it hides what is behind it: what a sphere of radius 1 would hide, seen as the ellipsoid is
     * stretched from it, which keeps where along a line of sight it is hit.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        if (period != null) {
            return null;
        }
        Placed p = placed(0);
        double[][] view = view(p, projection);
        SphereOccluder sphere = new SphereOccluder(new double[]{0, 0, 0}, 1, view[0], view[1]);
        return new Occluder() {
            @Override
            public List<double[]> hidden(double[] from, double[] to) {
                return sphere.hidden(p.toSphere(from), p.toSphere(to));
            }

            @Override
            public boolean hides(double[] point) {
                return sphere.hides(p.toSphere(point));
            }
        };
    }
}

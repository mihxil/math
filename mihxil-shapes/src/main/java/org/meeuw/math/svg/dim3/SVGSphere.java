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
import java.util.function.BiFunction;
import java.util.function.DoubleFunction;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.Sphere;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.meeuw.math.svg.dim3.Drawing.Circle;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws a {@link Sphere}: its outline, and a number of {@link #meridians} and {@link #parallels} around its
 * {@link #axis}, like a globe.
 * <p>
 * The outline is where the lines of sight touch the sphere: a circle on the sphere, which projects to an ellipse
 * (a circle, for a parallel projection). The part of a circle on the sphere that turns to the viewer is a single arc,
 * so every meridian and parallel is drawn as a visible and a hidden arc, the latter as {@link #hiddenEdges} says. The
 * arcs fade with depth like the edges of a {@link SVGPolyhedron} (each with its average opacity). With a {@link #fill}
 * color the sphere is filled, shaded by a radial gradient towards the light.
 * <p>
 * With a {@link #period}, the sphere turns around its axis: the meridians move, the parallels and the outline stay.
 * As turning it by 180° divided by the number of meridians gives the same picture again, only that part of the turn is
 * animated (each meridian moving to where the next one was), and repeated.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Meridian_(geography)">Wikipedia: Meridian</a>
 * @see <a href="https://en.wikipedia.org/wiki/Circle_of_latitude">Wikipedia: Circle of latitude</a>
 * @since 1.1
 */
@lombok.Builder
public class SVGSphere<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVGSolidGroup<E, C> {

    private static final int OUTLINE_POINTS = 72;

    private final LocatedSolid<E, C, Sphere<E, C>> sphere;

    /**
     * The number of great circles through the poles. Defaults to 6, i.e. every 30°.
     */
    @lombok.Builder.Default
    private final int meridians = 6;

    /**
     * The number of circles of latitude, evenly spaced between the poles. Defaults to 5, i.e. every 30°.
     */
    @lombok.Builder.Default
    private final int parallels = 5;

    /**
     * The number of points of each arc. Defaults to 24.
     */
    @lombok.Builder.Default
    private final int points = 24;

    /**
     * How to draw the parts of the meridians and parallels that are behind the sphere. Defaults to
     * {@link SVGPolyhedron.HiddenEdges#DASHED}.
     */
    @lombok.Builder.Default
    private final SVGPolyhedron.HiddenEdges hiddenEdges = SVGPolyhedron.HiddenEdges.DASHED;

    /**
     * The opacity of the farthest parts. Defaults to 0.2, our choice: clearly lighter than the front, but still easy to follow.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.2;

    /**
     * The color to fill the sphere with, any SVG color, like {@code #6699cc}, or {@code null} (the default) not to fill it.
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
     * The axis through the poles, as long as the sphere is not turned. Defaults to the y-axis, i.e. vertical. The
     * {@link LocatedSolid#orientation() orientation} turns it, and the meridians, and the sphere turns around it.
     */
    private final FieldVector3<E, C> axis;

    /**
     * If not {@code null}, the sphere turns around once in this time.
     */
    private final Duration period;

    /**
     * The number of positions per turn (about: only a part of the turn is animated, see above). Defaults to 72.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    /**
     * An arc to draw: its points in space, and whether it is behind the sphere. It goes from the angle {@code from} to
     * {@code to} on its circle, of radius {@code radius}.
     */
    private record Arc(List<double[]> points, boolean hidden, double from, double to, double radius) {
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(sphere.toString()));
        Drawing.color(g, fill);
        Element behind = Circumscribed.behind(g);
        Projection<C, C> projection = svgDocument.projection();
        List<Occluder> occluders = period == null ? svgDocument.occluders(this) : List.of();
        if (frames < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + frames);
        }
        // Turning by half a turn divided by the number of meridians gives the same picture again, every meridian where
        // the next one was. So only that part of the turn is animated, and then repeated.
        boolean turning = period != null && meridians > 0;
        int count = turning ? Math.max(2, (int) Math.round(frames / (2.0 * meridians))) + 1 : 1;
        List<Circle> fixed = new ArrayList<>();
        for (int i = 1; i <= parallels; i++) {
            fixed.add(parallel(Math.PI * i / (parallels + 1) - Math.PI / 2));
        }
        // per frame, per circle: the visible and the hidden arc
        List<List<Arc[]>> frameArcs = new ArrayList<>();
        // the meridian m at frame f, also between frames
        BiFunction<Integer, Double, Circle> meridianAt = (m, f) -> meridian(Math.PI * m / meridians + (turning ? Math.PI / meridians * f / (count - 1) : 0));
        for (int f = 0; f < count; f++) {
            double turn = turning ? Math.PI / meridians * f / (count - 1) : 0;
            List<Arc[]> arcs = new ArrayList<>();
            for (Circle circle : fixed) {
                arcs.add(arcs(circle, projection));
            }
            for (int m = 0; m < meridians; m++) {
                arcs.add(arcs(meridian(Math.PI * m / meridians + turn), projection));
            }
            frameArcs.add(arcs);
        }
        Circle outline = outline(projection);
        List<double[]> outlinePoints = new ArrayList<>();
        for (int i = 0; i <= OUTLINE_POINTS; i++) {
            outlinePoints.add(outline.at(2 * Math.PI * i / OUTLINE_POINTS));
        }
        String stroke = svgDocument.stroke();

        // from back to front
        if (hiddenEdges != SVGPolyhedron.HiddenEdges.HIDDEN && hiddenEdges != SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, frameArcs, meridianAt, 1, projection, occluders, stroke);
        }
        if (fill != null) {
            fill(g, outlinePoints, projection, svgDocument.lightDirection(), svgDocument.shade());
        }
        if (hiddenEdges == SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, frameArcs, meridianAt, 1, projection, occluders, stroke);
        }
        draw(g, frameArcs, meridianAt, 0, projection, occluders, stroke);
        for (List<double[]> part : Drawing.split(outlinePoints, occluders, false)) {
            polyline(g, part, projection, stroke, opacity(part), occluders.stream().anyMatch(o -> o.hides(Drawing.middle(part))));
        }
        Circumscribed.draw(svgDocument, behind, g, sphere, circumscribedSphere, circumscribedCuboid, touchingPoints, axis, null, period, frames);
    }

    /**
     * Draws the visible ({@code which} 0) or hidden (1) arcs of all circles.
     */
    private void draw(Element g, List<List<Arc[]>> frameArcs, BiFunction<Integer, Double, Circle> meridianAt, int which, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        int circles = frameArcs.get(0).size();
        for (int c = 0; c < circles; c++) {
            Arc arc = frameArcs.get(0).get(c)[which];
            if (frameArcs.size() == 1) {
                // standing still: split where other solids hide it
                for (List<double[]> part : Drawing.split(arc.points(), occluders, arc.hidden())) {
                    boolean hidden = arc.hidden() || occluders.stream().anyMatch(o -> o.hides(Drawing.middle(part)));
                    if (hidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                        continue;
                    }
                    polyline(g, part, projection, stroke, opacity(part), hidden);
                }
            } else {
                Element line = polyline(g, arc.points(), projection, stroke, opacity(arc.points()), arc.hidden());
                int circle = c;
                List<String> points = frameArcs.stream().map(f -> Drawing.points(f.get(circle)[which].points(), projection, one())).toList();
                Duration step = period.dividedBy(2L * meridians);
                if (points.stream().distinct().count() > 1) {
                    int m = c - parallels;
                    animatePoints(line, frameArcs.stream().map(f -> f.get(circle)[which].points()).toList(),
                        f -> arcs(meridianAt.apply(m, f), projection)[which].points(), projection, step);
                    Drawing.animate(line, "stroke-opacity",
                        frameArcs.stream().map(f -> Drawing.format(opacity(f.get(circle)[which].points()), 2)).toList(), step, false, false);
                }
                if (arc.hidden()) {
                    // the parallels come first. They stay in place, but the surface moves along them.
                    dashesOnTheSphere(line, frameArcs.stream().map(f -> f.get(circle)[which]).toList(), c < parallels, step);
                }
            }
        }
    }

    /**
     * Keeps the dashes of a turning hidden arc on the same places of the sphere, so that they turn with it. The arc
     * starts where its circle crosses the outline, which moves along the circle while the sphere turns. Measured from
     * there, the dashes would seem to flow along it. So they are measured in space ({@code pathLength}), and from the
     * same point of the surface ({@code stroke-dashoffset}): for a meridian from the pole, for a parallel from a point
     * that moves along it as far as the sphere has turned.
     *
     * @param parallel whether the circle is a parallel: it stays where it is, while the sphere turns along it
     */
    private void dashesOnTheSphere(Element line, List<Arc> arcs, boolean parallel, Duration step) {
        double pattern = switch (hiddenEdges) {
            case DASHED -> 5;
            case DOTTED -> 3;
            default -> 0;
        };
        if (pattern == 0) {
            return;
        }
        // The circle is a whole number of patterns around, so that a full turn gives the same dashes again. The
        // animation is of the part of the turn after which the next meridian is where this one was, and then repeats:
        // a multiple of that number of patterns, so that the dashes on a parallel are where they were too.
        double radius = arcs.get(0).radius();
        int repeats = 2 * meridians;
        double perRadian = Math.max(1, Math.round(2 * Math.PI * radius / pattern / repeats)) * repeats * pattern / (2 * Math.PI);
        int count = arcs.size();
        List<String> lengths = new ArrayList<>();
        List<String> offsets = new ArrayList<>();
        double previous = Double.NaN;
        for (int f = 0; f < count; f++) {
            Arc arc = arcs.get(f);
            lengths.add(Drawing.format(Math.max((arc.to() - arc.from()) * perRadian, 0.01), 2));
            // where it starts, as near as possible to where it started in the frame before: the angle may have jumped
            // a full turn, and animating that would run through all dashes
            double turned = parallel && count > 1 ? Math.PI / meridians * f / (count - 1) : 0;
            double from = arc.from() - turned;
            if (!Double.isNaN(previous)) {
                from += 2 * Math.PI * Math.round((previous - from) / (2 * Math.PI));
            }
            offsets.add(Drawing.format(from * perRadian, 2));
            previous = from;
        }
        line.setAttribute("pathLength", lengths.get(0));
        line.setAttribute("stroke-dashoffset", offsets.get(0));
        if (lengths.stream().distinct().count() > 1) {
            Drawing.animate(line, "pathLength", lengths, step, false, false);
        }
        if (offsets.stream().distinct().count() > 1) {
            Drawing.animate(line, "stroke-dashoffset", offsets, step, false, false);
        }
    }

    private Element polyline(Element g, List<double[]> points3, Projection<C, C> projection, String stroke, double opacity, boolean hidden) {
        Element polyline = createElement(g.getOwnerDocument(), "polyline");
        polyline.setAttribute("points", Drawing.points(points3, projection, one()));
        polyline.setAttribute("fill", "none");
        polyline.setAttribute("stroke", stroke);
        polyline.setAttribute("stroke-width", "1");
        polyline.setAttribute("stroke-opacity", Drawing.format(opacity, 2));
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
     * Fills the outline in the color of the sphere, inherited from its group, and, if {@link #shaded}, lays a radial
     * gradient over it as the light {@link Drawing.Shade shades} it: e.g. of {@link Drawing#SHADOW}, transparent where
     * the surface faces the light.
     */
    private void fill(Element g, List<double[]> outline, Projection<C, C> projection, double[] light, Drawing.Shade shade) {
        Element group = Drawing.faceGroup(g, hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN ? 1 : fillOpacity);
        Element polygon = createElement(g.getOwnerDocument(), "polygon");
        polygon.setAttribute("points", Drawing.points(outline, projection, one()));
        polygon.setAttribute("stroke", "none");
        group.appendChild(polygon);
        if (shaded) {
            Element gradient = createElement(g.getOwnerDocument(), "radialGradient");
            // not just "shade-", like the gradients of SVGSolidOfRevolution, which count only linear gradients
            String id = "sphere-shade-" + (g.getOwnerDocument().getElementsByTagName("radialGradient").getLength()
                + g.getElementsByTagName("radialGradient").getLength());
            gradient.setAttribute("id", id);
            gradient.setAttribute("cx", "0.5");
            gradient.setAttribute("cy", "0.5");
            gradient.setAttribute("r", "0.5");
            gradient.setAttribute("fx", Drawing.format(0.5 + 0.5 * light[0], 2));
            gradient.setAttribute("fy", Drawing.format(0.5 + 0.5 * light[1], 2));
            gradient.appendChild(stop(g, "0", 1, shade));
            gradient.appendChild(stop(g, "1", Drawing.AMBIENT, shade));
            Drawing.defs(g).appendChild(gradient);
            Element shadow = (Element) polygon.cloneNode(true);
            shadow.setAttribute("fill", "url(#" + id + ")");
            group.appendChild(shadow);
            shade.blend(shadow);
        }
    }

    private static Element stop(Element g, String offset, double brightness, Drawing.Shade shade) {
        Element stop = createElement(g.getOwnerDocument(), "stop");
        stop.setAttribute("offset", offset);
        shade.shade(stop, true, brightness);
        return stop;
    }
    /**
     * The visible and the hidden arc of the circle, each with {@link #points} points. An arc that is empty has all its
     * points at the same place.
     */
    private Arc[] arcs(Circle circle, Projection<C, C> projection) {
        double[] c = center();
        double r = radius();
        double[] w;
        double constant;
        double[] eye = Drawing.eye(projection);
        if (eye != null) {
            // (p - c)·(e - p) = (p - c)·(e - c) - r²
            w = Drawing.minus(eye, c);
            constant = Drawing.dot(Drawing.minus(circle.center(), c), w) - r * r;
        } else {
            w = towardsViewer(projection);
            constant = Drawing.dot(Drawing.minus(circle.center(), c), w);
        }
        double a = circle.radius() * Drawing.dot(circle.u(), w);
        double b = circle.radius() * Drawing.dot(circle.v(), w);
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
        // An arc without length is all at one point of the circle, which is not on the outline, but in front of or
        // behind it. While turning, the arc grows from there, as if out of the middle of the sphere, so it is put on
        // the outline instead: it grows out of it, like it seems to.
        if (halfWidth <= 0) {
            visible = onOutline(visible, projection);
        }
        if (halfWidth >= Math.PI) {
            hidden = onOutline(hidden, projection);
        }
        return new Arc[]{
            new Arc(visible, false, phase - halfWidth, phase + halfWidth, circle.radius()),
            new Arc(hidden, true, phase + halfWidth, phase + 2 * Math.PI - halfWidth, circle.radius())
        };
    }

    /**
     * The points (all the same) moved to the nearest point of the outline of the sphere.
     */
    private List<double[]> onOutline(List<double[]> points, Projection<C, C> projection) {
        return onOutline(points.get(0), points.size(), projection);
    }

    /**
     * {@code count} times the point of the outline nearest to the given point.
     */
    private List<double[]> onOutline(double[] point, int count, Projection<C, C> projection) {
        Circle outline = outline(projection);
        double[] d = Drawing.minus(point, outline.center());
        double[] nearest = outline.at(Math.atan2(Drawing.dot(d, outline.v()), Drawing.dot(d, outline.u())));
        return java.util.Collections.nCopies(count, nearest);
    }

    /**
     * Animates the points of an arc. A circle that turns face-on goes behind the outline on one side, and comes out on
     * the other. Animating its arc from one frame to the next would draw it right through the sphere. So in such a step
     * the arc is also calculated just before and after the moment it goes behind the outline, where it is almost a
     * point on it. And near that moment the ends of the arc move fast along the outline: moving the points in straight
     * lines from one moment to the next would cut the corner. So more moments are added where that is too far from
     * the arc.
     *
     * @param frames the arc in every frame
     * @param at the arc at any moment, in frames
     */
    private void animatePoints(Element line, List<List<double[]>> frames, DoubleFunction<List<double[]>> at, Projection<C, C> projection, Duration step) {
        int count = frames.size();
        List<String> values = new ArrayList<>();
        List<Double> times = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            List<double[]> arc = frames.get(k);
            values.add(Drawing.points(arc, projection, one()));
            times.add((double) k / (count - 1));
            if (k == count - 1) {
                break;
            }
            SortedSet<Double> moments = new TreeSet<>();
            if (otherSide(arc, frames.get(k + 1))) {
                double from = k;
                double to = k + 1;
                for (int i = 0; i < 40; i++) {
                    double middle = (from + to) / 2;
                    if (otherSide(arc, at.apply(middle))) {
                        to = middle;
                    } else {
                        from = middle;
                    }
                }
                moments.addAll(List.of(from, to));
                refine(moments, at, k, from, 0);
                refine(moments, at, to, k + 1, 0);
            } else {
                refine(moments, at, k, k + 1, 0);
            }
            moments.remove((double) k);
            moments.remove((double) k + 1);
            for (double f : moments) {
                values.add(Drawing.points(at.apply(f), projection, one()));
                times.add(f / (count - 1));
            }
        }
        Drawing.animate(line, "points", values, times, step);
    }

    /**
     * Adds moments between {@code from} and {@code to} where the arc is too far from where it would be if its points
     * moved in straight lines.
     */
    private void refine(SortedSet<Double> moments, DoubleFunction<List<double[]>> at, double from, double to, int depth) {
        if (depth > 10) {
            return;
        }
        double middle = (from + to) / 2;
        List<double[]> a = at.apply(from);
        List<double[]> b = at.apply(to);
        List<double[]> m = at.apply(middle);
        double tolerance = radius() / 100;
        boolean far = false;
        for (int i = 0; i < m.size() && !far; i++) {
            double[] straight = {(a.get(i)[0] + b.get(i)[0]) / 2, (a.get(i)[1] + b.get(i)[1]) / 2, (a.get(i)[2] + b.get(i)[2]) / 2};
            double[] d = Drawing.minus(straight, m.get(i));
            far = Drawing.dot(d, d) > tolerance * tolerance;
        }
        if (far) {
            moments.add(middle);
            refine(moments, at, from, middle, depth + 1);
            refine(moments, at, middle, to, depth + 1);
        }
    }

    /**
     * Whether the middle of the arc moved more than a quarter of the way around the sphere.
     */
    private boolean otherSide(List<double[]> from, List<double[]> to) {
        double[] c = center();
        double[] a = Drawing.minus(middle(from), c);
        double[] b = Drawing.minus(middle(to), c);
        return Drawing.dot(a, b) < 0;
    }

    private static double[] middle(List<double[]> arc) {
        return arc.get(arc.size() / 2);
    }

    private List<double[]> sample(Circle circle, double from, double to) {
        List<double[]> result = new ArrayList<>();
        for (int i = 0; i < points; i++) {
            result.add(circle.at(from + (to - from) * i / (points - 1)));
        }
        return result;
    }

    private Circle parallel(double latitude) {
        double[][] basis = basis();
        double[] c = center();
        double r = radius();
        double[] k = basis[0];
        double height = r * Math.sin(latitude);
        return new Circle(new double[]{c[0] + height * k[0], c[1] + height * k[1], c[2] + height * k[2]}, r * Math.cos(latitude), basis[1], basis[2]);
    }

    private Circle meridian(double longitude) {
        double[][] basis = basis();
        double[] direction = new double[3];
        for (int i = 0; i < 3; i++) {
            direction[i] = Math.cos(longitude) * basis[1][i] + Math.sin(longitude) * basis[2][i];
        }
        return new Circle(center(), radius(), basis[0], direction);
    }

    /**
     * The outline: the circle where the lines of sight touch the sphere.
     */
    private Circle outline(Projection<C, C> projection) {
        return Drawing.outline(center(), radius(), projection, towardsViewer(projection));
    }

    /**
     * The axis through the poles, and two directions perpendicular to it (and to each other), turned by the
     * {@link LocatedSolid#orientation() orientation}.
     */
    private double[][] basis() {
        C one = one();
        C zero = one.getStructure().zero();
        FieldVector3<C, C> k = axis == null ? FieldVector3.of(zero, one, zero) : axis.complete();
        k = k.dividedBy(k.abs());
        double[][] perpendicular = Drawing.perpendicular(Drawing.doubles(k));
        Rotation<C> orientation = sphere.orientation();
        if (orientation.isOne()) {
            return new double[][]{Drawing.doubles(k), perpendicular[0], perpendicular[1]};
        }
        FieldVector3<C, C> poles = orientation.rotate(k);
        return new double[][]{
            Drawing.doubles(poles),
            turned(orientation, perpendicular[0]),
            turned(orientation, perpendicular[1])
        };
    }

    private double[] turned(Rotation<C> orientation, double[] v) {
        C one = one();
        FieldVector3<C, C> vector = FieldVector3.of(one.times(v[0]), one.times(v[1]), one.times(v[2]));
        FieldVector3<C, C> turned = orientation.rotate(vector);
        return Drawing.doubles(turned);
    }

    private double opacity(List<double[]> points3) {
        double[] c = center();
        double r = radius();
        double sum = 0;
        for (double[] p : points3) {
            // from the nearest (z = c + r) to the farthest (z = c - r)
            double fraction = (c[2] + r - p[2]) / (2 * r);
            sum += 1 - (1 - farthestOpacity) * Math.min(1, Math.max(0, fraction));
        }
        return sum / points3.size();
    }

    private C one() {
        return sphere.shape().radius().complete().getStructure().one();
    }

    private double[] towardsViewer(Projection<C, C> projection) {
        return Drawing.doubles(projection.towardsViewer(sphere.location().complete()));
    }

    private double[] center() {
        return Drawing.doubles(sphere.location().complete());
    }

    private double radius() {
        return sphere.shape().radius().doubleValue();
    }

    @Override
    public double distance(Projection<C, C> projection) {
        double[] eye = Drawing.eye(projection);
        double[] c = center();
        return eye != null ? Math.sqrt(Drawing.dot(Drawing.minus(eye, c), Drawing.minus(eye, c))) : -c[2];
    }

    /**
     * A sphere hides the same, turning or not.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        return new SphereOccluder(center(), radius(), Drawing.eye(projection), Drawing.eye(projection) == null ? towardsViewer(projection) : null);
    }

}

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

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.Sphere;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.Projection;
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
     * The opacity of the farthest parts. Defaults to 0.4.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.4;

    /**
     * The color to fill the sphere with, as {@code #rrggbb}, or {@code null} (the default) not to fill it.
     */
    private final String fill;

    /**
     * The opacity of the fill. Defaults to 0.6.
     */
    @lombok.Builder.Default
    private final double fillOpacity = 0.6;

    /**
     * Whether the fill is shaded. Defaults to {@code true}.
     */
    @lombok.Builder.Default
    private final boolean shaded = true;

    /**
     * The axis through the poles. Defaults to the y-axis, i.e. vertical.
     */
    private final FieldVector3<E, C> axis;

    /**
     * The angle (in degrees) the meridians are turned around the axis. Defaults to 0.
     */
    private final double startAngle;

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
     * A circle in space, in doubles: {@code center + radius (cos θ u + sin θ v)}.
     */
    private record Circle(double[] center, double radius, double[] u, double[] v) {
        double[] at(double theta) {
            double c = Math.cos(theta);
            double s = Math.sin(theta);
            return new double[]{
                center[0] + radius * (c * u[0] + s * v[0]),
                center[1] + radius * (c * u[1] + s * v[1]),
                center[2] + radius * (c * u[2] + s * v[2])};
        }
    }

    /**
     * An arc to draw: its points in space, and whether it is behind the sphere.
     */
    private record Arc(List<double[]> points, boolean hidden) {
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(sphere.toString()));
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
        for (int f = 0; f < count; f++) {
            double turn = (turning ? Math.PI / meridians * f / (count - 1) : 0) + Math.toRadians(startAngle);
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
            draw(g, frameArcs, 1, projection, occluders, stroke);
        }
        if (fill != null) {
            fill(g, outlinePoints, projection);
        }
        if (hiddenEdges == SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, frameArcs, 1, projection, occluders, stroke);
        }
        draw(g, frameArcs, 0, projection, occluders, stroke);
        for (List<double[]> part : split(outlinePoints, occluders, false)) {
            polyline(g, part, projection, stroke, opacity(part), occluders.stream().anyMatch(o -> o.hides(middle(part))));
        }
    }

    /**
     * Draws the visible ({@code which} 0) or hidden (1) arcs of all circles.
     */
    private void draw(Element g, List<List<Arc[]>> frameArcs, int which, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        int circles = frameArcs.get(0).size();
        for (int c = 0; c < circles; c++) {
            Arc arc = frameArcs.get(0).get(c)[which];
            if (frameArcs.size() == 1) {
                // standing still: split where other solids hide it
                for (List<double[]> part : split(arc.points(), occluders, arc.hidden())) {
                    boolean hidden = arc.hidden() || occluders.stream().anyMatch(o -> o.hides(middle(part)));
                    if (hidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                        continue;
                    }
                    polyline(g, part, projection, stroke, opacity(part), hidden);
                }
            } else {
                Element line = polyline(g, arc.points(), projection, stroke, opacity(arc.points()), arc.hidden());
                int circle = c;
                List<String> points = frameArcs.stream().map(f -> points(f.get(circle)[which].points(), projection)).toList();
                if (points.stream().distinct().count() > 1) {
                    Duration step = period.dividedBy(2L * meridians);
                    Drawing.animate(line, "points", points, step, false, false);
                    Drawing.animate(line, "stroke-opacity",
                        frameArcs.stream().map(f -> Drawing.format(opacity(f.get(circle)[which].points()), 2)).toList(), step, false, false);
                }
            }
        }
    }

    private Element polyline(Element g, List<double[]> points3, Projection<C, C> projection, String stroke, double opacity, boolean hidden) {
        Element polyline = createElement(g.getOwnerDocument(), "polyline");
        polyline.setAttribute("points", points(points3, projection));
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
        g.appendChild(polyline);
        return polyline;
    }

    private void fill(Element g, List<double[]> outline, Projection<C, C> projection) {
        Element polygon = createElement(g.getOwnerDocument(), "polygon");
        polygon.setAttribute("points", points(outline, projection));
        polygon.setAttribute("stroke", "none");
        polygon.setAttribute("fill-opacity", Drawing.format(fillOpacity, 2));
        if (shaded) {
            // brightest where the surface faces the light: towards the upper left
            Element gradient = createElement(g.getOwnerDocument(), "radialGradient");
            String id = "shade-" + (g.getOwnerDocument().getElementsByTagName("radialGradient").getLength()
                + g.getElementsByTagName("radialGradient").getLength());
            gradient.setAttribute("id", id);
            gradient.setAttribute("cx", "0.5");
            gradient.setAttribute("cy", "0.5");
            gradient.setAttribute("r", "0.5");
            gradient.setAttribute("fx", Drawing.format(0.5 + 0.5 * Drawing.LIGHT[0], 2));
            gradient.setAttribute("fy", Drawing.format(0.5 + 0.5 * Drawing.LIGHT[1], 2));
            gradient.appendChild(stop(g, "0", Drawing.shade(fill, 1)));
            gradient.appendChild(stop(g, "1", Drawing.shade(fill, Drawing.AMBIENT)));
            Drawing.defs(g).appendChild(gradient);
            polygon.setAttribute("fill", "url(#" + id + ")");
        } else {
            polygon.setAttribute("fill", Drawing.shade(fill, 1));
        }
        g.appendChild(polygon);
    }

    private static Element stop(Element g, String offset, String color) {
        Element stop = createElement(g.getOwnerDocument(), "stop");
        stop.setAttribute("offset", offset);
        stop.setAttribute("stop-color", color);
        return stop;
    }

    /**
     * Splits the points in runs that are, and runs that aren't, hidden by other solids. Neighbouring runs share a point.
     */
    private static List<List<double[]>> split(List<double[]> points, List<Occluder> occluders, boolean alreadyHidden) {
        if (occluders.isEmpty() || alreadyHidden) {
            return List.of(points);
        }
        List<List<double[]>> result = new ArrayList<>();
        List<double[]> current = new ArrayList<>();
        Boolean hidden = null;
        for (double[] point : points) {
            boolean h = occluders.stream().anyMatch(o -> o.hides(point));
            if (hidden != null && h != hidden) {
                current.add(point);
                result.add(current);
                current = new ArrayList<>();
            }
            current.add(point);
            hidden = h;
        }
        if (current.size() > 1) {
            result.add(current);
        }
        return result;
    }

    private static double[] middle(List<double[]> points) {
        if (points.size() == 2) {
            double[] a = points.get(0);
            double[] b = points.get(1);
            return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
        }
        return points.get(points.size() / 2);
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
        double[] eye = eye(projection);
        if (eye != null) {
            // (p - c)·(e - p) = (p - c)·(e - c) - r²
            w = minus(eye, c);
            constant = dot(minus(circle.center(), c), w) - r * r;
        } else {
            w = towardsViewer(projection);
            constant = dot(minus(circle.center(), c), w);
        }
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
        return new Arc[]{
            new Arc(sample(circle, phase - halfWidth, phase + halfWidth), false),
            new Arc(sample(circle, phase + halfWidth, phase + 2 * Math.PI - halfWidth), true)
        };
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
        double[] c = center();
        double r = radius();
        double[] eye = eye(projection);
        double[] w = eye != null ? minus(eye, c) : towardsViewer(projection);
        double distance = Math.sqrt(dot(w, w));
        double[] unit = {w[0] / distance, w[1] / distance, w[2] / distance};
        double[][] perpendicular = perpendicular(unit);
        if (eye == null) {
            return new Circle(c, r, perpendicular[0], perpendicular[1]);
        }
        double shift = r * r / distance;
        return new Circle(
            new double[]{c[0] + shift * unit[0], c[1] + shift * unit[1], c[2] + shift * unit[2]},
            r * Math.sqrt(Math.max(0, 1 - r * r / (distance * distance))),
            perpendicular[0], perpendicular[1]);
    }

    /**
     * The axis through the poles, and two directions perpendicular to it (and to each other).
     */
    private double[][] basis() {
        double[] k = axis == null ? new double[]{0, 1, 0} : doubles(axis);
        double length = Math.sqrt(dot(k, k));
        k = new double[]{k[0] / length, k[1] / length, k[2] / length};
        double[][] perpendicular = perpendicular(k);
        return new double[][]{k, perpendicular[0], perpendicular[1]};
    }

    private static double[][] perpendicular(double[] k) {
        double[] other = Math.abs(k[2]) < 0.9 ? new double[]{0, 0, 1} : new double[]{1, 0, 0};
        double[] u = cross(k, other);
        double length = Math.sqrt(dot(u, u));
        u = new double[]{u[0] / length, u[1] / length, u[2] / length};
        return new double[][]{u, cross(k, u)};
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

    private String points(List<double[]> points3, Projection<C, C> projection) {
        StringJoiner result = new StringJoiner(" ");
        for (double[] p : points3) {
            double[] projected = project(p, projection);
            result.add(SVG3DGroup.coordinate(projected[0]) + "," + SVG3DGroup.coordinate(projected[1]));
        }
        return result.toString();
    }

    /**
     * Projects a point given in doubles. A {@link CentralProjection} is calculated in doubles; other projections in
     * the field.
     */
    private double[] project(double[] p, Projection<C, C> projection) {
        double[] eye = eye(projection);
        if (eye != null) {
            double factor = eye[2] / (eye[2] - p[2]);
            return new double[]{eye[0] + (p[0] - eye[0]) * factor, eye[1] + (p[1] - eye[1]) * factor};
        }
        C one = sphere.shape().radius().complete().getStructure().one();
        FieldVector2<C, C> projected = projection.project(FieldVector3.of(one.times(p[0]), one.times(p[1]), one.times(p[2])));
        return new double[]{projected.getX().doubleValue(), projected.getY().doubleValue()};
    }

    private static double[] eye(Projection<?, ?> projection) {
        return projection instanceof CentralProjection<?, ?> central ? doubles(central.eye()) : null;
    }

    private double[] towardsViewer(Projection<C, C> projection) {
        return doubles(projection.towardsViewer(sphere.location().complete()));
    }

    private double[] center() {
        return doubles(sphere.location().complete());
    }

    private double radius() {
        return sphere.shape().radius().doubleValue();
    }

    @Override
    public double distance(Projection<C, C> projection) {
        double[] eye = eye(projection);
        double[] c = center();
        return eye != null ? Math.sqrt(dot(minus(eye, c), minus(eye, c))) : -c[2];
    }

    /**
     * A sphere hides the same, turning or not.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        return new SphereOccluder(center(), radius(), eye(projection), eye(projection) == null ? towardsViewer(projection) : null);
    }

    private static double[] doubles(FieldVector3<?, ?> v) {
        return new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()};
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}

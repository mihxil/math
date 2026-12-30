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
import java.util.function.*;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.Torus;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;

import static org.meeuw.math.DoubleUtils.*;
import static org.meeuw.math.svg.SVG.createElement;
import static org.meeuw.math.svg.dim3.Drawing.*;

/**
 * Draws a {@link Torus}: its outline, a number of {@link #meridians}, the circles of the tube, and of
 * {@link #parallels}, the circles around its axis.
 * <p>
 * Unlike the other round solids, a torus is not convex, so it hides parts of itself: a point of it is seen if it faces
 * the viewer, and if the line of sight from it does not hit the torus again. That is found by marching along the line
 * of sight, by the distance to the torus, which is known exactly, so that no part of it is passed over ("sphere
 * tracing"). The outline is where the lines of sight touch it: on the circle of the tube around the angle {@code φ}, of
 * center {@code c} and with the unit vectors {@code ρ} (away from the axis) and {@code y}, the normal is
 * {@code n = cos θ ρ + sin θ y}, and it is on the outline if {@code n · (c + r n - e) = 0} for the eye {@code e}: so
 * {@code a cos θ + b sin θ = -r} with {@code a = ρ · (c - e)} and {@code b = y · (c - e)}, which has two solutions, or
 * none where the line of sight goes along the tube (calculated by us). The parts of the outline behind the torus, like
 * that of the hole behind the tube, are drawn like the lines behind it.
 * <p>
 * With a {@link #fill} color it is filled: its surface, in small faces, of which those that face the viewer are painted
 * from back to front, each shaded by the light, in one group with the opacity of the fill, so that the near part of the
 * tube covers the far part.
 * <p>
 * It does not turn yet: with a {@link #period} it is drawn standing still.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Torus#Geometry">Wikipedia: Torus, Geometry</a>
 * @see <a href="https://en.wikipedia.org/wiki/Ray_marching#Sphere_tracing">Wikipedia: Ray marching, Sphere tracing</a>
 * @see <a href="https://en.wikipedia.org/wiki/Painter%27s_algorithm">Wikipedia: Painter's algorithm</a>
 * @since 1.1
 */
@lombok.Builder
public class SVGTorus<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVGSolidGroup<E, C> {

    /**
     * Settings for only tori, to pass to {@link SVGSolidsDocument#addSolid}: they are ignored for any other kind.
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

    /**
     * The number of points of the outline per turn around the axis. Our choice.
     */
    private static final int OUTLINE_POINTS = 360;

    /**
     * The number of faces of the fill, around the axis, and around the tube. Our choice: small enough not to be seen as
     * faces, few enough to keep the drawing small.
     */
    private static final int FACES_AROUND = 48;
    private static final int FACES_TUBE = 24;

    /**
     * How far each face is widened, in the drawing, away from its middle, so that no seams show between the faces
     * where they are anti-aliased. Faces are painted from back to front, so each covers that of the one before it,
     * with its shading. Our choice.
     */
    private static final double OVERLAP = 0.5;

    /**
     * How often the place where a line goes from seen to not seen is bisected. Our choice.
     */
    private static final int BISECTIONS = 24;

    private final LocatedSolid<E, C, Torus<E, C>> torus;

    /**
     * The number of circles of the tube. Defaults to 12, i.e. every 30°.
     */
    @lombok.Builder.Default
    private final int meridians = 12;

    /**
     * The number of circles around the axis, evenly spread around the tube. Defaults to 6, i.e. every 60°.
     */
    @lombok.Builder.Default
    private final int parallels = 6;

    /**
     * The number of points of each circle of the tube; those around the axis get as many times more as they are
     * longer. Defaults to 48.
     */
    @lombok.Builder.Default
    private final int points = 48;

    /**
     * How to draw the parts of the lines that are behind it. Defaults to {@link SVGPolyhedron.HiddenEdges#DASHED}.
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
     * Whether to draw the rectangular cuboid around it, with its sides parallel to the axes.
     */
    private final boolean circumscribedCuboid;

    /**
     * Whether to draw dots where it touches its circumscribed sphere and cuboid, if they are drawn.
     */
    private final boolean touchingPoints;

    /**
     * The axis it would turn around. Not used yet: it does not turn.
     */
    private final FieldVector3<E, C> axis;

    /**
     * The point it would turn around. Not used yet: it does not turn.
     */
    private final FieldVector3<C, C> turningPoint;

    /**
     * Not used yet: it is drawn standing still.
     */
    private final Duration period;

    /**
     * Not used yet: it is drawn standing still.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    /**
     * A run of points of a line, in space, and whether it is behind the torus.
     */
    private record Run(List<double[]> points, boolean hidden) {
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(torus.toString()));
        color(g, fill);
        Element behind = Circumscribed.behind(g);
        Projection<C, C> projection = svgDocument.projection();
        List<Occluder> occluders = svgDocument.occluders(this);
        Seen seen = seen(projection);
        List<Run> runs = new ArrayList<>();
        double major = seen.major();
        double minor = seen.minor();
        for (int k = 0; k < meridians; k++) {
            double phi = 2 * Math.PI * k / meridians;
            runs.addAll(runs(theta -> seen.surface(phi, theta), seen::selfHidden, 0, 2 * Math.PI, points, true));
        }
        int around = (int) Math.ceil(points * (major + minor) / minor);
        for (int k = 0; k < parallels; k++) {
            double theta = 2 * Math.PI * k / parallels;
            runs.addAll(runs(phi -> seen.surface(phi, theta), seen::selfHidden, 0, 2 * Math.PI, around, true));
        }
        List<Run> outline = outline(seen);
        String stroke = svgDocument.stroke();
        // from back to front
        if (hiddenEdges != SVGPolyhedron.HiddenEdges.HIDDEN && hiddenEdges != SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, runs, true, seen, projection, occluders, stroke);
            draw(g, outline, true, seen, projection, occluders, stroke);
        }
        if (fill != null) {
            fill(g, seen, projection, svgDocument.lightDirection(), svgDocument.shade());
        }
        if (hiddenEdges == SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, runs, true, seen, projection, occluders, stroke);
            draw(g, outline, true, seen, projection, occluders, stroke);
        }
        draw(g, runs, false, seen, projection, occluders, stroke);
        draw(g, outline, false, seen, projection, occluders, stroke);
        Circumscribed.draw(svgDocument, behind, g, torus, circumscribedSphere, circumscribedCuboid, touchingPoints,
            null, null, null, frames);
    }

    /**
     * How the viewer sees the torus, all in its own coordinates, in which its axis is the y-axis, and its center the
     * origin: from the {@code eye}, or, for a parallel projection, from the direction {@code towards} the viewer.
     */
    private record Seen(double[] center, double[][] axes, double major, double minor, double[] eye, double[] towards) {

        double[] toSpace(double[] q) {
            double[] p = center.clone();
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    p[j] += q[i] * axes[i][j];
                }
            }
            return p;
        }

        double[] fromSpace(double[] p) {
            double[] d = minus(p, center);
            return new double[]{dot(d, axes[0]), dot(d, axes[1]), dot(d, axes[2])};
        }

        double[] directionToSpace(double[] q) {
            return minus(toSpace(q), center);
        }

        /**
         * The point at the angle {@code phi} around the axis, and {@code theta} around the tube, and the normal there:
         * six numbers.
         */
        double[] surface(double phi, double theta) {
            double distance = major + minor * Math.cos(theta);
            return new double[]{
                distance * Math.cos(phi), minor * Math.sin(theta), distance * Math.sin(phi),
                Math.cos(theta) * Math.cos(phi), Math.sin(theta), Math.cos(theta) * Math.sin(phi)};
        }

        /**
         * The distance of a point to the torus: negative inside it.
         *
         * @see <a href="https://iquilezles.org/articles/distfunctions/">Inigo Quilez: distance functions, Torus</a>
         */
        double distance(double[] q) {
            return Math.hypot(Math.hypot(q[0], q[2]) - major, q[1]) - minor;
        }

        /**
         * The direction from the point to the viewer, of length 1.
         */
        double[] toViewer(double[] q) {
            return eye != null ? normalize(minus(eye, q)) : towards;
        }

        /**
         * Whether the point of the surface (with its normal, as from {@link #surface}) is not seen: if it does not face
         * the viewer, or if the torus is in the way.
         */
        boolean selfHidden(double[] surface) {
            double[] q = Arrays.copyOf(surface, 3);
            double[] n = Arrays.copyOfRange(surface, 3, 6);
            return dot(n, toViewer(q)) <= 0 || inTheWay(q, 0.02 * minor);
        }

        /**
         * Whether the line of sight from the point hits the torus, from the given distance from it on: by marching along
         * it, by the distance to the torus, until it hits it, or leaves the sphere around it, or reaches the eye.
         */
        boolean inTheWay(double[] q, double start) {
            double[] d = toViewer(q);
            double b = dot(q, d);
            double outer = major + minor;
            double discriminant = b * b - (dot(q, q) - outer * outer);
            if (discriminant <= 0) {
                return false;
            }
            double end = -b + Math.sqrt(discriminant);
            if (eye != null) {
                end = Math.min(end, length(minus(eye, q)));
            }
            double t = start;
            for (int i = 0; i < 10_000 && t < end; i++) {
                double[] x = {q[0] + t * d[0], q[1] + t * d[1], q[2] + t * d[2]};
                double distance = distance(x);
                if (distance < 1e-6 * minor) {
                    return true;
                }
                t += Math.max(distance, 1e-3 * minor);
            }
            return false;
        }
    }

    private Seen seen(Projection<C, C> projection) {
        Torus<E, C> shape = torus.shape();
        Rotation<C> orientation = torus.orientation();
        C one = torus.location().complete().getX().getStructure().one();
        C zero = one.getStructure().zero();
        List<FieldVector3<C, C>> units = List.of(FieldVector3.of(one, zero, zero), FieldVector3.of(zero, one, zero), FieldVector3.of(zero, zero, one));
        double[][] axes = new double[3][];
        for (int i = 0; i < 3; i++) {
            FieldVector3<C, C> turned = orientation.rotate(units.get(i));
            axes[i] = doubles(turned);
        }
        double[] center = doubles(torus.location().complete());
        double[] eye = eye(projection);
        Seen withoutView = new Seen(center, axes, shape.majorRadius().doubleValue(), shape.minorRadius().doubleValue(), null, null);
        if (eye != null) {
            return new Seen(center, axes, withoutView.major(), withoutView.minor(), withoutView.fromSpace(eye), null);
        }
        double[] towards = normalize(doubles(projection.towardsViewer(torus.location().complete())));
        double[] inTorus = {dot(towards, axes[0]), dot(towards, axes[1]), dot(towards, axes[2])};
        return new Seen(center, axes, withoutView.major(), withoutView.minor(), null, inTorus);
    }

    /**
     * The runs of a line, given by its points (and normals) for the parameter from {@code from} to {@code to}, of the
     * points that are, and that aren't, hidden. Where that changes between two of the {@code count} samples, it is
     * bisected, and the run ends there, where the next one starts. A closed line starts again where it ends.
     */
    private List<Run> runs(DoubleFunction<double[]> line, Predicate<double[]> hidden, double from, double to, int count, boolean closed) {
        List<Run> result = new ArrayList<>();
        List<double[]> current = new ArrayList<>();
        double previous = from;
        boolean previousHidden = hidden.test(line.apply(from));
        current.add(Arrays.copyOf(line.apply(from), 3));
        for (int i = 1; i <= count; i++) {
            double s = from + (to - from) * i / count;
            double[] here = line.apply(s);
            boolean isHidden = hidden.test(here);
            if (isHidden != previousHidden) {
                double a = previous;
                double b = s;
                for (int j = 0; j < BISECTIONS; j++) {
                    double middle = (a + b) / 2;
                    if (hidden.test(line.apply(middle)) == previousHidden) {
                        a = middle;
                    } else {
                        b = middle;
                    }
                }
                double[] change = Arrays.copyOf(line.apply((a + b) / 2), 3);
                current.add(change);
                result.add(new Run(current, previousHidden));
                current = new ArrayList<>();
                current.add(change);
                previousHidden = isHidden;
            }
            current.add(Arrays.copyOf(here, 3));
            previous = s;
        }
        result.add(new Run(current, previousHidden));
        if (closed && result.size() > 1 && result.get(0).hidden() == previousHidden) {
            // the last run goes on in the first
            List<double[]> joined = new ArrayList<>(current);
            joined.addAll(result.get(0).points().subList(1, result.get(0).points().size()));
            result.set(0, new Run(joined, previousHidden));
            result.remove(result.size() - 1);
        }
        return result;
    }

    /**
     * The outline: for each angle around the axis the two points of the circle of the tube there where the lines of
     * sight touch it, if they do. Where they stop touching it, both of these points end in one.
     */
    private List<Run> outline(Seen seen) {
        DoubleFunction<double[]> solution = phi -> {
            double[] rho = {Math.cos(phi), 0, Math.sin(phi)};
            double a;
            double b;
            double right;
            if (seen.eye() != null) {
                double[] d = minus(new double[]{seen.major() * rho[0], 0, seen.major() * rho[2]}, seen.eye());
                a = dot(rho, d);
                b = d[1];
                right = -seen.minor();
            } else {
                a = dot(rho, seen.towards());
                b = seen.towards()[1];
                right = 0;
            }
            // the angle around which, and how far to either side, the solutions are, or NaN if there are none
            double amplitude = Math.hypot(a, b);
            double cos = right / amplitude;
            return new double[]{Math.atan2(b, a), cos < -1 - 1e-12 || cos > 1 + 1e-12 ? Double.NaN : Math.acos(Math.max(-1, Math.min(1, cos)))};
        };
        Predicate<double[]> hidden = q -> seen.inTheWay(Arrays.copyOf(q, 3), 0.02 * seen.minor());
        List<Run> result = new ArrayList<>();
        // where it touches, as ranges of the angle around the axis
        List<double[]> ranges = new ArrayList<>();
        double step = 2 * Math.PI / OUTLINE_POINTS;
        int gap = -1;
        for (int i = 0; i < OUTLINE_POINTS; i++) {
            if (Double.isNaN(solution.apply(i * step)[1])) {
                gap = i;
                break;
            }
        }
        if (gap < 0) {
            ranges.add(new double[]{0, 2 * Math.PI});
        } else {
            Double start = null;
            for (int i = 1; i <= OUTLINE_POINTS; i++) {
                double phi = (gap + i) * step;
                boolean touches = !Double.isNaN(solution.apply(phi)[1]);
                if (touches && start == null) {
                    start = edge(solution, phi - step, phi);
                } else if (!touches && start != null) {
                    ranges.add(new double[]{start, edge(solution, phi, phi - step)});
                    start = null;
                }
            }
        }
        for (double[] range : ranges) {
            int count = Math.max(8, (int) Math.ceil((range[1] - range[0]) / step));
            boolean closed = gap < 0;
            for (int sign : new int[]{-1, 1}) {
                DoubleFunction<double[]> line = phi -> {
                    double[] s = solution.apply(phi);
                    double width = Double.isNaN(s[1]) ? Math.PI : s[1];
                    return seen.surface(phi, s[0] + sign * width);
                };
                result.addAll(runs(line, hidden, range[0], range[1], count, closed));
            }
        }
        return result;
    }

    /**
     * Between the angle where the lines of sight don't touch the tube and the one where they do, where they start to.
     */
    private static double edge(DoubleFunction<double[]> solution, double outside, double inside) {
        for (int i = 0; i < BISECTIONS * 2; i++) {
            double middle = (outside + inside) / 2;
            if (Double.isNaN(solution.apply(middle)[1])) {
                outside = middle;
            } else {
                inside = middle;
            }
        }
        return inside;
    }

    /**
     * Draws the runs that are, or that aren't, hidden behind the torus itself, and splits those that aren't where other
     * solids hide them.
     */
    private void draw(Element g, List<Run> runs, boolean hidden, Seen seen, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        for (Run run : runs) {
            if (run.hidden() != hidden || run.points().size() < 2) {
                continue;
            }
            List<double[]> inSpace = run.points().stream().map(seen::toSpace).toList();
            for (List<double[]> part : split(inSpace, occluders, run.hidden())) {
                boolean isHidden = run.hidden() || occluders.stream().anyMatch(o -> o.hides(middle(part)));
                if (isHidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                    continue;
                }
                polyline(g, part, projection, stroke, opacity(part, seen), isHidden);
            }
        }
    }

    private void polyline(Element g, List<double[]> points3, Projection<C, C> projection, String stroke, double opacity, boolean hidden) {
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
    }

    /**
     * Fills it: the small faces of its surface that face the viewer, from back to front, each in the color of the
     * torus, inherited from its group, and shaded, in one group with the opacity of the fill.
     */
    private void fill(Element g, Seen seen, Projection<C, C> projection, double[] light, Shade shade) {
        Element group = faceGroup(g, hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN ? 1 : fillOpacity);
        record Face(List<double[]> corners, double distance, double brightness) {
        }
        List<Face> faces = new ArrayList<>();
        for (int i = 0; i < FACES_AROUND; i++) {
            double phi0 = 2 * Math.PI * i / FACES_AROUND;
            double phi1 = 2 * Math.PI * (i + 1) / FACES_AROUND;
            for (int j = 0; j < FACES_TUBE; j++) {
                double theta0 = 2 * Math.PI * j / FACES_TUBE;
                double theta1 = 2 * Math.PI * (j + 1) / FACES_TUBE;
                double[] middle = seen.surface((phi0 + phi1) / 2, (theta0 + theta1) / 2);
                double[] q = Arrays.copyOf(middle, 3);
                double[] normal = Arrays.copyOfRange(middle, 3, 6);
                if (dot(normal, seen.toViewer(q)) <= 0) {
                    continue;
                }
                List<double[]> corners = new ArrayList<>();
                for (double[] corner : new double[][]{{phi0, theta0}, {phi1, theta0}, {phi1, theta1}, {phi0, theta1}}) {
                    corners.add(seen.toSpace(Arrays.copyOf(seen.surface(corner[0], corner[1]), 3)));
                }
                double distance = seen.eye() != null ? length(minus(seen.eye(), q)) : -dot(q, seen.towards());
                double brightness = shaded ? brightness(seen.directionToSpace(normal), light) : 1;
                faces.add(new Face(corners, distance, brightness));
            }
        }
        faces.sort(Comparator.comparingDouble(Face::distance).reversed());
        for (Face face : faces) {
            polygon(group, face.corners(), projection);
            if (shaded && shade.needed(face.brightness())) {
                Element shadow = polygon(group, face.corners(), projection);
                shade.shade(shadow, false, face.brightness());
                shade.blend(shadow);
            }
        }
    }

    private Element polygon(Element parent, List<double[]> corners, Projection<C, C> projection) {
        Element polygon = createElement(parent.getOwnerDocument(), "polygon");
        List<double[]> projected = corners.stream().map(c -> project(c, projection, one())).toList();
        double mx = projected.stream().mapToDouble(p -> p[0]).average().orElseThrow();
        double my = projected.stream().mapToDouble(p -> p[1]).average().orElseThrow();
        StringJoiner points = new StringJoiner(" ");
        for (double[] p : projected) {
            double dx = p[0] - mx;
            double dy = p[1] - my;
            double length = Math.hypot(dx, dy);
            double widen = length == 0 ? 0 : OVERLAP / length;
            points.add(SVG3DGroup.coordinate(p[0] + dx * widen) + "," + SVG3DGroup.coordinate(p[1] + dy * widen));
        }
        polygon.setAttribute("points", points.toString());
        polygon.setAttribute("stroke", "none");
        parent.appendChild(polygon);
        return polygon;
    }

    /**
     * The opacity of a line: the average of its points, from 1 at the nearest point of the torus, to
     * {@link #farthestOpacity} at the farthest.
     */
    private double opacity(List<double[]> points3, Seen seen) {
        double depth = seen.major() + seen.minor();
        double sum = 0;
        for (double[] q : points3) {
            double fraction = (seen.center()[2] + depth - q[2]) / (2 * depth);
            sum += 1 - (1 - farthestOpacity) * Math.min(1, Math.max(0, fraction));
        }
        return sum / points3.size();
    }

    private C one() {
        return torus.location().complete().getX().getStructure().one();
    }

    @Override
    public double distance(Projection<C, C> projection) {
        double[] eye = eye(projection);
        double[] c = doubles(torus.location().complete());
        return eye != null ? length(minus(eye, c)) : -c[2];
    }

    /**
     * It hides what is in it, or behind it: the points from which the line of sight hits it. Not convex, so a segment
     * may be hidden in more than one part, which are found by sampling it, see {@link Occluder#sampled}.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        Seen seen = seen(projection);
        return new Occluder() {
            @Override
            public List<double[]> hidden(double[] from, double[] to) {
                return Occluder.sampled(this, from, to);
            }

            @Override
            public boolean hides(double[] point) {
                double[] q = seen.fromSpace(point);
                return seen.distance(q) < 0 || seen.inTheWay(q, 0);
            }
        };
    }
}

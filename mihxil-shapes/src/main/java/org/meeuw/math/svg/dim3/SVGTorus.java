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
 * With a {@link #period}, it turns around the {@link #axis}, in {@link #frames} steps. What is seen of each line then
 * changes, and also in how many parts it is seen: so each line is drawn as a number of parts that are seen, and of parts
 * that are hidden, each of which follows a part from frame to frame, by how much they overlap. A part that appears or
 * disappears grows from, or shrinks to, a point. The fill is then the union of the circles that the balls of radius
 * {@code r} around its central circle are seen as (the torus is swept by them), shaded as a whole: like that of an
 * ellipsoid, and not per face, for the faces could not be painted from back to front in every frame. With a central
 * projection those balls are seen as ellipses, very nearly circles unless it is very near: that is an approximation
 * (ours).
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

    /**
     * The number of balls around the central circle whose union is the fill of a turning torus. Our choice: they are
     * close enough together that their union looks round.
     */
    private static final int DISKS = 72;

    /**
     * The states of a point of a {@link Line}: seen, hidden behind the torus, or not there at all (for the outline,
     * where the lines of sight don't touch the tube).
     */
    private static final int SEEN = 0;
    private static final int HIDDEN = 1;
    private static final int ABSENT = 2;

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
     * A closed line on the torus, for a parameter from 0 to 2π: its points with the normals there (see
     * {@link Seen#surface}), and their states ({@link #SEEN}, {@link #HIDDEN} or {@link #ABSENT}). It is sampled at
     * {@code samples} points to find where its state changes, and, when it turns, every part of it is drawn with
     * {@code turningPoints} points.
     */
    private record Line(DoubleFunction<double[]> at, DoubleToIntFunction state, int samples, int turningPoints) {
    }

    /**
     * A part of a {@link Line}, from one parameter to another, in which all its points have the same state.
     */
    private record Interval(double from, double to, int state) {

        boolean whole() {
            return to - from >= 2 * Math.PI - 1e-9;
        }

        double middle() {
            return (from + to) / 2;
        }
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(torus.toString()));
        color(g, fill);
        Element behind = Circumscribed.behind(g);
        if (frames < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + frames);
        }
        Projection<C, C> projection = svgDocument.projection();
        List<Occluder> occluders = period == null ? svgDocument.occluders(this) : List.of();
        int count = period == null ? 1 : frames;
        List<Seen> seens = new ArrayList<>();
        List<List<Line>> lines = new ArrayList<>();
        List<List<List<Interval>>> intervals = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            Seen seen = seen(projection, 2 * Math.PI * f / count);
            seens.add(seen);
            List<Line> these = lines(seen);
            lines.add(these);
            intervals.add(these.stream().map(SVGTorus::intervals).toList());
        }
        String stroke = svgDocument.stroke();
        // from back to front
        if (hiddenEdges != SVGPolyhedron.HiddenEdges.HIDDEN && hiddenEdges != SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, HIDDEN, seens, lines, intervals, projection, occluders, stroke);
        }
        if (fill != null) {
            if (count == 1) {
                fill(g, seens.get(0), projection, svgDocument.lightDirection(), svgDocument.shade());
            } else {
                fill(g, seens, projection, svgDocument.lightDirection(), svgDocument.shade());
            }
        }
        if (hiddenEdges == SVGPolyhedron.HiddenEdges.VISIBLE) {
            draw(g, HIDDEN, seens, lines, intervals, projection, occluders, stroke);
        }
        draw(g, SEEN, seens, lines, intervals, projection, occluders, stroke);
        Circumscribed.draw(svgDocument, behind, g, torus, circumscribedSphere, circumscribedCuboid, touchingPoints,
            axis == null ? null : axis.complete(), turningPoint, period, frames);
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
            // not Math.hypot, which is much slower, and not needed here
            double fromAxis = Math.sqrt(q[0] * q[0] + q[2] * q[2]) - major;
            return Math.sqrt(fromAxis * fromAxis + q[1] * q[1]) - minor;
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

    /**
     * How it is seen when it has turned by the angle around the {@link #axis}, through the {@link #turningPoint}, like
     * {@link SVGEllipsoid} turns.
     */
    private Seen seen(Projection<C, C> projection, double angle) {
        Torus<E, C> shape = torus.shape();
        Rotation<C> orientation = torus.orientation();
        C one = one();
        C zero = one.getStructure().zero();
        List<FieldVector3<C, C>> units = List.of(FieldVector3.of(one, zero, zero), FieldVector3.of(zero, one, zero), FieldVector3.of(zero, zero, one));
        double[] k = normalize(axis == null ? new double[]{0, 1, 0} : axis.doubleValues());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double[][] oriented = new double[3][];
        double[][] axes = new double[3][];
        for (int i = 0; i < 3; i++) {
            FieldVector3<C, C> turned = orientation.rotate(units.get(i));
            oriented[i] = turned.doubleValues();
            axes[i] = turn(oriented[i], k, cos, sin);
        }
        // so that the turning point stays where it is
        double[] around = turningPoint == null ? new double[]{0, 0, 0} : turningPoint.doubleValues();
        double[] at = new double[3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                at[j] += around[i] * oriented[i][j];
            }
        }
        double[] center = plus(torus.location().complete().doubleValues(), minus(at, turn(at, k, cos, sin)));
        double major = shape.majorRadius().doubleValue();
        double minor = shape.minorRadius().doubleValue();
        double[] eye = eye(projection);
        Seen withoutView = new Seen(center, axes, major, minor, null, null);
        if (eye != null) {
            return new Seen(center, axes, major, minor, withoutView.fromSpace(eye), null);
        }
        double[] towards = normalize(projection.towardsViewer(torus.location().complete()).doubleValues());
        return new Seen(center, axes, major, minor, null, new double[]{dot(towards, axes[0]), dot(towards, axes[1]), dot(towards, axes[2])});
    }

    /**
     * The lines to draw: the {@link #meridians}, the {@link #parallels}, and the two sides of the outline.
     */
    private List<Line> lines(Seen seen) {
        List<Line> result = new ArrayList<>();
        for (int k = 0; k < meridians; k++) {
            double phi = 2 * Math.PI * k / meridians;
            result.add(circle(seen, theta -> seen.surface(phi, theta), points, points / 4));
        }
        int around = (int) Math.ceil(points * (seen.major() + seen.minor()) / seen.minor());
        for (int k = 0; k < parallels; k++) {
            double theta = 2 * Math.PI * k / parallels;
            result.add(circle(seen, phi -> seen.surface(phi, theta), around, points / 2));
        }
        result.add(outline(seen, -1));
        result.add(outline(seen, 1));
        return result;
    }

    private static Line circle(Seen seen, DoubleFunction<double[]> at, int samples, int turningPoints) {
        return new Line(at, s -> seen.selfHidden(at.apply(s)) ? HIDDEN : SEEN, samples, Math.max(8, turningPoints));
    }

    /**
     * One side of the outline: for each angle around the axis the point of the circle of the tube there where a line of
     * sight touches it, if one does. Where they stop touching it, the points of both sides end in one.
     */
    private static Line outline(Seen seen, int sign) {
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
            double cos = right / Math.hypot(a, b);
            return new double[]{Math.atan2(b, a), cos < -1 - 1e-12 || cos > 1 + 1e-12 ? Double.NaN : Math.acos(Math.max(-1, Math.min(1, cos)))};
        };
        DoubleFunction<double[]> at = phi -> {
            double[] s = solution.apply(phi);
            // where they stop touching, both sides are at the angle π from the middle
            double width = Double.isNaN(s[1]) ? Math.PI : s[1];
            return seen.surface(phi, s[0] + sign * width);
        };
        DoubleToIntFunction state = phi -> {
            if (Double.isNaN(solution.apply(phi)[1])) {
                return ABSENT;
            }
            return seen.inTheWay(Arrays.copyOf(at.apply(phi), 3), 0.02 * seen.minor()) ? HIDDEN : SEEN;
        };
        return new Line(at, state, OUTLINE_POINTS, OUTLINE_POINTS / 12);
    }

    /**
     * The parts of a line in which its points have the same state. Where that changes between two of its samples, it is
     * bisected. A part that goes on past 2π is joined with the first one.
     */
    private static List<Interval> intervals(Line line) {
        int count = line.samples();
        List<Interval> result = new ArrayList<>();
        double start = 0;
        double previous = 0;
        int previousState = line.state().applyAsInt(0);
        for (int i = 1; i <= count; i++) {
            double s = 2 * Math.PI * i / count;
            int state = line.state().applyAsInt(s);
            if (state != previousState) {
                double a = previous;
                double b = s;
                for (int j = 0; j < BISECTIONS; j++) {
                    double middle = (a + b) / 2;
                    if (line.state().applyAsInt(middle) == previousState) {
                        a = middle;
                    } else {
                        b = middle;
                    }
                }
                double change = (a + b) / 2;
                result.add(new Interval(start, change, previousState));
                start = change;
                previousState = state;
            }
            previous = s;
        }
        result.add(new Interval(start, 2 * Math.PI, previousState));
        if (result.size() > 1 && result.get(0).state() == previousState) {
            Interval last = result.remove(result.size() - 1);
            result.set(0, new Interval(last.from() - 2 * Math.PI, result.get(0).to(), previousState));
        }
        return result;
    }

    /**
     * The points of a part of a line, in space: {@code n + 1} of them, evenly spread.
     */
    private static List<double[]> sample(Line line, Interval interval, int n, Seen seen) {
        List<double[]> result = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) {
            result.add(seen.toSpace(line.at().apply(interval.from() + (interval.to() - interval.from()) * i / n)));
        }
        return result;
    }

    /**
     * Draws the parts of the lines in the given state. Standing still, they are split where other solids hide them.
     * Turning, each part is followed from frame to frame, see {@link #slots}.
     */
    private void draw(Element g, int state, List<Seen> seens, List<List<Line>> lines, List<List<List<Interval>>> intervals, Projection<C, C> projection, List<Occluder> occluders, String stroke) {
        boolean hidden = state == HIDDEN;
        if (seens.size() == 1) {
            Seen seen = seens.get(0);
            for (int l = 0; l < lines.get(0).size(); l++) {
                Line line = lines.get(0).get(l);
                for (Interval interval : intervals.get(0).get(l)) {
                    if (interval.state() != state) {
                        continue;
                    }
                    int n = Math.max(2, (int) Math.ceil(line.samples() * (interval.to() - interval.from()) / (2 * Math.PI)));
                    for (List<double[]> part : split(sample(line, interval, n, seen), occluders, hidden)) {
                        boolean isHidden = hidden || occluders.stream().anyMatch(o -> o.hides(middle(part)));
                        if (isHidden && hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN) {
                            continue;
                        }
                        polyline(g, part, projection, stroke, opacity(part, seen), isHidden);
                    }
                }
            }
            return;
        }
        for (int l = 0; l < lines.get(0).size(); l++) {
            int index = l;
            List<List<Interval>> perFrame = intervals.stream().map(f -> f.get(index)).toList();
            for (Interval[] slot : slots(perFrame, state)) {
                Interval[] complete = complete(slot, perFrame, state);
                List<String> values = new ArrayList<>();
                List<String> opacities = new ArrayList<>();
                List<double[]> first = null;
                for (int f = 0; f < seens.size(); f++) {
                    Line line = lines.get(f).get(l);
                    List<double[]> points3 = sample(line, complete[f], line.turningPoints(), seens.get(f));
                    if (first == null) {
                        first = points3;
                    }
                    values.add(points(points3, projection, one()));
                    opacities.add(slot[f] == null ? "0" : format(opacity(points3, seens.get(f)), 2));
                }
                Element polyline = polyline(g, first, projection, stroke, 1, hidden);
                polyline.setAttribute("stroke-opacity", opacities.get(0));
                animate(polyline, "points", values);
                animate(polyline, "stroke-opacity", opacities);
            }
        }
    }

    private void animate(Element element, String attribute, List<String> values) {
        if (values.stream().distinct().count() > 1) {
            Drawing.animate(element, attribute, values, period, false);
        }
    }

    /**
     * The parts of a line in the given state, per frame, divided over slots, each of which is drawn as one line: a part
     * goes in the slot of the part of the frame before that it overlaps most, if that is not taken already, or else in a
     * slot that was empty in the frame before, or else in a new one. A slot is {@code null} in the frames it is empty.
     */
    private static List<Interval[]> slots(List<List<Interval>> frames, int state) {
        int count = frames.size();
        List<Interval[]> slots = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            List<Interval> these = frames.get(f).stream().filter(i -> i.state() == state).toList();
            Set<Integer> taken = new HashSet<>();
            boolean[] placed = new boolean[these.size()];
            if (f > 0) {
                record Pair(double overlap, int slot, int part) {
                }
                List<Pair> pairs = new ArrayList<>();
                for (int k = 0; k < slots.size(); k++) {
                    Interval before = slots.get(k)[f - 1];
                    if (before == null) {
                        continue;
                    }
                    for (int j = 0; j < these.size(); j++) {
                        double overlap = overlap(before, these.get(j));
                        if (overlap > 0) {
                            pairs.add(new Pair(overlap, k, j));
                        }
                    }
                }
                pairs.sort(Comparator.comparingDouble(Pair::overlap).reversed());
                for (Pair pair : pairs) {
                    if (!taken.contains(pair.slot()) && !placed[pair.part()]) {
                        slots.get(pair.slot())[f] = these.get(pair.part());
                        taken.add(pair.slot());
                        placed[pair.part()] = true;
                    }
                }
            }
            for (int j = 0; j < these.size(); j++) {
                if (placed[j]) {
                    continue;
                }
                int free = -1;
                for (int k = 0; k < slots.size() && free < 0; k++) {
                    if (!taken.contains(k) && (f == 0 || slots.get(k)[f - 1] == null)) {
                        free = k;
                    }
                }
                if (free < 0) {
                    slots.add(new Interval[count]);
                    free = slots.size() - 1;
                }
                slots.get(free)[f] = these.get(j);
                taken.add(free);
            }
        }
        return slots;
    }

    /**
     * How much two parts of a line overlap, as parameters around the line.
     */
    private static double overlap(Interval a, Interval b) {
        double best = 0;
        for (int k = -2; k <= 2; k++) {
            double shift = 2 * Math.PI * k;
            best = Math.max(best, Math.min(a.to(), b.to() + shift) - Math.max(a.from(), b.from() + shift));
        }
        return best;
    }

    /**
     * A slot in every frame. Where it is empty next to a frame where it is not, it is the part of that frame that overlaps
     * that most, if there is one: there it merged with, or split from, another part, which it then fades into, or out
     * of. Else it is a point, in the middle of the part in the nearest frame in which it is not empty, so that a part
     * grows from where it appears, and shrinks to where it disappears. A part that is all of the
     * line has no ends, so it gets a middle from the frames before and after in which it has: going from the one to the
     * other, so that it doesn't turn suddenly from one frame to the next.
     */
    private static Interval[] complete(Interval[] slot, List<List<Interval>> frames, int state) {
        int count = slot.length;
        Interval[] result = slot.clone();
        for (int f = 0; f < count; f++) {
            Interval here = slot[f];
            if (here != null && !here.whole()) {
                continue;
            }
            if (here == null) {
                Interval merged = merged(slot, frames, f, state);
                if (merged != null) {
                    result[f] = merged;
                    continue;
                }
            }
            int before = nearest(slot, f, -1);
            int after = nearest(slot, f, 1);
            double middle;
            if (after < 0) {
                // it has no ends in any frame
                middle = (here != null ? here : Arrays.stream(slot).filter(Objects::nonNull).findFirst().orElseThrow()).middle();
            } else if (here == null) {
                middle = slot[Math.floorMod(f + after, count)].middle();
                if (before < after) {
                    middle = slot[Math.floorMod(f - before, count)].middle();
                }
            } else {
                double from = slot[Math.floorMod(f - before, count)].middle();
                double to = slot[Math.floorMod(f + after, count)].middle();
                to -= 2 * Math.PI * Math.round((to - from) / (2 * Math.PI));
                middle = from + (to - from) * before / (before + after);
            }
            result[f] = here == null ? new Interval(middle, middle, state) : new Interval(middle - Math.PI, middle + Math.PI, state);
        }
        return result;
    }

    /**
     * The part, in a frame in which the slot is empty, that overlaps most with its part in the frame before or after, or
     * {@code null} if none does. If that part is all of the line, its middle is that of the part it overlaps.
     */
    private static Interval merged(Interval[] slot, List<List<Interval>> frames, int frame, int state) {
        int count = slot.length;
        Interval best = null;
        double most = 0;
        for (int other : new int[]{frame - 1, frame + 1}) {
            Interval there = slot[Math.floorMod(other, count)];
            if (there == null) {
                continue;
            }
            for (Interval candidate : frames.get(frame)) {
                double overlap = candidate.state() == state ? overlap(there, candidate) : 0;
                if (overlap > most) {
                    most = overlap;
                    best = candidate.whole() ? new Interval(there.middle() - Math.PI, there.middle() + Math.PI, state) : candidate;
                }
            }
        }
        return best;
    }

    /**
     * How many frames from the given one, in the given direction, the nearest frame is in which the slot has a part with
     * ends, or -1 if there is none.
     */
    private static int nearest(Interval[] slot, int frame, int direction) {
        for (int d = 1; d <= slot.length; d++) {
            Interval there = slot[Math.floorMod(frame + direction * d, slot.length)];
            if (there != null && !there.whole()) {
                return d;
            }
        }
        return -1;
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
     * Fills a turning torus: the union of the circles that the balls of radius {@code r} around its central circle are
     * seen as, in its color, inherited from its group, and shaded by one radial gradient, from the side the light comes
     * from to the other side, with the brightness of a surface facing the viewer in between: most of what is seen of it
     * faces the viewer more or less. Our approximation.
     */
    private void fill(Element g, List<Seen> seens, Projection<C, C> projection, double[] light, Shade shade) {
        Element group = faceGroup(g, hiddenEdges == SVGPolyhedron.HiddenEdges.HIDDEN ? 1 : fillOpacity);
        String id = "torus-" + (g.getOwnerDocument().getElementsByTagName("clipPath").getLength()
            + g.getElementsByTagName("clipPath").getLength());
        // the circles overlap, so they are not painted, but clip what is: so that it is painted, and shaded, once
        Element disks = createElement(g.getOwnerDocument(), "clipPath");
        disks.setAttribute("id", id + "-disks");
        defs(g).appendChild(disks);
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (int i = 0; i < DISKS; i++) {
            double phi = 2 * Math.PI * i / DISKS;
            List<String> xs = new ArrayList<>();
            List<String> ys = new ArrayList<>();
            List<String> radii = new ArrayList<>();
            for (Seen seen : seens) {
                double[] center = seen.toSpace(new double[]{seen.major() * Math.cos(phi), 0, seen.major() * Math.sin(phi)});
                double[] projected = project(center, projection, one());
                double radius = radius(center, seen.minor(), projection);
                xs.add(SVG3DGroup.coordinate(projected[0]));
                ys.add(SVG3DGroup.coordinate(projected[1]));
                radii.add(SVG3DGroup.coordinate(radius));
                box[0] = Math.min(box[0], projected[0] - radius);
                box[1] = Math.min(box[1], projected[1] - radius);
                box[2] = Math.max(box[2], projected[0] + radius);
                box[3] = Math.max(box[3], projected[1] + radius);
            }
            Element circle = createElement(g.getOwnerDocument(), "circle");
            circle.setAttribute("cx", xs.get(0));
            circle.setAttribute("cy", ys.get(0));
            circle.setAttribute("r", radii.get(0));
            animate(circle, "cx", xs);
            animate(circle, "cy", ys);
            animate(circle, "r", radii);
            disks.appendChild(circle);
        }
        group.appendChild(clipped(g, box, id));
        if (shaded) {
            Element gradient = createElement(g.getOwnerDocument(), "radialGradient");
            gradient.setAttribute("id", id + "-shade");
            gradient.setAttribute("gradientUnits", "userSpaceOnUse");
            Map<String, List<String>> values = new LinkedHashMap<>();
            for (String attribute : List.of("cx", "cy", "r", "fx", "fy")) {
                values.put(attribute, new ArrayList<>());
            }
            for (Seen seen : seens) {
                double[] projected = project(seen.center(), projection, one());
                double r = radius(seen.center(), seen.major() + seen.minor(), projection);
                // brightest where the light comes from, and darkest at the other side, all of it across
                double x = projected[0] + r * light[0];
                double y = projected[1] + r * light[1];
                values.get("cx").add(SVG3DGroup.coordinate(x));
                values.get("cy").add(SVG3DGroup.coordinate(y));
                values.get("r").add(SVG3DGroup.coordinate(2 * r));
                values.get("fx").add(SVG3DGroup.coordinate(x));
                values.get("fy").add(SVG3DGroup.coordinate(y));
            }
            values.forEach((attribute, list) -> {
                gradient.setAttribute(attribute, list.get(0));
                animate(gradient, attribute, list);
            });
            // from its middle, at half the length of the light seen from the front, it is as bright as a surface facing
            // the viewer, until near the far side, where it gets as dark as a surface facing away from the light
            double facing = brightness(new double[]{0, 0, 1}, light);
            gradient.appendChild(stop(g, "0", 1, shade));
            gradient.appendChild(stop(g, format(Math.hypot(light[0], light[1]) / 2, 2), facing, shade));
            gradient.appendChild(stop(g, "0.8", facing, shade));
            gradient.appendChild(stop(g, "1", AMBIENT, shade));
            defs(g).appendChild(gradient);
            Element shadow = clipped(g, box, id);
            shadow.setAttribute("fill", "url(#" + id + "-shade)");
            group.appendChild(shadow);
            shade.blend(shadow);
        }
    }

    /**
     * A rectangle around all of the torus, in every frame, clipped by its circles.
     */
    private static Element clipped(Element g, double[] box, String id) {
        Element rect = createElement(g.getOwnerDocument(), "rect");
        rect.setAttribute("x", SVG3DGroup.coordinate(box[0]));
        rect.setAttribute("y", SVG3DGroup.coordinate(box[1]));
        rect.setAttribute("width", SVG3DGroup.coordinate(box[2] - box[0]));
        rect.setAttribute("height", SVG3DGroup.coordinate(box[3] - box[1]));
        rect.setAttribute("stroke", "none");
        rect.setAttribute("clip-path", "url(#" + id + "-disks)");
        return rect;
    }

    /**
     * How large a length is seen, perpendicular to the line of sight, at a point. With a central projection, its
     * direction matters a little, which is ignored here.
     */
    private double radius(double[] at, double length, Projection<C, C> projection) {
        double[] eye = eye(projection);
        if (eye != null) {
            return length * eye[2] / (eye[2] - at[2]);
        }
        double[] a = project(at, projection, one());
        double[] b = project(new double[]{at[0] + length, at[1], at[2]}, projection, one());
        return Math.hypot(b[0] - a[0], b[1] - a[1]);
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
            Element polygon = polygon(group, face.corners(), projection);
            if (shaded && shade.needed(face.brightness())) {
                Element shadow = (Element) polygon.cloneNode(false);
                group.appendChild(shadow);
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
        double[] c = torus.location().complete().doubleValues();
        return eye != null ? length(minus(eye, c)) : -c[2];
    }

    /**
     * If standing still, it hides what is in it, or behind it: the points from which the line of sight hits it. Not convex, so a segment
     * may be hidden in more than one part, which are found by sampling it, see {@link Occluder#sampled}.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        if (period != null) {
            return null;
        }
        Seen seen = seen(projection, 0);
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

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

import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.DoubleUtils;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import static org.meeuw.math.svg.SVG.createElement;
import static org.meeuw.math.DoubleUtils.*;

/**
 * What drawing solids in SVG shares: animations, colors and light, the {@code <defs>} of a group, and geometry in
 * doubles.
 *
 * @see <a href="https://www.w3.org/TR/SVG11/animate.html">SVG 1.1: Animation</a>
 * @since 1.1
 */
final class Drawing {

    /**
     * Where the light comes from if the document doesn't say: the upper left, in front (y points down). Our choice, as
     * is usual in drawings.
     */
    static final double[] LIGHT = {-1, -1, 1};

    /**
     * How bright surfaces turned away from the light still are.
     */
    static final double AMBIENT = 0.45;

    private Drawing() {
    }

    /**
     * Adds an {@code <animate>} to the element. Continuous values go back to the first one at the end, so that a turn
     * is smooth. Discrete values take each an equal part of the period.
     */
    static void animate(Element element, String attribute, List<String> values, Duration period, boolean discrete) {
        animate(element, attribute, values, period, discrete, true);
    }

    /**
     * Adds an {@code <animate>} to the element.
     *
     * @param close for continuous values, whether to go back to the first value at the end. If not, the last value
     *              must look like the first one, for the animation to repeat smoothly.
     */
    static void animate(Element element, String attribute, List<String> values, Duration period, boolean discrete, boolean close) {
        Element animate = createElement(element.getOwnerDocument(), "animate");
        animate.setAttribute("attributeName", attribute);
        animate.setAttribute("dur", period.toMillis() / 1000d + "s");
        animate.setAttribute("repeatCount", "indefinite");
        StringJoiner joined = new StringJoiner(";");
        values.forEach(joined::add);
        if (discrete) {
            animate.setAttribute("calcMode", "discrete");
            StringJoiner keyTimes = new StringJoiner(";");
            for (int i = 0; i < values.size(); i++) {
                keyTimes.add(format((double) i / values.size(), 4));
            }
            animate.setAttribute("keyTimes", keyTimes.toString());
        } else if (close) {
            joined.add(values.get(0));
        }
        animate.setAttribute("values", joined.toString());
        element.appendChild(animate);
    }

    /**
     * Adds an {@code <animate>} of values that are interpolated, each at its own moment.
     *
     * @param times the moments of the values, as fractions of the period, from 0 to 1
     */
    static void animate(Element element, String attribute, List<String> values, List<Double> times, Duration period) {
        Element animate = createElement(element.getOwnerDocument(), "animate");
        animate.setAttribute("attributeName", attribute);
        animate.setAttribute("dur", period.toMillis() / 1000d + "s");
        animate.setAttribute("repeatCount", "indefinite");
        animate.setAttribute("values", String.join(";", values));
        StringJoiner keyTimes = new StringJoiner(";");
        times.forEach(t -> keyTimes.add(format(t, 4)));
        animate.setAttribute("keyTimes", keyTimes.toString());
        element.appendChild(animate);
    }

    /**
     * Sets the first value, also for renderers that don't animate, and animates the values in steps if they change.
     */
    static void discrete(Element element, String attribute, List<String> values, Duration period) {
        element.setAttribute(attribute, values.get(0));
        if (values.stream().distinct().count() > 1) {
            animate(element, attribute, values, period, true);
        }
    }

    /**
     * Animates an attribute in steps, that has one value while some value is positive, and another while it isn't. It
     * switches at the moment that value changes sign, also between frames: found by interpolating it.
     *
     * @param values   the value at every frame of a turn
     * @param positive the attribute while the value is positive
     * @param other    the attribute while it isn't
     */
    static void discreteBySign(Element element, String attribute, List<Double> values, String positive, String other, Duration period) {
        int count = values.size();
        List<String> result = new ArrayList<>();
        List<Double> times = new ArrayList<>();
        result.add(values.get(0) > 0 ? positive : other);
        times.add(0d);
        for (int k = 0; k < count; k++) {
            double now = values.get(k);
            double next = values.get((k + 1) % count);
            if ((now > 0) != (next > 0)) {
                double at = (k + now / (now - next)) / count;
                if (at > 0 && at < 1) {
                    result.add(next > 0 ? positive : other);
                    times.add(at);
                }
            }
        }
        discrete(element, attribute, result, times, period);
    }

    /**
     * Gives a line round ends and corners. Edges are separate lines, which are not joined where they meet: with flat
     * ends that leaves a wedge open at the outside of a corner, through which the background is seen. Round ends cover
     * the whole corner, whatever its angle. Not for dashed lines, since round ends would make their dashes longer, and
     * their gaps shorter, by the width of the line.
     */
    static void roundEnds(Element line) {
        line.setAttribute("stroke-linecap", "round");
        line.setAttribute("stroke-linejoin", "round");
    }

    /**
     * Sets the {@code pathLength} of a line to its length in space. Its dashes are measured along that, so they stay
     * on the same places of the line when it turns, and look shorter when it is turned away, like the line. Otherwise
     * they are measured on the paper, and as the line gets longer or shorter there, dashes seem to come out of, or
     * disappear in, one end.
     */
    static void pathLength(Element line, List<double[]> points) {
        String length = pathLength(points);
        if (length != null) {
            line.setAttribute("pathLength", length);
        }
    }

    /**
     * The length in space of the line through the points, as a value of {@code pathLength}, or {@code null} if it has
     * none.
     */
    static String pathLength(List<double[]> points) {
        double length = 0;
        for (int i = 1; i < points.size(); i++) {
            double[] a = points.get(i - 1);
            double[] b = points.get(i);
            length += Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1]) + (b[2] - a[2]) * (b[2] - a[2]));
        }
        return length > 1e-9 ? format(length, 2) : null;
    }

    /**
     * Sets the first value, and animates the values in steps if they change, each from its own moment on.
     *
     * @param times the moments the values start, as fractions of the period, the first one 0
     */
    static void discrete(Element element, String attribute, List<String> values, List<Double> times, Duration period) {
        element.setAttribute(attribute, values.get(0));
        if (values.stream().distinct().count() > 1) {
            Element animate = createElement(element.getOwnerDocument(), "animate");
            animate.setAttribute("attributeName", attribute);
            animate.setAttribute("dur", period.toMillis() / 1000d + "s");
            animate.setAttribute("repeatCount", "indefinite");
            animate.setAttribute("calcMode", "discrete");
            animate.setAttribute("values", String.join(";", values));
            StringJoiner keyTimes = new StringJoiner(";");
            times.forEach(t -> keyTimes.add(format(t, 4)));
            animate.setAttribute("keyTimes", keyTimes.toString());
            element.appendChild(animate);
        }
    }

    /**
     * Formats a number with the given number of decimals, like {@code String.format(Locale.ROOT, "%.2f", value)}, but
     * faster, see {@link DoubleUtils#format(double, int, boolean)}.
     */
    static String format(double value, int decimals) {
        return DoubleUtils.format(value, decimals, false);
    }

    /**
     * Formats a coordinate: rounded half up to two decimals, without trailing zeros.
     */
    static String coordinate(double value) {
        return DoubleUtils.format(value, 2, true);
    }

    /**
     * The color of shading: faces get darker by laying this over them, more opaque the darker they are.
     */
    static final String SHADOW = "black";

    /**
     * How surfaces are shaded, by a light of some color. A white light, the default, lays a layer of {@link #SHADOW}
     * over a surface, more opaque the darker it is, which multiplies its color by its brightness. A colored light lays a
     * layer in the color of the light that falls on it over it, which is multiplied with its color
     * ({@code mix-blend-mode: multiply}): the {@link #AMBIENT} light, which is white, and the light itself, as far as
     * the surface faces it. So surfaces turned to the light take its color, and those turned away keep their own.
     *
     * @param color the red, green and blue of the light, from 0 to 1, or {@code null} for white
     * @see <a href="https://www.w3.org/TR/compositing-1/#mix-blend-mode">Compositing and Blending: mix-blend-mode</a>
     */
    record Shade(double @Nullable [] color) {

        static final Shade WHITE = new Shade(null);

        /**
         * @param color a color as {@code #rgb} or {@code #rrggbb}
         * @throws IllegalArgumentException if it is not
         */
        static Shade of(String color) {
            String hex = color.trim();
            if (hex.matches("#\\p{XDigit}{3}")) {
                hex = "#" + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2) + hex.charAt(3) + hex.charAt(3);
            }
            if (!hex.matches("#\\p{XDigit}{6}")) {
                throw new IllegalArgumentException("The color of the light must be like #ffcc88, not " + color);
            }
            double[] rgb = new double[3];
            for (int i = 0; i < 3; i++) {
                rgb[i] = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            }
            return rgb[0] == 1 && rgb[1] == 1 && rgb[2] == 1 ? WHITE : new Shade(rgb);
        }

        boolean colored() {
            return color != null;
        }

        /**
         * The attribute of the layer (or of a stop of its gradient) that changes with the brightness.
         */
        String attribute(boolean stop) {
            return color == null ? (stop ? "stop-opacity" : "fill-opacity") : (stop ? "stop-color" : "fill");
        }

        /**
         * The value of the {@link #attribute(boolean)} for the given brightness: the opacity of the {@link #SHADOW},
         * or the color of the light that falls on it.
         */
        String value(double brightness) {
            if (color == null) {
                return shadowOpacity(brightness);
            }
            StringBuilder hex = new StringBuilder("#");
            for (double c : color) {
                long channel = Math.round(255 * Math.min(1, Math.max(0, AMBIENT + (brightness - AMBIENT) * c)));
                hex.append(String.format(Locale.ROOT, "%02x", channel));
            }
            return hex.toString();
        }

        /**
         * Shades the layer (or a stop of its gradient) for the given brightness.
         */
        void shade(Element element, boolean stop, double brightness) {
            if (color == null) {
                element.setAttribute(stop ? "stop-color" : "fill", SHADOW);
            }
            element.setAttribute(attribute(stop), value(brightness));
        }

        /**
         * Makes the layer multiply, if the light is colored, with only what is in its group: the surface under it.
         */
        void blend(Element layer) {
            if (color != null) {
                layer.setAttribute("style", "mix-blend-mode:multiply");
                ((Element) layer.getParentNode()).setAttribute("style", "isolation:isolate");
            }
        }

        /**
         * Whether a surface of the given brightness needs a layer: only if it isn't lit fully by a white light.
         */
        boolean needed(double brightness) {
            return color != null || brightness < 1;
        }
    }

    /**
     * Sets the color of a solid on its group: its faces have no fill of their own, but inherit this one, and their
     * shading is a layer of {@link #SHADOW} over them. So the color can be changed afterwards, e.g. by CSS, without
     * calculating anything again.
     *
     * @param color any SVG color, or {@code null} for none
     */
    static void color(Element g, String color) {
        if (color != null) {
            g.setAttribute("fill", color);
        }
    }

    /**
     * How opaque the shading of a surface with the given brightness is: {@code 1 - brightness}, so that the color of
     * the surface is multiplied by its brightness.
     */
    static String shadowOpacity(double brightness) {
        return format(1 - brightness, 2);
    }

    /**
     * A group for one face, and its shading, with the opacity of the fill. The opacity is of the group, and not of the
     * face and the shading separately, so that the shading only darkens the face, and not what shows through it.
     */
    static Element faceGroup(Element parent, double opacity) {
        Element group = createElement(parent.getOwnerDocument(), "g");
        if (opacity < 1) {
            group.setAttribute("opacity", format(opacity, 2));
        }
        parent.appendChild(group);
        return group;
    }

    /**
     * How bright a surface with the given normal is: lit from the given direction (of length 1), but at least
     * {@link #AMBIENT}.
     */
    static double brightness(double[] normal, double[] light) {
        double length = Math.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);
        double lit = Math.max(0, (normal[0] * light[0] + normal[1] * light[1] + normal[2] * light[2]) / length);
        return AMBIENT + (1 - AMBIENT) * lit;
    }

    /**
     * The {@code <defs>} of the group, created as its first child if there isn't one yet.
     */
    static Element defs(Element g) {
        NodeList children = g.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child && "defs".equals(child.getLocalName())) {
                return child;
            }
        }
        Element defs = createElement(g.getOwnerDocument(), "defs");
        g.insertBefore(defs, g.getFirstChild());
        return defs;
    }
    /**
     * Projects a point given in doubles. A {@link CentralProjection} is calculated in doubles; other projections in
     * the field of {@code one}.
     */
    static <C extends CompleteScalarFieldElement<C>> double[] project(double[] p, Projection<C, C> projection, C one) {
        double[] eye = eye(projection);
        if (eye != null) {
            double factor = eye[2] / (eye[2] - p[2]);
            return new double[]{eye[0] + (p[0] - eye[0]) * factor, eye[1] + (p[1] - eye[1]) * factor};
        }
        FieldVector2<C, C> projected = projection.project(FieldVector3.of(one.times(p[0]), one.times(p[1]), one.times(p[2])));
        return new double[]{projected.getX().doubleValue(), projected.getY().doubleValue()};
    }

    /**
     * The projected points, as the value of a {@code points} attribute.
     */
    static <C extends CompleteScalarFieldElement<C>> String points(List<double[]> points3, Projection<C, C> projection, C one) {
        StringJoiner result = new StringJoiner(" ");
        for (double[] p : points3) {
            double[] projected = project(p, projection, one);
            result.add(SVG3DGroup.coordinate(projected[0]) + "," + SVG3DGroup.coordinate(projected[1]));
        }
        return result.toString();
    }

    /**
     * A circle in space, in doubles: {@code center + radius (cos θ u + sin θ v)}.
     */
    record Circle(double[] center, double radius, double[] u, double[] v) {
        double[] at(double theta) {
            double c = Math.cos(theta);
            double s = Math.sin(theta);
            return new double[]{
                center[0] + radius * (c * u[0] + s * v[0]),
                center[1] + radius * (c * u[1] + s * v[1]),
                center[2] + radius * (c * u[2] + s * v[2])};
        }

        /**
         * {@code count + 1} points around the circle, the last one again the first.
         */
        List<double[]> points(int count) {
            List<double[]> result = new ArrayList<>();
            for (int i = 0; i <= count; i++) {
                result.add(at(2 * Math.PI * i / count));
            }
            return result;
        }
    }

    /**
     * The outline of a sphere: the circle where the lines of sight touch it. Seen from an eye, that is a smaller circle,
     * nearer to the eye than the center; seen in a parallel projection, the great circle across the direction towards
     * the viewer. Calculated by us.
     *
     * @param towardsViewer the direction towards the viewer, for a projection without an eye
     */
    static Circle outline(double[] c, double r, Projection<?, ?> projection, double[] towardsViewer) {
        double[] eye = eye(projection);
        double[] w = eye != null ? minus(eye, c) : towardsViewer;
        double distance = length(w);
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
     * The eye of a {@link CentralProjection}, or {@code null}.
     */
    static double[] eye(Projection<?, ?> projection) {
        return projection instanceof CentralProjection<?, ?> central ? doubles(central.eye()) : null;
    }

    /**
     * Splits the points in runs that are, and runs that aren't, hidden by other solids. Neighbouring runs share a point.
     */
    static List<List<double[]>> split(List<double[]> points, List<Occluder> occluders, boolean alreadyHidden) {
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

    /**
     * A point in the middle of the run of points, to see whether it is hidden.
     */
    static double[] middle(List<double[]> points) {
        if (points.size() == 2) {
            double[] a = points.get(0);
            double[] b = points.get(1);
            return new double[]{(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
        }
        return points.get(points.size() / 2);
    }

    /**
     * Two directions of length 1, perpendicular to {@code k} (of length 1) and to each other.
     */
    static double[][] perpendicular(double[] k) {
        double[] other = Math.abs(k[2]) < 0.9 ? new double[]{0, 0, 1} : new double[]{1, 0, 0};
        double[] u = normalize(cross(k, other));
        return new double[][]{u, cross(k, u)};
    }

    static double[] doubles(FieldVector3<?, ?> v) {
        return new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()};
    }

    /**
     * A stop of a radial gradient that shades a surface: with the given brightness.
     */
    static Element stop(Element g, String offset, double brightness, Shade shade) {
        Element stop = createElement(g.getOwnerDocument(), "stop");
        stop.setAttribute("offset", offset);
        shade.shade(stop, true, brightness);
        return stop;
    }

    /**
     * Turns {@code p} around {@code k} (of length 1), by Rodrigues' rotation formula.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rodrigues%27_rotation_formula">Wikipedia: Rodrigues' rotation formula</a>
     */
    static double[] turn(double[] p, double[] k, double cos, double sin) {
        double[] kxp = cross(k, p);
        double kp = dot(k, p) * (1 - cos);
        return new double[]{
            p[0] * cos + kxp[0] * sin + k[0] * kp,
            p[1] * cos + kxp[1] * sin + k[1] * kp,
            p[2] * cos + kxp[2] * sin + k[2] * kp};
    }
}

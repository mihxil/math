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
import java.util.function.Function;
import java.util.function.UnaryOperator;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws a {@link Polyhedron} as a wire frame: its {@link Polyhedron#edges() edges}, projected with the
 * {@link SVGSolidsDocument#projection() projection} of the document.
 * <p>
 * Edges fade out with depth: from fully opaque at the nearest vertex of the polyhedron to {@link #farthestOpacity} at
 * the farthest one, using a gradient along edges that go far enough into the depth (along the others the opacity
 * changes less than 0.1, and they get their average opacity). Edges of which both
 * {@link Polyhedron#faces() faces} turn away from the viewer are hidden behind the polyhedron itself, and are drawn
 * as {@link #hiddenEdges} says. Other solids don't hide anything.
 * <p>
 * With a {@link #period}, the polyhedron turns around its {@link #axis}, using SVG (SMIL) animation. The rotation is
 * calculated for a number of {@link #frames} per turn, and the browser interpolates between them.
 *
 * @see <a href="https://www.w3.org/TR/SVG11/animate.html">SVG 1.1: Animation</a>
 * @since 1.1
 */
@lombok.Builder
public class SVGPolyhedron<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVG3DGroup<E, C> {

    /**
     * How to draw edges that are hidden behind the polyhedron itself.
     */
    public enum HiddenEdges {
        /**
         * Like the other edges
         */
        VISIBLE,
        /**
         * Dashed
         */
        DASHED,
        /**
         * Not at all
         */
        HIDDEN
    }

    private static final String DASHES = "3,2";

    private static final double GRADIENT_THRESHOLD = 0.1;

    private final LocatedSolid<E, C, ? extends Polyhedron<E, C>> polyhedron;

    /**
     * Whether to also draw the vertices, as dots.
     */
    private final boolean vertices;

    /**
     * How to draw hidden edges. Defaults to {@link HiddenEdges#DASHED}.
     */
    @lombok.Builder.Default
    private final HiddenEdges hiddenEdges = HiddenEdges.DASHED;

    /**
     * The opacity of the farthest parts. Defaults to 0.4. With {@code 1} nothing fades.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.4;

    /**
     * If not {@code null}, the polyhedron turns around once in this time.
     */
    private final Duration period;

    /**
     * The axis to turn around, through the center of the polyhedron. Defaults to the y-axis, i.e. vertical.
     */
    private final FieldVector3<E, C> axis;

    /**
     * The angle (in degrees) the polyhedron is turned around the {@link #axis} before drawing (or turning). Defaults to 0.
     */
    private final double startAngle;

    /**
     * The number of positions per turn that are calculated. Defaults to 72, i.e. every 5°.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    private record EdgeState(FieldVector2<?, ?> from, FieldVector2<?, ?> to, double fromOpacity, double toOpacity, boolean hidden) {
    }

    private record VertexState(FieldVector2<?, ?> at, double opacity, boolean hidden) {
    }

    private record Frame(List<EdgeState> edges, List<VertexState> vertices) {
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(polyhedron.toString()));
        List<Frame> frameList = frames(svgDocument.projection());
        if (frameList.size() == 1) {
            draw(svgDocument, g, frameList.get(0));
        } else {
            animate(svgDocument, g, frameList);
        }
    }

    /**
     * Calculates what to draw, for every frame.
     */
    private List<Frame> frames(Projection<C, C> projection) {
        Polyhedron<E, C> shape = polyhedron.shape();
        FieldVector3<C, C> location = polyhedron.location().complete();
        List<FieldVector3<C, C>> vertexList = shape.vertices().toList();
        List<Edge<C, C>> edges = shape.edges().toList();
        List<Face<C, C>> faces = hiddenEdges == HiddenEdges.VISIBLE ? List.of() : shape.faces().toList();
        List<List<Integer>> edgeFaces = edges.stream().map(e -> containing(faces, e.from(), e.to())).toList();
        List<List<Integer>> vertexFaces = vertexList.stream().map(v -> containing(faces, v)).toList();

        int count = period == null ? 1 : frames;
        if (count < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + count);
        }
        List<Frame> result = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            UnaryOperator<FieldVector3<C, C>> rotate = rotation(shape, f, count);
            Function<FieldVector3<C, C>, FieldVector3<C, C>> place = v -> rotate.apply(v).plus(location);

            boolean[] facing = new boolean[faces.size()];
            for (int i = 0; i < faces.size(); i++) {
                Face<C, C> face = faces.get(i);
                facing[i] = facesViewer(projection, place.apply(face.vertices().get(0)), rotate.apply(face.normal()));
            }
            List<FieldVector3<C, C>> placed = vertexList.stream().map(place).toList();
            double nearest = placed.stream().mapToDouble(SVGPolyhedron::depth).min().orElse(0);
            double farthest = placed.stream().mapToDouble(SVGPolyhedron::depth).max().orElse(0);

            List<EdgeState> edgeStates = new ArrayList<>();
            for (int i = 0; i < edges.size(); i++) {
                FieldVector3<C, C> from = place.apply(edges.get(i).from());
                FieldVector3<C, C> to = place.apply(edges.get(i).to());
                edgeStates.add(new EdgeState(
                    projection.project(from), projection.project(to),
                    opacity(depth(from), nearest, farthest), opacity(depth(to), nearest, farthest),
                    hidden(edgeFaces.get(i), facing)));
            }
            List<VertexState> vertexStates = new ArrayList<>();
            for (int i = 0; i < placed.size(); i++) {
                vertexStates.add(new VertexState(
                    projection.project(placed.get(i)),
                    opacity(depth(placed.get(i)), nearest, farthest),
                    hidden(vertexFaces.get(i), facing)));
            }
            result.add(new Frame(edgeStates, vertexStates));
        }
        return result;
    }

    /**
     * The rotation of frame {@code f}, around the {@link #axis}, using Rodrigues' rotation formula. Without a
     * {@link #startAngle}, frame 0 is not rotated at all, so that a polyhedron that doesn't turn stays exact.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rodrigues%27_rotation_formula">Wikipedia: Rodrigues' rotation formula</a>
     */
    private UnaryOperator<FieldVector3<C, C>> rotation(Polyhedron<E, C> shape, int f, int count) {
        if (f == 0 && startAngle == 0) {
            return v -> v;
        }
        C angle = shape.field().pi().times(2 * f).dividedBy(count)
            .plus(shape.field().pi().times(startAngle).dividedBy(180));
        C cos = angle.cos();
        C sin = angle.sin();
        C one = cos.getStructure().one();
        C zero = cos.getStructure().zero();
        FieldVector3<C, C> direction = axis == null ? FieldVector3.of(zero, one, zero) : axis.complete();
        FieldVector3<C, C> k = direction.dividedBy(direction.abs());
        return v -> v.times(cos)
            .plus(k.cross(v).times(sin))
            .plus(k.times(k.dot(v).times(one.minus(cos))));
    }

    /**
     * Draws a polyhedron that doesn't move. Hidden edges are drawn first, so that the others are drawn over them.
     */
    private void draw(SVGSolidsDocument<E, C> svgDocument, Element g, Frame frame) {
        List<EdgeState> ordered = new ArrayList<>(frame.edges());
        ordered.sort(Comparator.comparing(e -> !e.hidden()));
        for (EdgeState edge : ordered) {
            if (edge.hidden() && hiddenEdges == HiddenEdges.HIDDEN) {
                continue;
            }
            Element line = line(g, edge);
            if (needsGradient(edge)) {
                gradient(svgDocument, g, line, format(edge.fromOpacity()), format(edge.toOpacity()));
            } else {
                line.setAttribute("stroke", svgDocument.stroke());
                line.setAttribute("stroke-opacity", format(averageOpacity(edge)));
            }
            if (edge.hidden() && hiddenEdges == HiddenEdges.DASHED) {
                line.setAttribute("stroke-dasharray", DASHES);
            }
        }
        if (vertices) {
            for (VertexState vertex : frame.vertices()) {
                if (vertex.hidden() && hiddenEdges == HiddenEdges.HIDDEN) {
                    continue;
                }
                dot(g, vertex);
            }
        }
    }

    /**
     * Draws a turning polyhedron: every line (and its gradient) gets animations of its coordinates and opacities.
     */
    private void animate(SVGSolidsDocument<E, C> svgDocument, Element g, List<Frame> frameList) {
        Frame first = frameList.get(0);
        for (int i = 0; i < first.edges().size(); i++) {
            int edge = i;
            Element line = line(g, first.edges().get(edge));
            Element gradient = null;
            if (frameList.stream().anyMatch(f -> needsGradient(f.edges().get(edge)))) {
                List<Element> stops = gradient(svgDocument, g, line, format(first.edges().get(edge).fromOpacity()), format(first.edges().get(edge).toOpacity()));
                gradient = (Element) stops.get(0).getParentNode();
                animate(stops.get(0), "stop-opacity", frameList, f -> format(f.edges().get(edge).fromOpacity()), false);
                animate(stops.get(1), "stop-opacity", frameList, f -> format(f.edges().get(edge).toOpacity()), false);
            } else {
                line.setAttribute("stroke", svgDocument.stroke());
                line.setAttribute("stroke-opacity", format(averageOpacity(first.edges().get(edge))));
                animate(line, "stroke-opacity", frameList, f -> format(averageOpacity(f.edges().get(edge))), false);
            }
            animate(line, gradient, "x1", frameList, f -> f.edges().get(edge).from().getX().doubleValue());
            animate(line, gradient, "y1", frameList, f -> f.edges().get(edge).from().getY().doubleValue());
            animate(line, gradient, "x2", frameList, f -> f.edges().get(edge).to().getX().doubleValue());
            animate(line, gradient, "y2", frameList, f -> f.edges().get(edge).to().getY().doubleValue());
            switch (hiddenEdges) {
                // browsers don't animate from or to 'none', so a solid line is one long dash
                case DASHED -> discrete(line, "stroke-dasharray", frameList, f -> f.edges().get(edge).hidden() ? DASHES : "1,0");
                case HIDDEN -> discrete(line, "visibility", frameList, f -> f.edges().get(edge).hidden() ? "hidden" : "visible");
                default -> { }
            }
        }
        if (vertices) {
            for (int i = 0; i < first.vertices().size(); i++) {
                int vertex = i;
                Element dot = dot(g, first.vertices().get(vertex));
                animate(dot, "cx", frameList, f -> SVG3DGroup.coordinate(f.vertices().get(vertex).at().getX().doubleValue()), false);
                animate(dot, "cy", frameList, f -> SVG3DGroup.coordinate(f.vertices().get(vertex).at().getY().doubleValue()), false);
                animate(dot, "fill-opacity", frameList, f -> format(f.vertices().get(vertex).opacity()), false);
                if (hiddenEdges == HiddenEdges.HIDDEN) {
                    discrete(dot, "visibility", frameList, f -> f.vertices().get(vertex).hidden() ? "hidden" : "visible");
                }
            }
        }
    }

    /**
     * Animates a coordinate of a line, and the same coordinate of its gradient, if it has one.
     */
    private void animate(Element line, Element gradient, String attribute, List<Frame> frameList, Function<Frame, Double> value) {
        animate(line, attribute, frameList, f -> SVG3DGroup.coordinate(value.apply(f)), false);
        if (gradient != null) {
            animate(gradient, attribute, frameList, f -> SVG3DGroup.coordinate(value.apply(f)), false);
        }
    }

    /**
     * Whether the opacity changes enough along the edge to be worth a gradient. Otherwise the edge gets its average
     * opacity, which keeps the document much smaller: most edges of a polyhedron with many faces are short.
     */
    private static boolean needsGradient(EdgeState edge) {
        return Math.abs(edge.fromOpacity() - edge.toOpacity()) >= GRADIENT_THRESHOLD;
    }

    private static double averageOpacity(EdgeState edge) {
        return (edge.fromOpacity() + edge.toOpacity()) / 2;
    }

    private void discrete(Element element, String attribute, List<Frame> frameList, Function<Frame, String> value) {
        // the first frame, also for renderers that don't animate
        element.setAttribute(attribute, value.apply(frameList.get(0)));
        if (frameList.stream().map(value).distinct().count() > 1) {
            animate(element, attribute, frameList, value, true);
        }
    }

    /**
     * Adds an {@code <animate>} to the element. Continuous values go back to the first one at the end, so that the turn
     * is smooth. Discrete values take each an equal part of the period.
     */
    private void animate(Element element, String attribute, List<Frame> frameList, Function<Frame, String> value, boolean discrete) {
        Element animate = createElement(element.getOwnerDocument(), "animate");
        animate.setAttribute("attributeName", attribute);
        animate.setAttribute("dur", period.toMillis() / 1000d + "s");
        animate.setAttribute("repeatCount", "indefinite");
        StringJoiner values = new StringJoiner(";");
        frameList.forEach(f -> values.add(value.apply(f)));
        if (discrete) {
            animate.setAttribute("calcMode", "discrete");
            StringJoiner keyTimes = new StringJoiner(";");
            for (int i = 0; i < frameList.size(); i++) {
                keyTimes.add(format((double) i / frameList.size(), 4));
            }
            animate.setAttribute("keyTimes", keyTimes.toString());
        } else {
            values.add(value.apply(frameList.get(0)));
        }
        animate.setAttribute("values", values.toString());
        element.appendChild(animate);
    }

    private static Element line(Element g, EdgeState edge) {
        Element line = createElement(g.getOwnerDocument(), "line");
        line.setAttribute("x1", SVG3DGroup.coordinate(edge.from().getX().doubleValue()));
        line.setAttribute("y1", SVG3DGroup.coordinate(edge.from().getY().doubleValue()));
        line.setAttribute("x2", SVG3DGroup.coordinate(edge.to().getX().doubleValue()));
        line.setAttribute("y2", SVG3DGroup.coordinate(edge.to().getY().doubleValue()));
        line.setAttribute("stroke-width", "1");
        g.appendChild(line);
        return line;
    }

    private static Element dot(Element g, VertexState vertex) {
        Element dot = createElement(g.getOwnerDocument(), "circle");
        dot.setAttribute("cx", SVG3DGroup.coordinate(vertex.at().getX().doubleValue()));
        dot.setAttribute("cy", SVG3DGroup.coordinate(vertex.at().getY().doubleValue()));
        dot.setAttribute("r", "1.1");
        dot.setAttribute("fill", "#ff0000");
        dot.setAttribute("fill-opacity", format(vertex.opacity()));
        g.appendChild(dot);
        return dot;
    }

    /**
     * Strokes the line with a gradient from one opacity to another.
     * @return the two stops of the gradient
     */
    private static List<Element> gradient(SVGSolidsDocument<?, ?> svgDocument, Element g, Element line, String fromOpacity, String toOpacity) {
        // the gradient must be in user space: the bounding box of a horizontal or vertical line has no height or width
        Element gradient = createElement(g.getOwnerDocument(), "linearGradient");
        // the group is only added to the document after it is filled, so count the gradients in both
        String id = "fade-" + (g.getOwnerDocument().getElementsByTagName("linearGradient").getLength() + g.getElementsByTagName("linearGradient").getLength());
        gradient.setAttribute("id", id);
        gradient.setAttribute("gradientUnits", "userSpaceOnUse");
        for (String attribute : List.of("x1", "y1", "x2", "y2")) {
            gradient.setAttribute(attribute, line.getAttribute(attribute));
        }
        Element fromStop = stop(g, "0", svgDocument.stroke(), fromOpacity);
        Element toStop = stop(g, "1", svgDocument.stroke(), toOpacity);
        gradient.appendChild(fromStop);
        gradient.appendChild(toStop);
        defs(g).appendChild(gradient);
        line.setAttribute("stroke", "url(#" + id + ")");
        return List.of(fromStop, toStop);
    }

    private static Element stop(Element g, String offset, String color, String opacity) {
        Element stop = createElement(g.getOwnerDocument(), "stop");
        stop.setAttribute("offset", offset);
        stop.setAttribute("stop-color", color);
        stop.setAttribute("stop-opacity", opacity);
        return stop;
    }

    private static Element defs(Element g) {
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
     * How far a point is behind the paper. Only differences matter.
     */
    private static double depth(FieldVector3<?, ?> point) {
        return -point.getZ().doubleValue();
    }

    private double opacity(double depth, double nearest, double farthest) {
        if (farthest <= nearest) {
            return 1;
        }
        return 1 - (1 - farthestOpacity) * (depth - nearest) / (farthest - nearest);
    }

    private static String format(double value) {
        return format(value, 2);
    }

    private static String format(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    private static <C extends CompleteScalarFieldElement<C>> boolean facesViewer(Projection<C, C> projection, FieldVector3<C, C> pointOnFace, FieldVector3<C, C> normal) {
        FieldVector3<C, C> towardsViewer = projection.towardsViewer(pointOnFace);
        double tolerance = 1e-9 * towardsViewer.abs().doubleValue() * normal.abs().doubleValue();
        // a face seen exactly edge-on counts as facing the viewer: its edges are on the outline
        return towardsViewer.dot(normal).doubleValue() >= -tolerance;
    }

    /**
     * Whether all given faces turn away from the viewer.
     */
    private static boolean hidden(List<Integer> faces, boolean[] facing) {
        return !faces.isEmpty() && faces.stream().noneMatch(i -> facing[i]);
    }

    /**
     * The indices of the faces that contain all given points.
     */
    @SafeVarargs
    private static <C extends CompleteScalarFieldElement<C>> List<Integer> containing(List<Face<C, C>> faces, FieldVector3<C, C>... points) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < faces.size(); i++) {
            Face<C, C> face = faces.get(i);
            if (Arrays.stream(points).allMatch(p -> face.vertices().stream().anyMatch(v -> close(v, p)))) {
                result.add(i);
            }
        }
        return result;
    }

    private static boolean close(FieldVector3<?, ?> a, FieldVector3<?, ?> b) {
        double distance = 0;
        double size = 0;
        for (int i = 0; i < 3; i++) {
            double ai = a.get(i).doubleValue();
            double bi = b.get(i).doubleValue();
            distance += (ai - bi) * (ai - bi);
            size += ai * ai;
        }
        return distance <= 1e-18 * Math.max(size, 1);
    }
}

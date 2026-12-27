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
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws a {@link Polyhedron} as a wire frame: its {@link Polyhedron#edges() edges}, projected with the
 * {@link SVGSolidsDocument#projection() projection} of the document.
 * <p>
 * Edges fade out with depth: from fully opaque at the nearest vertex of the polyhedron to {@link #farthestOpacity} at
 * the farthest one, using a gradient along edges that go far enough into the depth (along the others the opacity
 * changes less than 0.1, and they get their average opacity). Edges of which both
 * {@link Polyhedron#faces() faces} turn away from the viewer are hidden behind the polyhedron itself, and are drawn
 * as {@link #hiddenEdges} says. So are the parts of edges hidden behind other polyhedra in the document, when neither
 * turns: when turning, only the order of drawing (farther polyhedra first) hides them, which is only right when the
 * faces are {@link #fill filled}.
 * <p>
 * With a {@link #fill} color, the faces are filled (and shaded), and drawn from back to front.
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
    C extends CompleteScalarFieldElement<C>> implements SVGSolidGroup<E, C> {

    /**
     * Settings for only polyhedra, to pass to {@link SVGSolidsDocument#addSolid}: they are ignored for any other kind.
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

        DOTTED,
        /**
         * Not at all
         */
        HIDDEN
    }

    private static final String DASHES = "3,2";
    private static final String DOTS = "1,2";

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
     * The opacity of the farthest parts. Defaults to 0.2, our choice: clearly lighter than the front, but still easy to follow. With {@code 1} nothing fades.
     */
    @lombok.Builder.Default
    private final double farthestOpacity = 0.2;

    /**
     * If not {@code null}, the polyhedron turns around once in this time.
     */
    private final Duration period;

    /**
     * The direction of the axis to turn around, through the {@link #turningPoint}. Defaults to the y-axis, i.e.
     * vertical. It turns from its {@link LocatedSolid#orientation() orientation}.
     */
    private final FieldVector3<E, C> axis;

    /**
     * The number of positions per turn that are calculated. Defaults to 72, i.e. every 5°.
     */
    @lombok.Builder.Default
    private final int frames = 72;

    /**
     * The color to fill the faces with, any SVG color, like {@code #6699cc}. If {@code null} (the default), the faces are not filled.
     * It is set once, on the group of the solid (as its {@code fill}), and the faces inherit it, with their shading
     * laid over them. So it can be changed afterwards, e.g. with CSS, without calculating anything again.
     */
    private final String fill;

    /**
     * The opacity of the filled faces. Defaults to 0.6, so that what is behind them still shows a bit, except when that is {@link HiddenEdges#HIDDEN}: then the fill is opaque.
     */
    @lombok.Builder.Default
    private final double fillOpacity = 0.6;

    /**
     * Whether filled faces are shaded, by a light from the upper left, in front. Defaults to {@code true}.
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
     * @param from3 where the edge starts in space, in doubles
     * @param to3   where it ends
     * @param along the projection of the point at a fraction of the way along the edge
     */
    private record EdgeState(FieldVector2<?, ?> from, FieldVector2<?, ?> to, double fromOpacity, double toOpacity, boolean hidden,
                             double[] from3, double[] to3, DoubleFunction<FieldVector2<?, ?>> along) {

        /**
         * The part of the edge between the fractions {@code start} and {@code end} of the way along it.
         */
        EdgeState part(double start, double end, boolean hidden) {
            double[] partFrom = new double[3];
            double[] partTo = new double[3];
            for (int i = 0; i < 3; i++) {
                partFrom[i] = from3[i] + (to3[i] - from3[i]) * start;
                partTo[i] = from3[i] + (to3[i] - from3[i]) * end;
            }
            return new EdgeState(along.apply(start), along.apply(end),
                fromOpacity + (toOpacity - fromOpacity) * start, fromOpacity + (toOpacity - fromOpacity) * end,
                hidden, partFrom, partTo, t -> along.apply(start + (end - start) * t));
        }
    }

    private record VertexState(FieldVector2<?, ?> at, double opacity, boolean hidden, double[] at3) {
    }

    private record FaceState(List<FieldVector2<?, ?>> points, boolean front, double brightness) {
    }

    /**
     * @param facing     for every face, how much it faces the viewer: the cosine of the angle between its normal and the
     *                   direction towards the viewer. It faces the viewer if that is not negative.
     * @param edgeFaces  for every edge, the faces it belongs to
     * @param vertexFaces for every vertex, the faces it belongs to
     */
    private record Frame(List<EdgeState> edges, List<VertexState> vertices, List<FaceState> faces,
                         double[] facing, List<List<Integer>> edgeFaces, List<List<Integer>> vertexFaces) {
    }

    /**
     * What is visible from a moment of a turn on.
     *
     * @param at the moment, as a fraction of the {@link #period}
     */
    private record Moment(double at, boolean[] front, boolean[] edgeHidden, boolean[] vertexHidden) {
    }

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(polyhedron.toString()));
        Drawing.color(g, fill);
        Element behind = Circumscribed.behind(g);
        List<Frame> frameList = frames(svgDocument.projection(), svgDocument.lightDirection());
        if (frameList.size() == 1) {
            draw(svgDocument, g, frameList.get(0), svgDocument.occluders(this));
        } else {
            animate(svgDocument, g, frameList);
        }
        Circumscribed.draw(svgDocument, behind, g, polyhedron, circumscribedSphere, circumscribedCuboid, touchingPoints, axis == null ? null : axis.complete(), turningPoint, period, frames);
    }

    /**
     * Calculates what to draw, for every frame.
     */
    private List<Frame> frames(Projection<C, C> projection, double[] light) {
        Polyhedron<E, C> shape = polyhedron.shape();
        FieldVector3<C, C> location = polyhedron.location().complete();
        List<FieldVector3<C, C>> vertexList = shape.vertices().toList();
        List<Edge<C, C>> edges = shape.edges().toList();
        List<Face<C, C>> faces = hiddenEdges == HiddenEdges.VISIBLE && fill == null ? List.of() : shape.faces().toList();
        List<List<Integer>> edgeFaces = edges.stream().map(e -> containing(faces, e.from(), e.to())).toList();
        List<List<Integer>> vertexFaces = vertexList.stream().map(v -> containing(faces, v)).toList();

        int count = period == null ? 1 : frames;
        if (count < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + count);
        }
        List<Frame> result = new ArrayList<>();
        for (int f = 0; f < count; f++) {
            UnaryOperator<FieldVector3<C, C>> rotate = rotation(shape, f, count);
            // so that the turning point stays where it is
            FieldVector3<C, C> around = turningPoint == null ? shape.centroid() : turningPoint;
            FieldVector3<C, C> shift = f == 0 ? location : location.plus(rotation(shape, 0, 1).apply(around)).minus(rotate.apply(around));
            Function<FieldVector3<C, C>, FieldVector3<C, C>> place = v -> rotate.apply(v).plus(shift);

            double[] facingValues = new double[faces.size()];
            boolean[] facing = new boolean[faces.size()];
            for (int i = 0; i < faces.size(); i++) {
                Face<C, C> face = faces.get(i);
                facingValues[i] = facing(projection, place.apply(face.vertices().get(0)), rotate.apply(face.normal()));
                facing[i] = facesViewer(facingValues[i]);
            }
            List<FieldVector3<C, C>> placed = vertexList.stream().map(place).toList();
            double nearest = placed.stream().mapToDouble(SVGPolyhedron::depth).min().orElse(0);
            double farthest = placed.stream().mapToDouble(SVGPolyhedron::depth).max().orElse(0);

            List<EdgeState> edgeStates = new ArrayList<>();
            for (int i = 0; i < edges.size(); i++) {
                FieldVector3<C, C> from = place.apply(edges.get(i).from());
                FieldVector3<C, C> to = place.apply(edges.get(i).to());
                FieldVector3<C, C> direction = to.minus(from);
                C one = from.getX().getStructure().one();
                edgeStates.add(new EdgeState(
                    projection.project(from), projection.project(to),
                    opacity(depth(from), nearest, farthest), opacity(depth(to), nearest, farthest),
                    hidden(edgeFaces.get(i), facing),
                    doubles(from), doubles(to), t -> projection.project(from.plus(direction.times(one.times(t))))));
            }
            List<VertexState> vertexStates = new ArrayList<>();
            for (int i = 0; i < placed.size(); i++) {
                vertexStates.add(new VertexState(
                    projection.project(placed.get(i)),
                    opacity(depth(placed.get(i)), nearest, farthest),
                    hidden(vertexFaces.get(i), facing),
                    doubles(placed.get(i))));
            }
            List<FaceState> faceStates = new ArrayList<>();
            if (fill != null) {
                for (int i = 0; i < faces.size(); i++) {
                    Face<C, C> face = faces.get(i);
                    faceStates.add(new FaceState(
                        face.vertices().stream().<FieldVector2<?, ?>>map(v -> projection.project(place.apply(v))).toList(),
                        facing[i],
                        shaded ? Drawing.brightness(doubles(rotate.apply(face.normal())), light) : 1));
                }
            }
            result.add(new Frame(edgeStates, vertexStates, faceStates, facingValues, edgeFaces, vertexFaces));
        }
        return result;
    }

    /**
     * The rotation of frame {@code f}: its {@link LocatedSolid#orientation() orientation}, and then turned around the
     * {@link #axis}. Frame 0 is not turned around the axis at all, so that a polyhedron that doesn't turn stays exact.
     */
    private UnaryOperator<FieldVector3<C, C>> rotation(Polyhedron<E, C> shape, int f, int count) {
        Rotation<C> orientation = polyhedron.orientation();
        if (f == 0) {
            return orientation.isOne() ? v -> v : orientation::rotate;
        }
        C angle = shape.field().pi().times(2 * f).dividedBy(count);
        C one = angle.getStructure().one();
        C zero = angle.getStructure().zero();
        FieldVector3<C, C> direction = axis == null ? FieldVector3.of(zero, one, zero) : axis.complete();
        Rotation<C> rotation = RotationGroup.of(shape.field().completedField()).rotation(direction, angle).times(orientation);
        return rotation::rotate;
    }

    /**
     * Draws a polyhedron that doesn't move, from back to front: the faces turned away, the hidden edges, the faces
     * turned to the viewer, and the other edges. A convex polyhedron's faces on one side don't overlap each other.
     */
    private void draw(SVGSolidsDocument<E, C> svgDocument, Element g, Frame frame, List<Occluder> occluders) {
        List<EdgeState> edges = frame.edges().stream().flatMap(e -> parts(e, occluders).stream()).toList();
        frame.faces().stream().filter(f -> !f.front()).forEach(f -> face(g, f, svgDocument.shade()));
        edges.stream().filter(this::behindFaces).forEach(e -> edge(svgDocument, g, e));
        frame.faces().stream().filter(FaceState::front).forEach(f -> face(g, f, svgDocument.shade()));
        edges.stream().filter(e -> !behindFaces(e)).forEach(e -> edge(svgDocument, g, e));
        if (vertices) {
            for (VertexState vertex : frame.vertices()) {
                boolean hidden = vertex.hidden() || occluders.stream().anyMatch(o -> o.hides(vertex.at3()));
                if (hidden && hiddenEdges == HiddenEdges.HIDDEN) {
                    continue;
                }
                dot(g, vertex);
            }
        }
    }

    /**
     * Splits the edge in the parts that are hidden behind other solids, and those that aren't.
     */
    private static List<EdgeState> parts(EdgeState edge, List<Occluder> occluders) {
        if (edge.hidden() || occluders.isEmpty()) {
            return List.of(edge);
        }
        List<double[]> hidden = new ArrayList<>();
        for (Occluder occluder : occluders) {
            double[] interval = occluder.hidden(edge.from3(), edge.to3());
            if (interval != null) {
                hidden.add(interval);
            }
        }
        if (hidden.isEmpty()) {
            return List.of(edge);
        }
        // merge the overlapping intervals
        hidden.sort(Comparator.comparingDouble(i -> i[0]));
        List<double[]> merged = new ArrayList<>();
        for (double[] interval : hidden) {
            double[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && interval[0] <= last[1]) {
                last[1] = Math.max(last[1], interval[1]);
            } else {
                merged.add(interval.clone());
            }
        }
        List<EdgeState> result = new ArrayList<>();
        double at = 0;
        for (double[] interval : merged) {
            if (interval[0] > at) {
                result.add(edge.part(at, interval[0], false));
            }
            result.add(edge.part(interval[0], interval[1], true));
            at = interval[1];
        }
        if (at < 1) {
            result.add(edge.part(at, 1, false));
        }
        return result;
    }

    /**
     * How this polyhedron hides other solids, if it is drawn standing still, or {@code null}.
     */
    @Override
    public Occluder occluder(Projection<C, C> projection) {
        if (period != null) {
            return null;
        }
        Polyhedron<E, C> shape = polyhedron.shape();
        FieldVector3<C, C> location = polyhedron.location().complete();
        UnaryOperator<FieldVector3<C, C>> rotate = rotation(shape, 0, 1);
        List<double[][]> faces = shape.faces()
            .map(face -> face.vertices().stream().map(v -> doubles(rotate.apply(v).plus(location))).toArray(double[][]::new))
            .toList();
        C one = location.getX().getStructure().one();
        return new ConvexOccluder(faces, p -> doubles(projection.towardsViewer(
            FieldVector3.of(one.times(p[0]), one.times(p[1]), one.times(p[2])))));
    }

    /**
     * How far the polyhedron is from the viewer, to draw the farther ones first: the distance of its location to the
     * eye of a {@link CentralProjection}, or else how far it is behind the paper.
     */
    @Override
    public double distance(Projection<C, C> projection) {
        FieldVector3<C, C> location = polyhedron.location().complete();
        if (projection instanceof CentralProjection<C, C> central) {
            return central.eye().minus(location).abs().doubleValue();
        }
        return depth(location);
    }

    /**
     * Whether the edge is drawn before the faces that are turned to the viewer: when it is hidden, unless
     * {@link HiddenEdges#VISIBLE} says to draw it like the others.
     */
    private boolean behindFaces(EdgeState edge) {
        return edge.hidden() && hiddenEdges != HiddenEdges.VISIBLE;
    }

    private void edge(SVGSolidsDocument<E, C> svgDocument, Element g, EdgeState edge) {
        if (edge.hidden() && hiddenEdges == HiddenEdges.HIDDEN) {
            return;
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
        if (edge.hidden() && hiddenEdges == HiddenEdges.DOTTED) {
            line.setAttribute("stroke-dasharray", DOTS);
        }
        if (!line.hasAttribute("stroke-dasharray")) {
            Drawing.roundEnds(line);
        }
    }

    /**
     * The dash pattern for hidden edges, if they are dashed or dotted.
     */
    private String dashes() {
        return switch (hiddenEdges) {
            case DASHED -> DASHES;
            case DOTTED -> DOTS;
            default -> null;
        };
    }

    /**
     * A filled face: in the color of the polyhedron, which it inherits from its group, and, if {@link #shaded}, with a
     * layer over it, as the light {@link Drawing.Shade shades} it.
     */
    private Element face(Element g, FaceState face, Drawing.Shade shade) {
        Element group = Drawing.faceGroup(g, faceOpacity());
        Element polygon = polygon(group, face);
        if (shaded && shade.needed(face.brightness())) {
            Element shadow = polygon(group, face);
            shade.shade(shadow, false, face.brightness());
            shade.blend(shadow);
        }
        return polygon;
    }

    private Element polygon(Element parent, FaceState face) {
        Element polygon = createElement(parent.getOwnerDocument(), "polygon");
        polygon.setAttribute("points", points(face));
        polygon.setAttribute("stroke", "none");
        parent.appendChild(polygon);
        return polygon;
    }

    /**
     * The opacity of the filled faces: {@link #fillOpacity}, but opaque if what is behind is {@link HiddenEdges#HIDDEN}.
     */
    private double faceOpacity() {
        return hiddenEdges == HiddenEdges.HIDDEN ? 1 : fillOpacity;
    }

    private static String points(FaceState face) {
        StringJoiner points = new StringJoiner(" ");
        face.points().forEach(p -> points.add(SVG3DGroup.coordinate(p.getX().doubleValue()) + "," + SVG3DGroup.coordinate(p.getY().doubleValue())));
        return points.toString();
    }

    /**
     * The {@link #fill} color, darkened to the given brightness.
     */
    /**
     * Draws a turning polyhedron: every line (and its gradient) gets animations of its coordinates and opacities.
     */
    private void animate(SVGSolidsDocument<E, C> svgDocument, Element g, List<Frame> frameList) {
        List<Moment> timeline = timeline(frameList);
        if (fill == null) {
            animateEdges(svgDocument, g, frameList, timeline);
        } else {
            animateFilled(svgDocument, g, frameList, timeline);
        }
        animateVertices(g, frameList, timeline);
    }

    /**
     * The edges of a turning polyhedron that is not filled: hidden edges are dashed or hidden only while they are.
     */
    private void animateEdges(SVGSolidsDocument<E, C> svgDocument, Element g, List<Frame> frameList, List<Moment> timeline) {
        for (int i = 0; i < frameList.get(0).edges().size(); i++) {
            int edge = i;
            Element line = animatedLine(svgDocument, g, frameList, edge);
            switch (hiddenEdges) {
                // browsers don't animate from or to 'none', so a solid line is one long dash
                case DASHED, DOTTED -> {
                    discrete(line, "stroke-dasharray", timeline, m -> m.edgeHidden()[edge] ? dashes() : "1,0");
                    // round ends only while it is not dashed, see Drawing.roundEnds
                    discrete(line, "stroke-linecap", timeline, m -> m.edgeHidden()[edge] ? "butt" : "round");
                }
                case HIDDEN -> {
                    discrete(line, "visibility", timeline, m -> m.edgeHidden()[edge] ? "hidden" : "visible");
                    Drawing.roundEnds(line);
                }
                default -> Drawing.roundEnds(line);
            }
        }
    }

    /**
     * A turning polyhedron with filled faces. What is drawn first can't change during an animation, so all faces and
     * edges are drawn twice, in the order of {@link #draw}, and only shown where they belong at each moment. Each is
     * defined (and moved) only once: the two copies {@code <use>} it.
     */
    private void animateFilled(SVGSolidsDocument<E, C> svgDocument, Element g, List<Frame> frameList, List<Moment> timeline) {
        int faces = frameList.get(0).faces().size();
        int edges = frameList.get(0).edges().size();
        String[] faceIds = new String[faces];
        String[] edgeIds = new String[edges];
        for (int i = 0; i < faces; i++) {
            int face = i;
            faceIds[i] = defineGroup(g, animatedFace(g, frameList, face, svgDocument.shade()));
            discrete(use(g, faceIds[i]), "visibility", timeline, m -> m.front()[face] ? "hidden" : "visible");
        }
        for (int i = 0; i < edges; i++) {
            int edge = i;
            edgeIds[i] = define(g, animatedLine(svgDocument, g, frameList, edge));
            if (dashes() != null) {
                Element line = use(g, edgeIds[i]);
                line.setAttribute("stroke-dasharray", dashes());
                discrete(line, "visibility", timeline, m -> m.edgeHidden()[edge] ? "visible" : "hidden");
            }
        }
        for (int i = 0; i < faces; i++) {
            int face = i;
            discrete(use(g, faceIds[i]), "visibility", timeline, m -> m.front()[face] ? "visible" : "hidden");
        }
        for (int i = 0; i < edges; i++) {
            int edge = i;
            Element line = use(g, edgeIds[i]);
            // the solid copy; the line itself has none, since the dashed copy above can't take them off, see Drawing.roundEnds
            Drawing.roundEnds(line);
            if (hiddenEdges != HiddenEdges.VISIBLE) {
                discrete(line, "visibility", timeline, m -> m.edgeHidden()[edge] ? "hidden" : "visible");
            }
        }
    }

    /**
     * Moves the element to the {@code <defs>}, with a unique id.
     *
     * @return the id
     */
    private static String define(Element g, Element element) {
        // every face or line gets a different count, since it is defined right after it was created
        return define(g, element, "shape-" + (count(g, "polygon") + count(g, "line")));
    }

    /**
     * Defines a group, of a face and its shading.
     */
    private static String defineGroup(Element g, Element group) {
        return define(g, group, "face-" + count(g, "g"));
    }

    private static String define(Element g, Element element, String id) {
        element.setAttribute("id", id);
        Drawing.defs(g).appendChild(element);
        return id;
    }

    /**
     * The number of elements with the tag. The group is only added to the document after it is filled, so this counts
     * in both.
     */
    private static int count(Element g, String tag) {
        return g.getOwnerDocument().getElementsByTagName(tag).getLength() + g.getElementsByTagName(tag).getLength();
    }

    private static Element use(Element g, String id) {
        Element use = createElement(g.getOwnerDocument(), "use");
        use.setAttribute("href", "#" + id);
        g.appendChild(use);
        return use;
    }

    /**
     * A turning face, to be defined: a group with its polygon, and the shading over it, a copy of the polygon.
     */
    private Element animatedFace(Element g, List<Frame> frameList, int face, Drawing.Shade shade) {
        Element polygon = polygon(g, frameList.get(0).faces().get(face));
        animate(polygon, "points", frameList, f -> points(f.faces().get(face)), false);
        String polygonId = define(g, polygon);
        Element group = createElement(g.getOwnerDocument(), "g");
        if (faceOpacity() < 1) {
            group.setAttribute("opacity", format(faceOpacity()));
        }
        use(group, polygonId);
        if (shaded) {
            Element shadow = use(group, polygonId);
            shade.shade(shadow, false, frameList.get(0).faces().get(face).brightness());
            shade.blend(shadow);
            Function<Frame, String> value = f -> shade.value(f.faces().get(face).brightness());
            if (frameList.stream().map(value).distinct().count() > 1) {
                animate(shadow, shade.attribute(false), frameList, value, false);
            }
        }
        return group;
    }

    /**
     * A line of a turning polyhedron, with its coordinates and opacities animated.
     */
    private Element animatedLine(SVGSolidsDocument<E, C> svgDocument, Element g, List<Frame> frameList, int edge) {
        Frame first = frameList.get(0);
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
        return line;
    }

    private void animateVertices(Element g, List<Frame> frameList, List<Moment> timeline) {
        Frame first = frameList.get(0);
        if (vertices) {
            for (int i = 0; i < first.vertices().size(); i++) {
                int vertex = i;
                Element dot = dot(g, first.vertices().get(vertex));
                animate(dot, "cx", frameList, f -> SVG3DGroup.coordinate(f.vertices().get(vertex).at().getX().doubleValue()), false);
                animate(dot, "cy", frameList, f -> SVG3DGroup.coordinate(f.vertices().get(vertex).at().getY().doubleValue()), false);
                animate(dot, "fill-opacity", frameList, f -> format(f.vertices().get(vertex).opacity()), false);
                if (hiddenEdges == HiddenEdges.HIDDEN) {
                    discrete(dot, "visibility", timeline, m -> m.vertexHidden()[vertex] ? "hidden" : "visible");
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

    /**
     * Sets the value of the first moment, and animates it to the value of each moment where it changes.
     */
    private void discrete(Element element, String attribute, List<Moment> timeline, Function<Moment, String> value) {
        List<String> values = new ArrayList<>();
        List<Double> times = new ArrayList<>();
        for (Moment moment : timeline) {
            String v = value.apply(moment);
            if (!times.isEmpty() && moment.at() - times.get(times.size() - 1) < 1e-9) {
                // at the same moment as the one before: that one doesn't last
                values.remove(values.size() - 1);
                times.remove(times.size() - 1);
            }
            if (values.isEmpty() || !values.get(values.size() - 1).equals(v)) {
                values.add(v);
                times.add(moment.at());
            }
        }
        Drawing.discrete(element, attribute, values, times, period);
    }

    /**
     * Adds an {@code <animate>} to the element. Continuous values go back to the first one at the end, so that the turn
     * is smooth. Discrete values take each an equal part of the period.
     */
    private void animate(Element element, String attribute, List<Frame> frameList, Function<Frame, String> value, boolean discrete) {
        Drawing.animate(element, attribute, frameList.stream().map(value).toList(), period, discrete);
    }

    private static Element line(Element g, EdgeState edge) {
        Element line = createElement(g.getOwnerDocument(), "line");
        line.setAttribute("x1", SVG3DGroup.coordinate(edge.from().getX().doubleValue()));
        line.setAttribute("y1", SVG3DGroup.coordinate(edge.from().getY().doubleValue()));
        line.setAttribute("x2", SVG3DGroup.coordinate(edge.to().getX().doubleValue()));
        line.setAttribute("y2", SVG3DGroup.coordinate(edge.to().getY().doubleValue()));
        line.setAttribute("stroke-width", "1");
        Drawing.pathLength(line, List.of(edge.from3(), edge.to3()));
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
        Drawing.defs(g).appendChild(gradient);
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


    private static double[] doubles(FieldVector3<?, ?> v) {
        return new double[]{v.getX().doubleValue(), v.getY().doubleValue(), v.getZ().doubleValue()};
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
        return Drawing.format(value, 2);
    }


    /**
     * How much a face faces the viewer: the cosine of the angle between its normal and the direction towards the viewer.
     */
    private static <C extends CompleteScalarFieldElement<C>> double facing(Projection<C, C> projection, FieldVector3<C, C> pointOnFace, FieldVector3<C, C> normal) {
        FieldVector3<C, C> towardsViewer = projection.towardsViewer(pointOnFace);
        return towardsViewer.dot(normal).doubleValue() / (towardsViewer.abs().doubleValue() * normal.abs().doubleValue());
    }

    /**
     * A face seen exactly edge-on counts as facing the viewer: its edges are on the outline.
     */
    private static boolean facesViewer(double facing) {
        return facing >= -FACING_TOLERANCE;
    }

    private static final double FACING_TOLERANCE = 1e-9;

    /**
     * When what is visible changes during a turn. Faces turn towards or away from the viewer between two frames, at
     * the moment that is found by interpolating how much they face it. Switching only at the frames would show edges
     * that are already on the outline as hidden, for up to a frame.
     */
    private static List<Moment> timeline(List<Frame> frameList) {
        int count = frameList.size();
        Frame first = frameList.get(0);
        int faces = first.facing().length;
        record Turn(double at, int face) { }
        List<Turn> turns = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            double[] now = frameList.get(k).facing();
            double[] next = frameList.get((k + 1) % count).facing();
            for (int i = 0; i < faces; i++) {
                if (facesViewer(now[i]) != facesViewer(next[i])) {
                    double a = now[i] + FACING_TOLERANCE;
                    double b = next[i] + FACING_TOLERANCE;
                    double at = (k + a / (a - b)) / count;
                    if (at < 1) {
                        turns.add(new Turn(at, i));
                    }
                }
            }
        }
        turns.sort(Comparator.comparingDouble(Turn::at));
        boolean[] facing = new boolean[faces];
        for (int i = 0; i < faces; i++) {
            facing[i] = facesViewer(first.facing()[i]);
        }
        List<Moment> result = new ArrayList<>();
        result.add(moment(0, facing, first));
        for (Turn turn : turns) {
            facing[turn.face()] = !facing[turn.face()];
            result.add(moment(turn.at(), facing, first));
        }
        return result;
    }

    private static Moment moment(double at, boolean[] facing, Frame frame) {
        boolean[] edgeHidden = new boolean[frame.edgeFaces().size()];
        for (int i = 0; i < edgeHidden.length; i++) {
            edgeHidden[i] = hidden(frame.edgeFaces().get(i), facing);
        }
        boolean[] vertexHidden = new boolean[frame.vertexFaces().size()];
        for (int i = 0; i < vertexHidden.length; i++) {
            vertexHidden[i] = hidden(frame.vertexFaces().get(i), facing);
        }
        return new Moment(at, facing.clone(), edgeHidden, vertexHidden);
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

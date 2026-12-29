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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import org.meeuw.math.DoubleUtils;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.meeuw.math.svg.SVG;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

/**
 * Draws the sphere and the rectangular cuboid around a solid as it is placed, like the circle and the rectangle around a
 * figure in the plane. The cuboid stays upright, with its sides parallel to the axes, so when the solid turns, it
 * changes with it. The sphere turns along: only its center moves, if it is not on the axis.
 *
 * @see LocatedSolid#circumscribedSphere()
 * @see LocatedSolid#circumscribedCuboid()
 * @since 1.1
 */
final class Circumscribed {

    /**
     * The number of points of the outline of the sphere. Our choice.
     */
    private static final int OUTLINE_POINTS = 72;

    /**
     * The number of pieces of a circle along which the solid touches the sphere. Our choice.
     */
    private static final int TOUCHING_CIRCLE_PIECES = 36;

    private Circumscribed() {
    }

    /**
     * A group for what is behind the solid, before it: what is drawn in it, the solid covers. Removed again by
     * {@link #draw} if nothing is.
     */
    static Element behind(Element g) {
        Element behind = createElement(g.getOwnerDocument(), "g");
        g.appendChild(behind);
        return behind;
    }

    /**
     * Draws what is asked for: what is behind the solid in the group before it, the rest after it. What is on the
     * sphere or the cuboid, like an edge of the cuboid, or where the solid touches them, is behind the solid where the
     * sphere or the cuboid is turned away from the viewer: the solid is on its inside. An edge of the cuboid is so where
     * both its faces are. Where that changes as the solid turns, it is drawn in both, and shown in one at a time.
     *
     * @param behind the group before the solid, see {@link #behind(Element)}
     * @param axis   the direction of the axis the solid turns around, in space, or {@code null} for the y-axis
     * @param turningPoint the point of the solid, around its own origin, the axis goes through, or {@code null} for its
     *                     centroid
     * @param period the time of a turn, or {@code null} if it doesn't turn
     * @param frames the number of frames of a turn
     * @param touchingPoints whether to draw dots where the solid touches the sphere and the cuboid
     */
    static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void draw(
        SVGSolidsDocument<E, C> svgDocument, Element behind, Element g, LocatedSolid<E, C, ? extends Solid<E, C>> solid,
        boolean sphere, boolean cuboid, boolean touchingPoints, FieldVector3<C, C> axis, FieldVector3<C, C> turningPoint, Duration period, int frames) {
        try {
            drawAround(svgDocument, behind, g, solid, sphere, cuboid, touchingPoints, axis, turningPoint == null ? solid.shape().centroid() : turningPoint, period, frames);
        } finally {
            if (!behind.hasChildNodes()) {
                behind.getParentNode().removeChild(behind);
            }
        }
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void drawAround(
        SVGSolidsDocument<E, C> svgDocument, Element behind, Element g, LocatedSolid<E, C, ? extends Solid<E, C>> solid,
        boolean sphere, boolean cuboid, boolean touchingPoints, FieldVector3<C, C> axis, FieldVector3<C, C> turningPoint, Duration period, int frames) {
        if (!sphere && !cuboid) {
            return;
        }
        int count = period == null ? 1 : frames;
        List<LocatedSolid<C, C, Solid<C, C>>> placed = new ArrayList<>();
        placed.add(solid.complete());
        if (count > 1) {
            var field = solid.shape().field();
            RotationGroup<C> group = RotationGroup.of(field.completedField());
            C one = group.getField().one();
            C zero = group.getField().zero();
            FieldVector3<C, C> direction = axis == null ? FieldVector3.of(zero, one, zero) : axis;
            for (int f = 1; f < count; f++) {
                C angle = field.pi().times(2 * f).dividedBy(count);
                placed.add(solid.rotate(group.rotation(direction, angle), turningPoint));
            }
        }
        Projection<C, C> projection = svgDocument.projection();
        if (sphere) {
            // the same sphere at every moment, only its center turns along
            LocatedSolid<C, C, Sphere<C, C>> own = solid.shape().circumscribedSphere();
            List<FieldVector3<C, C>> centers = placed.stream().map(p -> p.place(own.location())).toList();
            sphere(svgDocument, g, solid, centers.stream().map(c -> new LocatedSolid<>(own.shape(), c)).toList(), period);
            if (touchingPoints) {
                for (FieldVector3<C, C> touch : solid.shape().circumscribedSphereTouches().toList()) {
                    List<FieldVector3<C, C>> at = placed.stream().map(p -> p.place(touch)).toList();
                    List<Boolean> facing = new ArrayList<>();
                    for (int f = 0; f < count; f++) {
                        // turned to the viewer where the plane that touches the sphere there is
                        facing.add(at.get(f).minus(centers.get(f)).dot(projection.towardsViewer(at.get(f))).doubleValue() > 0);
                    }
                    dot(svgDocument, behind, g, at, facing, svgDocument.stroke(), period);
                }
                for (CircleInSpace<C> touch : solid.shape().circumscribedSphereTouchingCircles().toList()) {
                    touchingCircle(svgDocument, behind, g, placed, centers, touch, period);
                }
            }
        }
        if (cuboid) {
            cuboid(svgDocument, behind, g, solid, placed.stream().map(LocatedSolid::circumscribedCuboid).toList(), period);
            if (touchingPoints) {
                List<List<FieldVector3<C, C>>> touches = placed.stream().map(LocatedSolid::circumscribedCuboidTouches).toList();
                for (int face = 0; face < touches.get(0).size(); face++) {
                    int f = face;
                    List<FieldVector3<C, C>> at = touches.stream().map(t -> t.get(f)).toList();
                    // the face of the smallest or the largest x, y or z
                    List<Boolean> facing = at.stream()
                        .map(p -> (f % 2 == 0 ? -1 : 1) * projection.towardsViewer(p).get(f / 2).doubleValue() > 0)
                        .toList();
                    dot(svgDocument, behind, g, at, facing, "blue", period);
                }
            }
        }
    }

    /**
     * Draws an element behind the solid where it is not turned to the viewer, and in front of it where it is: once, or,
     * if that changes as the solid turns, in both, visible in one at a time.
     *
     * @param make   makes the element
     * @param facing for every frame, whether it is turned to the viewer
     */
    private static void place(Supplier<Element> make, Element behind, Element front, List<Boolean> facing, Duration period) {
        if (facing.contains(false)) {
            Element element = make.get();
            if (facing.contains(true)) {
                Drawing.discrete(element, "visibility", facing.stream().map(f -> f ? "hidden" : "visible").toList(), period);
            }
            behind.appendChild(element);
        }
        if (facing.contains(true)) {
            Element element = make.get();
            if (facing.contains(false)) {
                Drawing.discrete(element, "visibility", facing.stream().map(f -> f ? "visible" : "hidden").toList(), period);
            }
            front.appendChild(element);
        }
    }

    /**
     * A dot where the solid touches the sphere or the cuboid around it, in the given color, moving with it.
     *
     * @param at     where it is, at every frame
     * @param facing whether it is turned to the viewer, at every frame
     */
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void dot(
        SVGSolidsDocument<E, C> svgDocument, Element behind, Element front, List<FieldVector3<C, C>> at, List<Boolean> facing, String color, Duration period) {
        Projection<C, C> projection = svgDocument.projection();
        C one = at.get(0).getX().getStructure().one();
        List<double[]> projected = at.stream().map(p -> Drawing.project(Drawing.doubles(p), projection, one)).toList();
        place(() -> {
            Element dot = createElement(behind.getOwnerDocument(), "circle");
            set(dot, "cx", projected, p -> p[0], period);
            set(dot, "cy", projected, p -> p[1], period);
            dot.setAttribute("r", "1.2");
            dot.setAttribute("class", SVG.CIRCUMSCRIBED);
            dot.setAttribute("stroke", "none");
            dot.setAttribute("fill", color);
            dot.setAttribute("fill-opacity", "0.6");
            return dot;
        }, behind, front, facing, period);
    }

    /**
     * A circle along which the solid touches the sphere around it, moving with it: in pieces, each behind the solid or
     * in front of it, like {@link #dot the dots}.
     *
     * @param placed  the solid at every frame
     * @param centers the center of the sphere at every frame
     * @param circle  the circle, around the solid's own origin
     */
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void touchingCircle(
        SVGSolidsDocument<E, C> svgDocument, Element behind, Element front, List<LocatedSolid<C, C, Solid<C, C>>> placed,
        List<FieldVector3<C, C>> centers, CircleInSpace<C> circle, Duration period) {
        Projection<C, C> projection = svgDocument.projection();
        C one = circle.radius().getStructure().one();
        List<Drawing.Circle> circles = placed.stream().map(p -> {
            CircleInSpace<C> c = circle.place(p.orientation(), p.location().complete());
            double[] axis = Drawing.doubles(c.axis());
            double[][] uv = Drawing.perpendicular(axis);
            return new Drawing.Circle(Drawing.doubles(c.center()), c.radius().doubleValue(), uv[0], uv[1]);
        }).toList();
        List<double[]> sphereCenters = centers.stream().map(Drawing::doubles).toList();
        for (int piece = 0; piece < TOUCHING_CIRCLE_PIECES; piece++) {
            double from = 2 * Math.PI * piece / TOUCHING_CIRCLE_PIECES;
            double to = 2 * Math.PI * (piece + 1) / TOUCHING_CIRCLE_PIECES;
            List<Boolean> facing = new ArrayList<>();
            List<double[]> starts = new ArrayList<>();
            List<double[]> ends = new ArrayList<>();
            for (int f = 0; f < circles.size(); f++) {
                Drawing.Circle c = circles.get(f);
                double[] middle = c.at((from + to) / 2);
                double[] outwards = DoubleUtils.minus(middle, sphereCenters.get(f));
                double[] towards = Drawing.doubles(projection.towardsViewer(FieldVector3.of(one.times(middle[0]), one.times(middle[1]), one.times(middle[2]))));
                facing.add(DoubleUtils.dot(outwards, towards) > 0);
                starts.add(Drawing.project(c.at(from), projection, one));
                ends.add(Drawing.project(c.at(to), projection, one));
            }
            place(() -> {
                Element line = createElement(behind.getOwnerDocument(), "line");
                set(line, "x1", starts, p -> p[0], period);
                set(line, "y1", starts, p -> p[1], period);
                set(line, "x2", ends, p -> p[0], period);
                set(line, "y2", ends, p -> p[1], period);
                line.setAttribute("class", SVG.CIRCUMSCRIBED);
                line.setAttribute("stroke", svgDocument.stroke());
                // a row of dots, as large as those where it touches in a point, which stands out on the edge there
                line.setAttribute("stroke-opacity", "0.6");
                line.setAttribute("stroke-width", "2.4");
                line.setAttribute("stroke-dasharray", "0,4");
                line.setAttribute("stroke-linecap", "round");
                return line;
            }, behind, front, facing, period);
        }
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void sphere(
        SVGSolidsDocument<E, C> svgDocument, Element g, LocatedSolid<E, C, ?> solid, List<LocatedSolid<C, C, Sphere<C, C>>> spheres, Duration period) {
        Projection<C, C> projection = svgDocument.projection();
        C one = spheres.get(0).shape().radius().getStructure().one();
        List<String> points = spheres.stream().map(s -> {
            double[] towardsViewer = Drawing.doubles(projection.towardsViewer(s.location()));
            Drawing.Circle outline = Drawing.outline(Drawing.doubles(s.location()), s.shape().radius().doubleValue(), projection, towardsViewer);
            return Drawing.points(outline.points(OUTLINE_POINTS), projection, one);
        }).toList();
        // its outline is around the solid, which never covers it
        g.appendChild(g.getOwnerDocument().createComment("Circumscribed sphere of " + solid));
        Element polygon = createElement(g.getOwnerDocument(), "polygon");
        polygon.setAttribute("points", points.get(0));
        polygon.setAttribute("fill", "none");
        // so that it can be styled, e.g. to stand out against another background
        polygon.setAttribute("class", SVG.CIRCUMSCRIBED);
        polygon.setAttribute("stroke", svgDocument.stroke());
        polygon.setAttribute("stroke-opacity", "0.3");
        polygon.setAttribute("stroke-dasharray", "1,1");
        polygon.setAttribute("stroke-width", "0.2");
        animate(polygon, "points", points, period);
        g.appendChild(polygon);
    }

    /**
     * The 12 edges of the cuboid, each from one corner to another that differs in one coordinate. A corner is given by
     * its signs: bit 0 for x, 1 for y and 2 for z.
     */
    private static final int[][] EDGES = {
        {0, 1}, {2, 3}, {4, 5}, {6, 7}, // along x
        {0, 2}, {1, 3}, {4, 6}, {5, 7}, // along y
        {0, 4}, {1, 5}, {2, 6}, {3, 7}  // along z
    };

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void cuboid(
        SVGSolidsDocument<E, C> svgDocument, Element behind, Element g, LocatedSolid<E, C, ?> solid, List<LocatedSolid<C, C, RectangularCuboid<C, C>>> cuboids, Duration period) {
        Projection<C, C> projection = svgDocument.projection();
        C one = cuboids.get(0).shape().width().getStructure().one();
        List<List<FieldVector3<C, C>>> corners = cuboids.stream().map(Circumscribed::corners).toList();
        g.appendChild(g.getOwnerDocument().createComment("Circumscribed cuboid of " + solid));
        Element back = null;
        Element front = null;
        for (int[] edge : EDGES) {
            // it is on the faces of the two coordinates in which its ends are the same, at their side
            int along = Integer.numberOfTrailingZeros(edge[0] ^ edge[1]);
            List<Boolean> facing = corners.stream().map(c -> {
                FieldVector3<C, C> middle = c.get(edge[0]).plus(c.get(edge[1])).dividedBy(2);
                FieldVector3<C, C> towards = projection.towardsViewer(middle);
                for (int axis = 0; axis < 3; axis++) {
                    if (axis != along && ((edge[0] >> axis & 1) == 1 ? 1 : -1) * towards.get(axis).doubleValue() > 0) {
                        return true;
                    }
                }
                return false;
            }).toList();
            if (back == null && facing.contains(false)) {
                back = cuboidGroup(behind);
            }
            if (front == null && facing.contains(true)) {
                front = cuboidGroup(g);
            }
            place(() -> {
                Element line = createElement(g.getOwnerDocument(), "line");
                List<double[]> from = corners.stream().map(c -> Drawing.project(Drawing.doubles(c.get(edge[0])), projection, one)).toList();
                List<double[]> to = corners.stream().map(c -> Drawing.project(Drawing.doubles(c.get(edge[1])), projection, one)).toList();
                set(line, "x1", from, p -> p[0], period);
                set(line, "y1", from, p -> p[1], period);
                set(line, "x2", to, p -> p[0], period);
                set(line, "y2", to, p -> p[1], period);
                // its dashes measured along it in space, like those of the edges of the solid, see Drawing.pathLength
                List<String> lengths = corners.stream().map(c -> Drawing.pathLength(List.of(Drawing.doubles(c.get(edge[0])), Drawing.doubles(c.get(edge[1]))))).toList();
                if (lengths.stream().allMatch(Objects::nonNull)) {
                    line.setAttribute("pathLength", lengths.get(0));
                    animate(line, "pathLength", lengths, period);
                }
                return line;
            }, back == null ? behind : back, front == null ? g : front, facing, period);
        }
    }

    /**
     * A group for the edges of the cuboid, with how they are drawn.
     */
    private static Element cuboidGroup(Element parent) {
        Element group = createElement(parent.getOwnerDocument(), "g");
        group.setAttribute("fill", "none");
        // so that it can be styled, e.g. to stand out against another background
        group.setAttribute("class", SVG.CIRCUMSCRIBED);
        group.setAttribute("stroke", "blue");
        group.setAttribute("stroke-opacity", "0.3");
        group.setAttribute("stroke-dasharray", "2,1");
        group.setAttribute("stroke-width", "0.6");
        parent.appendChild(group);
        return group;
    }

    /**
     * The 8 corners of the cuboid, the signs of their coordinates given by the bits of their index, see {@link #EDGES}.
     */
    private static <C extends CompleteScalarFieldElement<C>> List<FieldVector3<C, C>> corners(LocatedSolid<C, C, RectangularCuboid<C, C>> cuboid) {
        FieldVector3<C, C> c = cuboid.location();
        C x = cuboid.shape().width().dividedBy(2);
        C y = cuboid.shape().height().dividedBy(2);
        C z = cuboid.shape().depth().dividedBy(2);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            result.add(c.plus(FieldVector3.of(
                (i & 1) == 0 ? x.negation() : x,
                (i & 2) == 0 ? y.negation() : y,
                (i & 4) == 0 ? z.negation() : z)));
        }
        return result;
    }

    private static void set(Element element, String attribute, List<double[]> points, Function<double[], Double> coordinate, Duration period) {
        List<String> values = points.stream().map(p -> SVG3DGroup.coordinate(coordinate.apply(p))).toList();
        element.setAttribute(attribute, values.get(0));
        animate(element, attribute, values, period);
    }

    /**
     * Animates the values over a turn, if they change at all.
     */
    private static void animate(Element element, String attribute, List<String> values, Duration period) {
        if (values.size() > 1 && values.stream().distinct().count() > 1) {
            Drawing.animate(element, attribute, values, period, false);
        }
    }
}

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

    private Circumscribed() {
    }

    /**
     * Draws what is asked for in the group.
     *
     * @param axis   the axis the solid turns around, or {@code null} for the y-axis
     * @param period the time of a turn, or {@code null} if it doesn't turn
     * @param frames the number of frames of a turn
     */
    static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> void draw(
        SVGSolidsDocument<E, C> svgDocument, Element g, LocatedSolid<E, C, ? extends Solid<E, C>> solid,
        boolean sphere, boolean cuboid, FieldVector3<E, C> axis, Duration period, int frames) {
        if (!sphere && !cuboid) {
            return;
        }
        int count = period == null ? 1 : frames;
        List<LocatedSolid<E, C, ? extends Solid<E, C>>> placed = new ArrayList<>();
        placed.add(solid);
        if (count > 1) {
            var field = solid.shape().field();
            RotationGroup<C> group = RotationGroup.of(field.completedField());
            C one = group.getField().one();
            C zero = group.getField().zero();
            FieldVector3<C, C> direction = axis == null ? FieldVector3.of(zero, one, zero) : axis.complete();
            for (int f = 1; f < count; f++) {
                C angle = field.pi().times(2 * f).dividedBy(count);
                placed.add(solid.rotate(group.rotation(direction, angle)));
            }
        }
        if (sphere) {
            // the same sphere at every moment, only its center turns along
            LocatedSolid<C, C, Sphere<C, C>> own = solid.shape().circumscribedSphere();
            sphere(svgDocument, g, solid, placed.stream().map(p -> new LocatedSolid<>(own.shape(), p.place(own.location()))).toList(), period);
        }
        if (cuboid) {
            cuboid(svgDocument, g, solid, placed.stream().map(LocatedSolid::circumscribedCuboid).toList(), period);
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
        SVGSolidsDocument<E, C> svgDocument, Element g, LocatedSolid<E, C, ?> solid, List<LocatedSolid<C, C, RectangularCuboid<C, C>>> cuboids, Duration period) {
        Projection<C, C> projection = svgDocument.projection();
        C one = cuboids.get(0).shape().width().getStructure().one();
        List<double[][]> corners = cuboids.stream().map(Circumscribed::corners).toList();
        g.appendChild(g.getOwnerDocument().createComment("Circumscribed cuboid of " + solid));
        Element group = createElement(g.getOwnerDocument(), "g");
        group.setAttribute("fill", "none");
        group.setAttribute("class", SVG.CIRCUMSCRIBED);
        group.setAttribute("stroke", "blue");
        group.setAttribute("stroke-opacity", "0.3");
        group.setAttribute("stroke-dasharray", "2,1");
        group.setAttribute("stroke-width", "0.6");
        g.appendChild(group);
        for (int[] edge : EDGES) {
            Element line = createElement(g.getOwnerDocument(), "line");
            List<double[]> from = corners.stream().map(c -> Drawing.project(c[edge[0]], projection, one)).toList();
            List<double[]> to = corners.stream().map(c -> Drawing.project(c[edge[1]], projection, one)).toList();
            set(line, "x1", from, p -> p[0], period);
            set(line, "y1", from, p -> p[1], period);
            set(line, "x2", to, p -> p[0], period);
            set(line, "y2", to, p -> p[1], period);
            // its dashes measured along it in space, like those of the edges of the solid, see Drawing.pathLength
            List<String> lengths = corners.stream().map(c -> Drawing.pathLength(List.of(c[edge[0]], c[edge[1]]))).toList();
            if (lengths.stream().allMatch(Objects::nonNull)) {
                line.setAttribute("pathLength", lengths.get(0));
                animate(line, "pathLength", lengths, period);
            }
            group.appendChild(line);
        }
    }

    private static <C extends CompleteScalarFieldElement<C>> double[][] corners(LocatedSolid<C, C, RectangularCuboid<C, C>> cuboid) {
        double[] c = Drawing.doubles(cuboid.location());
        double[] half = {
            cuboid.shape().width().doubleValue() / 2,
            cuboid.shape().height().doubleValue() / 2,
            cuboid.shape().depth().doubleValue() / 2};
        double[][] result = new double[8][];
        for (int i = 0; i < 8; i++) {
            result[i] = new double[]{
                c[0] + ((i & 1) == 0 ? -half[0] : half[0]),
                c[1] + ((i & 2) == 0 ? -half[1] : half[1]),
                c[2] + ((i & 4) == 0 ? -half[2] : half[2])};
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

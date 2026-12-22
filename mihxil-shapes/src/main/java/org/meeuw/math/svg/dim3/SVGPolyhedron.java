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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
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
 * the farthest one, using a gradient along edges that go into the depth. Edges of which both
 * {@link Polyhedron#faces() faces} turn away from the viewer are hidden behind the polyhedron itself, and are drawn
 * as {@link #hiddenEdges} says. Other solids don't hide anything.
 *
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

    @Override
    public void fill(SVGSolidsDocument<E, C> svgDocument, Element g) {
        g.appendChild(g.getOwnerDocument().createComment(polyhedron.toString()));
        Projection<C, C> projection = svgDocument.projection();
        FieldVector3<C, C> location = polyhedron.location().complete();
        Polyhedron<E, C> shape = polyhedron.shape();

        List<FieldVector3<C, C>> vertexList = shape.vertices().map(v -> v.plus(location)).toList();
        double nearest = vertexList.stream().mapToDouble(this::depth).min().orElse(0);
        double farthest = vertexList.stream().mapToDouble(this::depth).max().orElse(0);

        List<Face<C, C>> backFaces = hiddenEdges == HiddenEdges.VISIBLE ? List.of() :
            shape.faces()
                .filter(face -> !facesViewer(projection, face.vertices().get(0).plus(location), face.normal()))
                .toList();
        List<Face<C, C>> allFaces = hiddenEdges == HiddenEdges.VISIBLE ? List.of() : shape.faces().toList();

        List<Edge<C, C>> hidden = new ArrayList<>();
        List<Edge<C, C>> visible = new ArrayList<>();
        shape.edges().forEach(edge -> {
            if (isHidden(List.of(edge.from(), edge.to()), allFaces, backFaces)) {
                hidden.add(edge);
            } else {
                visible.add(edge);
            }
        });
        if (hiddenEdges == HiddenEdges.DASHED) {
            hidden.forEach(edge -> line(svgDocument, g, edge, location, nearest, farthest)
                .setAttribute("stroke-dasharray", "3,2"));
        }
        visible.forEach(edge -> line(svgDocument, g, edge, location, nearest, farthest));

        if (vertices) {
            shape.vertices().forEach(vertex -> {
                if (hiddenEdges == HiddenEdges.HIDDEN && isHidden(List.of(vertex), allFaces, backFaces)) {
                    return;
                }
                FieldVector3<C, C> placed = vertex.plus(location);
                var projected = projection.project(placed);
                Element dot = createElement(g.getOwnerDocument(), "circle");
                dot.setAttribute("cx", String.valueOf(projected.getX().doubleValue()));
                dot.setAttribute("cy", String.valueOf(projected.getY().doubleValue()));
                dot.setAttribute("r", "1.1");
                dot.setAttribute("fill", "#ff0000");
                dot.setAttribute("fill-opacity", format(opacity(depth(placed), nearest, farthest)));
                g.appendChild(dot);
            });
        }
    }

    private Element line(SVGSolidsDocument<E, C> svgDocument, Element g, Edge<C, C> edge, FieldVector3<C, C> location, double nearest, double farthest) {
        FieldVector3<C, C> from = edge.from().plus(location);
        FieldVector3<C, C> to = edge.to().plus(location);
        Element line = SVG3DGroup.line(svgDocument, g, from, to);
        line.setAttribute("stroke-width", "1");
        String fromOpacity = format(opacity(depth(from), nearest, farthest));
        String toOpacity = format(opacity(depth(to), nearest, farthest));
        if (fromOpacity.equals(toOpacity)) {
            line.setAttribute("stroke", svgDocument.stroke());
            line.setAttribute("stroke-opacity", fromOpacity);
        } else {
            // the gradient must be in user space: the bounding box of a horizontal or vertical line has no height or width
            Element gradient = createElement(g.getOwnerDocument(), "linearGradient");
            // the group is only added to the document after it is filled, so count the gradients in both
            String id = "fade-" + (g.getOwnerDocument().getElementsByTagName("linearGradient").getLength() + g.getElementsByTagName("linearGradient").getLength());
            gradient.setAttribute("id", id);
            gradient.setAttribute("gradientUnits", "userSpaceOnUse");
            for (String attribute : List.of("x1", "y1", "x2", "y2")) {
                gradient.setAttribute(attribute, line.getAttribute(attribute));
            }
            gradient.appendChild(stop(g, "0", svgDocument.stroke(), fromOpacity));
            gradient.appendChild(stop(g, "1", svgDocument.stroke(), toOpacity));
            defs(g).appendChild(gradient);
            line.setAttribute("stroke", "url(#" + id + ")");
        }
        return line;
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
    private double depth(FieldVector3<C, C> point) {
        return -point.getZ().doubleValue();
    }

    private double opacity(double depth, double nearest, double farthest) {
        if (farthest <= nearest) {
            return 1;
        }
        return 1 - (1 - farthestOpacity) * (depth - nearest) / (farthest - nearest);
    }

    private static String format(double opacity) {
        return String.format(Locale.ROOT, "%.2f", opacity);
    }

    private static <C extends CompleteScalarFieldElement<C>> boolean facesViewer(Projection<C, C> projection, FieldVector3<C, C> pointOnFace, FieldVector3<C, C> normal) {
        FieldVector3<C, C> towardsViewer = projection.towardsViewer(pointOnFace);
        double tolerance = 1e-9 * towardsViewer.abs().doubleValue() * normal.abs().doubleValue();
        // a face seen exactly edge-on counts as facing the viewer: its edges are on the outline
        return towardsViewer.dot(normal).doubleValue() >= -tolerance;
    }

    /**
     * Whether all faces that contain all given points (relative to the polyhedron) turn away from the viewer.
     */
    private static <C extends CompleteScalarFieldElement<C>> boolean isHidden(List<FieldVector3<C, C>> points, List<Face<C, C>> allFaces, List<Face<C, C>> backFaces) {
        List<Face<C, C>> containing = allFaces.stream()
            .filter(face -> points.stream().allMatch(p -> face.vertices().stream().anyMatch(v -> close(v, p))))
            .toList();
        return !containing.isEmpty() && backFaces.containsAll(containing);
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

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
package org.meeuw.test.math.svg;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim2.Rectangle;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.RectangularCuboid;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.ParallelProjection;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim2.SVGFiguresDocument;
import org.meeuw.math.svg.dim3.SVGCuboidGrid;
import org.meeuw.math.svg.dim3.SVGPolyhedron;
import org.meeuw.math.svg.dim3.SVGSolidsDocument;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.svg.SVGDocument.default2DDocument;
import static org.meeuw.math.svg.SVGDocument.default3DDocument;

class SVGSolidsDocumentTest {

    final RectangularCuboid<RationalNumber, BigDecimalElement> size = RectangularCuboid.of(200, 100, 50);

    @Test
    void defaults() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument();

        assertThat(document.stroke()).isEqualTo("black");
        assertThat(document.textSize()).isEqualTo(4f);
        assertThat(document.groups()).isEmpty();
        assertThat(document.shapes()).isEmpty();
    }

    @Test
    void originDefaultsToCenter() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size);

        assertThat(document.size()).isEqualTo(size);
        assertThat(document.origin()).isEqualTo(FieldVector3.of(RationalNumber.of(100), RationalNumber.of(50), RationalNumber.of(25)));
    }

    @Test
    void buildDocument() {
        Document document = default3DDocument().withSize(size).buildDocument();

        Element root = document.getDocumentElement();
        assertThat(root.getNamespaceURI()).isEqualTo(SVG.SVG_NAMESPACE);
        assertThat(root.getTagName()).isEqualTo("svg");
        assertThat(root.getAttribute("width")).isEqualTo("200.0");
        assertThat(root.getAttribute("height")).isEqualTo("100.0");

        Element g = (Element) root.getFirstChild();
        assertThat(g.getTagName()).isEqualTo("g");
        assertThat(g.getAttribute("transform")).isEqualTo("translate(100,50)");
        assertThat(g.hasChildNodes()).isFalse();
    }

    @Test
    void withOrigin() {
        FieldVector3<RationalNumber, BigDecimalElement> origin = FieldVector3.of(RationalNumber.of(10), RationalNumber.of(20), RationalNumber.of(0));
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size).withOrigin(origin);

        assertThat(document.origin()).isEqualTo(origin);
        Element g = (Element) document.buildDocument().getDocumentElement().getFirstChild();
        assertThat(g.getAttribute("transform")).isEqualTo("translate(10,20)");
    }

    @Test
    void groupsAreAdded() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size);
        document.addInfo();

        assertThat(document.groups()).hasSize(1);
        Element root = document.buildDocument().getDocumentElement();
        // the info is not translated with the rest, but added to the root
        assertThat(root.getChildNodes().getLength()).isEqualTo(2);
        Element info = (Element) ((Element) root.getLastChild()).getFirstChild();
        assertThat(info.getAttribute("id")).isEqualTo("info");
    }

    @Test
    void cuboidGrid() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size);
        Document dom = document.buildDocument();
        Element parent = (Element) dom.getDocumentElement().getFirstChild();

        SVGCuboidGrid.<RationalNumber, BigDecimalElement>builder()
            .spacing(RectangularCuboid.of(10, 10, 10))
            .build()
            .accept(document, parent);

        assertThat(parent.getChildNodes().getLength()).isEqualTo(1);
        Element grid = (Element) parent.getFirstChild();
        assertThat(grid.getTagName()).isEqualTo("g");
        // 21 x's, 11 y's and 6 z's: back 21 + 11, floor 21 + 6, left side 11 + 6
        assertThat(grid.getElementsByTagName("line").getLength()).isEqualTo(76);
    }

    @Test
    void gridSpacingMustBePositive() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .addGrid(b -> b.spacing(RectangularCuboid.of(10, 0, 10)));

        assertThatThrownBy(document::buildDocument).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void defaultProjection() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size);

        // in front of the origin, at twice the largest of width (200) and height (100)
        assertThat(document.projection()).isInstanceOf(CentralProjection.class);
        assertThat(((CentralProjection<BigDecimalElement, BigDecimalElement>) document.projection()).eye()
            .eq(FieldVector3.of(BigDecimalElement.ZERO, BigDecimalElement.ZERO, BigDecimalElement.of(400)))).isTrue();
    }

    @Test
    void polyhedron() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .withProjection(new ParallelProjection<>())
            .addPolyhedron(new LocatedSolid<>(RectangularCuboid.of(2, 4, 6), FieldVector3.of(RationalNumber.of(10), RationalNumber.ZERO, RationalNumber.ZERO)), b -> b.vertices(true));

        assertThat(document.shapes()).hasSize(1);
        Element g = (Element) ((Element) document.buildDocument().getDocumentElement().getFirstChild()).getFirstChild();
        NodeList lines = g.getElementsByTagName("line");
        assertThat(lines.getLength()).isEqualTo(12);
        Element first = (Element) lines.item(0);
        // from vertex 0 (-1, -2, -3) to vertex 1 (1, -2, -3), moved 10 to the right, and z dropped
        assertThat(first.getAttribute("x1")).isEqualTo("9");
        assertThat(first.getAttribute("y1")).isEqualTo("-2");
        assertThat(first.getAttribute("x2")).isEqualTo("11");
        assertThat(first.getAttribute("y2")).isEqualTo("-2");
        assertThat(first.getAttribute("stroke")).isEqualTo("black");
        assertThat(g.getElementsByTagName("circle").getLength()).isEqualTo(8);
    }

    @Test
    void perspective() {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .addPolyhedron(RectangularCuboid.of(20, 20, 20));

        Element g = (Element) ((Element) document.buildDocument().getDocumentElement().getFirstChild()).getFirstChild();
        // the eye is at z = 400. The front face (z = 10) comes out larger than the back face (z = -10)
        Element front = (Element) g.getElementsByTagName("line").item(11); // from vertex 6 (-10, 10, 10) to 7 (10, 10, 10)
        Element back = (Element) g.getElementsByTagName("line").item(0);   // from vertex 0 (-10, -10, -10) to 1 (10, -10, -10)
        double frontLength = Double.parseDouble(front.getAttribute("x2")) - Double.parseDouble(front.getAttribute("x1"));
        double backLength = Double.parseDouble(back.getAttribute("x2")) - Double.parseDouble(back.getAttribute("x1"));
        assertThat(frontLength).isCloseTo(20 * 400 / 390d, within(0.02));
        assertThat(backLength).isCloseTo(20 * 400 / 410d, within(0.02));
    }

    /**
     * A cube right in front of the eye: only its front face faces the eye, so the edges of the back face and those
     * going into the depth are hidden.
     */
    @Test
    void hiddenEdges() {
        assertThat(lines(b -> {}, "line")).hasSize(12);
        assertThat(lines(b -> {}, "line").stream().filter(l -> l.hasAttribute("stroke-dasharray"))).hasSize(8);
        assertThat(lines(b -> b.hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN), "line")).hasSize(4);
        assertThat(lines(b -> b.hiddenEdges(SVGPolyhedron.HiddenEdges.VISIBLE), "line"))
            .hasSize(12)
            .noneMatch(l -> l.hasAttribute("stroke-dasharray"));
        assertThat(lines(b -> b.vertices(true), "circle")).hasSize(8);
        assertThat(lines(b -> b.vertices(true).hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN), "circle")).hasSize(4);
    }

    @Test
    void fading() {
        List<Element> gradients = lines(b -> {}, "linearGradient");
        // the 4 edges going into the depth
        assertThat(gradients).hasSize(4);
        assertThat(gradients.stream().map(e -> e.getAttribute("id"))).doesNotHaveDuplicates();
        Element stop = (Element) gradients.get(0).getElementsByTagName("stop").item(1);
        assertThat(stop.getAttribute("stop-opacity")).isIn("0.40", "1.00");

        List<Element> lines = lines(b -> {}, "line");
        assertThat(lines.stream().filter(l -> l.getAttribute("stroke").startsWith("url(#fade-"))).hasSize(4);
        // the front face
        assertThat(lines.stream().filter(l -> "1.00".equals(l.getAttribute("stroke-opacity")))).hasSize(4);
        // the back face
        assertThat(lines.stream().filter(l -> "0.40".equals(l.getAttribute("stroke-opacity")))).hasSize(4);

        assertThat(lines(b -> b.farthestOpacity(1), "linearGradient")).isEmpty();
    }

    /**
     * A turning cube: its lines are animated, with a frame every 90°, and its edges switch between dashed and solid.
     */
    @Test
    void turning() {
        Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> turning = b -> b
            .period(Duration.ofSeconds(8))
            .frames(4)
            .vertices(true);
        List<Element> animations = lines(turning, "animate");
        assertThat(animations).isNotEmpty().allSatisfy(a -> {
            assertThat(a.getAttribute("dur")).isEqualTo("8.0s");
            assertThat(a.getAttribute("repeatCount")).isEqualTo("indefinite");
        });
        Element x1 = animations.stream().filter(a -> "x1".equals(a.getAttribute("attributeName"))).findFirst().orElseThrow();
        // 4 frames, and back to the first
        assertThat(x1.getAttribute("values").split(";")).hasSize(5);

        List<Element> dashes = animations.stream().filter(a -> "stroke-dasharray".equals(a.getAttribute("attributeName"))).toList();
        assertThat(dashes).isNotEmpty().allSatisfy(a -> {
            assertThat(a.getAttribute("calcMode")).isEqualTo("discrete");
            assertThat(a.getAttribute("values")).doesNotContain("none");
            assertThat(a.getAttribute("keyTimes").split(";")).hasSize(4);
        });
        // without animation, the first frame is shown: like the cube that doesn't turn
        assertThat(lines(turning, "line").stream().filter(l -> "3,2".equals(l.getAttribute("stroke-dasharray")))).hasSize(8);
        assertThat(lines(turning, "circle")).hasSize(8);

        assertThat(lines(b -> turning.andThen(t -> t.hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN)).accept(b), "animate"))
            .anyMatch(a -> "visibility".equals(a.getAttribute("attributeName")));
        assertThatThrownBy(() -> lines(b -> b.period(Duration.ofSeconds(1)).frames(0), "line"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void startAngle() {
        // a cube turned 45° around the vertical axis, with the eye level with its middle: two side faces face the eye.
        // Hidden are the vertical edge at the back, and the 4 edges of the top and bottom at the back.
        List<Element> turned = lines(b -> b.startAngle(45), "line");
        assertThat(turned).hasSize(12);
        assertThat(turned.stream().filter(l -> "3,2".equals(l.getAttribute("stroke-dasharray")))).hasSize(5);
        assertThat(lines(b -> b.startAngle(45), "animate")).isEmpty();
    }

    private List<Element> lines(Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> builder, String tag) {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .addPolyhedron(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), builder);
        NodeList nodes = document.buildDocument().getElementsByTagName(tag);
        List<Element> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            result.add((Element) nodes.item(i));
        }
        return result;
    }

    @Test
    void solidsOnlyInASolidsDocument() {
        SVGFiguresDocument<RationalNumber, BigDecimalElement> figures = default2DDocument().withSize(Rectangle.of(10, 10));
        Document dom = figures.buildDocument();
        SVGPolyhedron<RationalNumber, BigDecimalElement> polyhedron = SVGPolyhedron.<RationalNumber, BigDecimalElement>builder()
            .polyhedron(LocatedSolid.atOrigin(RectangularCuboid.of(1, 1, 1)))
            .build();

        assertThatThrownBy(() -> polyhedron.accept(figures, dom.getDocumentElement())).isInstanceOf(IllegalArgumentException.class);
    }
}

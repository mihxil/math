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

import java.io.StringWriter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.Rectangle;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.Cone;
import org.meeuw.math.shapes.dim3.Cylinder;
import org.meeuw.math.shapes.dim3.Pyramid;
import org.meeuw.math.shapes.dim3.RectangularCuboid;
import org.meeuw.math.shapes.dim3.Solid;
import org.meeuw.math.shapes.dim3.Sphere;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.ParallelProjection;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim2.SVGFiguresDocument;
import org.meeuw.math.svg.dim3.SVGCuboidGrid;
import org.meeuw.math.svg.dim3.SVGPolyhedron;
import org.meeuw.math.svg.dim3.SVGSolidBuilder;
import org.meeuw.math.svg.dim3.SVGSolidOfRevolution;
import org.meeuw.math.svg.dim3.SVGSolidsDocument;
import org.meeuw.math.svg.dim3.SVGSphere;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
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
            .addSolid(new LocatedSolid<>(RectangularCuboid.of(2, 4, 6), FieldVector3.of(RationalNumber.of(10), RationalNumber.ZERO, RationalNumber.ZERO)), SVGPolyhedron.settings(b -> b.vertices(true)));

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
            .addSolid(RectangularCuboid.of(20, 20, 20));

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
        assertThat(stop.getAttribute("stop-opacity")).isIn("0.20", "1.00");

        List<Element> lines = lines(b -> {}, "line");
        assertThat(lines.stream().filter(l -> l.getAttribute("stroke").startsWith("url(#fade-"))).hasSize(4);
        // the front face
        assertThat(lines.stream().filter(l -> "1.00".equals(l.getAttribute("stroke-opacity")))).hasSize(4);
        // the back face
        assertThat(lines.stream().filter(l -> "0.20".equals(l.getAttribute("stroke-opacity")))).hasSize(4);

        assertThat(lines(b -> b.farthestOpacity(1), "linearGradient")).isEmpty();
    }

    /**
     * A turning cube: its lines are animated, with a frame every 90°, and its edges switch between dashed and solid.
     */
    /**
     * The dashes of an edge are measured along its length in space, so that they stay in place on it when it turns.
     */
    @Test
    void dashesAlongTheEdge() {
        assertThat(lines(b -> { }, "line")).hasSize(12)
            .allSatisfy(l -> assertThat(l.getAttribute("pathLength")).isEqualTo("20.00"));
        assertThat(lines(30, b -> b.period(Duration.ofSeconds(8)).frames(4), "line")).hasSize(12)
            .allSatisfy(l -> assertThat(l.getAttribute("pathLength")).isEqualTo("20.00"));
    }

    /**
     * Edges become hidden at the moment their faces turn away, also between frames: with a few frames almost at the
     * same moments as with many.
     */
    @Test
    void hiddenBetweenFrames() {
        List<List<Double>> few = dashMoments(12);
        List<List<Double>> many = dashMoments(360);
        assertThat(few).hasSameSizeAs(many);
        for (int i = 0; i < few.size(); i++) {
            assertThat(few.get(i)).hasSameSizeAs(many.get(i));
            for (int j = 0; j < few.get(i).size(); j++) {
                assertThat(few.get(i).get(j)).isCloseTo(many.get(i).get(j), within(0.005));
            }
        }
        // and not only at the frames
        assertThat(few.stream().flatMap(List::stream).filter(t -> Math.abs(t * 12 - Math.round(t * 12)) > 0.01)).isNotEmpty();
    }

    private List<List<Double>> dashMoments(int frames) {
        return lines(10, b -> b.period(Duration.ofSeconds(8)).frames(frames), "line").stream()
            .map(line -> {
                NodeList animations = line.getElementsByTagName("animate");
                for (int i = 0; i < animations.getLength(); i++) {
                    Element a = (Element) animations.item(i);
                    if ("stroke-dasharray".equals(a.getAttribute("attributeName"))) {
                        return Arrays.stream(a.getAttribute("keyTimes").split(";")).map(Double::valueOf).toList();
                    }
                }
                return List.<Double>of();
            })
            .toList();
    }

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
            // a value from every moment it changes on
            String[] keyTimes = a.getAttribute("keyTimes").split(";");
            assertThat(keyTimes).hasSameSizeAs(a.getAttribute("values").split(";"));
            assertThat(keyTimes[0]).isEqualTo("0.0000");
            assertThat(Arrays.stream(keyTimes).map(Double::valueOf).toList()).isSorted();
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
    void orientation() {
        // a cube turned 45° around the vertical axis, with the eye level with its middle: two side faces face the eye.
        // Hidden are the vertical edge at the back, and the 4 edges of the top and bottom at the back.
        List<Element> turned = lines(45, b -> {}, "line");
        assertThat(turned).hasSize(12);
        assertThat(turned.stream().filter(l -> "3,2".equals(l.getAttribute("stroke-dasharray")))).hasSize(5);
        assertThat(lines(45, b -> {}, "animate")).isEmpty();
    }

    /**
     * A filled cube right in front of the eye: its front face is drawn after the hidden edges, the other faces before.
     */
    @Test
    void filled() {
        Element g = group(b -> b.fill("#ff0000"));
        List<Element> drawn = new ArrayList<>();
        NodeList children = g.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element e && !"defs".equals(e.getTagName())) {
                drawn.add(e);
            }
        }
        // the faces (each a group of the face and its shading), the lines behind, the front face, the other lines
        assertThat(drawn.stream().map(Element::getTagName)).containsExactly(
            "g", "g", "g", "g", "g",
            "line", "line", "line", "line", "line", "line", "line", "line",
            "g",
            "line", "line", "line", "line");
        assertThat(drawn.subList(5, 13)).allMatch(l -> DASHES.equals(l.getAttribute("stroke-dasharray")));
        // the color is only on the group of the polyhedron
        assertThat(g.getAttribute("fill")).isEqualTo("#ff0000");
        Element front = drawn.get(13);
        assertThat(front.getAttribute("opacity")).isEqualTo("0.60");
        List<Element> layers = elements(front, "polygon");
        assertThat(layers).hasSize(2);
        assertThat(layers.get(0).hasAttribute("fill")).isFalse();
        assertThat(layers.get(0).getAttribute("points").split(" ")).hasSize(4);
        // the front face, lit by a light from (-1, -1, 1): 0.45 + 0.55 / √3 bright, so darkened by 0.23
        assertThat(layers.get(1).getAttribute("fill")).isEqualTo("black");
        assertThat(layers.get(1).getAttribute("fill-opacity")).isEqualTo("0.23");
        assertThat(layers.get(1).getAttribute("points")).isEqualTo(layers.get(0).getAttribute("points"));
        // the back face, turned away from the light: only the ambient 0.45
        assertThat(elements(g, "polygon").stream().filter(e -> "0.55".equals(e.getAttribute("fill-opacity")))).isNotEmpty();

        assertThat(lines(b -> b.fill("#ff0000").shaded(false).fillOpacity(1), "polygon"))
            .hasSize(6)
            .allSatisfy(p -> assertThat(p.hasAttribute("fill")).isFalse());
        assertThat(lines(b -> b.fill("#ff0000").shaded(false).fillOpacity(1), "g"))
            .noneMatch(f -> f.hasAttribute("opacity"));
        assertThat(lines(b -> b.fill("#ff0000").hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN), "line")).hasSize(4);
        assertThat(lines(b -> b.fill("#ff0000").hiddenEdges(SVGPolyhedron.HiddenEdges.VISIBLE), "line")).hasSize(12);
        // any color can be used
        assertThat(group(b -> b.fill("red")).getAttribute("fill")).isEqualTo("red");
    }

    /**
     * The light can come from anywhere: from straight in front the front face of a cube is fully lit, and not shaded at
     * all, from behind it gets only the ambient light. Spheres are shaded by the same light.
     */
    @Test
    void light() {
        Function<FieldVector3<RationalNumber, BigDecimalElement>, List<String>> shadows = light -> {
            NodeList polygons = default3DDocument().withSize(size)
                .withLight(light)
                .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> b.fill("#ff0000"))
                .buildDocument().getElementsByTagName("polygon");
            List<String> result = new ArrayList<>();
            for (int i = 0; i < polygons.getLength(); i++) {
                Element polygon = (Element) polygons.item(i);
                if (polygon.hasAttribute("fill-opacity")) {
                    result.add(polygon.getAttribute("fill-opacity"));
                }
            }
            return result;
        };
        // only the front face is lit; the other five are dark
        assertThat(shadows.apply(point(0, 0, 1))).containsExactly("0.55", "0.55", "0.55", "0.55", "0.55");
        // its length doesn't matter
        assertThat(shadows.apply(point(0, 0, 7))).isEqualTo(shadows.apply(point(0, 0, 1)));
        // from behind only the back face is lit, so the front one is dark too
        assertThat(shadows.apply(point(0, 0, -1))).containsExactly("0.55", "0.55", "0.55", "0.55", "0.55");
        assertThat(shadedFront(point(0, 0, -1))).isTrue();
        assertThat(shadedFront(point(0, 0, 1))).isFalse();
        // by default, from the upper left, in front
        assertThat(shadows.apply(point(-1, -1, 1))).contains("0.23");
        assertThatThrownBy(() -> shadows.apply(point(0, 0, 0))).isInstanceOf(IllegalArgumentException.class);

        // the highlight of a sphere is where the light comes from
        Element gradient = (Element) default3DDocument().withSize(size)
            .withLight(point(1, 0, 1))
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(20))), b -> b.fill("#ff0000"))
            .buildDocument().getElementsByTagName("radialGradient").item(0);
        assertThat(gradient.getAttribute("fx")).isEqualTo("0.85");
        assertThat(gradient.getAttribute("fy")).isEqualTo("0.50");
    }

    /**
     * A colored light colors what is turned to it: the layer over each face is in the color of the light that falls on
     * it, the white ambient light and the light itself, and is multiplied with the color of the face. A white light
     * draws just as no color at all.
     */
    @Test
    void lightColor() throws TransformerException {
        Function<String, Document> cube = color -> {
            SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
                .withLight(point(0, 0, 1));
            return (color == null ? document : document.withLightColor(color))
                .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> b.fill("#ff0000"))
                .buildDocument();
        };
        NodeList polygons = cube.apply("#f00").getElementsByTagName("polygon");
        List<String> layers = new ArrayList<>();
        for (int i = 0; i < polygons.getLength(); i++) {
            Element polygon = (Element) polygons.item(i);
            if (polygon.hasAttribute("fill")) {
                assertThat(polygon.getAttribute("style")).isEqualTo("mix-blend-mode:multiply");
                assertThat(((Element) polygon.getParentNode()).getAttribute("style")).isEqualTo("isolation:isolate");
                layers.add(polygon.getAttribute("fill"));
            }
        }
        // the front face gets the red light, 0.45 + 0.55 of it; the others only the ambient light, 0.45 of white
        assertThat(layers).containsExactlyInAnyOrder("#ff7373", "#737373", "#737373", "#737373", "#737373", "#737373");

        assertThat(xml(cube.apply("#ffffff"))).isEqualTo(xml(cube.apply(null)));
        assertThatThrownBy(() -> cube.apply("red")).isInstanceOf(IllegalArgumentException.class);

        // a sphere, from the light to its edge
        NodeList stops = default3DDocument().withSize(size)
            .withLightColor("#0000ff")
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(20))), b -> b.fill("#ff0000"))
            .buildDocument().getElementsByTagName("stop");
        assertThat(((Element) stops.item(0)).getAttribute("stop-color")).isEqualTo("#7373ff");
        assertThat(((Element) stops.item(1)).getAttribute("stop-color")).isEqualTo("#737373");
    }

    private static String xml(Document document) throws TransformerException {
        StringWriter writer = new StringWriter();
        SVG.marshal(document, new StreamResult(writer));
        return writer.toString();
    }

    /**
     * A turning filled cube: all faces and edges are drawn twice, and shown in the right layer.
     */
    @Test
    void filledAndTurning() {
        Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> turning = b -> b
            .fill("#3366cc")
            .period(Duration.ofSeconds(8))
            .frames(4);
        // every face is defined once, as a group of its polygon and its shading, and that group is used twice: in the
        // layer behind, and in the layer in front. Likewise every edge.
        List<Element> polygons = lines(turning, "polygon");
        assertThat(polygons).hasSize(6).allSatisfy(p -> {
            assertThat(p.getAttribute("id")).startsWith("shape-");
            assertThat(p.hasAttribute("fill")).isFalse();
            assertThat(animations(p)).containsExactly("points");
        });
        assertThat(lines(turning, "line")).hasSize(12);
        List<Element> uses = lines(turning, "use");
        // 6 faces and 12 edges, used twice, and in every face its polygon and its shading
        assertThat(uses).hasSize(6 * 2 + 12 * 2 + 6 * 2);
        List<Element> faceUses = uses.stream().filter(u -> u.getAttribute("href").startsWith("#face-")).toList();
        assertThat(faceUses).hasSize(12);
        // the top and bottom stay turned away from the eye, which is level with the middle. The side faces change sides.
        assertThat(faceUses).allSatisfy(u -> assertThat(u.getAttribute("visibility")).isIn("visible", "hidden"));
        assertThat(faceUses.stream().filter(u -> animations(u).contains("visibility"))).hasSize(8);
        // the shading of the side faces changes, that of the top and the bottom doesn't
        List<Element> shadows = uses.stream().filter(u -> "black".equals(u.getAttribute("fill"))).toList();
        assertThat(shadows).hasSize(6);
        assertThat(shadows.stream().filter(u -> animations(u).contains("fill-opacity"))).hasSize(4);
        assertThat(uses.stream().filter(u -> DASHES.equals(u.getAttribute("stroke-dasharray")))).hasSize(12);

        assertThat(lines(b -> turning.andThen(t -> t.hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN)).accept(b), "use")).hasSize(24 + 12);
        assertThat(lines(b -> turning.andThen(t -> t.hiddenEdges(SVGPolyhedron.HiddenEdges.VISIBLE)).accept(b), "use"))
            .hasSize(24 + 12)
            .filteredOn(u -> u.getAttribute("href").equals("#" + lines(turning, "line").get(0).getAttribute("id")))
            .noneMatch(u -> animations(u).contains("visibility"));
        assertThat(lines(b -> turning.andThen(t -> t.shaded(false)).accept(b), "use"))
            .noneMatch(u -> "black".equals(u.getAttribute("fill")));
    }

    /**
     * Two cubes of 20, seen straight on: one at the origin, and one 40 farther away, 10 to the right and 5 lower. Its
     * front face's top edge, at y = -5 from x = 0 to 20, is hidden behind the first one up to x = 10.
     */
    SVGSolidsDocument<RationalNumber, BigDecimalElement> twoCubes(Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> how) {
        return default3DDocument().withSize(size)
            .withProjection(new ParallelProjection<>())
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), SVGPolyhedron.settings(how))
            .addSolid(new LocatedSolid<>(RectangularCuboid.of(20, 20, 20),
                FieldVector3.of(RationalNumber.of(10), RationalNumber.of(5), RationalNumber.of(-40))), SVGPolyhedron.settings(how));
    }

    @Test
    void solidsHideEachOther() {
        Document document = twoCubes(b -> {}).buildDocument();
        Element parent = (Element) document.getDocumentElement().getFirstChild();
        Element far = (Element) parent.getChildNodes().item(0);
        Element near = (Element) parent.getChildNodes().item(1);
        // the farther cube is drawn first, though it was added last
        assertThat(comment(far)).contains("at (10,5,-40)");
        assertThat(comment(near)).doesNotContain("at (10,5,-40)");

        List<Element> farLines = elements(far, "line");
        assertThat(farLines).anySatisfy(l -> {
            assertThat(l.getAttribute("stroke-dasharray")).isEqualTo(DASHES);
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("y1"), l.getAttribute("x2"), l.getAttribute("y2")))
                .containsExactly("0", "-5", "10", "-5");
        });
        assertThat(farLines).anySatisfy(l -> {
            assertThat(l.getAttribute("stroke-dasharray")).isEmpty();
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("y1"), l.getAttribute("x2"), l.getAttribute("y2")))
                .containsExactly("10", "-5", "20", "-5");
        });
        // the nearer one is not hidden at all
        assertThat(elements(near, "line")).hasSize(12).noneMatch(l -> l.hasAttribute("stroke-dasharray"));

        // with the hidden parts left out, two of the farther cube's vertices are hidden too
        Document hidden = twoCubes(b -> b.hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN).vertices(true)).buildDocument();
        assertThat(hidden.getElementsByTagName("circle").getLength()).isEqualTo(8 + 6);
        assertThat(elements(hidden.getDocumentElement(), "line")).noneMatch(l -> l.hasAttribute("stroke-dasharray"));
    }

    /**
     * A turning solid neither hides others nor is hidden, except by being drawn before or after them.
     */
    @Test
    void turningSolidsDontHideEachOther() {
        Document document = twoCubes(b -> b.period(Duration.ofSeconds(1)).frames(2).hiddenEdges(SVGPolyhedron.HiddenEdges.VISIBLE)).buildDocument();
        assertThat(document.getElementsByTagName("line").getLength()).isEqualTo(24);
        Document oneTurning = default3DDocument().withSize(size)
            .withProjection(new ParallelProjection<>())
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> b.period(Duration.ofSeconds(1)).frames(2))
            .addSolid(new LocatedSolid<>(RectangularCuboid.of(20, 20, 20),
                FieldVector3.of(RationalNumber.of(10), RationalNumber.of(5), RationalNumber.of(-40))), b -> {})
            .buildDocument();
        // the standing cube is not split by the turning one
        assertThat(oneTurning.getElementsByTagName("line").getLength()).isEqualTo(24);
    }

    SVGSolidsDocument<RationalNumber, BigDecimalElement> straightOn() {
        return default3DDocument().withSize(size).withProjection(new ParallelProjection<>());
    }

    static FieldVector3<RationalNumber, BigDecimalElement> at(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    /**
     * A sphere on its own: every parallel and meridian is drawn as a visible and a hidden arc, and the outline.
     */
    @Test
    void sphere() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(10))), b -> {})
            .buildDocument();
        List<Element> polylines = elements(document.getDocumentElement(), "polyline");
        assertThat(polylines).hasSize((5 + 6) * 2 + 1);
        assertThat(polylines).filteredOn(l -> l.hasAttribute("stroke-dasharray")).hasSize(5 + 6);

        Document hidden = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(10))),
                SVGSphere.settings(b -> b.hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN).meridians(4).parallels(3).fill("#ffffff")))
            .buildDocument();
        assertThat(hidden.getElementsByTagName("polyline").getLength()).isEqualTo(4 + 3 + 1);
        // the sphere, and its shading
        assertThat(hidden.getElementsByTagName("polygon").getLength()).isEqualTo(2);
        assertThat(hidden.getElementsByTagName("radialGradient").getLength()).isEqualTo(1);
    }

    /**
     * A sphere of 10 at (10, -10, 0), in front of a cube of 20 at 40 behind the origin, hides the right half of the
     * top edge of the cube's front face.
     */
    @Test
    void sphereHidesCube() {
        Document document = straightOn()
            .addSolid(new LocatedSolid<>(RectangularCuboid.of(20, 20, 20), at(0, 0, -40)), b -> {})
            .addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(10)), at(10, -10, 0)), b -> {})
            .buildDocument();
        List<Element> lines = elements(document.getDocumentElement(), "line");
        assertThat(lines).anySatisfy(l -> {
            assertThat(l.getAttribute("stroke-dasharray")).isEqualTo(DASHES);
            assertThat(List.of(l.getAttribute("y1"), l.getAttribute("y2"))).containsExactly("-10", "-10");
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("x2"))).containsExactlyInAnyOrder("0", "10");
        });
        assertThat(lines).anySatisfy(l -> {
            assertThat(l.getAttribute("stroke-dasharray")).isEmpty();
            assertThat(List.of(l.getAttribute("y1"), l.getAttribute("y2"))).containsExactly("-10", "-10");
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("x2"))).containsExactlyInAnyOrder("-10", "0");
        });
    }

    /**
     * A cube in front of a sphere hides parts of its arcs and its outline, which are then split.
     */
    @Test
    void cubeHidesSphere() {
        Document alone = straightOn()
            .addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(10)), at(10, 0, -40)), b -> {})
            .buildDocument();
        Document behind = straightOn()
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> {})
            .addSolid(new LocatedSolid<>(new Sphere<>(RationalNumber.of(10)), at(10, 0, -40)), b -> {})
            .buildDocument();
        List<Element> visibleAlone = elements(alone.getDocumentElement(), "polyline").stream()
            .filter(l -> !l.hasAttribute("stroke-dasharray")).toList();
        List<Element> visibleBehind = elements(behind.getDocumentElement(), "polyline").stream()
            .filter(l -> !l.hasAttribute("stroke-dasharray")).toList();
        assertThat(elements(behind.getDocumentElement(), "polyline")).hasSizeGreaterThan(23);
        // only the right half of the sphere is still seen: no visible point at the left of the cube's edge at x = 10
        assertThat(visibleBehind).allSatisfy(l -> {
            for (String point : l.getAttribute("points").split(" ")) {
                assertThat(Double.parseDouble(point.split(",")[0])).isGreaterThanOrEqualTo(9.99);
            }
        });
        assertThat(visibleAlone).anySatisfy(l ->
            assertThat(l.getAttribute("points")).contains("0,"));
    }

    /**
     * A turning sphere only animates the part of the turn after which the meridians look the same again.
     */
    @Test
    void turningSphere() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(10))),
                SVGSphere.settings(b -> b.period(Duration.ofSeconds(12)).meridians(6).parallels(0).frames(72)))
            .buildDocument();
        List<Element> animations = elements(document.getDocumentElement(), "animate");
        // the points and the opacity of the visible and the hidden arc of every meridian
        assertThat(animations).filteredOn(a -> List.of("points", "stroke-opacity").contains(a.getAttribute("attributeName")))
            .hasSize(6 * 2 * 2);
        // and the dashes of the hidden ones, so that they turn with the sphere
        assertThat(animations).filteredOn(a -> !List.of("points", "stroke-opacity").contains(a.getAttribute("attributeName")))
            .allSatisfy(a -> {
                assertThat(a.getAttribute("attributeName")).isIn("pathLength", "stroke-dashoffset");
                assertThat(((Element) a.getParentNode()).getAttribute("stroke-dasharray")).isEqualTo("3,2");
            });
        assertThat(animations).allSatisfy(a -> {
            assertThat(a.getAttribute("dur")).isEqualTo("1.0s");
            if (a.getAttribute("attributeName").equals("points")) {
                // and more moments in a step where the meridian goes behind the outline
                assertThat(a.getAttribute("values").split(";").length).isGreaterThanOrEqualTo(6 + 1);
                if (a.hasAttribute("keyTimes")) {
                    assertThat(a.getAttribute("keyTimes").split(";")).hasSameSizeAs(a.getAttribute("values").split(";"));
                }
            } else {
                // 6 positions, and the next meridian
                assertThat(a.getAttribute("values").split(";")).hasSize(6 + 1);
            }
        });
        // a meridian goes behind the outline somewhere in the turn
        assertThat(animations).anySatisfy(a -> assertThat(a.getAttribute("values").split(";").length).isGreaterThan(6 + 1));
    }

    /**
     * An upright cylinder, seen straight on: the near half of both circles, the far half dashed, and the outline at the
     * sides.
     */
    @Test
    void cylinder() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(30))), b -> {})
            .buildDocument();
        List<Element> polylines = elements(document.getDocumentElement(), "polyline");
        assertThat(polylines).hasSize(6);
        assertThat(polylines).filteredOn(l -> l.hasAttribute("stroke-dasharray")).hasSize(2);
        // the outline: straight down at x = ±10
        assertThat(polylines).anySatisfy(l -> assertThat(l.getAttribute("points")).isEqualTo("10,15 10,-15"));
        assertThat(polylines).anySatisfy(l -> assertThat(l.getAttribute("points")).isEqualTo("-10,15 -10,-15"));

        Document filled = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(30)), turned(at(0, 1, 0), 10)),
                SVGSolidOfRevolution.settings(b -> b.fill("#336699").rulings(4).hiddenEdges(SVGPolyhedron.HiddenEdges.HIDDEN)))
            .buildDocument();
        // the back of the side and the two circles (seen edge on, so from behind), and the front of the side, and
        // their shading: the sides in strips between the 24 points of their arcs
        assertThat(filled.getElementsByTagName("polygon").getLength()).isEqualTo(4 + 2 + 2 * 23);
        assertThat(filled.getElementsByTagName("linearGradient").getLength()).isEqualTo(2 + 2 * 23);
        // no dashes: the near halves, the outline, and the two of the four rulings that are in front
        List<Element> lines = elements(filled.getDocumentElement(), "polyline");
        assertThat(lines).noneMatch(l -> l.hasAttribute("stroke-dasharray"));
        assertThat(lines).hasSize(2 + 2 + 2);
    }

    /**
     * Any solid can be added with the settings they all have: it is drawn as with the method for its kind.
     */
    @Test
    void addSolid() throws TransformerException {
        LocatedSolid<RationalNumber, BigDecimalElement, Sphere<RationalNumber, BigDecimalElement>> sphere =
            LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(20)));
        LocatedSolid<RationalNumber, BigDecimalElement, Cone<RationalNumber, BigDecimalElement>> cone =
            new LocatedSolid<>(new Cone<>(RationalNumber.of(10), RationalNumber.of(30)), at(0, 0, 0), turned(at(1, 0, 0), 20));
        LocatedSolid<RationalNumber, BigDecimalElement, Pyramid<RationalNumber, BigDecimalElement>> pyramid =
            LocatedSolid.atOrigin(new Pyramid<>(4, RationalNumber.of(20), RationalNumber.of(30)));

        Consumer<SVGSolidBuilder<RationalNumber, BigDecimalElement, ?>> settings = b -> b
            .fill("#336699")
            .circumscribedCuboid(true);
        for (LocatedSolid<RationalNumber, BigDecimalElement, ?> solid : List.of(sphere, cone, pyramid)) {
            assertThat(xml(straightOn().addSolid(solid, settings).buildDocument()))
                .isNotEqualTo(xml(straightOn().addSolid(solid, b -> {}).buildDocument()))
                .contains("#336699", SVG.CIRCUMSCRIBED);
        }

        // with what only that kind of solid has
        String plain = xml(straightOn().addSolid(cone, b -> {}).buildDocument());
        String sixRulings = xml(straightOn().addSolid(cone, SVGSolidOfRevolution.settings(b -> b.rulings(6))).buildDocument());
        assertThat(sixRulings).isNotEqualTo(plain);
        assertThat(xml(straightOn().addSolid(cone, b -> {
                if (b instanceof SVGSolidOfRevolution.Builder<?, ?> revolution) {
                    revolution.rulings(6);
                }
            }).buildDocument()))
            .isEqualTo(sixRulings);
        // and that is ignored for other kinds
        assertThat(xml(straightOn().addSolid(cone, SVGSphere.settings(b -> b.meridians(3))).buildDocument()))
            .isEqualTo(plain);
    }

    /**
     * A sphere of another class.
     */
    static class Ball<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> extends Sphere<F, C> {
        Ball(F radius) {
            super(radius);
        }
    }

    @SuppressWarnings("unchecked")
    static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> redBall(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGSphere.<E, C>builder()
            .sphere((LocatedSolid<E, C, Sphere<E, C>>) (LocatedSolid<E, C, ?>) solid)
            .fill("#ff0000");
    }

    @Test
    void registeredDrawing() throws TransformerException {
        LocatedSolid<RationalNumber, BigDecimalElement, Sphere<RationalNumber, BigDecimalElement>> ball =
            LocatedSolid.atOrigin(new Ball<>(RationalNumber.of(20)));
        LocatedSolid<RationalNumber, BigDecimalElement, Sphere<RationalNumber, BigDecimalElement>> sphere =
            LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(20)));

        // drawn as the sphere it extends
        assertThat(xml(straightOn().addSolid(ball, b -> {}).buildDocument()))
            .isEqualTo(xml(straightOn().addSolid(sphere, b -> {}).buildDocument()));

        SVGSolidsDocument.register(Ball.class, SVGSolidsDocumentTest::redBall);
        assertThat(xml(straightOn().addSolid(ball, b -> {}).buildDocument()))
            .isEqualTo(xml(straightOn().addSolid(sphere, b -> b.fill("#ff0000")).buildDocument()));

        assertThatThrownBy(() -> SVGSolidsDocument.register(String.class, SVGSolidsDocumentTest::redBall))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * A sphere that turns around another point than its center moves around it: its outline and its fill, and the
     * cuboid around it with it. Seen straight on, its center is where the middle of its outline is drawn.
     */
    @Test
    void sphereTurnsAroundAnotherPoint() {
        BigDecimalElement zero = BigDecimalElement.of(0);
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(10))), b -> b
                .turningPoint(FieldVector3.of(BigDecimalElement.of(20), zero, zero))
                .period(Duration.ofSeconds(4)).frames(8).fill("#336699").circumscribedCuboid(true))
            .buildDocument();
        Element outline = elements(document.getDocumentElement(), "polyline").stream()
            .filter(l -> l.getAttribute("points").trim().split(" ").length > 70)
            .findFirst().orElseThrow();
        List<String> frames = animated(outline, "points");
        // the whole turn, and back where it started
        assertThat(frames).hasSize(9);
        assertThat(frames.get(8)).isEqualTo(frames.get(0));
        // the turning point (20, 0, 0) stays where it is, the center goes around it
        assertThat(middleX(frames.get(0))).isCloseTo(0, within(0.1));
        assertThat(middleX(frames.get(2))).isCloseTo(20, within(0.1));
        assertThat(middleX(frames.get(4))).isCloseTo(40, within(0.1));
        // the fill moves along
        Element polygon = elements(document.getDocumentElement(), "polygon").get(0);
        assertThat(animated(polygon, "points")).isEqualTo(frames);

        // the cuboid around it turns the same way: at a quarter turn, it is around the sphere too
        Element cuboid = elements(document.getDocumentElement(), "g").stream()
            .filter(e -> e.getAttribute("class").contains("mihxil-circumscribed") && !elements(e, "line").isEmpty())
            .findFirst().orElseThrow();
        double[] sphereAtQuarter = middle(frames.get(2));
        double[] cuboidAtQuarter = new double[2];
        List<Element> edges = elements(cuboid, "line");
        for (Element edge : edges) {
            for (String[] end : new String[][]{{"x1", "y1"}, {"x2", "y2"}}) {
                cuboidAtQuarter[0] += Double.parseDouble(at(animated(edge, end[0]), 2)) / (2 * edges.size());
                cuboidAtQuarter[1] += Double.parseDouble(at(animated(edge, end[1]), 2)) / (2 * edges.size());
            }
        }
        assertThat(cuboidAtQuarter[0]).isCloseTo(sphereAtQuarter[0], within(0.1));
        assertThat(cuboidAtQuarter[1]).isCloseTo(sphereAtQuarter[1], within(0.1));
    }

    /**
     * The values of the animation of the attribute, or only its value if it isn't animated.
     */
    static List<String> animated(Element element, String attribute) {
        return elements(element, "animate").stream()
            .filter(a -> a.getAttribute("attributeName").equals(attribute))
            .findFirst()
            .map(a -> List.of(a.getAttribute("values").split(";")))
            .orElse(List.of(element.getAttribute(attribute)));
    }

    /**
     * The value at the frame, or the only value, if it doesn't change.
     */
    static String at(List<String> values, int frame) {
        return values.size() == 1 ? values.get(0) : values.get(frame);
    }

    /**
     * The average of the points, of which the last is the first again.
     */
    static double[] middle(String points) {
        String[] coordinates = points.trim().split("[ ,]+");
        int count = coordinates.length / 2 - 1;
        double[] sum = new double[2];
        for (int i = 0; i < count; i++) {
            sum[0] += Double.parseDouble(coordinates[2 * i]) / count;
            sum[1] += Double.parseDouble(coordinates[2 * i + 1]) / count;
        }
        return sum;
    }

    static double middleX(String points) {
        return middle(points)[0];
    }

    /**
     * The side of a solid of revolution is equally bright along its rulings: it is shaded in strips, each by a gradient
     * perpendicular to them. Seen tilted, they are not perpendicular to the base, along which a single gradient would go.
     */
    @Test
    void shadedAlongRulings() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(60)), turned(at(0, 0, 1), 30)),
                SVGSolidOfRevolution.settings(b -> b.fill("#336699").rulings(4)))
            .buildDocument();
        // a ruling, as drawn
        double[] ruling = elements(document.getDocumentElement(), "polyline").stream()
            .map(l -> l.getAttribute("points").trim().split("[ ,]+"))
            .filter(p -> p.length == 4)
            .map(p -> new double[]{Double.parseDouble(p[2]) - Double.parseDouble(p[0]), Double.parseDouble(p[3]) - Double.parseDouble(p[1])})
            .filter(d -> Math.hypot(d[0], d[1]) > 30)
            .findFirst().orElseThrow();
        List<Element> strips = elements(document.getDocumentElement(), "linearGradient").stream()
            .filter(g -> g.getAttribute("id").startsWith("shade-") && g.getElementsByTagName("stop").getLength() == 2)
            .toList();
        // the front and the back of the side, both in strips between the 24 points of their arcs
        assertThat(strips).hasSize(2 * 23);
        for (Element strip : strips) {
            double[] across = {
                Double.parseDouble(strip.getAttribute("x2")) - Double.parseDouble(strip.getAttribute("x1")),
                Double.parseDouble(strip.getAttribute("y2")) - Double.parseDouble(strip.getAttribute("y1"))};
            double length = Math.hypot(across[0], across[1]);
            if (length > 0.5) {
                double cos = (across[0] * ruling[0] + across[1] * ruling[1]) / length / Math.hypot(ruling[0], ruling[1]);
                assertThat(cos).isCloseTo(0, within(0.03));
            }
        }
    }

    /**
     * An upright cone, seen from the front and a bit from above: all of its base is behind the side, only the near
     * half is drawn as seen.
     */
    @Test
    void cone() {
        Document document = default3DDocument().withSize(size)
            .withProjection(new CentralProjection<>(FieldVector3.of(BigDecimalElement.of(0), BigDecimalElement.of(-200), BigDecimalElement.of(1000))))
            .addSolid(LocatedSolid.atOrigin(new Cone<>(RationalNumber.of(10), RationalNumber.of(30))), SVGSolidOfRevolution.settings(b -> b.rulings(6)))
            .buildDocument();
        List<Element> polylines = elements(document.getDocumentElement(), "polyline");
        assertThat(polylines).hasSize(2 + 2 + 6);
        // the far half of the base, and the rulings at the back
        assertThat(polylines).filteredOn(l -> l.hasAttribute("stroke-dasharray")).hasSizeBetween(3, 4);
    }

    /**
     * A cylinder in front of a cube hides the middle of its edges; a cone behind the cube is partly hidden by it.
     */
    @Test
    void solidsOfRevolutionHideAndAreHidden() {
        Document document = straightOn()
            .addSolid(new LocatedSolid<>(RectangularCuboid.of(40, 20, 20), at(0, 0, -40)), b -> {})
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(5), RationalNumber.of(60))), b -> {})
            .addSolid(new LocatedSolid<>(new Cone<>(RationalNumber.of(10), RationalNumber.of(20)), at(20, 0, -80)), b -> {})
            .buildDocument();
        List<Element> lines = elements(document.getDocumentElement(), "line");
        // the top edge of the cube's front face, from -20 to 20 at y = -10: hidden from -5 to 5
        assertThat(lines).anySatisfy(l -> {
            assertThat(l.getAttribute("stroke-dasharray")).isEqualTo(DASHES);
            assertThat(List.of(l.getAttribute("y1"), l.getAttribute("y2"))).containsExactly("-10", "-10");
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("x2"))).containsExactlyInAnyOrder("-5", "5");
        });
        // the cone's outline on the left, at x = 10 to 20, is behind the cube, which reaches x = 20
        Element cone = (Element) ((Element) document.getDocumentElement().getFirstChild()).getChildNodes().item(0);
        assertThat(comment(cone)).startsWith("Cone");
        assertThat(elements(cone, "polyline")).anySatisfy(l -> assertThat(l.getAttribute("stroke-dasharray")).isEqualTo(DASHES));
    }

    /**
     * A turning cylinder animates its lines, and which of them are behind.
     */
    /**
     * Like {@link #hiddenBetweenFrames()}: the lines of a turning cylinder, and its caps, switch at the moment they
     * turn, also between frames.
     */
    @Test
    void cylinderHiddenBetweenFrames() {
        List<List<Double>> few = cylinderMoments(12);
        List<List<Double>> many = cylinderMoments(360);
        assertThat(few).hasSameSizeAs(many);
        for (int i = 0; i < few.size(); i++) {
            assertThat(few.get(i)).hasSameSizeAs(many.get(i));
            for (int j = 0; j < few.get(i).size(); j++) {
                assertThat(few.get(i).get(j)).isCloseTo(many.get(i).get(j), within(0.005));
            }
        }
        assertThat(few.stream().flatMap(List::stream).filter(t -> Math.abs(t * 12 - Math.round(t * 12)) > 0.01)).isNotEmpty();
    }

    private List<List<Double>> cylinderMoments(int frames) {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(30)), turned(at(1, 0, 0), 10)),
                SVGSolidOfRevolution.settings(b -> b.axis(at(1, 0, 0)).period(Duration.ofSeconds(4)).frames(frames).rulings(6).fill("#336699")))
            .buildDocument();
        return elements(document.getDocumentElement(), "animate").stream()
            .filter(a -> "visibility".equals(a.getAttribute("attributeName")))
            .map(a -> Arrays.stream(a.getAttribute("keyTimes").split(";")).map(Double::valueOf).toList())
            .toList();
    }

    /**
     * A turning solid turns around an axis through its centroid, unless another turning point is given: a pyramid, of
     * which the centroid is below its origin, turning around a horizontal axis.
     */
    @Test
    void turningPoint() throws Exception {
        Pyramid<RationalNumber, BigDecimalElement> pyramid = new Pyramid<>(4, RationalNumber.of(20), RationalNumber.of(30));
        String byDefault = turningPyramid(pyramid, null);
        assertThat(turningPyramid(pyramid, pyramid.centroid())).isEqualTo(byDefault);
        assertThat(turningPyramid(pyramid, FieldVector3.origin(BigDecimalField.INSTANCE))).isNotEqualTo(byDefault);
    }

    private String turningPyramid(Pyramid<RationalNumber, BigDecimalElement> pyramid, FieldVector3<BigDecimalElement, BigDecimalElement> turningPoint) throws Exception {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(pyramid),
                b -> b.axis(at(1, 0, 0)).period(Duration.ofSeconds(4)).frames(8).fill("#336699").circumscribedCuboid(true).turningPoint(turningPoint))
            .buildDocument();
        StringWriter writer = new StringWriter();
        SVG.marshal(document, new StreamResult(writer));
        return writer.toString();
    }

    @Test
    void turningCylinder() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(30))),
                SVGSolidOfRevolution.settings(b -> b.axis(at(1, 0, 0)).period(Duration.ofSeconds(4)).frames(8).rulings(4).fill("#336699")))
            .buildDocument();
        List<String> attributes = elements(document.getDocumentElement(), "animate").stream()
            .map(a -> a.getAttribute("attributeName")).distinct().toList();
        // the stops of the strips of shading are at their two sides, only how dark they are changes
        assertThat(attributes).contains("points", "visibility", "stroke-opacity", "x1", "stop-opacity").doesNotContain("offset");
        assertThat(elements(document.getDocumentElement(), "animate"))
            .allSatisfy(a -> assertThat(a.getAttribute("dur")).isEqualTo("4.0s"));
    }

    /**
     * Solids can also be calculated with doubles, in a document for real numbers.
     */
    @Test
    void realNumbers() {
        Document document = default3DDocument(RealField.INSTANCE)
            .withSize(new RectangularCuboid<>(RealNumber.of(100), RealNumber.of(100), RealNumber.of(100)))
            .withProjection(new ParallelProjection<>())
            .addSolid(new RectangularCuboid<>(RealNumber.of(20), RealNumber.of(20), RealNumber.of(20)))
            .buildDocument();
        List<Element> lines = elements(document.getDocumentElement(), "line");
        assertThat(lines).hasSize(12);
        assertThat(lines).anySatisfy(l ->
            assertThat(List.of(l.getAttribute("x1"), l.getAttribute("y1"))).containsExactly("-10", "-10"));
        assertThat(default2DDocument(RealField.INSTANCE)).isNotNull();
    }

    private static String comment(Element group) {
        NodeList children = group.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Comment comment) {
                return comment.getData();
            }
        }
        return null;
    }

    private static List<Element> elements(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        List<Element> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            result.add((Element) nodes.item(i));
        }
        return result;
    }

    private static List<String> animations(Element element) {
        NodeList animations = element.getElementsByTagName("animate");
        List<String> result = new ArrayList<>();
        for (int i = 0; i < animations.getLength(); i++) {
            result.add(((Element) animations.item(i)).getAttribute("attributeName"));
        }
        return result;
    }

    private Element group(Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> builder) {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), SVGPolyhedron.settings(builder));
        return (Element) ((Element) document.buildDocument().getDocumentElement().getFirstChild()).getFirstChild();
    }

    private static final String DASHES = "3,2";

    /**
     * Whether the front face of a filled cube (the last face drawn, in front of the rest) is shaded, lit from the given direction.
     */
    private boolean shadedFront(FieldVector3<RationalNumber, BigDecimalElement> light) {
        Element g = (Element) ((Element) default3DDocument().withSize(size)
            .withLight(light)
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> b.fill("#ff0000"))
            .buildDocument().getDocumentElement().getFirstChild()).getFirstChild();
        List<Element> faces = new ArrayList<>();
        for (int i = 0; i < g.getChildNodes().getLength(); i++) {
            if (g.getChildNodes().item(i) instanceof Element e && "g".equals(e.getTagName())) {
                faces.add(e);
            }
        }
        return faces.get(faces.size() - 1).getElementsByTagName("polygon").getLength() == 2;
    }

    private static FieldVector3<RationalNumber, BigDecimalElement> point(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    private List<Element> lines(Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> builder, String tag) {
        return lines(0, builder, tag);
    }

    /**
     * The elements of a cube, turned by a number of degrees around the vertical axis.
     */
    private List<Element> lines(int degrees, Consumer<SVGPolyhedron.Builder<RationalNumber, BigDecimalElement>> builder, String tag) {
        SVGSolidsDocument<RationalNumber, BigDecimalElement> document = default3DDocument().withSize(size)
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20), degrees == 0 ? null : turned(at(0, 1, 0), degrees)), SVGPolyhedron.settings(builder));
        NodeList nodes = document.buildDocument().getElementsByTagName(tag);
        List<Element> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            result.add((Element) nodes.item(i));
        }
        return result;
    }

    /**
     * A grid can be drawn on a cube of its own, instead of on the size of the document.
     */
    @Test
    void gridOfItsOwnSize() {
        Document document = default3DDocument().withSize(RectangularCuboid.of(200, 160, 100))
            .addGrid(b -> b.size(RectangularCuboid.of(80, 80, 80)).spacing(RectangularCuboid.of(10, 10, 10)))
            .buildDocument();
        // 9 lines on each of the 2 sides of the 3 planes
        assertThat(gridLines(document)).isEqualTo(6 * 9);
        // the dashes measured along them in space: all lines are as long as the cube
        assertThat(elements(document.getDocumentElement(), "g").stream()
            .filter(g -> "grid".equals(g.getAttribute("id")))
            .flatMap(g -> elements(g, "line").stream())
            .map(l -> l.getAttribute("pathLength"))).hasSize(6 * 9).containsOnly("80.00");
        Document onTheDocument = default3DDocument().withSize(RectangularCuboid.of(200, 160, 100))
            .addGrid(b -> b.spacing(RectangularCuboid.of(20, 20, 20)))
            .buildDocument();
        // 11 and 9 on the back, 11 and 6 on the floor, 9 and 6 on the left
        assertThat(gridLines(onTheDocument)).isEqualTo(11 + 9 + 11 + 6 + 9 + 6);
    }

    /**
     * The upright cuboid around a cube that is turned by 45° around the vertical axis is wider than the cube, and when
     * it turns, it changes with it. The sphere around it is drawn too.
     */
    @Test
    void circumscribed() {
        Document still = straightOn()
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20), turned(at(0, 1, 0), 45)),
                b -> b.circumscribedCuboid(true).circumscribedSphere(true))
            .buildDocument();
        // the edges behind the cube before it, the others after it
        List<Element> groups = elements(still.getDocumentElement(), "g").stream()
            .filter(g -> "blue".equals(g.getAttribute("stroke"))).toList();
        assertThat(groups).hasSize(2);
        List<Element> edges = groups.stream().flatMap(g -> elements(g, "line").stream()).toList();
        assertThat(edges).hasSize(12);
        assertThat(elements(groups.get(0), "line")).isNotEmpty();
        assertThat(groups.get(0).compareDocumentPosition(elements(still.getDocumentElement(), "polygon").get(0)) & Node.DOCUMENT_POSITION_FOLLOWING)
            .as("the edges behind it before the faces of the cube").isNotZero();
        // straight on, without perspective, the cuboid is 20√2 wide
        double width = 0;
        for (Element e : edges) {
            width = Math.max(width, Math.abs(Double.parseDouble(e.getAttribute("x2")) - Double.parseDouble(e.getAttribute("x1"))));
        }
        assertThat(width).isCloseTo(20 * Math.sqrt(2), within(0.01));
        // its dashes are measured along its edges in space, like those of the solid: 4 edges 20 long, 8 of 20√2
        List<String> lengths = edges.stream().map(e -> e.getAttribute("pathLength")).toList();
        assertThat(lengths).containsOnly("20.00", "28.28");
        assertThat(lengths.stream().filter("20.00"::equals)).hasSize(4);
        assertThat(elements(still.getDocumentElement(), "polygon").stream().filter(p -> "none".equals(p.getAttribute("fill")))).hasSize(1);
        assertThat(elements(still.getDocumentElement(), "animate")).isEmpty();

        Document turning = straightOn()
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)),
                b -> b.circumscribedCuboid(true).period(Duration.ofSeconds(4)).frames(8))
            .buildDocument();
        assertThat(elements(turning.getDocumentElement(), "g").stream()
            .filter(g -> "blue".equals(g.getAttribute("stroke")))
            .flatMap(g -> elements(g, "animate").stream())).isNotEmpty();
    }

    /**
     * Dots can show where a polyhedron touches its sphere and cuboid: a cube touches its sphere in its 8 vertices, and
     * its cuboid on each of its 6 faces. Those turned away from the viewer are drawn before the cube, which covers them.
     */
    @Test
    void touchingPoints() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20), turned(at(1, 1, 0), 30)),
                b -> b.circumscribedCuboid(true).circumscribedSphere(true).touchingPoints(true).fill("#6699cc"))
            .buildDocument();
        List<Element> dots = elements(document.getDocumentElement(), "circle").stream()
            .filter(c -> "1.2".equals(c.getAttribute("r"))).toList();
        assertThat(dots).hasSize(8 + 6);
        Element firstFace = elements(document.getDocumentElement(), "polygon").get(0);
        long behind = dots.stream().filter(d -> (d.compareDocumentPosition(firstFace) & Node.DOCUMENT_POSITION_FOLLOWING) != 0).count();
        assertThat(behind).isGreaterThan(0).isLessThan(dots.size());

        Document without = straightOn()
            .addSolid(LocatedSolid.atOrigin(RectangularCuboid.of(20, 20, 20)), b -> b.circumscribedCuboid(true).circumscribedSphere(true))
            .buildDocument();
        assertThat(elements(without.getDocumentElement(), "circle").stream().filter(c -> "1.2".equals(c.getAttribute("r")))).isEmpty();
    }

    @Test
    void touchingCircles() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Cylinder<>(RationalNumber.of(10), RationalNumber.of(30)), turned(at(1, 0, 0), 30)),
                b -> b.circumscribedCuboid(true).circumscribedSphere(true).touchingPoints(true).fill("#6699cc"))
            .buildDocument();
        // the circles along which it touches the sphere, in pieces, some behind, some in front
        List<Element> pieces = elements(document.getDocumentElement(), "line").stream()
            .filter(l -> "round".equals(l.getAttribute("stroke-linecap"))).toList();
        assertThat(pieces).hasSize(2 * 36);
        assertThat(elements(document.getDocumentElement(), "circle").stream().filter(c -> "1.2".equals(c.getAttribute("r")))).hasSize(6);
    }

    @Test
    void sphereTouchingPoints() {
        Document document = straightOn()
            .addSolid(LocatedSolid.atOrigin(new Sphere<>(RationalNumber.of(20))), b -> b.circumscribedCuboid(true).touchingPoints(true).fill("#6699cc"))
            .buildDocument();
        assertThat(elements(document.getDocumentElement(), "circle").stream().filter(c -> "1.2".equals(c.getAttribute("r")))).hasSize(6);
    }

    private static int gridLines(Document document) {
        return elements(document.getDocumentElement(), "g").stream()
            .filter(g -> "grid".equals(g.getAttribute("id")))
            .findFirst().orElseThrow()
            .getElementsByTagName("line").getLength();
    }

    static Rotation<BigDecimalElement> turned(FieldVector3<RationalNumber, BigDecimalElement> axis, int degrees) {
        return RotationGroup.of(BigDecimalField.INSTANCE).rotation(axis.complete(), Angle.degrees(degrees).radians(BigDecimalField.INSTANCE));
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

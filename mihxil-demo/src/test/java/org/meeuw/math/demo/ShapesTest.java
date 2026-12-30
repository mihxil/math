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
package org.meeuw.math.demo;

import lombok.extern.log4j.Log4j2;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.svg.dim3.SVGPolyhedron;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

@Log4j2
class ShapesTest {

    @Test
    void types() {
        assertThat(Shapes.types())
            .contains("\"name\":\"CUBE\"")
            .contains("\"name\":\"TRUNCATED_ICOSAHEDRON\"")
            .contains("\"name\":\"RHOMBIC_DODECAHEDRON\"")
            .contains("\"label\":\"Truncated icosahedron\"")
            .contains("\"name\":\"CONE\"");
        assertThat(Shapes.typeList()).hasSize(16 + 5 + 13 + 13 + 6 + 6);
    }

    /**
     * The formulas apart, in MathML, with their definitions, and in the info only if asked for.
     */
    @Test
    void formulas() throws Exception {
        assertThat(Shapes.formulas("type=ELLIPSOID")).contains("<math", "volume: ");
        assertThat(Shapes.formulas("type=SNUB_CUBE")).contains("where", "surface area: ");
        assertThat(Shapes.formulas("type=ELLIPSE&height=0.5")).contains("<math", "area: ");
        // no formulas, no symbols
        assertThat(Shapes.formulas("type=CONVEX_POLYGON")).doesNotContain("<math");
        String with = Shapes.svg("type=ELLIPSOID&height=0.8&ratio=0.4&angle=30&info=true&formulas=true&grid=true");
        String without = Shapes.svg("type=ELLIPSOID&height=0.8&ratio=0.4&angle=30&info=true&grid=true");
        assertThat(with).contains("<math");
        assertThat(without).contains("volume: ").doesNotContain("<math");
    }

    @Test
    void torus() throws Exception {
        assertThat(Shapes.formulas("type=TORUS")).contains("<math", "volume: ", "surface area: ");
        long start = System.nanoTime();
        String still = Shapes.svg("type=TORUS&height=0.5&angle=40&fill=%23cc9944");
        long between = System.nanoTime();
        String turning = Shapes.svg("type=TORUS&height=0.5&angle=40&fill=%23cc9944&period=10");
        long end = System.nanoTime();
        log.info("torus standing still: {} ms, {} characters; turning: {} ms, {} characters",
            (between - start) / 1_000_000, still.length(), (end - between) / 1_000_000, turning.length());
        assertThat(still).contains("<polyline").doesNotContain("<animate");
        assertThat(turning).contains("<animate", "clipPath");
    }

    /**
     * The parameters by name, as a query, or with the builder: what is not given has its default.
     */
    @Test
    void parameters() throws Exception {
        Shapes.Parameters parsed = Shapes.Parameters.parse("type=ELLIPSOID&height=0.8&ratio=&fill=%236699cc&info&hiddenEdges=dotted&axis=0,+1,+0");
        Shapes.Parameters built = Shapes.Parameters.builder()
            .type("ELLIPSOID")
            .height(0.8)
            .fill("#6699cc")
            .info(true)
            .hiddenEdges(SVGPolyhedron.HiddenEdges.DOTTED)
            .axis("0, 1, 0")
            .build();
        assertThat(parsed).isEqualTo(built);
        assertThat(parsed.ratio()).isEqualTo(Shapes.RATIO);
        assertThat(parsed.sides()).isEqualTo(5);
        assertThat(parsed.eye()).isEqualTo(Shapes.EYE);
        assertThat(Shapes.svg(built)).isEqualTo(Shapes.svg("type=ELLIPSOID&height=0.8&fill=%236699cc&info=true&hiddenEdges=dotted&axis=0, 1, 0"));
        assertThatThrownBy(() -> Shapes.Parameters.parse("type=CUBE&colour=red"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("colour");
        assertThatThrownBy(() -> Shapes.Parameters.parse("height=2"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("type");
        assertThatThrownBy(() -> Shapes.Parameters.parse("type=CUBE&sides=many"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("sides");
    }

    @Test
    void everyType() throws Exception {
        for (Shapes.Type type : Shapes.typeList()) {
            if (type.dimensions() == 2) {
                String svg = Shapes.figure("type=" + type.name() + "&height=0.6&sides=6&seed=3&angle=20&period=10&circumscribedCircle=true&circumscribedRectangle=true&inscribedCircle=true&firstVertex=true&info=true&formulas=true&grid=true");
                assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<circle ", "<ellipse ", "<polygon ", "<path ");
                // turning a round one would show nothing
                if (type.round()) {
                    assertThat(svg).as(type.name()).doesNotContain("<animateTransform");
                } else {
                    assertThat(svg).as(type.name()).contains("<animateTransform");
                }
                assertThat(svg).as(type.name()).contains("id=\"info\"", "area: ", "perimeter: ");
                continue;
            }
            String svg = Shapes.svg("type=" + type.name() + "&height=1.5&sides=6&angle=30&info=true&formulas=true&grid=true");
            assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<line ", "<polyline ");
            assertThat(svg).as(type.name()).contains("id=\"info\"", "volume: ", "surface area: ");
        }
    }

    /**
     * A snapshot of a turning figure: standing still, at a part of a degree.
     */
    @Test
    void figureSnapshot() throws Exception {
        String svg = Shapes.figure("type=STAR_POLYGON&sides=5&angle=12.34&period=0&circumscribedCircle=true&circumscribedRectangle=true&firstVertex=true&info=true&formulas=true&grid=true");
        assertThat(svg).doesNotContain("<animate").contains("<polygon ");
    }

    /**
     * How far a figure is turned is written in degrees, like it is chosen.
     */
    @Test
    void anglesInDegrees() throws Exception {
        assertThat(Shapes.figure("type=ELLIPSE&height=0.5&angle=30&firstVertex=true&info=true&formulas=true&grid=true")).contains("30°");
    }

    /**
     * How far the top side of a parallelogram is shifted can be chosen, and by default it is half its base.
     */
    @Test
    void parallelogramOffset() throws Exception {
        String standard = Shapes.figure("type=PARALLELOGRAM&height=0.5&angle=0&firstVertex=true&info=true&formulas=true&grid=true");
        assertThat(Shapes.figure("type=PARALLELOGRAM&height=0.5&ratio=0.5&angle=0&firstVertex=true&info=true&formulas=true&grid=true")).isEqualTo(standard);
        assertThat(Shapes.figure("type=PARALLELOGRAM&height=0.5&ratio=1&angle=0&firstVertex=true&info=true&formulas=true&grid=true"))
            .isNotEqualTo(standard)
            .contains("d = 1");
    }

    /**
     * A kite has two ratios: how long the parts of its axis are, relative to its width.
     */
    @Test
    void kite() throws Exception {
        assertThat(Shapes.figure("type=KITE&height=1.5&ratio=0.3&angle=0&firstVertex=true&info=true&formulas=true&grid=true"))
            .contains("Kite{top: 0.3, bottom: 1.5, width: 1}");
    }

    /**
     * Figures can be filled, like solids, with the color on a group only, so it can be changed without drawing again;
     * their info then is in a darker shade of it.
     */
    @Test
    void filledFigure() throws Exception {
        assertThat(Shapes.figure("type=ANNULUS&angle=0&firstVertex=true&info=true&formulas=true&grid=true"))
            .contains("fill=\"none\"")
            .doesNotContain("#b3cce6");
        assertThat(Shapes.figure("type=ANNULUS&angle=0&fill=%23b3cce6&firstVertex=true&info=true&formulas=true&grid=true"))
            .contains("fill=\"#b3cce6\"", "fill-opacity=\"0.2\"", "fill-rule=\"evenodd\"", "fill=\"#515c68\"");
    }

    /**
     * Dots can show where a figure touches the circle and the rectangle around it: a square touches its circle in its 4
     * corners, and its rectangle, turned by 30°, in a corner on each side.
     */
    @Test
    void touching() throws Exception {
        String with = Shapes.figure("type=REGULAR_POLYGON&sides=4&angle=30&circumscribedCircle=true&circumscribedRectangle=true&touching=true");
        assertThat(with.split("<circle ", -1).length - 1).isEqualTo(1 + 4 + 4);
        assertThat(with.split("r=\"1.2\"", -1).length - 1).isEqualTo(8);
        String without = Shapes.figure("type=REGULAR_POLYGON&sides=4&angle=30&circumscribedCircle=true&circumscribedRectangle=true");
        assertThat(without).doesNotContain("r=\"1.2\"");
    }

    /**
     * A dot can show the first vertex of a polygon, which shows how it is turned, and only a polygon has vertices.
     */
    @Test
    void firstVertex() throws Exception {
        assertThat(Shapes.figure("type=PARALLELOGRAM&height=0.5&angle=0&firstVertex=true"))
            .contains("Dot showing the first vertex", "fill=\"#ff0000\"");
        assertThat(Shapes.figure("type=PARALLELOGRAM&height=0.5&angle=0"))
            .doesNotContain("Dot showing the first vertex", "fill=\"#ff0000\"");
        assertThat(Shapes.typeList().stream().filter(Shapes.Type::polygon).map(Shapes.Type::name))
            .contains("REGULAR_POLYGON", "PARALLELOGRAM", "CONVEX_POLYGON")
            .doesNotContain("CIRCLE", "ELLIPSE", "STADIUM", "CUBE");
    }

    /**
     * A triangle has two ratios: its height, and above which point of its base its top is. Not only right triangles.
     */
    @Test
    void triangle() throws Exception {
        // 3, 4, 5: the top above the start of the base is a right triangle
        assertThat(Shapes.figure("type=TRIANGLE&height=0.75&ratio=0&angle=0&firstVertex=true&info=true&formulas=true&grid=true"))
            .contains("Triangle{a: 1.2, b: 0.8, c: 1}"); // 1.25 and 0.75, with the uncertainty of a square root
        // above the middle, it is isosceles
        assertThat(Shapes.figure("type=TRIANGLE&height=0.75&ratio=0.5&angle=0&firstVertex=true&info=true&formulas=true&grid=true"))
            .containsPattern("Triangle\\{a: ([^,]+), b: \\1, c: 1}");
    }

    /**
     * Turning a round figure shows nothing, so it isn't, and it is its own circumscribed circle.
     */
    @Test
    void round() throws Exception {
        String annulus = Shapes.figure("type=ANNULUS&angle=30&period=10&circumscribedCircle=true&firstVertex=true&info=true&formulas=true&grid=true");
        assertThat(annulus)
            .doesNotContain("animateTransform", "Circumscribed circle", "30°")
            .isEqualTo(Shapes.figure("type=ANNULUS&angle=0&firstVertex=true&info=true&formulas=true&grid=true"));
        assertThat(Shapes.typeList().stream().filter(Shapes.Type::round).map(Shapes.Type::name)).containsExactlyInAnyOrder("CIRCLE", "ANNULUS");
    }

    /**
     * The random points of a convex hull are the same for the same seed, and others for another.
     */
    @Test
    void convexPolygonSeed() throws Exception {
        String one = Shapes.figure("type=CONVEX_POLYGON&sides=8&seed=1&angle=0&firstVertex=true&grid=true");
        assertThat(Shapes.figure("type=CONVEX_POLYGON&sides=8&seed=1&angle=0&firstVertex=true&grid=true")).isEqualTo(one);
        assertThat(Shapes.figure("type=CONVEX_POLYGON&sides=8&seed=2&angle=0&firstVertex=true&grid=true")).isNotEqualTo(one);
    }

    /**
     * What it is, and how large at size 1, is only written if asked.
     */
    @Test
    void info() throws Exception {
        assertThat(Shapes.svg("type=CUBE&angle=20&period=0&grid=true")).doesNotContain("id=\"info\"");
        assertThat(Shapes.figure("type=CIRCLE&angle=0&circumscribedCircle=true&circumscribedRectangle=true&inscribedCircle=true&firstVertex=true&grid=true")).doesNotContain("id=\"info\"");
        // about the cube of size 1, not about how large it is drawn, with the formulas
        assertThat(Shapes.svg("type=CUBE&angle=20&period=0&info=true&formulas=true&grid=true"))
            .contains(">a = 1<", ">volume: a³ = 1<", ">surface area: 6 a² = 6<", "# faces: 6");
        assertThat(Shapes.figure("type=RECTANGLE&height=0.5&angle=0&firstVertex=true&info=true&formulas=true&grid=true")).contains(">w = 1, h = 0.5<", ">area: w h = 0.5<");
    }

    /**
     * Whatever its proportions, the circumscribed sphere fills the height.
     */
    /**
     * The axis, the distance of the eye and the light can be chosen.
     */
    @Test
    void view() throws Exception {
        // from nearby, a smaller sphere fills it
        assertThat(Shapes.fittingRadius(200)).isLessThan(Shapes.fittingRadius(600));

        String standard = Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&grid=true");
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&axis=1, 2, 0&eye=600&light=-1;-1;1&grid=true")).isEqualTo(standard);
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&axis=0, 1, 0&grid=true")).isNotEqualTo(standard);
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&eye=300&grid=true")).isNotEqualTo(standard);
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&light=1, 0, 1&grid=true")).isNotEqualTo(standard);
        // a white light is no color
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&lightColor=%23ffffff&grid=true")).isEqualTo(standard);
        assertThat(Shapes.svg("type=CUBE&angle=20&fill=%236699cc&period=0&lightColor=%23ffcc88&grid=true")).isNotEqualTo(standard);

        assertThatThrownBy(() -> Shapes.svg("type=CUBE&angle=20&period=0&axis=1, 2&grid=true"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("three numbers");
        assertThatThrownBy(() -> Shapes.svg("type=CUBE&angle=20&period=0&eye=-600&grid=true"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("in front");
        assertThatThrownBy(() -> Shapes.svg("type=CUBE&angle=20&period=0&lightColor=orange&grid=true"))
            .hasMessageContaining("#ffcc88");
        assertThatThrownBy(() -> Shapes.svg("type=CUBE&angle=20&period=0&light=0, 0, 0&grid=true"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no direction");
    }

    @Test
    void fills() {
        double radius = Shapes.fittingRadius(600);
        // the drawing is 160 high, of which 96% is filled, by a circle of radius 76.8: seen from the eye at distance D,
        // a sphere with radius r looks like a circle with radius r D / √(D² - r²)
        assertThat(radius * 600 / Math.sqrt(600 * 600 - radius * radius)).isCloseTo(76.8, within(1e-6));
        assertThat(Shapes.reach(Shapes.solid("CUBE", RealNumber.of(2), RealNumber.of(2), RealNumber.of(2), 4).circumscribedSphere(), FieldVector3.origin(RealField.INSTANCE)))
            .isCloseTo(Math.sqrt(3), within(1e-9));
        // a high pyramid's sphere is lower than its middle
        assertThat(Shapes.reach(Shapes.solid("PYRAMID", RealNumber.of(2), RealNumber.of(4), RealNumber.of(2), 4).circumscribedSphere(), FieldVector3.origin(RealField.INSTANCE)))
            .isCloseTo(0.25 + 2.25, within(1e-9));
    }

    /**
     * Turning around its center of gravity, a triangle is moved so that that is in the middle of the drawing, where it
     * turns around. Around the origin, or standing still, it is not moved.
     */
    @Test
    void turningPointInTheMiddle() throws Exception {
        String centroid = Shapes.figure("type=TRIANGLE&height=0.75&ratio=0&angle=0&period=10&turnAround=centroid");
        assertThat(centroid).contains("data-centroid-at-origin=\"false\"");
        java.util.regex.Matcher translate = java.util.regex.Pattern.compile("translate\\((-?[0-9.]+),(-?[0-9.]+)\\)").matcher(centroid);
        // the first one moves the origin to the middle of the drawing
        assertThat(translate.find()).isTrue();
        assertThat(translate.group()).isEqualTo("translate(100,80)");
        assertThat(translate.find()).isTrue();
        java.util.regex.Matcher around = java.util.regex.Pattern.compile("from=\"0 (-?[0-9.]+) (-?[0-9.]+)\"").matcher(centroid);
        assertThat(around.find()).isTrue();
        assertThat(Double.parseDouble(translate.group(1)) + Double.parseDouble(around.group(1))).isCloseTo(0, within(1e-2));
        assertThat(Double.parseDouble(translate.group(2)) + Double.parseDouble(around.group(2))).isCloseTo(0, within(1e-2));

        assertThat(Shapes.figure("type=TRIANGLE&height=0.75&ratio=0&angle=0&period=10&turnAround=origin"))
            .doesNotContain("translate(15.36");
        assertThat(Shapes.figure("type=REGULAR_POLYGON&sides=5&angle=0&period=10&turnAround=centroid"))
            .contains("data-centroid-at-origin=\"true\"");
        assertThat(Shapes.svg("type=CONE&height=1&angle=0&period=10&turnAround=centroid"))
            .contains("data-centroid-at-origin=\"false\"");
        assertThat(Shapes.svg("type=CUBE&height=1&angle=0&period=10&turnAround=centroid"))
            .contains("data-centroid-at-origin=\"true\"");
    }

    @Test
    void opaque() throws Exception {
        assertThat(Shapes.figure("type=TRIANGLE&height=0.75&ratio=0&angle=0&fill=%236699cc"))
            .contains("fill-opacity=\"0.2\"");
        assertThat(Shapes.figure("type=TRIANGLE&height=0.75&ratio=0&angle=0&fill=%236699cc&opaque=true"))
            .doesNotContain("fill-opacity=\"0.2\"");
    }

    @Test
    void filledAndTurning() throws Exception {
        String svg = Shapes.svg("type=CUBE&angle=0&hiddenEdges=dotted&fill=%236699cc&period=10&grid=true");
        assertThat(svg).contains("<polygon").contains("<animate").contains("dur=\"10.0s\"");
        String still = Shapes.svg("type=CYLINDER&height=2&angle=20&hiddenEdges=hidden&fill=%23cc6644&period=0");
        assertThat(still).contains("<polygon").doesNotContain("<animate").doesNotContain("stroke-dasharray");
    }

    /**
     * The grid can be left out, in the plane and in space.
     */
    @Test
    void grid() throws Exception {
        assertThat(Shapes.figure("type=ELLIPSE&height=0.5&angle=0&firstVertex=true&grid=true")).contains("id=\"grid\"");
        assertThat(Shapes.figure("type=ELLIPSE&height=0.5&angle=0&firstVertex=true")).doesNotContain("id=\"grid\"");
        assertThat(Shapes.svg("type=CUBE&angle=20&period=0&grid=true")).contains("id=\"grid\"");
        assertThat(Shapes.svg("type=CUBE&angle=20&period=0")).doesNotContain("id=\"grid\"");
        // in space a cube, with as many lines in each direction: 9 on each of the 2 sides of 3 planes
        String grid = Shapes.svg("type=CUBE&angle=20&period=0&grid=true");
        String lines = grid.substring(grid.indexOf("id=\"grid\""), grid.indexOf("</g>", grid.indexOf("id=\"grid\"")));
        assertThat(lines.split("<line", -1).length - 1).isEqualTo(6 * (Shapes.GRID + 1));
    }

    /**
     * Around a solid can be drawn the sphere and the upright rectangular cuboid, also when it turns.
     */
    @Test
    void circumscribed() throws Exception {
        String still = Shapes.svg("type=CONE&angle=20&period=0&circumscribedSphere=true&circumscribedCuboid=true");
        assertThat(still).contains("Circumscribed sphere of").contains("Circumscribed cuboid of").doesNotContain("<animate");
        String turning = Shapes.svg("type=CONE&period=10&circumscribedSphere=true&circumscribedCuboid=true");
        assertThat(turning).contains("Circumscribed sphere of").contains("Circumscribed cuboid of");
        // what changes as it turns is written at the bottom, changing with it: the cuboid around it
        String info = Shapes.svg("type=CUBE&period=10&info=true&formulas=true");
        int start = info.indexOf("id=\"turning-info\"");
        String changing = info.substring(start, info.indexOf("</g>", start));
        assertThat(changing).contains("⧉").doesNotContain("◍");
        assertThat(info.substring(info.indexOf("id=\"info\""))).contains("◍").doesNotContain("⧉");
        // a sphere is its own
        assertThat(Shapes.svg("type=SPHERE&period=0&circumscribedSphere=true&circumscribedCuboid=true"))
            .doesNotContain("Circumscribed sphere of").contains("Circumscribed cuboid of");
    }
}

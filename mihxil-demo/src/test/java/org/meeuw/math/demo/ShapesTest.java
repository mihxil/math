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

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class ShapesTest {

    @Test
    void types() {
        assertThat(Shapes.types())
            .contains("\"name\":\"CUBE\"")
            .contains("\"name\":\"TRUNCATED_ICOSAHEDRON\"")
            .contains("\"name\":\"RHOMBIC_DODECAHEDRON\"")
            .contains("\"label\":\"Truncated icosahedron\"")
            .contains("\"name\":\"CONE\"");
        assertThat(Shapes.typeList()).hasSize(16 + 5 + 13 + 13 + 6 + 4);
    }

    @Test
    void everyType() throws Exception {
        for (Shapes.Type type : Shapes.typeList()) {
            if (type.dimensions() == 2) {
                String svg = Shapes.figure(type.name(), "0.6", "", "6", "3", "20", "", "false", "10", "true", "true", "true", "true", "false", "true", "true", "");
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
            String svg = Shapes.svg(type.name(), "1.5", "6", "30", "dashed", "", "", "", "", "", "", "true", "true", "false", "false", "false", "");
            assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<line ", "<polyline ");
            assertThat(svg).as(type.name()).contains("id=\"info\"", "volume: ", "surface area: ");
        }
    }

    /**
     * A snapshot of a turning figure: standing still, at a part of a degree.
     */
    @Test
    void figureSnapshot() throws Exception {
        String svg = Shapes.figure("STAR_POLYGON", "", "", "5", "", "12.34", "", "false", "0", "true", "true", "false", "true", "false", "true", "true", "");
        assertThat(svg).doesNotContain("<animate").contains("<polygon ");
    }

    /**
     * How far a figure is turned is written in degrees, like it is chosen.
     */
    @Test
    void anglesInDegrees() throws Exception {
        assertThat(Shapes.figure("ELLIPSE", "0.5", "", "", "", "30", "", "false", "", "false", "false", "false", "true", "false", "true", "true", "")).contains("30°");
    }

    /**
     * How far the top side of a parallelogram is shifted can be chosen, and by default it is half its base.
     */
    @Test
    void parallelogramOffset() throws Exception {
        String standard = Shapes.figure("PARALLELOGRAM", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", "");
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "0.5", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", "")).isEqualTo(standard);
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "1", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .isNotEqualTo(standard)
            .contains("d = 1");
    }

    /**
     * A kite has two ratios: how long the parts of its axis are, relative to its width.
     */
    @Test
    void kite() throws Exception {
        assertThat(Shapes.figure("KITE", "1.5", "0.3", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .contains("Kite{top: 0.3, bottom: 1.5, width: 1}");
    }

    /**
     * Figures can be filled, like solids, with the color on a group only, so it can be changed without drawing again;
     * their info then is in a darker shade of it.
     */
    @Test
    void filledFigure() throws Exception {
        assertThat(Shapes.figure("ANNULUS", "", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .contains("fill=\"none\"")
            .doesNotContain("#b3cce6");
        assertThat(Shapes.figure("ANNULUS", "", "", "", "", "0", "#b3cce6", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .contains("fill=\"#b3cce6\"", "fill-opacity=\"0.2\"", "fill-rule=\"evenodd\"", "fill=\"#515c68\"");
    }

    /**
     * Dots can show where a figure touches the circle and the rectangle around it: a square touches its circle in its 4
     * corners, and its rectangle, turned by 30°, in a corner on each side.
     */
    @Test
    void touching() throws Exception {
        String with = Shapes.figure("REGULAR_POLYGON", "", "", "4", "", "30", "", "false", "", "true", "true", "false", "false", "true", "false", "false", "");
        assertThat(with.split("<circle ", -1).length - 1).isEqualTo(1 + 4 + 4);
        assertThat(with.split("r=\"1.2\"", -1).length - 1).isEqualTo(8);
        String without = Shapes.figure("REGULAR_POLYGON", "", "", "4", "", "30", "", "false", "", "true", "true", "false", "false", "false", "false", "false", "");
        assertThat(without).doesNotContain("r=\"1.2\"");
    }

    /**
     * A dot can show the first vertex of a polygon, which shows how it is turned, and only a polygon has vertices.
     */
    @Test
    void firstVertex() throws Exception {
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "false", ""))
            .contains("Dot showing the first vertex", "fill=\"#ff0000\"");
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "false", "false", "false", "false", ""))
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
        assertThat(Shapes.figure("TRIANGLE", "0.75", "0", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .contains("Triangle{a: 1.2, b: 0.8, c: 1}"); // 1.25 and 0.75, with the uncertainty of a square root
        // above the middle, it is isosceles
        assertThat(Shapes.figure("TRIANGLE", "0.75", "0.5", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""))
            .containsPattern("Triangle\\{a: ([^,]+), b: \\1, c: 1}");
    }

    /**
     * Turning a round figure shows nothing, so it isn't, and it is its own circumscribed circle.
     */
    @Test
    void round() throws Exception {
        String annulus = Shapes.figure("ANNULUS", "", "", "", "", "30", "", "false", "10", "true", "false", "false", "true", "false", "true", "true", "");
        assertThat(annulus)
            .doesNotContain("animateTransform", "Circumscribed circle", "30°")
            .isEqualTo(Shapes.figure("ANNULUS", "", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", ""));
        assertThat(Shapes.typeList().stream().filter(Shapes.Type::round).map(Shapes.Type::name)).containsExactlyInAnyOrder("CIRCLE", "ANNULUS");
    }

    /**
     * The random points of a convex hull are the same for the same seed, and others for another.
     */
    @Test
    void convexPolygonSeed() throws Exception {
        String one = Shapes.figure("CONVEX_POLYGON", "", "", "8", "1", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "true", "");
        assertThat(Shapes.figure("CONVEX_POLYGON", "", "", "8", "1", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "true", "")).isEqualTo(one);
        assertThat(Shapes.figure("CONVEX_POLYGON", "", "", "8", "2", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "true", "")).isNotEqualTo(one);
    }

    /**
     * What it is, and how large at size 1, is only written if asked.
     */
    @Test
    void info() throws Exception {
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "false", "true", "false", "false", "false", "")).doesNotContain("id=\"info\"");
        assertThat(Shapes.figure("CIRCLE", "", "", "", "", "0", "", "false", "", "true", "true", "true", "true", "false", "false", "true", "")).doesNotContain("id=\"info\"");
        // about the cube of size 1, not about how large it is drawn, with the formulas
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "true", "true", "false", "false", "false", ""))
            .contains(">a = 1<", ">volume: a³ = 1<", ">surface area: 6 a² = 6<", "# faces: 6");
        assertThat(Shapes.figure("RECTANGLE", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "true", "true", "")).contains(">w = 1, h = 0.5<", ">area: w h = 0.5<");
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

        String standard = Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "", "false", "true", "false", "false", "false", "");
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "1, 2, 0", "600", "-1;-1;1", "", "false", "true", "false", "false", "false", "")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "0, 1, 0", "", "", "", "false", "true", "false", "false", "false", "")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "300", "", "", "false", "true", "false", "false", "false", "")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "1, 0, 1", "", "false", "true", "false", "false", "false", "")).isNotEqualTo(standard);
        // a white light is no color
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffffff", "false", "true", "false", "false", "false", "")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffcc88", "false", "true", "false", "false", "false", "")).isNotEqualTo(standard);

        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "1, 2", "", "", "", "false", "true", "false", "false", "false", ""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("three numbers");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "-600", "", "", "false", "true", "false", "false", "false", ""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("in front");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "orange", "false", "true", "false", "false", "false", ""))
            .hasMessageContaining("#ffcc88");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "0, 0, 0", "", "false", "true", "false", "false", "false", ""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no direction");
    }

    @Test
    void fills() {
        double radius = Shapes.fittingRadius(600);
        // the drawing is 160 high, of which 96% is filled, by a circle of radius 76.8: seen from the eye at distance D,
        // a sphere with radius r looks like a circle with radius r D / √(D² - r²)
        assertThat(radius * 600 / Math.sqrt(600 * 600 - radius * radius)).isCloseTo(76.8, within(1e-6));
        assertThat(Shapes.reach(Shapes.solid("CUBE", RealNumber.of(2), RealNumber.of(2), 4).circumscribedSphere(), FieldVector3.origin(RealField.INSTANCE)))
            .isCloseTo(Math.sqrt(3), within(1e-9));
        // a high pyramid's sphere is lower than its middle
        assertThat(Shapes.reach(Shapes.solid("PYRAMID", RealNumber.of(2), RealNumber.of(4), 4).circumscribedSphere(), FieldVector3.origin(RealField.INSTANCE)))
            .isCloseTo(0.25 + 2.25, within(1e-9));
    }

    /**
     * Turning around its center of gravity, a triangle is moved so that that is in the middle of the drawing, where it
     * turns around. Around the origin, or standing still, it is not moved.
     */
    @Test
    void turningPointInTheMiddle() throws Exception {
        String centroid = Shapes.figure("TRIANGLE", "0.75", "0", "", "", "0", "", "false", "10", "false", "false", "false", "false", "false", "false", "false", "centroid");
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

        assertThat(Shapes.figure("TRIANGLE", "0.75", "0", "", "", "0", "", "false", "10", "false", "false", "false", "false", "false", "false", "false", "origin"))
            .doesNotContain("translate(15.36");
        assertThat(Shapes.figure("REGULAR_POLYGON", "", "", "5", "", "0", "", "false", "10", "false", "false", "false", "false", "false", "false", "false", "centroid"))
            .contains("data-centroid-at-origin=\"true\"");
        assertThat(Shapes.svg("CONE", "1", "", "0", "dashed", "", "10", "", "", "", "", "false", "false", "false", "false", "false", "centroid"))
            .contains("data-centroid-at-origin=\"false\"");
        assertThat(Shapes.svg("CUBE", "1", "", "0", "dashed", "", "10", "", "", "", "", "false", "false", "false", "false", "false", "centroid"))
            .contains("data-centroid-at-origin=\"true\"");
    }

    @Test
    void opaque() throws Exception {
        assertThat(Shapes.figure("TRIANGLE", "0.75", "0", "", "", "0", "#6699cc", "false", "", "false", "false", "false", "false", "false", "false", "false", ""))
            .contains("fill-opacity=\"0.2\"");
        assertThat(Shapes.figure("TRIANGLE", "0.75", "0", "", "", "0", "#6699cc", "true", "", "false", "false", "false", "false", "false", "false", "false", ""))
            .doesNotContain("fill-opacity=\"0.2\"");
    }

    @Test
    void filledAndTurning() throws Exception {
        String svg = Shapes.svg("CUBE", "", "", "0", "dotted", "#6699cc", "10", "", "", "", "", "false", "true", "false", "false", "false", "");
        assertThat(svg).contains("<polygon").contains("<animate").contains("dur=\"10.0s\"");
        String still = Shapes.svg("CYLINDER", "2", "", "20", "hidden", "#cc6644", "0", "", "", "", "", "false", "false", "false", "false", "false", "");
        assertThat(still).contains("<polygon").doesNotContain("<animate").doesNotContain("stroke-dasharray");
    }

    /**
     * The grid can be left out, in the plane and in space.
     */
    @Test
    void grid() throws Exception {
        assertThat(Shapes.figure("ELLIPSE", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "true", "")).contains("id=\"grid\"");
        assertThat(Shapes.figure("ELLIPSE", "0.5", "", "", "", "0", "", "false", "", "false", "false", "false", "true", "false", "false", "false", "")).doesNotContain("id=\"grid\"");
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "false", "true", "false", "false", "false", "")).contains("id=\"grid\"");
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "false", "false", "false", "false", "false", "")).doesNotContain("id=\"grid\"");
        // in space a cube, with as many lines in each direction: 9 on each of the 2 sides of 3 planes
        String grid = Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "false", "true", "false", "false", "false", "");
        String lines = grid.substring(grid.indexOf("id=\"grid\""), grid.indexOf("</g>", grid.indexOf("id=\"grid\"")));
        assertThat(lines.split("<line", -1).length - 1).isEqualTo(6 * (Shapes.GRID + 1));
    }

    /**
     * Around a solid can be drawn the sphere and the upright rectangular cuboid, also when it turns.
     */
    @Test
    void circumscribed() throws Exception {
        String still = Shapes.svg("CONE", "", "", "20", "dashed", "", "0", "", "", "", "", "false", "false", "true", "true", "false", "");
        assertThat(still).contains("Circumscribed sphere of").contains("Circumscribed cuboid of").doesNotContain("<animate");
        String turning = Shapes.svg("CONE", "", "", "", "dashed", "", "10", "", "", "", "", "false", "false", "true", "true", "false", "");
        assertThat(turning).contains("Circumscribed sphere of").contains("Circumscribed cuboid of");
        // what changes as it turns is written at the bottom, changing with it: the cuboid around it
        String info = Shapes.svg("CUBE", "", "", "", "dashed", "", "10", "", "", "", "", "true", "false", "false", "false", "false", "");
        int start = info.indexOf("id=\"turning-info\"");
        String changing = info.substring(start, info.indexOf("</g>", start));
        assertThat(changing).contains("⧉").doesNotContain("◍");
        assertThat(info.substring(info.indexOf("id=\"info\""))).contains("◍").doesNotContain("⧉");
        // a sphere is its own
        assertThat(Shapes.svg("SPHERE", "", "", "", "dashed", "", "0", "", "", "", "", "false", "false", "true", "true", "false", ""))
            .doesNotContain("Circumscribed sphere of").contains("Circumscribed cuboid of");
    }
}

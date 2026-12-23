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
                String svg = Shapes.figure(type.name(), "0.6", "", "6", "3", "20", "10", "true", "true", "true", "true");
                assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<circle ", "<ellipse ", "<polygon ", "<path ")
                    .contains("<animateTransform");
                assertThat(svg).as(type.name()).contains("id=\"info\"", "area: ", "perimeter: ");
                continue;
            }
            String svg = Shapes.svg(type.name(), "1.5", "6", "30", "dashed", "", "", "", "", "", "", "true");
            assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<line ", "<polyline ");
            assertThat(svg).as(type.name()).contains("id=\"info\"", "volume: ", "surface area: ");
        }
    }

    /**
     * A snapshot of a turning figure: standing still, at a part of a degree.
     */
    @Test
    void figureSnapshot() throws Exception {
        String svg = Shapes.figure("STAR_POLYGON", "", "", "5", "", "12.34", "0", "true", "true", "false", "true");
        assertThat(svg).doesNotContain("<animate").contains("<polygon ");
    }

    /**
     * How far a figure is turned is written in degrees, like it is chosen.
     */
    @Test
    void anglesInDegrees() throws Exception {
        assertThat(Shapes.figure("ELLIPSE", "0.5", "", "", "", "30", "", "false", "false", "false", "true")).contains("30°");
    }

    /**
     * How far the top side of a parallelogram is shifted can be chosen, and by default it is half its base.
     */
    @Test
    void parallelogramOffset() throws Exception {
        String standard = Shapes.figure("PARALLELOGRAM", "0.5", "", "", "", "0", "", "false", "false", "false", "true");
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "0.5", "", "", "0", "", "false", "false", "false", "true")).isEqualTo(standard);
        assertThat(Shapes.figure("PARALLELOGRAM", "0.5", "1", "", "", "0", "", "false", "false", "false", "true"))
            .isNotEqualTo(standard)
            .contains("d = 1");
    }

    /**
     * The random points of a convex hull are the same for the same seed, and others for another.
     */
    @Test
    void convexPolygonSeed() throws Exception {
        String one = Shapes.figure("CONVEX_POLYGON", "", "", "8", "1", "0", "", "false", "false", "false", "false");
        assertThat(Shapes.figure("CONVEX_POLYGON", "", "", "8", "1", "0", "", "false", "false", "false", "false")).isEqualTo(one);
        assertThat(Shapes.figure("CONVEX_POLYGON", "", "", "8", "2", "0", "", "false", "false", "false", "false")).isNotEqualTo(one);
    }

    /**
     * What it is, and how large at size 1, is only written if asked.
     */
    @Test
    void info() throws Exception {
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "false")).doesNotContain("id=\"info\"");
        assertThat(Shapes.figure("CIRCLE", "", "", "", "", "0", "", "true", "true", "true", "false")).doesNotContain("id=\"info\"");
        // about the cube of size 1, not about how large it is drawn, with the formulas
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "", "true"))
            .contains(">a = 1<", ">volume: a³ = 1<", ">surface area: 6 a² = 6<", "# faces: 6");
        assertThat(Shapes.figure("RECTANGLE", "0.5", "", "", "", "0", "", "false", "false", "false", "true")).contains(">w = 1, h = 0.5<", ">area: w h = 0.5<");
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

        String standard = Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "", "false");
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "1, 2, 0", "600", "-1;-1;1", "", "false")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "0, 1, 0", "", "", "", "false")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "300", "", "", "false")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "1, 0, 1", "", "false")).isNotEqualTo(standard);
        // a white light is no color
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffffff", "false")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffcc88", "false")).isNotEqualTo(standard);

        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "1, 2", "", "", "", "false"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("three numbers");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "-600", "", "", "false"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("in front");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "orange", "false"))
            .hasMessageContaining("#ffcc88");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "0, 0, 0", "", "false"))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("no direction");
    }

    @Test
    void fills() {
        double radius = Shapes.fittingRadius(600);
        // the drawing is 160 high, of which 96% is filled, by a circle of radius 76.8: seen from the eye at distance D,
        // a sphere with radius r looks like a circle with radius r D / √(D² - r²)
        assertThat(radius * 600 / Math.sqrt(600 * 600 - radius * radius)).isCloseTo(76.8, within(1e-6));
        assertThat(Shapes.reach(Shapes.solid("CUBE", RealNumber.of(2), RealNumber.of(2), 4).circumscribedSphere()))
            .isCloseTo(Math.sqrt(3), within(1e-9));
        // a high pyramid's sphere is lower than its middle
        assertThat(Shapes.reach(Shapes.solid("PYRAMID", RealNumber.of(2), RealNumber.of(4), 4).circumscribedSphere()))
            .isCloseTo(0.25 + 2.25, within(1e-9));
    }

    @Test
    void filledAndTurning() throws Exception {
        String svg = Shapes.svg("CUBE", "", "", "0", "dotted", "#6699cc", "10", "", "", "", "", "false");
        assertThat(svg).contains("<polygon").contains("<animate").contains("dur=\"10.0s\"");
        String still = Shapes.svg("CYLINDER", "2", "", "20", "hidden", "#cc6644", "0", "", "", "", "", "false");
        assertThat(still).contains("<polygon").doesNotContain("<animate").doesNotContain("stroke-dasharray");
    }
}

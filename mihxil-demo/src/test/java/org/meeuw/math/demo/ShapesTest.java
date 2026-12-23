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
        assertThat(Shapes.typeList()).hasSize(4 + 5 + 13 + 13 + 6 + 4);
    }

    @Test
    void everyType() throws Exception {
        for (Shapes.Type type : Shapes.typeList()) {
            if (type.dimensions() == 2) {
                String svg = Shapes.figure(type.name(), "0.6", "6", "20", "true", "true", "true");
                assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<circle ", "<ellipse ", "<polygon ");
                continue;
            }
            String svg = Shapes.svg(type.name(), "1.5", "6", "30", "dashed", "", "", "", "", "", "");
            assertThat(svg).as(type.name()).startsWith("<!-- Created with mihxil-shapes").contains("<title>").containsAnyOf("<line ", "<polyline ");
        }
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

        String standard = Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "");
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "1, 2, 0", "600", "-1;-1;1", "")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "0, 1, 0", "", "", "")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "300", "", "")).isNotEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "1, 0, 1", "")).isNotEqualTo(standard);
        // a white light is no color
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffffff")).isEqualTo(standard);
        assertThat(Shapes.svg("CUBE", "", "", "20", "dashed", "#6699cc", "0", "", "", "", "#ffcc88")).isNotEqualTo(standard);

        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "1, 2", "", "", ""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("three numbers");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "-600", "", ""))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("in front");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "", "orange"))
            .hasMessageContaining("#ffcc88");
        assertThatThrownBy(() -> Shapes.svg("CUBE", "", "", "20", "dashed", "", "0", "", "", "0, 0, 0", ""))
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
        String svg = Shapes.svg("CUBE", "", "", "0", "dotted", "#6699cc", "10", "", "", "", "");
        assertThat(svg).contains("<polygon").contains("<animate").contains("dur=\"10.0s\"");
        String still = Shapes.svg("CYLINDER", "2", "", "20", "hidden", "#cc6644", "0", "", "", "", "");
        assertThat(still).contains("<polygon").doesNotContain("<animate").doesNotContain("stroke-dasharray");
    }
}

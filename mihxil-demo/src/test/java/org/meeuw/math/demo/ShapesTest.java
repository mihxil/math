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

import static org.assertj.core.api.Assertions.assertThat;

class ShapesTest {

    @Test
    void types() {
        assertThat(Shapes.types())
            .contains("\"name\":\"CUBE\"")
            .contains("\"name\":\"TRUNCATED_ICOSAHEDRON\"")
            .contains("\"label\":\"Truncated icosahedron\"")
            .contains("\"name\":\"CONE\"");
        assertThat(Shapes.typeList()).hasSize(4 + 5 + 13 + 3 + 3);
    }

    @Test
    void everyType() throws Exception {
        for (Shapes.Type type : Shapes.typeList()) {
            if (type.dimensions() == 2) {
                String svg = Shapes.figure(type.name(), "40", "25", "6", "20", "true", "true", "true");
                assertThat(svg).as(type.name()).startsWith("<svg").containsAnyOf("<circle ", "<ellipse ", "<polygon ");
                continue;
            }
            String svg = Shapes.svg(type.name(), "40", "60", "6", "30", "dashed", "", "");
            assertThat(svg).as(type.name()).startsWith("<svg").containsAnyOf("<line ", "<polyline ");
        }
    }

    @Test
    void filledAndTurning() throws Exception {
        String svg = Shapes.svg("CUBE", "60", "", "", "0", "dotted", "#6699cc", "10");
        assertThat(svg).contains("<polygon").contains("<animate").contains("dur=\"10.0s\"");
        String still = Shapes.svg("CYLINDER", "30", "70", "", "20", "hidden", "#cc6644", "0");
        assertThat(still).contains("<polygon").doesNotContain("<animate").doesNotContain("stroke-dasharray");
    }
}

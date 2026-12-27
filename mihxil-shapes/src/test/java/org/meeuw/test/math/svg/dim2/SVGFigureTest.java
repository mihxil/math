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
package org.meeuw.test.math.svg.dim2;

import java.io.StringWriter;
import java.util.function.Consumer;

import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim2.Circle;
import org.meeuw.math.shapes.dim2.Rectangle;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim2.SVGFigureBuilder;
import org.meeuw.math.svg.dim2.SVGFiguresDocument;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.svg.SVGDocument.default2DDocument;

class SVGFigureTest {

    /**
     * A figure is not filled, unless a color is given; then entirely, unless an opacity is given too.
     */
    @Test
    void fill() throws Exception {
        assertThat(draw(b -> { })).contains("fill=\"none\"").doesNotContain("fill-opacity");
        assertThat(draw(b -> b.fill("#123456"))).contains("fill=\"#123456\"").doesNotContain("fill-opacity");
        assertThat(draw(b -> b.fill("#123456").fillOpacity(0.5))).contains("fill=\"#123456\"", "fill-opacity=\"0.5\"");
    }

    @Test
    void fillOpacityFromZeroToOne() {
        assertThatThrownBy(() -> draw(b -> b.fill("#123456").fillOpacity(1.5)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private static String draw(Consumer<SVGFigureBuilder<RationalNumber, BigDecimalElement, ?>> builder) throws Exception {
        SVGFiguresDocument<RationalNumber, BigDecimalElement> document = default2DDocument()
            .withSize(Rectangle.of(100, 100))
            .addFigure(new Circle<>(RationalNumber.of(10)), builder);
        StringWriter writer = new StringWriter();
        SVG.marshal(document.buildDocument(), new StreamResult(writer));
        return writer.toString();
    }
}

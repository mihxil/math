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

import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim2.Circle;
import org.meeuw.math.shapes.dim2.Rectangle;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.SVGInfo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.svg.SVGDocument.default2DDocument;

class SVGInfoTest {

    @Test
    void colorFor() {
        assertThat(SVGInfo.colorFor("#b3cce6")).isEqualTo("#515c68");
        assertThat(SVGInfo.colorFor("#fff")).isEqualTo("#737373");
        assertThat(SVGInfo.colorFor("blue")).isEqualTo(SVGInfo.DEFAULT_COLOR);
        assertThat(SVGInfo.colorFor(null)).isEqualTo(SVGInfo.DEFAULT_COLOR);
    }

    @Test
    void color() throws Exception {
        var document = default2DDocument()
            .withSize(Rectangle.of(100, 100))
            .addInfo(b -> b.color("#123456"))
            .addCircle(new Circle<>(RationalNumber.of(10)));
        StringWriter writer = new StringWriter();
        SVG.marshal(document.buildDocument(), new StreamResult(writer));
        assertThat(writer.toString()).contains("fill=\"#123456\"", "color: #123456;").doesNotContain("blue\"");
    }
}

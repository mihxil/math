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
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.SVGDocument;
import org.meeuw.math.svg.SVGMetadata;
import org.w3c.dom.Document;

import static org.assertj.core.api.Assertions.assertThat;

class SVGMetadataTest {

    static final String DC = "http://purl.org/dc/elements/1.1/";

    @Test
    void generatorOnly() throws Exception {
        String svg = marshal(SVGDocument.default3DDocument()
            .withSize(RectangularCuboid.of(100, 100, 100))
            .buildDocument());
        assertThat(svg)
            .contains("<!-- Created with mihxil-shapes (")
            .contains(SVGMetadata.URL)
            .contains(SVGMetadata.DEMO)
            .doesNotContain("<metadata")
            .doesNotContain("<title");
        assertThat(SVGMetadata.generator()).isEqualTo("mihxil-shapes (https://github.com/mihxil/math)");
    }

    @Test
    void everything() throws Exception {
        // tag::metadata[]
        var document = SVGDocument.default3DDocument()
            .withSize(RectangularCuboid.of(100, 100, 100))
            .withMetadata(SVGMetadata.EMPTY
                .withTitle("A cube")
                .withAuthor("Someone")
                .withLicense("https://creativecommons.org/licenses/by-sa/4.0/")
                .withSource("https://example.org/cube?a=1&b=2"));
        // end::metadata[]
        document.addPolyhedron(LocatedSolid.atOrigin(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(20))), p -> {});
        Document dom = document.buildDocument();
        assertThat(dom.getDocumentElement().getElementsByTagNameNS(SVG.SVG_NAMESPACE, "title").item(0).getTextContent()).isEqualTo("A cube");
        assertThat(dom.getElementsByTagNameNS(DC, "title").item(0).getTextContent()).isEqualTo("A cube");
        assertThat(dom.getElementsByTagNameNS(DC, "title").item(1).getTextContent()).isEqualTo("Someone");
        assertThat(dom.getElementsByTagNameNS(DC, "source").item(0).getTextContent()).isEqualTo("https://example.org/cube?a=1&b=2");
        String svg = marshal(dom);
        assertThat(svg)
            .contains("<rdf:RDF xmlns:cc=\"http://creativecommons.org/ns#\" xmlns:dc=\"" + DC + "\"")
            .contains("<cc:license rdf:resource=\"https://creativecommons.org/licenses/by-sa/4.0/\"/>")
            .contains("https://example.org/cube?a=1&amp;b=2");
        // before what is drawn
        assertThat(svg.indexOf("</metadata>")).isLessThan(svg.indexOf("<g"));
    }

    @Test
    void figures() throws Exception {
        var document = SVGDocument.default2DDocument()
            .withSize(Rectangle.of(100, 100))
            .withMetadata(SVGMetadata.EMPTY.withSource("https://example.org"));
        document.addCircle(new Circle<>(RationalNumber.of(10)));
        String svg = marshal(document.buildDocument());
        assertThat(svg).contains("<!-- Created with").contains("<dc:source>https://example.org</dc:source>");
    }

    static String marshal(Document document) throws Exception {
        StringWriter writer = new StringWriter();
        SVG.marshal(document, new StreamResult(writer));
        return writer.toString();
    }
}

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

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.RectangularCuboid;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim3.SVGCuboidGrid;
import org.meeuw.math.svg.dim3.SVGSolidsDocument;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.assertj.core.api.Assertions.assertThat;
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

        // the grid is not drawn yet, but it is a group
        assertThat(parent.getChildNodes().getLength()).isEqualTo(1);
        assertThat(((Element) parent.getFirstChild()).getTagName()).isEqualTo("g");
    }
}

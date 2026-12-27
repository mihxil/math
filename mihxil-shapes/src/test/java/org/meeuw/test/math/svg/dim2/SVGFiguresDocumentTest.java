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

import javax.xml.transform.TransformerException;
import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.svg.SVG;
import org.meeuw.math.svg.dim2.SVGCircle;
import org.meeuw.math.svg.dim2.SVGFigureBuilder;
import org.meeuw.math.svg.dim2.SVGFiguresDocument;
import org.meeuw.math.svg.dim2.SVGPolygon;
import org.meeuw.math.svg.dim2.SVGRegularPolygon;
import org.w3c.dom.Document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.svg.SVGDocument.default2DDocument;

class SVGFiguresDocumentTest {

    private static final Consumer<SVGFigureBuilder<RationalNumber, BigDecimalElement, ?>> SETTINGS = b -> b
        .angle(Angle.degrees(30))
        .circumscribedCircle(true)
        .circumscribedRectangle(true)
        .fill("#336699")
        .fillOpacity(0.5)
        .touchingPoints(true);

    private static final RegularPolygon<RationalNumber, BigDecimalElement> PENTAGON =
        RegularPolygon.withCircumScribedRadiusFloor(5, RationalNumber.of(30));

    private static final Rectangle<RationalNumber, BigDecimalElement> RECTANGLE = Rectangle.of(30, 20);

    private static SVGFiguresDocument<RationalNumber, BigDecimalElement> document() {
        return default2DDocument()
            .withSize(Rectangle.of(200, 200));
    }

    private static String xml(Document document) throws TransformerException {
        StringWriter writer = new StringWriter();
        SVG.marshal(document, new StreamResult(writer));
        return writer.toString();
    }

    /**
     * Any figure is drawn as the drawing registered for its kind, with the settings all figures have.
     */
    @Test
    void addFigure() throws TransformerException {
        assertThat(xml(document().addFigure(new Circle<>(RationalNumber.of(20)), SETTINGS).buildDocument()))
            .contains("<circle", "fill=\"#336699\"", "fill-opacity=\"0.5\"");
        assertThat(xml(document().addFigure(new Ellipse<>(RationalNumber.of(30), RationalNumber.of(20)), SETTINGS).buildDocument()))
            .contains("<ellipse", "fill=\"#336699\"");
        assertThat(xml(document().addFigure(PENTAGON, SETTINGS).buildDocument()))
            .contains("<polygon", "fill=\"#336699\"");
        assertThat(xml(document().addFigure(RECTANGLE, SETTINGS).buildDocument()))
            .contains("<polygon", "fill=\"#336699\"");
        assertThat(xml(document().addFigure(new Stadium<>(RationalNumber.of(10), RationalNumber.of(30)), SETTINGS).buildDocument()))
            .contains("<path", "fill=\"#336699\"");
    }

    /**
     * What only one kind of figure has is set with its own settings, or by checking the kind of the builder; for other
     * kinds they are ignored.
     */
    @Test
    void settingsOfOneKind() throws TransformerException {
        String pentagon = xml(document().addFigure(PENTAGON).buildDocument());
        String withInscribedCircle = xml(document().addFigure(PENTAGON, SVGRegularPolygon.regularPolygonSettings(b -> b
            .inscribedCircle(true)
            .firstVertex(false))).buildDocument());
        assertThat(withInscribedCircle).isNotEqualTo(pentagon);
        assertThat(xml(document().addFigure(PENTAGON, b -> {
                if (b instanceof SVGRegularPolygon.RegularPolygonBuilder<?, ?> polygon) {
                    polygon.inscribedCircle(true)
                        .firstVertex(false);
                }
            }).buildDocument()))
            .isEqualTo(withInscribedCircle);
        // the settings of polygons are not those of regular polygons
        assertThat(xml(document().addFigure(PENTAGON, SVGPolygon.settings(b -> b.firstVertex(false))).buildDocument()))
            .isEqualTo(pentagon);

        String rectangle = xml(document().addFigure(RECTANGLE).buildDocument());
        assertThat(xml(document().addFigure(RECTANGLE, SVGPolygon.settings(b -> b.firstVertex(false))).buildDocument()))
            .isNotEqualTo(rectangle)
            .contains("<polygon");
    }

    /**
     * A circle of another class.
     */
    static class Ring<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> extends Circle<E, C> {
        Ring(E radius) {
            super(radius);
        }
    }

    static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> redRing(
        Figure<E, C> figure) {
        return SVGCircle.<E, C>builder()
            .circle((Circle<E, C>) figure)
            .fill("#ff0000");
    }

    @Test
    void registeredDrawing() throws TransformerException {
        Ring<RationalNumber, BigDecimalElement> ring = new Ring<>(RationalNumber.of(20));

        // drawn as the circle it extends
        assertThat(xml(document().addFigure(ring).buildDocument()))
            .isEqualTo(xml(document().addFigure(new Circle<>(RationalNumber.of(20))).buildDocument()));

        SVGFiguresDocument.register(Ring.class, SVGFiguresDocumentTest::redRing);
        assertThat(xml(document().addFigure(ring).buildDocument()))
            .isEqualTo(xml(document().addFigure(new Circle<>(RationalNumber.of(20)), b -> b.fill("#ff0000")).buildDocument()));

        assertThatThrownBy(() -> SVGFiguresDocument.register(String.class, SVGFiguresDocumentTest::redRing))
            .isInstanceOf(IllegalArgumentException.class);
    }
}

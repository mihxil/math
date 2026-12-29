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
package org.meeuw.test.math.arithmetic.ast;

import java.io.StringReader;
import java.util.Map;
import java.util.Optional;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.Expression;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.math.arithmetic.ast.Variable;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Formulas, as {@link org.meeuw.math.Formula} has them, parsed with their names, and written as is usual.
 */
class ExpressionFormatterTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "pi * r^2 * h                                                   | π r² h",
        "2 * pi * r * (r + h)                                           | 2 π r (r + h)",
        "sqrt(3) * a^2                                                  | √3 a²",
        "(15 + 7 * sqrt(5)) * a^3 / 4                                   | (15 + 7 √5) a³ / 4",
        "a^3 / (6 * sqrt(2))                                            | a³ / (6 √2)",
        "3 * sqrt(25 + 10 * sqrt(5)) * a^2                              | 3 √(25 + 10 √5) a²",
        "pi * (r1^2 + r1 * r2 + r2^2) * h / 3                           | π (r₁² + r₁ r₂ + r₂²) h / 3",
        "pi * (r1^2 + r2^2 + (r1 + r2) * sqrt((r1 - r2)^2 + h^2))       | π (r₁² + r₂² + (r₁ + r₂) √((r₁ - r₂)² + h²))",
        "a / b * c                                                      | (a / b) c",
        "a - (b - c)                                                    | a - (b - c)",
        "a - b * c                                                      | a - b c",
        "a + (b + c)                                                    | a + b + c",
        "2 * 3                                                          | 2 · 3",
        "-(r - h)                                                       | -(r - h)",
        "(a * b)^2                                                      | (a b)²",
        "sqrt(a)^2                                                      | (√a)²",
        "a^n                                                            | a^n",
        "phi * alpha2                                                   | φ α₂",
        "n * a^2 * cot(pi / n) / 4                                      | n a² cot(π / n) / 4",
        "tan(x)^2                                                       | tan(x)²",
        "sqrt(Δa^2 + Δb^2)                                              | √(Δa² + Δb²)",
        "abs(c) * sqrt(δa^2 + δb^2)                                     | '|c| √(δa² + δb²)'",
        "Δa1 / abs(a1)                                                  | 'Δa₁ / |a₁|'",
    })
    void unicode(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(AST.formula(formula, RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "pi * r^2 * h                                                   | \\pi r^{2} h",
        "(15 + 7 * sqrt(5)) * a^3 / 4                                   | \\frac{\\left(15 + 7 \\sqrt{5}\\right) a^{3}}{4}",
        "pi * (r1^2 + r1 * r2 + r2^2) * h / 3                           | \\frac{\\pi \\left(r_{1}^{2} + r_{1} r_{2} + r_{2}^{2}\\right) h}{3}",
        "2 * 3                                                          | 2 \\cdot 3",
        "n * a^2 * cot(pi / n) / 4                                      | \\frac{n a^{2} \\cot\\left(\\frac{\\pi}{n}\\right)}{4}",
        "abs(c) * sqrt(δa^2 + Δb^2)                                     | '\\left|c\\right| \\sqrt{\\delta a^{2} + \\Delta b^{2}}'",
        "Δa1 / abs(a1)                                                  | '\\frac{\\Delta a_{1}}{\\left|a_{1}\\right|}'",
        "(a / b)^2 * c                                                  | \\left(\\frac{a}{b}\\right)^{2} c",
    })
    void latex(String formula, String expected) {
        assertThat(ExpressionFormatter.latex(AST.formula(formula, RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "a / b              | <mfrac><mrow><mi>a</mi></mrow><mrow><mi>b</mi></mrow></mfrac>",
        "r1^2               | <msup><mrow><msub><mi>r</mi><mn>1</mn></msub></mrow><mrow><mn>2</mn></mrow></msup>",
        "sqrt(5)            | <msqrt><mn>5</mn></msqrt>",
        "2 * pi             | <mrow><mn>2</mn><mo>\u2062</mo><mi>π</mi></mrow>",
        "2 * 3              | <mrow><mn>2</mn><mo>·</mo><mn>3</mn></mrow>",
        "a - (b - c)        | <mrow><mi>a</mi><mo>−</mo><mrow><mo>(</mo><mrow><mi>b</mi><mo>−</mo><mi>c</mi></mrow><mo>)</mo></mrow></mrow>",
        "cot(x)             | <mrow><mi>cot</mi><mo>\u2061</mo><mrow><mo>(</mo><mi>x</mi><mo>)</mo></mrow></mrow>",
        "abs(Δa)            | '<mrow><mo>|</mo><mrow><mi>Δ</mi><mi>a</mi></mrow><mo>|</mo></mrow>'",
    })
    void mathml(String formula, String expected) {
        assertThat(ExpressionFormatter.mathml(AST.formula(formula, RealField.INSTANCE)))
            .isEqualTo("<math xmlns=\"http://www.w3.org/1998/Math/MathML\">" + expected.translateEscapes() + "</math>");
    }

    /**
     * Whatever the formula, its MathML is well-formed XML.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "pi * r^2 * h",
        "(15 + 7 * sqrt(5)) * a^3 / 4",
        "pi * (r1^2 + r2^2 + (r1 + r2) * sqrt((r1 - r2)^2 + h^2))",
        "pi * (a + b) * (1 + 3 * (a - b)^2 / (a + b)^2 / (10 + sqrt(4 - 3 * (a - b)^2 / (a + b)^2)))",
        "-(r - h)",
        "-2 * a",
        "n * a^2 * cot(pi / n) / 4",
        "sqrt(x^2 + y^2)",
        "abs(c) * sqrt((b * Δa / a)^2 + (ln(a) * Δb)^2)",
    })
    void mathmlIsWellFormed(String formula) throws Exception {
        String mathml = ExpressionFormatter.mathml(AST.formula(formula, RealField.INSTANCE));
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Element math = factory.newDocumentBuilder().parse(new InputSource(new StringReader(mathml))).getDocumentElement();
        assertThat(math.getNamespaceURI()).isEqualTo(ExpressionFormatter.MATHML_NAMESPACE);
        assertThat(math.getLocalName()).isEqualTo("math");
    }

    @Test
    void evaluate() {
        Map<String, RealNumber> values = Map.of("r", RealNumber.of(2), "h", RealNumber.of(3));
        Expression<RealNumber> volume = AST.formula("pi * r^2 * h", RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)));
        assertThat(volume.eval().doubleValue()).isCloseTo(12 * Math.PI, within(1e-9));
        // the names are kept, the constant too
        assertThat(volume.toString()).contains("pi", "r", "h");

        assertThatThrownBy(() -> AST.formula("pi * x", RealField.INSTANCE, name -> Optional.ofNullable(values.get(name))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("x");
        assertThatThrownBy(() -> AST.formula("pi * (r", RealField.INSTANCE)).isInstanceOf(IllegalArgumentException.class);
        // only to write it, the names have no values
        assertThatThrownBy(() -> AST.formula("r", RealField.INSTANCE).eval()).isInstanceOf(IllegalStateException.class);
        assertThat(AST.formula("r", RealField.INSTANCE)).isInstanceOf(Variable.class);
    }

    @Test
    void evaluateFunctionsAndGreekNames() {
        Map<String, RealNumber> values = Map.of("a", RealNumber.of(-4), "Δa", RealNumber.of(3), "δa", RealNumber.of(2));
        Expression<RealNumber> formula = AST.formula("abs(a) * sqrt(Δa^2 + δa^2) / Δa", RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)));
        assertThat(formula.eval().doubleValue()).isCloseTo(4 * Math.sqrt(13) / 3, within(1e-9));
    }
}

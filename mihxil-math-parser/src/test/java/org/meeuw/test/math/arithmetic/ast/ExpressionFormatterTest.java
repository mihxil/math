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
import java.lang.reflect.Method;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;

import javax.tools.ToolProvider;
import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Formulas, as {@link org.meeuw.math.Formula} has them, parsed with their names, and written as is usual.
 */
class ExpressionFormatterTest {

    /**
     * What {@link ExpressionFormatter#formula} writes is parsed back to the same expression, also when it is simplified
     * or differentiated, which makes expressions that are not parsed.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "2 * x^2 + 3 * x - 5",
        "-x^2",
        "(-x)^2",
        "-(x + 1)",
        "x - (y - z)",
        "x / (y * z)",
        "(x / y) / z",
        "x^(y^z)",
        "(x^y)^z",
        "2^-1",
        "sin(x)^2 + cos(-x)",
        "sqrt(x + 1) * ln(x) / exp(x)",
        "abs(x - 1)",
        "pi * r^2",
        "x * -3",
        "x - -3",
        "RootSum[α^3 + α + 1, ln(x - α) / (3 * α^2 + 1)]",
        "2 * RootSum[β^2 - 2, -β * ln(x - β)] + x",
        "RootSum[α^2 - 2, RootSum[α^2 - 3, ln(x - α)]]",
        "Root[α^5 - α - 1, 1] + x",
        "Root[β^5 - β - Root[α^5 - α - 1, 1] - 1, 2]",
        "lambertw(x) + lambertwm1(-1 / 4)",
    })
    void formulaIsParsedBack(String formula) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        String written = ExpressionFormatter.formula(expression);
        assertThat(AST.formula(written, RealField.INSTANCE))
            .as("%s -> %s", ExpressionFormatter.unicode(expression), written)
            .isEqualTo(expression);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2 * x^2 + 3 * x - 5     | 2 * x^2 + 3 * x - 5",
        "-x^2                    | -x^2",
        "(-x)^2                  | (-x)^2",
        "x / (y * z)             | x / (y * z)",
        "x * x * x               | x * x * x",
        "sqrt(x) * abs(x)        | sqrt(x) * abs(x)",
    })
    void formula(String formula, String expected) {
        assertThat(ExpressionFormatter.formula(AST.formula(formula, RealField.INSTANCE))).isEqualTo(expected);
    }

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
        "2^(1 / 3)                                                      | ∛2",
        "3 * 2^(1 / 4) * a                                              | 3 ∜2 a",
        "(x + 1)^(1 / 5)                                                | ⁵√(x + 1)",
        "(2^(1 / 3))^2                                                  | (∛2)²",
        "x^(1 / 2)                                                      | x^(1 / 2)",
        "x^(2 / 3)                                                      | x^(2 / 3)",
        "a^n                                                            | a^n",
        "phi * alpha2                                                   | φ α₂",
        "n * a^2 * cot(pi / n) / 4                                      | n a² cot(π / n) / 4",
        "tan(x)^2                                                       | tan(x)²",
        "sqrt(Δa^2 + Δb^2)                                              | √(Δa² + Δb²)",
        "abs(c) * sqrt(δa^2 + δb^2)                                     | '|c| √(δa² + δb²)'",
        "Δa1 / abs(a1)                                                  | 'Δa₁ / |a₁|'",
        "acos(-sqrt(5) / 3)                                             | acos(-√5 / 3)",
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
        "acos(-sqrt(5) / 3)                                             | \\arccos\\left(\\frac{-\\sqrt{5}}{3}\\right)",
        "x * exp(-x^2 / 2)                                              | x e^{\\frac{-x^{2}}{2}}",
        "exp(x)^2                                                       | \\left(e^{x}\\right)^{2}",
        "2^(1 / 3) * x                                                  | \\sqrt[3]{2} x",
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
        "exp(2 * x)         | <msup><mi>e</mi><mrow><mrow><mn>2</mn><mo>\u2062</mo><mi>x</mi></mrow></mrow></msup>",
        "2^(1 / 3)          | <mroot><mrow><mn>2</mn></mrow><mn>3</mn></mroot>",
    })
    void mathml(String formula, String expected) {
        assertThat(ExpressionFormatter.mathml(AST.formula(formula, RealField.INSTANCE)))
            .isEqualTo("<math xmlns=\"http://www.w3.org/1998/Math/MathML\">" + expected.translateEscapes() + "</math>");
    }

    /**
     * A {@link org.meeuw.math.numbers.Quotient quotient} of integers is written as a fraction, not as a decimal number.
     */
    @Test
    void quotients() {
        Value<Fraction> third = new Value<>(Fraction.of(-40, 3));
        Value<Fraction> two = new Value<>(Fraction.of(2, 1));
        assertThat(ExpressionFormatter.mathml(two.times(third), Fraction.of(-80, 3))).isEqualTo(
            "<math xmlns=\"http://www.w3.org/1998/Math/MathML\"><mrow><mrow><mn>2</mn><mo>⁢</mo><mrow><mo>(</mo><mrow><mo>−</mo><mfrac><mn>40</mn><mn>3</mn></mfrac></mrow><mo>)</mo></mrow></mrow><mo>=</mo><mrow><mo>−</mo><mfrac><mn>80</mn><mn>3</mn></mfrac></mrow></mrow></math>");
        assertThat(ExpressionFormatter.latex(third)).isEqualTo("-\\frac{40}{3}");
        assertThat(ExpressionFormatter.unicode(two)).isEqualTo("2");
    }

    /**
     * A sum over the roots of a polynomial, written like in Mathematica, or as a sum sign under which the polynomial is
     * zero. Its root is the name in the polynomial that is not a constant, also if it is that of a sum around it.
     */
    @Test
    @SuppressWarnings("unchecked")
    void rootSum() {
        Expression<RealNumber> parsed = AST.formula("RootSum[α^3 + α + 1, ln(x - α) / (3 * α^2 + 1)]", RealField.INSTANCE);
        assertThat(parsed).isInstanceOf(RootSum.class);
        RootSum<RealNumber> sum = (RootSum<RealNumber>) parsed;
        assertThat(sum.getRoot().getName()).isEqualTo("α");
        assertThat(sum.getPolynomial()).isEqualTo(AST.formula("α^3 + α + 1", RealField.INSTANCE));
        assertThat(AST.formula("rootsum[π * β^2 - 1, β]", RealField.INSTANCE)).isInstanceOfSatisfying(RootSum.class,
            s -> assertThat(s.getRoot().getName()).isEqualTo("β"));
        assertThatThrownBy(() -> AST.formula("RootSum[α^2 + y, α]", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("[α, y]");
        assertThatThrownBy(() -> AST.formula("RootSum[2, 1]", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AST.formula("Sum[α, 1]", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(ExpressionFormatter.unicode(sum)).isEqualTo("RootSum[α³ + α + 1, ln(x - α) / (3 α² + 1)]");
        assertThat(ExpressionFormatter.unicode(new Value<>(RealNumber.of(2)).times(sum))).isEqualTo("2 RootSum[α³ + α + 1, ln(x - α) / (3 α² + 1)]");
        assertThat(ExpressionFormatter.latex(sum)).isEqualTo("\\sum_{α^{3} + α + 1 = 0} \\left(\\frac{\\ln\\left(x - α\\right)}{3 α^{2} + 1}\\right)");
        assertThat(ExpressionFormatter.mathml(sum)).contains("<munder><mo>∑</mo>");
        assertThatThrownBy(sum::eval).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ExpressionFormatter.java(sum)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void root() {
        Expression<RealNumber> parsed = AST.formula("Root[α^5 - α - 1, 1]", RealField.INSTANCE);
        assertThat(parsed).isInstanceOf(Root.class);
        Root<RealNumber> root = (Root<RealNumber>) parsed;
        assertThat(root.getRoot().getName()).isEqualTo("α");
        assertThat(root.getIndex()).isEqualTo(1);
        assertThat(root.getPolynomial()).isEqualTo(AST.formula("α^5 - α - 1", RealField.INSTANCE));
        assertThatThrownBy(() -> AST.formula("Root[α^5 - α - 1, 0]", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AST.formula("Root[α^5 - α - 1, x]", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(ExpressionFormatter.unicode(root)).isEqualTo("Root[α⁵ - α - 1, 1]");
        assertThat(ExpressionFormatter.latex(root)).isEqualTo("\\operatorname{Root}\\left[α^{5} - α - 1, 1\\right]");
        assertThat(ExpressionFormatter.mathml(root)).contains("<mi>Root</mi>");
        assertThatThrownBy(root::eval).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ExpressionFormatter.java(root)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lambertW() {
        Expression<RealNumber> w = AST.formula("lambertw(x) + lambertwm1(-1 / 4)", RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(w)).isEqualTo("W(x) + W₋₁(-1 / 4)");
        assertThat(ExpressionFormatter.latex(w)).isEqualTo("W\\left(x\\right) + W_{-1}\\left(\\frac{-1}{4}\\right)");
        assertThat(ExpressionFormatter.mathml(w)).contains("<msub><mi>W</mi>");
        assertThat(AST.formula("lambertw(1)", RealField.INSTANCE).eval().doubleValue()).isCloseTo(0.5671432904097838, within(1e-15));
    }

    /**
     * A branch of the Lambert W function, with the branch as a subscript, if it can be written as one.
     */
    @Test
    void productLog() {
        Expression<RealNumber> x = AST.formula("x", RealField.INSTANCE);
        ProductLog<RealNumber> w = new ProductLog<>(AST.formula("n", RealField.INSTANCE), x);
        assertThat(ExpressionFormatter.unicode(w)).isEqualTo("Wₙ(x)");
        assertThat(ExpressionFormatter.unicode(new ProductLog<>(AST.formula("n - 1", RealField.INSTANCE), x))).isEqualTo("Wₙ₋₁(x)");
        assertThat(ExpressionFormatter.unicode(new ProductLog<>(AST.formula("α", RealField.INSTANCE), x))).isEqualTo("ProductLog[α, x]");
        assertThat(ExpressionFormatter.latex(w)).isEqualTo("W_{n}\\left(x\\right)");
        assertThat(ExpressionFormatter.mathml(w)).contains("<msub><mi>W</mi>");
        assertThatThrownBy(w::eval).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ExpressionFormatter.java(w)).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * The constants π and φ can be written as their letters too, also as the mathematical italic ones.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2 * pi  | 6.283185307179586",
        "2 * π   | 6.283185307179586",
        "2 * 𝜋   | 6.283185307179586",
        "phi^2   | 2.618033988749895",
        "φ^2     | 2.618033988749895",
        "ϕ^2     | 2.618033988749895",
        "𝜑^2     | 2.618033988749895",
    })
    void constantLetters(String formula, double expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        assertThat(expression.eval().doubleValue()).isCloseTo(expected, within(1e-12));
        assertThat(ExpressionFormatter.javaDouble(expression)).doesNotContain("π", "φ", "ϕ", "𝜋", "𝜑");
    }

    /**
     * In a field without a power of two of its elements, like the fractions, {@code ^} is the integer power.
     */
    @Test
    void integerPower() {
        var fractions = Fraction.of(1, 2).getStructure();
        Map<String, Fraction> values = Map.of("x", Fraction.of(2, 3));
        Expression<Fraction> cube = AST.formula("x^3 / 2", fractions, name -> Optional.ofNullable(values.get(name)));
        assertThat(cube).isInstanceOf(BinaryOperation.class);
        assertThat(cube.eval()).isEqualTo(Fraction.of(4, 27));
        assertThat(ExpressionFormatter.unicode(cube)).startsWith("x³");
        assertThat(AST.formula("x^-2", fractions, name -> Optional.ofNullable(values.get(name))).eval()).isEqualTo(Fraction.of(9, 4));
        assertThatThrownBy(() -> AST.formula("x^(1 / 2)", fractions, name -> Optional.ofNullable(values.get(name))).eval())
            .isInstanceOf(IllegalPowerException.class);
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

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "pi * r^2 * h                                                   | Math.PI * Math.pow(r, 2) * h",
        "(15 + 7 * sqrt(5)) * a^3 / 4                                   | (15 + 7 * Math.sqrt(5)) * Math.pow(a, 3) / 4",
        "a / (b * c)                                                    | a / (b * c)",
        "a / b * c                                                      | a / b * c",
        "a * (b / c)                                                    | a * (b / c)",
        "a - (b - c)                                                    | a - (b - c)",
        "1 / 3                                                          | 1.0 / 3",
        "(1 + 2) / 3                                                    | (double) (1 + 2) / 3",
        "acos(-1 / 3)                                                   | Math.acos(-1.0 / 3)",
        "-(-a)                                                          | -(-a)",
        "phi * a                                                        | ((1 + Math.sqrt(5)) / 2) * a",
        "n * a^2 * cot(pi / n) / 4                                      | n * Math.pow(a, 2) * (1.0 / Math.tan(Math.PI / n)) / 4",
        "abs(c) * sqrt((b * Δa / a)^2 + (ln(a) * Δb)^2)                 | Math.abs(c) * Math.sqrt(Math.pow(b * Δa / a, 2) + Math.pow(Math.log(a) * Δb, 2))",
    })
    void javaDouble(String formula, String expected) {
        assertThat(ExpressionFormatter.javaDouble(AST.formula(formula, RealField.INSTANCE))).isEqualTo(expected);
    }

    /**
     * The Java on doubles compiles, and calculates what the formula evaluates to.
     */
    @Test
    void javaDoubleCompiles(@TempDir Path directory) throws Exception {
        Map<String, Double> values = new LinkedHashMap<>();
        values.put("a", 1.7);
        values.put("b", 0.4);
        values.put("c", -2.5);
        values.put("n", 5.0);
        values.put("Δa", 0.01);
        List<String> formulas = List.of(
            "(15 + 7 * sqrt(5)) * a^3 / 4",
            "n * a^2 * cot(pi / n) / 4",
            "acos(-sqrt(5) / 3) + asin(b) - 1 / 3",
            "abs(c) * sqrt((b * Δa / a)^2 + (ln(a) * Δa)^2)",
            "a / b * c - -(a / (b * c)) + exp(b) * sin(a) * cos(c) * tan(b)",
            "2 * sqrt(abs(a^2 - b^2)) / (a + b + abs(a - b))"
        );
        String parameters = String.join(", ", values.keySet().stream().map(name -> "double " + name).toList());
        StringBuilder source = new StringBuilder("public class Formulas {\n");
        for (int i = 0; i < formulas.size(); i++) {
            source.append("    public static double f").append(i).append("(").append(parameters).append(") {\n")
                .append("        return ").append(ExpressionFormatter.javaDouble(AST.formula(formulas.get(i), RealField.INSTANCE))).append(";\n")
                .append("    }\n");
        }
        source.append("}\n");
        Path file = Files.writeString(directory.resolve("Formulas.java"), source);
        assertThat(ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", directory.toString(), file.toString()))
            .as(source.toString())
            .isZero();

        Object[] arguments = values.values().toArray();
        Class<?>[] types = new Class<?>[arguments.length];
        Arrays.fill(types, double.class);
        try (URLClassLoader loader = new URLClassLoader(new java.net.URL[] {directory.toUri().toURL()})) {
            Class<?> compiled = loader.loadClass("Formulas");
            for (int i = 0; i < formulas.size(); i++) {
                Method method = compiled.getMethod("f" + i, types);
                double expected = AST.formula(formulas.get(i), RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)).map(RealNumber::of))
                    .eval()
                    .doubleValue();
                assertThat((double) method.invoke(null, arguments)).as(formulas.get(i)).isCloseTo(expected, within(1e-9));
            }
        }
    }

    @Test
    void javaDoubleHasNoExpressionFor() {
        assertThatThrownBy(() -> ExpressionFormatter.javaDouble(AST.formula("a!", RealField.INSTANCE))).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "pi * r^2 * h                                                   | field.pi().times(r.sqr()).times(h)",
        "(15 + 7 * sqrt(5)) * a^3 / 4                                   | field.one().times(15).plus(field.one().times(5).sqrt().times(7)).times(a.pow(3)).dividedBy(4)",
        "a - (b - c)                                                    | a.minus(b.minus(c))",
        "1 / a                                                          | a.reciprocal().times(1)",
        "-a + a^b                                                       | a.negation().plus(a.pow(b))",
        "acos(-1 / 3)                                                   | field.one().times(-1).dividedBy(3).acos()",
        "n * a^2 * cot(pi / n) / 4                                      | n.times(a.sqr()).times(field.pi().dividedBy(n).cot()).dividedBy(4)",
        "abs(c) * sqrt(Δa^2 + 0.5)                                      | c.abs().times(Δa.sqr().plus(field.fromString(\"0.5\")).sqrt())",
    })
    void java(String formula, String expected) {
        assertThat(ExpressionFormatter.java(AST.formula(formula, RealField.INSTANCE))).isEqualTo(expected);
    }

    /**
     * The Java on the elements compiles, and calculates what the formula evaluates to.
     */
    @Test
    void javaCompiles(@TempDir Path directory) throws Exception {
        Map<String, Double> values = new LinkedHashMap<>();
        values.put("a", 1.7);
        values.put("b", 0.4);
        values.put("c", -2.5);
        values.put("n", 5.0);
        values.put("Δa", 0.01);
        List<String> formulas = List.of(
            "(15 + 7 * sqrt(5)) * a^3 / 4",
            "n * a^2 * cot(pi / n) / 4",
            "acos(-sqrt(5) / 3) + asin(b) - 1 / 3",
            "abs(c) * sqrt((b * Δa / a)^2 + (ln(a) * Δa)^2)",
            "a / b * c - -(a / (b * c)) + exp(b) * sin(a) * cos(c) * tan(b) + a^b + 0.5",
            "2 * sqrt(abs(a^2 - b^2)) / (a + b + abs(a - b))"
        );
        String parameters = String.join(", ", values.keySet().stream().map(name -> "RealNumber " + name).toList());
        StringBuilder source = new StringBuilder("""
            import org.meeuw.math.abstractalgebra.reals.*;
            public class Formulas {
            """);
        for (int i = 0; i < formulas.size(); i++) {
            source.append("    public static RealNumber f").append(i).append("(RealField field, ").append(parameters).append(") {\n")
                .append("        return ").append(ExpressionFormatter.java(AST.formula(formulas.get(i), RealField.INSTANCE))).append(";\n")
                .append("    }\n");
        }
        source.append("}\n");
        Path file = Files.writeString(directory.resolve("Formulas.java"), source);
        assertThat(ToolProvider.getSystemJavaCompiler().run(null, null, null,
            "-classpath", System.getProperty("java.class.path"),
            "-d", directory.toString(),
            file.toString()))
            .as(source.toString())
            .isZero();

        List<Object> arguments = new ArrayList<>();
        arguments.add(RealField.INSTANCE);
        values.values().forEach(value -> arguments.add(RealNumber.of(value)));
        Class<?>[] types = new Class<?>[arguments.size()];
        Arrays.fill(types, RealNumber.class);
        types[0] = RealField.class;
        try (URLClassLoader loader = new URLClassLoader(new java.net.URL[] {directory.toUri().toURL()}, getClass().getClassLoader())) {
            Class<?> compiled = loader.loadClass("Formulas");
            for (int i = 0; i < formulas.size(); i++) {
                Method method = compiled.getMethod("f" + i, types);
                double expected = AST.formula(formulas.get(i), RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)).map(RealNumber::of))
                    .eval()
                    .doubleValue();
                RealNumber calculated = (RealNumber) method.invoke(null, arguments.toArray());
                assertThat(calculated.doubleValue()).as(formulas.get(i)).isCloseTo(expected, within(1e-9));
            }
        }
    }

    @Test
    void equation() {
        Equation<RealNumber> equation = AST.equation("x^2 + 1 = 5 * y", RealField.INSTANCE);
        assertThat(ExpressionFormatter.format(equation, ExpressionFormatter.Style.UNICODE)).isEqualTo("x² + 1 = 5 y");
        assertThat(ExpressionFormatter.format(equation, ExpressionFormatter.Style.FORMULA)).isEqualTo("x^2 + 1 = 5 * y");
        assertThat(ExpressionFormatter.format(equation, ExpressionFormatter.Style.LATEX)).isEqualTo("x^{2} + 1 = 5 y");
        assertThat(ExpressionFormatter.format(equation, ExpressionFormatter.Style.MATHML))
            .startsWith("<math xmlns=\"" + ExpressionFormatter.MATHML_NAMESPACE + "\"><mrow>")
            .contains("<mo>=</mo>");
        // and read again
        Equation<RealNumber> again = AST.equation(ExpressionFormatter.format(equation, ExpressionFormatter.Style.FORMULA), RealField.INSTANCE);
        assertThat(ExpressionFormatter.format(again, ExpressionFormatter.Style.UNICODE)).isEqualTo("x² + 1 = 5 y");
        assertThatThrownBy(() -> ExpressionFormatter.format(equation, ExpressionFormatter.Style.JAVA)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AST.equation("x^2 + 1", RealField.INSTANCE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AST.formula("x = 1", RealField.INSTANCE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void equations() {
        List<Equation<RealNumber>> equations = List.of(
            AST.equation("x = -sqrt(5)", RealField.INSTANCE), AST.equation("x = sqrt(5)", RealField.INSTANCE));
        assertThat(ExpressionFormatter.format(equations, ExpressionFormatter.Style.UNICODE)).isEqualTo("{x = -√5, x = √5}");
        assertThat(ExpressionFormatter.format(equations, ExpressionFormatter.Style.FORMULA)).isEqualTo("{x = -sqrt(5), x = sqrt(5)}");
        assertThat(ExpressionFormatter.format(equations, ExpressionFormatter.Style.LATEX)).isEqualTo("\\{x = -\\sqrt{5}, x = \\sqrt{5}\\}");
        assertThat(ExpressionFormatter.format(List.<Equation<RealNumber>>of(), ExpressionFormatter.Style.UNICODE)).isEqualTo("{}");
        List<Equation<RealNumber>> periodic = List.of(AST.equation("x = 2 * pi * n", RealField.INSTANCE));
        assertThat(ExpressionFormatter.format(periodic, List.of("n"), ExpressionFormatter.Style.UNICODE)).isEqualTo("{x = 2 π n}, n ∈ ℤ");
        assertThat(ExpressionFormatter.format(periodic, List.of("n"), ExpressionFormatter.Style.LATEX)).isEqualTo("\\{x = 2 \\pi n\\}, n \\in \\mathbb{Z}");
        assertThat(ExpressionFormatter.format(periodic, List.of("n"), ExpressionFormatter.Style.MATHML)).contains("<mo>∈</mo><mi mathvariant=\"double-struck\">Z</mi>");
    }

    @Test
    void solutions() {
        List<List<Equation<RealNumber>>> solutions = List.of(
            List.of(AST.equation("x = 2", RealField.INSTANCE), AST.equation("y = 3", RealField.INSTANCE)),
            List.of(AST.equation("x = 3", RealField.INSTANCE), AST.equation("y = 2", RealField.INSTANCE)));
        assertThat(ExpressionFormatter.formatSolutions(solutions, ExpressionFormatter.Style.UNICODE)).isEqualTo("{{x = 2, y = 3}, {x = 3, y = 2}}");
        assertThat(ExpressionFormatter.formatSolutions(solutions, ExpressionFormatter.Style.LATEX)).isEqualTo("\\{\\{x = 2, y = 3\\}, \\{x = 3, y = 2\\}\\}");
        assertThat(ExpressionFormatter.formatSolutions(solutions, ExpressionFormatter.Style.MATHML))
            .startsWith("<math xmlns=\"" + ExpressionFormatter.MATHML_NAMESPACE + "\"><mrow><mo>{</mo><mrow><mo>{</mo>");
        assertThat(ExpressionFormatter.formatSolutions(List.<List<Equation<RealNumber>>>of(), ExpressionFormatter.Style.UNICODE)).isEqualTo("{}");
        List<List<Equation<RealNumber>>> periodic = List.of(
            List.of(AST.equation("x = 2 * pi * n", RealField.INSTANCE), AST.equation("y = 2 * pi * m", RealField.INSTANCE)));
        assertThat(ExpressionFormatter.formatSolutions(periodic, List.of("n", "m"), ExpressionFormatter.Style.UNICODE)).isEqualTo("{{x = 2 π n, y = 2 π m}}, n, m ∈ ℤ");
        assertThat(ExpressionFormatter.formatSolutions(periodic, List.of("n", "m"), ExpressionFormatter.Style.LATEX)).endsWith("\\}\\}, n, m \\in \\mathbb{Z}");
    }
}

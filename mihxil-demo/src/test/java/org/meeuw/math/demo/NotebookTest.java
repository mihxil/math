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

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.arithmetic.ast.Expression;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;

import static org.assertj.core.api.Assertions.*;

class NotebookTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "16^(1 / 3) * 4^(1 / 3) + 2^(-1 / 3) | ∛4 / 2 + 4",
        "2 * x * (x + 1) - x^2                 | x² + 2 x",
        "Simplify[x + x]                       | 2 x",
        "D[x^3 - 2 * x, x]                     | 3 x² - 2",
        "D[ D[x^3, x] , x ]                    | 6 x",
        "D[a * x^2 + b * x + c, a]             | x²",
        "D[x * sin(x), x]                      | x cos(x) + sin(x)",
        "N[2 * 3]                              | 6",
        "Together[1 / x + 1 / (x + 1)]         | (2 x + 1) / (x (x + 1))",
        "Expand[(x + 1)^3]                     | x³ + 3 x² + 3 x + 1",
        "TrigExpand[sin(3 * x)]                | 3 cos(x)² sin(x) - sin(x)³",
        "TrigReduce[sin(x)^2]                  | 1 / 2 - cos(2 x) / 2",
        "Factor[x^3 - x]                       | x (x + 1) (x - 1)",
        "Factor[x^2 - 2]                       | x² - 2",
        "Factor[Expand[(2 * x - 1)^2 * (x + 3)]] | (2 x - 1)² (x + 3)",
        "Factor[D[x^3 / 3 - x, x]]             | (x + 1) (x - 1)",
        "Together[D[x / (x + 1) + 1 / x, x]]   | (-2 x - 1) / (x² (x + 1)²)",
        "(x + 1)^2 - (x + 1)^2                 | 0",
        "Integrate[x^2, x]                     | x³ / 3",
        "Integrate[1 / (x^2 + 1), x]           | atan(x)",
        "Integrate[(3 * x^2 + 1) / (x^3 + x + 1)^2, x] | -1 / (x³ + x + 1)",
        "D[Integrate[1 / (x^4 + 1), x], x]     | 1 / (x⁴ + 1)",
        "Integrate[1 / (x^4 + 1), x]           | RootSum[α⁴ + 1, -α ln(x - α) / 4]",
        "RootSum[β^3 + β + 1, ln(x - β) / (3 * β^2 + 1)] | RootSum[α³ + α + 1, (6 α² - 9 α + 4) ln(x - α) / 31]",
        "D[RootSum[α^4 + 1, -α * ln(x - α) / 4], x] | 1 / (x⁴ + 1)",
        "Integrate[x * exp(x), x]              | x exp(x) - exp(x)",
        "Integrate[x exp(x^2), x]              | exp(x²) / 2",
        "Integrate[1 / (x ln(x)), x]           | 'ln(|ln(x)|)'",
        "sin(x)^4 - cos(x)^4                   | -cos(2 x)",
        "D[Integrate[1 / (x^2 - 1), x], x]     | 1 / ((x + 1) (x - 1))",
    })
    void evaluate(String input, String expected) {
        assertThat(ExpressionFormatter.unicode(Notebook.expression(input))).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "D[x]", "D[x, 2]", "Integrate[exp(x^2), x]", "Integrate[x, 2]", "N[x]", "x +", "D[x, x] + D[y, x]"})
    void wrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input, "real")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"D[x^2 * sin(x), x]", "x / (y * z) - -x^2"})
    void json(String input) {
        String json = Notebook.evaluate(input, "real");
        assertThat(json).startsWith("{\"mathml\":\"<math").contains("\"text\":", "\"formula\":");
    }

    /**
     * In the algebraic numbers, numbers are exact, also square roots, and written with square roots and {@code i}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(1 + 2 * i)^2                       | -3 + 4 i",
        "sqrt(-4) + sqrt(2) * sqrt(8)        | 4 + 2 i",
        "1 / (sqrt(2) + sqrt(3))             | √3 - √2",
        "sqrt(3 + 4 * i)                     | 2 + i",
        "sqrt(i)                             | √2 / 2 + √2 i / 2",
        "1 / (1 + i)                         | 1 / 2 - i / 2",
        "sqrt(1 + sqrt(2))^2                 | 1 + √2",
        "x^2 + sqrt(2) * x + 1/2             | x² + √2 x + 1 / 2",
        "D[(x + i)^2, x]                     | 2 x + 2 i",
        "Expand[(x - sqrt(2)) * (x + sqrt(2))] | x² - 2",
        "Factor[x^2 - 4]                     | (x + 2) (x - 2)",
        "Factor[x^2 - 2]                     | (x + √2) (x - √2)",
        "Factor[x^2 + 1]                     | (x + i) (x - i)",
        "Factor[x^2 + x + 1]                 | (x + 1 / 2 + √3 i / 2) (x + 1 / 2 - √3 i / 2)",
        "Factor[x^4 + 1]                     | (x + √2 / 2 + √2 i / 2) (x + √2 / 2 - √2 i / 2) (x - √2 / 2 - √2 i / 2) (x - √2 / 2 + √2 i / 2)",
        "Factor[x^4 - 4]                     | (x + √2) (x + √2 i) (x - √2) (x - √2 i)",
        "Factor[x^3 + x]                     | x (x + i) (x - i)",
        "Factor[2 * x^2 - 1]                 | 2 (x + √2 / 2) (x - √2 / 2)",
        "Factor[x^2 - 2 * sqrt(2) * x + 2]   | (x - √2)²",
        "Factor[x^2 + y^2]                   | (x + i y) (x - i y)",
        "Factor[1 / (x^2 + 1)]               | 1 / ((x + i) (x - i))",
        "Factor[x^3 - 2]                     | (x + ∛2 / 2 + √3 ∛2 i / 2) (x + ∛2 / 2 - √3 ∛2 i / 2) (x - ∛2)",
        "Factor[x^3 + x + 1]                 | (x + ∛(1 / 2 + √93 / 18) - ∛(√93 / 18 - 1 / 2)) (x - ∛(1 / 2 + √93 / 18) / 2 + ∛(√93 / 18 - 1 / 2) / 2 - (∛(√93 / 18 - 1 / 2) + ∛(1 / 2 + √93 / 18)) √3 i / 2) (x - ∛(1 / 2 + √93 / 18) / 2 + ∛(√93 / 18 - 1 / 2) / 2 + (∛(√93 / 18 - 1 / 2) + ∛(1 / 2 + √93 / 18)) √3 i / 2)",
        "Factor[x^3 - 3 * x + 1]             | x³ - 3 x + 1",
        "Factor[x^6 - 4 * x^3 + 125]         | (x + 1 + √3 / 2 + (√3 - 1 / 2) i) (x + 1 + √3 / 2 - (√3 - 1 / 2) i) (x + 1 - √3 / 2 + (1 / 2 + √3) i) (x + 1 - √3 / 2 - (1 / 2 + √3) i) (x - 2 - i) (x - 2 + i)",
        "Factor[x^6 + 8]                     | (x + √6 / 2 + √2 i / 2) (x + √6 / 2 - √2 i / 2) (x + √2 i) (x - √6 / 2 - √2 i / 2) (x - √6 / 2 + √2 i / 2) (x - √2 i)",
        "(-8)^(1 / 3)                        | 1 + √3 i",
        "1 / x + 1 / (x^2 + 1)               | (x² + x + 1) / (x (x² + 1))",
        "x - (1 + i)                         | x - 1 - i",
        "1 / (1 + 2^(1 / 3))                 | 1 / 3 - ∛2 / 3 + ∛4 / 3",
        "2^(1 / 3) * 4^(1 / 3)               | 2",
        "N[sqrt(8)]                          | 2 √2",
        "Integrate[1 / (x^2 + 1), x]         | atan(x)",
    })
    void algebraic(String input, String expected) {
        assertThat(ExpressionFormatter.unicode(Notebook.written(Notebook.expression(input, ComplexAlgebraicNumbers.INSTANCE), ComplexAlgebraicNumbers.INSTANCE)))
            .isEqualTo(expected);
    }

    /**
     * What is written can be entered again, as the formula that the page keeps of it.
     */
    @ParameterizedTest
    @ValueSource(strings = {"(1 + 2 * i)^2", "sqrt(i)", "1 / (1 + i)", "sqrt(1 + sqrt(2)) + x", "sqrt(2) / 3 - i * x"})
    void algebraicFormulaIsEnteredAgain(String input) {
        ComplexAlgebraicNumbers field = ComplexAlgebraicNumbers.INSTANCE;
        Expression<?> written = Notebook.written(Notebook.expression(input, field), field);
        Expression<?> again = Notebook.written(Notebook.expression(ExpressionFormatter.formula(written), field), field);
        assertThat(ExpressionFormatter.unicode(again)).isEqualTo(ExpressionFormatter.unicode(written));
        assertThat(Notebook.evaluate(input, "algebraic")).contains("\"text\":\"" + ExpressionFormatter.unicode(written));
    }

    /**
     * {@code N} on its own gives, of the algebraic numbers, the value as a complex number of doubles, also of cube
     * roots of complex numbers, which are not calculated exactly.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "N[sqrt(2)]                                        | 1.414213562373095",
        "N[sqrt(2) + i]                                    | 1.414213562373095 + i",
        "N[(-1/2 + sqrt(3) * i / 2)^(1/3)]                 | 0.766044443118978 + 0.642787609686539i",
        "N[(-1/2 + sqrt(3) * i / 2)^(1/3) + (-1/2 - sqrt(3) * i / 2)^(1/3)] | 1.532088886237956",
        "N[-i]                                             | -i",
        "N[5]                                              | 5",
    })
    void algebraicNumeric(String input, String expected) {
        assertThat(Notebook.result(input, "algebraic").text()).isEqualTo(expected);
    }

    /**
     * Of complex numbers {@code i} is the imaginary unit, numbers are written as {@code a + b i}, and equations have all
     * their complex solutions.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(1 + 2 i)^2                  | -3 + 4 i",
        "(1 + i) / 2                  | 1 / 2 + i / 2",
        "sqrt(-8)                     | 2 i √2",
        "16^(1 / 4)                   | 2",
        "Factor[x^2 + 1]              | (x + i) (x - i)",
        "Solve[x^2 + 2 x + 5 = 0]     | {x = -1 - 2 i, x = -1 + 2 i}",
        "Solve[x^4 = 16]              | {x = -2, x = -2 i, x = 2 i, x = 2}",
        "Solve[x^3 = 1]               | {x = -i √3 / 2 - 1 / 2, x = i √3 / 2 - 1 / 2, x = 1}",
        "N[Root[α^5 - α - 1, 2]]      | -0.764884433600585 - 0.352471546031726i",
    })
    void complex(String input, String expected) {
        assertThat(Notebook.result(input, "complex").text()).isEqualTo(expected);
    }

    /**
     * The real algebraic numbers are exact, also their square roots, but have no {@code i}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "sqrt(2) * sqrt(8)            | 4",
        "1 / (sqrt(2) + sqrt(3))      | √3 - √2",
        "Solve[x^2 + 1 = 0]           | {}",
        "Solve[x^4 = 16]              | {x = -2, x = 2}",
        "Solve[x^5 = x + 1]           | {x = Root[α⁵ - α - 1, 1]}",
        "N[Root[α^5 - α - 1, 1]]      | 1.167303978261419",
        "N[sqrt(2)]                   | 1.414213562373095",
    })
    void realAlgebraic(String input, String expected) {
        assertThat(Notebook.result(input, "real-algebraic").text()).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sin(x)", "exp(x)", "N[x]"})
    void realAlgebraicWrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input, "real-algebraic")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sin(x)", "N[x]", "x +", "exp(x)"})
    void algebraicWrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input, "algebraic")).isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Equations, and their solutions.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "real      | Solve[x^2 = 5]              | {x = -√5, x = √5}",
        "real      | Solve[x^2 + 1 = 0]          | {}",
        "real      | Solve[x^2 - 2*x - 3 = 0]    | {x = -1, x = 3}",
        "real      | Solve[2*x + 1 = 4]          | {x = 3 / 2}",
        "real      | Solve[x^3 = -2]             | {x = -∛2}",
        "real      | Solve[x^4 = 16]             | {x = -2, x = 2}",
        "real      | Solve[x/(x - 1) = 1/(x - 1)] | {}",
        "real      | Solve[D[x^3, x] = 3, x]     | {x = -1, x = 1}",
        "real      | x^2 + 2*x = 5               | x² + 2 x = 5",
        "real      | Solve[(sqrt(x + 2) = x)]    | {x = 2}",
        "real      | (x^2 = 5)                   | x² = 5",
        "real      | Solve[a * x^2 - b = 0, x]   | {x = -√(b / a), x = √(b / a)}",
        "algebraic | Solve[x^2 + 1 = 0]          | {x = -i, x = i}",
        "algebraic | Solve[x^2 = 2 x - 1]        | {x = 1}",
        "real      | Solve[sin(x) = 1/2]         | {x = π / 6 + 2 π n, x = 5 π / 6 + 2 π n}, n ∈ ℤ",
        "real      | 'Solve[{x + y = 3, x - y = 1}]' | '{{x = 2, y = 1}}'",
        "real      | 'Solve[{x^2 + y^2 = 1, x = y}, {x, y}]' | '{{x = -√2 / 2, y = -√2 / 2}, {x = √2 / 2, y = √2 / 2}}'",
        "real      | 'Solve[{x + y = 1}, {y, x}]' | '{{y = 1 - x}}'",
        "real      | 'Solve[{x + y = a, x - y = b}, {x, y}]' | '{{x = a / 2 + b / 2, y = a / 2 - b / 2}}'",
        "real      | 'Solve[{x^2 + y^2 = 1, x + y = 3}]' | '{}'",
        "real      | 'Solve[{x^5 - x - 1 = y, y = 0}]' | '{{x = Root[α⁵ - α - 1, 1], y = 0}}'",
        "algebraic | 'Solve[{x^2 + y^2 = 1, x + y = 3}]' | '{{x = 3 / 2 - √7 i / 2, y = 3 / 2 + √7 i / 2}, {x = 3 / 2 + √7 i / 2, y = 3 / 2 - √7 i / 2}}'",
        "real      | Solve[sqrt(x + 1) = x - 1]  | {x = 3}",
        "algebraic | Solve[sqrt(x + 2) = x]      | {x = 2}",
        "real      | Solve[x^3 - 3 x + 1 = 0]    | {x = 2 cos(8 π / 9), x = 2 cos(4 π / 9), x = 2 cos(2 π / 9)}",
        "real      | Solve[exp(2 x) - 3 exp(x) + 2 = 0] | {x = 0, x = ln(2)}",
        "real      | 2 x (x + 1) - x^2           | x² + 2 x",
        "algebraic | Solve[x^4 = 16]             | {x = -2, x = -2 i, x = 2 i, x = 2}",
        "algebraic | Solve[x^3 = 2]              | {x = -∛2 / 2 - √3 ∛2 i / 2, x = -∛2 / 2 + √3 ∛2 i / 2, x = ∛2}",
    })
    void equations(String field, String input, String expected) {
        assertThat(Notebook.evaluate(input, field))
            .startsWith("{\"mathml\":\"<math")
            .contains("\"text\":\"" + expected + "\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Solve[x^2]", "Solve[x = y]", "Solve[sin(x) = x]", "Solve[x exp(x) = x^2 + 1]", "Solve[1 = 1]", "Solve[x = 1, 2]", "x = 1 = 2", "Solve[x = 1] + 1", "D[Solve[x = 1], x]"})
    void equationsWrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input, "real")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unknownField() {
        assertThatThrownBy(() -> Notebook.evaluate("x", "quaternions")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Plot[sin(x)]                          | Plot[sin(x), {x, -5, 5}]",
        "Plot[sin(t), {t, 0, 2 * pi}]          | Plot[sin(t), {t, 0, 6.3}]",
        "Plot[{sin(x), cos(x)}, {x, -pi, pi}]  | Plot[{sin(x), cos(x)}, {x, -3.1, 3.1}]",
        "Plot[D[x^3, x]]                       | Plot[3 x², {x, -5, 5}]",
        "Plot[tan(x)]                          | Plot[tan(x), {x, -5, 5}]",
        "Plot[ln(x)]                           | Plot[ln(x), {x, -5, 5}]",
        "Plot[1 / x]                           | Plot[1 / x, {x, -5, 5}]",
        "Plot[2]                               | Plot[2, {x, -5, 5}]",
    })
    void plot(String input, String title) {
        String json = Notebook.evaluate(input, "real");
        assertThat(json)
            .startsWith("{\"svg\":\"<svg xmlns=\\\"http://www.w3.org/2000/svg\\\"")
            .contains("\"text\":\"" + title + "\"")
            .contains("<path ")
            .doesNotContain("NaN", "Infinity");
    }

    /**
     * Where a function has no value, or jumps far out of sight, the curve is broken.
     */
    @Test
    void plotHasGaps() {
        String svg = Notebook.plot("Plot[tan(x)]", RealField.INSTANCE).orElseThrow()[0];
        String d = svg.replaceAll("(?s).*<path [^>]* d=\"([^\"]*)\".*", "$1");
        // tan has four asymptotes between -5 and 5, at ±π/2 and ±3π/2, so five pieces
        assertThat(d.chars().filter(c -> c == 'M').count()).isEqualTo(5);
        String ln = Notebook.plot("Plot[ln(x)]", RealField.INSTANCE).orElseThrow()[0];
        assertThat(ln.replaceAll("(?s).*<path [^>]* d=\"([^\"]*)\".*", "$1").chars().filter(c -> c == 'M').count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Plot[x * y]", "Plot[sin(x), {x, 1, 0}]", "Plot[sin(x), x]", "Plot[a, b, c]", "D[Plot[x], x]", "Plot[ln(-1 - x^2)]"})
    void plotWrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input, "real")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void plotOfRealNumbers() {
        assertThat(Notebook.evaluate("Plot[x^(1 / 3)]", "algebraic")).contains("<svg");
    }

    @Test
    void step() {
        assertThat(Plot.step(10)).isEqualTo(2);
        assertThat(Plot.step(2 * Math.PI)).isEqualTo(1);
        assertThat(Plot.step(0.3)).isEqualTo(0.05);
    }

    @Test
    void arguments() {
        assertThat(Notebook.arguments("f[a, b], (c, d), e")).containsExactly("f[a, b]", " (c, d)", " e");
    }

    @Test
    void examplesCanBeEntered() {
        for (Notebook.Example example : Notebook.EXAMPLES) {
            for (String field : Notebook.FIELDS.keySet()) {
                if (example.applies(field)) {
                    assertThatCode(() -> Notebook.evaluate(example.input(), field))
                        .as(example.input() + " in " + field)
                        .doesNotThrowAnyException();
                }
            }
        }
    }

    @Test
    void examplesOfFields() {
        Notebook.Example realOnly = new Notebook.Example("sin(x)", "", "real");
        assertThat(realOnly.applies("real")).isTrue();
        assertThat(realOnly.applies("complex")).isTrue();
        assertThat(realOnly.applies("algebraic")).isFalse();
        assertThat(realOnly.applies("real-algebraic")).isFalse();
        Notebook.Example algebraic = new Notebook.Example("i", "", "algebraic");
        assertThat(algebraic.applies("algebraic")).isTrue();
        assertThat(algebraic.applies("real")).isFalse();
    }

    @Test
    void tipsCanBeTried() {
        Matcher tries = Pattern.compile("\\$(?:([a-z-]+)\\|)?([^$]+)\\$").matcher("");
        int count = 0;
        for (Notebook.Tip tip : Notebook.TIPS) {
            tries.reset(tip.text());
            while (tries.find()) {
                String field = tries.group(1) == null ? "real" : tries.group(1);
                assertThat(Notebook.FIELDS).containsKey(field);
                assertThatCode(() -> Notebook.evaluate(tries.group(2), field))
                    .as(tries.group(2) + " in " + field)
                    .doesNotThrowAnyException();
                count++;
            }
        }
        assertThat(count).isGreaterThan(20);
    }

    @Test
    void plainTip() {
        assertThat(Notebook.plain("`D[...]` is like $D[x^2, x]$, and $algebraic|sqrt(-4)$ is `2 i`"))
            .isEqualTo("D[...] is like D[x^2, x], and sqrt(-4) is 2 i");
    }

    @Test
    void tipsAndExamplesAsJson() {
        assertThat(Notebook.tips()).startsWith("[\"$D[x^2 * sin(x), x]$").endsWith("\"]");
        assertThat(Notebook.examples()).startsWith("[{\"input\":\"2 x (x + 1) - x^2\",\"description\":\"multiplied out and collected\",\"field\":null}");
    }

    @Test
    void writeAndRead() {
        String text = """
            # mihxil-math notebook
            :field real
            x^2 sin(x)
            # Out[1]= x² sin(x)
            D[%, x]
            # Out[2]= x² cos(x) + 2 x sin(x)
            :field algebraic
            sqrt(-4)
            # Out[3]= 2 i
            """;
        List<Notebook.Cell> cells = Notebook.read(text);
        assertThat(cells).extracting(Notebook.Cell::input).containsExactly("x^2 sin(x)", "D[%, x]", "sqrt(-4)");
        assertThat(cells).extracting(Notebook.Cell::field).containsExactly("real", "real", "algebraic");
        assertThat(cells.get(1).result().text()).isEqualTo("x² cos(x) + 2 x sin(x)");
        assertThat(Notebook.write(cells)).isEqualTo(text);
    }

    @Test
    void readWithoutComments() {
        assertThat(Notebook.read("x + x\n\n%1 * 2\n")).extracting(cell -> cell.result().text()).containsExactly("2 x", "4 x");
    }

    @Test
    void readErrors() {
        assertThatThrownBy(() -> Notebook.read("x\n%5\n")).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Line 2: There is no Out[5]");
        assertThatThrownBy(() -> Notebook.read(":format latex\n")).hasMessage("Line 1: Only :field can be in a notebook, not :format latex");
        assertThatThrownBy(() -> Notebook.read(":field rational\n")).hasMessageStartingWith("Line 1: Unknown field rational");
    }

    @Test
    void saveAndLoad() {
        String saved = Notebook.save("real\tx + x\t2 x\nreal\tPlot[x, {x, 0, 1}]\tx, for x from 0 to 1\n");
        assertThat(saved).isEqualTo("""
            # mihxil-math notebook
            :field real
            x + x
            # Out[1]= 2 x
            Plot[x, {x, 0, 1}]
            # Out[2]= x, for x from 0 to 1
            """);
        String loaded = Notebook.load(saved);
        assertThat(loaded).startsWith("[{\"input\":\"x + x\",\"field\":\"real\",\"mathml\":")
            .contains("\"input\":\"Plot[x, {x, 0, 1}]\",\"field\":\"real\",\"svg\":\"<svg");
        assertThatThrownBy(() -> Notebook.save("x + x\n")).isInstanceOf(IllegalArgumentException.class);
    }
}

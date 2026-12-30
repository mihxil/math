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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.arithmetic.ast.ExpressionFormatter;

import static org.assertj.core.api.Assertions.*;

class NotebookTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2 * x * (x + 1) - x^2                 | x² + 2 x",
        "Simplify[x + x]                       | 2 x",
        "D[x^3 - 2 * x, x]                     | 3 x² - 2",
        "D[ D[x^3, x] , x ]                    | 6 x",
        "D[a * x^2 + b * x + c, a]             | x²",
        "D[x * sin(x), x]                      | x cos(x) + sin(x)",
        "N[2 * 3]                              | 6",
        "Together[1 / x + 1 / (x + 1)]         | (2 x + 1) / (x (x + 1))",
        "Expand[(x + 1)^3]                     | x³ + 3 x² + 3 x + 1",
        "Factor[x^3 - x]                       | x (x + 1) (x - 1)",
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
        "D[Integrate[1 / (x^2 - 1), x], x]     | 1 / ((x + 1) (x - 1))",
    })
    void evaluate(String input, String expected) {
        assertThat(ExpressionFormatter.unicode(Notebook.expression(input))).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "D[x]", "D[x, 2]", "Integrate[exp(x^2), x]", "Integrate[x, 2]", "N[x]", "x +", "D[x, x] + D[y, x]"})
    void wrong(String input) {
        assertThatThrownBy(() -> Notebook.evaluate(input)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"D[x^2 * sin(x), x]", "x / (y * z) - -x^2"})
    void json(String input) {
        String json = Notebook.evaluate(input);
        assertThat(json).startsWith("{\"mathml\":\"<math").contains("\"text\":", "\"formula\":");
    }

    @Test
    void arguments() {
        assertThat(Notebook.arguments("f[a, b], (c, d), e")).containsExactly("f[a, b]", " (c, d)", " e");
    }
}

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
package org.meeuw.test.math.symbolic;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.symbolic.*;

import static org.assertj.core.api.Assertions.*;

class IntegratorTest {

    static final String[] INTEGRANDS = {
        "3 + 0 * x",
        "y + 0 * x",
        "x",
        "x^3 - 2 * x + 1",
        "(x + 1)^5",
        "1 / x",
        "1 / x^2",
        "1 / (x^2 - 1)",
        "1 / (x^2 + 1)",
        "1 / (x^2 + x + 1)",
        "x / (x^2 + 1)",
        "(x^3 + 1) / (x^2 - 3 * x + 2)",
        "1 / (x^2 + 1)^2",
        "(2 * x + 3) / (x^2 + 2 * x + 5)^3",
        "1 / (x^2 - 2)",
        "(3 * x^2 + 1) / (x^3 + x + 1)",
        "(3 * x^2 + 1) / (x^3 + x + 1)^2",
        "x / (x^4 - 2)",
        "(1 - 2 * x^3) / (x^3 + x + 1)^2",
        "1 / (x^3 + x + 1)",
        "1 / (x^4 + 1)",
        "x^2 / (x^5 - 4 * x + 2)",
        "1 / (x^3 + x + 1)^2 + 1 / (x^2 + 1)",
        "1 / (x * (x + 1)^2)",
        "1 / (x^4 - 1)",
        "1 / (3 * x + 2)",
        "sin(x)",
        "cos(2 * x + 1)",
        "exp(3 * x)",
        "exp(y * x)",
        "sinh(x) + cosh(x)",
        "tan(x / 4)",
        "ln(x)",
        "sqrt(x)",
        "sqrt(2 * x + 1)",
        "atan(x)",
        "asin(x / 4)",
        "acos(x / 4)",
        "2^x",
        "x^y",
        "sqrt(x)^3",
        "sin(x)^2",
        "cos(3 * x)^2",
        "x * exp(x)",
        "x^2 * sin(x)",
        "(x^2 + 1) * cos(2 * x)",
        "x * ln(x)",
        "x^2 * atan(x)",
        "x * (x + 1) * exp(x)",
        "(sin(x) + x) * x",
    };

    static Stream<String> integrands() {
        return Stream.of(INTEGRANDS);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x                                | x² / 2",
        "x^2 + 1                          | x³ / 3 + x",
        "1 / x                            | ln(x)",
        "1 / x^2                          | -1 / x",
        "1 / (x^2 + 1)                    | atan(x)",
        "1 / (x^2 + 4)                    | atan(x / 2) / 2",
        "1 / (x^2 + x + 1)                | 2 atan((2 x + 1) / √3) / √3",
        "x / (x^2 + 1)                    | ln(x² + 1) / 2",
        "1 / (x^2 - 1)                    | -ln(x + 1) / 2 + ln(x - 1) / 2",
        "(x^3 + 1) / (x^2 - 3 * x + 2)    | x² / 2 + 3 x - 2 ln(x - 1) + 9 ln(x - 2)",
        "1 / (x^2 - 2)                    | -(ln(x + √2) - ln(x - √2)) / (2 √2)",
        "(3 * x^2 + 1) / (x^3 + x + 1)    | ln(x³ + x + 1)",
        "(3 * x^2 + 1) / (x^3 + x + 1)^2  | -1 / (x³ + x + 1)",
        "x^3 / (x^4 - 2)                  | ln(x⁴ - 2) / 4",
        "(1 - 2 * x^3) / (x^3 + x + 1)^2  | x / (x³ + x + 1)",
        "x / (x^4 - 2)                    | -ln(x² + √2) √2 / 8 + ln(x² - √2) √2 / 8",
        "1 / (x^3 + x + 1)                | RootSum[α³ + α + 1, (6 α² - 9 α + 4) ln(x - α) / 31]",
        "1 / (x^4 + 1)                    | RootSum[α⁴ + 1, -α ln(x - α) / 4]",
        "1 / (x * (x + 1)^2)              | -ln(x + 1) + ln(x) + 1 / (x + 1)",
        "1 / (3 * x + 2)                  | ln(3 x + 2) / 3",
        "sin(x)                           | -cos(x)",
        "exp(3 * x)                       | exp(3 x) / 3",
        "exp(y * x)                       | exp(x y) / y",
        "ln(x)                            | x ln(x) - x",
        "sqrt(x)                          | 2 x √x / 3",
        "atan(x)                          | x atan(x) - ln(x² + 1) / 2",
        "2^x                              | 2^x / ln(2)",
        "x^y                              | x^(y + 1) / (y + 1)",
        "sin(x)^2                         | x / 2 - sin(2 x) / 4",
        "x * exp(x)                       | x exp(x) - exp(x)",
        "x^2 * sin(x)                     | -x² cos(x) + 2 x sin(x) + 2 cos(x)",
        "x * ln(x)                        | x² ln(x) / 2 - x² / 4",
        "(sin(x) + x) * x                 | -x cos(x) + x³ / 3 + sin(x)",
    })
    void integrals(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(Integrator.integral(AST.formula(formula, RealField.INSTANCE), "x", RealField.INSTANCE)))
            .isEqualTo(expected);
    }

    /**
     * The derivative of the integral, approximated by a central difference, is the integrand.
     */
    @ParameterizedTest
    @MethodSource("integrands")
    void slopes(String formula) {
        double h = 1e-5;
        for (double x : new double[]{2.5, 2.7, 3.1}) {
            double slope = (integral(formula, x + h) - integral(formula, x - h)) / (2 * h);
            double value = formula(formula, x).eval().doubleValue();
            assertThat(slope)
                .as("%s at %s: %s", formula, x, ExpressionFormatter.unicode(Integrator.integral(formula(formula, x), "x", RealField.INSTANCE)))
                .isCloseTo(value, within(1e-5 * Math.max(1, Math.abs(value))));
        }
    }

    /**
     * A sum over the roots of a polynomial is the integral of its derivative: also when written with other names.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "1 / (x^3 + x + 1)",
        "x^2 / (x^5 - 4 * x + 2)",
        "1 / (x^4 + 1)",
    })
    void rootSum(String formula) {
        Expression<RealNumber> integrand = AST.formula(formula, RealField.INSTANCE);
        Expression<RealNumber> integral = Integrator.integral(integrand, "x", RealField.INSTANCE);
        assertThat(integral).isInstanceOf(RootSum.class);
        assertThat(ExpressionFormatter.unicode(Differentiator.derivative(integral, "x", RealField.INSTANCE)))
            .isEqualTo(ExpressionFormatter.unicode(Simplifier.simplify(integrand, RealField.INSTANCE)));
        assertThat(ExpressionFormatter.latex(integral)).startsWith("\\sum_{");
        assertThat(ExpressionFormatter.mathml(integral)).contains("<munder><mo>∑</mo>");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "exp(x^2)",
        "sin(x) / x",
        "sqrt(x^2 + 1)",
        "decimal(x)",
    })
    void unknown(String formula) {
        assertThatThrownBy(() -> Integrator.integral(AST.formula(formula, RealField.INSTANCE), "x", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private static double integral(String formula, double x) {
        return Integrator.integral(formula(formula, x), "x", RealField.INSTANCE).eval().doubleValue();
    }

    private static Expression<RealNumber> formula(String formula, double x) {
        Map<String, RealNumber> values = Map.of("x", RealNumber.of(x), "y", RealNumber.of(1.7));
        return AST.formula(formula, RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)));
    }
}

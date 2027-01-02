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

import org.junit.jupiter.api.Timeout;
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
        "1 / x",
        "1 / (x^2 - 1)",
        "cos(x) / (sin(x) - 2)",
        "1 / cos(x)^2",
        "tan(x)^3",
        "cot(x)^4",
        "ln(x^2 + 1)",
        "sqrt(x) * ln(x)",
        "sin(ln(x))",
        "1 / (sqrt(x) * (1 + x))",
        "1 / (x * sqrt(x^2 + 1))",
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
        "exp(x) * sin(x)",
        "exp(2 * x) * cos(3 * x)",
        "x * exp(x) * sin(x)",
        "cos(x)^3",
        "sin(2 * x) * cos(3 * x)",
        "sin(x)^2 * cos(x)",
        "x * sin(x)^2",
        "1 / sqrt(16 - x^2)",
        "sqrt(16 - x^2)",
        "x / sqrt(16 - x^2)",
        "1 / sqrt(x^2 - 1)",
        "sqrt(x^2 + 1)",
        "(x + 1) / sqrt(x^2 + 2 * x + 5)",
        "1 / sqrt(x)",
        "x / sqrt(x + 1)",
        "(x^2 + 1) * cos(2 * x)",
        "x * ln(x)",
        "x^2 * atan(x)",
        "x * asin(x)",
        "x * acos(x)",
        "asin(x)^2",
        "acos(x)^2",
        "x * asin(x) / sqrt(1 - x^2)",
        "asin(x) / x^2",
        "x * (x + 1) * exp(x)",
        "(sin(x) + x) * x",
        "x * exp(x^2)",
        "1 / (x * ln(x))",
        "cos(x) * exp(sin(x))",
        "ln(x) / x",
        "x * sin(x^2)",
        "x * sqrt(x^2 + 1)",
        "exp(x) / (1 + exp(x))",
        "x^2 * cos(x^3)",
        "1 / (x * (1 + ln(x)^2))",
        "1 / (1 + exp(x))",
        "exp(x) / (exp(2 * x) + 1)",
        "1 / (exp(x) - exp(-x))",
        "1 / sin(x)",
        "1 / cos(x)",
        "1 / (1 + cos(x))",
        "1 / (2 + sin(x))",
        "1 / (5 + 3 * cos(x))",
        "cos(x) / (1 + cos(x))",
        "1 / (1 + sin(3 * x))",
        "sinh(x)^2",
        "cosh(x)^2",
        "sinh(x)^3",
        "x * sinh(x)^2",
        "sinh(2 * x) * cosh(3 * x)",
        "1 / cos(x)^3",
        "1 / sin(x)^3",
        "1 / cos(x)^4",
        "1 / sin(2 * x)^5",
        "1 / (x^2 * sqrt(1 + x^2))",
        "sqrt(1 + x^2) / x^2",
        "1 / (x^2 * sqrt(16 - x^2))",
        "sqrt(16 - x^2) / x^2",
        "1 / (x^4 * sqrt(x^2 + 1))",
        "x^2 / sqrt(4 - x^2)",
        "x^2 / sqrt(1 - x^2)",
        "x^2 / sqrt(1 + x^2)",
        "x^2 * sqrt(1 - x^2)",
        "x^3 / sqrt(1 + x^2)",
        "x^3 * sqrt(16 - x^2)",
        "(x^3 + 2 * x) * sqrt(x^2 + 2 * x + 5)",
        "1 / (1 + cos(x)^2)",
        "1 / (1 + sin(x)^2)",
        "exp(x) / (exp(4 * x) + 1)",
        "1 / (x^2 + 4)^(3/2)",
        "x^2 / (1 - x^2)^(3/2)",
        "(x^3 + 1) / (x^2 + 2 * x + 5)^(3/2)",
        "x / cos(x)^2",
        "x * tan(x)^2",
        "1 / cosh(x)",
        "1 / sinh(2 * x + 2)",
        "1 / (x^2 * sqrt(x^2 - 9))",
        "x^(1/2) / (1 + x^(1/3))",
        "1 / (sqrt(x) + x^(1/3))",
        "x * atan(x)^2",
        "x * asin(x)^2",
        "1 / (x^2 + 4)^(5/2)",
        "(x + 1) / (x^2 - 2*x + 5)^(5/2)",
        "x * exp(x) / (x + 1)^2",
        "x^2 * exp(x) / (x + 2)^2",
    };

    static Stream<String> integrands() {
        return Stream.of(INTEGRANDS);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x                                | x² / 2",
        "x^2 + 1                          | x³ / 3 + x",
        "1 / x                            | 'ln(|x|)'",
        "1 / x^2                          | -1 / x",
        "1 / (x^2 + 1)                    | atan(x)",
        "1 / (x^2 + 4)                    | atan(x / 2) / 2",
        "1 / (x^2 + x + 1)                | 2 √3 atan(√3 (2 x + 1) / 3) / 3",
        "x / (x^2 + 1)                    | ln(x² + 1) / 2",
        "1 / (x^2 - 1)                    | 'ln(|x - 1|) / 2 - ln(|x + 1|) / 2'",
        "(x^3 + 1) / (x^2 - 3 * x + 2)    | 'x² / 2 + 3 x - 2 ln(|x - 1|) + 9 ln(|x - 2|)'",
        "1 / (x^2 - 2)                    | '√2 ln(|x - √2|) / 4 - √2 ln(|x + √2|) / 4'",
        "(3 * x^2 + 1) / (x^3 + x + 1)    | 'ln(|x³ + x + 1|)'",
        "(3 * x^2 + 1) / (x^3 + x + 1)^2  | -1 / (x³ + x + 1)",
        "x^3 / (x^4 - 2)                  | 'ln(|x⁴ - 2|) / 4'",
        "(1 - 2 * x^3) / (x^3 + x + 1)^2  | x / (x³ + x + 1)",
        "x / (x^4 - 2)                    | '√2 ln(|x² - √2|) / 8 - √2 ln(|x² + √2|) / 8'",
        "1 / (x^3 + x + 1)                | RootSum[α³ + α + 1, (6 α² - 9 α + 4) ln(x - α) / 31]",
        "1 / (x^4 + 1)                    | RootSum[α⁴ + 1, -α ln(x - α) / 4]",
        "1 / (x * (x + 1)^2)              | 'ln(|x|) - ln(|x + 1|) + 1 / (x + 1)'",
        "1 / (3 * x + 2)                  | 'ln(|3 x + 2|) / 3'",
        "tan(x)                           | '-ln(|cos(x)|)'",
        "cos(x) / (sin(x) - 2)            | ln(2 - sin(x))",
        "2 * x / (x^2 + 1)                | ln(x² + 1)",
        "ln(x)                            | x ln(x) - x",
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
        "x * exp(x^2)                     | exp(x²) / 2",
        "1 / (x * ln(x))                  | 'ln(|ln(x)|)'",
        "cos(x) * exp(sin(x))             | exp(sin(x))",
        "ln(x) / x                        | ln(x)² / 2",
        "x * sqrt(x^2 + 1)                | (x² + 1) √(x² + 1) / 3",
        "1 / (x * (1 + ln(x)^2))          | atan(ln(x))",
        "1 / (1 + exp(x))                 | x - ln(exp(x) + 1)",
        "exp(3 * x) / (2 + exp(x))        | exp(2 x) / 2 - 2 exp(x) + 4 ln(exp(x) + 2)",
        "exp(x) / (exp(2 * x) + 1)        | atan(exp(x))",
        "1 / sin(x)                       | 'ln(|tan(x / 2)|)'",
        "1 / cos(x)                       | 'ln(|tan(x / 2) + 1|) - ln(|tan(x / 2) - 1|)'",
        "1 / (exp(x) - exp(-x))           | 'ln(|exp(x) - 1|) / 2 - ln(exp(x) + 1) / 2'",
        "1 / (1 + cos(x))                 | tan(x / 2)",
        "cos(x) / (1 + cos(x))            | x - tan(x / 2)",
        "1 / (5 + 3 * cos(x))             | atan(tan(x / 2) / 2) / 2",
        "x^2 * sin(x)                     | 2 x sin(x) - x² cos(x) + 2 cos(x)",
        "x * ln(x)                        | x² ln(x) / 2 - x² / 4",
        "(sin(x) + x) * x                 | x³ / 3 - x cos(x) + sin(x)",
        "exp(x) * sin(x)                  | exp(x) sin(x) / 2 - cos(x) exp(x) / 2",
        "exp(2 * x) * cos(3 * x)          | (2 cos(3 x) + 3 sin(3 x)) exp(2 x) / 13",
        "cos(x)^3                         | sin(3 x) / 12 + 3 sin(x) / 4",
        "sin(2 * x) * cos(3 * x)          | cos(x) / 2 - cos(5 x) / 10",
        "1 / sqrt(1 - x^2)                | asin(x)",
        "1 / sqrt(4 - x^2)                | asin(x / 2)",
        "sqrt(1 - x^2)                    | x √(1 - x²) / 2 + asin(x) / 2",
        "x / sqrt(1 - x^2)                | -√(1 - x²)",
        "1 / sqrt(x^2 + 1)                | ln(x + √(x² + 1))",
        "1 / sqrt(x)                      | 2 √x",
        "1 / cos(x)^2                     | tan(x)",
        "1 / sin(x)^2                     | -cot(x)",
        "tan(x)^2                         | tan(x) - x",
        "tan(x)^3                         | 'tan(x)² / 2 + ln(|cos(x)|)'",
        "ln(x^2 + 1)                      | x ln(x² + 1) - 2 x + 2 atan(x)",
        "sqrt(x) * ln(x)                  | 2 x (3 ln(x) - 2) √x / 9",
        "ln(x) / x^2                      | -(ln(x) + 1) / x",
        "x * asin(x)                      | x² asin(x) / 2 + x √(1 - x²) / 4 - asin(x) / 4",
        "x * acos(x)                      | x² acos(x) / 2 - x √(1 - x²) / 4 + asin(x) / 4",
        "asin(x)^2                        | x asin(x)² + 2 asin(x) √(1 - x²) - 2 x",
        "sin(ln(x))                       | x sin(ln(x)) / 2 - x cos(ln(x)) / 2",
        "1 / (sqrt(x) * (1 + x))          | 2 atan(√x)",
        "1 / (x * sqrt(x^2 + 1))          | ln(√(x² + 1) - 1) / 2 - ln(√(x² + 1) + 1) / 2",
        "sinh(x)^2                        | sinh(2 x) / 4 - x / 2",
        "cosh(x)^2                        | x / 2 + sinh(2 x) / 4",
        "1 / cos(x)^3                     | 'ln(|tan(x / 2) + 1|) / 2 - ln(|tan(x / 2) - 1|) / 2 + tan(x) / (2 cos(x))'",
        "1 / (x^2 * sqrt(1 + x^2))        | -√(x² + 1) / x",
        "1 / (x^4 * sqrt(x^2 + 1))        | (2 x² - 1) √(x² + 1) / (3 x³)",
        "x^2 / sqrt(4 - x^2)              | 2 asin(x / 2) - x √(4 - x²) / 2",
        "x^2 / sqrt(1 + x^2)              | x √(x² + 1) / 2 - ln(x + √(x² + 1)) / 2",
        "x^2 * sqrt(1 - x^2)              | x³ √(1 - x²) / 4 - x √(1 - x²) / 8 + asin(x) / 8",
        "x^3 / sqrt(1 + x^2)              | (x² - 2) √(x² + 1) / 3",
        "1 / (x^2 + 4)^(3/2)              | x / (4 √(x² + 4))",
        "1 / (x^2 + 4)^(5/2)              | x (x² + 6) / (24 (x² + 4) √(x² + 4))",
        "x^(1/2) / (1 + x^(1/3))          | 2 (105 atan(⁶√x) - 21 x^(5 / 6) + 15 x^(7 / 6) - 105 ⁶√x + 35 √x) / 35",
        "x * atan(x)^2                    | x² atan(x)² / 2 - x atan(x) + atan(x)² / 2 + ln(x² + 1) / 2",
        "x * exp(x) / (x + 1)^2           | exp(x) / (x + 1)",
        "1 / (1 + x^2)^(3/2)              | x / √(x² + 1)",
        "x^2 / (1 - x^2)^(3/2)            | x / √(1 - x²) - asin(x)",
        "x / cos(x)^2                     | 'x tan(x) + ln(|cos(x)|)'",
        "x * tan(x)^2                     | 'x tan(x) - x² / 2 + ln(|cos(x)|)'",
        "1 / cosh(x)                      | atan(sinh(x))",
        "1 / (x^2 * sqrt(x^2 - 9))        | √(x² - 9) / (9 x)",
        "1 / sinh(x)                      | 'ln(|exp(x) - 1|) - ln(exp(x) + 1)'",
    })
    void integrals(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(Integrator.integral(AST.formula(formula, RealField.INSTANCE), "x", RealField.INSTANCE)))
            .isEqualTo(expected);
    }

    /**
     * The derivative of the integral, approximated by a central difference, is the integrand: also for negative values
     * of the variable, where the integrand has a real value, so that an integral that is only right for positive
     * values, with {@code |x|} for {@code √(x²)}, is found.
     */
    @ParameterizedTest
    @MethodSource("integrands")
    void slopes(String formula) {
        double h = 1e-5;
        int checked = 0;
        for (double x : new double[]{-3.1, -2.7, -2.5, -0.5, 0.5, 2.5, 2.7, 3.1}) {
            double value;
            double slope;
            try {
                value = formula(formula, x).eval().doubleValue();
                // at the edge of where it has a value, like x = -1 / 2 of √(2 x + 1), the integral may have none
                slope = (integral(formula, x + h) - integral(formula, x - h)) / (2 * h);
            } catch (RuntimeException e) {
                continue;
            }
            if (!Double.isFinite(value) || !Double.isFinite(slope)) {
                continue;
            }
            checked++;
            assertThat(slope)
                .as("%s at %s: %s", formula, x, ExpressionFormatter.unicode(Integrator.integral(formula(formula, x), "x", RealField.INSTANCE)))
                .isCloseTo(value, within(1e-5 * Math.max(1, Math.abs(value))));
        }
        assertThat(checked).as(formula).isPositive();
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

    /**
     * A sum over roots that is entered again, as a formula, is the same integral again: with the same value, and the
     * same derivative.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "1 / (x^3 + x + 1)",
        "x^2 / (x^5 - 4 * x + 2)",
        "1 / (x^4 + 1)",
        "1 / (x^3 + x + 1)^2 + 1 / (x^2 + 1)",
    })
    void rootSumParsedBack(String formula) {
        Expression<RealNumber> integral = Integrator.integral(formula(formula, 2.5), "x", RealField.INSTANCE);
        Expression<RealNumber> parsed = Simplifier.simplify(formula(ExpressionFormatter.formula(integral), 2.5), RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(parsed)).isEqualTo(ExpressionFormatter.unicode(integral));
        assertThat(parsed.eval().doubleValue()).isCloseTo(integral.eval().doubleValue(), within(1e-10));
        assertThat(ExpressionFormatter.unicode(Differentiator.derivative(parsed, "x", RealField.INSTANCE)))
            .isEqualTo(ExpressionFormatter.unicode(Differentiator.derivative(integral, "x", RealField.INSTANCE)));
    }

    /**
     * A sum over roots with another name of the root, or written otherwise, is written like the integral it is.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "RootSum[β^3 + β + 1, ln(x - β) / (3 * β^2 + 1)]  | RootSum[α³ + α + 1, (6 α² - 9 α + 4) ln(x - α) / 31]",
        "RootSum[2 * α^3 + 2 * α + 2, ln(-α + x)]          | RootSum[α³ + α + 1, ln(x - α)]",
        "RootSum[α^2 - 2, α^2]                             | RootSum[α² - 2, α²]",
        "RootSum[α^2 - 2, 0 * ln(x - α)]                   | 0",
        "RootSum[α^3 + α + 1, ln(x - α)] + 2 * RootSum[β^3 + β + 1, β * ln(x - β)] | RootSum[α³ + α + 1, (2 α + 1) ln(x - α)]",
        "RootSum[α^3 + α + 1, ln(x - α)] - RootSum[α^3 + α + 1, ln(x - α)]           | 0",
        "RootSum[α^2 - 2, α^2] + RootSum[β^2 - 2, β]                                 | RootSum[α² - 2, α² + α]",
        "RootSum[α^3 + α + 1, ln(x - α)] + RootSum[α^3 + α + 1, ln(y - α)]           | RootSum[α³ + α + 1, ln(x - α)] + RootSum[α³ + α + 1, ln(y - α)]",
        "RootSum[α^3 + α + 1, ln(x - α)] + RootSum[α^4 + 1, ln(x - α)]               | RootSum[α³ + α + 1, ln(x - α)] + RootSum[α⁴ + 1, ln(x - α)]",
    })
    void rootSumSimplified(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(formula(formula, 2.5), RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "exp(x^2)",
        "sin(x) / x",
        "x * tan(x)",
        "x^2 / cos(x)^2",
        "x * atan(2 * x + 1)^2",
        "(x - 1) * exp(2 * x) / x^2",
        "sqrt(x^3 + 1)",
        "decimal(x)",
        "atan(x)^2",
        "x^2 * atan(x)^2",
    })
    @Timeout(10)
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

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

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.fractions.Fractions;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;

import static org.assertj.core.api.Assertions.*;

class SimplifierTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2 * 3                          | 6",
        "x + 0                          | x",
        "1 * x                          | x",
        "x^1                            | x",
        "x^0                            | 1",
        "x - x                          | 0",
        "2 * x + 3 * x                  | 5 x",
        "x * x                          | x²",
        "x * x^2 / x                    | x²",
        "x / x                          | 1",
        "3 * x - (x + 2 * x)            | 0",
        "2 * x * (x + 1)                | 2 x² + 2 x",
        "(x + 1) * (x + 1)              | (x + 1)²",
        "(2 * x + 2) / (x + 1)^2        | 2 / (x + 1)",
        "(2 * x + 2) / (x + 1)          | 2",
        "(2 * x + 3) / (x + 1)          | 2 x / (x + 1) + 3 / (x + 1)",
        "(x^2 - 1) / (x - 1)            | x + 1",
        "(x - 1) / (x^2 - 1)            | 1 / (x + 1)",
        "(x^2 - 1) / (x^2 - 2 * x + 1)  | x / (x - 1) + 1 / (x - 1)",
        "(x^3 - x) / (x^2 + x)          | x - 1",
        "(x + 1)^2 / (x^2 - 1)          | x / (x - 1) + 1 / (x - 1)",
        "(x^2 + 1) / (x + 1)            | x² / (x + 1) + 1 / (x + 1)",
        "(x^2 - 1) / (2 * x - 2)        | 0.5 x + 0.5",
        "(x^2 - y^2) / (x - y)          | x² / (x - y) - y² / (x - y)",
        "1 + x + x^2                    | x² + x + 1",
        "y * x + x * y                  | 2 x y",
        "-(-x)                          | x",
        "0 - x                          | -x",
        "x - 2 * y                      | x - 2 y",
        "sin(x + 0) * 1                 | sin(x)",
        "ln(exp(x))                     | x",
        "sin(x)^2 + cos(x)^2            | 1",
        "sqr(sin(x)) + sqr(cos(x))      | 1",
        "3 * sin(2 * x)^2 + x + 3 * cos(2 * x)^2 | x + 3",
        "x * sin(x)^2 + x * cos(x)^2    | x",
        "sin(x)^4 + sin(x)^2 * cos(x)^2 | sin(x)²",
        "sin(x)^2 + cos(y)^2            | cos(y)² + sin(x)²",
        "2 * sin(x)^2 + cos(x)^2        | cos(x)² + 2 sin(x)²",
        "cosh(x)^2 - sinh(x)^2          | 1",
        "sinh(x)^2 - cosh(x)^2          | -1",
        "cosh(x)^2 + sinh(x)^2          | cosh(x)² + sinh(x)²",
        "1 / 3                          | 1 / 3",
        "x^2 * 0.5^2                    | 0.25 x²",
        "x^2 * 0.1^2                    | 0.1² x²",
        "-2^2 + x                       | x - 4",
        "(-2)^2 + x                     | x + 4",
        "-x^2                           | -x²",
        "x / 2                          | 0.5 x",
        "pi * r^2 * 2                   | 2 π r²",
        "sqrt(4)                        | 2",
        "sqrt(2) + sqrt(2)              | 2 √2",
    })
    void reals(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(expression.simplify(RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1 / 3 + 1 / 6                  | 0.5",
        "x / 3 + x / 6                  | 0.5 x",
        "x / 3 - x / 3                  | 0",
        "(x^2 - 1) / (3 * x - 3)        | 1/3 x + 1/3",
        "x / 3 + x / 3                  | 2/3 x",
        "(x / 3)^2                      | 1/9 x²",
        "x^2 * x^-3                     | 1 / x",
        "(2 * x)^3                      | 8 x³",
    })
    void fractions(String formula, String expected) {
        Expression<Fraction> expression = AST.formula(formula, Fractions.INSTANCE);
        assertThat(ExpressionFormatter.unicode(expression.simplify(Fractions.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^3                            | 3 x²",
        "2 * x^2 + 3 * x - 5            | 4 x + 3",
        "y * x                          | y",
        "pi * x^2                       | 2 π x",
        "sin(x)                         | cos(x)",
        "cos(x)                         | -sin(x)",
        "sin(2 * x)                     | 2 cos(2 x)",
        "x * sin(x)                     | x cos(x) + sin(x)",
        "exp(x^2)                       | 2 x exp(x²)",
        "exp(-x^2 / 2)                  | -x exp(-0.5 x²)",
        "ln(x)                          | 1 / x",
        "1 / x                          | -1 / x²",
        "sqrt(x)                        | 0.5 / √x",
        "x / (x + 1)                    | 1 / (x + 1)²",
        "1 / (x + 1)^2                  | -2 / (x + 1)³",
        "(x^2 + 1)^3                    | 6 x (x² + 1)²",
        "tan(x)                         | 1 / cos(x)²",
        "x^x                            | ln(x) x^x + x^x",
        "2^x                            | 2^x ln(2)",
    })
    void derivatives(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(expression.derivative("x", RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1 / x + 1 / (x + 1)            | (2 x + 1) / (x (x + 1))",
        "x / (x - 1) + 1 / (x - 1)      | (x + 1) / (x - 1)",
        "1 / (x - 1) - 1 / (x + 1)      | 2 / ((x + 1) (x - 1))",
        "1 / (x - 1) + 1 / (x^2 - 1)    | (x + 2) / (x² - 1)",
        "x + 1 / x                      | (x² + 1) / x",
        "1 / x^2 - 1 / x                | (-x + 1) / x²",
        "(x^2 - 1) / (x - 1)            | x + 1",
        "x / (x + 1) + 1 / (x + 1)      | 1",
        "1 / (x * y) + 1 / x            | (y + 1) / (x y)",
        "sin(x) + 1 / sin(x)            | (sin(x)² + 1) / sin(x)",
        "2                              | 2",
    })
    void together(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        Expression<RealNumber> together = expression.together(RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(together)).isEqualTo(expected);
        Map<String, RealNumber> values = Map.of("x", RealNumber.of(0.7), "y", RealNumber.of(1.3));
        Function<String, Optional<RealNumber>> lookup = name -> Optional.ofNullable(values.get(name));
        assertThat(AST.formula(ExpressionFormatter.formula(together), RealField.INSTANCE, lookup).eval().doubleValue())
            .isCloseTo(AST.formula(formula, RealField.INSTANCE, lookup).eval().doubleValue(), within(1e-9));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(x + 1)^2                      | x² + 2 x + 1",
        "(x + 1) * (x - 1)              | x² - 1",
        "(x + y)^3                      | x³ + 3 x² y + 3 x y² + y³",
        "(x - 1)^2 * (x + 1)            | x³ - x² - x + 1",
        "(x + 1)^2 / x                  | x + 2 + 1 / x",
        "sin(x) * (sin(x) + 1)          | sin(x)² + sin(x)",
    })
    void expand(String formula, String expected) {
        check(formula, AST.formula(formula, RealField.INSTANCE).expand(RealField.INSTANCE), expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 - 1                        | (x + 1) (x - 1)",
        "2 * x^2 - 2                    | 2 (x + 1) (x - 1)",
        "x^3 - x                        | x (x + 1) (x - 1)",
        "x^2 + 2 * x + 1                | (x + 1)²",
        "x^4 - 1                        | (x + 1) (x - 1) (x² + 1)",
        "x^2 + 1                        | x² + 1",
        "6 * x^2 - 5 * x + 1            | (2 x - 1) (3 x - 1)",
        "1 - x^2                        | -(x + 1) (x - 1)",
        "3 * x^2                        | 3 x²",
        "1 / (x^2 - 1)                  | 1 / ((x + 1) (x - 1))",
        "(x^2 - 1) / (x^2 + 2 * x + 1)  | (x - 1) / (x + 1)",
        "1 / x + 1 / (x + 1)            | (2 x + 1) / (x (x + 1))",
        "x^2 - y^2                      | (x + y) (x - y)",
        "x^3 - y^3                      | (x - y) (x² + x y + y²)",
        "x^2 + 2 * x * y + y^2          | (x + y)²",
        "x * y + x + y + 1              | (x + 1) (y + 1)",
        "x^4 - y^2                      | (x² + y) (x² - y)",
        "x^2 * y - y^3                  | y (x + y) (x - y)",
        "x^2 - y^2 + x - y              | (x + y + 1) (x - y)",
        "6 * x^2 + x * y - 2 * y^2      | (2 x - y) (3 x + 2 y)",
        "(x^2 - y^2) / (x - y)          | x + y",
        "(x^2 - y^2) / (x^2 + 2 * x * y + y^2) | (x - y) / (x + y)",
        "sin(x)^2 - cos(x)^2 * y^2      | -(y cos(x) + sin(x)) (y cos(x) - sin(x))",
        "x^2 + y^2                      | x² + y²",
        "2.5 * x^2 - 2.5                | 2.5 (x + 1) (x - 1)",
        "7                              | 7",
    })
    void factor(String formula, String expected) {
        check(formula, AST.formula(formula, RealField.INSTANCE).factor(RealField.INSTANCE), expected);
    }

    /**
     * The numbers it makes itself, like exponents, are exact, also if the configuration would read {@code 3} as
     * {@code 3 ± 0.5}.
     */
    @Test
    void exactWithRoundValueNotation() {
        Expression<RealNumber> derivative = AST.formula("x^3 / 3 - x", RealField.INSTANCE).simplify(RealField.INSTANCE).derivative("x", RealField.INSTANCE);
        String factored = ConfigurationService.withAspect(UncertaintyConfiguration.class,
            c -> c.withNotation(UncertaintyConfiguration.Notation.ROUND_VALUE),
            () -> ExpressionFormatter.unicode(derivative.simplify(RealField.INSTANCE).factor(RealField.INSTANCE))
        );
        assertThat(factored).isEqualTo("(x + 1) (x - 1)");
    }

    /**
     * The derivative has {@code 3} as a factor, because {@code 1/3} of reals is not exact.
     */
    @Test
    void factorOfDerivative() {
        Expression<RealNumber> derivative = AST.formula("x^3 / 3 - x", RealField.INSTANCE).derivative("x", RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(derivative.factor(RealField.INSTANCE))).isEqualTo("(x + 1) (x - 1)");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 / 4 - 1                    | 0.25 (x + 2) (x - 2)",
        "x^2 - 1 / 9                    | 1/9 (3 x + 1) (3 x - 1)",
    })
    void factorFractions(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(AST.formula(formula, Fractions.INSTANCE).factor(Fractions.INSTANCE))).isEqualTo(expected);
    }

    /**
     * The result is as expected, and has the same value.
     */
    private static void check(String formula, Expression<RealNumber> result, String expected) {
        assertThat(ExpressionFormatter.unicode(result)).isEqualTo(expected);
        Map<String, RealNumber> values = Map.of("x", RealNumber.of(0.7), "y", RealNumber.of(1.3));
        Function<String, Optional<RealNumber>> lookup = name -> Optional.ofNullable(values.get(name));
        assertThat(AST.formula(ExpressionFormatter.formula(result), RealField.INSTANCE, lookup).eval().doubleValue())
            .isCloseTo(AST.formula(formula, RealField.INSTANCE, lookup).eval().doubleValue(), within(1e-9));
    }

    /**
     * The derivative has the value of the slope of the expression, at some points, calculated from its values close to
     * them.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^3 - 2 * x",
        "x * sin(x)",
        "exp(x^2) / x",
        "ln(x) * sqrt(x)",
        "x / (x + 1)",
        "tan(x) + cot(x)",
        "asin(x / 2) + acos(x / 3)",
        "sinh(x) * cosh(2 * x)",
        "x^x",
        "2^x * y",
        "abs(x - 1)",
        "1 / (x^2 + 1)",
    })
    void slopes(String formula) {
        double h = 1e-6;
        for (double x : new double[]{0.3, 0.7, 1.4}) {
            Expression<RealNumber> derivative = formula(formula, x).derivative("x", RealField.INSTANCE);
            double slope = (formula(formula, x + h).eval().doubleValue() - formula(formula, x - h).eval().doubleValue()) / (2 * h);
            assertThat(derivative.eval().doubleValue())
                .as("%s at %s: %s", formula, x, ExpressionFormatter.unicode(derivative))
                .isCloseTo(slope, within(1e-5 * Math.max(1, Math.abs(slope))));
        }
    }

    private static Expression<RealNumber> formula(String formula, double x) {
        Map<String, RealNumber> values = Map.of("x", RealNumber.of(x), "y", RealNumber.of(1.7));
        return AST.formula(formula, RealField.INSTANCE, name -> Optional.ofNullable(values.get(name)));
    }

    /**
     * The value of a simplified expression is the same.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2 * x * (x + 1) - x^2",
        "(x + 1) * (x - 1) / (x + 1)",
        "sin(x)^2 + 3 * sin(x)^2",
        "x / y + y / x - x / y",
    })
    void sameValue(String formula) {
        Expression<RealNumber> expression = formula(formula, 0.9);
        assertThat(expression.simplify(RealField.INSTANCE).eval().doubleValue())
            .isCloseTo(expression.eval().doubleValue(), within(1e-9));
    }

    @Test
    void unknownDerivative() {
        assertThatThrownBy(() -> AST.formula("decimal(x)", RealField.INSTANCE).derivative("x", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
    }
}

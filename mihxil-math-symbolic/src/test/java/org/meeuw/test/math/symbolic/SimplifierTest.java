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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.fractions.Fractions;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.symbolic.Differentiator;
import org.meeuw.math.symbolic.Simplifier;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.ADDITION;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.DIVISION;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.MULTIPLICATION;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.EXP;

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
        "(2 * x + 3) / (x + 1)          | (2 x + 3) / (x + 1)",
        "(x^2 - 1) / (x - 1)            | x + 1",
        "(x - 1) / (x^2 - 1)            | 1 / (x + 1)",
        "(x^2 - 1) / (x^2 - 2 * x + 1)  | (x + 1) / (x - 1)",
        "(x^3 - x) / (x^2 + x)          | x - 1",
        "(x + 1)^2 / (x^2 - 1)          | (x + 1) / (x - 1)",
        "(x^2 + 1) / (x + 1)            | (x² + 1) / (x + 1)",
        "(x^2 - 1) / (2 * x - 2)        | x / 2 + 1 / 2",
        "(x^2 - y^2) / (x - y)          | x + y",
        "(x * y + x) / (y + 1)          | x",
        "x + 1 / x                      | x + 1 / x",
        "1 / x + 1 / y                  | (x + y) / (x y)",
        "1 / (x - 1) - 1 / (x + 1)      | 2 / ((x + 1) (x - 1))",
        "sin(1 / x + 1 / y)             | sin((x + y) / (x y))",
        "(2 * x + 1) / (x * (x + 1))    | (2 x + 1) / (x (x + 1))",
        "1 / (x * (x + 1)^2)            | 1 / (x (x + 1)²)",
        "1 / (x^2 - 1)                  | 1 / (x² - 1)",
        "(x^2 + 2 * x + 1) / (x + y)    | (x + 1)² / (x + y)",
        "1 / (x - 1) + 1 / (x + 1)      | 2 x / ((x + 1) (x - 1))",
        "x / y + x^2 / y                | x (x + 1) / y",
        "1 / x^2 - 1 / x                | (1 - x) / x²",
        "x^2 + 2 * x + 1                | x² + 2 x + 1",
        "(x^2 - y^2) / (x^2 + 2 * x * y + y^2) | (x - y) / (x + y)",
        "(x^3 - x * y^2) / (x * y + y^2) | x² / y - x",
        "(x + y)^2 / (x^2 - y^2)        | (x + y) / (x - y)",
        "(x^2 + y^2) / (x + y)          | (x² + y²) / (x + y)",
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
        "x^2 * 0.5^2                    | x² / 4",
        "x^2 * 0.1^2                    | x² / 100",
        "-2^2 + x                       | x - 4",
        "(-2)^2 + x                     | x + 4",
        "-x^2                           | -x²",
        "x / 2                          | x / 2",
        "(x + 1) * 2 / 3                | 2 (x + 1) / 3",
        "(x + 1) / 6 + (x - 1) / 4      | (5 x - 1) / 12",
        "pi * r^2 * 2                   | 2 π r²",
        "sqrt(4)                        | 2",
        "sqrt(2) + sqrt(2)              | 2 √2",
    })
    void reals(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(expression, RealField.INSTANCE))).isEqualTo(expected);
    }

    /**
     * Square roots, with squares taken out of them, and out of denominators, and {@code e} to the power of a logarithm.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sqrt(8)                        ; 2 √2",
        "sqrt(7 + 4 * sqrt(3))          ; √3 + 2",
        "abs(x)^2                       ; x²",
        "abs(x - 1)^4 * abs(x)          ; (x - 1)⁴ |x|",
        "(3 - sqrt(2)) / 7              ; (3 - √2) / 7",
        "-2 * (x - 3) / 7               ; 2 (3 - x) / 7",
        "-(x + 1) / 7                   ; -(x + 1) / 7",
        "ln(2) + ln(3)                  ; ln(6)",
        "x * ln(2) + x * ln(3)          ; x ln(6)",
        "ln(6) - ln(2)                  ; ln(3)",
        "ln(2) - ln(2) + x              ; x",
        "3 * ln(2)                      ; 3 ln(2)",
        "ln(2) - ln(3)                  ; -ln(3 / 2)",
        "2 * ln(2) - ln(3)              ; ln(4 / 3)",
        "-2 * ln(2) - 2 * ln(5)         ; -2 ln(10)",
        "ln(1 / 2) + ln(4)              ; ln(2)",
        "ln(4) / ln(2) - ln(8) / ln(2)  ; -1",
        "ln(8) / ln(2)                  ; 3",
        "ln(9/4) / ln(3/2)              ; 2",
        "ln(4/9) / ln(3/2)              ; -2",
        "3 - ln(9/4) / ln(3/2)          ; 1",
        "abs(e)                         ; e",
        "abs(pi - 4)                    ; 4 - π",
        "sqrt((1 - pi)^2)               ; π - 1",
        "lambertw(2 * ln(2))            ; ln(2)",
        "lambertw(ln(4))                ; ln(2)",
        "x * ln(4) / ln(8)              ; 2 x / 3",
        "ln(6) / ln(2)                  ; ln(6) / ln(2)",
        "lambertw(2 * exp(2))           ; 2",
        "lambertw(e)                    ; 1",
        "lambertw(-1 / e)               ; -1",
        "lambertwm1(-2 * exp(-2))       ; -2",
        "lambertw(1)                    ; W(1)",
        "lambertw(-exp(-1 / 2) / 2)     ; -1 / 2",
        "lambertwm1(-exp(-1 / 2) / 2)   ; W₋₁(-exp(-1 / 2) / 2)",
        "lambertw(exp(1 / 3) / 3)       ; 1 / 3",
        "sqrt(5 - 2 * sqrt(6))          ; √3 - √2",
        "sqrt(2 + sqrt(3))              ; √2 / 2 + √6 / 2",
        "sqrt(1 + sqrt(2))              ; √(√2 + 1)",
        "sqrt(12) / 2                   ; √3",
        "sqrt(1 / 2)                    ; √2 / 2",
        "sqrt(x^2 + 1) + (3 * x + 4) / sqrt(x^2 + 1) + 1 / sqrt(x^2 + 1) ; (x² + 3 x + 6) / √(x² + 1)",
        "1 / sqrt(2)                    ; √2 / 2",
        "sqrt(2) * sqrt(2)              ; 2",
        "sqrt(2) * sqrt(6)              ; 2 √3",
        "sqrt(2)^3                      ; 2 √2",
        "1 / sqrt(2) - sqrt(2) / 2      ; 0",
        "1 / (sqrt(2) - 1)              ; √2 + 1",
        "2 / (3 - sqrt(3))              ; √3 / 3 + 1",
        "sqrt(x) * sqrt(x)              ; x",
        "sqrt(x)^3                      ; x √x",
        "x / sqrt(x)                    ; √x",
        "1 / sqrt(x)                    ; 1 / √x",
        "sqrt(x^2)                      ; |x|",
        "sqrt(x^4)                      ; x²",
        "sqrt(x^3 * y^2)                ; |x| |y| √x",
        "sqrt(8 * x^2)                  ; 2 √2 |x|",
        "sqrt(x^2 + 1)^2                ; x² + 1",
        "(1 + sqrt(2)) * (sqrt(2) - 1)  ; 1",
        "(1 + sqrt(2))^2                ; 2 √2 + 3",
        "1 / (1 + sqrt(3))^2            ; 1 - √3 / 2",
        "1 / (sqrt(2) + sqrt(3))        ; √3 - √2",
        "1 / (sqrt(2) + sqrt(3) + sqrt(5)) ; (3 √2 + 2 √3 - √30) / 12",
        "(1 + pi)^2                     ; (π + 1)²",
        "sqrt(exp(x))                   ; exp(x / 2)",
        "exp(ln(x))                     ; x",
        "exp(2 * ln(x))                 ; x²",
        "exp(-ln(x))                    ; 1 / x",
        "exp(ln(x) / 2)                 ; √x",
        "exp(ln(x) + y)                 ; x exp(y)",
        "exp(x) * exp(ln(y))            ; y exp(x)",
    })
    void roots(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * A sum is written with a positive term first, if it has one; the minus sign is still taken out of an odd function of
     * it by the order of its terms, so that {@code sin(x - y) + sin(y - x)} is {@code 0}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "-x + y                         ; y - x",
        "-x^2 + 1                       ; 1 - x²",
        "-x - y                         ; -x - y",
        "exp(y) / exp(x)                ; exp(y - x)",
        "sin(y - x)                     ; -sin(x - y)",
        "sin(x - y) + sin(y - x)        ; 0",
        "abs(1 - x)                     ; |x - 1|",
    })
    void positiveFirst(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * Roots of numbers other than square roots, as powers {@code 1 / n}, which are written {@code ∛2}: with the
     * {@code n}-th powers taken out, and taken together, and split into roots of lower indices where they can be.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "8^(1 / 3)                      ; 2",
        "16^(1 / 3)                     ; 2 ∛2",
        "2^(4 / 3)                      ; 2 ∛2",
        "2^(2 / 3)                      ; ∛4",
        "(1 / 2)^(1 / 3)                ; ∛4 / 2",
        "2^(1 / 3) * 4^(1 / 3)          ; 2",
        "2^(1 / 3) * 3^(1 / 3)          ; ∛6",
        "2^(1 / 3) * 2^(1 / 3)          ; ∛4",
        "1 / 2^(1 / 3)                  ; ∛4 / 2",
        "4^(1 / 4)                      ; √2",
        "32^(1 / 5) + 2^(1 / 5)         ; ⁵√2 + 2",
        "x * 27^(1 / 3)                 ; 3 x",
        "108^(1 / 6)                    ; √3 ∛2",
        "4^(1 / 3) * 27^(1 / 6)         ; √3 ∛4",
    })
    void nthRoots(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * A power of a negative number that is not an integer is not a real number, as it is calculated: it stays.
     */
    @Test
    void rootOfNegativeNumber() {
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(AST.formula("(-16)^(1 / 3)", RealField.INSTANCE), RealField.INSTANCE)))
            .isEqualTo("∛(-16)");
    }

    /**
     * Logarithms of {@code 1}, of powers of {@code e} times something, and of square roots.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "ln(1)                          ; 0",
        "ln(e * x)                      ; ln(x) + 1",
        "ln(1 / e)                      ; -1",
        "ln(1 / 3)                      ; -ln(3)",
        "ln(1 / 2) + ln(2)              ; 0",
        "3^(ln(2) / ln(3))              ; 2",
        "2^(ln(5) / ln(2) + 1)          ; 10",
        "2^(x / ln(2))                  ; exp(x)",
        "ln(x / e)                      ; ln(x) - 1",
        "ln(e^2 * x^3)                  ; ln(x³) + 2",
        "ln(sqrt(x))                    ; ln(x) / 2",
        "ln(sqrt(e))                    ; 1 / 2",
        "ln(2 * x)                      ; ln(2 x)",
        "ln(x * y)                      ; ln(x y)",
    })
    void logarithms(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * Trigonometric functions of multiples of {@code π / 12}, periods and multiples of {@code π / 2} taken from their
     * arguments, and even and odd functions of a negative argument.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sin(0)                         ; 0",
        "cos(0)                         ; 1",
        "sin(pi)                        ; 0",
        "cos(pi)                        ; -1",
        "sin(pi / 2)                    ; 1",
        "sin(pi / 4)                    ; √2 / 2",
        "sin(-pi / 4)                   ; -√2 / 2",
        "2 * sin(pi / 6)                ; 1",
        "cos(pi / 3)                    ; 1 / 2",
        "cos(-2 * pi / 3)               ; -1 / 2",
        "sin(7 * pi / 3)                ; √3 / 2",
        "sin(3 * pi / 2)                ; -1",
        "cos(pi / 4)^2                  ; 1 / 2",
        "tan(pi / 4)                    ; 1",
        "tan(5 * pi / 6)                ; -√3 / 3",
        "cot(pi / 3)                    ; √3 / 3",
        "tan(pi / 12)                   ; 2 - √3",
        "cos(5 * pi / 12)               ; √6 / 4 - √2 / 4",
        "tan(pi / 2)                    ; tan(π / 2)",
        "sin(pi / 5)                    ; sin(π / 5)",
        "sin(11 * pi / 5)               ; sin(π / 5)",
        "cos(9 * pi / 5)                ; cos(π / 5)",
        "sin(x + 2 * pi)                ; sin(x)",
        "cos(x - 3 * pi)                ; -cos(x)",
        "sin(pi - x)                    ; sin(x)",
        "cos(x + pi / 2)                ; -sin(x)",
        "tan(x + pi)                    ; tan(x)",
        "tan(x + pi / 2)                ; -cot(x)",
        "sin(pi / 3 - x)                ; -sin(x - π / 3)",
        "sin(2 * x + pi / 3)            ; sin(2 x + π / 3)",
        "sin(-x)                        ; -sin(x)",
        "sin(-x) + sin(x)               ; 0",
        "cos(-x)                        ; cos(x)",
        "sin(x)^2 + cos(-x)^2           ; 1",
        "sin(y - x)                     ; -sin(x - y)",
        "sinh(-x)                       ; -sinh(x)",
        "cosh(-x)                       ; cosh(x)",
        "atan(-x)                       ; -atan(x)",
        "abs(-x)                        ; |x|",
        "abs(1 - x)                     ; |x - 1|",
    })
    void trigonometric(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * Powers of the same base in a term as one power, with the sum of their exponents.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "exp(x) * exp(y)                ; exp(x + y)",
        "exp(x)^2                       ; exp(2 x)",
        "exp(x) / exp(y)                ; exp(x - y)",
        "exp(x) * exp(-x)               ; 1",
        "x * exp(x) * exp(-x) + 1       ; x + 1",
        "exp(2 * x) * exp(x)            ; exp(3 x)",
        "exp(x + 1) * exp(-1)           ; exp(x)",
        "e^x * e^y                      ; exp(x + y)",
        "exp(0)                         ; 1",
        "exp(1)                         ; e",
        "exp(2)                         ; e²",
        "exp(-1)                        ; 1 / e",
        "e * exp(x)                     ; exp(x + 1)",
        "ln(e)                          ; 1",
        "ln(exp(3))                     ; 3",
        "ln(e^2)                        ; 2",
        "x^y * x^x                      ; x^(x + y)",
        "x^y * x                        ; x^(y + 1)",
        "x^y / x                        ; x^(y - 1)",
        "x^2 * x^y                      ; x^(y + 2)",
        "(x^y)^2                        ; x^(2 y)",
        "(x^2)^y                        ; (x²)^y",
        "x^y / x^y                      ; 1",
        "2^x * 2^y                      ; 2^(x + y)",
        "2 * 2^x                        ; 2 · 2^x",
        "x^(1 / 2)                      ; √x",
        "x^(3 / 2)                      ; x √x",
        "x^(-1 / 2)                     ; 1 / √x",
    })
    void powers(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * Fractions of integers stay exact, also of real numbers, of which a number like {@code 2.2} is not: they are
     * calculated with the integers.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "11 * pi / 5                    ; 11 π / 5",
        "x / 5 + 11 * x / 5             ; 12 x / 5",
        "12 / 5 + 13 / 5                ; 5",
        "x / 6 + x / 3                  ; x / 2",
        "3 * x / 15                     ; x / 5",
        "(11 * x / 5)^2                 ; 121 x² / 25",
        "0.1 + 0.2                      ; 3 / 10",
    })
    void exactFractions(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * Of complex numbers, sums with coefficients {@code a + b i} are factored too, with {@code i} in the factors.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "(-(i/2) * sqrt(3) * 2^(1/3) - 2^(1/3)/2) / 3 ; -(i √3 + 1) ∛2 / 6",
        "(i * sqrt(3) * a + a) / 6                    ; a (i √3 + 1) / 6",
        "(2 * i * x + 2 * i) / (x + 1)                ; 2 i",
    })
    void complexFactors(String formula, String expected) {
        checkComplex(formula, expected);
    }

    /**
     * Of complex numbers, the square root of a negative real number is the principal one, {@code √(-c) = i √c}, also
     * if it is not rational.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sqrt(-8)          ; 2i √2",
        "sqrt(1 - pi)      ; i √(π - 1)",
        "sqrt(-2 * e)      ; i √(2 e)",
        "sqrt(2 * e)       ; √(2 e)",
    })
    void complexRootsOfNegativeNumbers(String formula, String expected) {
        checkComplex(formula, expected);
    }

    /**
     * Of complex numbers, fractions of numbers with rational parts and integers are in lowest terms, like the solutions
     * of quadratic equations.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "2 - 4i   ; 10 ; (1 - 2i) / 5 ; (1 - 2i) x / 5",
        "6 + 3i   ; 9  ; (2 + i) / 3  ; (2 + i) x / 3",
        "3 + 0.5i ; 6  ; (6 + i) / 12 ; (6 + i) x / 12",
        "2 + 4i   ; 2  ; 1 + 2i       ; (1 + 2i) x",
        "1 + 2i   ; 5  ; (1 + 2i) / 5 ; (1 + 2i) x / 5",
    })
    void complexFractions(String numerator, String denominator, String expected, String expectedTimesX) {
        ComplexNumbers field = ComplexNumbers.INSTANCE;
        Expression<ComplexNumber> fraction = new BinaryOperation<>(DIVISION, new Value<>(field.fromString(numerator)), new Value<>(field.fromString(denominator)));
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(fraction, field))).isEqualTo(expected);
        Expression<ComplexNumber> times = new BinaryOperation<>(MULTIPLICATION, fraction, new Variable<>("x", () -> field.one()));
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(times, field))).isEqualTo(expectedTimesX);
    }

    /**
     * Of complex numbers, the exponential has the period {@code 2 π i}: {@code exp(a + b π i)}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "1  ; 2     ; e",
        "8  ; 2     ; e⁸",
        "0  ; 1     ; -1",
        "1  ; -1/2  ; -i e",
        "0  ; 5/2   ; i",
        "0  ; 7/4   ; exp(-i π / 4)",
    })
    void imaginaryPeriod(String a, String b, String expected) {
        ComplexNumbers field = ComplexNumbers.INSTANCE;
        Expression<ComplexNumber> bPiI = new BinaryOperation<>(MULTIPLICATION,
            new BinaryOperation<>(MULTIPLICATION, AST.formula(b, field), new Variable<>("pi", field::pi)), new Value<>(field.i()));
        Expression<ComplexNumber> exp = new UnaryOperation<>(EXP, new BinaryOperation<>(ADDITION, AST.formula(a, field), bPiI));
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(exp, field))).isEqualTo(expected);
    }

    private static void checkComplex(String formula, String expected) {
        Expression<ComplexNumber> simplified = Simplifier.simplify(AST.formula(formula, ComplexNumbers.INSTANCE), ComplexNumbers.INSTANCE);
        assertThat(ExpressionFormatter.unicode(simplified)).isEqualTo(expected);
    }

    /**
     * Quotients of sines and cosines as tangents, products of them as multiple angles, and inverse trigonometric
     * functions of known values.
     */
    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sin(x) / cos(x)                ; tan(x)",
        "cos(x) / sin(x)                ; cot(x)",
        "1 / tan(x)                     ; cot(x)",
        "tan(x) * cos(x)                ; sin(x)",
        "tan(x) * cot(x)                ; 1",
        "sin(x)^2 / cos(x)              ; sin(x) tan(x)",
        "2 * sin(x) * cos(x)            ; sin(2 x)",
        "x * sin(x) * cos(x)            ; x sin(2 x) / 2",
        "sin(x)^2 * cos(x)^2            ; sin(2 x)² / 4",
        "cos(x)^2 - sin(x)^2            ; cos(2 x)",
        "sin(x)^4 - cos(x)^4            ; -cos(2 x)",
        "sin(x)^4 + cos(x)^4            ; cos(4 x) / 4 + 3 / 4",
        "sin(x)^6 + cos(x)^6            ; 3 cos(4 x) / 8 + 5 / 8",
        "sin(x)^4                       ; sin(x)⁴",
        "cos(x)^4 + 2 * cos(x)^2        ; cos(x)⁴ + 2 cos(x)²",
        "sin(x)^4 + 2 * sin(x)^2 * cos(x)^2 + cos(x)^4 ; 1",
        "2 * sin(x)^2 - 1               ; -cos(2 x)",
        "2 * cos(x)^2 - 1               ; cos(2 x)",
        "x * cos(x)^2 - x / 2           ; x cos(2 x) / 2",
        "1 - sin(x)^2                   ; cos(x)²",
        "cos(x)^3 + cos(x) * sin(x)^2   ; cos(x)",
        "cos(x)^2 - sin(x)^2 + sin(x)^2 ; cos(x)²",
        "sin(x)^4 + sin(x)^2 * cos(x)^2 ; sin(x)²",
        "sin(2 * x) / 2 - sin(x) * cos(x) ; 0",
        "asin(1 / 2)                    ; π / 6",
        "asin(-sqrt(3) / 2)             ; -π / 3",
        "asin(sqrt(2) / 2)              ; π / 4",
        "acos(0)                        ; π / 2",
        "acos(-1)                       ; π",
        "acos(-1 / 2)                   ; 2 π / 3",
        "atan(1)                        ; π / 4",
        "atan(sqrt(3))                  ; π / 3",
        "atan(2 - sqrt(3))              ; π / 12",
        "asin(1 / 3)                    ; asin(1 / 3)",
    })
    void trigonometricIdentities(String formula, String expected) {
        check(formula, Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sin(2 * x)                     ; 2 cos(x) sin(x)",
        "cos(2 * x)                     ; cos(x)² - sin(x)²",
        "sin(x + y)                     ; cos(x) sin(y) + cos(y) sin(x)",
        "cos(x - y)                     ; cos(x) cos(y) + sin(x) sin(y)",
        "sin(3 * x)                     ; 3 cos(x)² sin(x) - sin(x)³",
        "x * sin(2 * x)                 ; 2 x cos(x) sin(x)",
    })
    void trigExpand(String formula, String expected) {
        check(formula, Simplifier.trigExpand(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "sin(x)^2                       ; 1 / 2 - cos(2 x) / 2",
        "cos(x)^2                       ; cos(2 x) / 2 + 1 / 2",
        "sin(x) * cos(x)                ; sin(2 x) / 2",
        "sin(x)^3                       ; 3 sin(x) / 4 - sin(3 x) / 4",
        "sin(x) * sin(y)                ; cos(x - y) / 2 - cos(x + y) / 2",
        "sin(x)^2 * cos(x)^2            ; 1 / 8 - cos(4 x) / 8",
        "x * sin(x)^2                   ; x / 2 - x cos(2 x) / 2",
    })
    void trigReduce(String formula, String expected) {
        check(formula, Simplifier.trigReduce(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * The values of the trigonometric functions of the multiples of {@code π / 12} that are calculated are their values.
     */
    @Test
    void trigonometricValues() {
        for (String function : List.of("sin", "cos", "tan", "cot")) {
            for (int m = -30; m <= 30; m++) {
                String formula = function + "(" + m + " * pi / 12)";
                Expression<RealNumber> simplified = Simplifier.simplify(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE);
                if (!ExpressionFormatter.unicode(simplified).contains(function)) {
                    double angle = m * Math.PI / 12;
                    double expected = switch (function) {
                        case "sin" -> Math.sin(angle);
                        case "cos" -> Math.cos(angle);
                        case "tan" -> Math.tan(angle);
                        default -> 1 / Math.tan(angle);
                    };
                    assertThat(simplified.eval().doubleValue())
                        .as("%s = %s", formula, ExpressionFormatter.unicode(simplified))
                        .isCloseTo(expected, within(1e-9));
                } else {
                    // only where it has no value
                    assertThat(function).as(formula).isIn("tan", "cot");
                    assertThat(Math.floorMod(m, 12)).as(formula).isEqualTo(function.equals("tan") ? 6 : 0);
                }
            }
        }
    }

    /**
     * {@code √(x²) = |x|}, also if {@code x} is negative.
     */
    @Test
    void rootOfSquare() {
        Expression<RealNumber> simplified = Simplifier.simplify(AST.formula("sqrt(x^2 * y^4)", RealField.INSTANCE), RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(simplified)).isEqualTo("y² |x|");
        Map<String, RealNumber> values = Map.of("x", RealNumber.of(-3), "y", RealNumber.of(-2));
        assertThat(AST.formula(ExpressionFormatter.formula(simplified), RealField.INSTANCE, name -> Optional.ofNullable(values.get(name))).eval().doubleValue())
            .isEqualTo(12);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1 / 3 + 1 / 6                  | 1 / 2",
        "x / 3 + x / 6                  | x / 2",
        "x / 3 - x / 3                  | 0",
        "(x^2 - 1) / (3 * x - 3)        | x / 3 + 1 / 3",
        "x / 3 + x / 3                  | 2 x / 3",
        "(x / 3)^2                      | x² / 9",
        "x^2 * x^-3                     | 1 / x",
        "(2 * x)^3                      | 8 x³",
    })
    void fractions(String formula, String expected) {
        Expression<Fraction> expression = AST.formula(formula, Fractions.INSTANCE);
        assertThat(ExpressionFormatter.unicode(Simplifier.simplify(expression, Fractions.INSTANCE))).isEqualTo(expected);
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
        "exp(-x^2 / 2)                  | -x exp(-x² / 2)",
        "ln(x)                          | 1 / x",
        "1 / x                          | -1 / x²",
        "sqrt(x)                        | 1 / (2 √x)",
        "x / (x + 1)                    | 1 / (x + 1)²",
        "1 / (x + 1)^2                  | -2 / (x + 1)³",
        "(x^2 + 1)^3                    | 6 x (x² + 1)²",
        "tan(x)                         | 1 / cos(x)²",
        "x^x                            | ln(x) x^x + x^x",
        "2^x                            | 2^x ln(2)",
        "lambertw(x)                    | W(x) / (x (W(x) + 1))",
    })
    void derivatives(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(Differentiator.derivative(expression, "x", RealField.INSTANCE))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "1 / x + 1 / (x + 1)            | (2 x + 1) / (x (x + 1))",
        "x / (x - 1) + 1 / (x - 1)      | (x + 1) / (x - 1)",
        "1 / (x - 1) - 1 / (x + 1)      | 2 / ((x + 1) (x - 1))",
        "1 / (x - 1) + 1 / (x^2 - 1)    | (x + 2) / (x² - 1)",
        "x + 1 / x                      | (x² + 1) / x",
        "1 / x^2 - 1 / x                | (1 - x) / x²",
        "(x^2 - 1) / (x - 1)            | x + 1",
        "x / (x + 1) + 1 / (x + 1)      | 1",
        "1 / (x * y) + 1 / x            | (y + 1) / (x y)",
        "sin(x) + 1 / sin(x)            | (sin(x)² + 1) / sin(x)",
        "1 / (1 + 1 / x)                | x / (x + 1)",
        "1 / (x - 1 / x) / x            | 1 / (x² - 1)",
        "2 / ((1 + (1 - x^2) / (1 + x^2)) * (1 + x^2)) | 1",
        "2                              | 2",
    })
    void together(String formula, String expected) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        Expression<RealNumber> together = Simplifier.together(expression, RealField.INSTANCE);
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
        check(formula, Simplifier.expand(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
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
        "x^4 + 2 * x^2 + 1              | (x² + 1)²",
        "x^4 + 4                        | (x² + 2 x + 2) (x² - 2 x + 2)",
        "x^4 + 1                        | x⁴ + 1",
        "x^4 - 10 * x^2 + 1             | x⁴ - 10 x² + 1",
        "x^5 - x - 1                    | x⁵ - x - 1",
        "x^8 - 1                        | (x + 1) (x - 1) (x² + 1) (x⁴ + 1)",
        "x^5 + x^4 + 1                  | (x² + x + 1) (x³ - x + 1)",
        // Knuth's example of a pseudo-remainder sequence with growing coefficients
        "(x^8 + x^6 - 3 * x^4 - 3 * x^3 + 8 * x^2 + 2 * x - 5)^2 * (3 * x^6 + 5 * x^4 - 4 * x^2 - 9 * x + 21) | (3 x⁶ + 5 x⁴ - 4 x² - 9 x + 21) (x⁸ + x⁶ - 3 x⁴ - 3 x³ + 8 x² + 2 x - 5)²",
        "(x^2 + 3) * (x^4 + x + 1) * (x^2 - 2) | (x² + 3) (x² - 2) (x⁴ + x + 1)",
        "4 * x^4 + 1                    | (2 x² + 2 x + 1) (2 x² - 2 x + 1)",
        "(x^2 + y^2 + 1) * (x^2 - y^2 + 2) | (x² + y² + 1) (x² - y² + 2)",
        "x^4 + 4 * y^4                  | (x² + 2 x y + 2 y²) (x² - 2 x y + 2 y²)",
        "x^6 - 2 * x^3 + 1              | (x - 1)² (x² + x + 1)²",
        "(x^4 + 4)^2 * (x - 1)          | (x - 1) (x² + 2 x + 2)² (x² - 2 x + 2)²",
        "(x^2 + y^2 + 1)^2              | (x² + y² + 1)²",
        "(x^2 + y^2 + 1)^3 * (x - y)^2  | (x - y)² (x² + y² + 1)³",
        "(x^2 + y)^2 * (y^2 + 1)        | (x² + y)² (y² + 1)",
        "2.5 * x^2 - 2.5                | 5 (x + 1) (x - 1) / 2",
        "7                              | 7",
    })
    void factor(String formula, String expected) {
        check(formula, Simplifier.factor(AST.formula(formula, RealField.INSTANCE), RealField.INSTANCE), expected);
    }

    /**
     * The numbers it makes itself, like exponents, are exact, also if the configuration would read {@code 3} as
     * {@code 3 ± 0.5}.
     */
    @Test
    void exactWithRoundValueNotation() {
        Expression<RealNumber> derivative = Differentiator.derivative(Simplifier.simplify(AST.formula("x^3 / 3 - x", RealField.INSTANCE), RealField.INSTANCE), "x", RealField.INSTANCE);
        String factored = ConfigurationService.withAspect(UncertaintyConfiguration.class,
            c -> c.withNotation(UncertaintyConfiguration.Notation.ROUND_VALUE),
            () -> ExpressionFormatter.unicode(Simplifier.factor(Simplifier.simplify(derivative, RealField.INSTANCE), RealField.INSTANCE))
        );
        assertThat(factored).isEqualTo("(x + 1) (x - 1)");
    }

    /**
     * The derivative has {@code 3} as a factor, because {@code 1/3} of reals is not exact.
     */
    @Test
    void factorOfDerivative() {
        Expression<RealNumber> derivative = Differentiator.derivative(AST.formula("x^3 / 3 - x", RealField.INSTANCE), "x", RealField.INSTANCE);
        assertThat(ExpressionFormatter.unicode(Simplifier.factor(derivative, RealField.INSTANCE))).isEqualTo("(x + 1) (x - 1)");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 / 4 - 1                    | (x + 2) (x - 2) / 4",
        "x^2 - 1 / 9                    | (3 x + 1) (3 x - 1) / 9",
    })
    void factorFractions(String formula, String expected) {
        assertThat(ExpressionFormatter.unicode(Simplifier.factor(AST.formula(formula, Fractions.INSTANCE), Fractions.INSTANCE))).isEqualTo(expected);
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
     * What it makes can be written as a formula that is parsed back, see {@link ExpressionFormatter#formula(Expression)}.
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
    })
    void formulaIsParsedBack(String formula) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        for (Expression<RealNumber> e : List.of(Simplifier.simplify(expression, RealField.INSTANCE), Differentiator.derivative(expression, "x", RealField.INSTANCE))) {
            String written = ExpressionFormatter.formula(e);
            assertThat(AST.formula(written, RealField.INSTANCE))
                .as("%s -> %s", ExpressionFormatter.unicode(e), written)
                .isEqualTo(e);
        }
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
            Expression<RealNumber> derivative = Differentiator.derivative(formula(formula, x), "x", RealField.INSTANCE);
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
        assertThat(Simplifier.simplify(expression, RealField.INSTANCE).eval().doubleValue())
            .isCloseTo(expression.eval().doubleValue(), within(1e-9));
    }

    @Test
    void unknownDerivative() {
        assertThatThrownBy(() -> Differentiator.derivative(AST.formula("decimal(x)", RealField.INSTANCE), "x", RealField.INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
    }
}

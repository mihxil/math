/*
 *  Copyright 2027 Michiel Meeuwissen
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

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.BasicAlgebraicBinaryOperator;
import org.meeuw.math.symbolic.AlgebraicNumbers;
import org.meeuw.math.symbolic.Simplifier;
import org.meeuw.math.symbolic.Solver;

import static org.assertj.core.api.Assertions.*;

class SolverTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 = 5                   | {x = -√5, x = √5}",
        "x^2 + 1 = 0               | {}",
        "x^2 = -sqrt(17) / 2 - 1 / 2 | {}",
        "x^2 = sqrt(2) - 1         | {x = -√(√2 - 1), x = √(√2 - 1)}",
        "x^2 - 2 * x - 3 = 0       | {x = -1, x = 3}",
        "sinh(x) = 12/5            | {x = ln(5)}",
        "x^2 = 2 * x - 1           | {x = 1}",
        "2 * x + 1 = 4             | {x = 3 / 2}",
        "1 / x = 2                 | {x = 1 / 2}",
        "x^3 = -2                  | {x = -∛2}",
        "3 * x^3 = 2               | {x = ∛18 / 3}",
        "x^4 = 16                  | {x = -2, x = 2}",
        "x^3 = x                   | {x = -1, x = 0, x = 1}",
        "x^2 + x = 1               | {x = -√5 / 2 - 1 / 2, x = √5 / 2 - 1 / 2}",
        "x / (x - 1) = 1 / (x - 1) | {}",
        "(x^2 - 1) / (x - 1) = 0   | {x = -1}",
        "x^4 - 5 * x^2 + 6 = 0     | {x = -√3, x = -√2, x = √2, x = √3}",
        "x^4 - 10 * x^2 + 1 = 0    | {x = -√2 - √3, x = √2 - √3, x = √3 - √2, x = √2 + √3}",
        "x^4 - 2 * x^2 - 1 = 0     | {x = -√(√2 + 1), x = √(√2 + 1)}",
        "x^6 - 9 * x^3 + 8 = 0     | {x = 1, x = 2}",
        "x^3 - 3 * x + 1 = 0       | {x = 2 cos(8 π / 9), x = 2 cos(4 π / 9), x = 2 cos(2 π / 9)}",
        "x^3 + x + 1 = 0           | {x = ∛(√93 / 18 - 1 / 2) - ∛(√93 / 18 + 1 / 2)}",
        "x^3 - 2 * x - 5 = 0       | {x = ∛(5 / 2 - √1929 / 18) + ∛(√1929 / 18 + 5 / 2)}",
        "x^3 - 6 * x^2 + 11 * x - 7 = 0 | {x = ∛(1 / 2 - √69 / 18) + ∛(√69 / 18 + 1 / 2) + 2}",
    })
    void real(String equation, String expected) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        List<Equation<RealNumber>> solutions = Solver.solve(parsed, RealField.INSTANCE).equations();
        assertThat(ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (Equation<RealNumber> solution : solutions) {
            RealNumber x = solution.right().eval();
            RealNumber left = Simplifier.substitute(parsed.left(), "x", new Value<>(x)).eval();
            RealNumber right = Simplifier.substitute(parsed.right(), "x", new Value<>(x)).eval();
            assertThat(left.doubleValue()).as(solution.toString()).isCloseTo(right.doubleValue(), within(1e-9));
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 = 5      | {x = -√5, x = √5}",
        "x^2 + 1 = 0  | {x = -i, x = i}",
        "x^4 = 16     | {x = -2, x = -2i, x = 2i, x = 2}",
        "x^4 + 4 * x^3 + 6 * x^2 + 4 * x + 5 = 0 | {x = -2 - i, x = -2 + i, x = -i, x = i}",
        // the exponents 1/3 are evaluated with exact cube roots
        "(x + 7)^(1/3) = x + 1        | {x = 1}",
        "(x - 1)^(1/3) = x - 1        | {x = 1, x = 2}",
    })
    void algebraic(String equation, String expected) {
        ComplexAlgebraicNumbers field = ComplexAlgebraicNumbers.INSTANCE;
        Equation<ComplexAlgebraicNumber> parsed = AST.equation(equation, field)
            .map(e -> Simplifier.substitute(e, "i", new Value<>(field.i())));
        List<Equation<ComplexAlgebraicNumber>> solutions = Solver.solve(parsed, field).equations();
        assertThat(ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (Equation<ComplexAlgebraicNumber> solution : solutions) {
            // exactly
            ComplexAlgebraicNumber x = solution.right().eval();
            assertThat(Simplifier.substitute(parsed.left(), "x", new Value<>(x)).eval())
                .as(solution.toString())
                .isEqualTo(Simplifier.substitute(parsed.right(), "x", new Value<>(x)).eval());
        }
    }

    /**
     * An algebraic number that is a sum, as a factor of a product, is written in parentheses: as it is, not as an
     * expression, like the solutions of {@code x⁹ = 5} are.
     */
    @Test
    void algebraicSumsAsFactors() {
        ComplexAlgebraicNumbers field = ComplexAlgebraicNumbers.INSTANCE;
        List<Equation<ComplexAlgebraicNumber>> solutions = Solver.solve(AST.equation("x^9 = 5", field), field).equations();
        String written = ExpressionFormatter.format(solutions, List.of(), ExpressionFormatter.Style.UNICODE);
        assertThat(written).contains("x = -(¹⁄₂·⁹√5 + ¹⁄₂·⁹√5·√3i) ∛(-¹⁄₂ - ¹⁄₂·√3i)");
        assertThat(written).doesNotContain("√3i ∛");
    }

    /**
     * Cubics with three real zeros, that can't be written with real roots (the casus irreducibilis), and quartics of
     * which the resolvent cubic is such a cubic, with cube roots of complex numbers, checked numerically. And a power
     * with a fractional exponent, of which only the principal value counts. And square roots of complex numbers in a
     * field of a large degree, which are not calculated exactly, like those of the roots of {@code t³ + t - 1} for
     * {@code x⁶ + x² - 1}. And all {@code n} zeros of {@code xⁿ = c}, as {@link Root}s if the {@code n}-th roots of unity
     * can't be written with roots.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^3 - 3 * x + 1 = 0           | 3 | {x = -(1 / 2 - √3 i / 2) ∛(-1 / 2 + √3 i / 2) - (1 / 2 + √3 i / 2) ∛(-1 / 2 - √3 i / 2), x = -(1 / 2 + √3 i / 2) ∛(-1 / 2 + √3 i / 2) - (1 / 2 - √3 i / 2) ∛(-1 / 2 - √3 i / 2), x = ∛(-1 / 2 + √3 i / 2) + ∛(-1 / 2 - √3 i / 2)}",
        "2 * x^3 - 3 * x^2 - 3 * x + 1 = 0 | 3 |",
        "x^4 + x + 1 = 0               | 4 |",
        "x^4 - 4 * x^2 + x + 1 = 0     | 4 |",
        "x^4 - 4 * x + 2 = 0           | 4 |",
        "x^(2/3) = 4                   | 1 | {x = 8}",
        "x^6 + x^2 - 1 = 0             | 6 |",
        "x^5 = 3                       | 5 |",
        "x^5 = -3                      | 5 |",
        "x^6 = 3                       | 6 | {x = -⁶√3, x = -⁶√3 / 2 - ∛9 i / 2, x = -⁶√3 / 2 + ∛9 i / 2, x = ⁶√3 / 2 - ∛9 i / 2, x = ⁶√3 / 2 + ∛9 i / 2, x = ⁶√3}",
        "x^6 = -3                      | 6 |",
        "x^7 = 3                       | 7 |",
        "x^7 = 3 * x^2                 | 6 |",
        "x^9 = 5                       | 9 |",
    })
    void algebraicWithComplexCubeRoots(String equation, int count, String expected) {
        ComplexAlgebraicNumbers field = ComplexAlgebraicNumbers.INSTANCE;
        Equation<ComplexAlgebraicNumber> parsed = AST.equation(equation, field)
            .map(e -> Simplifier.substitute(e, "i", new Value<>(field.i())));
        List<Equation<ComplexAlgebraicNumber>> solutions = Solver.solve(parsed, field).equations();
        if (expected != null) {
            assertThat(written(equation, field)).isEqualTo(expected);
        }
        assertThat(solutions).hasSize(count);
        for (Equation<ComplexAlgebraicNumber> solution : solutions) {
            Expression<ComplexAlgebraicNumber> difference = Simplifier.substitute(
                new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", solution.right());
            ComplexNumber value = Simplifier.approximation(difference).orElseThrow();
            assertThat(value.abs().doubleValue()).as(solution.toString()).isCloseTo(0, within(1e-9));
        }
    }

    @Test
    void variable() {
        Equation<RealNumber> equation = AST.equation("a * x^2 = 4 * a", RealField.INSTANCE);
        assertThatThrownBy(() -> Solver.solve(equation, RealField.INSTANCE)).isInstanceOf(IllegalArgumentException.class);
        Equation<RealNumber> withA = equation.map(e -> Simplifier.substitute(e, "a", new Value<>(DoubleElement.exactly(3))));
        assertThat(ExpressionFormatter.format(Solver.solve(withA, "x", RealField.INSTANCE).equations(), ExpressionFormatter.Style.UNICODE))
            .isEqualTo("{x = -2, x = 2}");
    }

    /**
     * With other variables as coefficients, whatever their signs: so also of real numbers there are two square roots.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "real      | a * x^2 - b = 0         | {x = -√(b / a), x = √(b / a)}",
        "real      | a * x^2 + b * x + c = 0 | {x = -(b + √(b² - 4 a c)) / (2 a), x = (√(b² - 4 a c) - b) / (2 a)}",
        "real      | a * x + b = c           | {x = (c - b) / a}",
        "real      | x^2 = y                 | {x = -√y, x = √y}",
        "real      | x^3 = a                 | {x = ∛a}",
        "real      | x^4 = a                 | {x = -∜a, x = ∜a}",
        "real      | a * x^2 = 4 * a         | {x = -2, x = 2}",
        "real      | x^2 + 2 * y * x + y^2 = 0 | {x = -y}",
        "algebraic | x^3 = a                 | {x = -(1 / 2 + √3 i / 2) ∛a, x = -(1 / 2 - √3 i / 2) ∛a, x = ∛a}",
        "algebraic | x^2 + y^2 = 0           | {x = i y, x = -i y}",
        "algebraic | sqrt(x + 2) = x         | {x = 2}",
        "algebraic | sqrt(x + 1) = x - 1     | {x = 3}",
        "algebraic | sqrt(x) = -2            | {}",
        "real      | sqrt(x + 2) = x         | {x = 2}",
        "real      | sqrt(x + a) = x         | {x = 1 / 2 - √(4 a + 1) / 2, x = √(4 a + 1) / 2 + 1 / 2}",
        "real      | a * x^2 + 2 * b * x + c = 0 | {x = -(b + √(b² - a c)) / a, x = (√(b² - a c) - b) / a}",
    })
    void withVariables(String field, String equation, String expected) {
        assertThat(field.equals("real") ? written(equation, RealField.INSTANCE) : written(equation, ComplexAlgebraicNumbers.INSTANCE))
            .isEqualTo(expected);
    }

    /**
     * Of complex numbers, all solutions, also those that are not real, and no others: of exponentials with the periods
     * {@code 2 π i n}, and of logarithms only those for which the principal values agree.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 = x                         | {x = 0, x = 1}",
        "x^3 = x                         | {x = -1, x = 0, x = 1}",
        "ln(x) + ln(x + 3) = ln(10)      | {x = 2}",
        "ln(x) * ln(x - 1) = 0           | {x = 2}",
        "exp(x) = 2                      | {x = ln(2) + 2i π n}",
        "exp(x) = -1                     | {x = i π + 2i π n}",
        "exp(x) = 0                      | {}",
        "exp(2 * x) - 3 * exp(x) + 2 = 0 | {x = ln(2) + 2i π n, x = 2i π n}",
        "x^2 * exp(x) = exp(x)           | {x = -1, x = 1}",
        "2^x = 8                         | {x = 3 + 2i π n / ln(2)}",
        "exp(x) = 25                     | {x = ln(25) + 2i π n}",
        "5^(x^2 - 3*x) = 1/25            | {x = 3 / 2 + √(8i π n ln(5) + ln(5)²) / (2 ln(5)), x = 3 / 2 - √(8i π n ln(5) + ln(5)²) / (2 ln(5))}",
        "4^x - 2^x = 2                   | {x = 1 + 2i π n / ln(2), x = i π / ln(2) + 2i π n / ln(2)}",
        "2^x = 3^(x - 1)                 | {x = ln(3) / ln(3 / 2) + 2i π n / ln(3 / 2)}",
        "cosh(x) = 2                     | {x = -ln(2 - √3) + 2i π n, x = -ln(√3 + 2) + 2i π n}",
        "cosh(x) = 5/3                   | {x = ln(3) + 2i π n, x = -ln(3) + 2i π n}",
        "cos(x) = -1                     | {x = π + 2 π n}",
        "x^6 - 2 * x^3 - 1 = 0           | {x = -∛(√2 - 1), x = -i √3 ∛(√2 + 1) / 2 - ∛(√2 + 1) / 2, x = i √3 ∛(√2 + 1) / 2 - ∛(√2 + 1) / 2, x = ∛(√2 - 1) / 2 - i √3 ∛(√2 - 1) / 2, x = i √3 ∛(√2 - 1) / 2 + ∛(√2 - 1) / 2, x = ∛(√2 + 1)}",
        "x^(2 / 3) = 4                   | {x = 8}",
        "x^(1/3) + x^(2/3) = 6           | {x = 8}",
        "x^(3/2) - 5*x^(3/4) + 4 = 0     | {x = 1, x = 4 ∛4}",
        "4^x + 6^x = 2 * 9^x             | {x = 2i π n / ln(3 / 2), x = (i π - ln(2)) / ln(3 / 2) + 2i π n / ln(3 / 2)}",
        "x * exp(x) = 1                  | {x = Wₙ(1)}",
        "exp(x) = x + 2                  | {x = -Wₙ(-1 / e²) - 2}",
        "x * exp(x) = 0                  | {x = 0}",
        "x + ln(x) = 2                   | {x = W₀(e²)}",
        "x + ln(x) = 1                   | {x = 1}",
        "x - ln(x) = 3                   | {x = -W₀(-1 / e³), x = -W₋₁(-1 / e³)}",
        "x^2 * exp(x) = 1                | {x = 2 Wₙ(1 / 2), x = 2 Wₙ(-1 / 2)}",
        "x * ln(x) = 1                   | {x = 1 / W₀(1)}",
        "x * ln(x) = 2*x + 1             | {x = 1 / W₀(1 / e²)}",
        "asin(x) = acos(x)               | {x = √2 / 2}",
        "asin(x) + acos(x) = x           | {x = π / 2}",
        "ln(x) * ln(x^2) = 8             | {x = -i exp(√(16 - π²) / 2), x = -i exp(-√(16 - π²) / 2), x = 1 / e², x = e²}",
        "x + ln(x^2) = 1                 | {x = 2 W₋₁(-exp(1 / 2) / 2), x = 2 W₀(-exp(1 / 2) / 2), x = 1}",
        "ln(x) = 4 - x^2                 | {x = -√(2 W₁(2 e⁸)) / 2, x = -√(2 W₋₁(2 e⁸)) / 2, x = √(2 W₀(2 e⁸)) / 2}",
        "ln(x) / x = 1/5                 | {x = -5 W₀(-1 / 5), x = -5 W₋₁(-1 / 5)}",
        "(x + 7)^(1/3) = x + 1           | {x = 1}",
        "(x + 7)^(1/3) - 1 = x           | {x = 1}",
        "2*(x + 7)^(1/3) = 2*x + 2       | {x = 1}",
        "(2*x + 1)^(1/3) = x - 1         | {x = ∛(3 / 2 - √633 / 18) + ∛(√633 / 18 + 3 / 2) + 1}",
        "(2*x + 1)^(1/3) + 1 = x         | {x = ∛(3 / 2 - √633 / 18) + ∛(√633 / 18 + 3 / 2) + 1}",
        "x^2 * ln(x) = 1                 | {x = exp(W₋₁(2) / 2), x = exp(W₁(2) / 2), x = exp(W₀(2) / 2)}",
    })
    void complex(String equation, String expected) {
        assertThat(written(equation, ComplexNumbers.INSTANCE)).isEqualTo(expected);
    }

    /**
     * Of complex numbers, the solutions with every branch {@code n} of the Lambert W function are solutions, checked
     * numerically for a few {@code n}.
     */
    @ParameterizedTest
    @ValueSource(strings = {"x * exp(x) = 1", "exp(x) = x + 2", "x * exp(2 * x) = 3", "3 * exp(-x) = x", "x^2 * exp(x) = 1", "x^3 * exp(x) = 2",
        "x * 2^x = 8", "x + 2^x = 5", "x^2 = 2^x", "x^2 * 3^x = 1"})
    void lambertWBranches(String equation) {
        Equation<ComplexNumber> parsed = AST.equation(equation, ComplexNumbers.INSTANCE);
        Solver.Solutions<ComplexNumber> solutions = Solver.solve(parsed, "x", ComplexNumbers.INSTANCE);
        assertThat(solutions.integers()).hasSize(1);
        String n = solutions.integers().get(0);
        for (Equation<ComplexNumber> solution : solutions.equations()) {
            for (long k = -2; k <= 2; k++) {
                Expression<ComplexNumber> x = Simplifier.substitute(solution.right(), n, new Value<>(ComplexNumber.real(k)));
                Expression<ComplexNumber> difference = Simplifier.substitute(
                    new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", x);
                assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution + " for " + n + " = " + k).isCloseTo(0, within(1e-9));
            }
        }
    }

    /**
     * Of real numbers, equations with powers of other bases than {@code e}, which are solved with the Lambert W function
     * as exponentials, {@code 2ˣ = exp(x ln(2))}, and {@code x^x = exp(x ln(x))}: how many solutions, checked
     * numerically.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x * 2^x = 8         | 1 | {x = 2}",
        "x + 2^x = 5         | 1 | {x = 5 - W(32 ln(2)) / ln(2)}",
        "x^2 * 3^x = 1       | 1 | {x = 2 W(ln(3) / 2) / ln(3)}",
        "x^2 = 2^x           | 3 |",
        "x^3 = 3^x           | 2 |",
        "x * 3^(-x) = 1 / 9  | 2 |",
        "x^x = 4             | 1 | {x = 2}",
        "x^x = 27            | 1 | {x = 3}",
        "x^x = 1 / 2         | 0 | {}",
    })
    void lambertWOtherBases(String equation, int count, String expected) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        List<Equation<RealNumber>> solutions = Solver.solve(parsed, "x", RealField.INSTANCE).equations();
        if (expected != null) {
            assertThat(ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        }
        assertThat(solutions).hasSize(count);
        for (Equation<RealNumber> solution : solutions) {
            Expression<RealNumber> difference = Simplifier.substitute(
                new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", solution.right());
            assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution.toString()).isCloseTo(0, within(1e-9));
        }
    }

    /**
     * Of complex numbers, {@code x^x = 4} is {@code x ln(x) = ln(4) + 2 π i n}, of which {@code W₀} gives a solution for
     * every {@code n}, and another branch only for some: {@code W₋₁} for {@code n = 0} of {@code x^x = 4/5}, which has two
     * real solutions. And {@code ln(eˣ)} is not always {@code x}: {@code x = 1 - π i} is a solution too of
     * {@code x + ln(exp(x)) = 2}. Checked numerically, for some integers.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^x = 4               | {x = (2i π n + ln(4)) / W₀(2i π n + ln(4))}",
        "x^x = 4/5             | {x = ln(4 / 5) / W₋₁(ln(4 / 5)), x = (2i π n + ln(4 / 5)) / W₀(2i π n + ln(4 / 5))}",
        "x + ln(exp(x)) = 2    | {x = 1 - i π, x = 1}",
        "x + ln(12 / 2^x) = 2 + ln(3) | {x = 2}",
        "x + ln(3 * 2^x) = 2   | {x = (2 - ln(3)) / (ln(2) + 1)}",
    })
    void complexPowerOfItself(String equation, String expected) {
        Equation<ComplexNumber> parsed = AST.equation(equation, ComplexNumbers.INSTANCE);
        Solver.Solutions<ComplexNumber> solutions = Solver.solve(parsed, "x", ComplexNumbers.INSTANCE);
        assertThat(ExpressionFormatter.format(solutions.equations(), ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (Equation<ComplexNumber> solution : solutions.equations()) {
            for (int n = -3; n <= 3; n++) {
                Expression<ComplexNumber> value = solution.right();
                for (String integer : solutions.integers()) {
                    value = Simplifier.substitute(value, integer, AST.parse(Integer.toString(n), ComplexNumbers.INSTANCE));
                }
                Expression<ComplexNumber> difference = Simplifier.substitute(
                    new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", value);
                assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution + " " + n).isCloseTo(0, within(1e-9));
            }
        }
    }

    /**
     * Of complex numbers, the solutions of equations with a logarithm are those branches of the Lambert W function of
     * which the logarithm is the principal value, checked numerically.
     */
    @ParameterizedTest
    @ValueSource(strings = {"x * ln(x) = 1", "x^2 * ln(x) = 1", "x^6 * ln(x) = 1", "x^2 * ln(x) = -1 / 10", "(x + 1) * ln(x + 1) = 2", "x * ln(x) = 2*x + 1", "2*x*ln(x) = x - 1"})
    void lambertWLogarithms(String equation) {
        Equation<ComplexNumber> parsed = AST.equation(equation, ComplexNumbers.INSTANCE);
        Solver.Solutions<ComplexNumber> solutions = Solver.solve(parsed, "x", ComplexNumbers.INSTANCE);
        assertThat(solutions.integers()).isEmpty();
        assertThat(solutions.equations()).isNotEmpty();
        for (Equation<ComplexNumber> solution : solutions.equations()) {
            Expression<ComplexNumber> difference = Simplifier.substitute(
                new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", solution.right());
            assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution.toString()).isCloseTo(0, within(1e-9));
        }
    }

    /**
     * Quartics and cubics with rational coefficients are solved with rational numbers, so that the numbers in the
     * solutions are exact, quotients of integers, also of real and complex numbers, which are doubles: not like
     * {@code (7.96211785498 ± 0.00000000011)·10²¹}. Checked numerically too.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^4 - 20 * x^3 = 56 / 3 | 2 | 4",
        "x^4 - 20 * x^3 + 7 * x = 1 / 7 | 4 | 4",
        "x^3 - 300 * x^2 = 1 / 3 | 1 | 3",
    })
    void exactQuartics(String equation, int real, int complex) {
        exactSolutions(equation, RealField.INSTANCE, real);
        exactSolutions(equation, ComplexNumbers.INSTANCE, complex);
    }

    private static <E extends AlgebraicElement<E>> void exactSolutions(String equation, AlgebraicStructure<E> field, int count) {
        Equation<E> parsed = AST.equation(equation, field);
        List<Equation<E>> solutions = Solver.solve(parsed, "x", field).equations();
        assertThat(solutions).hasSize(count);
        String written = ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE);
        assertThat(written).doesNotContain("·10", "±");
        for (Equation<E> solution : solutions) {
            Expression<E> difference = Simplifier.substitute(
                new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, parsed.left(), parsed.right()), "x", solution.right());
            assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution.toString()).isCloseTo(0, within(1e-6));
        }
    }

    /**
     * Of real algebraic numbers, also with fractional powers, and square roots, which don't need big-math.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^(2 / 3) = 4 | {x = 8}",
        "x^(3 / 2) = 8 | {x = 4}",
        "x^2 = 9 / 4   | {x = -3 / 2, x = 3 / 2}",
        "sqrt(x) + x^(1/4) = 6 | {x = 16}",
        "x^(3/2) - 5*x^(3/4) + 4 = 0 | {x = 1, x = 4 ∛4}",
        "(x + 1/x)^2 = 9/2 * (x + 1/x) - 5 | {x = 1 / 2, x = 1, x = 2}",
        "(x + 7)^(1/3) = x + 1 | {x = 1}",
        "(x - 1)^(1/3) = x - 1 | {x = 1, x = 2}",
        "(2*x + 1)^(1/3) + 1 = x | {x = Root[α³ - 3 α² + α - 2, 1]}",
    })
    void realAlgebraic(String equation, String expected) {
        assertThat(written(equation, RealAlgebraicNumbers.INSTANCE)).isEqualTo(expected);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <E extends AlgebraicElement<E>> String written(String equation, AlgebraicStructure<E> field) {
        Equation<E> parsed = AST.equation(equation, field);
        if (field instanceof ComplexAlgebraicNumbers algebraic) {
            Value<E> i = new Value<>((E) algebraic.i());
            parsed = parsed.map(e -> Simplifier.substitute(e, "i", i));
        }
        List<Equation<E>> solutions = Solver.solve(parsed, "x", field).equations();
        if (field instanceof ComplexAlgebraicNumbers) {
            solutions = solutions.stream()
                .map(solution -> solution.map(e -> (Expression<E>) (Expression) AlgebraicNumbers.written((Expression<ComplexAlgebraicNumber>) (Expression) e)))
                .toList();
        }
        return ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE);
    }

    /**
     * Equations with functions of the variable, solved with their inverses, and of periodic ones all solutions, with an
     * integer {@code n}.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "sin(x) = 0               | {x = 2 π n, x = π + 2 π n}, n ∈ ℤ",
        "sin(x) = 1 / 2           | {x = π / 6 + 2 π n, x = 5 π / 6 + 2 π n}, n ∈ ℤ",
        "sin(x) = 1               | {x = π / 2 + 2 π n}, n ∈ ℤ",
        "sin(x) = 2               | {}",
        "cos(x) = 1 / 2           | {x = π / 3 + 2 π n, x = -π / 3 + 2 π n}, n ∈ ℤ",
        "tan(x) = 1               | {x = π / 4 + π n}, n ∈ ℤ",
        "sin(2 x) = 1             | {x = π / 4 + π n}, n ∈ ℤ",
        "x sin(x) = 0             | {x = 0, x = 2 π n, x = π + 2 π n}, n ∈ ℤ",
        "sin(x)^2 = 1 / 4         | {x = π / 6 + 2 π n, x = 5 π / 6 + 2 π n, x = -π / 6 + 2 π n, x = 7 π / 6 + 2 π n}, n ∈ ℤ",
        "sin(x + n) = 0           | {x = -n + 2 π m, x = π - n + 2 π m}, m ∈ ℤ",
        "exp(x) = 2               | {x = ln(2)}",
        "exp(x) = -1              | {}",
        "exp(2 x + 1) = 3         | {x = ln(3) / 2 - 1 / 2}",
        "ln(x) = 1                | {x = e}",
        "2^x = 8                  | {x = 3}",
        "10^x = 1 / 100           | {x = -2}",
        "2^x = 3                  | {x = ln(3) / ln(2)}",
        "sqrt(x) = 2              | {x = 4}",
        "sqrt(x) = -2             | {}",
        "sqrt(x + 1) = x - 1      | {x = 3}",
        "x = sqrt(x)              | {x = 0, x = 1}",
        "exp(2 x) - 3 exp(x) + 2 = 0 | {x = 0, x = ln(2)}",
        "exp(x) + exp(-x) = 2     | {x = 0}",
        "ln(x)^2 = 1              | {x = 1 / e, x = e}",
        "x - 5 sqrt(x) + 6 = 0    | {x = 4, x = 9}",
        "sqrt(x) + x = 6          | {x = 4}",
        "sqrt(x + 5) + sqrt(x) = 5 | {x = 4}",
        "sqrt(2 x + 3) - sqrt(x + 1) = 1 | {x = -1, x = 3}",
        "sqrt(3 x + 1) - sqrt(x - 1) = 2 | {x = 1, x = 5}",
        "sqrt(x) + sqrt(x - 5) = 1 | {}",
        "tan(x)^2 = 3             | {x = -π / 3 + π n, x = π / 3 + π n}, n ∈ ℤ",
        "2 sin(x)^2 - sin(x) - 1 = 0 | {x = π / 2 + 2 π n, x = -π / 6 + 2 π n, x = 7 π / 6 + 2 π n}, n ∈ ℤ",
        "cos(2 x) = cos(x)        | {x = 2 π n, x = 2 π / 3 + 2 π n, x = -2 π / 3 + 2 π n}, n ∈ ℤ",
        "sin(x) = cos(x)          | {x = π / 4 + π n}, n ∈ ℤ",
        "sin(x) = 2 cos(x)        | {x = atan(2) + π n}, n ∈ ℤ",
        "sin(x) cos(x) = 0        | {x = π n, x = π / 2 + π n}, n ∈ ℤ",
        "sin(x)^2 - sin(x) cos(x) = 0 | {x = π n, x = π / 4 + π n}, n ∈ ℤ",
        "sin(2 x) = cos(x)        | {x = -π / 2 + 2 π n, x = π / 2 + 2 π n, x = π / 6 + 2 π n, x = 5 π / 6 + 2 π n}, n ∈ ℤ",
        "4^x - 2^x = 2            | {x = 1}",
        "9^x - 4 * 3^x + 3 = 0    | {x = 0, x = 1}",
        "8^x = 4^(x + 1)          | {x = 2}",
        "4^x = 8                  | {x = 3 / 2}",
        "2^x * 3^x = 6            | {x = 1}",
        "6^x = 2                  | {x = ln(2) / ln(6)}",
        "2^x = 3^(x - 1)          | {x = ln(3) / ln(3 / 2)}",
        "exp(x) = 12              | {x = ln(12)}",
        "4^x + 2^x = -1           | {}",
        "sinh(x) = 1              | {x = ln(√2 + 1)}",
        "cosh(x) = 2              | {x = -ln(√3 + 2), x = ln(√3 + 2)}",
        "cosh(x) = 0              | {}",
        "'abs(x - 2) = 3'         | {x = -1, x = 5}",
        "'abs(x^2 - 5) = 4'       | {x = -3, x = -1, x = 1, x = 3}",
        "'abs(2 x + 1) = -1'      | {}",
        "sqrt(x + 7) - sqrt(x) = 1 | {x = 9}",
        "sin(x) + cos(x) = 1      | {x = 2 π n, x = π / 2 + 2 π n}, n ∈ ℤ",
        "3 * sin(x) + 4 * cos(x) = 5 | {x = 2 atan(1 / 3) + 2 π n}, n ∈ ℤ",
        "tan(x) = 2 * sin(x)      | {x = 2 π n, x = -π / 3 + 2 π n, x = π / 3 + 2 π n, x = π + 2 π n}, n ∈ ℤ",
        "cos(x) = -1              | {x = π + 2 π n}, n ∈ ℤ",
        "ln(x) + ln(x - 1) = ln(6) | {x = 3}",
        "2 * ln(x) = ln(x + 2)    | {x = 2}",
        "'abs(x - 1) + abs(x + 2) = 5' | {x = -3, x = 2}",
        "'abs(x - 1) = abs(2 x + 1)' | {x = -2, x = 0}",
        "atan(x) = 1              | {x = tan(1)}",
        "atan(x) = 2              | {}",
        "x^4 - 4 * x - 1 = 0      | {x = √2 / 2 - √(4 √2 - 2) / 2, x = √(4 √2 - 2) / 2 + √2 / 2}",
        "x^4 + x + 1 = 0          | {}",
        "x^(2/3) = 4              | {x = 8}",
        "x^(1/3) = 2              | {x = 8}",
        "x^(2/3) = -4             | {}",
        "x^(-1/2) = 3             | {x = 1 / 9}",
        "x^(1/3) + x^(2/3) = 6    | {x = 8}",
        "sqrt(x) + x^(1/4) = 6    | {x = 16}",
        "x^(3/2) - 5*x^(3/4) + 4 = 0 | {x = 1, x = 4 ∛4}",
        "x^(1/2) - x^(1/3) = 0    | {x = 0, x = 1}",
        "(x + 1/x)^2 = 5          | {x = -√5 / 2 - 1 / 2, x = 1 / 2 - √5 / 2, x = √5 / 2 - 1 / 2, x = √5 / 2 + 1 / 2}",
        "(x + 1/x)^2 = 9/2 * (x + 1/x) - 5 | {x = 1 / 2, x = 1, x = 2}",
        "x^2 + 1/x^2 = 0          | {}",
        "4^x + 6^x = 2*9^x        | {x = 0}",
        "9^x + 12^x = 2*16^x      | {x = 0}",
        "9^x - 6^x = 4^x          | {x = ln(√5 / 2 + 1 / 2) / ln(3 / 2)}",
        "4^x - 3*10^x + 2*25^x = 0 | {x = -ln(2) / ln(5 / 2), x = 0}",
        "ln(x) = 4 - x^2          | {x = √(2 W(2 e⁸)) / 2}",
        "x^2 - ln(x) = 1          | {x = √(-2 W(-2 / e²)) / 2, x = 1}",
        "y + ln(2*sqrt(1/y)) = 1  | {}",
        "tan(2 * x) = tan(x)      | {x = 2 π n, x = π + 2 π n}, n ∈ ℤ",
        "tanh(x) = 1/2            | {x = ln(3) / 2}",
        "sinh(x) = cosh(x) / 2    | {x = ln(3) / 2}",
        "atanh(x) = 1/2           | {x = (e - 1) / (e + 1)}",
        "x^4 - 2 * x^3 - x^2 + 2 * x - 1 = 0 | {x = 1 / 2 - √(√2 + 5 / 4), x = √(√2 + 5 / 4) + 1 / 2}",
        "x^4 + 2 * x^3 - 4 * x^2 - 5 * x - 1 = 0 | {x = -√(√29 / 2 + 11 / 4) - 1 / 2, x = -√(11 / 4 - √29 / 2) - 1 / 2, x = √(11 / 4 - √29 / 2) - 1 / 2, x = √(√29 / 2 + 11 / 4) - 1 / 2}",
        "x^4 = x + 1              | {x = √(2 ∛(√849 / 144 + 1 / 16) - 2 ∛(√849 / 144 - 1 / 16)) / 2 - √(2 ∛(√849 / 144 - 1 / 16) - 2 ∛(√849 / 144 + 1 / 16) + 2 / √(2 ∛(√849 / 144 + 1 / 16) - 2 ∛(√849 / 144 - 1 / 16))) / 2, x = √(2 ∛(√849 / 144 + 1 / 16) - 2 ∛(√849 / 144 - 1 / 16)) / 2 + √(2 ∛(√849 / 144 - 1 / 16) - 2 ∛(√849 / 144 + 1 / 16) + 2 / √(2 ∛(√849 / 144 + 1 / 16) - 2 ∛(√849 / 144 - 1 / 16))) / 2}",
    })
    void functions(String equation, String expected) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE)
            .map(e -> Simplifier.simplify(e, RealField.INSTANCE));
        Solver.Solutions<RealNumber> solutions = Solver.solve(parsed, "x", RealField.INSTANCE);
        assertThat(ExpressionFormatter.format(solutions.equations(), solutions.integers(), ExpressionFormatter.Style.UNICODE))
            .isEqualTo(expected);
        // each is a solution, also for other integers
        for (Equation<RealNumber> solution : solutions.equations()) {
            for (int n = -2; n <= 2; n++) {
                Expression<RealNumber> value = solution.right();
                for (String integer : solutions.integers()) {
                    value = Simplifier.substitute(value, integer, new Value<>(DoubleElement.exactly(n)));
                }
                Expression<RealNumber> x = Simplifier.substitute(value, "n", new Value<>(DoubleElement.exactly(0.3)));
                Expression<RealNumber> left = Simplifier.substitute(Simplifier.substitute(parsed.left(), "n", new Value<>(DoubleElement.exactly(0.3))), "x", x);
                Expression<RealNumber> right = Simplifier.substitute(Simplifier.substitute(parsed.right(), "n", new Value<>(DoubleElement.exactly(0.3))), "x", x);
                assertThat(left.eval().doubleValue()).as(solution + " for " + n).isCloseTo(right.eval().doubleValue(), within(1e-9));
            }
        }
    }

    /**
     * Equations of which the solutions need the Lambert W function, or roots of polynomials that can't be written with
     * radicals, checked numerically. And equations with a product of which a factor has no value at a zero of another.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x * exp(x) = 1                | {x = W(1)}",
        "x + ln(x) = 1                 | {x = 1}",
        "exp(x) = 3 * x                | {x = -W(-1 / 3), x = -W₋₁(-1 / 3)}",
        "x * exp(x) = -1 / 4           | {x = W₋₁(-1 / 4), x = W(-1 / 4)}",
        "x * exp(x) = -1               | {}",
        "exp(x) = x                    | {}",
        "x = exp(-x)                   | {x = W(1)}",
        "(2 * x + 1) * exp(3 * x) = 5  | {x = W(15 exp(3 / 2) / 2) / 3 - 1 / 2}",
        "2 * x + 3 * ln(x) = 4         | {x = 3 W(2 exp(4 / 3) / 3) / 2}",
        "x^5 = x + 1                   | {x = Root[α⁵ - α - 1, 1]}",
        "x^5 - 5 * x + 1 = 0           | {x = Root[α⁵ - 5 α + 1, 1], x = Root[α⁵ - 5 α + 1, 2], x = Root[α⁵ - 5 α + 1, 3]}",
        "x^6 = x + 1                   | {x = Root[α⁶ - α - 1, 1], x = Root[α⁶ - α - 1, 2]}",
        "ln(x) / 2 + ln(x + 1) / 3 = 1 | {x = Root[α⁵ + 2 α⁴ + α³ - e⁶, 1]}",
        "ln(x) * ln(x - 1) = 0         | {x = 2}",
        "x * ln(x) = 0                 | {x = 1}",
        "x * ln(x) - 2 * ln(x) = 0     | {x = 1, x = 2}",
        "x * ln(x) = 1                 | {x = 1 / W(1)}",
        "x * ln(x) = -1 / 4            | {x = -1 / (4 W₋₁(-1 / 4)), x = -1 / (4 W(-1 / 4))}",
        "(x + 1) * ln(x + 1) = 2       | {x = 2 / W(2) - 1}",
        "x * ln(x) = 2*x + 1           | {x = 1 / W(1 / e²)}",
        "ln(x) * ln(x^2) = 8           | {x = 1 / e², x = e²}",
        "x + ln(x^2) = 1               | {x = 1}",
        "x^2 + ln(x^2) = 1             | {x = -1, x = 1}",
        "ln(x) * ln(x^3) = 12          | {x = 1 / e², x = e²}",
        "ln(x^2) * ln(x^4) = 8         | {x = -e, x = -1 / e, x = 1 / e, x = e}",
        "ln(x^2) * ln(x^3) = 6         | {x = 1 / e, x = e}",
        "ln(x) / x = 1/5               | {x = -5 W(-1 / 5), x = -5 W₋₁(-1 / 5)}",
        "ln(x) / (x - 1) = 1           | {}",
        "x^2 * ln(x) = 2*x^2 - 1       | {x = √(-2 / W₋₁(-2 / e⁴)), x = √(-2 / W(-2 / e⁴))}",
        "x * exp(x^2) = 2              | {x = √(2 W(8)) / 2}",
        "(x + 7)^(1/3) = x + 1         | {x = 1}",
        "(x + 7)^(1/3) - 1 = x         | {x = 1}",
        "2*(x + 7)^(1/3) = 2*x + 2     | {x = 1}",
        "(2*x + 1)^(1/3) = x - 1       | {x = ∛(3 / 2 - √633 / 18) + ∛(√633 / 18 + 3 / 2) + 1}",
        "(2*x + 1)^(1/3) + 1 = x       | {x = ∛(3 / 2 - √633 / 18) + ∛(√633 / 18 + 3 / 2) + 1}",
        "(2*x + 1)^(1/4) = 3           | {x = 40}",
        "ln(x - 1) * ln((x - 1)^2) = 2 | {x = 1 + 1 / e, x = e + 1}",
        "ln(x^2) = 4                   | {x = -e², x = e²}",
        "asin(x) = acos(x)             | {x = √2 / 2}",
        "sqrt(2*x + 3) * sqrt(x - 1) = 5 | {x = 7 / 2}",
        "asin(x) + acos(x) = x         | {}",
        "2*asin(x) = acos(x)           | {x = 1 / 2}",
        "x*ln(x) = x + 3               | {x = 3 / W(3 / e)}",
        "(x + 1)*ln(x + 1) = 3*x       | {x = 0, x = -1 - 3 / W(-3 / e³)}",
        "2*x*ln(x) = x - 1             | {x = -1 / (2 W₋₁(-exp(-1 / 2) / 2)), x = 1}",
        "x^2 * ln(x) = 1               | {x = exp(W(2) / 2)}",
        "x^2 * ln(x) = -1 / 10         | {x = exp(W₋₁(-1 / 5) / 2), x = exp(W(-1 / 5) / 2)}",
        "x^2 * exp(x) = 1              | {x = 2 W(1 / 2)}",
        "x^2 * exp(-x) = 1             | {x = -2 W(1 / 2)}",
        "x^3 * exp(x) = 2              | {x = 3 W(∛2 / 3)}",
        "x / x = 1 + x                 | {}",
    })
    void special(String equation, String expected) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        Solver.Solutions<RealNumber> solutions = Solver.solve(parsed, "x", RealField.INSTANCE);
        assertThat(ExpressionFormatter.format(solutions.equations(), ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (Equation<RealNumber> solution : solutions.equations()) {
            Expression<RealNumber> difference = new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION,
                Simplifier.substitute(parsed.left(), "x", solution.right()), Simplifier.substitute(parsed.right(), "x", solution.right()));
            ComplexNumber value = Simplifier.approximation(difference).orElseThrow();
            assertThat(Math.hypot(value.getReal().doubleValue(), value.getImaginary().doubleValue())).as(solution.toString()).isLessThan(1e-9);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"x^5 = x + a", "abs(x - 1) + abs(x + 2) = 3", "x = x", "sin(x) = x", "x exp(x) = x^2 + 1", "sin(x) = x cos(x)", "sqrt(x + 1) + sqrt(x + 2) + sqrt(x + 3) = 6"})
    void unsolvable(String equation) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        assertThatThrownBy(() -> Solver.solve(parsed, "x", RealField.INSTANCE)).isInstanceOf(UnsupportedOperationException.class);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x + y = 3; x - y = 1                          | {{x = 2, y = 1}}",
        "x^2 + y^2 = 1; x = y                          | {{x = -√2 / 2, y = -√2 / 2}, {x = √2 / 2, y = √2 / 2}}",
        "x * y = 6; x + y = 5                          | {{x = 2, y = 3}, {x = 3, y = 2}}",
        "x^2 + y^2 = 4; x^2 - y = 2                    | {{x = -√3, y = 1}, {x = 0, y = -2}, {x = √3, y = 1}}",
        "x + y + z = 6; x - y = 0; y * z = 4           | {{x = 1, y = 1, z = 4}, {x = 2, y = 2, z = 2}}",
        "x^2 + y^2 + z^2 = 1; x + 2 * y = 0; z = x     | {{x = -2 / 3, y = 1 / 3, z = -2 / 3}, {x = 2 / 3, y = -1 / 3, z = 2 / 3}}",
        "x^2 + y = 1; x + y^2 = 1                      | {{x = -√5 / 2 - 1 / 2, y = -√5 / 2 - 1 / 2}, {x = 0, y = 1}, {x = √5 / 2 - 1 / 2, y = √5 / 2 - 1 / 2}, {x = 1, y = 0}}",
        "x^2 - 2 = 0; y^2 - 3 = 0; z = x * y           | {{x = -√2, y = -√3, z = √6}, {x = -√2, y = √3, z = -√6}, {x = √2, y = -√3, z = -√6}, {x = √2, y = √3, z = √6}}",
        "1 / x + 1 / y = 1; x * y = 4                  | {{x = 2, y = 2}}",
        "x / y = 1; x - y = 0                          | {{x = y}}",
        "x + y = 1                                     | {{x = 1 - y}}",
        "x^2 + y^2 = 1; x + y = 3                      | {}",
        "x = 1; x = 2                                  | {}",
        "x^2 + y + z = 1; x + y^2 + z = 1; x + y + z^2 = 1 | {{x = -√2 - 1, y = -√2 - 1, z = -√2 - 1}, {x = 0, y = 0, z = 1}, {x = 0, y = 1, z = 0}, {x = √2 - 1, y = √2 - 1, z = √2 - 1}, {x = 1, y = 0, z = 0}}",
        "x * y = x; y^2 = 1                            | {{x = 0, y = -1}, {y = 1}}",
        "x * y = 0                                     | {{x = 0}, {y = 0}}",
        "x^5 - x - 1 = y; y = 0                        | {{x = Root[α⁵ - α - 1, 1], y = 0}}",
        "sqrt(x + y) = 3; x - y = 1                    | {{x = 5, y = 4}}",
        "sqrt(x) + sqrt(y) = 3; x + y = 5              | {{x = 1, y = 4}, {x = 4, y = 1}}",
        "x + 2 * y = 0; 2 * x + 4 * y = 0              | {{x = -2 y}}",
        "x^2 + y^2 = 4; y = x^2                        | {{x = -√(√17 / 2 - 1 / 2), y = √17 / 2 - 1 / 2}, {x = √(√17 / 2 - 1 / 2), y = √17 / 2 - 1 / 2}}",
        "(x^5 - x - 1) * (x - 2) = 0; y = x            | {{x = Root[α⁵ - α - 1, 1], y = Root[α⁵ - α - 1, 1]}, {x = 2, y = 2}}",
        "y^5 - y - 1 = 0; x^2 = y                      | {{x = -√Root[α⁵ - α - 1, 1], y = Root[α⁵ - α - 1, 1]}, {x = √Root[α⁵ - α - 1, 1], y = Root[α⁵ - α - 1, 1]}}",
        "x^5 - x - 1 = y; y^5 - y - 1 = 0              | {{x = Root[β⁵ - β - Root[α⁵ - α - 1, 1] - 1, 1], y = Root[α⁵ - α - 1, 1]}}",
        "2^x * 2^y = 8; x - y = 1                      | {{x = 2, y = 1}}",
        "3^x * 3^y = 27; x - y = 1                     | {{x = 2, y = 1}}",
        "ln(x) = y; x + y = 1                          | {{x = 1, y = 0}}",
        "x * z = 0; y * z = 0                          | {{x = 0, y = 0}, {z = 0}}",
        "x * y * z = 0; x + y + z = 1                  | {{x = 1 - z, y = 0}, {x = 1 - y, z = 0}, {x = 0, y = 1 - z}}",
        "(x - 1) * (y - 2) = 0; x + y = 4              | {{x = 1, y = 3}, {x = 2, y = 2}}",
        "exp(x) + y = 3; y = 1                         | {{x = ln(2), y = 1}}",
        "exp(x) + exp(y) = 3; exp(x) - exp(y) = 1      | {{x = ln(2), y = 0}}",
        "2^x + 2^y = 6; x + y = 3                      | {{x = 1, y = 2}, {x = 2, y = 1}}",
        "2^x = 4^y; x + y = 3                          | {{x = 2, y = 1}}",
        "ln(x) + ln(y) = ln(6); x + y = 5              | {{x = 2, y = 3}, {x = 3, y = 2}}",
        "abs(x) + y = 3; x - y = 1                     | {{x = 2, y = 1}}",
        "abs(x) + abs(y) = 1; x = 2 * y                | {{x = -2 / 3, y = -1 / 3}, {x = 2 / 3, y = 1 / 3}}",
        "exp(x) = y; y^2 = 4                           | {{x = ln(2), y = 2}}",
        "exp(x + y) = 1; x - y = 2                     | {{x = 1, y = -1}}",
        "sin(x) + y = 1; sin(x) - y = 0                | {{x = π / 6 + 2 π n, y = 1 / 2}, {x = 5 π / 6 + 2 π n, y = 1 / 2}}",
        "x^2 * y = 4; ln(x) + y = 1                    | {}",
        "2^x * y = 12; x + ln(y) = 2 + ln(3)           | {{x = 2, y = 3}}",
        "y = x^2; x + ln(y) = 1                        | {{x = 1, y = 1}}",
        "2^x = y; x + ln(y) = 2                        | {{x = 2 / (ln(2) + 1), y = exp(2 ln(2) / (ln(2) + 1))}}",
        "exp(x) * y = 2; x + ln(y) = 1                 | {}",
    })
    void systems(String equations, String expected) {
        List<Equation<RealNumber>> parsed = Arrays.stream(equations.split(";"))
            .map(e -> AST.equation(e, RealField.INSTANCE))
            .toList();
        Solver.SystemSolutions<RealNumber> solutions = Solver.solve(parsed, RealField.INSTANCE);
        assertThat(ExpressionFormatter.formatSolutions(solutions.solutions(), ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
    }

    /**
     * Of complex numbers, systems with exponentials have the period {@code 2 π i n} in their solutions, and those with
     * sines, cosines and tangents theirs, with an integer of their own for each independent one, checked numerically for
     * a few values of them.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2^x * 2^y = 8; x - y = 1             | {{x = i π n / ln(2) + 2, y = i π n / ln(2) + 1}}, n ∈ ℤ",
        "exp(x) * exp(y) = 8; x - y = 1       | {{x = i π n + ln(8) / 2 + 1 / 2, y = i π n + ln(8) / 2 - 1 / 2}}, n ∈ ℤ",
        "exp(x) = 2; exp(y) = 3               | {{x = ln(2) + 2i π n, y = ln(3) + 2i π m}}, n, m ∈ ℤ",
        "exp(x) + exp(y) = 3; exp(x) - exp(y) = 1 | {{x = 2i π n + ln(2), y = 2i π m}}, n, m ∈ ℤ",
        "exp(x) * exp(y) = 6; exp(x) + exp(y) = 5 | {{x = 2i π n + ln(2), y = ln(3) + 2i π k}, {x = 2i π n + ln(3), y = ln(2) + 2i π k}}, n, k ∈ ℤ",
        "ln(x) + ln(y) = 1; x = y             | {{x = exp(1 / 2), y = exp(1 / 2)}}",
        "sin(x) = 1/2; y = 2*x                | {{x = π / 6 + 2 π n, y = 4 π n + π / 3}, {x = 5 π / 6 + 2 π n, y = 4 π n + 5 π / 3}}, n ∈ ℤ",
        "cos(x) = 0; y = sin(x)               | {{x = π / 2 + 2 π n, y = 1}, {x = -π / 2 + 2 π n, y = -1}}, n ∈ ℤ",
        "exp(x) = y; exp(2*x) + y = 6         | {{x = ln(2) + 2i π n, y = 2}, {x = ln(3) + i π + 2i π n, y = -3}}, n ∈ ℤ",
        "2^x + y = 10; y = 2^(x + 1) - 2      | {{x = 2 + 2i π n / ln(2), y = 6}}, n ∈ ℤ",
        "2^x = y; 4^x = y + 12                | {{x = (ln(3) + i π) / ln(2) + 2i π n / ln(2), y = -3}, {x = 2 + 2i π n / ln(2), y = 4}}, n ∈ ℤ",
        "y*exp(x) = 2; y = x + 1              | {{x = Wₙ(2 e) - 1, y = 2 exp(1 - Wₙ(2 e))}}, n ∈ ℤ",
        "2^x = y; x + ln(y) = 2               | {{x = 2 / (ln(2) + 1), y = 2^(2 / (ln(2) + 1))}}",
        "2^x * y = 12; x + ln(y) = 2 + ln(3)  | {{x = 2, y = 3}}",
        "exp(x) * y = 2; x + ln(y) = 1        | {}",
        "y = x^2; x + ln(y) = 1               | {{x = 2 W₋₁(-exp(1 / 2) / 2), y = 4 W₋₁(-exp(1 / 2) / 2)²}, {x = 2 W₀(-exp(1 / 2) / 2), y = 4 W₀(-exp(1 / 2) / 2)²}, {x = 1, y = 1}}",
        "5*y^2 - 2*y + 1 = 0; x = y          | {{x = (1 - 2i) / 5, y = (1 - 2i) / 5}, {x = (1 + 2i) / 5, y = (1 + 2i) / 5}}",
        "x^2 + y^2 = 1; x + 2*y = 3           | {{x = (3 - 4i) / 5, y = (6 + 2i) / 5}, {x = (3 + 4i) / 5, y = (6 - 2i) / 5}}",
        "tan(x) = 1; x + y = 3                | {{x = π / 4 + π n, y = 3 - π n - π / 4}}, n ∈ ℤ",
        "cos(x) = y; 2*y^2 - y = 1            | {{x = 2 π / 3 + 2 π n, y = -1 / 2}, {x = -2 π / 3 + 2 π n, y = -1 / 2}, {x = 2 π m, y = 1}}, n, m ∈ ℤ",
        "sin(x) + cos(y) = 1; sin(x) - cos(y) = 0 | {{x = π / 6 + 2 π m, y = π / 3 + 2 π n}, {x = 5 π / 6 + 2 π m, y = π / 3 + 2 π n}, {x = π / 6 + 2 π m, y = -π / 3 + 2 π n}, {x = 5 π / 6 + 2 π m, y = -π / 3 + 2 π n}}, n, m ∈ ℤ",
    })
    void complexPeriodicSystems(String equations, String expected) {
        List<Equation<ComplexNumber>> parsed = Arrays.stream(equations.split(";"))
            .map(e -> AST.equation(e, ComplexNumbers.INSTANCE))
            .toList();
        Solver.SystemSolutions<ComplexNumber> solutions = Solver.solve(parsed, List.of("x", "y"), ComplexNumbers.INSTANCE);
        assertThat(ExpressionFormatter.formatSolutions(solutions.solutions(), solutions.integers(), ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (List<Equation<ComplexNumber>> solution : solutions.solutions()) {
            for (long k = -2; k <= 2; k++) {
                for (Equation<ComplexNumber> equation : parsed) {
                    Expression<ComplexNumber> difference = new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, equation.left(), equation.right());
                    for (Equation<ComplexNumber> value : solution) {
                        Expression<ComplexNumber> right = value.right();
                        for (String integer : solutions.integers()) {
                            // another value for each integer
                            right = Simplifier.substitute(right, integer, new Value<>(ComplexNumber.real(k * (integer.equals("n") ? 1 : -1))));
                        }
                        difference = Simplifier.substitute(difference, ((Variable<ComplexNumber>) value.left()).getName(), right);
                    }
                    assertThat(Simplifier.approximation(difference).orElseThrow().abs().doubleValue()).as(solution + " for " + k + " in " + equation).isCloseTo(0, within(1e-9));
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x + y = a; x - y = b         | {{x = a / 2 + b / 2, y = a / 2 - b / 2}}",
        "a * x + y = 1; x - y = 0     | {{x = 1 / (a + 1), y = 1 / (a + 1)}}",
        "x = a; x = b                 | {{x = b, a = b}}",
        "a * x = b                    | {{x = b / a}, {a = 0, b = 0}}",
        "a * x^2 + x - 1 = 0          | {{x = -(√(4 a + 1) + 1) / (2 a)}, {x = (√(4 a + 1) - 1) / (2 a)}, {x = 1, a = 0}}",
        "(a - 1) * x = a - 1          | {{x = 1}, {a = 1}}",
        "a * x + b * y = 1; c * x + d * y = 0 | {{x = d / (a d - b c), y = -c / (a d - b c)}, {x = (1 - b y) / a, c = 0, d = 0}, {y = 1 / b, a = 0, c = 0, d = 0}}",
    })
    void systemsWithParameters(String equations, String expected) {
        List<Equation<RealNumber>> parsed = Arrays.stream(equations.split(";"))
            .map(e -> AST.equation(e, RealField.INSTANCE))
            .toList();
        Solver.SystemSolutions<RealNumber> solutions = Solver.solve(parsed, List.of("x", "y"), RealField.INSTANCE);
        assertThat(ExpressionFormatter.formatSolutions(solutions.solutions(), ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
    }

    @Test
    void complexSystem() {
        List<Equation<ComplexAlgebraicNumber>> parsed = List.of(
            AST.equation("x^2 + y^2 = 1", ComplexAlgebraicNumbers.INSTANCE),
            AST.equation("x + y = 3", ComplexAlgebraicNumbers.INSTANCE));
        Solver.SystemSolutions<ComplexAlgebraicNumber> solutions = Solver.solve(parsed, ComplexAlgebraicNumbers.INSTANCE);
        assertThat(solutions.solutions()).hasSize(2);
        for (List<Equation<ComplexAlgebraicNumber>> solution : solutions.solutions()) {
            ComplexAlgebraicNumber x = solution.get(0).right().eval();
            ComplexAlgebraicNumber y = solution.get(1).right().eval();
            assertThat(x.plus(y)).isEqualTo(ComplexAlgebraicNumbers.INSTANCE.one().times(3));
            assertThat(x.sqr().plus(y.sqr()).isOne()).isTrue();
        }
    }

    /**
     * The number of solutions of equations and systems in every field, with real and complex ones, each checked
     * numerically: none may be left out, like the zeros of a cubic with three real zeros were, of which the exact
     * value can't be calculated in {@code ℚ̄}, and which are of complex numbers zero only within their uncertainty.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 + y = 3; y^2 + x = 5     | 4 | 4 | 4 | 4",
        "x^3 + x^2 - 5 * x - 4 = 0    | 3 | 3 | 3 | 3",
        "x^3 + x + 1 = 0              | 1 | 3 | 1 | 3",
        "x^2 + y^2 = 1; x^3 = y       | 2 | 6 | 2 | 6",
    })
    void solutionsInEveryField(String equations, int real, int complex, int realAlgebraic, int algebraic) {
        assertThat(checkedSolutions(equations, RealField.INSTANCE)).as("ℝ").isEqualTo(real);
        assertThat(checkedSolutions(equations, ComplexNumbers.INSTANCE)).as("ℂ").isEqualTo(complex);
        assertThat(checkedSolutions(equations, RealAlgebraicNumbers.INSTANCE)).as("𝔸ᵣ").isEqualTo(realAlgebraic);
        assertThat(checkedSolutions(equations, ComplexAlgebraicNumbers.INSTANCE)).as("ℚ̄").isEqualTo(algebraic);
    }

    /**
     * The number of solutions, after checking that every equation is approximately zero for each.
     */
    private static <E extends AlgebraicElement<E>> int checkedSolutions(String equations, AlgebraicStructure<E> structure) {
        List<Equation<E>> parsed = Arrays.stream(equations.split(";"))
            .map(e -> AST.equation(e, structure))
            .toList();
        Solver.SystemSolutions<E> solutions = Solver.solve(parsed, structure);
        for (List<Equation<E>> solution : solutions.solutions()) {
            for (Equation<E> equation : parsed) {
                Expression<E> difference = new BinaryOperation<>(BasicAlgebraicBinaryOperator.SUBTRACTION, equation.left(), equation.right());
                for (Equation<E> value : solution) {
                    difference = Simplifier.substitute(difference, ((Variable<E>) value.left()).getName(), value.right());
                }
                ComplexNumber approximation = Simplifier.approximation(difference).orElseThrow();
                assertThat(approximation.abs().doubleValue()).as(structure + " " + solution + " in " + equation).isCloseTo(0, within(1e-9));
            }
        }
        return solutions.solutions().size();
    }

    @ParameterizedTest
    @ValueSource(strings = {"sin(x) + y = 1; x = y", "sin(x) = y; x = 2 * y"})
    void unsolvableSystems(String equations) {
        List<Equation<RealNumber>> parsed = Arrays.stream(equations.split(";"))
            .map(e -> AST.equation(e, RealField.INSTANCE))
            .toList();
        assertThatThrownBy(() -> Solver.solve(parsed, RealField.INSTANCE)).isInstanceOf(UnsupportedOperationException.class);
    }
}

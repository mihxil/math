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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.symbolic.AlgebraicNumbers;
import org.meeuw.math.symbolic.Simplifier;
import org.meeuw.math.symbolic.SymbolicConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.configuration.ConfigurationService.withAspect;

class AlgebraicNumbersTest {

    static final ComplexAlgebraicNumbers FIELD = ComplexAlgebraicNumbers.INSTANCE;

    static Expression<ComplexAlgebraicNumber> simplified(String formula) {
        Expression<ComplexAlgebraicNumber> parsed = Simplifier.substitute(AST.formula(formula, FIELD), "i", new Value<>(FIELD.i()));
        return AlgebraicNumbers.written(Simplifier.simplify(parsed, FIELD));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(1 + 2 * i)^2              | -3 + 4 i            | -3 + 4 ⋅ \"i\"",
        "sqrt(-4)                   | 2 i                 | 2 ⋅ \"i\"",
        "sqrt(2) * sqrt(8)          | 4                   | 4",
        "1 / (sqrt(2) + sqrt(3))    | √3 - √2            | sqrt(3) - sqrt(2)",
        "1 / (1 + i)                | 1 / 2 - i / 2       | 1 / 2 - \"i\" / 2",
        "sqrt(1 + sqrt(2))          | √(1 + √2)           | sqrt(1 + sqrt(2))",
        "(1 - sqrt(2)) * sqrt(1 + sqrt(2))       | -√(√2 - 1)      | -sqrt(sqrt(2) - 1)",
        "-(1 + sqrt(2)) * (1 + sqrt(2))^(1 / 4)  | -∜(41 + 29 √2)  | -(41 + 29 ⋅ sqrt(2))^(1 / 4)",
        "x^2 + sqrt(2) * x + 1/2    | x² + √2 x + 1 / 2   | x^2 + sqrt(2) ⋅ x + 1 / 2",
        "(x - sqrt(2))^2            | (x - √2)²           | (x - sqrt(2))^2",
        "16^(1 / 3)                 | 2 ∛2                | 2 ⋅ 2^(1 / 3)",
        "2^(1 / 3) * 4^(1 / 3)      | 2                   | 2",
        "1 / 2^(1 / 3)              | ∛4 / 2              | 4^(1 / 3) / 2",
        "(1 + 2^(1 / 3))^2          | 1 + 2 ∛2 + ∛4       | 1 + 2 ⋅ 2^(1 / 3) + 4^(1 / 3)",
        "4^(1 / 4)                  | √2                  | sqrt(2)",
        "2^(1 / 2)                  | √2                  | sqrt(2)",
        "sqrt(2^(1 / 3) / 4)        | ⁶√2 / 2             | 2^(1 / 6) / 2",
        "(-8)^(1 / 3)               | 1 + √3 i            | 1 + sqrt(3) ⋅ \"i\"",
        "(-2)^(1 / 3)               | ∛2 / 2 + √3 ∛2 i / 2 | 2^(1 / 3) / 2 + sqrt(3) ⋅ 2^(1 / 3) ⋅ \"i\" / 2",
        "108^(1 / 6)                | √3 ∛2               | sqrt(3) ⋅ 2^(1 / 3)",
        "(2 + 11 * i)^(1 / 3)       | 2 + i               | 2 + \"i\"",
        "i^(1 / 3)                  | √3 / 2 + i / 2      | sqrt(3) / 2 + \"i\" / 2",
        "(1 + i)^(1 / 3)            | ∛(1 + i)            | (1 + \"i\")^(1 / 3)",
        "(1 + i)^(1 / 3) * (1 - i)^(1 / 3)   | ∛2         | 2^(1 / 3)",
        "(1 + 2 * i)^(2 / 3) * (1 - 2 * i)^(1 / 3) | ∛5 ∛(1 + 2 i) | 5^(1 / 3) ⋅ (1 + 2 ⋅ \"i\")^(1 / 3)",
        "1 / ((1 + i)^(1 / 3) * (1 - i)^(1 / 3)) | ∛4 / 2 | 4^(1 / 3) / 2",
        "(1 + i)^(1 / 3) / (1 - i)^(1 / 3) | ∛(1 + i) / ∛(1 - i) | (1 + \"i\")^(1 / 3) / (1 - \"i\")^(1 / 3)",
    })
    void written(String formula, String unicode, String written) {
        Expression<ComplexAlgebraicNumber> expression = simplified(formula);
        assertThat(ExpressionFormatter.unicode(expression)).isEqualTo(unicode);
        assertThat(ExpressionFormatter.formula(expression)).isEqualTo(written);
        // and read again, it is the same
        assertThat(ExpressionFormatter.unicode(simplified(written))).isEqualTo(unicode);
    }

    /**
     * Factored over {@code ℚ̄}: into factors of degree 1, where their roots can be written with roots. Those of
     * {@code x⁶ + x³ + 1}, the cube roots of {@code (-1 ± √3 i) / 2}, can't be, nor those of {@code x³ - 3 x + 1}, with
     * three real roots (casus irreducibilis). Other cubics by Cardano's formula.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 - 2                    | (x + √2) (x - √2)",
        "x^2 + 1                    | (x + i) (x - i)",
        "x^2 + x + 1                | (x + 1 / 2 + √3 i / 2) (x + 1 / 2 - √3 i / 2)",
        "x^4 - 4                    | (x + √2) (x + √2 i) (x - √2) (x - √2 i)",
        "x^2 - 2 * sqrt(2) * x + 2  | (x - √2)²",
        "x^2 + y^2                  | (x + i y) (x - i y)",
        "x^3 - 2                    | (x + ∛2 / 2 + √3 ∛2 i / 2) (x + ∛2 / 2 - √3 ∛2 i / 2) (x - ∛2)",
        "x^3 + 2                    | (x + ∛2) (x - ∛2 / 2 - √3 ∛2 i / 2) (x - ∛2 / 2 + √3 ∛2 i / 2)",
        "x^3 - 8                    | (x + 1 + √3 i) (x + 1 - √3 i) (x - 2)",
        "x^3 - y^3                  | (x + (1 / 2 + √3 i / 2) y) (x + (1 / 2 - √3 i / 2) y) (x - y)",
        "x^3 + x + 1                | (x + ∛(1 / 2 + √93 / 18) - ∛(√93 / 18 - 1 / 2)) (x - ∛(1 / 2 + √93 / 18) / 2 + ∛(√93 / 18 - 1 / 2) / 2 - (∛(√93 / 18 - 1 / 2) + ∛(1 / 2 + √93 / 18)) √3 i / 2) (x - ∛(1 / 2 + √93 / 18) / 2 + ∛(√93 / 18 - 1 / 2) / 2 + (∛(√93 / 18 - 1 / 2) + ∛(1 / 2 + √93 / 18)) √3 i / 2)",
        "x^3 - 6 * x - 6            | (x + ∛4 / 2 + ∛2 / 2 + (∛4 - ∛2) √3 i / 2) (x + ∛4 / 2 + ∛2 / 2 - (∛4 - ∛2) √3 i / 2) (x - ∛4 - ∛2)",
        "x^3 + 3 * x^2 + 3 * x - 1  | (x + 1 + ∛2 / 2 + √3 ∛2 i / 2) (x + 1 + ∛2 / 2 - √3 ∛2 i / 2) (x - ∛2 + 1)",
        "x^3 - 3 * x + 1            | x³ - 3 x + 1",
        "x^6 + x^3 + 1              | x⁶ + x³ + 1",
        "x^6 + 64                   | (x + 2 i) (x + √3 + i) (x + √3 - i) (x - √3 - i) (x - √3 + i) (x - 2 i)",
        "x^9 - 2                    | x⁹ - 2",
        "x^6 - 4 * x^3 + 125        | (x + 1 + √3 / 2 + (√3 - 1 / 2) i) (x + 1 + √3 / 2 - (√3 - 1 / 2) i) (x + 1 - √3 / 2 + (1 / 2 + √3) i) (x + 1 - √3 / 2 - (1 / 2 + √3) i) (x - 2 - i) (x - 2 + i)",
    })
    void factor(String formula, String expected) {
        Expression<ComplexAlgebraicNumber> parsed = Simplifier.substitute(AST.formula(formula, FIELD), "i", new Value<>(FIELD.i()));
        assertThat(ExpressionFormatter.unicode(AlgebraicNumbers.written(Simplifier.factor(parsed, FIELD)))).isEqualTo(expected);
    }

    @Test
    void exactRootKept() {
        ComplexAlgebraicNumber number = value("2 + 11 * i");
        ComplexAlgebraicNumber omega = value("(-1 + sqrt(3) * i) / 2");
        for (int i = 0; i < 2; i++) {
            // calculated, and then kept
            assertThat(AlgebraicNumbers.exactRoot(number, 3)).contains(value("2 + i"));
            // casus irreducibilis: not written with roots
            assertThat(AlgebraicNumbers.exactRoot(omega, 3)).isEmpty();
        }
        withAspect(SymbolicConfiguration.class, c -> c.withCachedRoots(0), () -> {
            assertThat(AlgebraicNumbers.exactRoot(number, 3)).contains(value("2 + i"));
            assertThat(AlgebraicNumbers.exactRoot(omega, 3)).isEmpty();
        });
        assertThat(new SymbolicConfiguration().getCachedRoots()).isEqualTo(64);
        assertThatThrownBy(() -> new SymbolicConfiguration().withCachedRoots(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rationalExponents() {
        assertThat(value("8^(2/3)")).isEqualTo(value("4"));
        // the principal value
        assertThat(value("(-8)^(1/3)")).isEqualTo(value("1 + sqrt(3) * i"));
        assertThat(value("2^(-1/2)")).isEqualTo(value("sqrt(2) / 2"));
        assertThat(value("(2 + 11 * i)^(4/3)")).isEqualTo(value("(2 + i)^4"));
        withAspect(EvaluationConfiguration.class, c -> c.withMaxRootIndex(2), () ->
            assertThatThrownBy(() -> value("8^(1/3)")).isInstanceOf(IllegalPowerException.class));
    }

    private static ComplexAlgebraicNumber value(String formula) {
        return Simplifier.substitute(AST.formula(formula, FIELD), "i", new Value<>(FIELD.i())).eval();
    }
}

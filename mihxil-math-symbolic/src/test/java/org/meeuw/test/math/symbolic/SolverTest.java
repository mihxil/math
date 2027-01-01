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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.symbolic.AlgebraicNumbers;
import org.meeuw.math.symbolic.Simplifier;
import org.meeuw.math.symbolic.Solver;

import static org.assertj.core.api.Assertions.*;

class SolverTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 = 5                   | {x = -√5, x = √5}",
        "x^2 + 1 = 0               | {}",
        "x^2 - 2 * x - 3 = 0       | {x = -1, x = 3}",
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
    })
    void real(String equation, String expected) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        List<Equation<RealNumber>> solutions = Solver.solve(parsed, RealField.INSTANCE);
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
    })
    void algebraic(String equation, String expected) {
        ComplexAlgebraicNumbers field = ComplexAlgebraicNumbers.INSTANCE;
        Equation<ComplexAlgebraicNumber> parsed = AST.equation(equation, field)
            .map(e -> Simplifier.substitute(e, "i", new Value<>(field.i())));
        List<Equation<ComplexAlgebraicNumber>> solutions = Solver.solve(parsed, field);
        assertThat(ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE)).isEqualTo(expected);
        for (Equation<ComplexAlgebraicNumber> solution : solutions) {
            // exactly
            ComplexAlgebraicNumber x = solution.right().eval();
            assertThat(Simplifier.substitute(parsed.left(), "x", new Value<>(x)).eval())
                .as(solution.toString())
                .isEqualTo(Simplifier.substitute(parsed.right(), "x", new Value<>(x)).eval());
        }
    }

    @Test
    void variable() {
        Equation<RealNumber> equation = AST.equation("a * x^2 = 4 * a", RealField.INSTANCE);
        assertThatThrownBy(() -> Solver.solve(equation, RealField.INSTANCE)).isInstanceOf(IllegalArgumentException.class);
        Equation<RealNumber> withA = equation.map(e -> Simplifier.substitute(e, "a", new Value<>(DoubleElement.exactly(3))));
        assertThat(ExpressionFormatter.format(Solver.solve(withA, "x", RealField.INSTANCE), ExpressionFormatter.Style.UNICODE))
            .isEqualTo("{x = -2, x = 2}");
    }

    /**
     * With other variables as coefficients, whatever their signs: so also of real numbers there are two square roots.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "real      | a * x^2 - b = 0         | {x = -√(b / a), x = √(b / a)}",
        "real      | a * x^2 + b * x + c = 0 | {x = -(b + √(b² - 4 a c)) / (2 a), x = -(b - √(b² - 4 a c)) / (2 a)}",
        "real      | a * x + b = c           | {x = -(b - c) / a}",
        "real      | x^2 = y                 | {x = -√y, x = √y}",
        "real      | x^3 = a                 | {x = ∛a}",
        "real      | x^4 = a                 | {x = -∜a, x = ∜a}",
        "real      | a * x^2 = 4 * a         | {x = -2, x = 2}",
        "real      | x^2 + 2 * y * x + y^2 = 0 | {x = -y}",
        "algebraic | x^3 = a                 | {x = -(1 / 2 + √3 i / 2) ∛a, x = -(1 / 2 - √3 i / 2) ∛a, x = ∛a}",
        "algebraic | x^2 + y^2 = 0           | {x = i y, x = -i y}",
    })
    void withVariables(String field, String equation, String expected) {
        assertThat(field.equals("real") ? written(equation, RealField.INSTANCE) : written(equation, ComplexAlgebraicNumbers.INSTANCE))
            .isEqualTo(expected);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <E extends AlgebraicElement<E>> String written(String equation, AlgebraicStructure<E> field) {
        Equation<E> parsed = AST.equation(equation, field);
        if (field instanceof ComplexAlgebraicNumbers algebraic) {
            Value<E> i = new Value<>((E) algebraic.i());
            parsed = parsed.map(e -> Simplifier.substitute(e, "i", i));
        }
        List<Equation<E>> solutions = Solver.solve(parsed, "x", field);
        if (field instanceof ComplexAlgebraicNumbers) {
            solutions = solutions.stream()
                .map(solution -> solution.map(e -> (Expression<E>) (Expression) AlgebraicNumbers.written((Expression<ComplexAlgebraicNumber>) (Expression) e)))
                .toList();
        }
        return ExpressionFormatter.format(solutions, ExpressionFormatter.Style.UNICODE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"x^5 = x + 1", "x^5 = x + a", "x = x"})
    void unsolvable(String equation) {
        Equation<RealNumber> parsed = AST.equation(equation, RealField.INSTANCE);
        assertThatThrownBy(() -> Solver.solve(parsed, "x", RealField.INSTANCE)).isInstanceOf(UnsupportedOperationException.class);
    }
}

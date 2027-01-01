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
package org.meeuw.math.symbolic;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;

import static org.assertj.core.api.Assertions.assertThat;

class GroebnerTest {

    private static final List<String> VARIABLES = List.of("x", "y", "z");

    private static List<String> basis(String... polynomials) {
        List<MultivariatePolynomial> given = Arrays.stream(polynomials)
            .map(p -> Simplifier.multivariate(AST.formula(p, RealField.INSTANCE), VARIABLES, RealField.INSTANCE).orElseThrow())
            .toList();
        List<Variable<RealNumber>> variables = VARIABLES.stream()
            .map(name -> new Variable<RealNumber>(name, () -> {
                throw new IllegalStateException();
            }))
            .toList();
        return Groebner.basis(given, VARIABLES.size()).stream()
            .map(p -> ExpressionFormatter.unicode(Simplifier.primitiveExpression(p, variables, RealField.INSTANCE)))
            .toList();
    }

    @Test
    void triangular() {
        assertThat(basis("x^2 + y^2 - 1", "x - y")).containsExactly("x - y", "2 y² - 1");
    }

    @Test
    void linear() {
        assertThat(basis("x + y + z - 6", "x - y", "x + 2 * z - 1")).containsExactly("3 x - 11", "3 y - 11", "3 z + 4");
    }

    @Test
    void noCommonZeros() {
        assertThat(basis("x * y - 1", "x")).containsExactly("1");
    }

    /**
     * @see <a href="https://link.springer.com/book/10.1007/978-3-319-16721-3">Cox, Little, O'Shea, Ideals, Varieties,
     * and Algorithms, chapter 3, §1</a>
     */
    @Test
    void coxLittleOShea() {
        assertThat(basis("x^2 + y + z - 1", "x + y^2 + z - 1", "x + y + z^2 - 1")).containsExactly(
            "z² + x + y - 1",
            "y² - z² - y + z",
            "z⁴ + 2 y z² - z²",
            "z⁶ - 4 z⁴ + 4 z³ - z²");
    }

    @Test
    void zero() {
        assertThat(basis("x - x", "0")).isEmpty();
    }
}

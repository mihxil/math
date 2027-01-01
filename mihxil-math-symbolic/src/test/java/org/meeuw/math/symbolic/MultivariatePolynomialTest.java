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

import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.arithmetic.ast.AST;

import static org.assertj.core.api.Assertions.assertThat;

class MultivariatePolynomialTest {

    private static final List<String> VARIABLES = List.of("x", "y", "z");

    private static MultivariatePolynomial polynomial(String formula) {
        return Simplifier.multivariate(AST.formula(formula, RealField.INSTANCE), VARIABLES, RealField.INSTANCE).orElseThrow();
    }

    /**
     * The greatest common divisor, primitive, by the heuristic algorithm, which finds these, and so by
     * {@link MultivariatePolynomial#gcd} too.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(x + y) * (x - 2 * y + 3)^2                 | (x + y) * (x - 2 * y + 3) * (y^2 + 1)  | (x + y) * (x - 2 * y + 3)",
        "x^2 - y^2                                   | x^2 + 2 * x * y + y^2                  | x + y",
        "x^2 + y^2 + 1                               | x * y - 1                              | 1",
        "(1000 * x * z - 999 * y^2) * (z^3 + x + 7)  | (1000 * x * z - 999 * y^2) * (2 * z - y) | 1000 * x * z - 999 * y^2",
        "6 * (x + y)                                 | 4 * (x + y) * (x - y)                  | x + y",
        "x * y + x * z                               | (y + z)^2                              | y + z",
    })
    void gcd(String a, String b, String expected) {
        MultivariatePolynomial pa = polynomial(a);
        MultivariatePolynomial pb = polynomial(b);
        MultivariatePolynomial gcd = polynomial(expected).normalized();
        assertThat(MultivariatePolynomial.heuristicGcd(pa.normalized(), pb.normalized())).contains(gcd);
        assertThat(MultivariatePolynomial.gcd(pa, pb)).isEqualTo(gcd);
        assertThat(MultivariatePolynomial.gcd(pb, pa)).isEqualTo(gcd);
    }

    /**
     * Factors of degree at least 2 in every variable, which are found by Hensel lifting.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(x^2 + y^2 * z^2 + 1) * (x^2 * y^2 - z^2 + x^2 + 3 * y)                        | 2",
        "(x^3 + y^2 * z^2 + x * y + 1) * (x^2 * y^2 - z^3 + z^2 * x + 3)                | 2",
        "(x^2 * y^2 + z^2 + x) * (x^2 * z^2 + y^2 - z) * (y^2 * z^2 + x^2 + y)          | 3",
        "(x^4 + y^4 + z^4 + 1) * (x^2 * y^2 + y^2 * z^2 - 2)                            | 2",
        "(x^2 + y^2 + 1)^2 * (x^2 - y^2 * z + 2)                                          | 2",
        "x^2 + y^2 * z^2 + 1                                                              | 1",
        "x^4 + y^4 + z^4                                                                  | 1",
    })
    void factor(String formula, int count) {
        MultivariatePolynomial polynomial = polynomial(formula);
        MultivariatePolynomial.Factorization factorization = MultivariatePolynomial.factor(polynomial);
        assertThat(factorization.factors()).hasSize(count);
        MultivariatePolynomial product = MultivariatePolynomial.constant(VARIABLES.size(), factorization.content());
        for (Map.Entry<MultivariatePolynomial, Integer> factor : factorization.factors().entrySet()) {
            assertThat(MultivariatePolynomial.factor(factor.getKey()).factors()).as(factor.getKey().toString()).containsOnlyKeys(factor.getKey());
            for (int i = 0; i < factor.getValue(); i++) {
                product = product.times(factor.getKey());
            }
        }
        assertThat(product).isEqualTo(polynomial);
        assertThat(factorization.content()).isNotEqualTo(RationalNumber.ZERO);
    }
}

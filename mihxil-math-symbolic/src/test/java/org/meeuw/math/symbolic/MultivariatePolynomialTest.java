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

import java.util.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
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
     * The greatest common divisor, primitive, by the modular and the heuristic algorithm, which find these, and so by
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
        assertThat(ModularGcd.gcd(pa.normalized(), pb.normalized())).contains(gcd);
        assertThat(MultivariatePolynomial.heuristicGcd(pa.normalized(), pb.normalized())).contains(gcd);
        assertThat(MultivariatePolynomial.gcd(pa, pb)).isEqualTo(gcd);
        assertThat(MultivariatePolynomial.gcd(pb, pa)).isEqualTo(gcd);
    }

    /**
     * Of random polynomials {@code f}, {@code g} and {@code h} in three variables, the greatest common divisor of
     * {@code f g} and {@code f h} by the modular algorithm is divisible by {@code f}, divides both, and is the same as
     * by the heuristic algorithm, if that finds it.
     */
    @Test
    void modularGcdOfRandomPolynomials() {
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            MultivariatePolynomial f = random(random, 1 + random.nextInt(4));
            MultivariatePolynomial g = random(random, 1 + random.nextInt(4));
            MultivariatePolynomial h = random(random, 1 + random.nextInt(4));
            if (f.isZero() || g.isZero() || h.isZero()) {
                continue;
            }
            MultivariatePolynomial a = f.times(g).normalized();
            MultivariatePolynomial b = f.times(h).normalized();
            Optional<MultivariatePolynomial> gcd = ModularGcd.gcd(a, b);
            assertThat(gcd).as(a + ", " + b).isPresent();
            assertThat(ModularGcd.divides(gcd.get(), a)).as(gcd.get() + " | " + a).isTrue();
            assertThat(ModularGcd.divides(gcd.get(), b)).as(gcd.get() + " | " + b).isTrue();
            if (!f.isConstant()) {
                assertThat(ModularGcd.divides(f.normalized(), gcd.get())).as(f + " | " + gcd.get()).isTrue();
            }
            MultivariatePolynomial.heuristicGcd(a, b).ifPresent(heuristic -> assertThat(gcd.get()).isEqualTo(heuristic.normalized()));
        }
    }

    /**
     * Of random polynomials {@code f} and {@code g} in three variables, the factorization of {@code f g} is a product
     * that is {@code f g}, of at least as many factors.
     */
    @Test
    void factorOfRandomProducts() {
        Random random = new Random(2);
        for (int i = 0; i < 100; i++) {
            MultivariatePolynomial f = random(random, 1 + random.nextInt(3));
            MultivariatePolynomial g = random(random, 1 + random.nextInt(3));
            if (f.isZero() || g.isZero()) {
                continue;
            }
            MultivariatePolynomial polynomial = f.times(g);
            MultivariatePolynomial.Factorization factorization = MultivariatePolynomial.factor(polynomial);
            MultivariatePolynomial product = MultivariatePolynomial.constant(3, factorization.content());
            int count = 0;
            for (Map.Entry<MultivariatePolynomial, Integer> factor : factorization.factors().entrySet()) {
                for (int j = 0; j < factor.getValue(); j++) {
                    product = product.times(factor.getKey());
                    count++;
                }
            }
            assertThat(product).as(polynomial.toString()).isEqualTo(polynomial);
            assertThat(count).as(polynomial.toString()).isGreaterThanOrEqualTo((f.isConstant() ? 0 : 1) + (g.isConstant() ? 0 : 1));
        }
    }

    /**
     * Lifting modulo primes finds a factor with coefficients larger than the primes, by combining them, and finds that
     * a factorization of the value at a point is not one of the polynomial.
     */
    @Test
    void modularHensel() {
        MultivariatePolynomial factor = polynomial("3 * x^2 + 5000000000000 * y * z + 1");
        MultivariatePolynomial other = polynomial("x^2 - 7000000000000 * y + z^2 + 3");
        MultivariatePolynomial product = factor.times(other);
        // at y = 1, z = 2
        ModularHensel.Lifted lifted = ModularHensel.of(product, 0, List.of(1, 2), new int[] {1, 2}).orElseThrow()
            .lift(univariate(10000000000001L, 0, 3), univariate(-6999999999993L, 0, 1));
        assertThat(lifted.factor()).contains(factor);

        MultivariatePolynomial irreducible = polynomial("x^2 - y - z");
        // at y = 1, z = 3: x^2 - 4 = (x - 2) (x + 2)
        ModularHensel.Lifted not = ModularHensel.of(irreducible, 0, List.of(1, 2), new int[] {1, 3}).orElseThrow()
            .lift(univariate(-2, 1), univariate(2, 1));
        assertThat(not).isEqualTo(ModularHensel.Lifted.NOT_A_FACTORIZATION);
    }

    /**
     * Factors with coefficients larger than the primes modulo which they are lifted.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "3 * x^2 + 5000000000000 * y * z + 1 | x^2 * y - 7000000000000 * y + z^2 + 3",
        "x^2 * y^2 + 123456789012345 * z     | x^2 * z - 98765432109876 * y^2 + 1",
    })
    void factorWithLargeCoefficients(String a, String b) {
        MultivariatePolynomial pa = polynomial(a).normalized();
        MultivariatePolynomial pb = polynomial(b).normalized();
        assertThat(MultivariatePolynomial.factor(pa.times(pb)).factors()).containsOnlyKeys(pa, pb);
    }

    private static Polynomial<RationalNumber> univariate(long... coefficients) {
        RationalNumber[] values = new RationalNumber[coefficients.length];
        for (int i = 0; i < coefficients.length; i++) {
            values[i] = RationalNumber.of(coefficients[i], 1);
        }
        return PolynomialRing.RATIONAL_POLYNOMIALS.newElement(values);
    }

    /**
     * A random polynomial in three variables, of at most this degree in each, with a few terms with coefficients from
     * {@code -9} to {@code 9}.
     */
    private static MultivariatePolynomial random(Random random, int degree) {
        Map<MultivariatePolynomial.Exponents, RationalNumber> terms = new HashMap<>();
        int count = 1 + random.nextInt(5);
        for (int t = 0; t < count; t++) {
            int[] exponents = {random.nextInt(degree + 1), random.nextInt(degree + 1), random.nextInt(degree + 1)};
            terms.put(new MultivariatePolynomial.Exponents(exponents), RationalNumber.of(random.nextInt(19) - 9));
        }
        return new MultivariatePolynomial(3, terms);
    }

    /**
     * Factors of degree at least 2 in every variable, and linear ones, which are found by Hensel lifting, and of
     * homogeneous polynomials, which are factored with a variable less.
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
        "(x + y + z - 1) * (x + y + z + 1) * (x^2 + y^2 - z)                              | 3",
        "(x + y + z)^6 - 1                                                                | 4",
        "(2 * x * y - 3) * (x * z + y + 1)                                                | 2",
        "x^6 - y^6                                                                        | 4",
        "x^4 * y^2 - z^6                                                                  | 2",
        "(x^2 + x * y + y^2)^2 * (x - 2 * y) * (3 * x + y)                                | 3",
        "x^3 + y^3 + z^3                                                                  | 1",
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

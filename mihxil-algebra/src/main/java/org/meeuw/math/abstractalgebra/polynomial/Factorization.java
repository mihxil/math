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
package org.meeuw.math.abstractalgebra.polynomial;

import java.math.BigInteger;
import java.util.*;

import org.meeuw.math.abstractalgebra.integers.IntegerElement;
import org.meeuw.math.abstractalgebra.integers.Integers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.text.TextUtils;

/**
 * A polynomial in one variable with rational coefficients as a product of a number and of irreducible polynomials (over
 * the rational numbers), to powers. The factors have integer coefficients, of which the greatest common divisor is
 * {@code 1} (they are primitive), and a positive leading coefficient, so that the factorization is unique (but for the
 * order of the factors).
 *
 * @param constant the number the factors are multiplied by
 * @param factors  the irreducible factors, with how often they occur
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials">Wikipedia: Factorization of polynomials</a>
 * @see <a href="https://en.wikipedia.org/wiki/Gauss%27s_lemma_(polynomials)">Wikipedia: Gauss's lemma (polynomials)</a>
 * @since 1.1
 */
public record Factorization(RationalNumber constant, Map<Polynomial<RationalNumber>, Integer> factors) {

    public Factorization {
        factors = Collections.unmodifiableMap(new LinkedHashMap<>(factors));
    }

    /**
     * The factorization of a polynomial: the powers of the variable it can be divided by, its
     * {@link Polynomial#squareFree() square-free parts}, which give the repeated factors, and the irreducible factors of
     * those, by the algorithm of Zassenhaus. The polynomial {@code 0} is {@code 0} without factors, as is a constant
     * itself.
     */
    public static Factorization of(Polynomial<RationalNumber> polynomial) {
        Map<Polynomial<RationalNumber>, Integer> factors = new LinkedHashMap<>();
        if (polynomial.degree() < 1) {
            return new Factorization(polynomial.getCoefficient(0), factors);
        }
        // the power of the variable
        int lowest = 0;
        while (polynomial.getCoefficient(lowest).isZero()) {
            lowest++;
        }
        PolynomialRing<RationalNumber> ring = polynomial.getStructure();
        Polynomial<RationalNumber> rest = polynomial;
        if (lowest > 0) {
            Polynomial<RationalNumber> x = ring.newElement(RationalNumber.ZERO, RationalNumber.ONE);
            factors.put(x, lowest);
            rest = polynomial.dividedWithRemainder(x.pow(lowest)).quotient();
        }
        for (Map.Entry<Polynomial<RationalNumber>, Integer> part : rest.squareFree().entrySet()) {
            for (Polynomial<IntegerElement> factor : Zassenhaus.factor(primitive(part.getKey()))) {
                factors.merge(factor.map(RationalNumbers.INSTANCE, IntegerElement::toRational), part.getValue(), Integer::sum);
            }
        }
        RationalNumber leading = RationalNumber.ONE;
        for (Map.Entry<Polynomial<RationalNumber>, Integer> factor : factors.entrySet()) {
            leading = leading.times(factor.getKey().getLeadingCoefficient().pow(factor.getValue()));
        }
        return new Factorization(polynomial.getLeadingCoefficient().dividedBy(leading), factors);
    }

    /**
     * The product: the constant times the factors to their powers, which is the polynomial that was factored.
     */
    public Polynomial<RationalNumber> product(PolynomialRing<RationalNumber> ring) {
        Polynomial<RationalNumber> result = ring.newElement(constant);
        for (Map.Entry<Polynomial<RationalNumber>, Integer> factor : factors.entrySet()) {
            result = result.times(factor.getKey().pow(factor.getValue()));
        }
        return result;
    }

    /**
     * The polynomial with rational coefficients times the least common multiple of their denominators, divided by the
     * greatest common divisor of their numerators, with a positive leading coefficient, as one with integer coefficients.
     */
    static Polynomial<IntegerElement> primitive(Polynomial<RationalNumber> polynomial) {
        BigInteger denominators = BigInteger.ONE;
        for (int i = 0; i <= polynomial.degree(); i++) {
            BigInteger d = polynomial.getCoefficient(i).getDenominator();
            denominators = denominators.divide(denominators.gcd(d)).multiply(d);
        }
        BigInteger multiplier = denominators;
        return Zassenhaus.primitive(polynomial.map(Integers.INSTANCE, c ->
            new IntegerElement(c.getNumerator().multiply(multiplier.divide(c.getDenominator())))));
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        if (!constant.isOne() || factors.isEmpty()) {
            result.append(constant);
        }
        factors.forEach((factor, power) -> {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append('(').append(factor).append(')');
            if (power > 1) {
                result.append(TextUtils.superscript(power));
            }
        });
        return result.toString();
    }
}

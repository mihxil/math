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
package org.meeuw.math.abstractalgebra.algebraicnumbers;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.meeuw.math.abstractalgebra.AbelianRingElement;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

/**
 * The smallest field that contains two {@link AlgebraicNumberField fields} {@code ℚ(α)} and {@code ℚ(β)}, their
 * compositum {@code ℚ(α, β)}, as a field {@code ℚ(γ)} of one number {@code γ = α + k β}, a primitive element, with
 * {@code α} and {@code β} written in {@code γ}.
 * <p>
 * The numbers {@code αᵢ + k βⱼ}, for all roots {@code αᵢ} of the minimal polynomial {@code f} of {@code α}, and
 * {@code βⱼ} of that of {@code β}, {@code g}, are the roots of {@code R(x) = res_y(g(y), f(x - k y))}. A {@code k} is
 * taken for which those are all different, so that {@code R} has no repeated factors, which is so for all but finitely
 * many {@code k}. Then {@code ℚ(γ)} contains {@code α} and {@code β}: {@code β} is the only common root of {@code g(y)}
 * and {@code f(γ - k y)}, so the root of their greatest common divisor, of degree 1, and {@code α = γ - k β}. The
 * minimal polynomial of {@code γ} is the factor of {@code R} of which it is a root.
 * <p>
 * If that has the same degree as {@code f}, {@code ℚ(γ)} is {@code ℚ(α)}, which contains {@code β} then: the root of the
 * greatest common divisor of {@code g(y)} and the minimal polynomial of {@code γ} at {@code α + k y}. That field is
 * taken then, so that {@code √2 + ⁴√2} stays in {@code ℚ(⁴√2)}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Primitive_element_theorem">Wikipedia: Primitive element theorem</a>
 * @see <a href="https://en.wikipedia.org/wiki/Compositum">Wikipedia: Compositum</a>
 * @see <a href="https://en.wikipedia.org/wiki/Resultant">Wikipedia: Resultant</a>
 */
final class Composita {

    /**
     * The precision with which {@code α + k β} is compared with the roots of {@code R}, to tell which one {@code γ} is.
     * Our choice: enough to tell roots apart, unless they are closer than this.
     */
    private static final MathContext PRECISION = new MathContext(60);

    private Composita() {
    }

    static AlgebraicNumberField of(AlgebraicNumberField a, AlgebraicNumberField b) {
        Polynomial<RationalNumber> f = a.getMinimalPolynomial();
        Polynomial<RationalNumber> g = b.getMinimalPolynomial();
        BigDecimal alpha = a.generator().approximate(PRECISION);
        BigDecimal beta = b.generator().approximate(PRECISION);
        for (int i = 1; ; i++) {
            // 1, -1, 2, -2, ...
            long k = i % 2 == 1 ? (i + 1) / 2 : -(i / 2);
            Polynomial<RationalNumber> r = resultant(f, g, k);
            if (r.gcd(r.derivative()).degree() > 0) {
                continue;
            }
            AlgebraicNumber gamma = nearest(r, alpha.add(beta.multiply(BigDecimal.valueOf(k)), PRECISION));
            AlgebraicNumberField field = gamma.getStructure();
            Polynomial<RationalNumber> minimal = field.getMinimalPolynomial();
            RationalNumber kr = RationalNumber.of(k);
            if (minimal.degree() == f.degree()) {
                // β, in ℚ(α): the root of gcd(g(y), m(α + k y))
                a.embed(b, root(g, minimal, a, a.generator(), a.element(kr)));
                return a;
            }
            if (minimal.degree() == g.degree()) {
                // α, in ℚ(β): the root of gcd(f(y), m(k β + y))
                b.embed(a, root(f, minimal, b, b.generator().times(kr), b.one()));
                return b;
            }
            // β, in ℚ(γ): the root of gcd(g(y), f(γ - k y))
            AlgebraicNumber betaInGamma = root(g, f, field, field.generator(), field.element(kr.negation()));
            field.embed(b, betaInGamma);
            field.embed(a, field.generator().minus(betaInGamma.times(kr)));
            return field;
        }
    }

    /**
     * {@code R(x) = res_y(g(y), f(x - k y))}, of degree {@code deg(f) deg(g)}, from its values at as many points plus one.
     */
    private static Polynomial<RationalNumber> resultant(Polynomial<RationalNumber> f, Polynomial<RationalNumber> g, long k) {
        int degree = f.degree() * g.degree();
        List<RationalNumber> points = new ArrayList<>();
        List<RationalNumber> values = new ArrayList<>();
        for (int x = 0; x <= degree; x++) {
            RationalNumber point = RationalNumber.of(x);
            Polynomial<RationalNumber> shifted = compose(f, RATIONAL_POLYNOMIALS, point, RationalNumber.of(-k), r -> r);
            points.add(point);
            values.add(g.resultant(shifted));
        }
        return RATIONAL_POLYNOMIALS.interpolate(points, values);
    }

    /**
     * The real root of {@code r} nearest to {@code value}, as the generator of its field.
     */
    private static AlgebraicNumber nearest(Polynomial<RationalNumber> r, BigDecimal value) {
        AlgebraicNumber result = null;
        BigDecimal distance = null;
        for (AlgebraicNumber root : AlgebraicNumberField.realRoots(r)) {
            BigDecimal d = root.approximate(PRECISION).subtract(value).abs();
            if (distance == null || d.compareTo(distance) < 0) {
                result = root;
                distance = d;
            }
        }
        if (result == null) {
            throw new IllegalStateException(r + " has no real roots");
        }
        return result;
    }

    /**
     * The common root, in the field, of {@code p(y)} and {@code q(c₀ + c₁ y)}, of which there is one.
     */
    private static AlgebraicNumber root(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q, AlgebraicNumberField field,
                                        AlgebraicNumber c0, AlgebraicNumber c1) {
        PolynomialRing<AlgebraicNumber> ring = PolynomialRing.of(field, "y");
        Polynomial<AlgebraicNumber> gcd = compose(p, ring, field.zero(), field.one(), field::element)
            .gcd(compose(q, ring, c0, c1, field::element));
        if (gcd.degree() != 1) {
            throw new IllegalStateException("No single common root of " + p + " and " + q + " in " + field + ": " + gcd);
        }
        return gcd.getCoefficient(0).negation().dividedBy(gcd.getCoefficient(1));
    }

    /**
     * {@code p(c₀ + c₁ y)}, in the ring, by Horner's method.
     */
    @SuppressWarnings("unchecked")
    private static <E extends AbelianRingElement<E>> Polynomial<E> compose(
        Polynomial<RationalNumber> p, PolynomialRing<E> ring, E c0, E c1, Function<RationalNumber, E> constant) {
        Polynomial<E> linear = ring.newElement(c0, c1);
        Polynomial<E> result = ring.zero();
        for (int i = p.degree(); i >= 0; i--) {
            result = result.times(linear).plus(ring.newElement(constant.apply(p.getCoefficient(i))));
        }
        return result;
    }
}

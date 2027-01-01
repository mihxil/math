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
            AlgebraicNumber gamma = AlgebraicNumberField.nearest(r, alpha.add(beta.multiply(BigDecimal.valueOf(k)), PRECISION), PRECISION);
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
            field.parts(a, b);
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
     * The common root, in the field, of {@code p(y)} and {@code q(c₀ + c₁ y)}, of which there is one. If {@code c₀} is
     * {@code u γ}, a rational multiple of the generator {@code γ} of the field, and {@code c₁} a rational number
     * {@code v}, it is {@code -s₀(γ) / s₁(γ)}, of the first subresultant {@code s₁(x) y + s₀(x)} of {@code p(y)} and
     * {@code q(u x + v y)}, as polynomials in {@code y}: for {@code x = γ}, of which their greatest common divisor has
     * degree {@code 1}, it is that divisor, times a number that is not zero. Its coefficients {@code s₀} and {@code s₁}
     * are polynomials in {@code x} with rational coefficients, which are interpolated from their values at integers
     * {@code x}, determinants of rational numbers, so that only one number of the field is inverted. Otherwise it is
     * calculated as their greatest common divisor in the field, by the Euclidean algorithm, which inverts numbers of the
     * field in each step, of which the numerators and denominators of the coefficients grow large.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Subresultants">Wikipedia: Polynomial
     * greatest common divisor, Subresultants</a>
     */
    private static AlgebraicNumber root(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q, AlgebraicNumberField field,
                                        AlgebraicNumber c0, AlgebraicNumber c1) {
        Polynomial<RationalNumber> c0Polynomial = c0.getPolynomial();
        Polynomial<RationalNumber> c1Polynomial = c1.getPolynomial();
        if (p.degree() >= 2 && q.degree() >= 1 && field.getDegree() >= 2 && c0Polynomial.degree() == 1 && c0Polynomial.getCoefficient(0).isZero()
            && c1Polynomial.degree() == 0) {
            return subresultantRoot(p, q, field, c0Polynomial.getCoefficient(1), c1Polynomial.getCoefficient(0));
        }
        PolynomialRing<AlgebraicNumber> ring = PolynomialRing.of(field, "y");
        Polynomial<AlgebraicNumber> gcd = compose(p, ring, field.zero(), field.one(), field::element)
            .gcd(compose(q, ring, c0, c1, field::element));
        if (gcd.degree() != 1) {
            throw new IllegalStateException("No single common root of " + p + " and " + q + " in " + field + ": " + gcd);
        }
        return gcd.getCoefficient(0).negation().dividedBy(gcd.getCoefficient(1));
    }

    /**
     * The common root of {@code p(y)} and {@code q(u γ + v y)}, see {@link #root}.
     */
    private static AlgebraicNumber subresultantRoot(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q, AlgebraicNumberField field,
                                                    RationalNumber u, RationalNumber v) {
        int m = p.degree();
        int n = q.degree();
        // the entries of the rows of q(u x + v y) have a degree of at most n in x, and there are m - 1 of those
        int degree = (m - 1) * n;
        List<RationalNumber> points = new ArrayList<>();
        List<RationalNumber> s0 = new ArrayList<>();
        List<RationalNumber> s1 = new ArrayList<>();
        for (int x = 0; x <= degree; x++) {
            RationalNumber point = RationalNumber.of(x);
            Polynomial<RationalNumber> qx = compose(q, RATIONAL_POLYNOMIALS, point.times(u), v, r -> r);
            RationalNumber[] s = firstSubresultant(p, qx);
            points.add(point);
            s0.add(s[0]);
            s1.add(s[1]);
        }
        AlgebraicNumber a0 = field.element(RATIONAL_POLYNOMIALS.interpolate(points, s0));
        AlgebraicNumber a1 = field.element(RATIONAL_POLYNOMIALS.interpolate(points, s1));
        if (a1.isZero()) {
            throw new IllegalStateException("No single common root of " + p + " and " + q + " in " + field);
        }
        return a0.negation().dividedBy(a1);
    }

    /**
     * The coefficients {@code s₀} and {@code s₁} of the first subresultant {@code s₁ y + s₀} of two polynomials of
     * degrees {@code m ≥ 2} and {@code n ≥ 1}: the determinants of the matrix of the coefficients of
     * {@code yⁿ⁻² a, ..., a, yᵐ⁻² b, ..., b} in the columns of {@code yᵐ⁺ⁿ⁻², ..., y²}, and that of {@code y⁰}, or
     * {@code y¹}.
     */
    private static RationalNumber[] firstSubresultant(Polynomial<RationalNumber> a, Polynomial<RationalNumber> b) {
        int m = a.degree();
        int n = b.degree();
        int size = m + n - 2;
        // the coefficients of the rows, by degree, highest first, in m + n - 1 columns
        RationalNumber[][] rows = new RationalNumber[size][m + n - 1];
        int row = 0;
        for (int i = n - 2; i >= 0; i--) {
            fill(rows[row++], a, i, m + n - 2);
        }
        for (int i = m - 2; i >= 0; i--) {
            fill(rows[row++], b, i, m + n - 2);
        }
        RationalNumber[] result = new RationalNumber[2];
        for (int j = 0; j <= 1; j++) {
            RationalNumber[][] matrix = new RationalNumber[size][size];
            for (int r = 0; r < size; r++) {
                // the columns of yᵐ⁺ⁿ⁻² ... y², which are the first m + n - 3, and that of yʲ
                System.arraycopy(rows[r], 0, matrix[r], 0, size - 1);
                matrix[r][size - 1] = rows[r][m + n - 2 - j];
            }
            result[j] = determinant(matrix);
        }
        return result;
    }

    /**
     * The coefficients of {@code yⁱ p}, by degree from {@code top} down to {@code 0}.
     */
    private static void fill(RationalNumber[] row, Polynomial<RationalNumber> p, int shift, int top) {
        for (int d = top; d >= 0; d--) {
            int k = d - shift;
            row[top - d] = k >= 0 && k <= p.degree() ? p.getCoefficient(k) : RationalNumber.ZERO;
        }
    }

    /**
     * The determinant, by Gaussian elimination.
     */
    private static RationalNumber determinant(RationalNumber[][] matrix) {
        int size = matrix.length;
        RationalNumber[][] a = new RationalNumber[size][];
        for (int i = 0; i < size; i++) {
            a[i] = matrix[i].clone();
        }
        RationalNumber result = RationalNumber.ONE;
        for (int c = 0; c < size; c++) {
            int pivot = c;
            while (pivot < size && a[pivot][c].isZero()) {
                pivot++;
            }
            if (pivot == size) {
                return RationalNumber.ZERO;
            }
            if (pivot != c) {
                RationalNumber[] swap = a[pivot];
                a[pivot] = a[c];
                a[c] = swap;
                result = result.negation();
            }
            result = result.times(a[c][c]);
            for (int r = c + 1; r < size; r++) {
                if (a[r][c].isZero()) {
                    continue;
                }
                RationalNumber factor = a[r][c].dividedBy(a[c][c]);
                for (int k = c; k < size; k++) {
                    a[r][k] = a[r][k].minus(factor.times(a[c][k]));
                }
            }
        }
        return result;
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

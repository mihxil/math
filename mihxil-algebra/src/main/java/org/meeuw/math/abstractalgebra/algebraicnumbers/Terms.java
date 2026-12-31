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

import java.math.BigInteger;
import java.util.*;

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

/**
 * An algebraic number written as a sum of rational numbers times products of powers of <em>atomic</em> generators: the
 * {@link AlgebraicNumberField#generator() generators} of fields that are not a
 * {@link AlgebraicNumberField#getParts() compositum}. Like {@code √2 + √3}, rather than as a polynomial in the generator
 * of {@code ℚ(√2 + √3)}.
 * <p>
 * A number of a compositum is written in a basis of it of products {@code aⁱ bʲ} of powers of the generators of its
 * parts, chosen in that order (by {@code j}, and then by {@code i}), of which the numbers are written like that too.
 * Powers of a generator that is an {@code n}-th root are reduced with its {@code n}-th power, the
 * {@link AlgebraicNumberField#getRadicand() radicand}, or, of the root of an integer, if an integer can be taken out of
 * them, with {@link #realRoot(RationalNumber, int)}: {@code (∛4)² = 2 ∛2}, and other powers by the minimal polynomial.
 * A generator of a quadratic field that is not a square root
 * itself is written with one: {@code φ = 1/2 + √5/2}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Basis_(linear_algebra)">Wikipedia: Basis (linear algebra)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Gaussian_elimination">Wikipedia: Gaussian elimination</a>
 */
final class Terms {

    /**
     * Below which primes the factors of a radicand that are {@code n}-th powers are taken out of an {@code n}-th root,
     * so that {@code √8} is {@code 2 √2}, and {@code ∛16} is {@code 2 ∛2}. Our choice.
     */
    private static final int MAX_PRIME = 10_000;

    /**
     * A basis of a compositum: the exponents {@code (i, j)} of {@code aⁱ bʲ}, and the inverse of the matrix of which
     * the columns are their coefficients, which gives the coordinates of a number in it.
     */
    record Basis(List<int[]> exponents, RationalNumber[][] inverse) {
    }

    private Terms() {
    }

    /**
     * The number, as rational coefficients of products of powers of atomic generators. The empty product is
     * {@code 1}; {@code 0} has no terms.
     */
    static Map<Map<AlgebraicNumber, Integer>, RationalNumber> of(AlgebraicNumber number) {
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = raw(number);
        while (true) {
            Map<Map<AlgebraicNumber, Integer>, RationalNumber> next = reduced(result);
            if (next == null) {
                return result;
            }
            result = next;
        }
    }

    private static Map<Map<AlgebraicNumber, Integer>, RationalNumber> raw(AlgebraicNumber number) {
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = new LinkedHashMap<>();
        if (number.isRational()) {
            add(result, Map.of(), number.toRational());
            return result;
        }
        AlgebraicNumberField field = number.getStructure();
        Polynomial<RationalNumber> polynomial = number.getPolynomial();
        List<AlgebraicNumberField> parts = field.getParts();
        if (parts.isEmpty()) {
            if (field.getDegree() == 2 && !isRoot(field)) {
                return quadratic(field, polynomial);
            }
            Optional<AlgebraicNumber> radicand = field.getRadicand();
            if (radicand.isPresent() && radicand.get().isRational() && field.getDegree() == field.getRootIndex() && !isRoot(field)) {
                return ofRoot(realRoot(radicand.get().toRational(), field.getRootIndex()), polynomial);
            }
            AlgebraicNumber generator = field.generator();
            for (int k = 0; k <= polynomial.degree(); k++) {
                add(result, k == 0 ? Map.of() : Map.of(generator, k), polynomial.getCoefficient(k));
            }
            return result;
        }
        Basis basis = basis(field);
        RationalNumber[] coordinates = times(basis.inverse(), vector(number, field.getDegree()));
        for (int k = 0; k < coordinates.length; k++) {
            if (coordinates[k].isZero()) {
                continue;
            }
            int[] exponents = basis.exponents().get(k);
            RationalNumber coordinate = coordinates[k];
            Map<Map<AlgebraicNumber, Integer>, RationalNumber> product = product(
                raw(power(parts.get(0).generator(), exponents[0])),
                raw(power(parts.get(1).generator(), exponents[1])));
            product.forEach((key, c) -> add(result, key, c.times(coordinate)));
        }
        return result;
    }

    /**
     * The polynomial in a generator that is the root of a rational number that is not written as such, like
     * {@code ⁶√(1/32)}, written with the root as {@link #realRoot(RationalNumber, int)} makes it, as {@code ⁶√2 / 2}, and
     * {@code ⁶√108} as {@code √3 ∛2}.
     */
    private static Map<Map<AlgebraicNumber, Integer>, RationalNumber> ofRoot(AlgebraicNumber root, Polynomial<RationalNumber> p) {
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> rootTerms = raw(root);
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> power = new LinkedHashMap<>();
        add(power, Map.of(), RationalNumber.ONE);
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = new LinkedHashMap<>();
        for (int k = 0; k <= p.degree(); k++) {
            RationalNumber coefficient = p.getCoefficient(k);
            power.forEach((key, c) -> add(result, key, c.times(coefficient)));
            power = product(power, rootTerms);
        }
        return result;
    }

    /**
     * {@code p₀ + p₁ g}, with {@code g = -b/2 ± √D} the root of {@code x² + b x + c}, and {@code D = b²/4 - c}, as
     * {@code p₀ - p₁ b/2 ± p₁ √D}.
     */
    private static Map<Map<AlgebraicNumber, Integer>, RationalNumber> quadratic(AlgebraicNumberField field, Polynomial<RationalNumber> p) {
        Polynomial<RationalNumber> minimal = field.getMinimalPolynomial();
        RationalNumber b = minimal.getCoefficient(1);
        RationalNumber d = b.times(b).dividedBy(4).minus(minimal.getCoefficient(0));
        AlgebraicNumber root = squareRoot(d);
        // the larger root has index 1
        RationalNumber sign = field.getIndex() == 1 ? RationalNumber.ONE : RationalNumber.ONE.negation();
        RationalNumber p0 = p.getCoefficient(0);
        RationalNumber p1 = p.getCoefficient(1);
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = new LinkedHashMap<>();
        add(result, Map.of(), p0.minus(p1.times(b).dividedBy(2)));
        raw(root).forEach((key, c) -> add(result, key, c.times(p1).times(sign)));
        return result;
    }

    /**
     * The terms again, with one power of a generator that is too high reduced, or {@code null} if there is none.
     */
    private static Map<Map<AlgebraicNumber, Integer>, RationalNumber> reduced(Map<Map<AlgebraicNumber, Integer>, RationalNumber> terms) {
        for (Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber> term : terms.entrySet()) {
            for (Map.Entry<AlgebraicNumber, Integer> factor : term.getKey().entrySet()) {
                AlgebraicNumber generator = factor.getKey();
                int exponent = factor.getValue();
                AlgebraicNumberField field = generator.getStructure();
                Optional<AlgebraicNumber> radicand = field.getRadicand();
                Map<Map<AlgebraicNumber, Integer>, RationalNumber> replacement;
                Map<AlgebraicNumber, Integer> rest = new LinkedHashMap<>(term.getKey());
                rest.remove(generator);
                int n = field.getRootIndex();
                if (radicand.isPresent() && exponent >= n) {
                    // g^e = r^(e / n) g^(e % n)
                    if (exponent % n != 0) {
                        rest.put(generator, exponent % n);
                    }
                    replacement = raw(power(radicand.get(), exponent / n));
                } else if (exponent >= field.getDegree()) {
                    replacement = raw(power(generator, exponent));
                } else if (exponent > 1 && radicand.isPresent() && isRoot(field) && radicand.get().toRational().getDenominator().equals(BigInteger.ONE)
                    && !IntegerUtils.simplifiedRoot(radicand.get().toRational().getNumerator().pow(exponent), n, MAX_PRIME).outside().equals(BigInteger.ONE)) {
                    // (∛4)² = ∛16 = 2 ∛2
                    rest.remove(generator);
                    replacement = raw(realRoot(radicand.get().toRational().pow(exponent), n));
                } else {
                    continue;
                }
                Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = new LinkedHashMap<>(terms);
                result.remove(term.getKey());
                Map<Map<AlgebraicNumber, Integer>, RationalNumber> restTerm = new LinkedHashMap<>();
                restTerm.put(rest, term.getValue());
                product(restTerm, replacement).forEach((key, c) -> add(result, key, c));
                return result;
            }
        }
        return null;
    }

    /**
     * Whether the generator of the field is the {@code n}-th root of an integer without {@code n}-th powers as factors,
     * as {@link #realRoot(RationalNumber, int)} makes it, so that it is written as that, like {@code √2}, or
     * {@code ∛2}. Others, like the root of {@code x² - 1/2}, are written with such a root ({@code √2 / 2}), or
     * ({@code x² - x - 1}) with one plus a rational number.
     */
    static boolean isRoot(AlgebraicNumberField field) {
        Optional<AlgebraicNumber> radicand = field.getRadicand();
        int n = field.getRootIndex();
        if (field.getDegree() != n || radicand.isEmpty() || !radicand.get().isRational()) {
            return false;
        }
        AlgebraicNumber root = realRoot(radicand.get().toRational(), n);
        Polynomial<RationalNumber> polynomial = root.getPolynomial();
        return root.getStructure() == field
            && polynomial.degree() == 1 && polynomial.getCoefficient(0).isZero() && polynomial.getCoefficient(1).isOne();
    }

    /**
     * The square root of a non-negative rational number, see {@link #realRoot(RationalNumber, int)}.
     */
    static AlgebraicNumber squareRoot(RationalNumber r) {
        return realRoot(r, 2);
    }

    /**
     * The real {@code n}-th root of a rational number (the non-negative one, if {@code n} is even), as a rational number
     * times a product of roots {@code ᵐ√d} of positive integers {@code d} without {@code m}-th powers as factors, for
     * {@code m} dividing {@code n}, one for each {@code m}: {@code ⁿ√(a / b) = ⁿ√(a bⁿ⁻¹) / b}, and of
     * {@code a bⁿ⁻¹ = ∏ pᵉ} each {@code p^(e / n)} is {@code p^⌊e / n⌋} times {@code ᵐ√(pᵏ)}, for
     * {@code e mod n = k n / m}, with {@code k} and {@code m} coprime, and those of the same {@code m} are one root. So
     * {@code √8} is {@code 2 √2}, {@code √(1/2)} is {@code √2 / 2}, {@code ∛(-16)} is {@code -2 ∛2}, {@code ∜4} is
     * {@code √2}, and {@code ⁶√108} is {@code √3 ∛2}, see {@link IntegerUtils#simplifiedRoot(BigInteger, int, long)},
     * with primes below {@link #MAX_PRIME}. Then {@code xᵐ - d} is the minimal polynomial of each root, as {@code d}
     * is no {@code p}-th power for any prime {@code p} that divides {@code m}, which
     * {@link AlgebraicNumberField#of(org.meeuw.math.abstractalgebra.polynomial.Polynomial, int)} checks, as it must be
     * irreducible. An {@code n}-th power has its rational root.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Simplified_form_of_a_radical_expression">Wikipedia: nth root, Simplified form of a radical expression</a>
     */
    static AlgebraicNumber realRoot(RationalNumber r, int n) {
        if (r.signum() < 0) {
            if (n % 2 == 0) {
                throw new IllegalArgumentException("No real root " + n + " of " + r);
            }
            return realRoot(r.negation(), n).negation();
        }
        BigInteger b = r.getDenominator();
        if (r.isZero()) {
            return AlgebraicNumberField.RATIONALS.zero();
        }
        IntegerUtils.SimplifiedRoot root = IntegerUtils.simplifiedRoot(r.getNumerator().multiply(b.pow(n - 1)), n, MAX_PRIME);
        AlgebraicNumber result = AlgebraicNumberField.RATIONALS.element(RationalNumber.of(root.outside(), b));
        for (Map.Entry<Integer, BigInteger> radicand : root.radicands().entrySet()) {
            int m = radicand.getKey();
            RationalNumber[] coefficients = new RationalNumber[m + 1];
            Arrays.fill(coefficients, RationalNumber.ZERO);
            coefficients[0] = RationalNumber.of(radicand.getValue()).negation();
            coefficients[m] = RationalNumber.ONE;
            AlgebraicNumberField field = AlgebraicNumberField.of(RATIONAL_POLYNOMIALS.newElement(coefficients), m % 2 == 0 ? 1 : 0);
            result = result.times(field.generator());
        }
        return result;
    }

    private static Basis basis(AlgebraicNumberField field) {
        Basis basis = field.basis;
        if (basis == null) {
            int d = field.getDegree();
            AlgebraicNumberField a = field.getParts().get(0);
            AlgebraicNumberField b = field.getParts().get(1);
            AlgebraicNumber ag = a.generator().in(field);
            AlgebraicNumber bg = b.generator().in(field);
            List<int[]> exponents = new ArrayList<>();
            List<RationalNumber[]> columns = new ArrayList<>();
            // rows in echelon form, with their pivots, to tell whether a vector is independent of those before
            List<RationalNumber[]> echelon = new ArrayList<>();
            List<Integer> pivots = new ArrayList<>();
            AlgebraicNumber bj = field.one();
            for (int j = 0; j < b.getDegree() && exponents.size() < d; j++) {
                AlgebraicNumber product = bj;
                for (int i = 0; i < a.getDegree() && exponents.size() < d; i++) {
                    RationalNumber[] v = vector(product, d);
                    RationalNumber[] reduced = v.clone();
                    for (int r = 0; r < echelon.size(); r++) {
                        RationalNumber f = reduced[pivots.get(r)];
                        if (!f.isZero()) {
                            for (int c = 0; c < d; c++) {
                                reduced[c] = reduced[c].minus(echelon.get(r)[c].times(f));
                            }
                        }
                    }
                    int pivot = firstNonZero(reduced);
                    if (pivot >= 0) {
                        RationalNumber p = reduced[pivot];
                        for (int c = 0; c < d; c++) {
                            reduced[c] = reduced[c].dividedBy(p);
                        }
                        // keep the earlier rows zero in this pivot too
                        for (RationalNumber[] row : echelon) {
                            RationalNumber f = row[pivot];
                            if (!f.isZero()) {
                                for (int c = 0; c < d; c++) {
                                    row[c] = row[c].minus(reduced[c].times(f));
                                }
                            }
                        }
                        echelon.add(reduced);
                        pivots.add(pivot);
                        exponents.add(new int[]{i, j});
                        columns.add(v);
                    }
                    product = product.times(ag);
                }
                bj = bj.times(bg);
            }
            if (exponents.size() != d) {
                throw new IllegalStateException("No basis of " + field + " in its parts " + field.getParts());
            }
            basis = new Basis(List.copyOf(exponents), inverse(columns));
            field.basis = basis;
        }
        return basis;
    }

    private static int firstNonZero(RationalNumber[] v) {
        for (int i = 0; i < v.length; i++) {
            if (!v[i].isZero()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The inverse of the matrix with these columns, by Gauss-Jordan elimination.
     */
    private static RationalNumber[][] inverse(List<RationalNumber[]> columns) {
        int d = columns.size();
        RationalNumber[][] a = new RationalNumber[d][2 * d];
        for (int r = 0; r < d; r++) {
            for (int c = 0; c < d; c++) {
                a[r][c] = columns.get(c)[r];
                a[r][d + c] = r == c ? RationalNumber.ONE : RationalNumber.ZERO;
            }
        }
        for (int c = 0; c < d; c++) {
            int pivot = c;
            while (a[pivot][c].isZero()) {
                pivot++;
            }
            RationalNumber[] swap = a[pivot];
            a[pivot] = a[c];
            a[c] = swap;
            RationalNumber p = a[c][c];
            for (int k = 0; k < 2 * d; k++) {
                a[c][k] = a[c][k].dividedBy(p);
            }
            for (int r = 0; r < d; r++) {
                RationalNumber f = a[r][c];
                if (r != c && !f.isZero()) {
                    for (int k = 0; k < 2 * d; k++) {
                        a[r][k] = a[r][k].minus(a[c][k].times(f));
                    }
                }
            }
        }
        RationalNumber[][] result = new RationalNumber[d][d];
        for (int r = 0; r < d; r++) {
            System.arraycopy(a[r], d, result[r], 0, d);
        }
        return result;
    }

    private static RationalNumber[] times(RationalNumber[][] matrix, RationalNumber[] vector) {
        RationalNumber[] result = new RationalNumber[matrix.length];
        for (int r = 0; r < matrix.length; r++) {
            RationalNumber sum = RationalNumber.ZERO;
            for (int c = 0; c < vector.length; c++) {
                sum = sum.plus(matrix[r][c].times(vector[c]));
            }
            result[r] = sum;
        }
        return result;
    }

    private static RationalNumber[] vector(AlgebraicNumber number, int d) {
        RationalNumber[] result = new RationalNumber[d];
        Polynomial<RationalNumber> polynomial = number.getPolynomial();
        for (int i = 0; i < d; i++) {
            result[i] = i <= polynomial.degree() ? polynomial.getCoefficient(i) : RationalNumber.ZERO;
        }
        return result;
    }

    private static AlgebraicNumber power(AlgebraicNumber number, int exponent) {
        AlgebraicNumber result = number.getStructure().one();
        for (int i = 0; i < exponent; i++) {
            result = result.times(number);
        }
        return result;
    }

    private static Map<Map<AlgebraicNumber, Integer>, RationalNumber> product(
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> a, Map<Map<AlgebraicNumber, Integer>, RationalNumber> b) {
        Map<Map<AlgebraicNumber, Integer>, RationalNumber> result = new LinkedHashMap<>();
        a.forEach((ka, ca) -> b.forEach((kb, cb) -> {
            Map<AlgebraicNumber, Integer> key = new LinkedHashMap<>(ka);
            kb.forEach((g, e) -> key.merge(g, e, Integer::sum));
            add(result, key, ca.times(cb));
        }));
        return result;
    }

    private static void add(Map<Map<AlgebraicNumber, Integer>, RationalNumber> terms, Map<AlgebraicNumber, Integer> key, RationalNumber coefficient) {
        if (coefficient.isZero()) {
            return;
        }
        Map<AlgebraicNumber, Integer> k = Map.copyOf(key);
        RationalNumber sum = terms.getOrDefault(k, RationalNumber.ZERO).plus(coefficient);
        if (sum.isZero()) {
            terms.remove(k);
        } else {
            terms.put(k, sum);
        }
    }
}

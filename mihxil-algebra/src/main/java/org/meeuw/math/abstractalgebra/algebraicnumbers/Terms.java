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
 * Powers of a generator that is a square root are reduced with its square, the {@link AlgebraicNumberField#getRadicand()
 * radicand}, and other powers by the minimal polynomial. A generator of a quadratic field that is not a square root
 * itself is written with one: {@code φ = 1/2 + √5/2}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Basis_(linear_algebra)">Wikipedia: Basis (linear algebra)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Gaussian_elimination">Wikipedia: Gaussian elimination</a>
 */
final class Terms {

    /**
     * Below which primes the square factors of a radicand are taken out, so that {@code √8} is {@code 2 √2}. Our choice.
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
            if (field.getDegree() == 2 && !isSquareRoot(field)) {
                return quadratic(field, polynomial);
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
                if (radicand.isPresent() && exponent >= 2) {
                    // g^e = r^(e / 2) g^(e % 2)
                    if (exponent % 2 == 1) {
                        rest.put(generator, 1);
                    }
                    replacement = raw(power(radicand.get(), exponent / 2));
                } else if (exponent >= field.getDegree()) {
                    replacement = raw(power(generator, exponent));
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
     * Whether the generator of the field is the square root of an integer without square factors, as
     * {@link #squareRoot(RationalNumber)} makes it, so that it is written as that, like {@code √2}. Others, like the
     * root of {@code x² - 1/2}, are written with such a square root ({@code √2 / 2}), or ({@code x² - x - 1}) with
     * one plus a rational number.
     */
    static boolean isSquareRoot(AlgebraicNumberField field) {
        Optional<AlgebraicNumber> radicand = field.getRadicand();
        if (field.getDegree() != 2 || radicand.isEmpty() || !radicand.get().isRational()) {
            return false;
        }
        Polynomial<RationalNumber> root = squareRoot(radicand.get().toRational()).getPolynomial();
        return squareRoot(radicand.get().toRational()).getStructure() == field
            && root.degree() == 1 && root.getCoefficient(0).isZero() && root.getCoefficient(1).isOne();
    }

    /**
     * The square root of a positive rational number that is not a square, as a rational number times the generator
     * of {@code ℚ(√d)}, with {@code d} an integer without square factors (below {@link #MAX_PRIME}): so {@code √8} is
     * {@code 2 √2}, and {@code √(1/2)} is {@code √2 / 2}. A square has its rational square root.
     */
    static AlgebraicNumber squareRoot(RationalNumber r) {
        // √(n / m) = √(n m) / m
        BigInteger m = r.getDenominator();
        BigInteger n = r.getNumerator().multiply(m);
        BigInteger square = BigInteger.ONE;
        for (int p = 2; p < MAX_PRIME && BigInteger.valueOf((long) p * p).compareTo(n) <= 0; p++) {
            BigInteger p2 = BigInteger.valueOf((long) p * p);
            while (n.mod(p2).signum() == 0) {
                n = n.divide(p2);
                square = square.multiply(BigInteger.valueOf(p));
            }
        }
        BigInteger root = n.sqrt();
        if (root.multiply(root).equals(n)) {
            square = square.multiply(root);
            n = BigInteger.ONE;
        }
        RationalNumber coefficient = RationalNumber.of(square, m);
        if (n.equals(BigInteger.ONE)) {
            return AlgebraicNumberField.RATIONALS.element(coefficient);
        }
        AlgebraicNumberField field = AlgebraicNumberField.of(
            RATIONAL_POLYNOMIALS.newElement(RationalNumber.of(n).negation(), RationalNumber.ZERO, RationalNumber.ONE), 1);
        return field.generator().times(coefficient);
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

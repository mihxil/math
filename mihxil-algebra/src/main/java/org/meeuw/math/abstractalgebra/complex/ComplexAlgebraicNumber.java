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
package org.meeuw.math.abstractalgebra.complex;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.ExactRootElement;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.polynomial.Factorization;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;

import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

/**
 * An algebraic number {@code a + b i}, an element of {@link ComplexAlgebraicNumbers ℚ̄}, with
 * {@link AlgebraicNumber real algebraic numbers} {@code a} and {@code b}.
 *
 * @since 1.1
 */
public class ComplexAlgebraicNumber extends AbstractComplexNumber<ComplexAlgebraicNumber, AlgebraicNumber, RealAlgebraicNumbers, BigDecimalElement>
    implements ExactRootElement<ComplexAlgebraicNumber> {

    public static ComplexAlgebraicNumber of(AlgebraicNumber real, AlgebraicNumber imaginary) {
        return new ComplexAlgebraicNumber(real, imaginary);
    }

    public static ComplexAlgebraicNumber of(RationalNumber real) {
        return new ComplexAlgebraicNumber(RealAlgebraicNumbers.INSTANCE.of(real), RealAlgebraicNumbers.INSTANCE.zero());
    }

    public ComplexAlgebraicNumber(AlgebraicNumber real, AlgebraicNumber imaginary) {
        super(real, imaginary);
    }

    @Override
    public @NonNull ComplexAlgebraicNumbers getStructure() {
        return ComplexAlgebraicNumbers.INSTANCE;
    }

    @Override
    ComplexAlgebraicNumber _of(AlgebraicNumber real, AlgebraicNumber imaginary) {
        return new ComplexAlgebraicNumber(real, imaginary);
    }

    /**
     * Whether it is a rational number.
     */
    public boolean isRational() {
        return imaginary.isZero() && real.isRational();
    }

    /**
     * The {@link #exactSqrt() principal square root}.
     */
    public ComplexAlgebraicNumber sqrt() {
        return exactSqrt();
    }

    /**
     * The principal square root, exactly: the one with a positive real part, or, if that is zero, a non-negative
     * imaginary part. Of {@code a + b i} it is {@code p + q i}, with {@code p = √((r + a) / 2)}, and
     * {@code q = ±√((r - a) / 2)}, with the sign of {@code b}, for {@code r = √(a² + b²)}, its absolute value.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Square_root#Algebraic_formula">Wikipedia: Square root, Algebraic
     * formula</a>
     */
    @Override
    public ComplexAlgebraicNumber exactSqrt() {
        if (imaginary.isZero()) {
            return real.signum() >= 0 ? _of(real.squareRoot(), imaginary) : _of(RealAlgebraicNumbers.INSTANCE.zero(), real.negation().squareRoot());
        }
        AlgebraicNumber r = real.times(real).plus(imaginary.times(imaginary)).squareRoot();
        AlgebraicNumber p = r.plus(real).dividedBy(2).squareRoot();
        AlgebraicNumber q = r.minus(real).dividedBy(2).squareRoot();
        return _of(p, imaginary.signum() < 0 ? q.negation() : q);
    }

    /**
     * The principal {@code n}-th root, exactly: the root {@code w} with the argument {@code θ / n}, for {@code θ} the
     * argument of this number, in {@code (-π, π]}. So of a positive real number it is its
     * {@link AlgebraicNumber#realRoot(int) real root}, like {@code ∛2}, but {@code ∛-8} is {@code 1 + √3 i}, and
     * {@code ∛i} is {@code √3 / 2 + i / 2}. The square root is the {@link #exactSqrt() principal square root}.
     * <p>
     * Its real part {@code p} is a root of a polynomial with rational coefficients: with {@code s = |w|² = ⁿ√(a² + b²)},
     * and {@code q² = s - p²}, the real part of {@code (p + q i)ⁿ} is a polynomial {@code f(p)} in {@code p} (with
     * coefficients of the field of {@code a} and {@code s}), which is {@code a}. The norm of {@code f(x) - a} to the
     * rational numbers is calculated as {@code res_t(m(t), f(x) - a)}, for {@code m} the minimal polynomial of the
     * generator of that field, by interpolating it in as many integers {@code x} as needed. Of its roots it is the one
     * that is nearest to an approximation of {@code p} (with 60 digits, our choice), by Newton's method. Then {@code q}
     * is the common root of the real part of {@code (p + q i)ⁿ} minus {@code a}, and its imaginary part minus {@code b},
     * as polynomials in {@code q}: the root of their greatest common divisor, of degree {@code 1}, or, of a negative
     * real number, of degree {@code 2}, with the roots {@code ±q}, of which it is the positive one. So it is in the field
     * of {@code p}, {@code a} and {@code b}. Of a cube root it follows directly from {@code p}, if {@code 8 p³ + a ≠ 0}:
     * {@code q = 3 p b / (8 p³ + a)}, as {@code 8 p³ + a = 3 p (3 p² - q²)} and {@code b = q (3 p² - q²)}.
     *
     * @param n the index of the root, at least {@code 1}
     * @throws IllegalArgumentException if {@code n} is smaller than {@code 1}
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Complex_roots">Wikipedia: nth root, Complex roots</a>
     * @see <a href="https://en.wikipedia.org/wiki/Field_norm">Wikipedia: Field norm</a>
     * @see <a href="https://en.wikipedia.org/wiki/Resultant">Wikipedia: Resultant</a>
     * @since 1.1
     */
    @Override
    public ComplexAlgebraicNumber exactRoot(int n) {
        if (n < 1) {
            throw new IllegalArgumentException("No root " + n);
        }
        if (n == 1 || isZero()) {
            return this;
        }
        if (n == 2) {
            return exactSqrt();
        }
        if (imaginary.isZero() && real.signum() > 0) {
            return _of(real.realRoot(n), imaginary);
        }
        AlgebraicNumber s = real.times(real).plus(imaginary.times(imaginary)).realRoot(n);
        AlgebraicNumberField field = field(real, s);
        Polynomial<RationalNumber> m = field.getMinimalPolynomial();
        Polynomial<RationalNumber> a = rational(real.in(field).getPolynomial());
        Polynomial<RationalNumber> sq = rational(s.in(field).getPolynomial());
        List<RationalNumber> points = new ArrayList<>();
        List<RationalNumber> values = new ArrayList<>();
        for (int x = 0; x <= n * m.degree(); x++) {
            RationalNumber point = RationalNumber.of(x);
            points.add(point);
            values.add(m.resultant(realPartOfPower(point, sq, n).minus(a)));
        }
        Polynomial<RationalNumber> norm = RATIONAL_POLYNOMIALS.interpolate(points, values);
        MathContext context = new MathContext(60);
        BigDecimal[] approximation = approximateRoot(n, context);
        AlgebraicNumber p = nearestRoot(norm, approximation[0], context);
        AlgebraicNumberField common = field(p, field(real, imaginary).generator());
        if (n == 3) {
            // (p + q i)³ = p³ - 3 p q² + (3 p² q - q³) i, so 8 p³ + a = 3 p (3 p² - q²), and b = q (3 p² - q²): without
            // the greatest common divisor below, which is slow, as its coefficients are of a number field
            AlgebraicNumber pc = p.in(common);
            AlgebraicNumber pCubed = pc.times(pc).times(pc);
            AlgebraicNumber denominator = pCubed.times(8).plus(real.in(common));
            if (!denominator.isZero()) {
                return _of(p, pc.times(3).times(imaginary.in(common)).dividedBy(denominator));
            }
        }
        PolynomialRing<AlgebraicNumber> ring = PolynomialRing.of(common, "q");
        Polynomial<AlgebraicNumber> re = powerPart(ring, p.in(common), n, 0).minus(ring.newElement(real.in(common)));
        Polynomial<AlgebraicNumber> im = powerPart(ring, p.in(common), n, 1).minus(ring.newElement(imaginary.in(common)));
        Polynomial<AlgebraicNumber> gcd = re.gcd(im);
        if (gcd.degree() == 1) {
            return _of(p, gcd.getCoefficient(0).negation().dividedBy(gcd.getCoefficient(1)));
        }
        if (gcd.degree() == 2 && gcd.getCoefficient(1).isZero()) {
            // a negative real number: the roots q and -q
            return _of(p, gcd.getCoefficient(0).dividedBy(gcd.getCoefficient(2)).negation().squareRoot());
        }
        throw new IllegalStateException("No single imaginary part of the root " + n + " of " + this + " with real part " + p + ": " + gcd);
    }

    /**
     * The real ({@code odd = 0}) or imaginary ({@code odd = 1}) part of {@code (p + q i)ⁿ}, as a polynomial in
     * {@code q}: the sum of {@code C(n, k) (-1)^((k - odd) / 2) pⁿ⁻ᵏ qᵏ}, for the {@code k} that are even, or odd.
     */
    @SuppressWarnings("unchecked")
    private static Polynomial<AlgebraicNumber> powerPart(PolynomialRing<AlgebraicNumber> ring, AlgebraicNumber p, int n, int odd) {
        AlgebraicNumber zero = p.getStructure().zero();
        AlgebraicNumber[] coefficients = new AlgebraicNumber[n + 1];
        BigInteger binomial = BigInteger.ONE;
        for (int k = 0; k <= n; k++) {
            if (k % 2 == odd) {
                AlgebraicNumber c = p.pow(n - k).times(binomial);
                coefficients[k] = ((k - odd) / 2) % 2 == 1 ? c.negation() : c;
            } else {
                coefficients[k] = zero;
            }
            binomial = binomial.multiply(BigInteger.valueOf(n - k)).divide(BigInteger.valueOf(k + 1));
        }
        return ring.newElement(coefficients);
    }

    /**
     * The field that both numbers are in.
     */
    private static AlgebraicNumberField field(AlgebraicNumber a, AlgebraicNumber b) {
        if (a.isRational()) {
            return b.getStructure();
        }
        if (b.isRational()) {
            return a.getStructure();
        }
        return a.getStructure().compositum(b.getStructure());
    }

    private static Polynomial<RationalNumber> rational(Polynomial<RationalNumber> polynomial) {
        return RATIONAL_POLYNOMIALS.newElement(polynomial.getCoefficients());
    }

    /**
     * The real part of {@code (x + q i)ⁿ}, with {@code q² = s(t) - x²}, as a polynomial in {@code t}: the sum of
     * {@code C(n, k) (-1)^(k / 2) xⁿ⁻ᵏ (s(t) - x²)^(k / 2)}, for the even {@code k}.
     */
    private static Polynomial<RationalNumber> realPartOfPower(RationalNumber x, Polynomial<RationalNumber> s, int n) {
        Polynomial<RationalNumber> qSquared = s.minus(RATIONAL_POLYNOMIALS.newElement(x.times(x)));
        Polynomial<RationalNumber> result = RATIONAL_POLYNOMIALS.zero();
        Polynomial<RationalNumber> qPower = RATIONAL_POLYNOMIALS.one();
        BigInteger binomial = BigInteger.ONE;
        for (int k = 0; k <= n; k++) {
            if (k % 2 == 0) {
                RationalNumber coefficient = RationalNumber.of(binomial).times(x.pow(n - k));
                if ((k / 2) % 2 == 1) {
                    coefficient = coefficient.negation();
                }
                result = result.plus(qPower.times(coefficient));
                qPower = qPower.times(qSquared);
            }
            binomial = binomial.multiply(BigInteger.valueOf(n - k)).divide(BigInteger.valueOf(k + 1));
        }
        return result;
    }

    /**
     * The principal {@code n}-th root, approximately, as its real and imaginary part, by Newton's method:
     * {@code w ← ((n - 1) w + z / wⁿ⁻¹) / n}, starting from the root as {@code double}s.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Using_Newton's_method">Wikipedia: nth root, Using Newton's method</a>
     */
    private BigDecimal[] approximateRoot(int n, MathContext context) {
        MathContext extra = new MathContext(context.getPrecision() + 10);
        BigDecimal[] z = {real.approximate(extra), imaginary.approximate(extra)};
        double r = Math.pow(Math.hypot(z[0].doubleValue(), z[1].doubleValue()), 1.0 / n);
        double theta = Math.atan2(z[1].doubleValue(), z[0].doubleValue()) / n;
        BigDecimal[] w = {new BigDecimal(r * Math.cos(theta), extra), new BigDecimal(r * Math.sin(theta), extra)};
        BigDecimal nn = BigDecimal.valueOf(n);
        BigDecimal n1 = BigDecimal.valueOf(n - 1L);
        for (int i = 0; i < 200; i++) {
            BigDecimal[] power = {BigDecimal.ONE, BigDecimal.ZERO};
            for (int j = 0; j < n - 1; j++) {
                power = times(power, w, extra);
            }
            BigDecimal[] quotient = dividedBy(z, power, extra);
            BigDecimal[] next = {
                w[0].multiply(n1, extra).add(quotient[0], extra).divide(nn, extra),
                w[1].multiply(n1, extra).add(quotient[1], extra).divide(nn, extra)
            };
            BigDecimal change = next[0].subtract(w[0]).abs().add(next[1].subtract(w[1]).abs());
            BigDecimal size = next[0].abs().add(next[1].abs());
            w = next;
            if (change.compareTo(size.movePointLeft(context.getPrecision() + 5)) <= 0) {
                break;
            }
        }
        return new BigDecimal[]{w[0].round(context), w[1].round(context)};
    }

    private static BigDecimal[] times(BigDecimal[] x, BigDecimal[] y, MathContext context) {
        return new BigDecimal[]{
            x[0].multiply(y[0], context).subtract(x[1].multiply(y[1], context), context),
            x[0].multiply(y[1], context).add(x[1].multiply(y[0], context), context)
        };
    }

    private static BigDecimal[] dividedBy(BigDecimal[] x, BigDecimal[] y, MathContext context) {
        BigDecimal denominator = y[0].multiply(y[0], context).add(y[1].multiply(y[1], context), context);
        BigDecimal[] numerator = times(x, new BigDecimal[]{y[0], y[1].negate()}, context);
        return new BigDecimal[]{numerator[0].divide(denominator, context), numerator[1].divide(denominator, context)};
    }

    /**
     * The real root of a polynomial with rational coefficients that is nearest to a value: of the rational roots, and
     * the {@link AlgebraicNumberField#realRoots(Polynomial) other real roots}.
     */
    private static AlgebraicNumber nearestRoot(Polynomial<RationalNumber> polynomial, BigDecimal value, MathContext context) {
        List<AlgebraicNumber> roots = new ArrayList<>();
        for (Polynomial<RationalNumber> factor : Factorization.of(polynomial).factors().keySet()) {
            if (factor.degree() == 1) {
                roots.add(RealAlgebraicNumbers.INSTANCE.of(factor.getCoefficient(0).negation().dividedBy(factor.getCoefficient(1))));
            }
        }
        roots.addAll(AlgebraicNumberField.realRoots(polynomial));
        AlgebraicNumber result = null;
        BigDecimal distance = null;
        for (AlgebraicNumber root : roots) {
            BigDecimal d = root.approximate(context).subtract(value).abs();
            if (distance == null || d.compareTo(distance) < 0) {
                result = root;
                distance = d;
            }
        }
        if (result == null) {
            throw new IllegalStateException(polynomial + " has no real roots");
        }
        return result;
    }
}

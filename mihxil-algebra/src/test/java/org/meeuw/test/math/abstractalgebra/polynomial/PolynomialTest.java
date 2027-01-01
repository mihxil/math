package org.meeuw.test.math.abstractalgebra.polynomial;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.math.abstractalgebra.integers.IntegerElement;
import org.meeuw.math.abstractalgebra.polynomial.Factorization;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial.Bezout;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.exceptions.NotInvertibleException;
import org.meeuw.theories.abstractalgebra.RingTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.abstractalgebra.integers.Integers.INSTANCE;
import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.INTEGER_POLYNOMIALS;
import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;

public class PolynomialTest implements RingTheory<Polynomial<IntegerElement>> {



    @Override
    public Arbitrary<Polynomial<IntegerElement>> elements() {
        return Arbitraries.randomValue(INTEGER_POLYNOMIALS::nextRandom);
    }

    @Test
    void basicTest() {
        Polynomial<IntegerElement> fivex = INTEGER_POLYNOMIALS.newElement(INSTANCE.newElement(0), INSTANCE.newElement(5));
        assertThat(fivex.toString()).isEqualTo("5·x");

        assertThat(fivex.plus(fivex).toString())
            .isEqualTo("10·x");
        assertThat(
            fivex.times(fivex)
                .plus(fivex)
                .plus(INTEGER_POLYNOMIALS.one()).toString())
            .isEqualTo("1 + 5·x + 25·x²");

    }

    @Test
    void derivativeTest() {
        Polynomial<IntegerElement> fivex = INTEGER_POLYNOMIALS.newElement(
            INSTANCE.newElement(0),
            INSTANCE.newElement(5)
        );

        Polynomial<IntegerElement> longer = fivex.times(fivex)
                .plus(fivex)
                .plus(INTEGER_POLYNOMIALS.one());

        var derived = longer.derivative();
        assertThat(derived.toString()).isEqualTo("5 + 50·x");
    }

    @Test
    void fromStringTestAscii() {
         Polynomial<IntegerElement> pol = INTEGER_POLYNOMIALS.fromString("1 - 60x + 7x^2");
         assertThat(pol.toString()).isEqualTo("1 - 60·x + 7·x²");
     }

    @Test
    void fromStringX() {
         Polynomial<IntegerElement> pol = INTEGER_POLYNOMIALS.fromString("x");
         assertThat(pol.toString()).isEqualTo("x");


         Polynomial<IntegerElement> pol2 = INTEGER_POLYNOMIALS.fromString("-x");
         assertThat(pol2.toString()).isEqualTo("-x");
     }

    @Test
    void fromString0() {
         Polynomial<IntegerElement> pol = INTEGER_POLYNOMIALS.fromString("0");
         assertThat(pol.toString()).isEqualTo("0");
         assertThat(pol).isEqualTo(INTEGER_POLYNOMIALS.zero());

     }


    @Test
    void fromStringTest() {
        Polynomial<IntegerElement> pol = INTEGER_POLYNOMIALS.fromString("7·x² + 1 - 60·x + 2·x²");
        assertThat(pol.toString()).isEqualTo("1 - 60·x + 9·x²");

    }

    @Property
    void dividedWithRemainder(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> d) {
        Assume.that(d.degree() >= 0);
        Polynomial.Division<RationalNumber> division = a.dividedWithRemainder(d);
        assertThat(division.quotient().times(d).plus(division.remainder())).isEqualTo(a);
        assertThat(division.remainder().degree()).isLessThan(Math.max(d.degree(), 0));
    }

    @Property
    void bezout(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> b) {
        Polynomial.Bezout<RationalNumber> bezout = a.extendedGcd(b);
        assertThat(bezout.s().times(a).plus(bezout.t().times(b))).isEqualTo(bezout.gcd());
        if (bezout.gcd().degree() >= 0) {
            assertThat(bezout.gcd().getLeadingCoefficient()).isEqualTo(RationalNumber.ONE);
            assertThat(a.dividedWithRemainder(bezout.gcd()).remainder().degree()).isEqualTo(-1);
            assertThat(b.dividedWithRemainder(bezout.gcd()).remainder().degree()).isEqualTo(-1);
        }
    }

    @Property
    void gcdIsThatOfBezout(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> b) {
        assertThat(a.gcd(b)).isEqualTo(a.extendedGcd(b).gcd());
    }

    @Property
    void gcdOfMultiples(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> b, @ForAll("rationalPolynomials") Polynomial<RationalNumber> c) {
        Polynomial<RationalNumber> gcd = a.times(c).gcd(b.times(c));
        assertThat(gcd).isEqualTo(a.gcd(b).times(c).monic());
    }

    @Test
    void gcdWithCommonFactor() {
        // (3x² - 2x + 5) times coprime polynomials of degree 8, of which the remainders over ℚ have large fractions
        Polynomial<RationalNumber> g = RATIONAL_POLYNOMIALS.fromString("3x^2 - 2x + 5");
        Polynomial<RationalNumber> a = g.times(RATIONAL_POLYNOMIALS.fromString("7x^8 - 3x^5 + 2x^3 - x + 9"));
        Polynomial<RationalNumber> b = g.times(RATIONAL_POLYNOMIALS.fromString("5x^8 + 4x^6 - 6x^2 + 8x - 1"));
        assertThat(a.gcd(b)).isEqualTo(g.monic());
        assertThat(a.gcd(RATIONAL_POLYNOMIALS.zero())).isEqualTo(a.monic());
        assertThat(RATIONAL_POLYNOMIALS.zero().gcd(RATIONAL_POLYNOMIALS.zero())).isEqualTo(RATIONAL_POLYNOMIALS.zero());
    }

    @Test
    void factorizationOfSquareFree() {
        Polynomial<RationalNumber> p = RATIONAL_POLYNOMIALS.fromString("2x^4 - 2x");
        assertThat(Factorization.ofSquareFree(p)).isEqualTo(Factorization.of(p));
        assertThat(Factorization.ofSquareFree(p).product(RATIONAL_POLYNOMIALS)).isEqualTo(p);
        assertThatThrownBy(() -> Factorization.ofSquareFree(RATIONAL_POLYNOMIALS.fromString("x^3 + x^2"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Property
    void squareFree(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> b) {
        Assume.that(a.degree() > 0 && !b.isZero());
        Polynomial<RationalNumber> f = a.times(a).times(b);
        Polynomial<RationalNumber> product = RATIONAL_POLYNOMIALS.one();
        for (var part : f.squareFree().entrySet()) {
            assertThat(part.getKey().getLeadingCoefficient()).isEqualTo(RationalNumber.ONE);
            assertThat(part.getKey().gcd(part.getKey().derivative()).degree()).isZero();
            product = product.times(part.getKey().pow(part.getValue()));
        }
        assertThat(product).isEqualTo(f.monic());
    }

    @Property
    void factorization(@ForAll("rationalPolynomials") Polynomial<RationalNumber> a, @ForAll("rationalPolynomials") Polynomial<RationalNumber> b) {
        Polynomial<RationalNumber> f = a.times(b);
        Factorization factorization = Factorization.of(f);
        assertThat(factorization.product(RATIONAL_POLYNOMIALS)).isEqualTo(f);
        for (Polynomial<RationalNumber> factor : factorization.factors().keySet()) {
            assertThat(factor.degree()).isPositive();
            assertThat(factor.getLeadingCoefficient().isPositive()).isTrue();
        }
    }

    /**
     * Of high degree: {@code xⁿ ± 1} are split into cyclotomic polynomials, of which there are as many as {@code n} (or
     * {@code 2 n}, not dividing {@code n}) has divisors, and otherwise the factors must be lifted and recombined quickly.
     */
    @ParameterizedTest
    @CsvSource({
        "x^200 - 1, 12",
        "x^255 - 1, 8",
        "x^200 + 1, 3",
        "x^62 + x^60 + 3 x^2 + 3, 2",
        "x^8 - 40 x^6 + 352 x^4 - 960 x^2 + 576, 1",
    })
    @Timeout(10)
    void factorLarge(String polynomial, int count) {
        Polynomial<RationalNumber> f = RATIONAL_POLYNOMIALS.fromString(polynomial);
        Factorization factorization = Factorization.of(f);
        assertThat(factorization.factors()).hasSize(count);
        assertThat(factorization.product(RATIONAL_POLYNOMIALS)).isEqualTo(f);
    }

    @Test
    @Timeout(20)
    void factorProductOfLargeFactors() {
        Random random = new Random(1);
        Polynomial<RationalNumber> g = randomPolynomial(random, 100);
        Polynomial<RationalNumber> h = randomPolynomial(random, 100);
        Factorization factorization = Factorization.of(g.times(h));
        assertThat(factorization.product(RATIONAL_POLYNOMIALS)).isEqualTo(g.times(h));
        assertThat(factorization.factors().keySet()).allSatisfy(factor -> assertThat(factor.degree()).isEqualTo(100));
    }

    private static Polynomial<RationalNumber> randomPolynomial(Random random, int degree) {
        RationalNumber[] coefficients = new RationalNumber[degree + 1];
        for (int i = 0; i < degree; i++) {
            coefficients[i] = RationalNumber.of(random.nextInt(201) - 100);
        }
        coefficients[degree] = RationalNumber.of(random.nextInt(9) + 1);
        return RATIONAL_POLYNOMIALS.newElement(coefficients);
    }

    @Test
    void factor() {
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("x^4 + 4")).toString())
            .isEqualTo("(2 + 2·x + x²) (2 - 2·x + x²)");
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("x^5 - x^4 - x + 1")).toString())
            .isEqualTo("(1 + x) (1 + x²) (-1 + x)²");
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("1/2 x^2 - 1/8")).toString())
            .isEqualTo("¹⁄₈ (-1 + 2·x) (1 + 2·x)");
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("x^3 + x")).toString())
            .isEqualTo("(x) (1 + x²)");
        // irreducible, according to sympy
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("6x^4 + 5x^3 - 33x^2 - 26x + 8")).factors()).hasSize(1);
        assertThat(Factorization.of(RATIONAL_POLYNOMIALS.fromString("-3")).toString()).isEqualTo("-3");
    }

    @Test
    void monicAndApply() {
        Polynomial<RationalNumber> f = RATIONAL_POLYNOMIALS.fromString("2x^2 - 4");
        assertThat(f.monic().toString()).isEqualTo("-2 + x²");
        assertThat(f.apply(RationalNumber.of(3))).isEqualTo(RationalNumber.of(14));
    }

    @Test
    void powMod() {
        // x^5 modulo x^2 + 1 is x, since x^4 = 1
        Polynomial<RationalNumber> x = RATIONAL_POLYNOMIALS.fromString("x");
        assertThat(x.powMod(BigInteger.valueOf(5), RATIONAL_POLYNOMIALS.fromString("x^2 + 1"))).isEqualTo(x);
    }

    @Test
    void resultant() {
        // (√2 - 1) (-√2 - 1) = -1
        assertThat(RATIONAL_POLYNOMIALS.fromString("x^2 - 2").resultant(RATIONAL_POLYNOMIALS.fromString("x - 1")))
            .isEqualTo(RationalNumber.of(-1));
        // a common root
        assertThat(RATIONAL_POLYNOMIALS.fromString("x^2 - 1").resultant(RATIONAL_POLYNOMIALS.fromString("x^2 + x - 2")))
            .isEqualTo(RationalNumber.ZERO);
    }

    @Property
    void resultantIsProductOfValues(@ForAll("rationalPolynomials") Polynomial<RationalNumber> b) {
        // the roots of (x - 1) (x - 2) (x + 3) are 1, 2 and -3
        Polynomial<RationalNumber> a = RATIONAL_POLYNOMIALS.fromString("x^3 - 7x + 6");
        RationalNumber product = b.apply(RationalNumber.of(1)).times(b.apply(RationalNumber.of(2))).times(b.apply(RationalNumber.of(-3)));
        assertThat(a.resultant(b)).isEqualTo(b.isZero() ? RationalNumber.ZERO : product);
    }

    @Property
    void interpolate(@ForAll("rationalPolynomials") Polynomial<RationalNumber> p) {
        List<RationalNumber> points = new ArrayList<>();
        List<RationalNumber> values = new ArrayList<>();
        for (int i = 0; i <= Math.max(p.degree(), 0); i++) {
            points.add(RationalNumber.of(i * 3 - 2));
            values.add(p.apply(points.get(i)));
        }
        assertThat(RATIONAL_POLYNOMIALS.interpolate(points, values)).isEqualTo(p);
    }

    /**
     * The inverse modulo an irreducible polynomial, calculated modulo primes, is that of the extended Euclidean
     * algorithm.
     */
    @Property
    void inverseModulo(@ForAll("rationalPolynomials") Polynomial<RationalNumber> p) {
        Polynomial<RationalNumber> modulus = RATIONAL_POLYNOMIALS.fromString("x^7 - 3x^2 + 5/3 x - 11");
        Polynomial<RationalNumber> reduced = p.dividedWithRemainder(modulus).remainder();
        Assume.that(!reduced.isZero());
        Polynomial<RationalNumber> inverse = Polynomial.inverseModulo(p, modulus);
        assertThat(inverse.times(p).dividedWithRemainder(modulus).remainder()).isEqualTo(RATIONAL_POLYNOMIALS.one());
        assertThat(inverse).isEqualTo(reduced.extendedGcd(modulus).s().dividedWithRemainder(modulus).remainder());
    }

    @Test
    void inverseModuloOfLargeCoefficients() {
        Polynomial<RationalNumber> modulus = RATIONAL_POLYNOMIALS.fromString("x^12 - 123456789/1000 x^5 + 987654321 x - 7/13");
        Polynomial<RationalNumber> p = RATIONAL_POLYNOMIALS.fromString("31415926/27 x^11 - 2718281828 x^3 + 1/7");
        Polynomial<RationalNumber> inverse = Polynomial.inverseModulo(p, modulus);
        assertThat(inverse.times(p).dividedWithRemainder(modulus).remainder()).isEqualTo(RATIONAL_POLYNOMIALS.one());
        assertThat(inverse.degree()).isLessThan(12);
    }

    @Provide
    Arbitrary<Polynomial<RationalNumber>> rationalPolynomials() {
        return Arbitraries.randomValue(RATIONAL_POLYNOMIALS::nextRandom);
    }

    @Test
    void gcd() {
        // (x - 1) (x + 2) and 2 (x - 1) (x - 3)
        Polynomial<RationalNumber> a = RATIONAL_POLYNOMIALS.fromString("x^2 + x - 2");
        Polynomial<RationalNumber> b = RATIONAL_POLYNOMIALS.fromString("2x^2 - 8x + 6");
        assertThat(a.gcd(b).toString()).isEqualTo("-1 + x");
        assertThat(a.degree()).isEqualTo(2);
        assertThat(a.getCoefficient(1)).isEqualTo(RationalNumber.ONE);
        assertThat(a.getCoefficient(5)).isEqualTo(RationalNumber.ZERO);
        assertThat(RATIONAL_POLYNOMIALS.zero().degree()).isEqualTo(-1);
    }

    @Test
    void gcdOfCoprime() {
        // the remainders are x - 1 and -1
        Bezout<RationalNumber> bezout = RATIONAL_POLYNOMIALS.fromString("x - 2").extendedGcd(RATIONAL_POLYNOMIALS.fromString("x - 1"));
        assertThat(bezout.gcd()).isEqualTo(RATIONAL_POLYNOMIALS.one());
        assertThat(bezout.s().toString()).isEqualTo("-1");
        assertThat(bezout.t().toString()).isEqualTo("1");
    }

    @Test
    void divisionByMinusOne() {
        Polynomial<IntegerElement> a = INTEGER_POLYNOMIALS.fromString("x^2 + 1");
        assertThat(a.dividedWithRemainder(INTEGER_POLYNOMIALS.fromString("-x")).quotient().toString()).isEqualTo("-x");
    }

    @Test
    void divisionNeedsInvertibleLeadingCoefficient() {
        Polynomial<IntegerElement> a = INTEGER_POLYNOMIALS.fromString("x^2 + 1");
        assertThat(a.dividedWithRemainder(INTEGER_POLYNOMIALS.fromString("x - 1")).remainder().toString()).isEqualTo("2");
        assertThatThrownBy(() -> a.dividedWithRemainder(INTEGER_POLYNOMIALS.fromString("2x")))
            .isInstanceOf(NotInvertibleException.class);
    }
}

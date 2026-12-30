package org.meeuw.test.math.abstractalgebra.polynomial;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.integers.IntegerElement;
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

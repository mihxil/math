package org.meeuw.math.abstractalgebra.polynomial;

import java.lang.reflect.Array;
import java.math.BigInteger;
import java.util.*;
import java.util.function.Function;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.ArrayUtils;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.NotInvertibleException;
import org.meeuw.math.text.TextUtils;

/**
 * @since 0.19
 */
public class Polynomial<E extends AbelianRingElement<E>> implements AbelianRingElement<Polynomial<E>> {

    private final E[] coefficients;

    private final PolynomialRing<E> ring;

    @SafeVarargs
    Polynomial(PolynomialRing<E> ring, E... coefficients) {
        this.ring = ring;
        this.coefficients = coefficients;
    }

    @Override
    public @NonNull PolynomialRing<E> getStructure() {
        return ring;
    }

    @Override
    public Polynomial<E> times(Polynomial<E> multiplier) {
        if (isZero() || multiplier.isZero()) {
            return ring.zero();
        }
        if (isOne()) {
            return multiplier;
        }
        if (multiplier.isOne()) {
            return this;
        }
        int degreeA = this.coefficients.length;
        int degreeB = multiplier.coefficients.length;
        @SuppressWarnings("unchecked")
        E[] result = (E[]) Array.newInstance(
            this.ring.getCoefficientRing().getElementClass(),
            degreeA + degreeB - 1
        );
        // Initialize result coefficients to zero
        for (int i = 0; i < result.length; i++) {
            result[i] = this.ring.getCoefficientRing().zero();
        }
        for (int i = 0; i < degreeA; i++) {
            for (int j = 0; j < degreeB; j++) {
                result[i + j] = result[i + j].plus(
                    this.coefficients[i].times(multiplier.coefficients[j])
                );
            }
        }
        return new Polynomial<>(ring, result);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Polynomial<E> plus(Polynomial<E> summand) {
        E[] result = (E[]) Array.newInstance(this.ring.getCoefficientRing().getElementClass(), Math.max(this.coefficients.length, summand.coefficients.length));
        for (int i = 0; i < result.length; i++) {
            if (coefficients.length <= i) {
               result[i] = summand.coefficients[i];
            } else if (summand.coefficients.length <= i) {
                result[i] = coefficients[i];
            } else {
                result[i] = coefficients[i].plus(summand.coefficients[i]);
            }
        }
        Class<E> eClass = this.ring.getCoefficientRing().getElementClass();
        E[] trimmed = ArrayUtils.removeTrailingIf(AdditiveMonoidElement::isZero, eClass,  result);
        return new Polynomial<>(ring, trimmed);
    }

    /**
     * The highest power of the variable that has a coefficient that is not zero, or {@code -1} for the polynomial
     * {@code 0}.
     *
     * @since 1.1
     */
    public int degree() {
        int degree = coefficients.length - 1;
        while (degree >= 0 && coefficients[degree].isZero()) {
            degree--;
        }
        return degree;
    }

    /**
     * The coefficient of the {@code i}-th power of the variable, which is zero if {@code i} is larger than the
     * {@link #degree()}.
     *
     * @since 1.1
     */
    public E getCoefficient(int i) {
        return i < coefficients.length ? coefficients[i] : ring.getCoefficientRing().zero();
    }

    /**
     * The coefficient of the highest power, the {@link #degree()}.
     *
     * @throws DivisionByZeroException for the polynomial {@code 0}, which has none
     * @since 1.1
     */
    public E getLeadingCoefficient() {
        int degree = degree();
        if (degree < 0) {
            throw new DivisionByZeroException("The polynomial 0 has no leading coefficient", toString());
        }
        return coefficients[degree];
    }

    /**
     * A quotient and a remainder, see {@link #dividedWithRemainder(Polynomial)}.
     *
     * @since 1.1
     */
    public record Division<E extends AbelianRingElement<E>>(Polynomial<E> quotient, Polynomial<E> remainder) {
    }

    /**
     * Euclidean division: the quotient {@code q} and the remainder {@code r} of which the degree is lower than that of
     * the divisor {@code d}, with {@code this = q d + r}. The leading coefficient of the divisor must be invertible,
     * which it is if the coefficients are those of a {@link Field}, like the rational numbers.
     *
     * @throws DivisionByZeroException if the divisor is {@code 0}
     * @throws NotInvertibleException  if its leading coefficient is not invertible
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_long_division">Wikipedia: Polynomial long division</a>
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public Division<E> dividedWithRemainder(Polynomial<E> divisor) {
        int m = divisor.degree();
        E inverse = inverse(divisor.getLeadingCoefficient());
        Class<E> eClass = ring.getCoefficientRing().getElementClass();
        E zero = ring.getCoefficientRing().zero();
        int n = degree();
        E[] remainder = Arrays.copyOf(coefficients, Math.max(n + 1, 0));
        E[] quotient = (E[]) Array.newInstance(eClass, Math.max(0, n - m + 1));
        Arrays.fill(quotient, zero);
        for (int i = n; i >= m; i--) {
            E c = remainder[i].times(inverse);
            quotient[i - m] = c;
            for (int j = 0; j <= m; j++) {
                remainder[i - m + j] = remainder[i - m + j].minus(c.times(divisor.coefficients[j]));
            }
        }
        return new Division<>(ring.newElement(quotient), ring.newElement(remainder));
    }

    /**
     * The greatest common divisor, made monic (with leading coefficient {@code 1}), by the Euclidean algorithm. That of
     * two zeros is zero.
     *
     * @throws NotInvertibleException if a leading coefficient is not invertible in the meantime, which can't happen if
     *                                the coefficients are those of a {@link Field}
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Euclidean_algorithm">Wikipedia:
     * Polynomial greatest common divisor, Euclidean algorithm</a>
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public Polynomial<E> gcd(Polynomial<E> other) {
        if (ring.getCoefficientRing() instanceof RationalNumbers) {
            return (Polynomial<E>) rationalGcd((Polynomial<RationalNumber>) this, (Polynomial<RationalNumber>) other);
        }
        // without the coefficients of Bézout's identity, which are not needed, and with monic remainders
        Polynomial<E> a = this;
        Polynomial<E> b = other;
        while (b.degree() >= 0) {
            Polynomial<E> remainder = a.dividedWithRemainder(b).remainder();
            a = b;
            b = remainder.monic();
        }
        return a.monic();
    }

    /**
     * The greatest common divisor of polynomials with rational coefficients, monic: of their primitive parts with integer
     * coefficients, by the {@link #heuristicGcd heuristic algorithm}, or, if that doesn't find it, by the Euclidean
     * algorithm with pseudo-remainders, of which only the primitive part is kept, so that the coefficients don't grow, as
     * the fractions of the remainders over the rational numbers do.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Primitive_pseudo-remainder_sequence">Wikipedia:
     * Polynomial greatest common divisor, Primitive pseudo-remainder sequence</a>
     */
    private static Polynomial<RationalNumber> rationalGcd(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q) {
        PolynomialRing<RationalNumber> ring = p.getStructure();
        if (p.degree() < 0) {
            return q.monic();
        }
        if (q.degree() < 0) {
            return p.monic();
        }
        BigInteger[] a = primitive(integers(p));
        BigInteger[] b = primitive(integers(q));
        Optional<BigInteger[]> heuristic = heuristicGcd(a, b);
        if (heuristic.isPresent()) {
            a = heuristic.get();
        } else {
            while (b.length > 0) {
                BigInteger[] remainder = primitive(pseudoRemainder(a, b));
                a = b;
                b = remainder;
            }
        }
        RationalNumber[] result = new RationalNumber[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = RationalNumber.of(a[i]);
        }
        return ring.newElement(result).monic();
    }

    /**
     * How often {@link #heuristicGcd} tries, with larger values, before it gives up. Our choice, like that of Char,
     * Geddes and Gonnet.
     */
    private static final int HEURISTIC_GCD_TRIES = 6;

    /**
     * The largest number of bits of the values of the polynomials with which {@link #heuristicGcd} tries. Our choice.
     */
    private static final int HEURISTIC_GCD_MAX_BITS = 20_000;

    /**
     * The greatest common divisor of two primitive polynomials with integer coefficients (lowest first), primitive, by
     * the heuristic algorithm of Char, Geddes and Gonnet, if it finds it: the integer greatest common divisor {@code γ}
     * of their values at an integer {@code ξ ≥ 2 min(‖a‖, ‖b‖) + 2} (of the largest absolute values of their
     * coefficients) is written in base {@code ξ}, with digits from {@code -ξ / 2} to {@code ξ / 2}, which are the
     * coefficients of a polynomial {@code g}, that, if its primitive part divides both, is their greatest common
     * divisor. Else it is tried with larger values of {@code ξ}, {@link #HEURISTIC_GCD_TRIES} times. This needs
     * no remainders of polynomials, of which the coefficients grow, only calculations with integers.
     *
     * @see <a href="https://doi.org/10.1016/S0747-7171(89)80004-5">Char, Geddes, Gonnet: GCDHEU: Heuristic polynomial GCD algorithm based on integer GCD computation (1989)</a>
     */
    static Optional<BigInteger[]> heuristicGcd(BigInteger[] a, BigInteger[] b) {
        int maxDegree = Math.min(a.length, b.length) - 1;
        BigInteger xi = norm(a).min(norm(b)).shiftLeft(1).add(BigInteger.TWO);
        for (int attempt = 0; attempt < HEURISTIC_GCD_TRIES; attempt++) {
            if ((long) xi.bitLength() * Math.max(a.length, b.length) > HEURISTIC_GCD_MAX_BITS) {
                return Optional.empty();
            }
            BigInteger gamma = value(a, xi).gcd(value(b, xi));
            List<BigInteger> digits = new ArrayList<>();
            BigInteger half = xi.shiftRight(1);
            while (gamma.signum() != 0 && digits.size() <= maxDegree + 1) {
                BigInteger digit = gamma.mod(xi);
                if (digit.compareTo(half) > 0) {
                    digit = digit.subtract(xi);
                }
                digits.add(digit);
                gamma = gamma.subtract(digit).divide(xi);
            }
            if (gamma.signum() == 0) {
                BigInteger[] g = primitive(digits.toArray(new BigInteger[0]));
                if (g.length > 0 && divides(g, a) && divides(g, b)) {
                    return Optional.of(g);
                }
            }
            // by about the golden ratio, like Char, Geddes and Gonnet
            xi = xi.multiply(BigInteger.valueOf(73794)).divide(BigInteger.valueOf(27011));
        }
        return Optional.empty();
    }

    /**
     * The largest absolute value of the coefficients.
     */
    private static BigInteger norm(BigInteger[] coefficients) {
        BigInteger result = BigInteger.ZERO;
        for (BigInteger c : coefficients) {
            result = result.max(c.abs());
        }
        return result;
    }

    /**
     * The value at {@code x}, by Horner's method.
     */
    private static BigInteger value(BigInteger[] coefficients, BigInteger x) {
        BigInteger result = BigInteger.ZERO;
        for (int i = coefficients.length - 1; i >= 0; i--) {
            result = result.multiply(x).add(coefficients[i]);
        }
        return result;
    }

    /**
     * Whether {@code divisor} divides {@code a} exactly, with an integer quotient, as polynomials with integer
     * coefficients (lowest first).
     */
    private static boolean divides(BigInteger[] divisor, BigInteger[] a) {
        int m = divisor.length - 1;
        BigInteger[] r = a.clone();
        BigInteger leading = divisor[m];
        for (int i = r.length - 1; i >= m; i--) {
            if (r[i].signum() == 0) {
                continue;
            }
            BigInteger[] qr = r[i].divideAndRemainder(leading);
            if (qr[1].signum() != 0) {
                return false;
            }
            for (int j = 0; j <= m; j++) {
                r[i - m + j] = r[i - m + j].subtract(qr[0].multiply(divisor[j]));
            }
        }
        for (int i = 0; i < Math.min(m, r.length); i++) {
            if (r[i].signum() != 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * The coefficients times the least common multiple of their denominators, as integers.
     */
    private static BigInteger[] integers(Polynomial<RationalNumber> p) {
        BigInteger multiple = denominatorMultiple(p);
        BigInteger[] result = new BigInteger[p.degree() + 1];
        for (int i = 0; i < result.length; i++) {
            RationalNumber c = p.getCoefficient(i);
            result[i] = c.getNumerator().multiply(multiple.divide(c.getDenominator()));
        }
        return result;
    }

    /**
     * The least common multiple of the denominators of the coefficients.
     */
    private static BigInteger denominatorMultiple(Polynomial<RationalNumber> p) {
        BigInteger multiple = BigInteger.ONE;
        for (int i = 0; i <= p.degree(); i++) {
            BigInteger d = p.getCoefficient(i).getDenominator();
            multiple = multiple.divide(multiple.gcd(d)).multiply(d);
        }
        return multiple;
    }

    /**
     * The coefficients divided by their greatest common divisor, without the zeros at the end: the primitive part.
     */
    private static BigInteger[] primitive(BigInteger[] coefficients) {
        int length = coefficients.length;
        while (length > 0 && coefficients[length - 1].signum() == 0) {
            length--;
        }
        BigInteger content = BigInteger.ZERO;
        for (int i = 0; i < length; i++) {
            content = content.gcd(coefficients[i]);
        }
        BigInteger[] result = new BigInteger[length];
        for (int i = 0; i < length; i++) {
            result[i] = coefficients[i].divide(content);
        }
        return result;
    }

    /**
     * The pseudo-remainder of {@code a} divided by {@code b}, of integer coefficients (lowest first): the remainder of
     * {@code lc(b)ᵏ a}, which needs no fractions.
     */
    private static BigInteger[] pseudoRemainder(BigInteger[] a, BigInteger[] b) {
        BigInteger[] r = a.clone();
        int m = b.length - 1;
        BigInteger leading = b[m];
        for (int i = r.length - 1; i >= m; i--) {
            BigInteger c = r[i];
            if (c.signum() == 0) {
                continue;
            }
            // r = lc(b) r - c xⁱ⁻ᵐ b, which makes the coefficient of xⁱ zero
            for (int j = 0; j <= i; j++) {
                r[j] = r[j].multiply(leading);
            }
            for (int j = 0; j <= m; j++) {
                r[i - m + j] = r[i - m + j].subtract(c.multiply(b[j]));
            }
        }
        return Arrays.copyOf(r, Math.min(r.length, m));
    }

    /**
     * The greatest common divisor {@code g} of this {@code a} and an other {@code b}, and polynomials {@code s} and
     * {@code t}, with {@code s a + t b = g}: Bézout's identity.
     *
     * @since 1.1
     */
    public record Bezout<E extends AbelianRingElement<E>>(Polynomial<E> gcd, Polynomial<E> s, Polynomial<E> t) {
    }

    /**
     * The greatest common divisor, made monic, with the coefficients of Bézout's identity, by the extended Euclidean
     * algorithm.
     *
     * @throws NotInvertibleException if a leading coefficient is not invertible in the meantime, which can't happen if
     *                                the coefficients are those of a {@link Field}
     * @see #gcd(Polynomial)
     * @see <a href="https://en.wikipedia.org/wiki/Extended_Euclidean_algorithm#Polynomial_extended_Euclidean_algorithm">Wikipedia:
     * Extended Euclidean algorithm, Polynomial extended Euclidean algorithm</a>
     * @since 1.1
     */
    public Bezout<E> extendedGcd(Polynomial<E> other) {
        Polynomial<E> r0 = this;
        Polynomial<E> r1 = other;
        Polynomial<E> s0 = ring.one();
        Polynomial<E> s1 = ring.zero();
        Polynomial<E> t0 = ring.zero();
        Polynomial<E> t1 = ring.one();
        while (r1.degree() >= 0) {
            Division<E> division = r0.dividedWithRemainder(r1);
            Polynomial<E> s = s0.minus(division.quotient().times(s1));
            Polynomial<E> t = t0.minus(division.quotient().times(t1));
            r0 = r1;
            r1 = division.remainder();
            s0 = s1;
            s1 = s;
            t0 = t1;
            t1 = t;
        }
        if (r0.degree() < 0) {
            return new Bezout<>(r0, s0, t0);
        }
        Polynomial<E> inverse = ring.newElement(inverse(r0.getLeadingCoefficient()));
        return new Bezout<>(r0.times(inverse), s0.times(inverse), t0.times(inverse));
    }

    /**
     * This polynomial divided by its leading coefficient, so that that is {@code 1}. The polynomial {@code 0} stays
     * {@code 0}.
     *
     * @throws NotInvertibleException if the leading coefficient is not invertible
     * @since 1.1
     */
    public Polynomial<E> monic() {
        if (degree() < 0 || getLeadingCoefficient().isOne()) {
            return this;
        }
        return times(inverse(getLeadingCoefficient()));
    }

    /**
     * This polynomial with every coefficient multiplied by a number.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public Polynomial<E> times(E multiplier) {
        E[] result = (E[]) Array.newInstance(ring.getCoefficientRing().getElementClass(), coefficients.length);
        for (int i = 0; i < coefficients.length; i++) {
            result[i] = coefficients[i].times(multiplier);
        }
        return ring.newElement(result);
    }

    /**
     * The value of the polynomial at {@code x}, by Horner's method.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Horner%27s_method">Wikipedia: Horner's method</a>
     * @since 1.1
     */
    public E apply(E x) {
        E result = ring.getCoefficientRing().zero();
        for (int i = coefficients.length - 1; i >= 0; i--) {
            result = result.times(x).plus(coefficients[i]);
        }
        return result;
    }

    /**
     * The polynomial with the same variable, of which the coefficients are the function of those of this one, in an
     * other ring of coefficients, like the integers modulo a prime.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public <F extends AbelianRingElement<F>> Polynomial<F> map(AbelianRing<F> coefficientRing, Function<E, F> function) {
        PolynomialRing<F> target = PolynomialRing.of(coefficientRing, ring.getVariable());
        F[] result = (F[]) Array.newInstance(coefficientRing.getElementClass(), coefficients.length);
        for (int i = 0; i < coefficients.length; i++) {
            result[i] = function.apply(coefficients[i]);
        }
        return target.newElement(result);
    }

    /**
     * This polynomial to the power {@code exponent}, modulo an other polynomial {@code modulus} (the remainder of the
     * division by it), by repeated squaring, of which every result is taken modulo {@code modulus}, so that the degrees
     * stay small.
     *
     * @throws NotInvertibleException if the leading coefficient of the modulus is not invertible
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation_by_squaring">Wikipedia: Exponentiation by squaring</a>
     * @since 1.1
     */
    public Polynomial<E> powMod(BigInteger exponent, Polynomial<E> modulus) {
        Polynomial<E> result = ring.one().dividedWithRemainder(modulus).remainder();
        Polynomial<E> base = dividedWithRemainder(modulus).remainder();
        for (int i = exponent.bitLength() - 1; i >= 0; i--) {
            result = result.times(result).dividedWithRemainder(modulus).remainder();
            if (exponent.testBit(i)) {
                result = result.times(base).dividedWithRemainder(modulus).remainder();
            }
        }
        return result;
    }

    /**
     * Its square-free decomposition: monic polynomials without repeated factors, which are coprime, with how often they
     * occur, of which the product (to those powers) is this polynomial divided by its leading coefficient. By Yun's
     * algorithm, by greatest common divisors with the derivative, which is only right if the coefficients are those of a
     * field of characteristic zero, like the rational numbers. A constant polynomial has none.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Square-free_polynomial#Yun's_algorithm">Wikipedia: Square-free
     * polynomial, Yun's algorithm</a>
     * @since 1.1
     */
    public Map<Polynomial<E>, Integer> squareFree() {
        Map<Polynomial<E>, Integer> result = new LinkedHashMap<>();
        if (degree() < 1) {
            return result;
        }
        Polynomial<E> derivative = derivative();
        Polynomial<E> a = gcd(derivative);
        Polynomial<E> b = dividedWithRemainder(a).quotient();
        Polynomial<E> c = derivative.dividedWithRemainder(a).quotient();
        Polynomial<E> d = c.minus(b.derivative());
        int i = 1;
        while (b.degree() > 0) {
            a = b.gcd(d);
            if (a.degree() > 0) {
                result.put(a, i);
            }
            b = b.dividedWithRemainder(a).quotient();
            c = d.dividedWithRemainder(a).quotient();
            d = c.minus(b.derivative());
            i++;
        }
        return result;
    }

    /**
     * The resultant of this polynomial {@code A} and an other {@code B}: {@code lc(A)^deg(B)} times the product of the
     * values of {@code B} at the roots of {@code A}, which is zero if and only if they have a common root. By the
     * Euclidean algorithm: {@code res(A, B) = (-1)^(deg(A) deg(B)) lc(B)^(deg(A) - deg(R)) res(B, R)}, with {@code R}
     * the remainder of {@code A} divided by {@code B}. That of the polynomial {@code 0} is {@code 0}. Of rational
     * coefficients it is {@link #rationalResultant calculated modulo primes}, which is faster.
     *
     * @throws NotInvertibleException if a leading coefficient is not invertible in the meantime, which can't happen if
     *                                the coefficients are those of a {@link Field}
     * @see <a href="https://en.wikipedia.org/wiki/Resultant">Wikipedia: Resultant</a>
     * @see <a href="https://en.wikipedia.org/wiki/Resultant#Computation">Wikipedia: Resultant, Computation</a>
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public E resultant(Polynomial<E> other) {
        if (ring.getCoefficientRing() instanceof RationalNumbers) {
            return (E) rationalResultant((Polynomial<RationalNumber>) this, (Polynomial<RationalNumber>) other);
        }
        E zero = ring.getCoefficientRing().zero();
        int m = degree();
        int n = other.degree();
        if (m < 0 || n < 0) {
            return zero;
        }
        if (n == 0) {
            return power(other.getLeadingCoefficient(), m);
        }
        if (m == 0) {
            return power(getLeadingCoefficient(), n);
        }
        Polynomial<E> remainder = dividedWithRemainder(other).remainder();
        if (remainder.degree() < 0) {
            return zero;
        }
        E result = power(other.getLeadingCoefficient(), m - remainder.degree()).times(other.resultant(remainder));
        return (m * n) % 2 == 0 ? result : result.negation();
    }

    /**
     * The resultant of polynomials with rational coefficients: that of them times the least common multiples of the
     * denominators of their coefficients, {@code c} and {@code d}, which have integer coefficients, divided by
     * {@code cⁿ dᵐ} (of their degrees {@code m} and {@code n}), see {@link #integerResultant}.
     */
    private static RationalNumber rationalResultant(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q) {
        int m = p.degree();
        int n = q.degree();
        if (m < 0 || n < 0) {
            return RationalNumber.ZERO;
        }
        BigInteger[] a = integers(p);
        BigInteger[] b = integers(q);
        BigInteger c = a[m].divide(p.getLeadingCoefficient().getNumerator()).multiply(p.getLeadingCoefficient().getDenominator());
        BigInteger d = b[n].divide(q.getLeadingCoefficient().getNumerator()).multiply(q.getLeadingCoefficient().getDenominator());
        return RationalNumber.of(integerResultant(a, b), c.pow(n).multiply(d.pow(m)));
    }

    /**
     * The resultant of polynomials with integer coefficients (lowest first, of degree at least {@code 0}), modulo primes
     * below {@code 2³¹}, as their coefficients are then {@code long}s, and calculated with those, combined by the Chinese
     * remainder theorem, until the product of the primes is larger than twice the bound
     * {@code ‖a‖ⁿ ‖b‖ᵐ} of its absolute value (of the Euclidean norms of the coefficients, and the degrees {@code m} and
     * {@code n}), so that the symmetric remainder modulo that product is the resultant. Primes that divide one of the
     * leading coefficients are skipped, as the degree would be lower modulo those.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Resultant#Computation">Wikipedia: Resultant, Computation</a>
     * @see <a href="https://en.wikipedia.org/wiki/Chinese_remainder_theorem">Wikipedia: Chinese remainder theorem</a>
     * @see <a href="https://en.wikipedia.org/wiki/Hadamard%27s_inequality">Wikipedia: Hadamard's inequality</a>
     */
    static BigInteger integerResultant(BigInteger[] a, BigInteger[] b) {
        int m = a.length - 1;
        int n = b.length - 1;
        if (m == 0) {
            return a[0].pow(n);
        }
        if (n == 0) {
            return b[0].pow(m);
        }
        // log₂ of the bound, of the Euclidean norms, by Hadamard's inequality for the Sylvester matrix
        double bits = n * log2Norm(a) + m * log2Norm(b) + 2;
        BigInteger modulus = BigInteger.ONE;
        BigInteger result = BigInteger.ZERO;
        long prime = (1L << 31) - 1;
        while (modulus.bitLength() <= bits) {
            prime = previousPrime(prime);
            BigInteger bigPrime = BigInteger.valueOf(prime);
            if (a[m].mod(bigPrime).signum() == 0 || b[n].mod(bigPrime).signum() == 0) {
                continue;
            }
            long r = resultantModulo(reduced(a, prime), reduced(b, prime), prime);
            // result ≡ r modulo the prime, and stays the same modulo the modulus
            long current = result.mod(bigPrime).longValue();
            long inverse = modulus.mod(bigPrime).modInverse(bigPrime).longValue();
            long k = Math.floorMod(r - current, prime) * inverse % prime;
            result = result.add(modulus.multiply(BigInteger.valueOf(k)));
            modulus = modulus.multiply(bigPrime);
        }
        // the symmetric remainder
        return result.compareTo(modulus.shiftRight(1)) > 0 ? result.subtract(modulus) : result;
    }

    /**
     * The largest number of bits of the product of the primes with which {@link #inverseModulo} calculates, before it
     * calculates with rational numbers instead. Our choice.
     */
    private static final int MAX_INVERSE_BITS = 1 << 20;

    /**
     * The inverse of a polynomial with rational coefficients modulo another one, with which it has no common factor:
     * the polynomial {@code s} of a lower degree than {@code modulus}, with {@code s a ≡ 1} modulo it, like the inverse
     * of an algebraic number modulo its minimal polynomial. It is calculated modulo primes below {@code 2³¹}, with
     * {@code long}s, by the extended Euclidean algorithm, and those are combined by the Chinese remainder theorem; each
     * time their number has doubled, the rational coefficients are reconstructed from their remainders modulo the
     * product of the primes, and if {@code s a ≡ 1} for those, it is found. That needs no fractions of which the
     * numerators and denominators grow large in the meantime, like the extended Euclidean algorithm with rational numbers
     * does, which it falls back to if the product of the primes becomes very large (of more than
     * {@value #MAX_INVERSE_BITS} bits, our choice). Primes for which the leading coefficient of the modulus is zero
     * modulo it, or modulo which they have a common factor, are skipped.
     *
     * @throws ArithmeticException if they have a common factor
     * @see <a href="https://en.wikipedia.org/wiki/Extended_Euclidean_algorithm#Simple_algebraic_field_extensions">Wikipedia:
     * Extended Euclidean algorithm, Simple algebraic field extensions</a>
     * @see <a href="https://en.wikipedia.org/wiki/Chinese_remainder_theorem">Wikipedia: Chinese remainder theorem</a>
     * @see <a href="https://en.wikipedia.org/wiki/Rational_reconstruction_(mathematics)">Wikipedia: Rational reconstruction</a>
     * @since 1.1
     */
    public static Polynomial<RationalNumber> inverseModulo(Polynomial<RationalNumber> a, Polynomial<RationalNumber> modulus) {
        PolynomialRing<RationalNumber> ring = a.getStructure();
        Polynomial<RationalNumber> reduced = a.dividedWithRemainder(modulus).remainder();
        if (reduced.isZero()) {
            throw new ArithmeticException("0 has no inverse modulo " + modulus);
        }
        int n = modulus.degree();
        if (reduced.degree() == 0) {
            return ring.newElement(RationalNumber.ONE.dividedBy(reduced.getCoefficient(0)));
        }
        BigInteger[] integerA = integers(reduced);
        BigInteger[] integerM = integers(modulus);
        // A = d a, for d the least common multiple of the denominators, so 1 / a = d / A
        BigInteger d = denominatorMultiple(reduced);
        BigInteger modulo = BigInteger.ONE;
        BigInteger[] combined = new BigInteger[n];
        Arrays.fill(combined, BigInteger.ZERO);
        long prime = (1L << 31) - 1;
        int primes = 0;
        int next = 1;
        while (modulo.bitLength() <= MAX_INVERSE_BITS) {
            prime = previousPrime(prime);
            BigInteger bigPrime = BigInteger.valueOf(prime);
            if (integerM[n].mod(bigPrime).signum() == 0) {
                continue;
            }
            long[] inverse = inverseModulo(reduced(integerA, prime), reduced(integerM, prime), prime);
            if (inverse == null) {
                continue;
            }
            long modInverse = modulo.mod(bigPrime).modInverse(bigPrime).longValue();
            for (int i = 0; i < n; i++) {
                long current = combined[i].mod(bigPrime).longValue();
                long k = Math.floorMod((i < inverse.length ? inverse[i] : 0) - current, prime) * modInverse % prime;
                combined[i] = combined[i].add(modulo.multiply(BigInteger.valueOf(k)));
            }
            modulo = modulo.multiply(bigPrime);
            if (++primes == next) {
                next *= 2;
                Optional<Polynomial<RationalNumber>> candidate = reconstructed(combined, modulo, ring);
                if (candidate.isPresent()) {
                    // of A, so times d for a
                    Polynomial<RationalNumber> s = candidate.get().times(RationalNumber.of(d));
                    Polynomial<RationalNumber> product = s.times(reduced).dividedWithRemainder(modulus).remainder();
                    if (product.degree() == 0 && product.getCoefficient(0).isOne()) {
                        return s;
                    }
                }
            }
        }
        return reduced.extendedGcd(modulus).s().dividedWithRemainder(modulus).remainder();
    }

    /**
     * The polynomial with the rational numbers of which the coefficients are the remainders modulo {@code modulo}, with
     * numerators and denominators of at most half its bits, if they all are.
     */
    private static Optional<Polynomial<RationalNumber>> reconstructed(BigInteger[] remainders, BigInteger modulo, PolynomialRing<RationalNumber> ring) {
        BigInteger bound = modulo.shiftRight(1).sqrt();
        RationalNumber[] result = new RationalNumber[remainders.length];
        for (int i = 0; i < remainders.length; i++) {
            BigInteger r0 = modulo;
            BigInteger r1 = remainders[i].mod(modulo);
            BigInteger t0 = BigInteger.ZERO;
            BigInteger t1 = BigInteger.ONE;
            while (r1.compareTo(bound) > 0) {
                BigInteger q = r0.divide(r1);
                BigInteger r = r0.subtract(q.multiply(r1));
                r0 = r1;
                r1 = r;
                BigInteger t = t0.subtract(q.multiply(t1));
                t0 = t1;
                t1 = t;
            }
            if (t1.abs().compareTo(bound) > 0 || !r1.gcd(t1).equals(BigInteger.ONE) && r1.signum() != 0) {
                return Optional.empty();
            }
            result[i] = r1.signum() == 0 ? RationalNumber.ZERO : RationalNumber.of(t1.signum() < 0 ? r1.negate() : r1, t1.abs());
        }
        return Optional.of(ring.newElement(result));
    }

    /**
     * The inverse of {@code a} modulo {@code m} (of which the leading coefficient is not zero) modulo a prime, by the
     * extended Euclidean algorithm, or {@code null} if they have a common factor modulo it.
     */
    private static long[] inverseModulo(long[] a, long[] m, long p) {
        long[] r0 = trimmed(m);
        long[] r1 = trimmed(remainderModulo(a, r0, p));
        long[] s0 = new long[0];
        long[] s1 = {1};
        while (r1.length > 1) {
            long[][] division = divideModulo(r0, r1, p);
            long[] remainder = trimmed(division[1]);
            long[] s = subtractModulo(s0, multiplyModulo(division[0], s1, p), p);
            r0 = r1;
            r1 = remainder;
            s0 = s1;
            s1 = s;
        }
        if (r1.length == 0) {
            return null;
        }
        long inverse = powerModulo(r1[0], p - 2, p);
        long[] result = trimmed(remainderModulo(s1, trimmed(m), p));
        for (int i = 0; i < result.length; i++) {
            result[i] = result[i] * inverse % p;
        }
        return result;
    }

    private static long[] trimmed(long[] a) {
        int length = a.length;
        while (length > 0 && a[length - 1] == 0) {
            length--;
        }
        return length == a.length ? a : Arrays.copyOf(a, length);
    }

    private static long[] remainderModulo(long[] a, long[] b, long p) {
        return divideModulo(a, b, p)[1];
    }

    /**
     * The quotient and the remainder of {@code a} divided by {@code b} (which is trimmed, and not zero), modulo a prime.
     */
    private static long[][] divideModulo(long[] a, long[] b, long p) {
        int n = b.length - 1;
        long[] r = a.clone();
        if (r.length <= n) {
            return new long[][]{new long[0], r};
        }
        long[] q = new long[r.length - n];
        long inverse = powerModulo(b[n], p - 2, p);
        for (int i = r.length - 1; i >= n; i--) {
            long c = r[i] * inverse % p;
            q[i - n] = c;
            if (c != 0) {
                for (int j = 0; j <= n; j++) {
                    r[i - n + j] = Math.floorMod(r[i - n + j] - c * b[j] % p, p);
                }
            }
        }
        return new long[][]{q, Arrays.copyOf(r, n)};
    }

    private static long[] multiplyModulo(long[] a, long[] b, long p) {
        if (a.length == 0 || b.length == 0) {
            return new long[0];
        }
        long[] result = new long[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) {
            if (a[i] == 0) {
                continue;
            }
            for (int j = 0; j < b.length; j++) {
                result[i + j] = (result[i + j] + a[i] * b[j]) % p;
            }
        }
        return trimmed(result);
    }

    private static long[] subtractModulo(long[] a, long[] b, long p) {
        long[] result = new long[Math.max(a.length, b.length)];
        for (int i = 0; i < result.length; i++) {
            result[i] = Math.floorMod((i < a.length ? a[i] : 0) - (i < b.length ? b[i] : 0), p);
        }
        return trimmed(result);
    }

    private static double log2Norm(BigInteger[] coefficients) {
        BigInteger sum = BigInteger.ZERO;
        for (BigInteger c : coefficients) {
            sum = sum.add(c.multiply(c));
        }
        // half of the log of the sum of squares, rounded up
        return (sum.bitLength() + 1) / 2.0;
    }

    /**
     * The primes below {@code 2³¹}, from large to small, as far as {@link #previousPrime} found them, so that each is
     * tested only once, and not again for every resultant. Our choice.
     */
    private static long[] primes = new long[0];
    private static int primeCount = 0;

    private static synchronized long previousPrime(long n) {
        // the primes are descending: the index of n, if it is one of them
        int i = -1;
        int low = 0;
        int high = primeCount - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (primes[mid] > n) {
                low = mid + 1;
            } else if (primes[mid] < n) {
                high = mid - 1;
            } else {
                i = mid;
                break;
            }
        }
        if (i >= 0 && i + 1 < primeCount) {
            return primes[i + 1];
        }
        long candidate = n - 1;
        while (!BigInteger.valueOf(candidate).isProbablePrime(30)) {
            candidate--;
        }
        if ((primeCount == 0 && n == (1L << 31) - 1) || (i >= 0 && i == primeCount - 1)) {
            if (primeCount == primes.length) {
                primes = Arrays.copyOf(primes, Math.max(16, 2 * primes.length));
            }
            primes[primeCount++] = candidate;
        }
        return candidate;
    }

    private static long[] reduced(BigInteger[] coefficients, long prime) {
        BigInteger p = BigInteger.valueOf(prime);
        long[] result = new long[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = coefficients[i].mod(p).longValue();
        }
        return result;
    }

    /**
     * The resultant modulo a prime of polynomials of which the leading coefficients are not zero modulo it, by the
     * Euclidean algorithm: {@code res(A, B) = (-1)^(deg(A) deg(B)) lc(B)^(deg(A) - deg(R)) res(B, R)}.
     */
    private static long resultantModulo(long[] a, long[] b, long p) {
        long result = 1;
        int m = a.length - 1;
        int n = b.length - 1;
        long[] f = a.clone();
        long[] g = b.clone();
        while (true) {
            if (m == 0) {
                return result * powerModulo(f[0], n, p) % p;
            }
            if (n == 0) {
                return result * powerModulo(g[0], m, p) % p;
            }
            if (m < n) {
                // res(A, B) = (-1)^(deg(A) deg(B)) res(B, A)
                if ((m & 1) == 1 && (n & 1) == 1) {
                    result = (p - result) % p;
                }
                long[] swap = f;
                f = g;
                g = swap;
                int d = m;
                m = n;
                n = d;
            }
            // f modulo g
            long inverse = powerModulo(g[n], p - 2, p);
            for (int i = m; i >= n; i--) {
                long c = f[i] * inverse % p;
                if (c != 0) {
                    for (int j = 0; j <= n; j++) {
                        f[i - n + j] = Math.floorMod(f[i - n + j] - c * g[j] % p, p);
                    }
                }
            }
            int k = n - 1;
            while (k >= 0 && f[k] == 0) {
                k--;
            }
            if (k < 0) {
                return 0;
            }
            result = result * powerModulo(g[n], m - k, p) % p;
            if ((m & 1) == 1 && (n & 1) == 1) {
                result = (p - result) % p;
            }
            long[] next = Arrays.copyOf(f, k + 1);
            f = g;
            g = next;
            m = n;
            n = k;
        }
    }

    private static long powerModulo(long base, long exponent, long p) {
        long result = 1;
        long b = Math.floorMod(base, p);
        long e = exponent;
        while (e > 0) {
            if ((e & 1) == 1) {
                result = result * b % p;
            }
            b = b * b % p;
            e >>= 1;
        }
        return result;
    }

    private E power(E base, int exponent) {
        E result = ring.getCoefficientRing().one();
        for (int i = 0; i < exponent; i++) {
            result = result.times(base);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private E inverse(E coefficient) {
        if (coefficient.isOne() || coefficient.negation().isOne()) {
            // 1 and -1 are their own inverses
            return coefficient;
        }
        if (coefficient instanceof MultiplicativeGroupElement<?> invertible) {
            return (E) invertible.reciprocal();
        }
        throw new NotInvertibleException(coefficient + " is not invertible in " + ring.getCoefficientRing());
    }

    @SuppressWarnings("unchecked")
    public Polynomial<E> derivative() {
        E[] derivative = (E[]) Array.newInstance(ring.getCoefficientRing().getElementClass(), Math.max(0, coefficients.length - 1));
        for (int i = 1; i < coefficients.length; i++) {
            derivative[i - 1] = coefficients[i].repeatedPlus(i);
        }
        return new Polynomial<>(ring, derivative);
    }

    @SuppressWarnings("unchecked")
    @Override
    public Polynomial<E> negation() {
        E[] result = (E[]) Array.newInstance(this.ring.getCoefficientRing().getElementClass(), this.coefficients.length);
        for (int i = 0; i < coefficients.length; i++) {
            result[i] = coefficients[i].negation();
        }
        return new Polynomial<>(ring, result);
    }

    @Override
    public String toString() {
        if (isZero()) {
            return "0";
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < coefficients.length; i++) {
            if (!coefficients[i].isZero()) {
                String  s = coefficients[i].toString().trim();
                boolean first = b.isEmpty();
                if (s.startsWith("-")) {
                    if (! first) {
                        b.append(' ');
                    }
                    b.append("-");
                    s = s.substring(1);
                    if (! first) {
                        b.append(' ');
                    }
                } else {
                    if (s.startsWith("+")) {
                        s = s.substring(1);
                    }
                    if (! first) {
                        b.append(" + ");
                    }
                }

                if (s.isEmpty() || (! "1".equals(s) || i == 0)) {
                    b.append(s);
                    if (i > 0) {
                        b.append(TextUtils.TIMES);
                    }
                }
                if (i > 0) {

                    b.append(ring.getVariable());
                    if (i != 1) {
                        b.append(TextUtils.superscript(i));
                    }
                }
            }
        }
        return b.toString();
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof Polynomial<?> that)) return false;

        return Arrays.equals(coefficients, that.coefficients) && Objects.equals(ring, that.ring);
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(coefficients);
        result = 31 * result + Objects.hashCode(ring);
        return result;
    }
}

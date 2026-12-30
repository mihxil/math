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

import org.meeuw.math.abstractalgebra.integers.*;

/**
 * Factors square-free polynomials in one variable with integer coefficients into irreducible ones, by the algorithm of
 * Zassenhaus: it is factored modulo a small prime (by distinct-degree factorization, and the algorithm of
 * Cantor and Zassenhaus), those factors are lifted (by Hensel's lemma) modulo a power of that prime larger than twice
 * the Mignotte bound of the coefficients of its factors, and the products of subsets of them are tried as factors.
 *
 * @see Factorization
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials#Factoring_univariate_polynomials_over_the_integers">Wikipedia:
 * Factorization of polynomials, Factoring univariate polynomials over the integers</a>
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials_over_finite_fields">Wikipedia: Factorization
 * of polynomials over finite fields</a>
 * @see <a href="https://en.wikipedia.org/wiki/Cantor%E2%80%93Zassenhaus_algorithm">Wikipedia: Cantor–Zassenhaus
 * algorithm</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hensel%27s_lemma">Wikipedia: Hensel's lemma</a>
 * @since 1.1
 */
final class Zassenhaus {

    /**
     * How many primes are tried, and of how many good ones (for which the polynomial stays square-free) the one is
     * taken with the fewest factors. Our choice.
     */
    private static final int MAX_PRIMES = 60;
    private static final int GOOD_PRIMES = 5;

    /**
     * The largest number of products of factors that are tried. Our choice, to keep that cheap: beyond it, what
     * remains is taken as one factor.
     */
    private static final int MAX_COMBINATIONS = 100_000;

    private static final PolynomialRing<IntegerElement> INTEGERS = PolynomialRing.INTEGER_POLYNOMIALS;

    private Zassenhaus() {
    }

    /**
     * The irreducible factors of a square-free, primitive polynomial with a positive leading coefficient: primitive, with
     * positive leading coefficients.
     */
    static List<Polynomial<IntegerElement>> factor(Polynomial<IntegerElement> f) {
        int n = f.degree();
        if (n <= 1) {
            return Collections.singletonList(f);
        }
        BigInteger lc = f.getLeadingCoefficient().bigIntegerValue();
        // monic: lc^(n - 1) f(x / lc)
        IntegerElement[] monic = new IntegerElement[n + 1];
        for (int i = 0; i < n; i++) {
            monic[i] = new IntegerElement(f.getCoefficient(i).bigIntegerValue().multiply(lc.pow(n - 1 - i)));
        }
        monic[n] = IntegerElement.ONE;
        List<Polynomial<IntegerElement>> result = new ArrayList<>();
        for (Polynomial<IntegerElement> factor : factorMonic(INTEGERS.newElement(monic))) {
            // back: h(lc x), primitive
            IntegerElement[] back = new IntegerElement[factor.degree() + 1];
            for (int i = 0; i < back.length; i++) {
                back[i] = new IntegerElement(factor.getCoefficient(i).bigIntegerValue().multiply(lc.pow(i)));
            }
            result.add(primitive(INTEGERS.newElement(back)));
        }
        return result;
    }

    /**
     * The polynomial divided by the greatest common divisor of its coefficients, with a positive leading coefficient.
     */
    static Polynomial<IntegerElement> primitive(Polynomial<IntegerElement> f) {
        BigInteger content = BigInteger.ZERO;
        for (int i = 0; i <= f.degree(); i++) {
            content = content.gcd(f.getCoefficient(i).bigIntegerValue());
        }
        if (f.getLeadingCoefficient().signum() < 0) {
            content = content.negate();
        }
        BigInteger divisor = content;
        return f.map(Integers.INSTANCE, c -> new IntegerElement(c.bigIntegerValue().divide(divisor)));
    }

    private static List<Polynomial<IntegerElement>> factorMonic(Polynomial<IntegerElement> f) {
        int n = f.degree();
        ModuloField bestField = null;
        List<Polynomial<ModuloFieldElement>> best = null;
        int good = 0;
        BigInteger prime = BigInteger.TWO;
        for (int tried = 0; tried < MAX_PRIMES && good < GOOD_PRIMES; tried++) {
            prime = prime.nextProbablePrime();
            ModuloField field = ModuloField.of(prime.longValueExact());
            Polynomial<ModuloFieldElement> fp = modulo(f, field);
            if (fp.gcd(fp.derivative()).degree() > 0) {
                continue;
            }
            good++;
            List<Polynomial<ModuloFieldElement>> factors = factorModP(fp);
            if (best == null || factors.size() < best.size()) {
                best = factors;
                bestField = field;
            }
        }
        if (best == null || best.size() == 1) {
            return Collections.singletonList(f);
        }
        // the Mignotte bound: no coefficient of a factor is larger than 2^n times the euclidean norm
        BigInteger squares = BigInteger.ZERO;
        for (int i = 0; i <= n; i++) {
            BigInteger c = f.getCoefficient(i).bigIntegerValue();
            squares = squares.add(c.multiply(c));
        }
        BigInteger bound = BigInteger.TWO.pow(n).multiply(squares.sqrt().add(BigInteger.ONE)).shiftLeft(1);
        BigInteger p = BigInteger.valueOf(bestField.getDivisor());
        BigInteger modulus = p;
        int k = 1;
        while (modulus.compareTo(bound) <= 0) {
            modulus = modulus.multiply(p);
            k++;
        }
        List<Polynomial<IntegerElement>> lifted = lift(f, best, k);
        return recombine(f, lifted, modulus);
    }

    /**
     * The factors of a monic, square-free polynomial modulo an odd prime, monic, by distinct-degree factorization, and
     * equal-degree factorization of its parts.
     */
    static List<Polynomial<ModuloFieldElement>> factorModP(Polynomial<ModuloFieldElement> f) {
        PolynomialRing<ModuloFieldElement> ring = f.getStructure();
        ModuloField field = (ModuloField) ring.getCoefficientRing();
        BigInteger p = BigInteger.valueOf(field.getDivisor());
        List<Polynomial<ModuloFieldElement>> result = new ArrayList<>();
        Polynomial<ModuloFieldElement> rest = f;
        Polynomial<ModuloFieldElement> x = ring.newElement(field.zero(), field.one());
        Polynomial<ModuloFieldElement> h = x;
        Random random = new Random(f.degree() * 31L + field.getDivisor());
        for (int d = 1; 2 * d <= rest.degree(); d++) {
            // h = x^(p^d) mod rest
            h = h.powMod(p, rest);
            Polynomial<ModuloFieldElement> g = rest.gcd(h.minus(x));
            if (g.degree() > 0) {
                equalDegree(g, d, random, result);
                rest = rest.dividedWithRemainder(g).quotient();
                h = h.dividedWithRemainder(rest).remainder();
            }
        }
        if (rest.degree() > 0) {
            result.add(rest.monic());
        }
        return result;
    }

    /**
     * Splits a monic polynomial, that is a product of irreducible ones of degree {@code d}, into those (modulo an odd
     * prime {@code p}).
     */
    private static void equalDegree(Polynomial<ModuloFieldElement> f, int d, Random random, List<Polynomial<ModuloFieldElement>> result) {
        if (f.degree() == d) {
            result.add(f.monic());
            return;
        }
        PolynomialRing<ModuloFieldElement> ring = f.getStructure();
        ModuloField field = (ModuloField) ring.getCoefficientRing();
        BigInteger exponent = BigInteger.valueOf(field.getDivisor()).pow(d).subtract(BigInteger.ONE).shiftRight(1);
        while (true) {
            ModuloFieldElement[] coefficients = new ModuloFieldElement[f.degree()];
            for (int i = 0; i < coefficients.length; i++) {
                coefficients[i] = field.nextRandom(random);
            }
            Polynomial<ModuloFieldElement> a = ring.newElement(coefficients);
            if (a.degree() < 1) {
                continue;
            }
            Polynomial<ModuloFieldElement> g = f.gcd(a.powMod(exponent, f).minus(ring.one()));
            if (g.degree() > 0 && g.degree() < f.degree()) {
                equalDegree(g, d, random, result);
                equalDegree(f.dividedWithRemainder(g).quotient(), d, random, result);
                return;
            }
        }
    }

    /**
     * The factors modulo {@code p}, lifted to factors modulo {@code p^k}, monic, with coefficients from {@code 0}.
     */
    private static List<Polynomial<IntegerElement>> lift(Polynomial<IntegerElement> f, List<Polynomial<ModuloFieldElement>> factors, int k) {
        PolynomialRing<ModuloFieldElement> ring = factors.get(0).getStructure();
        ModuloField field = (ModuloField) ring.getCoefficientRing();
        if (factors.size() == 1) {
            BigInteger modulus = BigInteger.valueOf(field.getDivisor()).pow(k);
            return Collections.singletonList(f.map(Integers.INSTANCE, c -> new IntegerElement(c.bigIntegerValue().mod(modulus))));
        }
        List<Polynomial<ModuloFieldElement>> a = factors.subList(0, factors.size() / 2);
        List<Polynomial<ModuloFieldElement>> b = factors.subList(factors.size() / 2, factors.size());
        Polynomial<ModuloFieldElement> g = a.stream().reduce(ring.one(), Polynomial::times);
        Polynomial<ModuloFieldElement> h = b.stream().reduce(ring.one(), Polynomial::times);
        List<Polynomial<IntegerElement>> pair = liftPair(f, g, h, k);
        List<Polynomial<IntegerElement>> result = new ArrayList<>(lift(pair.get(0), a, k));
        result.addAll(lift(pair.get(1), b, k));
        return result;
    }

    /**
     * Lifts {@code f ≡ g h (mod p)}, with {@code g} and {@code h} monic and coprime, to {@code f ≡ G H (mod p^k)}, one
     * power of {@code p} at a time.
     */
    private static List<Polynomial<IntegerElement>> liftPair(Polynomial<IntegerElement> f, Polynomial<ModuloFieldElement> g, Polynomial<ModuloFieldElement> h, int k) {
        ModuloField field = (ModuloField) g.getStructure().getCoefficientRing();
        Polynomial<ModuloFieldElement> t = g.extendedGcd(h).t();
        BigInteger p = BigInteger.valueOf(field.getDivisor());
        Polynomial<IntegerElement> bigG = integer(g);
        Polynomial<IntegerElement> bigH = integer(h);
        BigInteger modulus = p;
        for (int j = 1; j < k; j++) {
            BigInteger m = modulus;
            Polynomial<IntegerElement> e = f.minus(bigG.times(bigH))
                .map(Integers.INSTANCE, c -> new IntegerElement(c.bigIntegerValue().divide(m)));
            Polynomial<ModuloFieldElement> ep = modulo(e, field);
            // a h + b g ≡ e (mod p), with deg a < deg g and deg b < deg h, so that (G + m a) (H + m b) ≡ f (mod m p)
            Polynomial<ModuloFieldElement> a = ep.times(t).dividedWithRemainder(g).remainder();
            Polynomial<ModuloFieldElement> b = ep.minus(a.times(h)).dividedWithRemainder(g).quotient();
            IntegerElement factor = new IntegerElement(m);
            bigG = bigG.plus(integer(a).times(factor));
            bigH = bigH.plus(integer(b).times(factor));
            modulus = modulus.multiply(p);
        }
        return List.of(bigG, bigH);
    }

    /**
     * The products of subsets of the lifted factors (fewest first) that divide {@code f}, and what remains.
     */
    private static List<Polynomial<IntegerElement>> recombine(Polynomial<IntegerElement> f, List<Polynomial<IntegerElement>> lifted, BigInteger modulus) {
        List<Polynomial<IntegerElement>> result = new ArrayList<>();
        List<Polynomial<IntegerElement>> remaining = new ArrayList<>(lifted);
        Polynomial<IntegerElement> rest = f;
        BigInteger half = modulus.shiftRight(1);
        int combinations = 0;
        int size = 1;
        search:
        while (2 * size <= remaining.size()) {
            int[] indices = new int[size];
            for (int i = 0; i < size; i++) {
                indices[i] = i;
            }
            while (true) {
                if (++combinations > MAX_COMBINATIONS) {
                    break search;
                }
                Polynomial<IntegerElement> product = INTEGERS.one();
                for (int i : indices) {
                    product = product.times(remaining.get(i))
                        .map(Integers.INSTANCE, c -> new IntegerElement(c.bigIntegerValue().mod(modulus)));
                }
                // symmetric: coefficients from -modulus / 2 to modulus / 2
                product = product.map(Integers.INSTANCE, c -> c.bigIntegerValue().compareTo(half) > 0 ? new IntegerElement(c.bigIntegerValue().subtract(modulus)) : c);
                Optional<Polynomial<IntegerElement>> quotient = divideExactly(rest, product);
                if (quotient.isPresent()) {
                    result.add(product);
                    rest = quotient.get();
                    for (int i = size - 1; i >= 0; i--) {
                        remaining.remove(indices[i]);
                    }
                    continue search;
                }
                // the next combination
                int i = size - 1;
                while (i >= 0 && indices[i] == remaining.size() - size + i) {
                    i--;
                }
                if (i < 0) {
                    break;
                }
                indices[i]++;
                for (int j = i + 1; j < size; j++) {
                    indices[j] = indices[j - 1] + 1;
                }
            }
            size++;
        }
        if (rest.degree() > 0) {
            result.add(rest);
        }
        return result;
    }

    /**
     * {@code a} divided by the monic {@code b}, if that leaves no remainder. The constant coefficients are compared
     * first, which is cheaper.
     */
    private static Optional<Polynomial<IntegerElement>> divideExactly(Polynomial<IntegerElement> a, Polynomial<IntegerElement> b) {
        if (b.degree() > a.degree()) {
            return Optional.empty();
        }
        BigInteger a0 = a.getCoefficient(0).bigIntegerValue();
        BigInteger b0 = b.getCoefficient(0).bigIntegerValue();
        if (b0.signum() != 0 && a0.signum() != 0 && a0.mod(b0.abs()).signum() != 0) {
            return Optional.empty();
        }
        Polynomial.Division<IntegerElement> division = a.dividedWithRemainder(b);
        return division.remainder().degree() < 0 ? Optional.of(division.quotient()) : Optional.empty();
    }

    private static Polynomial<ModuloFieldElement> modulo(Polynomial<IntegerElement> f, ModuloField field) {
        BigInteger p = BigInteger.valueOf(field.getDivisor());
        return f.map(field, c -> field.element(c.bigIntegerValue().mod(p).longValueExact()));
    }

    private static Polynomial<IntegerElement> integer(Polynomial<ModuloFieldElement> f) {
        return f.map(Integers.INSTANCE, c -> IntegerElement.of(c.getValue()));
    }
}

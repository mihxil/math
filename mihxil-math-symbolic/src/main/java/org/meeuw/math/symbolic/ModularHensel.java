/*
 *  Copyright 2027 Michiel Meeuwissen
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
package org.meeuw.math.symbolic;

import java.math.BigInteger;
import java.util.*;

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.symbolic.MultivariatePolynomial.Exponents;

/**
 * Hensel lifting of a factorization {@code g h} of the value of a primitive polynomial {@code f} with integer
 * coefficients, for integer values {@code a} of all its variables but one, {@code x}, to a factor of {@code f}: as
 * {@link MultivariatePolynomial#factor(MultivariatePolynomial)} does over the rational numbers (see there), but modulo
 * primes below {@code 2³¹}, with numbers that fit in a {@code long}. Both factors get the leading coefficient {@code l}
 * of {@code f} in {@code x}, so the lifted factor of {@code l f} is {@code G = l F / lc(F)} for a factor {@code F} of
 * {@code f}, which has integer coefficients, and is unique modulo a prime for which {@code g} and {@code h} stay without
 * common factors and keep their degrees. Its coefficients are found modulo several primes, combined by the Chinese
 * remainder theorem until a trial division shows that it divides {@code l f}, or until it doesn't change anymore, if it
 * doesn't. Wang's algorithm (EEZ) lifts modulo a power of one prime instead; modulo several primes is our choice, like
 * for the greatest common divisors of {@link ModularGcd}.
 * <p>
 * The polynomials modulo a prime are sparse, with the exponents of all their variables packed in one {@code long}.
 *
 * @see <a href="https://doi.org/10.1090/S0025-5718-1978-0568284-3">Wang: An improved multivariate polynomial factoring algorithm (1978)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hensel%27s_lemma">Wikipedia: Hensel's lemma</a>
 * @see <a href="https://en.wikipedia.org/wiki/Chinese_remainder_theorem">Wikipedia: Chinese remainder theorem</a>
 * @since 1.1
 */
final class ModularHensel {

    /**
     * Modulo how many primes at most a factor is lifted, before giving up (our choice).
     */
    private static final int MAX_PRIMES = 40;

    private static final long FIRST_PRIME = 2147483647L;

    private final MultivariatePolynomial polynomial;
    private final int x;
    private final int[] point;
    /**
     * The variable of each of the variables here: {@code x} first, then the others.
     */
    private final int[] locals;
    private final int bits;
    private final long mask;
    private final Map<Long, Optional<Image>> images = new HashMap<>();
    private MultivariatePolynomial target;

    private ModularHensel(MultivariatePolynomial polynomial, int x, List<Integer> others, int[] point, int bits) {
        this.polynomial = polynomial;
        this.x = x;
        this.point = point;
        this.locals = new int[others.size() + 1];
        locals[0] = x;
        for (int i = 0; i < others.size(); i++) {
            locals[i + 1] = others.get(i);
        }
        this.bits = bits;
        this.mask = (1L << bits) - 1;
    }

    /**
     * For a primitive {@code polynomial} with integer coefficients, in {@code x} and the {@code others}, which get the
     * values of {@code point}: empty if its exponents don't fit.
     */
    static Optional<ModularHensel> of(MultivariatePolynomial polynomial, int x, List<Integer> others, int[] point) {
        for (RationalNumber coefficient : polynomial.terms().values()) {
            if (!coefficient.getDenominator().equals(BigInteger.ONE)) {
                return Optional.empty();
            }
        }
        int bits = 63 / (others.size() + 1);
        long degree = polynomial.degree(x);
        for (int v : others) {
            degree = Math.max(degree, polynomial.degree(v));
        }
        // l f has at most twice the degree, and the products of the factors, while they are lifted, twice that
        if (8 * degree >= 1L << bits) {
            return Optional.empty();
        }
        return Optional.of(new ModularHensel(polynomial.normalized(), x, others, point, bits));
    }

    /**
     * What lifting found: a factor, or whether the factorization is not one of the polynomial, or neither, if it is not
     * known.
     */
    record Lifted(Optional<MultivariatePolynomial> factor, boolean known) {
        static final Lifted NOT_A_FACTORIZATION = new Lifted(Optional.empty(), true);
        static final Lifted UNKNOWN = new Lifted(Optional.empty(), false);
    }

    /**
     * The factor of the polynomial of which the value at the point is {@code g} (times a number), lifted from the
     * factorization {@code g h} of that value.
     */
    Lifted lift(Polynomial<RationalNumber> g, Polynomial<RationalNumber> h) {
        Map<Exponents, BigInteger> combined = null;
        BigInteger modulus = BigInteger.ONE;
        long p = FIRST_PRIME;
        int primes = 0;
        for (int tried = 0; tried < 2 * MAX_PRIMES && primes < MAX_PRIMES; tried++, p = IntegerUtils.previousPrime(p)) {
            Optional<Image> image = image(p);
            if (image.isEmpty()) {
                continue;
            }
            Optional<Optional<Map<Exponents, Long>>> lifted = image.get().lift(g, h);
            if (lifted.isEmpty()) {
                continue;
            }
            if (lifted.get().isEmpty()) {
                return Lifted.NOT_A_FACTORIZATION;
            }
            primes++;
            Map<Exponents, BigInteger> next = combined == null
                ? ModularGcd.symmetric(lifted.get().get(), p)
                : ModularGcd.chineseRemainder(combined, modulus, lifted.get().get(), p);
            modulus = modulus.multiply(BigInteger.valueOf(p));
            boolean unchanged = next.equals(combined);
            combined = next;
            Optional<MultivariatePolynomial> factor = factor(combined);
            if (factor.isPresent()) {
                return new Lifted(factor, true);
            }
            if (unchanged) {
                return Lifted.NOT_A_FACTORIZATION;
            }
        }
        return Lifted.UNKNOWN;
    }

    /**
     * The primitive part, in {@code x}, of the lifted factor {@code G}, if {@code G} divides {@code l f}, and it is not
     * a number or the polynomial itself.
     */
    private Optional<MultivariatePolynomial> factor(Map<Exponents, BigInteger> coefficients) {
        MultivariatePolynomial lifted = ModularGcd.polynomial(polynomial.variables(), coefficients);
        if (lifted.isZero()) {
            return Optional.empty();
        }
        if (target == null) {
            List<MultivariatePolynomial> lcs = polynomial.coefficients(x);
            target = polynomial.times(lcs.get(lcs.size() - 1));
        }
        if (!ModularGcd.divides(lifted.normalized(), target)) {
            return Optional.empty();
        }
        MultivariatePolynomial factor = lifted.dividedBy(lifted.content(x)).orElseThrow().normalized();
        if (factor.isConstant() || factor.equals(polynomial) || !ModularGcd.divides(factor, polynomial)) {
            return Optional.empty();
        }
        return Optional.of(factor);
    }

    /**
     * The polynomial modulo {@code p}, shifted to the point, if {@code p} keeps its degree in {@code x}, and the value
     * of its leading coefficient at the point.
     */
    private Optional<Image> image(long p) {
        return images.computeIfAbsent(p, prime -> {
            Arithmetic arithmetic = new Arithmetic(prime, bits, mask);
            BigInteger modulus = BigInteger.valueOf(prime);
            Accumulator accumulator = new Accumulator(polynomial.terms().size(), prime);
            polynomial.terms().forEach((exponents, coefficient) -> {
                long key = 0;
                for (int i = 0; i < locals.length; i++) {
                    key |= arithmetic.key(i, exponents.exponents()[locals[i]]);
                }
                accumulator.add(key, coefficient.getNumerator().mod(modulus).longValue());
            });
            Sparse f = accumulator.sparse();
            for (int i = 1; i < locals.length; i++) {
                f = arithmetic.shifted(f, i, point[i - 1]);
            }
            int d = arithmetic.degree(f, 0);
            if (d != polynomial.degree(x)) {
                return Optional.empty();
            }
            Sparse leading = arithmetic.coefficient(f, 0, d);
            long l0 = arithmetic.constant(leading);
            if (l0 == 0) {
                return Optional.empty();
            }
            return Optional.of(new Image(arithmetic, arithmetic.times(f, leading), leading, l0));
        });
    }

    /**
     * The polynomial times its leading coefficient {@code l} in {@code x}, and {@code l}, modulo a prime, with the
     * other variables shifted, so that the point is at {@code 0}, and {@code l} there.
     */
    private final class Image {
        private final Arithmetic arithmetic;
        private final long p;
        private final Sparse target;
        private final Sparse leading;
        private final long l0;
        private final int[] degrees;
        private long[] ug;
        private long[] uh;
        private long[] t;

        Image(Arithmetic arithmetic, Sparse target, Sparse leading, long l0) {
            this.arithmetic = arithmetic;
            this.p = arithmetic.p;
            this.target = target;
            this.leading = leading;
            this.l0 = l0;
            this.degrees = new int[locals.length];
            for (int v = 0; v < locals.length; v++) {
                degrees[v] = arithmetic.degree(target, v);
            }
        }

        /**
         * The lifted factor {@code G}, shifted back, empty if {@code g h} is not a factorization, or empty itself if
         * the prime is not suitable for {@code g} and {@code h}.
         */
        Optional<Optional<Map<Exponents, Long>>> lift(Polynomial<RationalNumber> g, Polynomial<RationalNumber> h) {
            Optional<long[]> rg = reduced(g);
            Optional<long[]> rh = reduced(h);
            if (rg.isEmpty() || rh.isEmpty()) {
                return Optional.empty();
            }
            // both with leading coefficient l(0), so that their product is that of l f at the point
            ug = ModularPolynomials.times(rg.get(), l0 * IntegerUtils.modInverse(rg.get()[g.degree()], p) % p, p);
            uh = ModularPolynomials.times(rh.get(), l0 * IntegerUtils.modInverse(rh.get()[h.degree()], p) % p, p);
            Optional<long[][]> bezout = ModularPolynomials.extendedGcd(ug, uh, p);
            if (bezout.isEmpty()) {
                return Optional.empty();
            }
            t = bezout.get()[1];
            int dg = g.degree();
            int dh = h.degree();
            Sparse big = arithmetic.of(ug);
            Sparse small = arithmetic.of(uh);
            for (int y = 1; y < locals.length; y++) {
                // l f and l, with the variables after y 0
                Sparse f = arithmetic.zeroFrom(target, y + 1);
                Sparse lj = arithmetic.zeroFrom(leading, y + 1);
                big = arithmetic.withLeading(big, dg, lj);
                small = arithmetic.withLeading(small, dh, lj);
                Sparse g0 = arithmetic.coefficient(big, y, 0);
                Sparse h0 = arithmetic.coefficient(small, y, 0);
                int degree = 0;
                for (int v = 1; v < y; v++) {
                    degree = Math.max(degree, degrees[v]);
                }
                Sparse error = arithmetic.minus(f, arithmetic.times(big, small));
                int dy = arithmetic.degree(f, y);
                for (int k = 1; k <= dy && !error.isZero(); k++) {
                    if (arithmetic.lowest(error, y) < k) {
                        return Optional.of(Optional.empty());
                    }
                    Sparse c = arithmetic.coefficient(error, y, k);
                    if (c.isZero()) {
                        continue;
                    }
                    Sparse[] solution = diophantine(g0, h0, c, y - 1, degree);
                    Sparse sigma = arithmetic.timesPower(solution[0], y, k);
                    Sparse tau = arithmetic.timesPower(solution[1], y, k);
                    // l f - (G + σ) (H + τ)
                    error = arithmetic.minus(error, arithmetic.plus(arithmetic.plus(arithmetic.times(sigma, small), arithmetic.times(big, tau)), arithmetic.times(sigma, tau)));
                    big = arithmetic.plus(big, sigma);
                    small = arithmetic.plus(small, tau);
                }
                if (!error.isZero()) {
                    return Optional.of(Optional.empty());
                }
            }
            for (int i = 1; i < locals.length; i++) {
                big = arithmetic.shifted(big, i, -point[i - 1]);
            }
            Map<Exponents, Long> result = new HashMap<>();
            int variables = polynomial.variables();
            for (int i = 0; i < big.keys().length; i++) {
                int[] exponents = new int[variables];
                for (int v = 0; v < locals.length; v++) {
                    exponents[locals[v]] = arithmetic.exponent(big.keys()[i], v);
                }
                result.put(new Exponents(exponents), big.coefficients()[i]);
            }
            return Optional.of(Optional.of(result));
        }

        /**
         * {@code σ} and {@code τ} with {@code σ h + τ g = c}, with a degree of {@code σ} in {@code x} lower than that of
         * {@code g}, in {@code x} and the first {@code lower} other variables, like
         * {@link MultivariatePolynomial#factor(MultivariatePolynomial)} finds them over the rational numbers.
         */
        private Sparse[] diophantine(Sparse g, Sparse h, Sparse c, int lower, int degree) {
            if (lower == 0) {
                // t h = 1 modulo g, so σ = t c mod g
                long[] uc = arithmetic.univariate(c);
                long[] sigma = ModularPolynomials.remainder(ModularPolynomials.times(t, uc, p), ug, p);
                long[] tau = ModularPolynomials.quotient(ModularPolynomials.minus(uc, ModularPolynomials.times(sigma, uh, p), p), ug, p);
                return new Sparse[] {arithmetic.of(sigma), arithmetic.of(tau)};
            }
            int y = lower;
            Sparse g0 = arithmetic.coefficient(g, y, 0);
            Sparse h0 = arithmetic.coefficient(h, y, 0);
            Sparse[] first = diophantine(g0, h0, arithmetic.coefficient(c, y, 0), lower - 1, degree);
            Sparse sigma = first[0];
            Sparse tau = first[1];
            Sparse error = arithmetic.minus(c, arithmetic.plus(arithmetic.times(sigma, h), arithmetic.times(tau, g)));
            for (int k = 1; k <= degree && !error.isZero(); k++) {
                Sparse ck = arithmetic.coefficient(error, y, k);
                if (ck.isZero()) {
                    continue;
                }
                Sparse[] next = diophantine(g0, h0, ck, lower - 1, degree);
                Sparse s = arithmetic.timesPower(next[0], y, k);
                Sparse u = arithmetic.timesPower(next[1], y, k);
                error = arithmetic.minus(error, arithmetic.plus(arithmetic.times(s, h), arithmetic.times(u, g)));
                sigma = arithmetic.plus(sigma, s);
                tau = arithmetic.plus(tau, u);
            }
            return new Sparse[] {sigma, tau};
        }

        /**
         * The polynomial with rational coefficients modulo {@code p}, if no denominator is divisible by it, and its
         * leading coefficient isn't.
         */
        private Optional<long[]> reduced(Polynomial<RationalNumber> polynomial) {
            BigInteger modulus = BigInteger.valueOf(p);
            long[] result = new long[polynomial.degree() + 1];
            for (int i = 0; i < result.length; i++) {
                RationalNumber coefficient = polynomial.getCoefficient(i);
                long denominator = coefficient.getDenominator().mod(modulus).longValue();
                if (denominator == 0) {
                    return Optional.empty();
                }
                result[i] = coefficient.getNumerator().mod(modulus).longValue() * IntegerUtils.modInverse(denominator, p) % p;
            }
            return result[result.length - 1] == 0 ? Optional.empty() : Optional.of(result);
        }
    }

    /**
     * A polynomial modulo a prime: its terms, with the exponents of the variables packed in a key, and their
     * coefficients, from {@code 1} to {@code p - 1}, in no order.
     */
    private record Sparse(long[] keys, long[] coefficients) {
        static final Sparse ZERO = new Sparse(new long[0], new long[0]);

        boolean isZero() {
            return keys.length == 0;
        }
    }

    /**
     * Arithmetic with {@link Sparse} polynomials modulo {@code p}, of which the exponent of variable {@code v} is in
     * the bits from {@code v bits} of the keys.
     */
    private record Arithmetic(long p, int bits, long mask) {

        int exponent(long key, int variable) {
            return (int) ((key >>> (variable * bits)) & mask);
        }

        long key(int variable, int exponent) {
            return (long) exponent << (variable * bits);
        }

        Sparse plus(Sparse a, Sparse b) {
            Accumulator accumulator = new Accumulator(a.keys().length + b.keys().length, p);
            accumulator.add(a, false);
            accumulator.add(b, false);
            return accumulator.sparse();
        }

        Sparse minus(Sparse a, Sparse b) {
            Accumulator accumulator = new Accumulator(a.keys().length + b.keys().length, p);
            accumulator.add(a, false);
            accumulator.add(b, true);
            return accumulator.sparse();
        }

        Sparse times(Sparse a, Sparse b) {
            if (a.isZero() || b.isZero()) {
                return Sparse.ZERO;
            }
            Accumulator accumulator = new Accumulator((int) Math.min((long) a.keys().length * b.keys().length, 1 << 16), p);
            for (int i = 0; i < a.keys().length; i++) {
                long key = a.keys()[i];
                long coefficient = a.coefficients()[i];
                for (int j = 0; j < b.keys().length; j++) {
                    accumulator.add(key + b.keys()[j], coefficient * b.coefficients()[j] % p);
                }
            }
            return accumulator.sparse();
        }

        /**
         * Times {@code variable} to the power {@code k}.
         */
        Sparse timesPower(Sparse a, int variable, int k) {
            long shift = key(variable, k);
            long[] keys = a.keys().clone();
            for (int i = 0; i < keys.length; i++) {
                keys[i] += shift;
            }
            return new Sparse(keys, a.coefficients());
        }

        /**
         * The coefficient of {@code variable} to the power {@code k}.
         */
        Sparse coefficient(Sparse a, int variable, int k) {
            long shift = key(variable, k);
            int count = 0;
            for (long key : a.keys()) {
                if (exponent(key, variable) == k) {
                    count++;
                }
            }
            long[] keys = new long[count];
            long[] coefficients = new long[count];
            int j = 0;
            for (int i = 0; i < a.keys().length; i++) {
                if (exponent(a.keys()[i], variable) == k) {
                    keys[j] = a.keys()[i] - shift;
                    coefficients[j++] = a.coefficients()[i];
                }
            }
            return new Sparse(keys, coefficients);
        }

        /**
         * With the variables from {@code from} {@code 0}.
         */
        Sparse zeroFrom(Sparse a, int from) {
            int shift = from * bits;
            if (shift >= 63) {
                return a;
            }
            int count = 0;
            for (long key : a.keys()) {
                if (key >>> shift == 0) {
                    count++;
                }
            }
            long[] keys = new long[count];
            long[] coefficients = new long[count];
            int j = 0;
            for (int i = 0; i < a.keys().length; i++) {
                if (a.keys()[i] >>> shift == 0) {
                    keys[j] = a.keys()[i];
                    coefficients[j++] = a.coefficients()[i];
                }
            }
            return new Sparse(keys, coefficients);
        }

        int degree(Sparse a, int variable) {
            int result = -1;
            for (long key : a.keys()) {
                result = Math.max(result, exponent(key, variable));
            }
            return result;
        }

        int lowest(Sparse a, int variable) {
            int result = Integer.MAX_VALUE;
            for (long key : a.keys()) {
                result = Math.min(result, exponent(key, variable));
            }
            return result;
        }

        /**
         * The coefficient of the term without variables.
         */
        long constant(Sparse a) {
            for (int i = 0; i < a.keys().length; i++) {
                if (a.keys()[i] == 0) {
                    return a.coefficients()[i];
                }
            }
            return 0;
        }

        /**
         * A polynomial in the first variable only as an array of its coefficients.
         */
        long[] univariate(Sparse a) {
            long[] result = new long[degree(a, 0) + 1];
            for (int i = 0; i < a.keys().length; i++) {
                result[(int) a.keys()[i]] = a.coefficients()[i];
            }
            return result;
        }

        /**
         * An array of coefficients as a polynomial in the first variable.
         */
        Sparse of(long[] coefficients) {
            Accumulator accumulator = new Accumulator(coefficients.length, p);
            for (int i = 0; i < coefficients.length; i++) {
                accumulator.add(i, coefficients[i]);
            }
            return accumulator.sparse();
        }

        /**
         * With its coefficient of the first variable to the power {@code degree} replaced by {@code leading}.
         */
        Sparse withLeading(Sparse a, int degree, Sparse leading) {
            return plus(minus(a, timesPower(coefficient(a, 0, degree), 0, degree)), timesPower(leading, 0, degree));
        }

        /**
         * With {@code variable} replaced by {@code variable + value}, by the binomial theorem.
         */
        Sparse shifted(Sparse a, int variable, long value) {
            long v = Math.floorMod(value, p);
            if (v == 0) {
                return a;
            }
            int degree = Math.max(0, degree(a, variable));
            long[] powers = new long[degree + 1];
            powers[0] = 1;
            for (int i = 1; i <= degree; i++) {
                powers[i] = powers[i - 1] * v % p;
            }
            long[][] binomials = new long[degree + 1][];
            for (int n = 0; n <= degree; n++) {
                binomials[n] = new long[n + 1];
                binomials[n][0] = 1;
                binomials[n][n] = 1;
                for (int k = 1; k < n; k++) {
                    binomials[n][k] = (binomials[n - 1][k - 1] + binomials[n - 1][k]) % p;
                }
            }
            Accumulator accumulator = new Accumulator(a.keys().length * 2, p);
            for (int i = 0; i < a.keys().length; i++) {
                int e = exponent(a.keys()[i], variable);
                long rest = a.keys()[i] - key(variable, e);
                long coefficient = a.coefficients()[i];
                for (int k = 0; k <= e; k++) {
                    accumulator.add(rest + key(variable, k), coefficient * binomials[e][k] % p * powers[e - k] % p);
                }
            }
            return accumulator.sparse();
        }
    }

    /**
     * The sums of the coefficients of terms with the same key, modulo {@code p}, in an open addressing hash table.
     */
    private static final class Accumulator {
        private static final long EMPTY = -1;
        private final long p;
        private long[] keys;
        private long[] values;
        private int size;

        Accumulator(int expected, long p) {
            this.p = p;
            int capacity = Integer.highestOneBit(Math.max(8, 2 * expected) - 1) << 1;
            keys = new long[capacity];
            Arrays.fill(keys, EMPTY);
            values = new long[capacity];
        }

        void add(long key, long value) {
            if (value == 0) {
                return;
            }
            if (2 * (size + 1) > keys.length) {
                grow();
            }
            int m = keys.length - 1;
            long hash = key * 0x9E3779B97F4A7C15L;
            int i = (int) (hash ^ (hash >>> 32)) & m;
            while (true) {
                long k = keys[i];
                if (k == EMPTY) {
                    keys[i] = key;
                    values[i] = value;
                    size++;
                    return;
                }
                if (k == key) {
                    long sum = values[i] + value;
                    values[i] = sum >= p ? sum - p : sum;
                    return;
                }
                i = (i + 1) & m;
            }
        }

        void add(Sparse a, boolean negated) {
            for (int i = 0; i < a.keys().length; i++) {
                add(a.keys()[i], negated ? p - a.coefficients()[i] : a.coefficients()[i]);
            }
        }

        private void grow() {
            long[] oldKeys = keys;
            long[] oldValues = values;
            keys = new long[oldKeys.length * 2];
            Arrays.fill(keys, EMPTY);
            values = new long[oldKeys.length * 2];
            size = 0;
            for (int i = 0; i < oldKeys.length; i++) {
                if (oldKeys[i] != EMPTY && oldValues[i] != 0) {
                    add(oldKeys[i], oldValues[i]);
                }
            }
        }

        Sparse sparse() {
            int count = 0;
            for (int i = 0; i < keys.length; i++) {
                if (keys[i] != EMPTY && values[i] != 0) {
                    count++;
                }
            }
            long[] resultKeys = new long[count];
            long[] resultValues = new long[count];
            int j = 0;
            for (int i = 0; i < keys.length; i++) {
                if (keys[i] != EMPTY && values[i] != 0) {
                    resultKeys[j] = keys[i];
                    resultValues[j++] = values[i];
                }
            }
            return new Sparse(resultKeys, resultValues);
        }
    }
}

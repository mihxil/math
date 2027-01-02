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
package org.meeuw.math.abstractalgebra.galois;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import org.meeuw.math.Example;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.Randomizable;
import org.meeuw.math.Synonym;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials;
import org.meeuw.math.exceptions.InvalidStructureCreationException;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.degree;
import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.minus;
import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.powMod;
import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.remainder;
import static org.meeuw.math.abstractalgebra.polynomial.ModularPolynomials.trimmed;

/**
 * The finite ('Galois') field GF(pⁿ), with {@code q = pⁿ} elements, for a prime {@code p} and {@code n ≥ 1}.
 * <p>
 * Its elements are the polynomials in α of degree less than {@code n}, with coefficients modulo {@code p}, where α is a
 * root of the {@link #getModulus() modulus}: a monic irreducible polynomial of degree {@code n}. Adding them is adding
 * their coefficients modulo {@code p}, multiplying them is multiplying the polynomials, and taking the remainder after
 * division by the modulus. For every {@code q} there is just one such field (up to isomorphism), whichever modulus is
 * used.
 * <p>
 * For {@code n = 1} this is the same field as {@link org.meeuw.math.abstractalgebra.integers.ModuloField ℤ/pℤ}. For
 * {@code n > 1} it is not the integers modulo {@code pⁿ}, which have divisors of zero.
 * <p>
 * {@link #of(int, int)} uses the first irreducible polynomial of degree {@code n}, ordering them by their coefficients
 * as digits of a number in base {@code p}, the constant term the least significant. This choice is ours. For GF(2⁸) it
 * is {@code x⁸ + x⁴ + x³ + x + 1}, the one used by AES. Another modulus can be given with {@link #of(int, int...)}.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 * @see <a href="https://en.wikipedia.org/wiki/Finite_field">Wikipedia: Finite field</a>
 * @see <a href="https://en.wikipedia.org/wiki/Finite_field_arithmetic">Wikipedia: Finite field arithmetic</a>
 * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials_over_finite_fields">Wikipedia: Factorization of polynomials over finite fields (Rabin's test of irreducibility)</a>
 */
@Example(value = Field.class, string = "GF(pⁿ)")
public class GaloisField extends AbstractAlgebraicStructure<GaloisElement>
    implements Field<GaloisElement>, Streamable<GaloisElement>, Randomizable<GaloisElement>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * The symbol for the root of the modulus, in which the elements are written.
     *
     * @since 1.1
     */
    public static final String ALPHA = "α";

    private static final Map<List<Integer>, GaloisField> INSTANCES = new ConcurrentHashMap<>();

    /**
     * The field with 4 elements: {@code 0, 1, α, α + 1}, where {@code α² = α + 1}.
     *
     * @since 1.1
     */
    @Example(Field.class)
    public static final GaloisField GF4 = of(2, 2);

    /**
     * The prime {@code p}: the characteristic of the field.
     */
    @Getter
    final int p;

    /**
     * The degree {@code n} of the field over ℤ/pℤ.
     */
    @Getter
    final int n;

    /**
     * The number of elements {@code q = pⁿ}.
     */
    @Getter
    final long q;

    final int[] modulus;

    private final long[] longModulus;

    @Getter
    final Cardinality cardinality;

    private final GaloisElement zero;
    private final GaloisElement one;
    private final GaloisElement alpha;

    /**
     * The field with {@code pⁿ} elements.
     *
     * @param p a prime
     * @param n the degree, at least 1
     * @return GF(pⁿ), with the first irreducible polynomial of degree {@code n} as modulus
     * @throws InvalidStructureCreationException if {@code p} is not a prime, {@code n < 1}, or {@code pⁿ} is too big
     * @since 1.1
     */
    public static GaloisField of(int p, int n) {
        check(p, n);
        return of(p, firstIrreducible(p, n));
    }

    /**
     * The field GF(pⁿ) with a given modulus.
     *
     * @param p a prime
     * @param modulus the coefficients of a monic irreducible polynomial modulo {@code p}, of degree {@code n}, the
     *                constant term first. E.g. {@code 1, 1, 0, 1, 1, 0, 0, 0, 1} for {@code x⁸ + x⁴ + x³ + x + 1}.
     * @return GF(pⁿ), with the polynomial as modulus
     * @throws InvalidStructureCreationException if the polynomial is not monic and irreducible
     * @since 1.1
     */
    public static GaloisField of(int p, int... modulus) {
        int n = modulus.length - 1;
        check(p, n);
        int[] m = new int[modulus.length];
        for (int i = 0; i < m.length; i++) {
            m[i] = Math.floorMod(modulus[i], p);
        }
        if (m[n] != 1) {
            throw new InvalidStructureCreationException("The modulus " + polynomial(m, "x") + " is not monic");
        }
        if (!irreducible(p, m)) {
            throw new InvalidStructureCreationException("The modulus " + polynomial(m, "x") + " is not irreducible modulo " + p);
        }
        List<Integer> key = new ArrayList<>();
        key.add(p);
        for (int c : m) {
            key.add(c);
        }
        return INSTANCES.computeIfAbsent(key, k -> new GaloisField(p, m));
    }

    private GaloisField(int p, int[] modulus) {
        super(GaloisElement.class);
        this.p = p;
        this.n = modulus.length - 1;
        this.modulus = modulus;
        this.longModulus = longs(modulus);
        this.q = power(p, n);
        this.cardinality = Cardinality.of(q);
        this.zero = new GaloisElement(this, new int[n]);
        this.one = element(1);
        int[] a = new int[n];
        if (n > 1) {
            a[1] = 1;
        } else {
            // α is the root of x + m₀
            a[0] = Math.floorMod(-modulus[0], p);
        }
        this.alpha = new GaloisElement(this, a);
    }

    private static void check(int p, int n) {
        if (p < 2 || !IntegerUtils.isPrime(p)) {
            throw new InvalidStructureCreationException(p + " is not a prime");
        }
        if (n < 1) {
            throw new InvalidStructureCreationException("The degree must be at least 1, but it is " + n);
        }
        power(p, n);
    }

    private static long power(int p, int n) {
        long result = 1;
        try {
            for (int i = 0; i < n; i++) {
                result = Math.multiplyExact(result, p);
            }
        } catch (ArithmeticException ae) {
            throw new InvalidStructureCreationException(p + "^" + n + " is too big");
        }
        return result;
    }

    /**
     * The modulus, a monic irreducible polynomial of degree {@code n}, of which {@link #alpha() α} is a root.
     *
     * @return its coefficients, the constant term first
     * @since 1.1
     */
    public int[] getModulus() {
        return modulus.clone();
    }

    @Override
    @Synonym("0")
    public GaloisElement zero() {
        return zero;
    }

    @Override
    @Synonym("1")
    public GaloisElement one() {
        return one;
    }

    /**
     * α, the root of the {@link #getModulus() modulus}, in which all elements are written.
     *
     * @return α
     * @since 1.1
     */
    public GaloisElement alpha() {
        return alpha;
    }

    /**
     * The element with the given number: the digits of {@code index} in base {@code p} are its coefficients, the
     * constant term the least significant. This numbers the elements from 0 to {@code q - 1}.
     *
     * @param index a number from 0 to {@code q - 1}
     * @return the element
     * @since 1.1
     */
    public GaloisElement element(long index) {
        if (index < 0 || index >= q) {
            throw new IllegalArgumentException(index + " is not in [0, " + q + ")");
        }
        int[] coefficients = new int[n];
        for (int i = 0; i < n; i++) {
            coefficients[i] = (int) (index % p);
            index /= p;
        }
        return new GaloisElement(this, coefficients);
    }

    /**
     * The element with the given coefficients.
     *
     * @param coefficients the coefficients of the polynomial in α, the constant term first. Taken modulo {@code p}, and
     *                     reduced by the modulus if there are more than {@code n}.
     * @return the element
     * @since 1.1
     */
    public GaloisElement newElement(int... coefficients) {
        int[] c = new int[Math.max(coefficients.length, n)];
        for (int i = 0; i < coefficients.length; i++) {
            c[i] = Math.floorMod(coefficients[i], p);
        }
        return new GaloisElement(this, reduce(c));
    }

    @Override
    public Stream<GaloisElement> stream() {
        return LongStream.range(0, q)
            .mapToObj(this::element);
    }

    @Override
    public GaloisElement nextRandom(Random random) {
        int[] coefficients = new int[n];
        for (int i = 0; i < n; i++) {
            coefficients[i] = random.nextInt(p);
        }
        return new GaloisElement(this, coefficients);
    }

    /**
     * Parses what {@link GaloisElement#toString()} produces, like {@code α² + 2α + 1}. {@code x} can be used for α too, and
     * {@code ^} for the exponent.
     */
    @Override
    public GaloisElement fromString(String string) throws NotParsable {
        String s = string.replace(" ", "");
        if (s.isEmpty()) {
            throw new NotParsable("empty", string);
        }
        GaloisElement result = zero;
        for (String term : s.split("\\+", -1)) {
            result = result.plus(term(term, string));
        }
        return result;
    }

    private GaloisElement term(String term, String string) {
        int i = 0;
        while (i < term.length() && Character.isDigit(term.charAt(i))) {
            i++;
        }
        String coefficient = term.substring(0, i);
        String rest = term.substring(i);
        long exponent;
        if (rest.isEmpty()) {
            if (coefficient.isEmpty()) {
                throw new NotParsable("empty term", string);
            }
            exponent = 0;
        } else if (rest.startsWith(ALPHA) || rest.startsWith("x")) {
            String e = rest.substring(rest.startsWith(ALPHA) ? ALPHA.length() : 1);
            if (e.isEmpty()) {
                exponent = 1;
            } else {
                try {
                    exponent = Long.parseLong(e.startsWith("^") ? e.substring(1) : TextUtils.unsuperscript(e));
                } catch (IllegalArgumentException iae) {
                    throw new NotParsable("Not an exponent: " + e, iae, string);
                }
            }
        } else {
            throw new NotParsable("Not a term: " + term, string);
        }
        long c;
        try {
            c = coefficient.isEmpty() ? 1 : Long.parseLong(coefficient);
        } catch (NumberFormatException nfe) {
            throw new NotParsable(nfe, string);
        }
        return alpha.pow(exponent)
            .times(c);
    }

    @Override
    public String toString() {
        return "GF(" + p + (n > 1 ? TextUtils.superscript(n) : "") + ")";
    }

    @Override
    public Optional<Description> getDescription() {
        String example = n > 1 ?
            " In it %s = %s.".formatted(ALPHA + TextUtils.superscript(n), alpha.pow(n)) :
            "";
        return Optional.of(Description.of(
            ("The finite field with %d elements: the polynomials in %s of degree less than %d, with coefficients modulo %d, " +
                "where %s is a root of the irreducible polynomial %s. They are added and multiplied like polynomials, " +
                "taking the remainder after division by that polynomial. Every element but 0 has a reciprocal.%s")
                .formatted(q, ALPHA, n, p, ALPHA, polynomial(modulus, "x"), example),
            JavadocLinks.of(GaloisField.class)));
    }

    @Serial
    private Object readResolve() {
        return of(p, modulus);
    }

    // polynomials modulo p, as arrays of their coefficients, the constant term first: of the elements int[]s of n
    // coefficients, calculated with as the long[]s of ModularPolynomials

    /**
     * Reduces a polynomial by the modulus.
     */
    int[] reduce(int[] c) {
        return ints(remainder(longs(c), longModulus, p), n);
    }

    int[] multiply(int[] a, int[] b) {
        return ints(remainder(ModularPolynomials.times(longs(a), longs(b), p), longModulus, p), n);
    }

    /**
     * The inverse of a polynomial that is not zero modulo the modulus, by the extended Euclidean algorithm.
     */
    int[] inverse(int[] a) {
        return ints(ModularPolynomials.inverse(longs(a), longModulus, p).orElseThrow(), n);
    }

    private static long[] longs(int[] a) {
        long[] result = new long[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i];
        }
        return trimmed(result);
    }

    private static int[] ints(long[] a, int length) {
        int[] result = new int[length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (int) a[i];
        }
        return result;
    }

    /**
     * {@code x^(p^k)} modulo {@code m}.
     */
    private static long[] xToThePowerOfPToThe(int p, int k, long[] m) {
        long[] result = remainder(new long[]{0, 1}, m, p);
        BigInteger exponent = BigInteger.valueOf(p);
        for (int i = 0; i < k; i++) {
            result = powMod(result, exponent, m, p);
        }
        return result;
    }

    /**
     * Rabin's test: a monic polynomial {@code m} of degree {@code n} is irreducible modulo {@code p} if and only if
     * {@code x^(p^n) ≡ x (mod m)}, and {@code gcd(x^(p^(n/r)) - x, m) = 1} for every prime {@code r} dividing {@code n}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials_over_finite_fields#Rabin's_test_of_irreducibility">Wikipedia:
     * Factorization of polynomials over finite fields, Rabin's test of irreducibility</a>
     */
    static boolean irreducible(int p, int[] modulus) {
        long[] m = longs(modulus);
        long[] x = {0, 1};
        int n = degree(m);
        if (remainder(minus(xToThePowerOfPToThe(p, n, m), x, p), m, p).length > 0) {
            return false;
        }
        for (int r = 2; r <= n; r++) {
            if (n % r == 0 && IntegerUtils.isPrime(r)) {
                long[] g = ModularPolynomials.gcd(m, remainder(minus(xToThePowerOfPToThe(p, n / r, m), x, p), m, p), p);
                if (degree(g) > 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[] firstIrreducible(int p, int n) {
        long count = power(p, n);
        for (long v = 0; v < count; v++) {
            int[] m = new int[n + 1];
            long rest = v;
            for (int i = 0; i < n; i++) {
                m[i] = (int) (rest % p);
                rest /= p;
            }
            m[n] = 1;
            if (n > 1 && m[0] == 0) {
                continue; // divisible by x
            }
            if (irreducible(p, m)) {
                return m;
            }
        }
        throw new IllegalStateException("No irreducible polynomial of degree " + n + " modulo " + p);
    }

    /**
     * Writes a polynomial, the highest power first.
     */
    static String polynomial(int[] c, String variable) {
        StringBuilder builder = new StringBuilder();
        for (int i = c.length - 1; i >= 0; i--) {
            if (c[i] == 0) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(" + ");
            }
            if (c[i] != 1 || i == 0) {
                builder.append(c[i]);
            }
            if (i > 0) {
                builder.append(variable);
                if (i > 1) {
                    builder.append(TextUtils.superscript(i));
                }
            }
        }
        return builder.isEmpty() ? "0" : builder.toString();
    }
}

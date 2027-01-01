package org.meeuw.math.abstractalgebra.polynomial;

import lombok.Getter;

import java.lang.reflect.Array;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import org.meeuw.math.ArrayUtils;
import org.meeuw.math.Example;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.integers.IntegerElement;
import org.meeuw.math.abstractalgebra.integers.Integers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.exceptions.NotInvertibleException;
import org.meeuw.math.exceptions.NotStreamable;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.operators.SimpleAlgebraicUnaryOperator;
import org.meeuw.math.text.JavadocLinks;

import static org.meeuw.configuration.ReflectionUtils.getDeclaredMethod;
import static org.meeuw.math.CollectionUtils.navigableSet;

/**
 * The algebraic structures for polynomials (in one variable).
 * <p>
 *  For every variable, for every {@link AbelianRing} a polynomial ring object can be {@link #of(AbelianRing, String) acquired}.
 *  After that its elements, the {@link Polynomial polynomials} itself, can be instantiated with {@link #newElement(AbelianRingElement[])}
 * @since 0.19
 * @see <a href="https://en.wikipedia.org/wiki/Polynomial_ring">Wikipedia: Polynomial ring</a>
 */

public class PolynomialRing<E extends AbelianRingElement<E>>
    extends AbstractAlgebraicStructure<Polynomial<E>>
    implements
    AbelianRing<Polynomial<E>>,
    Streamable<Polynomial<E>>,
    CompoundStructure<AbelianRing<E>> {
    private static final Map<AbelianRing<?>, Map<String, PolynomialRing<?>>> CACHE = new ConcurrentHashMap<>();


    @SuppressWarnings("unchecked")
    public static <E extends AbelianRingElement<E>> PolynomialRing<E> of(AbelianRing<E> coefficientRing, String variable) {
        return (PolynomialRing<E>) CACHE.computeIfAbsent(coefficientRing, (k) -> new HashMap<>())
            .computeIfAbsent(variable, k -> new PolynomialRing<>(coefficientRing, variable));
    }

    /**
     * Defaulting version of {@link #of(AbelianRing, String)}, where the variable is 'x'.
     */
    public static <E extends AbelianRingElement<E>> PolynomialRing<E> of(AbelianRing<E> coefficientRing) {
        return of(coefficientRing, "x");
    }

    @Example(AbelianRing.class)
    public static final PolynomialRing<RationalNumber> RATIONAL_POLYNOMIALS = of(RationalNumbers.INSTANCE);

    @Example(AbelianRing.class)
    public static final PolynomialRing<IntegerElement> INTEGER_POLYNOMIALS = of(Integers.INSTANCE);

    private static final AlgebraicUnaryOperator DERIVATIVE = new SimpleAlgebraicUnaryOperator(
        getDeclaredMethod(Polynomial.class, "derivative"),
        "'",
        element -> element + "'",
        "derivative");

    private static final NavigableSet<AlgebraicUnaryOperator> UNARY_OPERATORS = navigableSet(
        Rng.UNARY_OPERATORS,
        DERIVATIVE
    );
    @Getter
    private final AbelianRing<E> coefficientRing;
    @Getter
    private final String variable;

    /**
     * The elements of a polynomial ring are built from its {@link #getCoefficientRing() coefficients}.
     */
    @Override
    public AbelianRing<E> getElementStructure() {
        return coefficientRing;
    }

    /**
     * A polynomial can have any number of coefficients.
     */
    @Override
    public boolean isFiniteDimensional() {
        return false;
    }

    private PolynomialRing(AbelianRing<E> coefficientRing, String variable) {
        this.coefficientRing = coefficientRing;
        this.variable = variable;
    }

    @Override
    public NavigableSet<AlgebraicUnaryOperator> getSupportedUnaryOperators() {
        return UNARY_OPERATORS;
    }


    @Override
    public Polynomial<E> one() {
        return new Polynomial<>(this, coefficientRing.one());
    }

    @Override
    public Polynomial<E> zero() {
        return new Polynomial<>(this);
    }

    @Override
    public boolean multiplicationIsCommutative() {
        return coefficientRing.multiplicationIsCommutative();
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0.times(coefficientRing.getCardinality());
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof PolynomialRing<?> that)) return false;

        return Objects.equals(coefficientRing, that.coefficientRing) && Objects.equals(variable, that.variable);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(coefficientRing);
        result = 31 * result + Objects.hashCode(variable);
        return result;
    }

    /**
     * Instantiate a new polynomial in this ring.
     * <p>
     * E.g. to instantiate '5 + 2·x²', call it with {@code ring.newElement(of(5), of(2))}
     * @param coefficients An array of coefficients for the polynomial. The position in the array determines to which power of the variable they apply.
     */
    @SafeVarargs
    public final Polynomial<E> newElement(E... coefficients) {
        E[] trimmed = ArrayUtils.removeTrailingIf(AdditiveMonoidElement::isZero, getCoefficientRing().getElementClass(), coefficients);
        return new Polynomial<>(this, trimmed);
    }


    /**
     * The polynomial of the lowest degree that has the given values at the given points, which must differ: the Lagrange
     * polynomial, calculated in Newton's form, {@code c₀ + c₁ (x - x₀) + c₂ (x - x₀) (x - x₁) + ...}, with the divided
     * differences {@code cₖ = [y₀, ..., yₖ]} as coefficients, which are multiplied out by Horner's method: with
     * {@code n²} operations on the coefficients, for {@code n} points, instead of {@code n³} to multiply out the products
     * of Lagrange's form. Its degree is lower than the number of points. The coefficients must be those of a field.
     *
     * @param points the points {@code xₖ}
     * @param values the values {@code yₖ} at them
     * @see <a href="https://en.wikipedia.org/wiki/Lagrange_polynomial">Wikipedia: Lagrange polynomial</a>
     * @see <a href="https://en.wikipedia.org/wiki/Newton_polynomial">Wikipedia: Newton polynomial</a>
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public Polynomial<E> interpolate(List<E> points, List<E> values) {
        if (points.size() != values.size()) {
            throw new IllegalArgumentException("As many points as values are needed: " + points + ", " + values);
        }
        int n = points.size();
        if (n == 0) {
            return zero();
        }
        // the divided differences, in place: after step k, c[i] = [y(i - k), ..., y(i)] for i ≥ k
        E[] c = (E[]) Array.newInstance(coefficientRing.getElementClass(), n);
        for (int i = 0; i < n; i++) {
            c[i] = values.get(i);
        }
        for (int k = 1; k < n; k++) {
            for (int i = n - 1; i >= k; i--) {
                E difference = points.get(i).minus(points.get(i - k));
                if (!(difference instanceof MultiplicativeGroupElement<?> invertible)) {
                    throw new NotInvertibleException(difference + " is not invertible in " + coefficientRing);
                }
                c[i] = c[i].minus(c[i - 1]).times((E) invertible.reciprocal());
            }
        }
        // Horner: ((c(n - 1) (x - x(n - 2)) + c(n - 2)) (x - x(n - 3)) + ...
        E[] result = (E[]) Array.newInstance(coefficientRing.getElementClass(), n);
        Arrays.fill(result, coefficientRing.zero());
        result[0] = c[n - 1];
        for (int k = n - 2; k >= 0; k--) {
            E xk = points.get(k);
            // result = result (x - x(k)) + c(k), of degree n - 1 - k
            for (int i = n - 1 - k; i >= 1; i--) {
                result[i] = result[i - 1].minus(result[i].times(xk));
            }
            result[0] = c[k].minus(result[0].times(xk));
        }
        return newElement(result);
    }

    @Override
    public Polynomial<E> fromString(String input) {
        return Parser.fromString(this, input);
    }

    @Override
    public String toString() {
        return coefficientRing.toString() + "[" +  variable + "]";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The polynomial ring in %s over %s".formatted(variable, coefficientRing.toString()),
            JavadocLinks.of(PolynomialRing.class)));
    }


    @Override
    public Polynomial<E> nextRandom(Random r) {
        int i = r.nextInt(5);
        E[] coefficients = coefficientRing.newArray(i);
        for (int j = 0; j < coefficients.length; j++) {
            if (r.nextBoolean()) {
                coefficients[j] = coefficientRing.nextRandom(r);
            } else {
                coefficients[j] = coefficientRing.zero();
            }
        }
        return newElement(coefficients);
    }


    @Override
    public Stream<Polynomial<E>> stream() {
        throw new NotStreamable("Not streamable");
    }
}

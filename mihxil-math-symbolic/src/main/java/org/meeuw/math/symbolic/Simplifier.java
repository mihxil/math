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
package org.meeuw.math.symbolic;

import java.math.BigInteger;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumber;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.numbers.SignedNumber;
import org.meeuw.math.operators.*;
import org.meeuw.math.uncertainnumbers.Uncertain;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.*;

/**
 * Simplifies {@link Expression expressions}, see {@link #simplify(Expression, AlgebraicStructure)}.
 * <p>
 * If the addition and the multiplication of the structure are both commutative and associative, like those of numbers,
 * an expression is brought into a normal form: a sum of terms, each a coefficient times a product of powers of factors
 * that are not numbers, like variables, functions of simplified arguments, and sums that could not be multiplied out.
 * Terms with the same factors are added, the powers of the same factor multiplied, and so:
 * <ul>
 *     <li>numbers are calculated: {@code 2 · 3} becomes {@code 6}, but only if the result is exact: {@code 1 / 3} of real
 *     numbers stays what it is, and so does {@code √2},</li>
 *     <li>{@code x + 0}, {@code 1 · x}, {@code x^1} and {@code x - x} are {@code x}, {@code x}, {@code x} and {@code 0},</li>
 *     <li>{@code 2 x + 3 x} is {@code 5 x}, {@code x · x} is {@code x²}, and {@code x / x} is {@code 1}: like is usual, it
 *     is not checked that {@code x} is not {@code 0},</li>
 *     <li>a term multiplies a sum out: {@code 2 x (x + 1)} is {@code 2 x² + 2 x}, but a sum times a sum is left as it is,</li>
 *     <li>the common factors of a polynomial and a polynomial it is divided by are cancelled: {@code (x² - 1) / (x - 1)} is
 *     {@code x + 1}, by their greatest common divisor, and {@code (x² - y²) / (x - y)} is {@code x + y}, by factoring them
 *     (see {@link #factor(Expression, AlgebraicStructure)}), if their coefficients are rational,</li>
 *     <li>the terms are sorted by their degree, highest first, like those of a polynomial,</li>
 *     <li>if more than one of the terms is a fraction, they are written as one fraction, with its numerator and
 *     denominator factored, as by {@link #factor(Expression, AlgebraicStructure)}: {@code 1 / x + 1 / y} is
 *     {@code (x + y) / (x y)}, and {@code (x² + 2 x + 1) / (x + y)} is {@code (x + 1)² / (x + y)}, but
 *     {@code x + 1 / x} stays what it is, and so does a polynomial, like {@code x² + 2 x + 1}. A denominator that is a
 *     product stays a product of its factors.</li>
 * </ul>
 * Otherwise, only the identities and the calculation of numbers are applied. That a structure has no commutative
 * multiplication, like the quaternions, is so taken into account: {@code a b - b a} is not {@code 0} then.
 *
 * @param <E> the type of the elements
 * @see <a href="https://en.wikipedia.org/wiki/Computer_algebra#Simplification">Wikipedia: Computer algebra, Simplification</a>
 * @see <a href="https://en.wikipedia.org/wiki/Canonical_form#Algebra">Wikipedia: Canonical form, Algebra</a>
 * @since 1.1
 */
public final class Simplifier<E extends AlgebraicElement<E>> {

    /**
     * The largest integer exponent that is calculated with. Our choice, to keep powers from becoming too large.
     */
    static final int MAX_EXPONENT = 1000;

    /**
     * The largest denominator of a fraction that is recognized as the value of the Lambert W function, see
     * {@link #lambertW(SpecialFunction, Expression)}.
     */
    static final int MAX_LAMBERT_DENOMINATOR = 12;

    /**
     * Up to which index {@code n} {@code n}-th roots of numbers are calculated with, see {@link #numberRoot}. Our
     * choice.
     */
    static final int MAX_ROOT_INDEX = 100;

    /**
     * Up to which number square factors are looked for in the integer under a square root, see
     * {@link #squareFactor(BigInteger)}. Our choice, to keep that from taking too long.
     */
    static final long MAX_SQUARE_SEARCH = 1_000_000;

    /**
     * Up to which multiple {@code n} {@link #trigExpand} expands {@code sin(n u)} and {@code cos(n u)}. Our choice,
     * to keep the result from becoming too large.
     */
    static final int MAX_TRIG_EXPAND = 20;

    /**
     * Up to which power a sum that is a number, like {@code 1 + √2}, is multiplied out. Our choice, to keep the result
     * from becoming too large.
     */
    static final int MAX_NUMBER_POWER = 20;

    /**
     * The largest degree of the field of an algebraic number of which roots are calculated exactly when an expression
     * is {@link #fold folded}. Our choice.
     */
    static final int MAX_ROOT_DEGREE = 4;

    /**
     * How many times a denominator is rationalized, see {@link #rationalizedReciprocal}, each time for another square
     * root in it. Our choice, to keep that from taking too long.
     */
    static final int MAX_RATIONALIZATIONS = 8;

    /**
     * The root of sums over roots, of which the polynomials are compared with this name for their roots.
     */
    private final Variable<E> bound = new Variable<>("·", () -> {
        throw new UnsupportedOperationException("A root");
    });

    private final AlgebraicStructure<E> structure;
    private final E zero;
    private final E one;
    private final boolean collect;
    private final boolean negatable;
    private final boolean divisible;
    /**
     * Whether products of trigonometric functions are made into functions of multiple angles, like
     * {@code 2 sin(x) cos(x) = sin(2 x)}. Not when they are {@link #trigExpand expanded}.
     */
    private final boolean contract;
    /**
     * Whether {@link #factor} splits polynomials into factors of degree 1, with their roots, if they can be calculated
     * exactly.
     */
    private final boolean splitting;

    Simplifier(AlgebraicStructure<E> structure) {
        this(structure, true, false);
    }

    @SuppressWarnings("unchecked")
    private Simplifier(AlgebraicStructure<E> structure, boolean contract, boolean splitting) {
        this.structure = structure;
        this.contract = contract;
        this.splitting = splitting;
        this.zero = structure instanceof AdditiveMonoid<?> monoid ? (E) monoid.zero() : null;
        this.one = structure instanceof MultiplicativeMonoid<?> monoid ? (E) monoid.one() : null;
        Set<AlgebraicBinaryOperator> operators = structure.getSupportedOperators();
        this.collect = zero != null && one != null
            && operators.contains(ADDITION) && operators.contains(MULTIPLICATION)
            && structure.isCommutative(ADDITION) && structure.isCommutative(MULTIPLICATION);
        this.negatable = structure instanceof AdditiveGroup<?> && operators.contains(SUBTRACTION);
        this.divisible = operators.contains(DIVISION);
    }

    /**
     * Simplifies the expression, see {@link Simplifier}.
     *
     * @param structure the structure of its elements, which says what may be simplified
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     */
    /**
     * The simplified expression with the logarithms of powers of rational numbers written as multiples of the
     * logarithm of the smallest base, {@code ln(4) = 2 ln(2)}, if that is shorter: {@code (ln(4) - 2) / (ln(2) - 1)}
     * is {@code 2}.
     */
    static <E extends AlgebraicElement<E>> Expression<E> withSmallestBases(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        Expression<E> replaced = simplifier.smallestBases(expression);
        if (replaced.equals(expression)) {
            return expression;
        }
        Expression<E> simplified = simplify(replaced, structure);
        return ExpressionFormatter.unicode(simplified).length() < ExpressionFormatter.unicode(expression).length() ? simplified : expression;
    }

    private Expression<E> smallestBases(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN) {
                Optional<BigInteger[]> power = rationalLogarithm(unary);
                if (power.isPresent() && !power.get()[2].abs().equals(BigInteger.ONE)) {
                    Expression<E> base = power.get()[1].equals(BigInteger.ONE) ? new Value<>(integer(power.get()[0]))
                        : new BinaryOperation<>(DIVISION, new Value<>(integer(power.get()[0])), new Value<>(integer(power.get()[1])));
                    return new BinaryOperation<>(MULTIPLICATION, new Value<>(integer(power.get()[2])), new UnaryOperation<>(LN, base));
                }
            }
            return new UnaryOperation<>(unary.getOperator(), smallestBases(unary.getOperand()));
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(smallestBases(power.getLeft()), power.getRight());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), smallestBases(binary.getLeft()), smallestBases(binary.getRight()));
        }
        if (expression instanceof FunctionApplication<E> application) {
            return new FunctionApplication<>(application.getFunction(), smallestBases(application.getArgument()));
        }
        return expression;
    }

    public static <E extends AlgebraicElement<E>> Expression<E> simplify(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (!simplifier.collect) {
            return simplifier.local(expression);
        }
        Map<Monomial<E>, E> sum = simplifier.sum(expression);
        return simplifier.written(simplifier.reducedIfSimpler(sum));
    }

    /**
     * The sum with its products and powers of sines and cosines as sines and cosines of multiple angles, like
     * {@link #trigReduce} does, if it has powers higher than squares otherwise, and that has no more terms, and no powers, like
     * {@code Simplify} of Mathematica: {@code sin⁴x + cos⁴x} is {@code cos(4 x) / 4 + 3 / 4}, but {@code sin²x cos²x}
     * stays {@code sin(2 x)² / 4}. What is simpler is our choice.
     */
    private Map<Monomial<E>, E> reducedIfSimpler(Map<Monomial<E>, E> sum) {
        if (!contract || !divisible || trigonometricDegree(sum) < 2) {
            return sum;
        }
        Map<Monomial<E>, E> contracted = contracted(sum);
        if (trigonometricDegree(contracted) <= 2) {
            // squares stay: cos²x + 2 sin²x is not 3 / 2 - cos(2 x) / 2
            return sum;
        }
        Map<Monomial<E>, E> reduced = trigReduced(sum);
        return trigonometricDegree(reduced) <= 1 && reduced.size() <= contracted.size() ? reduced : sum;
    }

    /**
     * The expression as one fraction, like {@code Together} of Mathematica: its terms with a common denominator, the
     * least common multiple of theirs. So {@code 1 / x + 1 / (x + 1)} is {@code (2 x + 1) / (x (x + 1))}. The
     * numerator is multiplied out, and the denominator is a product of factors, with which its common factors are
     * cancelled, see {@link #simplify}. Numbers are not put under a common denominator.
     * <p>
     * The result is not simplified: that would make a sum of fractions of it again.
     *
     * @param structure the structure of its elements, in which it must be possible to divide
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     * @see <a href="https://reference.wolfram.com/language/ref/Together.html">Wolfram Language: Together</a>
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> together(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (!simplifier.collect || !simplifier.divisible) {
            return simplify(expression, structure);
        }
        return simplifier.together(simplifier.sum(nested(expression, false) ? simplifier.denominatorsTogether(expression) : expression));
    }

    /**
     * Whether there is a fraction in a denominator of the expression, like in {@code 1 / (1 + 1 / x)}.
     */
    private static <E extends AlgebraicElement<E>> boolean nested(Expression<E> expression, boolean inDenominator) {
        if (expression instanceof IntPowerOperation<E> || (expression instanceof BinaryOperation<E> p && p.getOperator() == POWER)) {
            BinaryOperation<E> power = (BinaryOperation<E>) expression;
            boolean negative = power.getRight() instanceof Value<E> v && v.getValue() instanceof Number n && n.doubleValue() < 0;
            return (negative && inDenominator) || nested(power.getLeft(), inDenominator || negative);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if (binary.getOperator() == DIVISION) {
                return inDenominator || nested(binary.getLeft(), inDenominator) || nested(binary.getRight(), true);
            }
            return nested(binary.getLeft(), inDenominator) || nested(binary.getRight(), inDenominator);
        }
        return false;
    }

    /**
     * The expression as one fraction of a numerator and a denominator, in which there are no fractions, so that
     * {@link #together(Map)} can cancel it: {@code a / (b + c / d)} is {@code a d / (b d + c)}.
     */
    private Expression<E> denominatorsTogether(Expression<E> expression) {
        Expression<E>[] fraction = numeratorDenominator(expression);
        if (fraction[1] == null) {
            return fraction[0];
        }
        // multiplied out, so that their common factors are found
        return new BinaryOperation<>(DIVISION, expand(fraction[0], structure), expand(fraction[1], structure));
    }

    /**
     * The numerator and the denominator of an expression, of which the denominator is {@code null} if it is {@code 1}.
     */
    @SuppressWarnings("unchecked")
    private Expression<E>[] numeratorDenominator(Expression<E> expression) {
        if (!contains(expression, v -> true)) {
            return new Expression[]{expression, null};
        }
        boolean isPower = expression instanceof IntPowerOperation<E> || (expression instanceof BinaryOperation<E> p && p.getOperator() == POWER);
        if (isPower && ((BinaryOperation<E>) expression).getRight() instanceof Value<E> exponent && rational(exponent.getValue()).filter(r -> r[1].equals(BigInteger.ONE)).isPresent()) {
            BinaryOperation<E> power = (BinaryOperation<E>) expression;
            long n = rational(exponent.getValue()).get()[0].longValueExact();
            Expression<E>[] base = numeratorDenominator(power.getLeft());
            Expression<E> numerator = n > 0 ? base[0] : base[1];
            Expression<E> denominator = n > 0 ? base[1] : base[0];
            Expression<E> k = new Value<>(integer(BigInteger.valueOf(Math.abs(n))));
            return new Expression[]{
                numerator == null ? new Value<>(one) : new IntPowerOperation<>(numerator, k),
                denominator == null ? null : new IntPowerOperation<>(denominator, k)};
        }
        if (expression instanceof BinaryOperation<E> binary && !(expression instanceof IntPowerOperation<E>)) {
            AlgebraicBinaryOperator operator = binary.getOperator();
            boolean multiplication = isMultiplication(operator, structure);
            if (multiplication || operator == DIVISION || operator == ADDITION || operator == SUBTRACTION) {
                Expression<E>[] a = numeratorDenominator(binary.getLeft());
                Expression<E>[] b = numeratorDenominator(binary.getRight());
                if (multiplication) {
                    return new Expression[]{timesOrNull(a[0], b[0]), timesOrNull(a[1], b[1])};
                }
                if (operator == DIVISION) {
                    return new Expression[]{timesOrNull(a[0], b[1]), b[0] instanceof Value<E> v && isOne(v.getValue()) && a[1] == null ? null : timesOrNull(a[1], b[0])};
                }
                return new Expression[]{
                    new BinaryOperation<>(operator, timesOrNull(a[0], b[1]), timesOrNull(b[0], a[1])),
                    a[1] == null ? b[1] : b[1] == null ? a[1] : new BinaryOperation<>(MULTIPLICATION, a[1], b[1])};
            }
        }
        return new Expression[]{expression, null};
    }

    /**
     * The product of two expressions, of which the second may be {@code null} for {@code 1}, and the first too, if
     * they both are.
     */
    private Expression<E> timesOrNull(Expression<E> a, Expression<E> b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : new BinaryOperation<>(MULTIPLICATION, a, b);
    }

    /**
     * The expression multiplied out, like {@code Expand} of Mathematica: also products and powers of sums, like
     * {@code (x + 1)²}, which is {@code x² + 2 x + 1}. Denominators are not multiplied out.
     *
     * @param structure the structure of its elements
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     * @see <a href="https://reference.wolfram.com/language/ref/Expand.html">Wolfram Language: Expand</a>
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> expand(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (!simplifier.collect) {
            return simplify(expression, structure);
        }
        return simplifier.expression(simplifier.expanded(simplifier.sum(expression)));
    }

    /**
     * The expression with its sines and cosines of sums and of multiples expanded, and multiplied out, like
     * {@code TrigExpand} of Mathematica: {@code sin(u + v) = sin(u) cos(v) + cos(u) sin(v)},
     * {@code cos(u + v) = cos(u) cos(v) - sin(u) sin(v)}, and {@code sin(n u)} as {@code sin(u + (n - 1) u)}, for
     * integers {@code n} up to {@value #MAX_TRIG_EXPAND}. So {@code sin(2 x)} is {@code 2 cos(x) sin(x)}. Tangents of
     * sums and multiples are those of their sines and cosines, {@code tan(u) = sin(u) / cos(u)}, so {@code tan(2 x)}
     * is {@code 2 cos(x) sin(x) / (cos(x)² - sin(x)²)}. Those products are then not made into multiple angles again,
     * like {@link #simplify} does.
     *
     * @param structure the structure of its elements
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     * @see <a href="https://reference.wolfram.com/language/ref/TrigExpand.html">Wolfram Language: TrigExpand</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_trigonometric_identities#Angle_sum_and_difference_identities">Wikipedia: List of trigonometric identities, Angle sum and difference identities</a>
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> trigExpand(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure, false, false);
        if (!simplifier.collect) {
            return simplify(expression, structure);
        }
        return simplifier.expression(simplifier.expanded(simplifier.trigExpanded(simplifier.sum(expression))));
    }

    /**
     * The expression with its products and powers of sines and cosines as sums of sines and cosines of multiple angles,
     * like {@code TrigReduce} of Mathematica: {@code sin(u) sin(v) = (cos(u - v) - cos(u + v)) / 2},
     * {@code cos(u) cos(v) = (cos(u - v) + cos(u + v)) / 2}, and {@code sin(u) cos(v) = (sin(u + v) + sin(u - v)) / 2}.
     * So {@code sin(x)²} is {@code 1 / 2 - cos(2 x) / 2}. The reverse of {@link #trigExpand}. Likewise of hyperbolic
     * sines and cosines: {@code sinh(u) sinh(v) = (cosh(u + v) - cosh(u - v)) / 2},
     * {@code cosh(u) cosh(v) = (cosh(u + v) + cosh(u - v)) / 2}, and {@code sinh(u) cosh(v) = (sinh(u + v) + sinh(u - v)) / 2},
     * so {@code sinh(x)²} is {@code cosh(2 x) / 2 - 1 / 2}.
     *
     * @param structure the structure of its elements
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     * @see <a href="https://reference.wolfram.com/language/ref/TrigReduce.html">Wolfram Language: TrigReduce</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_trigonometric_identities#Product-to-sum_and_sum-to-product_identities">Wikipedia: List of trigonometric identities, Product-to-sum identities</a>
     * @see <a href="https://en.wikipedia.org/wiki/Hyperbolic_functions#Product_formulas">Wikipedia: Hyperbolic functions, Product formulas</a>
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> trigReduce(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (!simplifier.collect || !simplifier.divisible) {
            return simplify(expression, structure);
        }
        return simplifier.expression(simplifier.trigReduced(simplifier.sum(expression)));
    }

    /**
     * The expression as a product of factors, like {@code Factor} of Mathematica: as {@link #together one fraction}, of
     * which the numerator and the denominator are factored, if they are polynomials with rational coefficients, and their
     * common factors cancelled. Its variables are the factors of its terms that are not numbers, like {@code x}, {@code y},
     * or {@code sin(x)}. So {@code x³ - x} is {@code x (x + 1) (x - 1)}, and {@code x² - y²} is {@code (x + y) (x - y)}.
     * Repeated factors are found by a square-free decomposition, so {@code x⁴ + 2 x² + 1} is {@code (x² + 1)²}, and the
     * factors are irreducible (over the rational numbers), so {@code x⁴ + 4} is {@code (x² + 2 x + 2) (x² - 2 x + 2)},
     * and {@code x⁴ + 1} stays as it is (see {@link MultivariatePolynomial#factor(MultivariatePolynomial)}), but for
     * polynomials too large to factor quickly, of which some factors may be not found.
     * <p>
     * In a structure in which square roots, also of negative numbers, are exact, like the algebraic numbers of
     * {@code ℚ̄}, those factors are split further into factors of degree 1, if their roots can be calculated with square
     * roots: of degree 2, by the quadratic formula, and polynomials in {@code x²} of which that is so, like
     * {@code x⁴ + 1}, also if their coefficients are not rational. So {@code x² - 2} is {@code (x - √2) (x + √2)}, and
     * {@code x² + 1} is {@code (x - i) (x + i)}. Like the homogeneous polynomials in two variables: {@code x² + y²} is
     * {@code (x - i y) (x + i y)}. Polynomials in {@code x³} with real roots as polynomial in that, like {@code x³ - 2}, are
     * split with cube roots: into {@code (x - ∛2) (x + ∛2 / 2 + √3 ∛2 i / 2) (x + ∛2 / 2 - √3 ∛2 i / 2)}, and other
     * cubics by {@link #cardano Cardano's formula}, like {@code x³ + x + 1}, with a root
     * {@code ∛(√93 / 18 - 1 / 2) - ∛(1 / 2 + √93 / 18)}. Factors of which the roots are not numbers written with roots, like
     * {@code x³ - 3 x + 1}, which has three real roots (casus irreducibilis), stay as they are (the zeros of such a
     * factor are written with cube roots of complex numbers, like {@code ∛(-1 / 2 + √3 i / 2)}, which are not numbers
     * of {@code ℚ̄} as it writes them). A factor of which the
     * roots can't be calculated by itself may have those of the polynomial itself: {@code x⁶ - 4 x³ + 125} is
     * {@code (x² - 4 x + 5) (x⁴ + 4 x³ + 11 x² + 20 x + 25)}, but its roots are the cube roots of {@code 2 ± 11 i}, so
     * it is split into six factors of degree 1.
     *
     * @param structure the structure of its elements, in which it must be possible to divide
     * @return an expression of the same value, for any values of its variables (that it has a value for)
     * @see <a href="https://reference.wolfram.com/language/ref/Factor.html">Wolfram Language: Factor</a>
     * @see <a href="https://en.wikipedia.org/wiki/Factorization_of_polynomials">Wikipedia: Factorization of polynomials</a>
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> factor(Expression<E> expression, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure, true, true);
        if (!simplifier.collect || !simplifier.divisible || !simplifier.negatable) {
            return simplify(expression, structure);
        }
        return simplifier.factorized(simplifier.sum(expression));
    }

    /**
     * The values of the variable for which the expression is {@code 0}, each once, see {@link Solver}: from the factors
     * of its numerator, as {@link #factor} makes them, but not those for which its denominator is {@code 0}.
     *
     * @throws UnsupportedOperationException if they can't be calculated (exactly)
     */
    static <E extends AlgebraicElement<E>> List<Expression<E>> zeros(Expression<E> expression, String variable, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure, true, true);
        if (!simplifier.collect || !simplifier.divisible || !simplifier.negatable) {
            throw new UnsupportedOperationException("Can't solve in " + structure);
        }
        return simplifier.zeros(simplifier.sum(expression), variable);
    }

    /**
     * Thrown by {@link #zeros} if the expression is not a polynomial in the variable, like {@code sin(x)}.
     */
    static class NotPolynomialException extends UnsupportedOperationException {
        NotPolynomialException(String message) {
            super(message);
        }
    }

    private List<Expression<E>> zeros(Map<Monomial<E>, E> sum, String variable) {
        Fraction<E> fraction = fraction(sum);
        if (fraction.numerator().isEmpty()) {
            throw new UnsupportedOperationException("Every " + variable + " is a solution");
        }
        List<Expression<E>> poles = new ArrayList<>();
        for (Denominator<E> d : fraction.denominators()) {
            for (Denominator<E> factor : split(factored(d.polynomial())).factors()) {
                poles.addAll(zerosOfFactor(factor.polynomial(), variable));
            }
        }
        Map<Monomial<E>, E> numerator = fraction.numerator();
        // negative powers of the variable, like x² - 3 + 1 / x², times the power of it that makes it a polynomial, of
        // which 0 is a pole
        Optional<Expression<E>> x = numerator.keySet().stream()
            .flatMap(m -> m.factors().keySet().stream())
            .filter(f -> f instanceof Variable<E> v && v.getName().equals(variable))
            .findFirst();
        if (x.isPresent()) {
            long lowest = numerator.keySet().stream().mapToLong(m -> m.factors().getOrDefault(x.get(), 0L)).min().orElse(0);
            if (lowest < 0) {
                Monomial<E> times = Monomial.of(x.get(), -lowest);
                Map<Monomial<E>, E> polynomial = new LinkedHashMap<>();
                numerator.forEach((m, c) -> polynomial.put(m.times(times), c));
                numerator = polynomial;
                poles.add(new Value<>(zero));
            }
        }
        List<Expression<E>> result = new ArrayList<>();
        for (Denominator<E> factor : split(factored(numerator)).factors()) {
            for (Expression<E> zero : zerosOfFactor(factor.polynomial(), variable)) {
                if (!result.contains(zero) && !poles.contains(zero)) {
                    result.add(zero);
                }
            }
        }
        return result;
    }

    /**
     * The zeros of a polynomial that is a factor: of one of degree 1 {@code -c₀ / c₁}, of one of degree 2 by the quadratic
     * formula, with the square root as an expression, so {@code ±√5}, if it is not of a negative number (which, if it had
     * an exact square root, would have been split), and of {@code a xⁿ + c} the {@code n}-th roots of
     * {@code -c / a}, as powers {@code 1 / n}, so {@code ∛2}: of real numbers only the real ones, and of complex numbers
     * all {@code n}, with the {@code n}-th roots of unity, or as {@link Root}s, if those can't be calculated.
     */
    private List<Expression<E>> zerosOfFactor(Map<Monomial<E>, E> polynomial, String variable) {
        Optional<Expression<E>> x = polynomial.keySet().stream()
            .flatMap(m -> m.factors().keySet().stream())
            .filter(f -> f instanceof Variable<E> v && v.getName().equals(variable))
            .findFirst();
        Predicate<Variable<?>> isX = v -> v.getName().equals(variable);
        if (polynomial.keySet().stream().flatMap(m -> m.factors().keySet().stream()).anyMatch(f -> !f.equals(x.orElse(null)) && contains(f, isX))) {
            // like sin(x)
            throw new NotPolynomialException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable + ": it is not a polynomial in it");
        }
        if (x.isEmpty()) {
            return List.of();
        }
        if (polynomial.keySet().stream().anyMatch(m -> m.factors().getOrDefault(x.get(), 0L) < 0 || m.factors().getOrDefault(x.get(), 0L) > MAX_EXPONENT)) {
            throw new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable);
        }
        if (polynomial.keySet().stream().anyMatch(m -> m.factors().keySet().stream().anyMatch(f -> !f.equals(x.get())))) {
            return zerosWithExpressions(polynomial, x.get(), variable);
        }
        // a polynomial in x only, with numbers as coefficients
        List<E> c = trimmed(coefficients(polynomial, x.get()));
        int degree = c.size() - 1;
        if (degree == 1) {
            return List.of(simplified(new UnaryOperation<>(NEGATION, new BinaryOperation<>(DIVISION, new Value<>(c.get(0)), new Value<>(c.get(1))))));
        }
        if (degree == 2) {
            E discriminant = SUBTRACTION.apply(MULTIPLICATION.apply(c.get(1), c.get(1)),
                MULTIPLICATION.apply(integer(BigInteger.valueOf(4)), MULTIPLICATION.apply(c.get(0), c.get(2))));
            if (structure instanceof ScalarField<?, ?> && isNegative(discriminant)) {
                // of real numbers none, of complex numbers two, with the square root of a negative number
                return List.of();
            }
            Expression<E> minusB = new Value<>(NEGATION.apply(c.get(1)));
            Expression<E> twoA = new Value<>(MULTIPLICATION.apply(integer(BigInteger.TWO), c.get(2)));
            if (isZero(discriminant)) {
                return List.of(simplified(new BinaryOperation<>(DIVISION, minusB, twoA)));
            }
            Expression<E> root = new UnaryOperation<>(SQRT, new Value<>(discriminant));
            Expression<E> first = simplified(new BinaryOperation<>(DIVISION, new BinaryOperation<>(SUBTRACTION, minusB, root), twoA));
            Expression<E> second = simplified(new BinaryOperation<>(DIVISION, new BinaryOperation<>(ADDITION, minusB, root), twoA));
            return isNegative(c.get(2)) ? List.of(second, first) : List.of(first, second);
        }
        boolean binomial = true;
        for (int i = 1; i < degree; i++) {
            binomial &= isZero(c.get(i));
        }
        if (binomial) {
            Optional<List<Expression<E>>> complex = complexBinomial(c);
            if (complex.isPresent()) {
                return complex.get();
            }
            // x = ⁿ√(-c₀ / cₙ)
            boolean negative = isNegative(c.get(0)) == isNegative(c.get(degree));
            if (negative && degree % 2 == 0 && structure instanceof ScalarField<?, ?>) {
                return List.of();
            }
            Expression<E> r = new BinaryOperation<>(DIVISION, new Value<>(negative ? c.get(0) : NEGATION.apply(c.get(0))), new Value<>(c.get(degree)));
            Expression<E> exponent = new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(integer(BigInteger.valueOf(degree))));
            Expression<E> root = simplified(new BinaryOperation<>(POWER, r, exponent));
            if (!(structure instanceof ScalarField<?, ?>) && (!real(c.get(0)) || !real(c.get(degree)))) {
                // coefficients that are not real: their zeros are Roots
                return rootObjects(polynomial, variable)
                    .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable + " exactly"));
            }
            if (!(structure instanceof ScalarField<?, ?>)) {
                // of complex numbers, there are n of them: ⁿ√|c₀ / cₙ| times the zeros of xⁿ - 1, or, of xⁿ = -|c₀ / cₙ|,
                // of xⁿ + 1. If those can't be calculated exactly, they are Roots, and not only the real ones
                return unityTimes(root, degree, negative, x.get(), variable)
                    .or(() -> rootObjects(polynomial, variable))
                    .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable + " exactly"));
            }
            if (negative) {
                return List.of(simplified(new UnaryOperation<>(NEGATION, root)));
            }
            return degree % 2 == 0 ? List.of(simplified(new UnaryOperation<>(NEGATION, root)), root) : List.of(root);
        }
        if (degree == 3 && structure.getSupportedUnaryOperators().containsAll(List.of(COS, ACOS)) && pi().isPresent()
            && (structure instanceof ScalarField<?, ?> || (imaginaryUnit().isPresent() && c.stream().allMatch(this::real)))) {
            return realCubic(c);
        }
        if (degree == 3 && c.stream().allMatch(e -> e instanceof AbstractComplexNumber<?, ?, ?, ?>)) {
            Optional<List<Expression<E>>> cubic = complexCubic(c);
            if (cubic.isPresent()) {
                return cubic.get();
            }
        }
        int g = 0;
        for (int i = 1; i <= degree; i++) {
            if (!isZero(c.get(i))) {
                g = BigInteger.valueOf(g).gcd(BigInteger.valueOf(i)).intValue();
            }
        }
        if (g > 1) {
            Optional<List<Expression<E>>> power = zerosOfPower(c, g, x.get(), variable);
            if (power.isPresent()) {
                return power.get();
            }
        }
        if (degree == 4) {
            Optional<List<Expression<E>>> quartic = quartic(c, x.get(), variable);
            if (quartic.isPresent()) {
                return quartic.get();
            }
        }
        return rootObjects(polynomial, variable)
            .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable + " exactly"));
    }

    /**
     * The zeros of {@code x⁴ + a x³ + b x² + c x + d}, by the method of Ferrari: with {@code x = y - a / 4} it is
     * {@code y⁴ + p y² + q y + r}, which, for a positive zero {@code m} of the resolvent cubic
     * {@code 8 m³ + 8 p m² + (2 p² - 8 r) m - q²}, is {@code (y² + p / 2 + m)² - 2 m (y - q / (4 m))²}: the product of
     * {@code y² ± √(2 m) y + p / 2 + m ∓ q / (2 √(2 m))}, of which the zeros are
     * {@code y = (∓√(2 m) ± √(-2 p - 2 m ± 2 q / √(2 m))) / 2}. Of real numbers only the real ones. If
     * {@code q = 0}, {@code y⁴ + p y² + r} is a polynomial in {@code y²}, of which the zeros are those of the
     * quadratic, and their square roots. Empty if the resolvent can't be solved exactly, or has no positive zero.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Quartic_function#Ferrari's_solution">Wikipedia: Quartic function,
     * Ferrari's solution</a>
     */
    private Optional<List<Expression<E>>> quartic(List<E> coefficients, Expression<E> x, String variable) {
        Optional<List<RationalNumber>> rationals = rationals(coefficients);
        if (rationals.isPresent()) {
            return rationalQuartic(rationals.get(), x, variable);
        }
        E leading = coefficients.get(4);
        E a = DIVISION.apply(coefficients.get(3), leading);
        E b = DIVISION.apply(coefficients.get(2), leading);
        E c = DIVISION.apply(coefficients.get(1), leading);
        E d = DIVISION.apply(coefficients.get(0), leading);
        E a2 = MULTIPLICATION.apply(a, a);
        E p = SUBTRACTION.apply(b, MULTIPLICATION.apply(fraction(3, 8), a2));
        E q = ADDITION.apply(SUBTRACTION.apply(c, MULTIPLICATION.apply(fraction(1, 2), MULTIPLICATION.apply(a, b))),
            MULTIPLICATION.apply(fraction(1, 8), MULTIPLICATION.apply(a2, a)));
        E r = ADDITION.apply(SUBTRACTION.apply(ADDITION.apply(d, MULTIPLICATION.apply(fraction(-1, 4), MULTIPLICATION.apply(a, c))),
                MULTIPLICATION.apply(fraction(3, 256), MULTIPLICATION.apply(a2, a2))),
            MULTIPLICATION.apply(fraction(1, 16), MULTIPLICATION.apply(a2, b)));
        Expression<E> shift = new Value<>(DIVISION.apply(a, integer(BigInteger.valueOf(4))));
        if (isZero(q)) {
            // y⁴ + p y² + r, with x for y
            Map<Monomial<E>, E> depressed = new LinkedHashMap<>();
            depressed.put(Monomial.of(x, 4), one);
            if (!isZero(p)) {
                depressed.put(Monomial.of(x, 2), p);
            }
            if (!isZero(r)) {
                depressed.put(Monomial.one(), r);
            }
            List<Expression<E>> ys;
            try {
                ys = zeros(depressed, variable);
            } catch (UnsupportedOperationException e) {
                return Optional.empty();
            }
            return Optional.of(ys.stream().map(y -> simplified(new BinaryOperation<>(SUBTRACTION, y, shift))).toList());
        }
        Map<Monomial<E>, E> resolvent = new LinkedHashMap<>();
        resolvent.put(Monomial.of(x, 3), integer(BigInteger.valueOf(8)));
        resolvent.put(Monomial.of(x, 2), MULTIPLICATION.apply(integer(BigInteger.valueOf(8)), p));
        E linear = SUBTRACTION.apply(MULTIPLICATION.apply(integer(BigInteger.TWO), MULTIPLICATION.apply(p, p)), MULTIPLICATION.apply(integer(BigInteger.valueOf(8)), r));
        if (!isZero(linear)) {
            resolvent.put(Monomial.of(x, 1), linear);
        }
        resolvent.put(Monomial.one(), NEGATION.apply(MULTIPLICATION.apply(q, q)));
        List<Expression<E>> ms;
        try {
            ms = zeros(resolvent, variable);
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
        Expression<E> m = null;
        double largest = 0;
        for (Expression<E> candidate : ms) {
            OptionalDouble v = realValue(candidate);
            if (v.isPresent() && v.getAsDouble() > largest) {
                largest = v.getAsDouble();
                m = candidate;
            }
        }
        if (m == null) {
            return Optional.empty();
        }
        boolean real = structure instanceof ScalarField<?, ?>;
        Expression<E> rootTwoM = simplified(new UnaryOperation<>(SQRT, new BinaryOperation<>(MULTIPLICATION, new Value<>(integer(BigInteger.TWO)), m)));
        List<Expression<E>> result = new ArrayList<>();
        for (int sign : new int[]{1, -1}) {
            // y² + s √(2 m) y + p / 2 + m - s q / (2 √(2 m)) = 0
            Expression<E> discriminant = simplified(new BinaryOperation<>(ADDITION,
                new BinaryOperation<>(SUBTRACTION, new Value<>(MULTIPLICATION.apply(integer(BigInteger.valueOf(-2)), p)), new BinaryOperation<>(MULTIPLICATION, new Value<>(integer(BigInteger.TWO)), m)),
                new BinaryOperation<>(DIVISION, new Value<>(MULTIPLICATION.apply(integer(BigInteger.valueOf(2L * sign)), q)), rootTwoM)));
            OptionalDouble realValue = realValue(discriminant);
            if (realValue.isEmpty()) {
                return Optional.empty();
            }
            double value = realValue.getAsDouble();
            Expression<E> minusB = sign > 0 ? new UnaryOperation<>(NEGATION, rootTwoM) : rootTwoM;
            if (Math.abs(value) < 1e-12) {
                result.add(simplified(new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(DIVISION, minusB, new Value<>(integer(BigInteger.TWO))), shift)));
                continue;
            }
            if (value < 0 && real) {
                continue;
            }
            Expression<E> root = new UnaryOperation<>(SQRT, discriminant);
            for (Expression<E> y : List.of(new BinaryOperation<>(SUBTRACTION, minusB, root), new BinaryOperation<>(ADDITION, minusB, root))) {
                result.add(simplified(new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(DIVISION, y, new Value<>(integer(BigInteger.TWO))), shift)));
            }
        }
        return Optional.of(result);
    }

    /**
     * {@link #quartic}, of rational coefficients, with rational numbers, which stay exact, also if the elements are
     * doubles: the numbers {@code p}, {@code q} and {@code r} are written as quotients of integers, and the polynomials
     * in {@code y} and the resolvent, of which the zeros are needed, get integer coefficients.
     */
    private Optional<List<Expression<E>>> rationalQuartic(List<RationalNumber> coefficients, Expression<E> x, String variable) {
        RationalNumber leading = coefficients.get(4);
        RationalNumber a = coefficients.get(3).dividedBy(leading);
        RationalNumber b = coefficients.get(2).dividedBy(leading);
        RationalNumber c = coefficients.get(1).dividedBy(leading);
        RationalNumber d = coefficients.get(0).dividedBy(leading);
        RationalNumber a2 = a.times(a);
        RationalNumber p = b.minus(RationalNumber.of(3, 8).times(a2));
        RationalNumber q = c.minus(RationalNumber.of(1, 2).times(a).times(b)).plus(RationalNumber.of(1, 8).times(a2).times(a));
        RationalNumber r = d.minus(RationalNumber.of(1, 4).times(a).times(c)).minus(RationalNumber.of(3, 256).times(a2).times(a2))
            .plus(RationalNumber.of(1, 16).times(a2).times(b));
        Expression<E> shift = number(a.dividedBy(RationalNumber.of(4)));
        if (q.isZero()) {
            // y⁴ + p y² + r, with x for y
            List<Expression<E>> ys;
            try {
                ys = zeros(integerPolynomial(x, List.of(r, RationalNumber.ZERO, p, RationalNumber.ZERO, RationalNumber.ONE)), variable);
            } catch (UnsupportedOperationException e) {
                return Optional.empty();
            }
            return Optional.of(ys.stream().map(y -> simplified(new BinaryOperation<>(SUBTRACTION, y, shift))).toList());
        }
        // 8 m³ + 8 p m² + (2 p² - 8 r) m - q²
        RationalNumber eight = RationalNumber.of(8);
        List<Expression<E>> ms;
        try {
            ms = zeros(integerPolynomial(x, List.of(q.times(q).negation(), RationalNumber.of(2).times(p).times(p).minus(eight.times(r)), eight.times(p), eight)), variable);
        } catch (UnsupportedOperationException e) {
            return Optional.empty();
        }
        Expression<E> m = null;
        double largest = 0;
        for (Expression<E> candidate : ms) {
            OptionalDouble v = realValue(candidate);
            if (v.isPresent() && v.getAsDouble() > largest) {
                largest = v.getAsDouble();
                m = candidate;
            }
        }
        if (m == null) {
            return Optional.empty();
        }
        boolean real = structure instanceof ScalarField<?, ?>;
        Expression<E> rootTwoM = simplified(new UnaryOperation<>(SQRT, new BinaryOperation<>(MULTIPLICATION, number(2), m)));
        List<Expression<E>> result = new ArrayList<>();
        for (int sign : new int[]{1, -1}) {
            // y² + s √(2 m) y + p / 2 + m - s q / (2 √(2 m)) = 0
            Expression<E> discriminant = simplified(new BinaryOperation<>(ADDITION,
                new BinaryOperation<>(SUBTRACTION, number(RationalNumber.of(-2).times(p)), new BinaryOperation<>(MULTIPLICATION, number(2), m)),
                new BinaryOperation<>(DIVISION, number(RationalNumber.of(2L * sign).times(q)), rootTwoM)));
            OptionalDouble realValue = realValue(discriminant);
            if (realValue.isEmpty()) {
                return Optional.empty();
            }
            double value = realValue.getAsDouble();
            Expression<E> minusB = sign > 0 ? new UnaryOperation<>(NEGATION, rootTwoM) : rootTwoM;
            if (Math.abs(value) < 1e-12) {
                result.add(simplified(new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(DIVISION, minusB, number(2)), shift)));
                continue;
            }
            if (value < 0 && real) {
                continue;
            }
            Expression<E> root = new UnaryOperation<>(SQRT, discriminant);
            for (Expression<E> y : List.of(new BinaryOperation<>(SUBTRACTION, minusB, root), new BinaryOperation<>(ADDITION, minusB, root))) {
                result.add(simplified(new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(DIVISION, y, number(2)), shift)));
            }
        }
        return Optional.of(result);
    }

    /**
     * The polynomial in {@code x} with these rational coefficients, of {@code x⁰} first, times the least common multiple
     * of their denominators, so that its coefficients are integers, which are exact, also if the elements are doubles.
     */
    private Map<Monomial<E>, E> integerPolynomial(Expression<E> x, List<RationalNumber> coefficients) {
        BigInteger multiple = BigInteger.ONE;
        for (RationalNumber coefficient : coefficients) {
            BigInteger denominator = coefficient.getDenominator();
            multiple = multiple.divide(multiple.gcd(denominator)).multiply(denominator);
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (int i = coefficients.size() - 1; i >= 0; i--) {
            RationalNumber coefficient = coefficients.get(i);
            if (!coefficient.isZero()) {
                BigInteger integer = coefficient.getNumerator().multiply(multiple.divide(coefficient.getDenominator()));
                result.put(i == 0 ? Monomial.one() : Monomial.of(x, i), integer(integer));
            }
        }
        return result;
    }

    /**
     * The value of an expression without variables, if it is a real number: also of complex numbers of which the
     * imaginary part is zero. If it can't be calculated exactly, like a cube root of a complex number in {@code ℚ̄}, which
     * is not written with roots, its {@link #approximation} is used, of which an imaginary part that is smaller than
     * {@code 10⁻⁹} (relative to the real part, our choice) is taken as zero.
     */
    private OptionalDouble realValue(Expression<E> expression) {
        Expression<E> simplified = simplified(expression);
        try {
            E value = simplified.eval();
            if (value instanceof AbstractComplexNumber<?, ?, ?, ?> complex) {
                return Math.abs(complex.getImaginary().doubleValue()) < 1e-12 ? OptionalDouble.of(complex.getReal().doubleValue()) : OptionalDouble.empty();
            }
            if (value instanceof Number number) {
                return OptionalDouble.of(number.doubleValue());
            }
            if (value instanceof Scalar<?> scalar) {
                return OptionalDouble.of(scalar.doubleValue());
            }
        } catch (RuntimeException e) {
            Optional<ComplexNumber> approximation = approximation(simplified);
            if (approximation.isPresent()) {
                double real = approximation.get().getReal().doubleValue();
                double imaginary = approximation.get().getImaginary().doubleValue();
                return Math.abs(imaginary) < 1e-9 * Math.max(1, Math.abs(real)) ? OptionalDouble.of(real) : OptionalDouble.empty();
            }
        }
        return OptionalDouble.empty();
    }

    /**
     * The value of an expression without variables as a complex number of doubles, with the principal values of roots
     * and powers: also of the roots of complex numbers that can't be calculated exactly, like
     * {@code ∛(-1 / 2 + √3 i / 2)}. Empty if it has a variable, or an operation that can't be calculated so.
     *
     * @since 1.1
     */
    public static <F extends AlgebraicElement<F>> Optional<ComplexNumber> approximation(Expression<F> expression) {
        try {
            if (expression instanceof Value<F> value) {
                F v = value.getValue();
                if (v instanceof AbstractComplexNumber<?, ?, ?, ?> complex) {
                    return Optional.of(ComplexNumber.of(complex.getReal().doubleValue(), complex.getImaginary().doubleValue()));
                }
                if (v instanceof Number number) {
                    return Optional.of(ComplexNumber.of(number.doubleValue(), 0));
                }
                if (v instanceof Scalar<?> scalar) {
                    return Optional.of(ComplexNumber.of(scalar.doubleValue(), 0));
                }
                return Optional.empty();
            }
            if (expression instanceof BinaryOperation<F> binary && ComplexNumbers.INSTANCE.getSupportedOperators().contains(binary.getOperator())) {
                Optional<ComplexNumber> left = approximation(binary.getLeft());
                Optional<ComplexNumber> right = approximation(binary.getRight());
                if (left.isPresent() && right.isPresent()) {
                    return Optional.of(binary.getOperator().apply(left.get(), right.get()));
                }
                return Optional.empty();
            }
            if (expression instanceof UnaryOperation<F> unary && ComplexNumbers.INSTANCE.getSupportedUnaryOperators().contains(unary.getOperator())) {
                return approximation(unary.getOperand()).map(operand -> unary.getOperator().apply(operand));
            }
            if (expression instanceof Root<F> root) {
                return Roots.approximation(root);
            }
            if (expression instanceof ProductLog<F> productLog) {
                return productLogApproximation(productLog);
            }
            if (expression instanceof Variable<F> constant) {
                // a constant, like e, or a variable, of which there is no value
                return approximation(new Value<>(constant.eval()));
            }
            if (expression instanceof FunctionApplication<F> application) {
                Optional<ComplexNumber> argument = approximation(application.getArgument());
                if (argument.isEmpty()) {
                    return Optional.empty();
                }
                double real = argument.get().getReal().doubleValue();
                double imaginary = argument.get().getImaginary().doubleValue();
                if (application.getFunction() == BasicFunction.ABS) {
                    return Optional.of(ComplexNumber.of(Math.hypot(real, imaginary), 0));
                }
                if (application.getFunction() instanceof SpecialFunction special && Math.abs(imaginary) < 1e-12) {
                    return Optional.of(ComplexNumber.of(special.applyAsDouble(real), 0));
                }
            }
        } catch (RuntimeException e) {
            // no value
        }
        return Optional.empty();
    }

    /**
     * The value of a branch of the Lambert W function, if the branch is an integer.
     */
    private static <F extends AlgebraicElement<F>> Optional<ComplexNumber> productLogApproximation(ProductLog<F> productLog) {
        Optional<ComplexNumber> branch = approximation(productLog.getBranch());
        Optional<ComplexNumber> argument = approximation(productLog.getArgument());
        if (branch.isEmpty() || argument.isEmpty()) {
            return Optional.empty();
        }
        double k = branch.get().getReal().doubleValue();
        if (Math.abs(branch.get().getImaginary().doubleValue()) > 1e-9 || Math.abs(k - Math.rint(k)) > 1e-9) {
            return Optional.empty();
        }
        double[] w = SpecialFunction.lambertW(Math.round(k), argument.get().getReal().doubleValue(), argument.get().getImaginary().doubleValue());
        return Optional.of(ComplexNumber.of(w[0], w[1]));
    }

    private E fraction(long numerator, long denominator) {
        return DIVISION.apply(integer(BigInteger.valueOf(numerator)), integer(BigInteger.valueOf(denominator)));
    }

    /**
     * The zeros of a polynomial in {@code x} that is one in {@code y = xᵍ}, like {@code x⁴ - 10 x² + 1}: the
     * {@code g}-th roots of its zeros in {@code y}, both of them if {@code g} is even, and only of those that are not
     * negative, if it is of real numbers. So {@code x⁴ - 10 x² + 1} has the zeros {@code ±√(5 ± 2 √6)}, which are
     * {@code ±√3 ± √2}. Of complex numbers, they are the roots times the {@code g}-th roots of unity. Empty if its zeros
     * in {@code y} can only be written as {@link Root}s, like those of
     * {@code y³ + y - 1} for {@code x⁶ + x² - 1}: those of {@code x} are then {@code Root}s of their own, of the
     * polynomial in {@code x}.
     */
    private Optional<List<Expression<E>>> zerosOfPower(List<E> c, int g, Expression<E> x, String variable) {
        Map<Monomial<E>, E> reduced = new LinkedHashMap<>();
        for (int i = 0; i < c.size(); i += g) {
            if (!isZero(c.get(i))) {
                reduced.put(i == 0 ? Monomial.one() : Monomial.of(x, i / g), c.get(i));
            }
        }
        Expression<E> exponent = new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(integer(BigInteger.valueOf(g))));
        boolean real = structure instanceof ScalarField<?, ?>;
        List<Expression<E>> result = new ArrayList<>();
        List<Expression<E>> zeros = zerosOfFactor(reduced, variable);
        if (zeros.stream().anyMatch(zero -> zero instanceof Root<E>)) {
            return Optional.empty();
        }
        for (Expression<E> zero : zeros) {
            boolean negative = real && isNegative(zero.eval());
            if (negative && g % 2 == 0) {
                continue;
            }
            if (g % 2 == 0 || !real) {
                // of an odd power of a negative real number, the real root, -ᵍ√(-c), which is one of them
                Expression<E> root = g % 2 == 1 && negativeReal(zero)
                    ? simplified(new UnaryOperation<>(NEGATION, new BinaryOperation<>(POWER, new UnaryOperation<>(NEGATION, zero), exponent)))
                    : simplified(new BinaryOperation<>(POWER, zero, exponent));
                if (g == 2 || real) {
                    result.add(simplified(new UnaryOperation<>(NEGATION, root)));
                    result.add(root);
                } else {
                    // of complex numbers, there are g of them: the root times the g-th roots of unity, the zeros of xᵍ - 1
                    Map<Monomial<E>, E> unity = new LinkedHashMap<>();
                    unity.put(Monomial.of(x, g), one);
                    unity.put(Monomial.one(), NEGATION.apply(one));
                    List<Expression<E>> roots = new ArrayList<>(zeros(unity, variable));
                    Solver.sort(roots);
                    for (Expression<E> zeta : roots) {
                        result.add(simplified(new BinaryOperation<>(MULTIPLICATION, zeta, root)));
                    }
                }
            } else {
                // the real root of an odd power, also of a negative number
                Expression<E> root = simplified(new BinaryOperation<>(POWER, negative ? new UnaryOperation<>(NEGATION, zero) : zero, exponent));
                result.add(negative ? simplified(new UnaryOperation<>(NEGATION, root)) : root);
            }
        }
        return Optional.of(result);
    }

    /**
     * The zeros of a polynomial in x of which the coefficients are expressions, like {@code a x² - b}, in the same way as
     * those with numbers: {@code ±√(b / a)}. If it is not known whether what is under a root is positive, there are
     * two square roots, also of real numbers. If it is a number, like {@code -√17 / 2 - 1 / 2}, of which the value is
     * negative, there are none of real numbers. It is not known either whether the coefficient of the highest power is
     * zero, which is assumed not to be, like {@code Solve} of Mathematica does.
     */
    private List<Expression<E>> zerosWithExpressions(Map<Monomial<E>, E> polynomial, Expression<E> x, String variable) {
        // the coefficients, by the power of x
        SortedMap<Long, Map<Monomial<E>, E>> byPower = new TreeMap<>();
        polynomial.forEach((monomial, coefficient) -> {
            Map<Expression<E>, Long> rest = new LinkedHashMap<>(monomial.factors());
            Long power = rest.remove(x);
            byPower.computeIfAbsent(power == null ? 0L : power, k -> new LinkedHashMap<>())
                .put(new Monomial<>(Collections.unmodifiableMap(rest)), coefficient);
        });
        int degree = byPower.lastKey().intValue();
        List<Expression<E>> c = new ArrayList<>();
        for (long i = 0; i <= degree; i++) {
            Map<Monomial<E>, E> coefficient = byPower.get(i);
            c.add(coefficient == null ? new Value<>(zero) : expression(coefficient));
        }
        if (degree == 1) {
            return List.of(simplified(new UnaryOperation<>(NEGATION, new BinaryOperation<>(DIVISION, c.get(0), c.get(1)))));
        }
        if (byPower.size() == 2 && byPower.containsKey(0L)) {
            // x = ⁿ√(-c₀ / cₙ) times the n-th roots of unity, the zeros of xⁿ - 1 (so of real numbers ±ⁿ√ if n is even)
            Expression<E> exponent = new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(integer(BigInteger.valueOf(degree))));
            Expression<E> radicand = new UnaryOperation<>(NEGATION, new BinaryOperation<>(DIVISION, c.get(0), c.get(degree)));
            if (degree % 2 == 0 && negativeNumber(radicand)) {
                return List.of();
            }
            Expression<E> root = simplified(new BinaryOperation<>(POWER, radicand, exponent));
            Map<Monomial<E>, E> unity = new LinkedHashMap<>();
            unity.put(Monomial.of(x, degree), one);
            unity.put(Monomial.one(), NEGATION.apply(one));
            List<Expression<E>> result = new ArrayList<>();
            List<Expression<E>> roots = new ArrayList<>(zeros(unity, variable));
            Solver.sort(roots);
            for (Expression<E> zeta : roots) {
                result.add(simplified(new BinaryOperation<>(MULTIPLICATION, zeta, root)));
            }
            return result;
        }
        if (degree == 2) {
            Expression<E> discriminant = new BinaryOperation<>(SUBTRACTION, new BinaryOperation<>(MULTIPLICATION, c.get(1), c.get(1)),
                new BinaryOperation<>(MULTIPLICATION, new Value<>(integer(BigInteger.valueOf(4))), new BinaryOperation<>(MULTIPLICATION, c.get(0), c.get(2))));
            if (negativeNumber(discriminant)) {
                return List.of();
            }
            // factorized, so that a square factor comes out of the root, like 2 √(a² + b² - c²) of 4 a² + 4 b² - 4 c²
            Expression<E> root = squareOut(discriminant);
            Expression<E> minusB = new UnaryOperation<>(NEGATION, c.get(1));
            Expression<E> twoA = new BinaryOperation<>(MULTIPLICATION, new Value<>(integer(BigInteger.TWO)), c.get(2));
            return List.of(
                simplified(new BinaryOperation<>(DIVISION, new BinaryOperation<>(SUBTRACTION, minusB, root), twoA)),
                simplified(new BinaryOperation<>(DIVISION, new BinaryOperation<>(ADDITION, minusB, root), twoA)));
        }
        return rootObjects(polynomial, variable)
            .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(expression(polynomial)) + " = 0 for " + variable + " exactly"));
    }

    /**
     * The root times the zeros of {@code xⁿ - 1}, the {@code n}-th roots of unity, or, if {@code negative}, of
     * {@code xⁿ + 1}, the {@code n}-th roots of {@code -1}: the {@code n} zeros of {@code xⁿ = ±rootⁿ}. Empty if those
     * can't be calculated exactly, or there are not {@code n} of them.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Root_of_unity">Wikipedia: Root of unity</a>
     */
    private Optional<List<Expression<E>>> unityTimes(Expression<E> root, int n, boolean negative, Expression<E> x, String variable) {
        Map<Monomial<E>, E> unity = new LinkedHashMap<>();
        unity.put(Monomial.of(x, n), one);
        unity.put(Monomial.one(), negative ? one : NEGATION.apply(one));
        List<Expression<E>> roots;
        try {
            roots = new ArrayList<>(zeros(unity, variable));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (roots.size() != n || roots.stream().anyMatch(zeta -> zeta instanceof Root<E>)) {
            return Optional.empty();
        }
        Solver.sort(roots);
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> zeta : roots) {
            result.add(simplified(new BinaryOperation<>(MULTIPLICATION, zeta, root)));
        }
        return Optional.of(result);
    }

    /**
     * Of complex numbers with sines and cosines, the {@code n} zeros of {@code cₙ xⁿ + c₀}, with real coefficients:
     * {@code ⁿ√|c₀ / cₙ|} times the {@code n}-th roots of {@code ±1}, {@code cos(2 π k / n) + i sin(2 π k / n)}, or
     * {@code cos((2 k + 1) π / n) + i sin((2 k + 1) π / n)}, of which the sines and cosines are calculated if they can
     * be. Empty otherwise, like of real numbers, or of the algebraic numbers, in which they are found otherwise.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Root_of_unity">Wikipedia: Root of unity</a>
     */
    private Optional<List<Expression<E>>> complexBinomial(List<E> c) {
        int n = c.size() - 1;
        if (imaginaryUnit().isEmpty() || !structure.getSupportedUnaryOperators().containsAll(List.of(SIN, COS)) || pi().isEmpty()) {
            return Optional.empty();
        }
        Optional<BigInteger[]> c0 = rational(c.get(0));
        Optional<BigInteger[]> cn = rational(c.get(n));
        if (c0.isEmpty() || cn.isEmpty()) {
            return Optional.empty();
        }
        // xⁿ = r, with r = -c₀ / cₙ
        boolean negative = (c0.get()[0].signum() * cn.get()[0].signum()) > 0;
        Expression<E> r = new BinaryOperation<>(DIVISION, new Value<>(c.get(0)), new Value<>(c.get(n)));
        Expression<E> absolute = negative ? r : new UnaryOperation<>(NEGATION, r);
        Expression<E> root = simplified(new BinaryOperation<>(POWER, absolute,
            new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(integer(BigInteger.valueOf(n))))));
        Expression<E> i = new Value<>(imaginaryUnit().orElseThrow());
        List<Expression<E>> result = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            // the angle, as a multiple of π: 2 k / n, or (2 k + 1) / n
            Expression<E> angle = new BinaryOperation<>(MULTIPLICATION,
                new BinaryOperation<>(DIVISION, new Value<>(integer(BigInteger.valueOf(negative ? 2L * k + 1 : 2L * k))), new Value<>(integer(BigInteger.valueOf(n)))),
                pi().get());
            Expression<E> unity = new BinaryOperation<>(ADDITION, new UnaryOperation<>(COS, angle),
                new BinaryOperation<>(MULTIPLICATION, i, new UnaryOperation<>(SIN, angle)));
            result.add(simplified(new BinaryOperation<>(MULTIPLICATION, root, unity)));
        }
        Solver.sort(result);
        return Optional.of(result);
    }

    /**
     * The names of the variable of a {@link Root}: the first that is not in its polynomial, in which may be other roots,
     * like {@code Root[β⁵ - β - Root[α⁵ - α - 1, 1] - 1, 1]}.
     */
    private static final List<String> ROOTS = List.of("α", "β", "γ", "δ");

    /**
     * The zeros of a polynomial of which they can't be written with radicals, like those of {@code x⁵ - x - 1}, as
     * {@link Root}s: {@code Root[α⁵ - α - 1, 1]}. Of real numbers only its real zeros, which are counted exactly if it
     * has rational coefficients, with Sturm sequences, and otherwise from the approximations of all of its zeros. Empty
     * if its coefficients have no values, like those of {@code x⁵ - a}.
     */
    private Optional<List<Expression<E>>> rootObjects(Map<Monomial<E>, E> polynomial, String variable) {
        Expression<E> written = expression(polynomial);
        String name = ROOTS.stream()
            .filter(n -> !ExpressionFormatter.unicode(written).contains(n))
            .findFirst()
            .orElseThrow(() -> new UnsupportedOperationException("Can't solve " + ExpressionFormatter.unicode(written) + " = 0 for " + variable + " exactly"));
        Variable<E> alpha = new Variable<>(name, () -> {
            throw new IllegalStateException("No value for " + name);
        });
        Expression<E> p = simplified(substitute(written, variable, alpha));
        Optional<double[][]> coefficients = Roots.coefficients(p, name);
        if (coefficients.isEmpty()) {
            return Optional.empty();
        }
        double[] leading = coefficients.get()[coefficients.get().length - 1];
        if (leading[1] == 0 && leading[0] < 0) {
            // with a positive leading coefficient, which has the same roots
            p = simplified(new UnaryOperation<>(NEGATION, p));
        }
        int count;
        if (structure instanceof ScalarField<?, ?>) {
            Optional<Polynomial<RationalNumber>> rational = univariate(polynomial, variable);
            if (rational.isPresent()) {
                count = AlgebraicNumberField.realRoots(rational.get()).size();
            } else {
                count = Roots.realCount(p, name).orElse(0);
            }
        } else {
            count = Roots.roots(coefficients.get()).size();
        }
        List<Expression<E>> result = new ArrayList<>();
        for (int k = 1; k <= count; k++) {
            result.add(new Root<>(alpha, p, k));
        }
        return Optional.of(result);
    }

    private Expression<E> simplified(Expression<E> expression) {
        return simplify(expression, structure);
    }

    /**
     * The square root of a polynomial with rational coefficients, with the square factor of their content out of it:
     * {@code 2 √(a² + b² - c²)} of {@code 4 a² + 4 b² - 4 c²}.
     */
    private Expression<E> squareOut(Expression<E> radicand) {
        Expression<E> root = new UnaryOperation<>(SQRT, radicand);
        Set<String> names = new TreeSet<>();
        Solver.variables(radicand, structure, names);
        Optional<MultivariatePolynomial> polynomial = multivariate(radicand, new ArrayList<>(names), structure);
        if (polynomial.isEmpty() || polynomial.get().isZero()) {
            return root;
        }
        RationalNumber content = polynomial.get().content().abs();
        BigInteger numerator = squareRootOfSquarePart(content.getNumerator());
        BigInteger denominator = squareRootOfSquarePart(content.getDenominator());
        if (numerator.equals(BigInteger.ONE) && denominator.equals(BigInteger.ONE)) {
            return root;
        }
        Expression<E> factor = new BinaryOperation<>(DIVISION, new Value<>(integer(numerator)), new Value<>(integer(denominator)));
        Expression<E> rest = expand(new BinaryOperation<>(DIVISION, radicand, new IntPowerOperation<>(factor, new Value<>(integer(BigInteger.TWO)))), structure);
        return new BinaryOperation<>(MULTIPLICATION, factor, new UnaryOperation<>(SQRT, rest));
    }

    /**
     * The largest {@code k} of which {@code k²} divides {@code n}, by its prime factors up to {@code 1000}: our choice,
     * to keep it cheap.
     */
    private static BigInteger squareRootOfSquarePart(BigInteger n) {
        BigInteger result = BigInteger.ONE;
        BigInteger rest = n;
        for (long p = 2; p <= 1000 && rest.compareTo(BigInteger.ONE) > 0; p++) {
            BigInteger square = BigInteger.valueOf(p * p);
            while (rest.mod(square).signum() == 0) {
                rest = rest.divide(square);
                result = result.multiply(BigInteger.valueOf(p));
            }
        }
        return result;
    }

    /**
     * Whether the expression has no variables, only numbers and constants like {@code π}, and is negative, if it is of
     * real numbers. Its value is calculated, and only less than zero beyond its rounding errors is negative: that is
     * our choice.
     */
    private boolean negativeNumber(Expression<E> expression) {
        if (!(structure instanceof ScalarField<?, ?>) || contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return false;
        }
        try {
            return doubleValue(simplified(expression)) < -1e-12;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * The real zeros of {@code a x³ + b x² + c x + d}, with real coefficients, as {@code x = t - b / (3 a)}, where
     * {@code t³ + p t + q = 0}: if that has one real zero, by Cardano's formula with real cube roots,
     * {@code t = u + v}, with {@code u = ∛(-q / 2 + √D)}, {@code v = ∛(-q / 2 - √D)}, and {@code D = q² / 4 + p³ / 27},
     * and if it has three, which can't be written with real roots (the casus irreducibilis), by the trigonometric
     * formula of Viète: {@code tₖ = 2 √(-p / 3) cos(acos(3 q / (2 p) √(-3 / p)) / 3 - 2 π k / 3)}, for
     * {@code k = 0, 1, 2}. Of complex numbers, with one real zero, also the two others, {@code ω u + ω² v} and
     * {@code ω² u + ω v}, for {@code ω = (-1 + √3 i) / 2}: {@code -(u + v) / 2 ± √3 i (u - v) / 2}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cubic_equation#Cardano's_formula">Wikipedia: Cubic equation, Cardano's formula</a>
     * @see <a href="https://en.wikipedia.org/wiki/Cubic_equation#Trigonometric_solution_for_three_real_roots">Wikipedia: Cubic equation, trigonometric solution for three real roots</a>
     */
    private List<Expression<E>> realCubic(List<E> coefficients) {
        Expression<E> p;
        Expression<E> q;
        Expression<E> shift;
        Expression<E> discriminant;
        Optional<List<RationalNumber>> rationals = rationals(coefficients);
        if (rationals.isPresent()) {
            // with rational numbers, which stay exact, also if the elements are doubles
            RationalNumber a = rationals.get().get(3);
            RationalNumber b = rationals.get().get(2);
            RationalNumber c = rationals.get().get(1);
            RationalNumber d = rationals.get().get(0);
            RationalNumber three = RationalNumber.of(3);
            RationalNumber rp = three.times(a).times(c).minus(b.times(b)).dividedBy(three.times(a).times(a));
            RationalNumber rq = RationalNumber.of(2).times(b).times(b).times(b)
                .minus(RationalNumber.of(9).times(a).times(b).times(c))
                .plus(RationalNumber.of(27).times(a).times(a).times(d))
                .dividedBy(RationalNumber.of(27).times(a).times(a).times(a));
            p = number(rp);
            q = number(rq);
            shift = number(b.dividedBy(three.times(a)));
            discriminant = number(rq.times(rq).dividedBy(RationalNumber.of(4)).plus(rp.times(rp).times(rp).dividedBy(RationalNumber.of(27))));
        } else {
            Expression<E> a = new Value<>(coefficients.get(3));
            Expression<E> b = new Value<>(coefficients.get(2));
            Expression<E> c = new Value<>(coefficients.get(1));
            Expression<E> d = new Value<>(coefficients.get(0));
            p = simplified(quotient(
                difference(product(number(3), a, c), product(b, b)),
                product(number(3), a, a)));
            q = simplified(quotient(
                sumOf(difference(product(number(2), b, b, b), product(number(9), a, b, c)), product(number(27), a, a, d)),
                product(number(27), a, a, a)));
            shift = quotient(b, product(number(3), a));
            discriminant = simplified(sumOf(quotient(product(q, q), number(4)), quotient(product(p, p, p), number(27))));
        }
        List<Expression<E>> result = new ArrayList<>();
        if (doubleValue(discriminant) >= 0) {
            Expression<E> minusHalfQ = new UnaryOperation<>(NEGATION, quotient(q, number(2)));
            Expression<E> root = new UnaryOperation<>(SQRT, discriminant);
            Expression<E> u = realCubeRoot(sumOf(minusHalfQ, root));
            Expression<E> v = realCubeRoot(difference(minusHalfQ, root));
            Expression<E> t = sumOf(u, v);
            result.add(simplified(difference(t, shift)));
            if (imaginaryUnit().isPresent() && doubleValue(discriminant) > 0) {
                Expression<E> realPart = new UnaryOperation<>(NEGATION, quotient(t, number(2)));
                Expression<E> imaginaryPart = product(quotient(new UnaryOperation<>(SQRT, number(3)), number(2)),
                    new Value<>(imaginaryUnit().get()), difference(u, v));
                result.add(simplified(difference(difference(realPart, imaginaryPart), shift)));
                result.add(simplified(difference(sumOf(realPart, imaginaryPart), shift)));
            }
        } else {
            Expression<E> amplitude = product(number(2), new UnaryOperation<>(SQRT, new UnaryOperation<>(NEGATION, quotient(p, number(3)))));
            Expression<E> angle = quotient(new UnaryOperation<>(ACOS, product(quotient(product(number(3), q), product(number(2), p)),
                new UnaryOperation<>(SQRT, quotient(number(-3), p)))), number(3));
            for (int k = 0; k < 3; k++) {
                Expression<E> phase = difference(angle, quotient(product(number(2 * k), pi().orElseThrow()), number(3)));
                result.add(simplified(difference(product(amplitude, new UnaryOperation<>(COS, phase)), shift)));
            }
        }
        return result;
    }

    /**
     * The zeros of {@code a x³ + b x² + c x + d} of complex numbers, if they can't be calculated as numbers (see
     * {@link #cardano}), like those of {@code x³ - 3 x + 1} in {@code ℚ̄}, which has three real zeros that can't be
     * written with real roots (the casus irreducibilis): by Cardano's formula with the principal cube roots of complex
     * numbers as expressions. With {@code x = t - b / (3 a)} it is {@code t³ + p t + q}, of which the zeros are
     * {@code ωᵏ u + ω⁻ᵏ v}, for {@code k = 0, 1, 2}, with {@code u = ∛(-q / 2 + √D)}, {@code D = q² / 4 + p³ / 27}, and
     * {@code ω = (-1 + √3 i) / 2}. If {@code D} is a negative real number, and {@code p} and {@code q} are real, then
     * {@code v = ∛(-q / 2 - √D)}, the complex conjugate of {@code u} (so that {@code u v = -p / 3}), and else
     * {@code v = -p / (3 u)}. So the zeros of {@code x³ - 3 x + 1} are {@code ∛(-1 / 2 + √3 i / 2) + ∛(-1 / 2 - √3 i / 2)},
     * and twice more with {@code ω}. Empty if {@code D} has no exact square root, or the roots are {@code 0}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cubic_equation#Cardano's_formula">Wikipedia: Cubic equation, Cardano's formula</a>
     * @see <a href="https://en.wikipedia.org/wiki/Casus_irreducibilis">Wikipedia: Casus irreducibilis</a>
     */
    private Optional<List<Expression<E>>> complexCubic(List<E> coefficients) {
        E d = coefficients.get(0);
        E c = coefficients.get(1);
        E b = coefficients.get(2);
        E a = coefficients.get(3);
        E three = integer(BigInteger.valueOf(3));
        E p = DIVISION.apply(SUBTRACTION.apply(MULTIPLICATION.apply(three, MULTIPLICATION.apply(a, c)), MULTIPLICATION.apply(b, b)),
            MULTIPLICATION.apply(three, MULTIPLICATION.apply(a, a)));
        E q = DIVISION.apply(
            ADDITION.apply(SUBTRACTION.apply(
                    MULTIPLICATION.apply(integer(BigInteger.TWO), MULTIPLICATION.apply(b, MULTIPLICATION.apply(b, b))),
                    MULTIPLICATION.apply(integer(BigInteger.valueOf(9)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(b, c)))),
                MULTIPLICATION.apply(integer(BigInteger.valueOf(27)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(a, d)))),
            MULTIPLICATION.apply(integer(BigInteger.valueOf(27)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(a, a))));
        E halfQ = DIVISION.apply(q, integer(BigInteger.TWO));
        E discriminant = ADDITION.apply(MULTIPLICATION.apply(halfQ, halfQ),
            DIVISION.apply(MULTIPLICATION.apply(p, MULTIPLICATION.apply(p, p)), integer(BigInteger.valueOf(27))));
        E root;
        try {
            root = SQRT.apply(discriminant);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (!acceptable(root)) {
            return Optional.empty();
        }
        E w = SUBTRACTION.apply(root, halfQ);
        E conjugate = NEGATION.apply(ADDITION.apply(halfQ, root));
        if (isZero(w) || isZero(conjugate) || isZero(p)) {
            return Optional.empty();
        }
        Expression<E> third = new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(three));
        Expression<E> u = new BinaryOperation<>(POWER, new Value<>(w), third);
        Expression<E> v = real(p) && real(q) && isNegative(discriminant)
            ? new BinaryOperation<>(POWER, new Value<>(conjugate), third)
            : new UnaryOperation<>(NEGATION, new BinaryOperation<>(DIVISION, new Value<>(p), new BinaryOperation<>(MULTIPLICATION, new Value<>(three), u)));
        E omega = omega();
        Expression<E> shift = new Value<>(DIVISION.apply(b, MULTIPLICATION.apply(three, a)));
        List<Expression<E>> ts = List.of(
            new BinaryOperation<>(ADDITION, u, v),
            new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, new Value<>(omega), u), new BinaryOperation<>(MULTIPLICATION, new Value<>(MULTIPLICATION.apply(omega, omega)), v)),
            new BinaryOperation<>(ADDITION, new BinaryOperation<>(MULTIPLICATION, new Value<>(MULTIPLICATION.apply(omega, omega)), u), new BinaryOperation<>(MULTIPLICATION, new Value<>(omega), v)));
        List<Expression<E>> result = new ArrayList<>();
        for (Expression<E> t : ts) {
            result.add(simplified(new BinaryOperation<>(SUBTRACTION, t, shift)));
        }
        return Optional.of(result);
    }

    /**
     * Whether a number is real: not a complex number with an imaginary part.
     */
    private boolean real(E number) {
        return !(number instanceof AbstractComplexNumber<?, ?, ?, ?> complex) || complex.getImaginary().isZero();
    }

    /**
     * The real cube root: of a negative number the negation of that of its negation.
     */
    private Expression<E> realCubeRoot(Expression<E> value) {
        Expression<E> third = quotient(number(1), number(3));
        if (doubleValue(value) < 0) {
            return new UnaryOperation<>(NEGATION, new BinaryOperation<>(POWER, new UnaryOperation<>(NEGATION, value), third));
        }
        return new BinaryOperation<>(POWER, value, third);
    }

    private double doubleValue(Expression<E> expression) {
        E value = simplified(expression).eval();
        if (value instanceof Scalar<?> scalar) {
            return scalar.doubleValue();
        }
        if (value instanceof AbstractComplexNumber<?, ?, ?, ?> complex && complex.getImaginary().isZero()) {
            return complex.getReal().doubleValue();
        }
        throw new UnsupportedOperationException("Not a real number: " + ExpressionFormatter.unicode(expression));
    }

    private Expression<E> number(long value) {
        Expression<E> n = new Value<>(integer(BigInteger.valueOf(Math.abs(value))));
        return value < 0 ? new UnaryOperation<>(NEGATION, n) : n;
    }

    /**
     * A rational number as a quotient of integers, so that it stays exact, also if the elements are doubles.
     */
    private Expression<E> number(RationalNumber value) {
        Expression<E> numerator = new Value<>(integer(value.getNumerator().abs()));
        Expression<E> result = value.getDenominator().equals(BigInteger.ONE) ? numerator
            : new BinaryOperation<>(DIVISION, numerator, new Value<>(integer(value.getDenominator())));
        return value.signum() < 0 ? new UnaryOperation<>(NEGATION, result) : result;
    }

    /**
     * The numbers as rational numbers, if they all are one, exactly.
     */
    private Optional<List<RationalNumber>> rationals(List<E> values) {
        List<RationalNumber> result = new ArrayList<>();
        for (E value : values) {
            Optional<BigInteger[]> rational = rational(value);
            if (rational.isEmpty()) {
                return Optional.empty();
            }
            result.add(RationalNumber.of(rational.get()[0], rational.get()[1]));
        }
        return Optional.of(result);
    }

    @SafeVarargs
    private Expression<E> product(Expression<E> first, Expression<E>... rest) {
        Expression<E> result = first;
        for (Expression<E> factor : rest) {
            result = new BinaryOperation<>(MULTIPLICATION, result, factor);
        }
        return result;
    }

    private Expression<E> quotient(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(DIVISION, a, b);
    }

    private Expression<E> sumOf(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(ADDITION, a, b);
    }

    private Expression<E> difference(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(SUBTRACTION, a, b);
    }

    /**
     * Whether the operator multiplies: {@link BasicAlgebraicBinaryOperator#MULTIPLICATION}, or the
     * {@link BasicAlgebraicBinaryOperator#OPERATION operation} of a structure in which that is the multiplication, like
     * a ring, in which {@code *} is parsed as it.
     */
    static boolean isMultiplication(AlgebraicBinaryOperator operator, AlgebraicStructure<?> structure) {
        return operator == MULTIPLICATION
            || (operator == OPERATION && (structure instanceof MultiplicativeSemiGroup<?> || structure instanceof Rng<?>));
    }

    /**
     * Whether the expression has a {@link Variable} that matches.
     */
    static boolean contains(Expression<?> expression, Predicate<Variable<?>> predicate) {
        if (expression instanceof Variable<?> variable) {
            return predicate.test(variable);
        }
        if (expression instanceof BinaryOperation<?> binary) {
            return contains(binary.getLeft(), predicate) || contains(binary.getRight(), predicate);
        }
        if (expression instanceof UnaryOperation<?> unary) {
            return contains(unary.getOperand(), predicate);
        }
        if (expression instanceof FunctionApplication<?> application) {
            return contains(application.getArgument(), predicate);
        }
        if (expression instanceof ProductLog<?> productLog) {
            return contains(productLog.getBranch(), predicate) || contains(productLog.getArgument(), predicate);
        }
        if (expression instanceof RootSum<?> sum) {
            // not the root itself, which is bound by the sum
            Predicate<Variable<?>> free = v -> !v.getName().equals(sum.getRoot().getName()) && predicate.test(v);
            return contains(sum.getPolynomial(), free) || contains(sum.getSummand(), free);
        }
        if (expression instanceof Root<?> root) {
            Predicate<Variable<?>> free = v -> !v.getName().equals(root.getRoot().getName()) && predicate.test(v);
            return contains(root.getPolynomial(), free);
        }
        return false;
    }

    /**
     * A product of powers of factors that are not numbers, with their integer exponents, of which none is {@code 0}.
     */
    private record Monomial<E extends AlgebraicElement<E>>(Map<Expression<E>, Long> factors) {

        static <E extends AlgebraicElement<E>> Monomial<E> one() {
            return new Monomial<>(Map.of());
        }

        static <E extends AlgebraicElement<E>> Monomial<E> of(Expression<E> factor, long exponent) {
            return new Monomial<>(Map.of(factor, exponent));
        }

        Monomial<E> times(Monomial<E> other) {
            Map<Expression<E>, Long> result = new LinkedHashMap<>(factors);
            other.factors.forEach((factor, exponent) -> result.merge(factor, exponent, Long::sum));
            result.values().removeIf(exponent -> exponent == 0);
            return new Monomial<>(Collections.unmodifiableMap(result));
        }

        Monomial<E> power(long n) {
            Map<Expression<E>, Long> result = new LinkedHashMap<>();
            factors.forEach((factor, exponent) -> result.put(factor, exponent * n));
            return new Monomial<>(Collections.unmodifiableMap(result));
        }

        boolean isOne() {
            return factors.isEmpty();
        }

        long degree() {
            return factors.values().stream().mapToLong(Long::longValue).sum();
        }
    }

    /**
     * A sum of terms, each a monomial with its coefficient, which is never zero.
     */
    private Map<Monomial<E>, E> sum(Expression<E> expression) {
        if (expression instanceof Value<E> value) {
            return constant(value.getValue());
        }
        Optional<E> folded = fold(expression);
        if (folded.isPresent()) {
            return constant(folded.get());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            AlgebraicBinaryOperator operator = binary.getOperator();
            if (binary instanceof IntPowerOperation<E> || operator == POWER) {
                return power(binary);
            }
            if (operator == ADDITION) {
                return plus(sum(binary.getLeft()), sum(binary.getRight()));
            }
            if (operator == SUBTRACTION && negatable) {
                return plus(sum(binary.getLeft()), negate(sum(binary.getRight())));
            }
            if (isMultiplication(operator, structure)) {
                return times(sum(binary.getLeft()), sum(binary.getRight()));
            }
            if (operator == DIVISION && divisible) {
                Map<Monomial<E>, E> numerator = sum(binary.getLeft());
                return reciprocal(binary.getRight())
                    .map(reciprocal -> times(numerator, reciprocal))
                    .orElseGet(() -> divide(numerator, sum(binary.getRight())));
            }
            return atom(new BinaryOperation<>(operator, simplify(binary.getLeft()), simplify(binary.getRight())));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            AlgebraicUnaryOperator operator = unary.getOperator();
            if (operator == IDENTIFY) {
                return sum(unary.getOperand());
            }
            if (operator == NEGATION && negatable) {
                return negate(sum(unary.getOperand()));
            }
            if (operator == SQR) {
                return power(sum(unary.getOperand()), 2);
            }
            if (operator == RECIPROCAL && divisible) {
                return reciprocal(unary.getOperand()).orElseGet(() -> power(sum(unary.getOperand()), -1));
            }
            if (operator == SQRT && collect) {
                return root(sum(unary.getOperand()));
            }
            Expression<E> argument = simplify(unary.getOperand());
            if (operator == EXP && collect) {
                if (sum(argument).isEmpty()) {
                    // exp(0) = 1
                    return constant(one);
                }
                Optional<Long> n = integer(sum(argument));
                if (n.isPresent() && structure.getConstant("e").isPresent()) {
                    // exp(1) = e, exp(n) = eⁿ
                    return power(atom(new Variable<>("e", () -> structure.getConstant("e").orElseThrow())), n.get());
                }
                Optional<Map<Monomial<E>, E>> logarithms = exponentOfLogarithms(sum(argument));
                if (logarithms.isPresent()) {
                    return logarithms.get();
                }
                Optional<Map<Monomial<E>, E>> periodic = imaginaryPeriod(sum(argument));
                if (periodic.isPresent()) {
                    return periodic.get();
                }
            }
            if ((operator == SINH || operator == COSH) && collect && sum(argument).isEmpty()) {
                // sinh(0) = 0, cosh(0) = 1
                return operator == SINH ? new LinkedHashMap<>() : constant(one);
            }
            if (collect && INVERSE.contains(operator)) {
                Optional<Map<Monomial<E>, E>> inverse = inverse(operator, sum(argument));
                if (inverse.isPresent()) {
                    return inverse.get();
                }
            }
            if (collect && SYMMETRIC.contains(operator)) {
                Optional<Map<Monomial<E>, E>> trigonometric = trigonometric(operator, sum(argument));
                if (trigonometric.isPresent()) {
                    return trigonometric.get();
                }
            }
            if (operator == LN && isE(argument)) {
                // ln(e) = 1
                return constant(one);
            }
            if (operator == LN && collect && imaginaryUnit().isPresent() && pi().isPresent() && negativeReal(argument)) {
                // of complex numbers, the principal value: ln(-c) = ln(c) + π i, for c > 0
                return plus(sum(new UnaryOperation<>(LN, expression(negate(sum(argument))))),
                    times(sum(pi().get()), constant(imaginaryUnit().get())));
            }
            if (operator == LN && collect) {
                Optional<Map<Monomial<E>, E>> logarithm = logarithm(sum(argument));
                if (logarithm.isPresent()) {
                    return logarithm.get();
                }
            }
            if (operator == LN && argument instanceof BinaryOperation<E> power && power.getOperator() == POWER && isE(power.getLeft())) {
                // ln(eⁿ) = n
                return sum(power.getRight());
            }
            if (operator == LN && argument instanceof UnaryOperation<E> inner && inner.getOperator() == EXP) {
                // ln(e^x) = x, for every x for which e^x is in the structure
                return sum(inner.getOperand());
            }
            return atom(new UnaryOperation<>(operator, argument));
        }
        if (expression instanceof FunctionApplication<E> application) {
            if (application.getFunction() == BasicFunction.ABS && collect && negatable) {
                // |-u| = |u|
                Map<Monomial<E>, E> argument = sum(application.getArgument());
                if (leadingNegative(argument)) {
                    argument = negate(argument);
                }
                Optional<Integer> sign = realSign(expression(argument));
                if (sign.isPresent()) {
                    // |u| = u, if u > 0, like |e| = e, and |u| = -u, if u < 0
                    return sign.get() > 0 ? argument : negate(argument);
                }
                return atom(new FunctionApplication<>(BasicFunction.ABS, expression(argument)));
            }
            Expression<E> argument = simplify(application.getArgument());
            if (application.getFunction() instanceof SpecialFunction special) {
                Optional<Expression<E>> value = lambertW(special, argument);
                if (value.isPresent()) {
                    return sum(value.get());
                }
            }
            return atom(new FunctionApplication<>(application.getFunction(), argument));
        }
        if (expression instanceof ProductLog<E> productLog) {
            Expression<E> branch = simplify(productLog.getBranch());
            Expression<E> argument = simplify(productLog.getArgument());
            // the real branches, of which the value may be an integer, like W₀(e) = 1
            Optional<ComplexNumber> k = contains(branch, v -> true) ? Optional.empty() : approximation(branch);
            if (k.isPresent() && (k.get().getReal().doubleValue() == 0 || k.get().getReal().doubleValue() == -1) && k.get().getImaginary().doubleValue() == 0) {
                Optional<Expression<E>> value = lambertW(k.get().getReal().doubleValue() == 0 ? SpecialFunction.LAMBERTW : SpecialFunction.LAMBERTWM1, argument);
                if (value.isPresent()) {
                    return sum(value.get());
                }
            }
            return atom(new ProductLog<>(branch, argument));
        }
        if (expression instanceof RootSum<E> rootSum) {
            return atom(Integrator.logarithmicSum(rootSum, structure)
                .orElseGet(() -> new RootSum<>(rootSum.getRoot(), simplify(rootSum.getPolynomial()), simplify(rootSum.getSummand()))));
        }
        return atom(expression);
    }

    private Expression<E> simplify(Expression<E> expression) {
        return written(sum(expression));
    }

    /**
     * The value of a branch of the Lambert W function if it is an integer or a fraction {@code c} with a denominator of
     * at most {@value #MAX_LAMBERT_DENOMINATOR}: if its argument is {@code c eᶜ}, like {@code W(e) = 1},
     * {@code W(-1/e) = -1}, {@code W(2 e²) = 2}, or {@code W₋₁(-exp(-1/2) / 2) = -1/2}. Which number is found from
     * the approximation, and whether it is checked exactly. The largest denominator is our choice.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function#Special_values">Wikipedia: Lambert W function, Special values</a>
     */
    private Optional<Expression<E>> lambertW(SpecialFunction function, Expression<E> argument) {
        Optional<ComplexNumber> approximation = approximation(argument);
        if (approximation.isEmpty() || Math.abs(approximation.get().getImaginary().doubleValue()) > 1e-12) {
            return Optional.empty();
        }
        double w;
        try {
            w = function.applyAsDouble(approximation.get().getReal().doubleValue());
        } catch (RuntimeException e) {
            return Optional.empty();
        }
        if (Math.abs(w) > 100) {
            return Optional.empty();
        }
        for (long d = 1; d <= MAX_LAMBERT_DENOMINATOR; d++) {
            long n = Math.round(w * d);
            if (Math.abs(w - (double) n / d) > 1e-9) {
                continue;
            }
            if (d > 1 && !divisible) {
                return Optional.empty();
            }
            Expression<E> numerator = new Value<>(integer(BigInteger.valueOf(n)));
            Expression<E> value = d == 1 ? numerator : new BinaryOperation<>(DIVISION, numerator, new Value<>(integer(BigInteger.valueOf(d))));
            Expression<E> difference = simplified(new BinaryOperation<>(SUBTRACTION, argument,
                new BinaryOperation<>(MULTIPLICATION, value, new UnaryOperation<>(EXP, value))));
            return isZero(difference) ? Optional.of(simplified(value)) : Optional.empty();
        }
        // a rational multiple of a logarithm in the argument: W(2 ln(2)) = ln(2), as ln(2) exp(ln(2)) = 2 ln(2)
        for (Expression<E> found : logarithms(argument)) {
            // of the smallest base: W(ln(4)) = ln(2), not ln(4) / 2
            Optional<BigInteger[]> power = rationalLogarithm(found);
            Expression<E> logarithm = power.isPresent() && !power.get()[2].abs().equals(BigInteger.ONE)
                ? new UnaryOperation<>(LN, power.get()[1].equals(BigInteger.ONE) ? new Value<>(integer(power.get()[0]))
                    : new BinaryOperation<>(DIVISION, new Value<>(integer(power.get()[0])), new Value<>(integer(power.get()[1]))))
                : found;
            Optional<ComplexNumber> unit = approximation(logarithm);
            if (unit.isEmpty() || unit.get().getImaginary().doubleValue() != 0 || Math.abs(unit.get().getReal().doubleValue()) < 1e-9) {
                continue;
            }
            double m = w / unit.get().getReal().doubleValue();
            for (long d = 1; d <= MAX_LAMBERT_DENOMINATOR; d++) {
                long n = Math.round(m * d);
                if (n == 0 || Math.abs(m - (double) n / d) > 1e-9) {
                    continue;
                }
                if (d > 1 && !divisible) {
                    break;
                }
                Expression<E> factor = new Value<>(integer(BigInteger.valueOf(n)));
                Expression<E> multiple = new BinaryOperation<>(MULTIPLICATION, d == 1 ? factor : new BinaryOperation<>(DIVISION, factor, new Value<>(integer(BigInteger.valueOf(d)))), logarithm);
                Expression<E> difference = simplified(new BinaryOperation<>(SUBTRACTION, argument,
                    new BinaryOperation<>(MULTIPLICATION, multiple, new UnaryOperation<>(EXP, multiple))));
                if (isZero(difference)) {
                    return Optional.of(simplified(multiple));
                }
                break;
            }
        }
        return Optional.empty();
    }

    /**
     * The logarithms of numbers in the expression, like {@code ln(2)} in {@code 2 ln(2)}.
     */
    private Set<Expression<E>> logarithms(Expression<E> expression) {
        Set<Expression<E>> result = new LinkedHashSet<>();
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN && !contains(unary, v -> true)) {
                result.add(unary);
            } else {
                result.addAll(logarithms(unary.getOperand()));
            }
        } else if (expression instanceof BinaryOperation<E> binary) {
            result.addAll(logarithms(binary.getLeft()));
            result.addAll(logarithms(binary.getRight()));
        } else if (expression instanceof FunctionApplication<E> application) {
            result.addAll(logarithms(application.getArgument()));
        }
        return result;
    }

    /**
     * Of complex numbers, {@code exp(u + b π i)}, for a rational {@code b}, with {@code b} in {@code (-1, 1]}, as the
     * exponential has the period {@code 2 π i}, and, if {@code b} is a multiple of {@code 1 / 2}, as {@code exp(u)}
     * times {@code 1}, {@code i}, {@code -1} or {@code -i}: {@code exp(8 + 2 π i) = e⁸}, and {@code exp(π i) = -1}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Euler%27s_formula">Wikipedia: Euler's formula</a>
     */
    private Optional<Map<Monomial<E>, E>> imaginaryPeriod(Map<Monomial<E>, E> argument) {
        Optional<E> i = imaginaryUnit();
        Optional<Expression<E>> pi = pi();
        if (i.isEmpty() || pi.isEmpty()) {
            return Optional.empty();
        }
        Monomial<E> piMonomial = Monomial.of(pi.get(), 1);
        E coefficient = argument.get(piMonomial);
        if (coefficient == null) {
            return Optional.empty();
        }
        Optional<RationalNumber[]> parts = complexParts(coefficient);
        if (parts.isEmpty() || !parts.get()[0].isZero()) {
            return Optional.empty();
        }
        RationalNumber b = parts.get()[1];
        // b - 2 k in (-1, 1]
        RationalNumber two = RationalNumber.of(2);
        // the smallest integer k with b - 2 k ≤ 1
        RationalNumber k = RationalNumber.ONE.minus(b).dividedBy(two).floor().negation();
        RationalNumber reduced = b.minus(two.times(k));
        if (reduced.isZero() || reduced.equals(RationalNumber.ONE) || reduced.equals(RationalNumber.of(1, 2)) || reduced.equals(RationalNumber.of(-1, 2))) {
            Map<Monomial<E>, E> rest = new LinkedHashMap<>(argument);
            rest.remove(piMonomial);
            E factor = reduced.isZero() ? one
                : reduced.equals(RationalNumber.ONE) ? NEGATION.apply(one)
                : reduced.signum() > 0 ? i.get() : NEGATION.apply(i.get());
            return Optional.of(times(constant(factor), sum(new UnaryOperation<>(EXP, expression(rest)))));
        }
        if (reduced.equals(b)) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> rest = new LinkedHashMap<>(argument);
        rest.put(piMonomial, MULTIPLICATION.apply(element(reduced), i.get()));
        return Optional.of(atom(new UnaryOperation<>(EXP, expression(rest))));
    }

    /**
     * The sum with its terms that are complex numbers with rational parts divided by integers in lowest terms:
     * {@code (2 - 4i) / 10} is {@code (1 - 2i) / 5}, and {@code (3 + i / 2) / 6} is {@code (6 + i) / 12}. The
     * numerator has integer parts, of which, with the denominator, the greatest common divisor is 1.
     */
    private Map<Monomial<E>, E> complexFractionsReduced(Map<Monomial<E>, E> sum) {
        Optional<E> i = imaginaryUnit();
        if (i.isEmpty() || !divisible) {
            return sum;
        }
        Map<Monomial<E>, E> result = null;
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Optional<RationalNumber[]> parts = complexParts(term.getValue());
            if (parts.isEmpty() || parts.get()[1].isZero()) {
                continue;
            }
            BigInteger divisor = BigInteger.ONE;
            Map<Expression<E>, Long> symbolic = new LinkedHashMap<>();
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                Optional<BigInteger[]> r = factor.getKey() instanceof Value<E> value && factor.getValue() < 0 && -factor.getValue() <= MAX_EXPONENT
                    ? rational(value.getValue()).filter(v -> v[1].equals(BigInteger.ONE) && v[0].signum() > 0)
                    : Optional.empty();
                if (r.isPresent()) {
                    divisor = divisor.multiply(r.get()[0].pow((int) -factor.getValue()));
                } else {
                    symbolic.put(factor.getKey(), factor.getValue());
                }
            }
            if (divisor.equals(BigInteger.ONE)) {
                // not divided by an integer: written as a fraction, see term
                continue;
            }
            RationalNumber re = parts.get()[0].dividedBy(RationalNumber.of(divisor));
            RationalNumber im = parts.get()[1].dividedBy(RationalNumber.of(divisor));
            BigInteger lcm = lcm(re.getDenominator(), im.getDenominator());
            BigInteger a = re.getNumerator().multiply(lcm.divide(re.getDenominator()));
            BigInteger b = im.getNumerator().multiply(lcm.divide(im.getDenominator()));
            if (lcm.equals(divisor) && RationalNumber.of(a).equals(parts.get()[0]) && RationalNumber.of(b).equals(parts.get()[1])) {
                // in lowest terms already
                continue;
            }
            E coefficient = ADDITION.apply(integer(a), MULTIPLICATION.apply(integer(b), i.get()));
            if (!acceptable(coefficient)) {
                continue;
            }
            if (result == null) {
                result = new LinkedHashMap<>(sum);
            }
            result.remove(term.getKey());
            Monomial<E> monomial = lcm.equals(BigInteger.ONE)
                ? new Monomial<>(Collections.unmodifiableMap(symbolic))
                : new Monomial<>(Collections.unmodifiableMap(symbolic)).times(Monomial.of(new Value<>(integer(lcm)), -1));
            result.merge(monomial, coefficient, ADDITION::apply);
        }
        return result == null ? sum : result;
    }

    private static BigInteger lcm(BigInteger a, BigInteger b) {
        return a.divide(a.gcd(b)).multiply(b);
    }

    /**
     * The sum with its roots of sums together, and, unless {@link #trigExpand expanded}, its squares of sines and cosines
     * reduced, and its multiple angles, see {@link #reducedSquares}, {@link #trigonometricFactors} and
     * {@link #doubleAngles}.
     */
    private Map<Monomial<E>, E> contracted(Map<Monomial<E>, E> terms) {
        // multiple angles only now, so that they don't hide squares from pythagoras
        return contract ? doubleAngles(trigonometricFactors(reducedSquares(rootSums(terms)), true)) : rootSums(terms);
    }

    /**
     * The sum, written as an expression: as {@link #together(Map) one fraction} if more than one of its terms is a
     * fraction, and else as a sum of terms.
     */
    private Expression<E> written(Map<Monomial<E>, E> terms) {
        Map<Monomial<E>, E> sum = complexFractionsReduced(contracted(terms));
        if (divisible) {
            long fractions = sum.keySet().stream()
                .filter(monomial -> monomial.factors().values().stream().anyMatch(exponent -> exponent < 0))
                .count();
            if (fractions > 1) {
                return negatable ? factorized(sum) : together(sum);
            }
        }
        return expression(sum);
    }

    /**
     * Terms that are numbers times sums over the roots of the same polynomial, as one such sum:
     * {@code c₁ Σ s₁(α) + c₂ Σ s₂(α) = Σ (c₁ s₁(α) + c₂ s₂(α))}. As a {@link LogarithmicSum} if it is one. Not if some of
     * them are, but the sum is not, as that could not be evaluated any more.
     */
    private Map<Monomial<E>, E> rootSums(Map<Monomial<E>, E> sum) {
        Map<Expression<E>, List<Map.Entry<Monomial<E>, E>>> byPolynomial = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Expression<E>, Long> factors = term.getKey().factors();
            if (factors.size() == 1 && factors.values().iterator().next() == 1
                && factors.keySet().iterator().next() instanceof RootSum<E> rootSum) {
                Expression<E> polynomial = Integrator.replace(rootSum.getPolynomial(), rootSum.getRoot(), bound);
                byPolynomial.computeIfAbsent(polynomial, k -> new ArrayList<>()).add(term);
            }
        }
        Map<Monomial<E>, E> result = sum;
        for (List<Map.Entry<Monomial<E>, E>> group : byPolynomial.values()) {
            if (group.size() < 2) {
                continue;
            }
            RootSum<E> first = (RootSum<E>) group.get(0).getKey().factors().keySet().iterator().next();
            Expression<E> summand = null;
            boolean logarithmic = false;
            for (Map.Entry<Monomial<E>, E> term : group) {
                RootSum<E> rootSum = (RootSum<E>) term.getKey().factors().keySet().iterator().next();
                logarithmic |= rootSum instanceof LogarithmicSum<E>;
                Expression<E> s = new BinaryOperation<>(MULTIPLICATION, new Value<>(term.getValue()),
                    Integrator.replace(rootSum.getSummand(), rootSum.getRoot(), first.getRoot()));
                summand = summand == null ? s : new BinaryOperation<>(ADDITION, summand, s);
            }
            RootSum<E> merged = new RootSum<>(first.getRoot(), first.getPolynomial(), summand);
            Optional<Expression<E>> logarithmicSum = Integrator.logarithmicSum(merged, structure);
            if (logarithmicSum.isEmpty() && logarithmic) {
                continue;
            }
            result = new LinkedHashMap<>(result);
            for (Map.Entry<Monomial<E>, E> term : group) {
                result.remove(term.getKey());
            }
            result = plus(result, atom(logarithmicSum.orElseGet(() -> new RootSum<>(first.getRoot(), first.getPolynomial(), simplify(merged.getSummand())))));
        }
        return result;
    }

    private Map<Monomial<E>, E> constant(E value) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        if (!isZero(value)) {
            result.put(Monomial.one(), value);
        }
        return result;
    }

    /**
     * A factor that is not a number, unless it can be calculated.
     */
    private Map<Monomial<E>, E> atom(Expression<E> expression) {
        Optional<E> folded = fold(expression);
        if (folded.isPresent()) {
            return constant(folded.get());
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        result.put(Monomial.of(expression, 1), one);
        return result;
    }

    private Map<Monomial<E>, E> plus(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>(a);
        b.forEach((monomial, coefficient) -> add(result, monomial, coefficient));
        result.values().removeIf(this::isZero);
        return logarithmsCombined(pythagoras(result));
    }

    /**
     * The largest absolute value of the coefficients, and the number of bits of the numbers, of logarithms that are
     * {@link #logarithmsCombined combined}. Our choice, so that the numbers stay small.
     */
    private static final long MAX_LOGARITHM_COEFFICIENT = 64;
    private static final int MAX_LOGARITHM_BITS = 256;

    /**
     * The sum, with its terms that are the same but for a logarithm of a positive rational number, with an integer
     * coefficient, as one logarithm, with the greatest common divisor of the coefficients, and with a number larger than
     * {@code 1}: {@code ln(2) + ln(3)} is {@code ln(6)}, {@code 2 ln(2) - ln(3)} is {@code ln(4 / 3)},
     * {@code -2 ln(2) - 2 ln(5)} is {@code -2 ln(10)}, and {@code x ln(2) + x ln(3)} is {@code x ln(6)}. One such term stays as it is, so
     * {@code 3 ln(2)} is not {@code ln(8)}, like {@code Simplify} of Mathematica does. A fraction is written as a
     * quotient of integers, {@code ln(4 / 3)}, not as a number, which of real numbers may be not exact, or a decimal
     * one.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm,
     * Product, quotient, power, and root</a>
     */
    /**
     * The number, if it is a positive rational one: a value, or a quotient of them, like {@code 1 / 2}, as numerator
     * and denominator.
     */
    private Optional<BigInteger[]> positiveRational(Expression<E> number) {
        Optional<BigInteger[]> result = Optional.empty();
        if (number instanceof Value<E> value) {
            result = rational(value.getValue());
        } else if (number instanceof BinaryOperation<E> quotient && quotient.getOperator() == DIVISION
            && quotient.getLeft() instanceof Value<E> a && quotient.getRight() instanceof Value<E> b) {
            Optional<BigInteger[]> p = rational(a.getValue());
            Optional<BigInteger[]> q = rational(b.getValue());
            if (p.isPresent() && q.isPresent() && q.get()[0].signum() != 0) {
                BigInteger n = p.get()[0].multiply(q.get()[1]);
                BigInteger d = p.get()[1].multiply(q.get()[0]);
                if (d.signum() < 0) {
                    n = n.negate();
                    d = d.negate();
                }
                BigInteger gcd = n.gcd(d);
                result = Optional.of(new BigInteger[] {n.divide(gcd), d.divide(gcd)});
            }
        }
        return result.filter(r -> r[0].signum() > 0 && r[1].signum() > 0);
    }

    private Map<Monomial<E>, E> logarithmsCombined(Map<Monomial<E>, E> sum) {
        if (!collect || sum.size() < 2) {
            return sum;
        }
        // the terms with such a logarithm, by the rest of their factors
        Map<Monomial<E>, Map<Monomial<E>, BigInteger[]>> groups = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Optional<Long> coefficient = integer(constant(term.getValue()));
            if (coefficient.isEmpty() || Math.abs(coefficient.get()) > MAX_LOGARITHM_COEFFICIENT) {
                continue;
            }
            Expression<E> logarithm = null;
            BigInteger[] number = null;
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getValue() == 1 && factor.getKey() instanceof UnaryOperation<E> ln && ln.getOperator() == LN) {
                    Optional<BigInteger[]> rational = positiveRational(ln.getOperand());
                    if (rational.isPresent() && rational.get()[0].signum() > 0 && rational.get()[1].signum() > 0) {
                        if (logarithm != null) {
                            // like ln(2) ln(3)
                            logarithm = null;
                            break;
                        }
                        logarithm = ln;
                        number = rational.get();
                    }
                }
            }
            if (logarithm == null) {
                continue;
            }
            Map<Expression<E>, Long> rest = new LinkedHashMap<>(term.getKey().factors());
            rest.remove(logarithm);
            groups.computeIfAbsent(new Monomial<>(Collections.unmodifiableMap(rest)), k -> new LinkedHashMap<>())
                .put(term.getKey(), new BigInteger[] {number[0], number[1], BigInteger.valueOf(coefficient.get())});
        }
        Map<Monomial<E>, E> result = null;
        for (Map.Entry<Monomial<E>, Map<Monomial<E>, BigInteger[]>> group : groups.entrySet()) {
            if (group.getValue().size() < 2) {
                continue;
            }
            // the greatest common divisor of the coefficients, g, is taken out
            BigInteger g = BigInteger.ZERO;
            for (BigInteger[] term : group.getValue().values()) {
                g = g.gcd(term[2]);
            }
            // the product of the numbers to the powers of their coefficients divided by g, as a fraction, and of those
            // with a positive, and with a negative one apart
            BigInteger[] positive = {BigInteger.ONE, BigInteger.ONE};
            BigInteger[] negative = {BigInteger.ONE, BigInteger.ONE};
            for (BigInteger[] term : group.getValue().values()) {
                int c = term[2].divide(g).intValue();
                BigInteger[] target = c > 0 ? positive : negative;
                target[0] = target[0].multiply(term[0].pow(Math.abs(c)));
                target[1] = target[1].multiply(term[1].pow(Math.abs(c)));
            }
            BigInteger a = positive[0].multiply(negative[1]);
            BigInteger b = negative[0].multiply(positive[1]);
            if (a.compareTo(b) < 0) {
                // so that the number is larger than 1: -2 ln(10), not 2 ln(1 / 100)
                g = g.negate();
                BigInteger swap = a;
                a = b;
                b = swap;
            }
            BigInteger gcd = a.gcd(b);
            BigInteger numerator = a.divide(gcd);
            BigInteger denominator = b.divide(gcd);
            if (numerator.bitLength() > MAX_LOGARITHM_BITS || denominator.bitLength() > MAX_LOGARITHM_BITS) {
                continue;
            }
            E coefficient = integer(g);
            List<Map.Entry<Expression<E>, E>> logarithms = new ArrayList<>();
            if (!numerator.equals(denominator)) {
                Expression<E> number = new Value<>(integer(numerator));
                logarithms.add(Map.entry(denominator.equals(BigInteger.ONE) ? number : new BinaryOperation<>(DIVISION, number, new Value<>(integer(denominator))), coefficient));
            }
            if (result == null) {
                result = new LinkedHashMap<>(sum);
            }
            group.getValue().keySet().forEach(result::remove);
            for (Map.Entry<Expression<E>, E> logarithm : logarithms) {
                Map<Expression<E>, Long> factors = new LinkedHashMap<>(group.getKey().factors());
                // the rest may have it too, like ln(2) in ln(4) / ln(2) - ln(8) / ln(2), which is -ln(2) / ln(2)
                if (factors.merge(new UnaryOperation<>(LN, logarithm.getKey()), 1L, Long::sum) == 0) {
                    factors.remove(new UnaryOperation<>(LN, logarithm.getKey()));
                }
                add(result, new Monomial<>(Collections.unmodifiableMap(factors)), logarithm.getValue());
            }
        }
        if (result == null) {
            return sum;
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * {@code sin²u + cos²u = 1}, and {@code cosh²u - sinh²u = 1}: two terms that are the same but for those squares, and
     * have the same coefficient (or, for the hyperbolic functions, the opposite one), are replaced by what they have in
     * common. So {@code x sin²x + x cos²x} is {@code x}, and {@code sin⁴x + sin²x cos²x} is {@code sin²x}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pythagorean_trigonometric_identity">Wikipedia: Pythagorean trigonometric identity</a>
     * @see <a href="https://en.wikipedia.org/wiki/Hyperbolic_functions#Useful_relations">Wikipedia: Hyperbolic functions, Useful relations</a>
     */
    private Map<Monomial<E>, E> pythagoras(Map<Monomial<E>, E> sum) {
        if (sum.size() < 2) {
            return sum;
        }
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getValue() < 2 || !(factor.getKey() instanceof UnaryOperation<E> unary)) {
                    continue;
                }
                boolean hyperbolic = unary.getOperator() == COSH;
                if (unary.getOperator() != SIN && !(hyperbolic && negatable)) {
                    continue;
                }
                Monomial<E> common = term.getKey().times(Monomial.of(factor.getKey(), -2));
                Monomial<E> other = common.times(Monomial.of(new UnaryOperation<>(hyperbolic ? SINH : COS, unary.getOperand()), 2));
                E expected = hyperbolic ? NEGATION.apply(term.getValue()) : term.getValue();
                E coefficient = sum.get(other);
                if (coefficient != null && coefficient.equals(expected)) {
                    Map<Monomial<E>, E> result = new LinkedHashMap<>(sum);
                    result.remove(term.getKey());
                    result.remove(other);
                    result.merge(common, term.getValue(), ADDITION::apply);
                    result.values().removeIf(this::isZero);
                    // there may be more
                    return pythagoras(result);
                }
            }
        }
        return sum;
    }

    /**
     * A term with a coefficient and number factors that are fractions of integers, exactly: those numbers as a fraction
     * in lowest terms (with a positive denominator), and the other factors.
     */
    private record Exact<E extends AlgebraicElement<E>>(Monomial<E> symbolic, BigInteger numerator, BigInteger denominator) {
    }

    /**
     * The term as an {@link Exact}, if its coefficient, and every number that is a factor of it, is a fraction of
     * integers, exactly.
     */
    private Optional<Exact<E>> exact(Monomial<E> monomial, E coefficient) {
        if (!divisible) {
            return Optional.empty();
        }
        Optional<BigInteger[]> c = rational(coefficient);
        if (c.isEmpty()) {
            return Optional.empty();
        }
        BigInteger numerator = c.get()[0];
        BigInteger denominator = c.get()[1];
        Map<Expression<E>, Long> symbolic = new LinkedHashMap<>();
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            Optional<BigInteger[]> r = factor.getKey() instanceof Value<E> value && Math.abs(factor.getValue()) <= MAX_EXPONENT
                ? rational(value.getValue()).filter(v -> v[0].signum() != 0)
                : Optional.empty();
            if (r.isEmpty()) {
                symbolic.put(factor.getKey(), factor.getValue());
                continue;
            }
            int k = (int) Math.abs(factor.getValue());
            BigInteger n = r.get()[0].pow(k);
            BigInteger d = r.get()[1].pow(k);
            numerator = numerator.multiply(factor.getValue() > 0 ? n : d);
            denominator = denominator.multiply(factor.getValue() > 0 ? d : n);
        }
        if (denominator.signum() < 0) {
            numerator = numerator.negate();
            denominator = denominator.negate();
        }
        BigInteger gcd = numerator.gcd(denominator);
        return Optional.of(new Exact<>(new Monomial<>(Collections.unmodifiableMap(symbolic)), numerator.divide(gcd), denominator.divide(gcd)));
    }

    /**
     * The term {@code n / d} times the factors: with {@code n / d} as its coefficient if that number is exact, and else
     * with {@code n} as its coefficient and {@code d} as a factor to the power {@code -1}, like {@code 11 π / 5} of
     * real numbers, of which {@code 2.2} is not exact. So that numbers stay exact, also if the elements can't always
     * be.
     */
    private Map<Monomial<E>, E> exactTerm(Monomial<E> symbolic, BigInteger numerator, BigInteger denominator) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        if (numerator.signum() == 0) {
            return result;
        }
        if (denominator.signum() < 0) {
            numerator = numerator.negate();
            denominator = denominator.negate();
        }
        BigInteger gcd = numerator.gcd(denominator);
        numerator = numerator.divide(gcd);
        denominator = denominator.divide(gcd);
        E n = integer(numerator);
        if (denominator.equals(BigInteger.ONE)) {
            result.put(symbolic, n);
            return result;
        }
        E reciprocal = BasicAlgebraicIntOperator.POWER.apply(integer(denominator), -1);
        E coefficient = MULTIPLICATION.apply(n, reciprocal);
        if (acceptable(reciprocal) && acceptable(coefficient)) {
            result.put(symbolic, coefficient);
        } else {
            result.put(symbolic.times(Monomial.of(new Value<>(integer(denominator)), -1)), n);
        }
        return result;
    }

    private static boolean numeric(Monomial<?> monomial) {
        return monomial.factors().keySet().stream().anyMatch(f -> f instanceof Value<?>);
    }

    /**
     * Adds a term to a sum. If the sum of the coefficients is not exact, but they are fractions of integers, it is
     * calculated with those, see {@link #exactTerm}. Terms that differ only in factors that are numbers are added up
     * like that too: {@code x / 5 + 11 x / 5 = 12 x / 5}.
     */
    private void add(Map<Monomial<E>, E> result, Monomial<E> monomial, E coefficient) {
        E existing = result.get(monomial);
        if (existing != null) {
            E sum = ADDITION.apply(existing, coefficient);
            if (acceptable(sum) || !acceptable(existing) || !acceptable(coefficient)) {
                result.put(monomial, sum);
                return;
            }
        } else if (!numeric(monomial) && result.keySet().stream().noneMatch(Simplifier::numeric)) {
            result.put(monomial, coefficient);
            return;
        }
        Optional<Exact<E>> exact = exact(monomial, coefficient);
        if (exact.isPresent()) {
            for (Map.Entry<Monomial<E>, E> term : result.entrySet()) {
                Optional<Exact<E>> other = exact(term.getKey(), term.getValue());
                if (other.isPresent() && other.get().symbolic().equals(exact.get().symbolic())) {
                    result.remove(term.getKey());
                    merged(result, exactTerm(exact.get().symbolic(),
                        exact.get()
                            .numerator()
                            .multiply(other.get().denominator())
                            .add(other.get().numerator().multiply(exact.get().denominator())),
                        exact.get().denominator().multiply(other.get().denominator())));
                    return;
                }
            }
            if (existing == null) {
                merged(result, exactTerm(exact.get().symbolic(), exact.get().numerator(), exact.get().denominator()));
                return;
            }
        }
        result.merge(monomial, coefficient, ADDITION::apply);
    }

    /**
     * The terms added to the sum: not put in it, as it may have a term with the same monomial already, with a coefficient
     * that is not a fraction, like {@code -60 - 80 i}, to which {@code 100} of {@code 1 · 10²} must be added.
     */
    private void merged(Map<Monomial<E>, E> result, Map<Monomial<E>, E> terms) {
        terms.forEach((m, c) -> result.merge(m, c, ADDITION::apply));
    }

    /**
     * Adds the product of two terms to a sum, see {@link #add}. If the product of their coefficients is not exact, but
     * they are fractions of integers, it is calculated with those.
     */
    private void multiply(Map<Monomial<E>, E> result, Map.Entry<Monomial<E>, E> left, Map.Entry<Monomial<E>, E> right) {
        E product = MULTIPLICATION.apply(left.getValue(), right.getValue());
        if (!acceptable(product) && acceptable(left.getValue()) && acceptable(right.getValue())) {
            Optional<Exact<E>> a = exact(left.getKey(), left.getValue());
            Optional<Exact<E>> b = exact(right.getKey(), right.getValue());
            if (a.isPresent() && b.isPresent()) {
                exactTerm(a.get().symbolic().times(b.get().symbolic()),
                    a.get().numerator().multiply(b.get().numerator()),
                    a.get().denominator().multiply(b.get().denominator()))
                    .forEach((m, c) -> add(result, m, c));
                return;
            }
        }
        add(result, left.getKey().times(right.getKey()), product);
    }

    private Map<Monomial<E>, E> negate(Map<Monomial<E>, E> a) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        a.forEach((monomial, coefficient) -> result.put(monomial, NEGATION.apply(coefficient)));
        return result;
    }

    /**
     * The product: a term multiplies the terms of the other sum, but two sums of more terms each are factors.
     */
    private Map<Monomial<E>, E> times(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        if (a.isEmpty() || b.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Optional<Map<Monomial<E>, E>> cancelled = cancel(a, b);
        if (cancelled.isEmpty()) {
            cancelled = cancel(b, a);
        }
        if (cancelled.isPresent()) {
            return cancelled.get();
        }
        if (a.size() > 1 && b.size() > 1 && !(isNumber(a) && isNumber(b))) {
            a = factor(a);
            b = factor(b);
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> left : a.entrySet()) {
            for (Map.Entry<Monomial<E>, E> right : b.entrySet()) {
                multiply(result, left, right);
            }
        }
        result.values().removeIf(this::isZero);
        return trigonometricFactors(numberRoots(conjugateRoots(powers(roots(absolutes(logarithmQuotients(result)))))), false);
    }

    /**
     * The terms with the quotient of the logarithms of two positive rational numbers that are powers of the same one, as
     * the quotient of those powers: {@code ln(8) / ln(2)} is {@code 3}, {@code ln(4) / ln(8)} is {@code 2 / 3}, and
     * {@code ln(9 / 4) / ln(3 / 2)} is {@code 2}, like {@code Simplify} of Mathematica does.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Change_of_base">Wikipedia: Logarithm, Change of base</a>
     */
    private Map<Monomial<E>, E> logarithmQuotients(Map<Monomial<E>, E> sum) {
        Map<Monomial<E>, E> result = null;
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Expression<E>, Long> factors = new LinkedHashMap<>(term.getKey().factors());
            long ratioNumerator = 1;
            long ratioDenominator = 1;
            boolean changed = false;
            boolean found = true;
            while (found) {
                found = false;
                for (Map.Entry<Expression<E>, Long> numerator : factors.entrySet()) {
                    Optional<BigInteger[]> p = numerator.getValue() > 0 ? rationalLogarithm(numerator.getKey()) : Optional.empty();
                    if (p.isEmpty()) {
                        continue;
                    }
                    for (Map.Entry<Expression<E>, Long> denominator : factors.entrySet()) {
                        Optional<BigInteger[]> q = denominator.getValue() < 0 ? rationalLogarithm(denominator.getKey()) : Optional.empty();
                        if (q.isPresent() && q.get()[0].equals(p.get()[0]) && q.get()[1].equals(p.get()[1])) {
                            ratioNumerator *= p.get()[2].longValueExact();
                            ratioDenominator *= q.get()[2].longValueExact();
                            Expression<E> n = numerator.getKey();
                            Expression<E> d = denominator.getKey();
                            if (factors.merge(n, -1L, Long::sum) == 0) {
                                factors.remove(n);
                            }
                            if (factors.merge(d, 1L, Long::sum) == 0) {
                                factors.remove(d);
                            }
                            found = changed = true;
                            break;
                        }
                    }
                    if (found) {
                        break;
                    }
                }
            }
            if (changed) {
                if (result == null) {
                    result = new LinkedHashMap<>();
                    for (Map.Entry<Monomial<E>, E> before : sum.entrySet()) {
                        if (before == term) {
                            break;
                        }
                        result.put(before.getKey(), before.getValue());
                    }
                }
                // the ratio as a quotient of integers, as that is exact also if the coefficients are not
                Map<Monomial<E>, E> rest = new LinkedHashMap<>();
                rest.put(new Monomial<>(Collections.unmodifiableMap(factors)), term.getValue());
                Map<Monomial<E>, E> ratio = sum(new BinaryOperation<>(DIVISION, new Value<>(integer(BigInteger.valueOf(ratioNumerator))), new Value<>(integer(BigInteger.valueOf(ratioDenominator)))));
                for (Map.Entry<Monomial<E>, E> product : times(rest, ratio).entrySet()) {
                    add(result, product.getKey(), product.getValue());
                }
            } else if (result != null) {
                add(result, term.getKey(), term.getValue());
            }
        }
        if (result == null) {
            return sum;
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * Of the logarithm of a positive rational number {@code n ≠ 1}, the rational number {@code r > 1} of which it is a
     * power {@code rᵐ}, with the largest {@code |m|}, and {@code m}: {@code {2, 1, 3}} of {@code ln(8)}, and
     * {@code {3, 2, -2}} of {@code ln(4 / 9)}.
     */
    private Optional<BigInteger[]> rationalLogarithm(Expression<E> expression) {
        if (!(expression instanceof UnaryOperation<E> ln) || ln.getOperator() != LN || contains(ln, v -> true)) {
            return Optional.empty();
        }
        Optional<BigInteger[]> rational;
        if (ln.getOperand() instanceof Value<E> value) {
            rational = rational(value.getValue());
        } else if (ln.getOperand() instanceof BinaryOperation<E> quotient && quotient.getOperator() == DIVISION
            && quotient.getLeft() instanceof Value<E> n && quotient.getRight() instanceof Value<E> d) {
            // like 9 / 4
            Optional<BigInteger[]> rn = rational(n.getValue());
            Optional<BigInteger[]> rd = rational(d.getValue());
            rational = rn.isPresent() && rd.isPresent() && rn.get()[1].equals(BigInteger.ONE) && rd.get()[1].equals(BigInteger.ONE)
                ? Optional.of(new BigInteger[] {rn.get()[0], rd.get()[0]}) : Optional.empty();
        } else {
            rational = Optional.empty();
        }
        if (rational.isEmpty() || rational.get()[0].signum() <= 0 || rational.get()[1].signum() <= 0
            || rational.get()[0].equals(rational.get()[1])
            || rational.get()[0].bitLength() > MAX_LOGARITHM_BITS || rational.get()[1].bitLength() > MAX_LOGARITHM_BITS) {
            return Optional.empty();
        }
        boolean inverted = rational.get()[0].compareTo(rational.get()[1]) < 0;
        BigInteger n = inverted ? rational.get()[1] : rational.get()[0];
        BigInteger d = inverted ? rational.get()[0] : rational.get()[1];
        int sign = inverted ? -1 : 1;
        for (int m = n.bitLength(); m >= 2; m--) {
            Optional<BigInteger> rn = integerRoot(n, m);
            Optional<BigInteger> rd = rn.isPresent() ? integerRoot(d, m) : Optional.empty();
            if (rd.isPresent()) {
                return Optional.of(new BigInteger[] {rn.get(), rd.get(), BigInteger.valueOf((long) sign * m)});
            }
        }
        return Optional.of(new BigInteger[] {n, d, BigInteger.valueOf(sign)});
    }

    /**
     * The positive integer {@code r} with {@code rᵐ = n}, if there is one.
     */
    private static Optional<BigInteger> integerRoot(BigInteger n, int m) {
        if (n.equals(BigInteger.ONE)) {
            return Optional.of(BigInteger.ONE);
        }
        BigInteger r = BigInteger.valueOf(Math.round(Math.pow(n.doubleValue(), 1.0 / m)));
        for (BigInteger candidate : List.of(r.subtract(BigInteger.ONE), r, r.add(BigInteger.ONE))) {
            if (candidate.signum() > 0 && candidate.pow(m).equals(n)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /**
     * If {@code b} is a term that divides by a sum (like {@code 1 / (x² - 1)}), and {@code a} is, or has as a factor, a
     * sum with which that has a common divisor (like {@code x - 1}), the product with that cancelled:
     * {@code (x - 1) / (x² - 1)} is {@code 1 / (x + 1)}. The common divisor is the greatest common divisor of the sums as
     * polynomials in the same variable, see {@link #gcd(List, List)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor">Wikipedia: Polynomial greatest common divisor</a>
     */
    private Optional<Map<Monomial<E>, E>> cancel(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        if (b.size() != 1 || a.isEmpty() || !divisible || !negatable) {
            return Optional.empty();
        }
        Map.Entry<Monomial<E>, E> term = b.entrySet().iterator().next();
        for (Map.Entry<Expression<E>, Long> divisor : term.getKey().factors().entrySet()) {
            long q = divisor.getValue();
            if (q >= 0) {
                continue;
            }
            Map<Monomial<E>, E> denominator = sum(divisor.getKey());
            if (denominator.size() < 2) {
                continue;
            }
            Map<Monomial<E>, E> restB = new LinkedHashMap<>();
            restB.put(term.getKey().times(Monomial.of(divisor.getKey(), -q)), term.getValue());
            for (Numerator<E> numerator : numerators(a)) {
                Optional<Split<E>> split = split(numerator.sum(), denominator);
                if (split.isPresent()) {
                    long p = numerator.exponent();
                    return Optional.of(times(
                        times(times(numerator.rest(), power(split.get().a(), p)), times(restB, power(split.get().b(), q))),
                        power(split.get().gcd(), p + q)));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * A factor of a denominator: a polynomial, or a power of something that is not a sum, like {@code x} or
     * {@code sin(x)}, to a power.
     */
    private record Denominator<E extends AlgebraicElement<E>>(Map<Monomial<E>, E> polynomial, long exponent) {
    }

    /**
     * A numerator over a product of denominators.
     */
    private record Fraction<E extends AlgebraicElement<E>>(Map<Monomial<E>, E> numerator, List<Denominator<E>> denominators) {
    }

    private Expression<E> together(Map<Monomial<E>, E> sum) {
        Fraction<E> fraction = fraction(sum);
        if (fraction.numerator().isEmpty()) {
            return new Value<>(zero);
        }
        Expression<E> denominator = product(fraction.denominators());
        Expression<E> numerator = expression(fraction.numerator());
        return denominator == null ? numerator : new BinaryOperation<>(DIVISION, numerator, denominator);
    }

    /**
     * The polynomials to their powers, multiplied, sorted like the factors of a term, or {@code null} if there are none.
     */
    private Expression<E> product(List<Denominator<E>> factors) {
        List<Denominator<E>> sorted = new ArrayList<>(factors);
        sorted.sort(Comparator.comparingInt((Denominator<E> d) -> kind(expression(d.polynomial()), structure))
            .thenComparing(d -> ExpressionFormatter.unicode(expression(d.polynomial()))));
        Expression<E> result = null;
        for (Denominator<E> d : sorted) {
            Expression<E> factor = power(expression(d.polynomial()), d.exponent());
            result = result == null ? factor : new BinaryOperation<>(MULTIPLICATION, result, factor);
        }
        return result;
    }

    private Fraction<E> fraction(Map<Monomial<E>, E> sum) {
        // the least common multiple of the denominators of the terms: of each factor the highest power they divide by
        Map<Expression<E>, Long> lcm = new LinkedHashMap<>();
        for (Monomial<E> monomial : sum.keySet()) {
            monomial.factors().forEach((factor, exponent) -> {
                if (exponent < 0) {
                    lcm.merge(factor, -exponent, Math::max);
                }
            });
        }
        if (lcm.isEmpty()) {
            return new Fraction<>(expanded(sum), List.of());
        }
        Monomial<E> common = new Monomial<>(Collections.unmodifiableMap(lcm));
        Map<Monomial<E>, E> multiplied = new LinkedHashMap<>();
        sum.forEach((monomial, coefficient) -> multiplied.merge(rootsSquared(monomial.times(common)), coefficient, ADDITION::apply));
        multiplied.values().removeIf(this::isZero);
        Map<Monomial<E>, E> numerator = expanded(multiplied);

        List<Denominator<E>> denominators = new ArrayList<>();
        lcm.forEach((factor, exponent) -> {
            Map<Monomial<E>, E> polynomial = sum(factor);
            denominators.add(new Denominator<>(polynomial.size() > 1 ? polynomial : Map.of(Monomial.of(factor, 1), one), exponent));
        });
        // cancel the numerator against the factors of the denominator, one by one
        List<Denominator<E>> result = new ArrayList<>();
        while (!denominators.isEmpty()) {
            Denominator<E> denominator = denominators.remove(0);
            long exponent = denominator.exponent();
            Map<Monomial<E>, E> polynomial = denominator.polynomial();
            while (exponent > 0 && !numerator.isEmpty()) {
                Optional<Split<E>> split = split(numerator, polynomial);
                if (split.isEmpty()) {
                    break;
                }
                numerator = split.get().a();
                Map<Monomial<E>, E> rest = split.get().b();
                if (rest.size() == 1 && rest.keySet().iterator().next().isOne()) {
                    // the gcd is the factor itself, but for a number
                    numerator = times(numerator, power(rest, -1));
                    exponent--;
                } else {
                    // only a part of it: that and the rest are factors of their own
                    denominators.add(new Denominator<>(split.get().gcd(), exponent - 1));
                    denominators.add(new Denominator<>(rest, exponent));
                    exponent = 0;
                }
            }
            if (exponent > 0) {
                result.add(new Denominator<>(polynomial, exponent));
            }
        }
        return new Fraction<>(numerator, result);
    }

    /**
     * The monomial with its square roots to powers of at least 2 written out: {@code (√u)ᵏ = u^(k / 2)}, times
     * {@code √u} if {@code k} is odd, as the product with a common denominator may make them, like {@code √q √q}.
     */
    private Monomial<E> rootsSquared(Monomial<E> monomial) {
        if (monomial.factors().entrySet().stream().noneMatch(f -> f.getValue() >= 2 && f.getKey() instanceof UnaryOperation<E> root && root.getOperator() == SQRT)) {
            return monomial;
        }
        Map<Expression<E>, Long> factors = new LinkedHashMap<>();
        monomial.factors().forEach((factor, exponent) -> {
            if (exponent >= 2 && factor instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
                factors.merge(root.getOperand(), exponent / 2, Long::sum);
                if (exponent % 2 != 0) {
                    factors.merge(factor, 1L, Long::sum);
                }
            } else {
                factors.merge(factor, exponent, Long::sum);
            }
        });
        factors.values().removeIf(exponent -> exponent == 0);
        return new Monomial<>(Collections.unmodifiableMap(factors));
    }

    /**
     * A number times polynomials to powers.
     */
    private record Factored<E extends AlgebraicElement<E>>(E coefficient, List<Denominator<E>> factors) {
    }

    private Expression<E> factorized(Map<Monomial<E>, E> sum) {
        Fraction<E> fraction = fraction(sum);
        if (fraction.numerator().isEmpty()) {
            return new Value<>(zero);
        }
        Factored<E> numerator = split(factored(fraction.numerator()));
        E coefficient = numerator.coefficient();
        // the integer the coefficient is still to be divided by, like 3 for real numbers, or 2 for 0.5
        BigInteger divisor = BigInteger.ONE;
        Optional<RationalNumber> coefficientFraction = fraction(coefficient);
        if (coefficientFraction.isPresent() && !numerator.factors().isEmpty()) {
            coefficient = integer(coefficientFraction.get().getNumerator());
            divisor = coefficientFraction.get().getDenominator();
        }
        List<Denominator<E>> denominators = new ArrayList<>();
        for (Denominator<E> d : fraction.denominators()) {
            Factored<E> factored = split(factored(d.polynomial()));
            E number = BasicAlgebraicIntOperator.POWER.apply(factored.coefficient(), (int) d.exponent());
            E divided = DIVISION.apply(coefficient, number);
            Optional<BigInteger[]> a = rational(coefficient);
            Optional<BigInteger[]> b = rational(number);
            if ((!acceptable(divided) || !divisor.equals(BigInteger.ONE)) && a.isPresent() && b.isPresent()) {
                RationalNumber quotient = RationalNumber.of(a.get()[0].multiply(b.get()[1]), a.get()[1].multiply(b.get()[0]).multiply(divisor));
                coefficient = integer(quotient.getNumerator());
                divisor = quotient.getDenominator();
            } else {
                coefficient = divided;
            }
            for (Denominator<E> f : factored.factors()) {
                denominators.add(new Denominator<>(f.polynomial(), f.exponent() * d.exponent()));
            }
        }
        if (!divisor.equals(BigInteger.ONE)) {
            denominators.add(new Denominator<>(constant(integer(divisor)), 1));
        }
        // common factors
        List<Denominator<E>> numerators = new ArrayList<>(numerator.factors());
        for (int i = 0; i < numerators.size(); i++) {
            for (int j = 0; j < denominators.size(); j++) {
                Denominator<E> n = numerators.get(i);
                Denominator<E> d = denominators.get(j);
                if (n.polynomial().equals(d.polynomial())) {
                    long common = Math.min(n.exponent(), d.exponent());
                    numerators.set(i, new Denominator<>(n.polynomial(), n.exponent() - common));
                    denominators.set(j, new Denominator<>(d.polynomial(), d.exponent() - common));
                }
            }
        }
        numerators.removeIf(d -> d.exponent() == 0);
        denominators.removeIf(d -> d.exponent() == 0);
        Expression<E> product;
        if (negatable && isNegative(coefficient) && numerators.size() == 1 && numerators.get(0).exponent() == 1
            && numerators.get(0).polynomial().size() > 1 && numerators.get(0).polynomial().values().stream().anyMatch(this::isNegative)) {
            // a negative number times a sum that has a negative term: the sum negated, with a positive term first, like
            // Mathematica does, so (3 - x) / 7, not -(x - 3) / 7
            coefficient = NEGATION.apply(coefficient);
            Map<Monomial<E>, E> negated = new LinkedHashMap<>();
            numerators.get(0).polynomial().forEach((monomial, c) -> negated.put(monomial, NEGATION.apply(c)));
            product = expression(negated, true);
        } else {
            product = product(numerators);
        }
        Expression<E> result;
        if (product == null) {
            result = new Value<>(coefficient);
        } else if (isOne(coefficient)) {
            result = product;
        } else if (negatable && isOne(NEGATION.apply(coefficient))) {
            result = new UnaryOperation<>(NEGATION, product);
        } else {
            result = new BinaryOperation<>(MULTIPLICATION, new Value<>(coefficient), product);
        }
        Expression<E> denominator = product(denominators);
        return denominator == null ? result : new BinaryOperation<>(DIVISION, result, denominator);
    }

    /**
     * The expression as a polynomial in the variables with the given names, numbered in that order, if it is one with
     * rational coefficients, multiplied out, see {@link Groebner}.
     */
    static <E extends AlgebraicElement<E>> Optional<MultivariatePolynomial> multivariate(Expression<E> expression, List<String> variables, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (!simplifier.collect) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> polynomial = simplifier.numbersFolded(simplifier.expanded(simplifier.sum(expression)));
        Map<MultivariatePolynomial.Exponents, RationalNumber> terms = new HashMap<>();
        for (Map.Entry<Monomial<E>, E> term : polynomial.entrySet()) {
            int[] exponents = new int[variables.size()];
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                int v = factor.getKey() instanceof Variable<E> variable ? variables.indexOf(variable.getName()) : -1;
                if (v < 0 || factor.getValue() < 0 || factor.getValue() > MAX_EXPONENT) {
                    return Optional.empty();
                }
                exponents[v] = factor.getValue().intValue();
            }
            Optional<BigInteger[]> rational = simplifier.rational(term.getValue());
            if (rational.isEmpty()) {
                return Optional.empty();
            }
            terms.merge(new MultivariatePolynomial.Exponents(exponents), RationalNumber.of(rational.get()[0], rational.get()[1]), RationalNumber::plus);
        }
        return Optional.of(new MultivariatePolynomial(variables.size(), terms));
    }

    /**
     * The polynomial, divided by its {@link MultivariatePolynomial#content() content}, so with integer coefficients
     * (that are exact in any structure, unlike fractions of real numbers), as an expression, in the variables, numbered
     * in that order. It has the same zeros.
     */
    static <E extends AlgebraicElement<E>> Expression<E> primitiveExpression(MultivariatePolynomial polynomial, List<Variable<E>> variables, AlgebraicStructure<E> structure) {
        Simplifier<E> simplifier = new Simplifier<>(structure);
        if (polynomial.isZero()) {
            return new Value<>(simplifier.zero);
        }
        Map<Monomial<E>, E> sum = new LinkedHashMap<>();
        polynomial.times(RationalNumber.ONE.dividedBy(polynomial.content())).terms().forEach((exponents, c) -> {
            Map<Expression<E>, Long> monomial = new LinkedHashMap<>();
            for (int v = 0; v < variables.size(); v++) {
                if (exponents.exponents()[v] != 0) {
                    monomial.put(variables.get(v), (long) exponents.exponents()[v]);
                }
            }
            sum.put(new Monomial<>(Collections.unmodifiableMap(monomial)), simplifier.element(c));
        });
        return simplifier.expression(sum);
    }

    /**
     * The polynomial as a number times its factors, if it is one with rational coefficients, see
     * {@link MultivariatePolynomial#factor(MultivariatePolynomial)}, of which the variables are the factors of its terms
     * that are not numbers (like {@code x}, or {@code sin(x)}), and else as itself.
     */
    private Factored<E> factored(Map<Monomial<E>, E> given) {
        Map<Monomial<E>, E> polynomial = numbersFolded(given);
        Factored<E> itself = new Factored<>(one, List.of(new Denominator<>(polynomial, 1)));
        if (polynomial.size() == 1 && polynomial.keySet().iterator().next().isOne()) {
            return new Factored<>(polynomial.values().iterator().next(), List.of());
        }
        // the variables, in the order of the factors of a term
        List<Expression<E>> variables = polynomial.keySet().stream()
            .flatMap(m -> m.factors().keySet().stream())
            .distinct()
            .sorted(Comparator.comparingInt((Expression<E> f) -> kind(f, structure)).thenComparing(ExpressionFormatter::unicode))
            .toList();
        // of complex numbers, a coefficient a + b i with a and b rational is written with an extra variable for i: the
        // factors of the polynomial with it are factors with i too, as i is put in again into a product of them
        int iIndex = variables.size();
        Optional<E> i = imaginaryUnit();
        Map<MultivariatePolynomial.Exponents, RationalNumber> terms = new HashMap<>();
        for (Map.Entry<Monomial<E>, E> term : polynomial.entrySet()) {
            int[] exponents = new int[variables.size() + 1];
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getKey() instanceof Value<E> || factor.getValue() < 0 || factor.getValue() > Integer.MAX_VALUE) {
                    return itself;
                }
                exponents[variables.indexOf(factor.getKey())] = factor.getValue().intValue();
            }
            Optional<RationalNumber[]> parts = complexParts(term.getValue());
            if (parts.isEmpty()) {
                return itself;
            }
            if (parts.get()[0].signum() != 0) {
                terms.merge(new MultivariatePolynomial.Exponents(exponents.clone()), parts.get()[0], RationalNumber::plus);
            }
            if (parts.get()[1].signum() != 0) {
                int[] withI = exponents.clone();
                withI[iIndex] = 1;
                terms.merge(new MultivariatePolynomial.Exponents(withI), parts.get()[1], RationalNumber::plus);
            }
        }
        MultivariatePolynomial.Factorization factorization = MultivariatePolynomial.factor(new MultivariatePolynomial(variables.size() + 1, terms));
        E coefficient = element(factorization.content());
        if (!acceptable(coefficient)) {
            return itself;
        }
        List<Denominator<E>> factors = new ArrayList<>();
        for (Map.Entry<MultivariatePolynomial, Integer> entry : factorization.factors().entrySet()) {
            Map<Monomial<E>, E> sum = new LinkedHashMap<>();
            entry.getKey().terms().forEach((exponents, c) -> {
                Map<Expression<E>, Long> monomial = new LinkedHashMap<>();
                for (int v = 0; v < variables.size(); v++) {
                    if (exponents.exponents()[v] != 0) {
                        monomial.put(variables.get(v), (long) exponents.exponents()[v]);
                    }
                }
                E value = element(c);
                if (exponents.exponents()[iIndex] != 0) {
                    value = MULTIPLICATION.apply(value, BasicAlgebraicIntOperator.POWER.apply(i.orElseThrow(), exponents.exponents()[iIndex]));
                }
                sum.merge(new Monomial<>(Collections.unmodifiableMap(monomial)), value, ADDITION::apply);
            });
            if (sum.size() == 1 && sum.keySet().iterator().next().isOne()) {
                // a number, like i
                coefficient = MULTIPLICATION.apply(coefficient, BasicAlgebraicIntOperator.POWER.apply(sum.values().iterator().next(), entry.getValue()));
            } else {
                factors.add(new Denominator<>(sum, entry.getValue()));
            }
        }
        return new Factored<>(coefficient, factors);
    }

    /**
     * The factors {@link #split(Map) split} into factors of degree 1, if {@link #splitting}. A factor of which the roots
     * can't be calculated by itself, like {@code x⁴ + 4 x³ + 11 x² + 20 x + 25}, may have roots of the product of all
     * factors, if that is a polynomial in {@code x³}, like {@code x⁶ - 4 x³ + 125}, of which it is a factor: then it is
     * split with those, see {@link #rootsOfProduct}.
     */
    private Factored<E> split(Factored<E> factored) {
        if (!splitting || !exactRoots()) {
            return factored;
        }
        E coefficient = factored.coefficient();
        List<Denominator<E>> factors = new ArrayList<>();
        Optional<List<E>> rootsOfProduct = null;
        for (Denominator<E> factor : factored.factors()) {
            Optional<Factored<E>> split = split(factor.polynomial());
            if (split.isEmpty() && factored.factors().size() > 1) {
                if (rootsOfProduct == null) {
                    rootsOfProduct = rootsOfProduct(factored.factors());
                }
                split = rootsOfProduct.flatMap(roots -> split(factor.polynomial(), roots));
            }
            if (split.isEmpty()) {
                factors.add(factor);
                continue;
            }
            coefficient = MULTIPLICATION.apply(coefficient, BasicAlgebraicIntOperator.POWER.apply(split.get().coefficient(), (int) factor.exponent()));
            for (Denominator<E> f : split.get().factors()) {
                factors.add(new Denominator<>(f.polynomial(), f.exponent() * factor.exponent()));
            }
        }
        return new Factored<>(coefficient, factors);
    }

    /**
     * The {@link #roots} of the product of the polynomials, if they are all in the same one variable.
     */
    private Optional<List<E>> rootsOfProduct(List<Denominator<E>> factors) {
        Set<Expression<E>> variables = new HashSet<>();
        Map<Monomial<E>, E> product = constant(one);
        for (Denominator<E> factor : factors) {
            factor.polynomial().keySet().forEach(m -> variables.addAll(m.factors().keySet()));
            product = distributed(product, factor.polynomial());
        }
        if (variables.size() != 1 || variables.iterator().next() instanceof Value<E>) {
            return Optional.empty();
        }
        return roots(coefficients(product, variables.iterator().next()));
    }

    /**
     * The polynomial in one variable as a number times {@code (x - r)} for those of the candidates that are its roots, if
     * as many are as its degree.
     */
    private Optional<Factored<E>> split(Map<Monomial<E>, E> polynomial, List<E> candidates) {
        Set<Expression<E>> variables = new HashSet<>();
        polynomial.keySet().forEach(m -> variables.addAll(m.factors().keySet()));
        if (variables.size() != 1) {
            return Optional.empty();
        }
        Expression<E> x = variables.iterator().next();
        List<E> c = trimmed(coefficients(polynomial, x));
        List<Denominator<E>> factors = new ArrayList<>();
        for (E candidate : new LinkedHashSet<>(candidates)) {
            E value = zero;
            for (int i = c.size() - 1; i >= 0; i--) {
                value = ADDITION.apply(MULTIPLICATION.apply(value, candidate), c.get(i));
            }
            if (isZero(value)) {
                Map<Monomial<E>, E> factor = new LinkedHashMap<>();
                factor.put(Monomial.of(x, 1), one);
                if (!isZero(candidate)) {
                    factor.put(Monomial.one(), NEGATION.apply(candidate));
                }
                factors.add(new Denominator<>(factor, 1));
            }
        }
        if (factors.size() != c.size() - 1) {
            return Optional.empty();
        }
        return Optional.of(new Factored<>(c.get(c.size() - 1), factors));
    }

    /**
     * Whether square roots, also of negative numbers, can be calculated exactly, like those of the algebraic numbers:
     * in the structure, and not, like of the real algebraic numbers, in its completion.
     */
    private boolean exactRoots() {
        if (!structure.getSupportedUnaryOperators().contains(SQRT) || !negatable) {
            return false;
        }
        try {
            E root = SQRT.apply(NEGATION.apply(one));
            return structure.getElementClass().isInstance(root) && acceptable(root);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * The polynomial, in one variable, or homogeneous in two, as a number times factors of degree 1, if its
     * {@link #roots} can be calculated: {@code a (x - r₁) (x - r₂) ...}, and {@code a (x - r₁ y) (x - r₂ y) ...}.
     */
    private Optional<Factored<E>> split(Map<Monomial<E>, E> polynomial) {
        List<Expression<E>> variables = polynomial.keySet().stream()
            .flatMap(m -> m.factors().keySet().stream())
            .distinct()
            .sorted(Comparator.comparingInt((Expression<E> f) -> kind(f, structure)).thenComparing(ExpressionFormatter::unicode))
            .toList();
        if (variables.isEmpty() || variables.size() > 2 || variables.stream().anyMatch(v -> v instanceof Value<E>)
            || polynomial.keySet().stream().anyMatch(m -> m.factors().values().stream().anyMatch(e -> e < 0 || e > MAX_EXPONENT))) {
            return Optional.empty();
        }
        Expression<E> x = variables.get(0);
        Expression<E> y = variables.size() == 2 ? variables.get(1) : null;
        long degree = polynomial.keySet().stream().mapToLong(Monomial::degree).max().orElse(0);
        if (y != null && polynomial.keySet().stream().anyMatch(m -> m.degree() != degree)) {
            // not homogeneous
            return Optional.empty();
        }
        List<E> coefficients = coefficients(polynomial, x);
        if (coefficients.size() < 3) {
            return Optional.empty();
        }
        Optional<List<E>> roots = roots(coefficients);
        if (roots.isEmpty()) {
            return Optional.empty();
        }
        List<Denominator<E>> factors = new ArrayList<>();
        for (Map.Entry<E, Long> entry : multiplicities(roots.get())) {
            E r = entry.getKey();
            long multiplicity = entry.getValue();
            // x - r, or x - r y
            Map<Monomial<E>, E> factor = new LinkedHashMap<>();
            factor.put(Monomial.of(x, 1), one);
            if (!isZero(r)) {
                factor.put(y == null ? Monomial.one() : Monomial.of(y, 1), NEGATION.apply(r));
            }
            factors.add(new Denominator<>(factor, multiplicity));
        }
        return Optional.of(new Factored<>(coefficients.get(coefficients.size() - 1), factors));
    }

    /**
     * How often each of the roots is in the list. Those of which the {@link #approximation approximations} differ are
     * not equal, so that only those of which they don't are compared exactly, which is, of algebraic numbers, slow (as
     * is their hash code, which is that of their minimal polynomial).
     */
    private List<Map.Entry<E, Long>> multiplicities(List<E> roots) {
        List<E> distinct = new ArrayList<>();
        List<Optional<ComplexNumber>> approximations = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (E root : roots) {
            Optional<ComplexNumber> approximation = approximation(new Value<>(root));
            int same = -1;
            for (int i = 0; i < distinct.size() && same < 0; i++) {
                Optional<ComplexNumber> other = approximations.get(i);
                boolean differ = approximation.isPresent() && other.isPresent() && !close(approximation.get(), other.get());
                if (!differ && distinct.get(i).equals(root)) {
                    same = i;
                }
            }
            if (same < 0) {
                distinct.add(root);
                approximations.add(approximation);
                counts.add(1L);
            } else {
                counts.set(same, counts.get(same) + 1);
            }
        }
        List<Map.Entry<E, Long>> result = new ArrayList<>();
        for (int i = 0; i < distinct.size(); i++) {
            result.add(new AbstractMap.SimpleImmutableEntry<>(distinct.get(i), counts.get(i)));
        }
        return result;
    }

    /**
     * Whether two approximations differ less than {@code 10⁻⁶} of their sizes (our choice).
     */
    private static boolean close(ComplexNumber a, ComplexNumber b) {
        double dr = a.getReal().doubleValue() - b.getReal().doubleValue();
        double di = a.getImaginary().doubleValue() - b.getImaginary().doubleValue();
        double scale = Math.max(1, Math.hypot(a.getReal().doubleValue(), a.getImaginary().doubleValue()));
        return Math.hypot(dr, di) <= 1e-6 * scale;
    }

    /**
     * The roots of a polynomial (of {@code x⁰} first), each as often as its multiplicity, if they can be calculated
     * exactly: of degree 1 and 2, by the quadratic formula, of polynomials in {@code x²}, as the square roots of
     * the roots of that, of polynomials in {@code x³}, like {@code x³ - 2}, as the {@link #cubeRoots cube roots} of the
     * roots of that, of other cubics by {@link #cardano Cardano's formula}, and {@code 0} as a root, if the polynomial has no constant term.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Quadratic_formula">Wikipedia: Quadratic formula</a>
     */
    private Optional<List<E>> roots(List<E> polynomial) {
        List<E> c = trimmed(polynomial);
        int degree = c.size() - 1;
        if (degree <= 0) {
            return Optional.of(new ArrayList<>());
        }
        try {
            if (isZero(c.get(0))) {
                return roots(c.subList(1, c.size())).map(r -> {
                    List<E> result = new ArrayList<>(r);
                    result.add(zero);
                    return result;
                });
            }
            if (degree == 1) {
                return exact(List.of(NEGATION.apply(DIVISION.apply(c.get(0), c.get(1)))));
            }
            if (degree == 2) {
                E a = c.get(2);
                E b = c.get(1);
                E discriminant = SUBTRACTION.apply(MULTIPLICATION.apply(b, b), MULTIPLICATION.apply(integer(BigInteger.valueOf(4)), MULTIPLICATION.apply(a, c.get(0))));
                E root = SQRT.apply(discriminant);
                E twoA = MULTIPLICATION.apply(integer(BigInteger.TWO), a);
                E minusB = NEGATION.apply(b);
                return exact(List.of(DIVISION.apply(ADDITION.apply(minusB, root), twoA), DIVISION.apply(SUBTRACTION.apply(minusB, root), twoA)));
            }
            for (int m = 2; m <= 3; m++) {
                boolean inPower = true;
                for (int i = 1; i < c.size(); i++) {
                    inPower &= i % m == 0 || isZero(c.get(i));
                }
                if (!inPower) {
                    continue;
                }
                List<E> inPowerOf = new ArrayList<>();
                for (int i = 0; i < c.size(); i += m) {
                    inPowerOf.add(c.get(i));
                }
                Optional<List<E>> powers = roots(inPowerOf);
                if (powers.isPresent()) {
                    List<E> result = new ArrayList<>();
                    for (E power : powers.get()) {
                        result.addAll(m == 2 ? squareRoots(power) : cubeRoots(power));
                    }
                    return exact(result);
                }
            }
            if (degree == 3) {
                return exact(cardano(c));
            }
        } catch (RuntimeException e) {
            // not calculated
        }
        return Optional.empty();
    }

    /**
     * The largest product of the degrees of the fields of the real and the imaginary part of a number that is not real,
     * of which the square roots are calculated exactly, in {@link #squareRoots}: those are in a field of a degree that
     * can be many times that product, which takes too long to calculate. Our choice.
     */
    private static final int MAX_COMPLEX_ROOT_DEGREE = 6;

    /**
     * The two square roots of a number.
     */
    private List<E> squareRoots(E number) {
        if (number instanceof ComplexAlgebraicNumber complex && !complex.getImaginary().isZero()
            && (long) complex.getReal().getStructure().getDegree() * complex.getImaginary().getStructure().getDegree() > MAX_COMPLEX_ROOT_DEGREE) {
            throw new UnsupportedOperationException("The square roots of " + number + " take too long to calculate");
        }
        E root = SQRT.apply(number);
        return List.of(root, NEGATION.apply(root));
    }

    /**
     * The three cube roots of a number {@code y}, if it is an {@link ExactRootElement}: {@code r}, {@code r ω} and
     * {@code r ω²}, for {@code r} its {@link ExactRootElement#exactRoot(int) principal cube root}, or, if {@code y} is
     * a negative real number, its real cube root, the negation of that of {@code -y} (our choice, as it is written more
     * simply), and {@code ω = (-1 + √-3) / 2}, a primitive cube root of unity.
     *
     * @throws UnsupportedOperationException if they can't be calculated
     * @see <a href="https://en.wikipedia.org/wiki/Cube_root#Complex_numbers">Wikipedia: Cube root, Complex numbers</a>
     * @see <a href="https://en.wikipedia.org/wiki/Root_of_unity#Elementary_properties">Wikipedia: Root of unity</a>
     */
    private List<E> cubeRoots(E number) {
        if (!(number instanceof ExactRootElement<?>)) {
            throw new UnsupportedOperationException("No exact cube roots of " + number);
        }
        boolean real = !(number instanceof AbstractComplexNumber<?, ?, ?, ?> complex) || complex.getImaginary().isZero();
        E root = real && isNegative(number)
            ? NEGATION.apply(exactRoot(NEGATION.apply(number), 3))
            : exactRoot(number, 3);
        E omega = omega();
        return List.of(root, MULTIPLICATION.apply(root, omega), MULTIPLICATION.apply(root, MULTIPLICATION.apply(omega, omega)));
    }

    /**
     * {@code ω = (-1 + √-3) / 2}, a primitive cube root of unity.
     */
    private E omega() {
        return DIVISION.apply(ADDITION.apply(NEGATION.apply(one), SQRT.apply(integer(BigInteger.valueOf(-3)))), integer(BigInteger.TWO));
    }

    /**
     * The roots of {@code a x³ + b x² + c x + d}, by Cardano's formula: with {@code x = t - b / (3 a)} it is
     * {@code t³ + p t + q}, with {@code p = (3 a c - b²) / (3 a²)} and {@code q = (2 b³ - 9 a b c + 27 a² d) / (27 a³)},
     * of which the roots are {@code u ωᵏ + v ω⁻ᵏ}, for {@code k = 0, 1, 2}, with {@code u} a {@link #cubeRoots cube root}
     * of {@code -q / 2 ± √(q² / 4 + p³ / 27)} (the sign of which it is not {@code 0}), and {@code v = -p / (3 u)}.
     * <p>
     * If the cubic has three real roots, and no rational one, the cube root is of a number that is not real, and can't
     * be written with roots (casus irreducibilis), so that the roots are not calculated, unless they are written with
     * roots anyway, like those of {@code x³ - 15 x - 4}, for which {@code ∛(2 + 11 i) = 2 + i}.
     *
     * @throws UnsupportedOperationException if the cube roots can't be calculated
     * @see <a href="https://en.wikipedia.org/wiki/Cubic_equation#Cardano's_formula">Wikipedia: Cubic equation, Cardano's formula</a>
     * @see <a href="https://en.wikipedia.org/wiki/Casus_irreducibilis">Wikipedia: Casus irreducibilis</a>
     */
    private List<E> cardano(List<E> coefficients) {
        E d = coefficients.get(0);
        E c = coefficients.get(1);
        E b = coefficients.get(2);
        E a = coefficients.get(3);
        E three = integer(BigInteger.valueOf(3));
        E shift = DIVISION.apply(b, MULTIPLICATION.apply(three, a));
        E p = DIVISION.apply(SUBTRACTION.apply(MULTIPLICATION.apply(three, MULTIPLICATION.apply(a, c)), MULTIPLICATION.apply(b, b)),
            MULTIPLICATION.apply(three, MULTIPLICATION.apply(a, a)));
        E q = DIVISION.apply(
            ADDITION.apply(SUBTRACTION.apply(
                    MULTIPLICATION.apply(integer(BigInteger.TWO), MULTIPLICATION.apply(b, MULTIPLICATION.apply(b, b))),
                    MULTIPLICATION.apply(integer(BigInteger.valueOf(9)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(b, c)))),
                MULTIPLICATION.apply(integer(BigInteger.valueOf(27)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(a, d)))),
            MULTIPLICATION.apply(integer(BigInteger.valueOf(27)), MULTIPLICATION.apply(a, MULTIPLICATION.apply(a, a))));
        List<E> ts;
        if (isZero(p)) {
            // t³ = -q
            ts = cubeRoots(NEGATION.apply(q));
        } else {
            E halfQ = DIVISION.apply(q, integer(BigInteger.TWO));
            E discriminant = ADDITION.apply(MULTIPLICATION.apply(halfQ, halfQ),
                DIVISION.apply(MULTIPLICATION.apply(p, MULTIPLICATION.apply(p, p)), integer(BigInteger.valueOf(27))));
            E root = SQRT.apply(discriminant);
            E w = SUBTRACTION.apply(root, halfQ);
            if (isZero(w)) {
                w = NEGATION.apply(ADDITION.apply(halfQ, root));
            }
            E u = cubeRoots(w).get(0);
            E v = NEGATION.apply(DIVISION.apply(p, MULTIPLICATION.apply(three, u)));
            E omega = omega();
            E omega2 = MULTIPLICATION.apply(omega, omega);
            ts = List.of(
                ADDITION.apply(u, v),
                ADDITION.apply(MULTIPLICATION.apply(u, omega), MULTIPLICATION.apply(v, omega2)),
                ADDITION.apply(MULTIPLICATION.apply(u, omega2), MULTIPLICATION.apply(v, omega)));
        }
        List<E> result = new ArrayList<>();
        for (E t : ts) {
            result.add(SUBTRACTION.apply(t, shift));
        }
        return result;
    }

    /**
     * The {@link ExactRootElement#exactRoot(int) principal n-th root} of a number, of an algebraic number only if it is
     * {@link AlgebraicNumbers#exactRoot(ComplexAlgebraicNumber, int) written with roots}.
     *
     * @throws UnsupportedOperationException if it is not calculated
     */
    @SuppressWarnings("unchecked")
    private E exactRoot(E number, int n) {
        if (number instanceof ComplexAlgebraicNumber algebraic) {
            return (E) AlgebraicNumbers.exactRoot(algebraic, n)
                .orElseThrow(() -> new UnsupportedOperationException("The root " + n + " of " + number + " is not written with roots"));
        }
        if (!(number instanceof ExactRootElement<?> exact)) {
            throw new UnsupportedOperationException("No exact root of " + number);
        }
        return (E) exact.exactRoot(n);
    }

    private Optional<List<E>> exact(List<E> values) {
        return values.stream().allMatch(this::acceptable) ? Optional.of(values) : Optional.empty();
    }

    /**
     * A quotient of two polynomials in one variable, with rational coefficients, of {@code x⁰} first.
     */
    record RationalFunction(Polynomial<RationalNumber> numerator, Polynomial<RationalNumber> denominator) {
    }

    /**
     * The expression as a quotient of polynomials in the variable, if it is one, with rational coefficients, and no other
     * variables (or functions).
     */
    Optional<RationalFunction> rationalFunction(Expression<E> expression, String variable) {
        if (!divisible || !collect) {
            return Optional.empty();
        }
        Fraction<E> fraction = fraction(sum(expression));
        Optional<Polynomial<RationalNumber>> numerator = univariate(fraction.numerator(), variable);
        if (numerator.isEmpty()) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> denominator = PolynomialRing.RATIONAL_POLYNOMIALS.one();
        for (Denominator<E> d : fraction.denominators()) {
            Optional<Polynomial<RationalNumber>> factor = univariate(d.polynomial(), variable);
            if (factor.isEmpty() || d.exponent() > MAX_EXPONENT) {
                return Optional.empty();
            }
            for (long i = 0; i < d.exponent(); i++) {
                denominator = denominator.times(factor.get());
            }
        }
        return Optional.of(new RationalFunction(numerator.get(), denominator));
    }

    private Optional<Polynomial<RationalNumber>> univariate(Map<Monomial<E>, E> polynomial, String variable) {
        List<RationalNumber> result = new ArrayList<>();
        for (Map.Entry<Monomial<E>, E> term : polynomial.entrySet()) {
            Optional<BigInteger[]> coefficient = rational(term.getValue());
            if (coefficient.isEmpty()) {
                return Optional.empty();
            }
            RationalNumber c = RationalNumber.of(coefficient.get()[0], coefficient.get()[1]);
            int degree = 0;
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                long exponent = factor.getValue();
                if (factor.getKey() instanceof Variable<E> v && v.getName().equals(variable) && exponent > 0 && exponent <= MAX_EXPONENT) {
                    degree = (int) exponent;
                } else if (factor.getKey() instanceof Value<E> value && rational(value.getValue()).isPresent() && Math.abs(exponent) <= MAX_EXPONENT) {
                    BigInteger[] number = rational(value.getValue()).get();
                    RationalNumber r = RationalNumber.of(number[0], number[1]);
                    for (long i = 0; i < Math.abs(exponent); i++) {
                        c = exponent > 0 ? c.times(r) : c.dividedBy(r);
                    }
                } else {
                    return Optional.empty();
                }
            }
            while (result.size() <= degree) {
                result.add(RationalNumber.ZERO);
            }
            result.set(degree, result.get(degree).plus(c));
        }
        return Optional.of(PolynomialRing.RATIONAL_POLYNOMIALS.newElement(result.toArray(new RationalNumber[0])));
    }

    private E element(RationalNumber rational) {
        E numerator = integer(rational.getNumerator());
        return rational.getDenominator().equals(BigInteger.ONE) ? numerator : DIVISION.apply(numerator, integer(rational.getDenominator()));
    }

    /**
     * The integer as an element: {@code one} times it, if that can be done, and else parsed.
     */
    @SuppressWarnings("unchecked")
    E integer(BigInteger integer) {
        if (one instanceof DivisibleGroupElement<?> divisible) {
            return (E) divisible.times(integer);
        }
        return structure.fromString(integer.toString());
    }

    /**
     * The polynomial with its factors that are numbers to positive powers (that are not folded if their values may be
     * not exact) multiplied into the coefficients, if they then are exact.
     */
    private Map<Monomial<E>, E> numbersFolded(Map<Monomial<E>, E> polynomial) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : polynomial.entrySet()) {
            Map<Expression<E>, Long> factors = new LinkedHashMap<>();
            E coefficient = term.getValue();
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getKey() instanceof Value<E> value && factor.getValue() > 0) {
                    E folded = MULTIPLICATION.apply(coefficient, BasicAlgebraicIntOperator.POWER.apply(value.getValue(), factor.getValue().intValue()));
                    if (acceptable(folded)) {
                        coefficient = folded;
                        continue;
                    }
                }
                factors.put(factor.getKey(), factor.getValue());
            }
            result.merge(new Monomial<>(Collections.unmodifiableMap(factors)), coefficient, ADDITION::apply);
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * The number as a fraction of integers, in lowest terms, if it is one, exactly, and not an integer.
     */
    private Optional<RationalNumber> fraction(E value) {
        if (!divisible) {
            return Optional.empty();
        }
        return rational(value)
            .map(r -> RationalNumber.of(r[0], r[1]))
            .filter(r -> !r.getDenominator().equals(BigInteger.ONE));
    }

    /**
     * A number as a fraction of integers, numerator and denominator, if it is one, exactly.
     */
    Optional<BigInteger[]> rational(E value) {
        return rationalValue(value);
    }

    /**
     * The rational real and imaginary parts of the number, if it has those: of a real number its imaginary part is
     * {@code 0}.
     */
    private Optional<RationalNumber[]> complexParts(E value) {
        Optional<BigInteger[]> rational = rational(value);
        if (rational.isPresent()) {
            return Optional.of(new RationalNumber[] {RationalNumber.of(rational.get()[0], rational.get()[1]), RationalNumber.ZERO});
        }
        if (imaginaryUnit().isPresent() && value instanceof AbstractComplexNumber<?, ?, ?, ?> complex && acceptable(value)) {
            Optional<BigInteger[]> re = rationalValue(complex.getReal());
            Optional<BigInteger[]> im = rationalValue(complex.getImaginary());
            if (re.isPresent() && im.isPresent()) {
                return Optional.of(new RationalNumber[] {RationalNumber.of(re.get()[0], re.get()[1]), RationalNumber.of(im.get()[0], im.get()[1])});
            }
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private Optional<BigInteger[]> rationalValue(Object value) {
        if (value instanceof org.meeuw.math.numbers.Quotient quotient) {
            return Optional.of(new BigInteger[]{quotient.quotientNumerator(), quotient.quotientDenominator()});
        }
        if (value instanceof AlgebraicNumber algebraic) {
            // a Number, but not one that its double is
            return algebraic.isRational()
                ? Optional.of(new BigInteger[]{algebraic.toRational().getNumerator(), algebraic.toRational().getDenominator()})
                : Optional.empty();
        }
        if (value instanceof AbstractComplexNumber<?, ?, ?, ?> complex) {
            return complex.getImaginary().isZero() ? rationalValue(complex.getReal()) : Optional.empty();
        }
        if (value instanceof Number number && acceptable((E) value) && Double.isFinite(number.doubleValue())) {
            // without trailing zeros, so that 2.0 is 2, and not 20 / 10
            java.math.BigDecimal decimal = new java.math.BigDecimal(Double.toString(number.doubleValue())).stripTrailingZeros();
            if (decimal.scale() <= 0) {
                return Optional.of(new BigInteger[]{decimal.toBigIntegerExact(), BigInteger.ONE});
            }
            // in lowest terms, so that 0.5 is 1 / 2, and not 5 / 10
            BigInteger numerator = decimal.unscaledValue();
            BigInteger denominator = BigInteger.TEN.pow(decimal.scale());
            BigInteger gcd = numerator.gcd(denominator);
            return Optional.of(new BigInteger[]{numerator.divide(gcd), denominator.divide(gcd)});
        }
        return Optional.empty();
    }

    /**
     * Multiplied out: also the sums that are factors of its terms, with positive exponents.
     */
    private Map<Monomial<E>, E> expanded(Map<Monomial<E>, E> sum) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        sum.forEach((monomial, coefficient) -> {
            Map<Monomial<E>, E> product = new LinkedHashMap<>();
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            List<Map.Entry<Expression<E>, Long>> sums = new ArrayList<>();
            monomial.factors().forEach((factor, exponent) -> {
                if (exponent > 0 && sum(factor).size() > 1) {
                    sums.add(Map.entry(factor, exponent));
                } else {
                    rest.put(factor, exponent);
                }
            });
            product.put(new Monomial<>(Collections.unmodifiableMap(rest)), coefficient);
            for (Map.Entry<Expression<E>, Long> factor : sums) {
                Map<Monomial<E>, E> terms = expanded(sum(factor.getKey()));
                for (long i = 0; i < factor.getValue(); i++) {
                    product = distributed(product, terms);
                }
            }
            product.forEach((m, c) -> add(result, m, c));
        });
        result.values().removeIf(this::isZero);
        return result;
    }

    private Map<Monomial<E>, E> distributed(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> left : a.entrySet()) {
            for (Map.Entry<Monomial<E>, E> right : b.entrySet()) {
                multiply(result, left, right);
            }
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * A sum to the power {@code exponent}, times {@code rest}.
     */
    private record Numerator<E extends AlgebraicElement<E>>(Map<Monomial<E>, E> sum, long exponent, Map<Monomial<E>, E> rest) {
    }

    /**
     * The ways in which {@code a} is a sum times something: it is a sum itself, or it is a term with sums as factors.
     */
    private List<Numerator<E>> numerators(Map<Monomial<E>, E> a) {
        if (a.size() > 1) {
            return List.of(new Numerator<>(a, 1, constant(one)));
        }
        Map.Entry<Monomial<E>, E> term = a.entrySet().iterator().next();
        List<Numerator<E>> result = new ArrayList<>();
        for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
            if (factor.getValue() > 0) {
                Map<Monomial<E>, E> sum = sum(factor.getKey());
                if (sum.size() > 1) {
                    Map<Monomial<E>, E> rest = new LinkedHashMap<>();
                    rest.put(term.getKey().times(Monomial.of(factor.getKey(), -factor.getValue())), term.getValue());
                    result.add(new Numerator<>(sum, factor.getValue(), rest));
                }
            }
        }
        return result;
    }

    /**
     * {@code a = gcd · a'} and {@code b = gcd · b'}.
     */
    private record Split<E extends AlgebraicElement<E>>(Map<Monomial<E>, E> gcd, Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
    }

    /**
     * The greatest common divisor of two sums, if it is not a number, and could be calculated exactly, and what remains
     * of them when divided by it. If they are polynomials in the same variable, with numbers as coefficients, by the
     * Euclidean algorithm, and else by {@link #factoredSplit factoring} them.
     */
    private Optional<Split<E>> split(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Optional<Expression<E>> variable = variable(a, b);
        if (variable.isEmpty()) {
            return factoredSplit(a, b);
        }
        List<E> pa = coefficients(a, variable.get());
        List<E> pb = coefficients(b, variable.get());
        Optional<List<E>> gcd = gcd(pa, pb);
        if (gcd.isEmpty() || gcd.get().size() < 2) {
            return Optional.empty();
        }
        Optional<Division<E>> da = divide(pa, gcd.get());
        Optional<Division<E>> db = divide(pb, gcd.get());
        if (da.isEmpty() || db.isEmpty() || !da.get().remainder().isEmpty() || !db.get().remainder().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Split<>(
            sum(gcd.get(), variable.get()),
            sum(da.get().quotient(), variable.get()),
            sum(db.get().quotient(), variable.get())));
    }

    /**
     * The common factors of two sums, if they are polynomials with rational coefficients (in any number of variables), see
     * {@link #factored(Map)}, and what remains of them when divided by those, all multiplied out.
     */
    private Optional<Split<E>> factoredSplit(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Factored<E> fa = factored(a);
        Factored<E> fb = factored(b);
        List<Denominator<E>> restA = new ArrayList<>(fa.factors());
        List<Denominator<E>> restB = new ArrayList<>(fb.factors());
        List<Denominator<E>> common = new ArrayList<>();
        for (int i = 0; i < restA.size(); i++) {
            for (int j = 0; j < restB.size(); j++) {
                Denominator<E> da = restA.get(i);
                Denominator<E> db = restB.get(j);
                if (da.polynomial().equals(db.polynomial())) {
                    long exponent = Math.min(da.exponent(), db.exponent());
                    common.add(new Denominator<>(da.polynomial(), exponent));
                    restA.set(i, new Denominator<>(da.polynomial(), da.exponent() - exponent));
                    restB.set(j, new Denominator<>(db.polynomial(), db.exponent() - exponent));
                }
            }
        }
        if (common.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Split<>(multipliedOut(one, common), multipliedOut(fa.coefficient(), restA), multipliedOut(fb.coefficient(), restB)));
    }

    /**
     * The number times the polynomials to their powers, multiplied out.
     */
    private Map<Monomial<E>, E> multipliedOut(E coefficient, List<Denominator<E>> factors) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        result.put(Monomial.one(), coefficient);
        for (Denominator<E> factor : factors) {
            for (long i = 0; i < factor.exponent(); i++) {
                result = distributed(result, factor.polynomial());
            }
        }
        return result;
    }

    /**
     * The one factor of which all terms of both sums are powers, or numbers.
     */
    private Optional<Expression<E>> variable(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Expression<E> variable = null;
        for (Map<Monomial<E>, E> sum : List.of(a, b)) {
            for (Monomial<E> monomial : sum.keySet()) {
                for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
                    if (factor.getValue() < 0 || (variable != null && !variable.equals(factor.getKey()))) {
                        return Optional.empty();
                    }
                    variable = factor.getKey();
                }
            }
        }
        return Optional.ofNullable(variable);
    }

    /**
     * The coefficients of a polynomial, that of {@code x⁰} first.
     */
    private List<E> coefficients(Map<Monomial<E>, E> sum, Expression<E> variable) {
        int degree = sum.keySet().stream().mapToInt(m -> m.factors().getOrDefault(variable, 0L).intValue()).max().orElse(0);
        List<E> result = new ArrayList<>(Collections.nCopies(degree + 1, zero));
        sum.forEach((monomial, coefficient) -> result.set(monomial.factors().getOrDefault(variable, 0L).intValue(), coefficient));
        return result;
    }

    /**
     * The polynomial as a sum.
     */
    private Map<Monomial<E>, E> sum(List<E> coefficients, Expression<E> variable) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (int i = coefficients.size() - 1; i >= 0; i--) {
            if (!isZero(coefficients.get(i))) {
                result.put(i == 0 ? Monomial.one() : Monomial.of(variable, i), coefficients.get(i));
            }
        }
        return result;
    }

    /**
     * The greatest common divisor of two polynomials, with {@code 1} as its highest coefficient, by the algorithm of
     * Euclid. Empty if a coefficient could not be calculated exactly.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Polynomial_greatest_common_divisor#Euclid's_algorithm">Wikipedia: Polynomial greatest common divisor, Euclid's algorithm</a>
     */
    private Optional<List<E>> gcd(List<E> a, List<E> b) {
        a = trimmed(a);
        b = trimmed(b);
        while (!b.isEmpty()) {
            Optional<Division<E>> division = divide(a, b);
            if (division.isEmpty()) {
                return Optional.empty();
            }
            a = b;
            b = division.get().remainder();
        }
        if (a.isEmpty()) {
            return Optional.empty();
        }
        E highest = a.get(a.size() - 1);
        List<E> monic = new ArrayList<>();
        for (E coefficient : a) {
            E c = DIVISION.apply(coefficient, highest);
            if (!acceptable(c)) {
                return Optional.empty();
            }
            monic.add(c);
        }
        return Optional.of(monic);
    }

    private record Division<E extends AlgebraicElement<E>>(List<E> quotient, List<E> remainder) {
    }

    /**
     * Long division of polynomials: {@code a = quotient · b + remainder}. Empty if a coefficient could not be calculated
     * exactly.
     */
    private Optional<Division<E>> divide(List<E> a, List<E> b) {
        List<E> remainder = trimmed(a);
        List<E> divisor = trimmed(b);
        int degree = divisor.size() - 1;
        E highest = divisor.get(degree);
        List<E> quotient = new ArrayList<>(Collections.nCopies(Math.max(1, remainder.size() - degree), zero));
        while (remainder.size() - 1 >= degree) {
            int shift = remainder.size() - 1 - degree;
            E factor = DIVISION.apply(remainder.get(remainder.size() - 1), highest);
            if (!acceptable(factor)) {
                return Optional.empty();
            }
            quotient.set(shift, factor);
            for (int i = 0; i < degree; i++) {
                E c = ADDITION.apply(remainder.get(i + shift), NEGATION.apply(MULTIPLICATION.apply(factor, divisor.get(i))));
                if (!acceptable(c)) {
                    return Optional.empty();
                }
                remainder.set(i + shift, c);
            }
            // the highest one is gone, by construction
            remainder.remove(remainder.size() - 1);
            remainder = trimmed(remainder);
        }
        return Optional.of(new Division<>(trimmed(quotient), remainder));
    }

    /**
     * Without the zeros of the highest powers. The zero polynomial is empty.
     */
    private List<E> trimmed(List<E> polynomial) {
        List<E> result = new ArrayList<>(polynomial);
        while (!result.isEmpty() && isZero(result.get(result.size() - 1))) {
            result.remove(result.size() - 1);
        }
        return result;
    }

    /**
     * A sum of more terms as one factor.
     */
    private Map<Monomial<E>, E> factor(Map<Monomial<E>, E> sum) {
        if (sum.size() <= 1) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        result.put(Monomial.of(expression(sum), 1), one);
        return result;
    }

    private Map<Monomial<E>, E> divide(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        if (b.isEmpty()) {
            // division by zero: left to whoever evaluates it
            return atom(new BinaryOperation<>(DIVISION, expression(a), expression(b)));
        }
        return times(a, power(b, -1));
    }

    /**
     * The reciprocal of a product, or of a power (or square) of one, as the product of the reciprocals of its factors, so that a
     * denominator like {@code x (x + 1)} stays a product of those factors, and is not multiplied out (to {@code x² + x}).
     * Empty if it is not a product, or a factor is {@code 0}.
     */
    private Optional<Map<Monomial<E>, E>> reciprocal(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary && unary.getOperator() == SQR) {
            return reciprocal(unary.getOperand()).map(reciprocal -> power(reciprocal, 2));
        }
        if (expression instanceof BinaryOperation<E> binary) {
            AlgebraicBinaryOperator operator = binary.getOperator();
            if (isMultiplication(operator, structure)) {
                Optional<Map<Monomial<E>, E>> left = reciprocalOfFactor(binary.getLeft());
                Optional<Map<Monomial<E>, E>> right = reciprocalOfFactor(binary.getRight());
                if (left.isPresent() && right.isPresent()) {
                    return Optional.of(times(left.get(), right.get()));
                }
            } else if (binary instanceof IntPowerOperation<E> || operator == POWER) {
                Optional<Long> exponent = integer(sum(binary.getRight()));
                if (exponent.isPresent() && exponent.get() > 0) {
                    return reciprocal(binary.getLeft()).map(reciprocal -> power(reciprocal, exponent.get()));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Map<Monomial<E>, E>> reciprocalOfFactor(Expression<E> factor) {
        Optional<Map<Monomial<E>, E>> reciprocal = reciprocal(factor);
        if (reciprocal.isPresent()) {
            return reciprocal;
        }
        Map<Monomial<E>, E> sum = sum(factor);
        return sum.isEmpty() ? Optional.empty() : Optional.of(power(sum, -1));
    }

    /**
     * The power, if the exponent is an integer, else a factor of it.
     */
    private Map<Monomial<E>, E> power(BinaryOperation<E> power) {
        Map<Monomial<E>, E> exponent = sum(power.getRight());
        Optional<Long> integer = integer(exponent);
        if (integer.isPresent()) {
            return power(sum(power.getLeft()), integer.get());
        }
        if (collect) {
            Optional<Map<Monomial<E>, E>> numberRoot = fractionExponent(exponent)
                .flatMap(f -> numberRoot(sum(power.getLeft()), f[0], f[1]));
            if (numberRoot.isPresent()) {
                return numberRoot.get();
            }
        }
        if (!(power instanceof IntPowerOperation<E>) && collect) {
            if (isE(power.getLeft()) && structure.getSupportedUnaryOperators().contains(EXP)) {
                // e^u = exp(u)
                return sum(new UnaryOperation<>(EXP, expression(exponent)));
            }
            Optional<Long> halves = halves(exponent);
            if (halves.isPresent()) {
                // x^(n / 2) = √x^n
                return power(root(sum(power.getLeft())), halves.get());
            }
            Optional<Map<Monomial<E>, E>> overLogarithm = overLogarithmOfBase(simplify(power.getLeft()), exponent);
            if (overLogarithm.isPresent()) {
                return overLogarithm.get();
            }
        }
        Expression<E> base = simplify(power.getLeft());
        Expression<E> simplifiedExponent = expression(exponent);
        return atom(power instanceof IntPowerOperation<E> intPower ?
            new IntPowerOperation<>(base, simplifiedExponent, intPower.getMaxExponent()) :
            new BinaryOperation<>(POWER, base, simplifiedExponent));
    }

    /**
     * {@code b^(r + p / ln(b)) = b^r exp(p)}, of a number {@code b}, as {@code bᶻ = exp(z ln(b))}: {@code 3^(ln(2) / ln(3)) = 2},
     * and, of complex numbers, {@code 2^((ln(3) + i π) / ln(2)) = -3}. Empty if no term of the exponent is divided by
     * {@code ln(b)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation#Powers_via_logarithms">Wikipedia: Exponentiation, Powers via logarithms</a>
     */
    private Optional<Map<Monomial<E>, E>> overLogarithmOfBase(Expression<E> base, Map<Monomial<E>, E> exponent) {
        if (contains(base, v -> true) || !structure.getSupportedUnaryOperators().containsAll(List.of(EXP, LN))) {
            return Optional.empty();
        }
        Expression<E> logarithm = new UnaryOperation<>(LN, base);
        Map<Monomial<E>, E> divided = new LinkedHashMap<>();
        Map<Monomial<E>, E> rest = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : exponent.entrySet()) {
            if (term.getKey().factors().getOrDefault(logarithm, 0L) == -1L) {
                divided.put(term.getKey(), term.getValue());
            } else {
                rest.put(term.getKey(), term.getValue());
            }
        }
        if (divided.isEmpty()) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> result = sum(new UnaryOperation<>(EXP, expression(times(divided, sum(logarithm)))));
        if (!rest.isEmpty()) {
            result = times(result, power(new BinaryOperation<>(POWER, base, expression(rest))));
        }
        return Optional.of(result);
    }

    private Map<Monomial<E>, E> power(Map<Monomial<E>, E> base, long n) {
        if (n == 0) {
            return constant(one);
        }
        if (n == 1) {
            return base;
        }
        if (base.isEmpty()) {
            return n > 0 ? base : atom(power(new Value<>(zero), n));
        }
        if (n < 0 && !divisible) {
            return atom(power(expression(base), n));
        }
        if (n < 0 && base.size() > 1) {
            Optional<Map<Monomial<E>, E>> rationalized = rationalizedReciprocal(base);
            if (rationalized.isPresent()) {
                return power(rationalized.get(), -n);
            }
        }
        if (base.size() > 1 && n > 0 && n <= MAX_NUMBER_POWER && isNumber(base)) {
            // a number, like (1 + √2)² = 3 + 2 √2, multiplied out, so that it is written in one way
            Map<Monomial<E>, E> result = base;
            for (long i = 1; i < n; i++) {
                result = times(result, base);
            }
            return result;
        }
        if (base.size() > 1) {
            Map<Monomial<E>, E> result = new LinkedHashMap<>();
            result.put(Monomial.of(expression(base), n), one);
            return result;
        }
        Map.Entry<Monomial<E>, E> term = base.entrySet().iterator().next();
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        E coefficient = BasicAlgebraicIntOperator.POWER.apply(term.getValue(), (int) n);
        Optional<Exact<E>> exact = acceptable(coefficient) && !numeric(term.getKey()) ? Optional.empty() : exact(term.getKey(), term.getValue());
        if (acceptable(coefficient) && exact.isEmpty()) {
            result.put(term.getKey().power(n), coefficient);
        } else if (exact.isPresent()) {
            // calculated with the integers
            int k = (int) Math.abs(n);
            BigInteger numerator = exact.get().numerator().pow(k);
            BigInteger denominator = exact.get().denominator().pow(k);
            result = n > 0
                ? exactTerm(exact.get().symbolic().power(n), numerator, denominator)
                : exactTerm(exact.get().symbolic().power(n), denominator, numerator);
        } else {
            // like 3⁻¹ of real numbers: the number stays a factor
            result.put(term.getKey().power(n).times(Monomial.of(new Value<>(term.getValue()), n)), one);
        }
        return trigonometricFactors(numberRoots(conjugateRoots(powers(roots(absolutes(result))))), false);
    }

    /**
     * The square root of a sum, with what can be taken out of it, see {@link #rootOfTerm(Monomial, AlgebraicElement)}.
     * Of a sum of more terms, only its value is taken, if it has one: {@code √(x² + 2x + 1)} stays what it is.
     */
    private Map<Monomial<E>, E> root(Map<Monomial<E>, E> radicand) {
        if (radicand.isEmpty()) {
            return radicand;
        }
        Optional<E> i = imaginaryUnit();
        Optional<Integer> sign = i.isPresent() && !isNumber(radicand) ? realSign(expression(radicand)) : Optional.empty();
        if (sign.isPresent()) {
            // of complex numbers, the principal value: √(-c) = i √c, for c > 0, like √(W(-2 / e²)) = i √(-W(-2 / e²))
            Map<Monomial<E>, E> positive = sign.get() < 0 ? negate(radicand) : radicand;
            Map<Monomial<E>, E> result = rootOfPositive(positive);
            if (positive.size() == 1) {
                Map.Entry<Monomial<E>, E> term = positive.entrySet().iterator().next();
                Optional<BigInteger[]> c = rational(term.getValue());
                if (c.isPresent() && c.get()[0].signum() < 0) {
                    // a negative coefficient of a negative product stays in the root: √(-2 W(-2 / e²)) is not i √2 √W(-2 / e²)
                    result = atom(new UnaryOperation<>(SQRT, expression(positive)));
                }
            }
            return sign.get() < 0 ? times(constant(i.get()), result) : result;
        }
        return rootOfPositive(radicand);
    }

    /**
     * The square root of a sum, see {@link #root}, if it is not known to be negative.
     */
    private Map<Monomial<E>, E> rootOfPositive(Map<Monomial<E>, E> radicand) {
        if (radicand.size() == 1) {
            Map.Entry<Monomial<E>, E> term = radicand.entrySet().iterator().next();
            return rootOfTerm(term.getKey(), term.getValue());
        }
        Optional<Map<Monomial<E>, E>> denested = denested(radicand);
        if (denested.isPresent()) {
            return denested.get();
        }
        return atom(new UnaryOperation<>(SQRT, expression(radicand)));
    }

    /**
     * The square root of {@code a + b √c}, of rational {@code a}, {@code b} and {@code c}, without a root in it, if
     * {@code a² - b² c} is the square of a rational number {@code s}, and {@code a} is positive:
     * {@code √(a + b √c) = √((a + s) / 2) ± √((a - s) / 2)}, with the sign of {@code b}. So {@code √(7 + 4 √3)} is
     * {@code 2 + √3}, and {@code √(5 - 2 √6)} is {@code √3 - √2}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nested_radical#Two_nested_square_roots">Wikipedia: Nested radical, Two
     * nested square roots</a>
     */
    private Optional<Map<Monomial<E>, E>> denested(Map<Monomial<E>, E> radicand) {
        if (radicand.size() != 2 || !divisible) {
            return Optional.empty();
        }
        BigInteger[] a = null;
        BigInteger[] b = null;
        BigInteger c = null;
        for (Map.Entry<Monomial<E>, E> term : radicand.entrySet()) {
            Map<Expression<E>, Long> rest = new LinkedHashMap<>(term.getKey().factors());
            Optional<Map.Entry<Expression<E>, Long>> root = rest.entrySet().stream()
                .filter(f -> f.getValue() == 1 && f.getKey() instanceof UnaryOperation<E> u && u.getOperator() == SQRT && u.getOperand() instanceof Value<E>)
                .findFirst();
            if (root.isPresent()) {
                Optional<BigInteger[]> under = rational(((Value<E>) ((UnaryOperation<E>) root.get().getKey()).getOperand()).getValue());
                if (c != null || under.isEmpty() || !under.get()[1].equals(BigInteger.ONE) || under.get()[0].signum() <= 0) {
                    return Optional.empty();
                }
                c = under.get()[0];
                rest.remove(root.get().getKey());
                b = rational(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue()).orElse(null);
                if (b == null) {
                    return Optional.empty();
                }
            } else {
                a = rational(term.getKey(), term.getValue()).orElse(null);
                if (a == null) {
                    return Optional.empty();
                }
            }
        }
        if (a == null || b == null || c == null || a[0].signum() <= 0) {
            return Optional.empty();
        }
        // a² - b² c = (an² bd² - bn² c ad²) / (ad² bd²)
        BigInteger denominator = a[1].pow(2).multiply(b[1].pow(2));
        BigInteger numerator = a[0].pow(2).multiply(b[1].pow(2)).subtract(b[0].pow(2).multiply(c).multiply(a[1].pow(2)));
        if (numerator.signum() < 0) {
            return Optional.empty();
        }
        BigInteger sn = numerator.sqrt();
        BigInteger sd = denominator.sqrt();
        if (!sn.pow(2).equals(numerator) || !sd.pow(2).equals(denominator)) {
            return Optional.empty();
        }
        // (a ± s) / 2 = (an sd ± sn ad) / (2 ad sd)
        BigInteger d = a[1].multiply(sd).multiply(BigInteger.TWO);
        Map<Monomial<E>, E> first = root(fraction(a[0].multiply(sd).add(sn.multiply(a[1])), d));
        Map<Monomial<E>, E> second = root(fraction(a[0].multiply(sd).subtract(sn.multiply(a[1])), d));
        return Optional.of(b[0].signum() < 0 ? plus(first, negate(second)) : plus(first, second));
    }

    /**
     * The square root of a term, with the squares in it taken out of the root:
     * <ul>
     *     <li>of a fraction {@code n / d}: {@code √(n / d) = s √r / d}, with {@code n d = s² r}, like {@code √8 = 2 √2}
     *     and {@code √(1 / 2) = √2 / 2}, see {@link #squareFactor(BigInteger)},</li>
     *     <li>of real numbers, of a factor to a power: {@code √(x²ᵏ⁺ⁱ) = |x|ᵏ √(xⁱ)}, so {@code √(x²) = |x|} and
     *     {@code √(x³) = |x| √x}; the absolute value is left out if {@code k} is even, or the factor can't be negative,
     *     like {@code √(x⁴) = x²}. That is not so for complex numbers: {@code √((-1)²)} is not {@code -1}.</li>
     * </ul>
     * Of complex numbers, the root of a negative number is the principal one: {@code √(-8) = 2 i √2}, or, if there is
     * no {@code i}, {@code 2 √(-2)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Simplified_form_of_a_radical_expression">Wikipedia: Nth root, Simplified form of a radical expression</a>
     */
    private Map<Monomial<E>, E> rootOfTerm(Monomial<E> monomial, E coefficient) {
        Map<Monomial<E>, E> outside = constant(one);
        Map<Monomial<E>, E> inside;
        Optional<BigInteger[]> rational = rational(coefficient);
        if (rational.isPresent() && divisible) {
            BigInteger numerator = rational.get()[0];
            BigInteger denominator = rational.get()[1];
            // integers that are factors, like the 108 of 31 ⋅ 108⁻¹, as 1 / 108 of real numbers isn't exact, are part of the fraction
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
                Optional<BigInteger[]> integer = factor.getKey() instanceof Value<E> value ? rational(value.getValue()) : Optional.empty();
                if (integer.isPresent() && integer.get()[1].equals(BigInteger.ONE) && integer.get()[0].signum() > 0 && Math.abs(factor.getValue()) <= MAX_EXPONENT) {
                    BigInteger power = integer.get()[0].pow((int) Math.abs(factor.getValue()));
                    if (factor.getValue() < 0) {
                        denominator = denominator.multiply(power);
                    } else {
                        numerator = numerator.multiply(power);
                    }
                } else {
                    rest.put(factor.getKey(), factor.getValue());
                }
            }
            monomial = new Monomial<>(Collections.unmodifiableMap(rest));
            if (denominator.signum() < 0) {
                numerator = numerator.negate();
                denominator = denominator.negate();
            }
            BigInteger[] square = squareFactor(numerator.abs().multiply(denominator));
            outside = fraction(square[0], denominator);
            if (numerator.signum() < 0 && imaginaryUnit().isPresent()) {
                // √(-r) = i √r, the principal root
                outside = times(outside, constant(imaginaryUnit().get()));
                numerator = numerator.negate();
            }
            inside = constant(integer(numerator.signum() < 0 ? square[1].negate() : square[1]));
        } else {
            inside = constant(coefficient);
        }
        boolean real = structure instanceof ScalarField<?, ?>;
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            long exponent = factor.getValue();
            if (real && factor.getKey() instanceof UnaryOperation<E> exp && exp.getOperator() == EXP) {
                // √(exp(u)ⁿ) = exp(n u / 2), as exp(u) is positive
                outside = times(outside, sum(new UnaryOperation<>(EXP, expression(times(fraction(BigInteger.valueOf(exponent), BigInteger.TWO), sum(exp.getOperand()))))));
                continue;
            }
            if (real) {
                long k = exponent / 2;
                long i = exponent % 2;
                if (k != 0) {
                    boolean absolute = k % 2 != 0 && !nonNegative(factor.getKey());
                    Optional<Integer> sign = absolute ? realSign(factor.getKey()) : Optional.empty();
                    if (sign.isPresent()) {
                        // |u| = u, if u > 0, and -u, if u < 0
                        outside = times(outside, power(sign.get() > 0 ? sum(factor.getKey()) : negate(sum(factor.getKey())), k));
                    } else {
                        Expression<E> base = absolute ? new FunctionApplication<>(BasicFunction.ABS, factor.getKey()) : factor.getKey();
                        outside = times(outside, power(atom(base), k));
                    }
                }
                if (i != 0) {
                    inside = times(inside, power(atom(factor.getKey()), i));
                }
            } else {
                inside = times(inside, power(atom(factor.getKey()), exponent));
            }
        }
        if (inside.size() == 1 && inside.containsKey(Monomial.<E>one()) && isOne(inside.get(Monomial.<E>one()))) {
            return outside;
        }
        return times(outside, atom(new UnaryOperation<>(SQRT, expression(inside))));
    }

    /**
     * Whether a factor can't be negative, as far as is seen: a square root, an absolute value, or an exponential.
     */
    private static boolean nonNegative(Expression<?> factor) {
        return (factor instanceof UnaryOperation<?> unary && (unary.getOperator() == SQRT || unary.getOperator() == EXP))
            || (factor instanceof FunctionApplication<?> application && application.getFunction() == BasicFunction.ABS);
    }

    /**
     * If the exponent is a fraction {@code p / q} that is not an integer: {@code {p, q}}, with {@code q} positive, and
     * at most {@link #MAX_ROOT_INDEX}.
     */
    private Optional<BigInteger[]> fractionExponent(Map<Monomial<E>, E> exponent) {
        return fractionOf(exponent)
            .filter(r -> !r[1].equals(BigInteger.ONE) && r[1].compareTo(BigInteger.valueOf(MAX_ROOT_INDEX)) <= 0);
    }

    /**
     * If the sum is a fraction of integers, exactly, also if it is written with a factor {@code d⁻¹} (see
     * {@link #fraction(BigInteger, BigInteger)}): its numerator and (positive) denominator.
     */
    private Optional<BigInteger[]> fractionOf(Map<Monomial<E>, E> sum) {
        if (sum.size() != 1) {
            return Optional.empty();
        }
        Map.Entry<Monomial<E>, E> term = sum.entrySet().iterator().next();
        return exact(term.getKey(), term.getValue())
            .filter(e -> e.symbolic().isOne())
            .map(e -> new BigInteger[]{e.numerator(), e.denominator()});
    }

    /**
     * {@code c^(p / q)} of a number {@code c}, exactly:
     * <ul>
     *     <li>if it is an {@link ExactRootElement}, like those of {@code ℚ̄}, as the {@code p}-th power of
     *     {@link ExactRootElement#exactRoot(int) its exact q-th root}, so a number again, if that can be calculated,</li>
     *     <li>else, of real numbers, if {@code c} is a fraction and {@code q} at least {@code 3}, as
     *     {@code cᵏ ᵠ√(cʳ)}, for {@code p = k q + r}, with the {@code q}-th powers taken out of the root, see
     *     {@link #rootOf(BigInteger, BigInteger, int)}: {@code 16^(1 / 3) = 2 ∛2}, and {@code 2^(4 / 3) = 2 ∛2}. Not
     *     of a negative number, of which such a power is not a real number, as it is calculated: {@code (-8)^(1 / 3)}
     *     stays what it is. The same of complex numbers, of which it is then the principal root.</li>
     * </ul>
     * A power {@code 1 / 2} of other numbers is a {@link #root(Map) square root}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Simplified_form_of_a_radical_expression">Wikipedia: nth root, Simplified form of a radical expression</a>
     */
    private Optional<Map<Monomial<E>, E>> numberRoot(Map<Monomial<E>, E> base, BigInteger p, BigInteger q) {
        if (base.size() != 1) {
            return Optional.empty();
        }
        E c = base.values().iterator().next();
        int n = q.intValueExact();
        if (base.keySet().iterator().next().isOne() && c instanceof ExactRootElement<?>) {
            try {
                E root = BasicAlgebraicIntOperator.POWER.apply(exactRoot(c, n), p.intValueExact());
                return acceptable(root) ? Optional.of(constant(root)) : Optional.empty();
            } catch (ArithmeticException | IllegalArgumentException | UnsupportedOperationException e) {
                return Optional.empty();
            }
        }
        Optional<BigInteger[]> rational = fractionOf(base);
        if (n == 2 || !divisible || !(structure instanceof ScalarField<?, ?> || imaginaryUnit().isPresent()) || rational.isEmpty()) {
            return Optional.empty();
        }
        BigInteger a = rational.get()[0];
        BigInteger b = rational.get()[1];
        if (b.signum() < 0) {
            a = a.negate();
            b = b.negate();
        }
        if (a.signum() < 0) {
            return Optional.empty();
        }
        // c^(p / q) = cᵏ (cʳ)^(1 / q), with p = k q + r, and 0 <= r < q
        BigInteger k = IntegerUtils.floorDiv(p, q);
        int r = p.subtract(k.multiply(q)).intValueExact();
        if (k.abs().compareTo(BigInteger.valueOf(MAX_EXPONENT)) > 0) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> result = power(fraction(a, b), k.longValueExact());
        return Optional.of(times(result, rootOf(a.pow(r), b.pow(r), n)));
    }

    /**
     * The real {@code n}-th root of a positive fraction {@code a / b}, with the {@code n}-th powers taken out:
     * {@code ⁿ√(a / b) = ⁿ√(a bⁿ⁻¹) / b}, and {@code ⁿ√(sⁿ m) = s ⁿ√m}, and as a product of roots of lower indices,
     * where it can be, see {@link IntegerUtils#simplifiedRoot(BigInteger, int, long)}: {@code ∜4 = √2}, and
     * {@code ⁶√108 = √3 ∛2}. So {@code ∛(1 / 2)} is {@code ∛4 / 2}. Primes above {@link #MAX_SQUARE_SEARCH} are not
     * looked for.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Nth_root#Simplified_form_of_a_radical_expression">Wikipedia: nth root, Simplified form of a radical expression</a>
     */
    private Map<Monomial<E>, E> rootOf(BigInteger a, BigInteger b, int n) {
        if (a.signum() == 0) {
            return new LinkedHashMap<>();
        }
        IntegerUtils.SimplifiedRoot root = IntegerUtils.simplifiedRoot(a.multiply(b.pow(n - 1)), n, MAX_SQUARE_SEARCH);
        Map<Monomial<E>, E> result = fraction(root.outside(), b);
        for (Map.Entry<Integer, BigInteger> radicand : root.radicands().entrySet()) {
            int m = radicand.getKey();
            Value<E> under = new Value<>(integer(radicand.getValue()));
            result = times(result, atom(m == 2 ? new UnaryOperation<>(SQRT, under)
                : new BinaryOperation<>(POWER, under, new BinaryOperation<>(DIVISION, new Value<>(one), new Value<>(integer(BigInteger.valueOf(m)))))));
        }
        return result;
    }

    /**
     * If the factor is the {@code n}-th root of a positive integer {@code m}, with {@code n} at least {@code 3}, as
     * {@link #rootOf} makes it: {@code {m, n}}.
     */
    private Optional<BigInteger[]> numberRootFactor(Expression<E> factor) {
        if (factor instanceof BinaryOperation<E> power && power.getOperator() == POWER && !(power instanceof IntPowerOperation<E>)
            && power.getLeft() instanceof Value<E> value) {
            Optional<BigInteger> m = positiveInteger(value);
            Optional<BigInteger[]> exponent = fractionExponent(sum(power.getRight()));
            if (m.isPresent() && exponent.isPresent() && exponent.get()[0].equals(BigInteger.ONE)) {
                return Optional.of(new BigInteger[]{m.get(), exponent.get()[1]});
            }
        }
        return Optional.empty();
    }

    /**
     * The sum, with in each term the {@code n}-th roots of positive integers ({@code n} at least {@code 3}) of the
     * same index taken together, and out of the denominator, like it is done with square roots in {@link #roots}:
     * {@code ∛2 ∛4 = 2}, {@code ∛2 ∛3 = ∛6}, and {@code 1 / ∛2 = ∛4 / 2}.
     */
    private Map<Monomial<E>, E> numberRoots(Map<Monomial<E>, E> sum) {
        if (!collect || !divisible || sum.keySet().stream().noneMatch(this::numberRootsReducible)) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            if (!numberRootsReducible(term.getKey())) {
                result = plus(result, Map.of(term.getKey(), term.getValue()));
                continue;
            }
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            // per index n, the numerator and denominator of what is under the root
            Map<Integer, BigInteger[]> radicands = new TreeMap<>();
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                Optional<BigInteger[]> root = numberRootFactor(factor.getKey());
                if (root.isEmpty()) {
                    rest.put(factor.getKey(), factor.getValue());
                    continue;
                }
                BigInteger[] radicand = radicands.computeIfAbsent(root.get()[1].intValueExact(), n -> new BigInteger[]{BigInteger.ONE, BigInteger.ONE});
                BigInteger power = root.get()[0].pow((int) Math.abs(factor.getValue()));
                radicand[factor.getValue() > 0 ? 0 : 1] = radicand[factor.getValue() > 0 ? 0 : 1].multiply(power);
            }
            Map<Monomial<E>, E> product = new LinkedHashMap<>();
            product.put(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
            for (Map.Entry<Integer, BigInteger[]> radicand : radicands.entrySet()) {
                product = times(product, rootOf(radicand.getValue()[0], radicand.getValue()[1], radicand.getKey()));
            }
            result = plus(result, product);
        }
        return result;
    }

    /**
     * The sum, with in each term powers with fractional exponents of complex conjugates, {@code b^r} and {@code b̄^s},
     * of which {@code r} and {@code s} have the same sign, taken together: {@code b^r b̄^s = (b b̄)^m b^(r - m) b̄^(s - m)},
     * with {@code m} the one of {@code r} and {@code s} that is nearest to zero. {@code b b̄ = |b|²} is a positive real
     * number, so {@code ∛a ∛ā = ∛(|a|²)}, which is a number again if it can be calculated, like the {@code 22 / 9} of
     * {@code a = 173 / 54 + √1407 i / 18}. As these are principal values, {@code e^(r Log b)}, that is so because
     * {@code Log b̄} is the conjugate of {@code Log b}, if {@code b} is not real.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_logarithm#Principal_value">Wikipedia: Complex logarithm, Principal value</a>
     */
    private Map<Monomial<E>, E> conjugateRoots(Map<Monomial<E>, E> sum) {
        if (!collect || !divisible || sum.keySet().stream().noneMatch(m -> conjugatePair(m).isPresent())) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Optional<Expression<E>[]> pair = conjugatePair(term.getKey());
            if (pair.isEmpty()) {
                result = plus(result, Map.of(term.getKey(), term.getValue()));
                continue;
            }
            BinaryOperation<E> first = (BinaryOperation<E>) pair.get()[0];
            BinaryOperation<E> second = (BinaryOperation<E>) pair.get()[1];
            // the exponents of b and b̄, with their powers in the term
            BigInteger[] r = effectiveExponent(first, term.getKey().factors().get(first));
            BigInteger[] s = effectiveExponent(second, term.getKey().factors().get(second));
            BigInteger[] m = r[0].abs().multiply(s[1]).compareTo(s[0].abs().multiply(r[1])) <= 0 ? r : s;
            E b = ((Value<E>) first.getLeft()).getValue();
            E conjugate = ((Value<E>) second.getLeft()).getValue();
            Map<Expression<E>, Long> rest = new LinkedHashMap<>(term.getKey().factors());
            rest.remove(first);
            rest.remove(second);
            Map<Monomial<E>, E> product = Map.of(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
            product = times(product, sum(simplified(new BinaryOperation<>(POWER, new Value<>(MULTIPLICATION.apply(b, conjugate)), fractionExpression(m)))));
            product = times(product, sum(simplified(new BinaryOperation<>(POWER, new Value<>(b), fractionExpression(difference(r, m))))));
            product = times(product, sum(simplified(new BinaryOperation<>(POWER, new Value<>(conjugate), fractionExpression(difference(s, m))))));
            // one of them is gone, so this ends
            result = plus(result, conjugateRoots(product));
        }
        return result;
    }

    /**
     * Two factors of a term that {@link #conjugateRoots} takes together: powers with fractional exponents of complex
     * conjugate numbers that are not real, of which the exponents, with their powers in the term, have the same sign.
     */
    @SuppressWarnings("unchecked")
    private Optional<Expression<E>[]> conjugatePair(Monomial<E> monomial) {
        List<Map.Entry<Expression<E>, Long>> powers = monomial.factors().entrySet().stream()
            .filter(f -> f.getKey() instanceof BinaryOperation<E> power && power.getOperator() == POWER
                && power.getLeft() instanceof Value<E> value && value.getValue() instanceof AbstractComplexNumber<?, ?, ?, ?> complex
                && !complex.getImaginary().isZero() && acceptable(value.getValue())
                && fractionExponent(sum(power.getRight())).isPresent())
            .toList();
        for (int i = 0; i < powers.size(); i++) {
            for (int j = i + 1; j < powers.size(); j++) {
                BinaryOperation<E> a = (BinaryOperation<E>) powers.get(i).getKey();
                BinaryOperation<E> b = (BinaryOperation<E>) powers.get(j).getKey();
                Object conjugate = ((AbstractComplexNumber<?, ?, ?, ?>) ((Value<E>) a.getLeft()).getValue()).conjugate();
                if (conjugate.equals(((Value<E>) b.getLeft()).getValue())
                    && effectiveExponent(a, powers.get(i).getValue())[0].signum() == effectiveExponent(b, powers.get(j).getValue())[0].signum()) {
                    return Optional.of(new Expression[]{a, b});
                }
            }
        }
        return Optional.empty();
    }

    /**
     * The exponent of the base of a power with a fractional exponent, with the power of it in a term: {@code 2 / 3} of
     * {@code (b^(1 / 3))²}.
     */
    private BigInteger[] effectiveExponent(BinaryOperation<E> power, long times) {
        BigInteger[] exponent = fractionExponent(sum(power.getRight())).orElseThrow();
        return reducedFraction(exponent[0].multiply(BigInteger.valueOf(times)), exponent[1]);
    }

    private static BigInteger[] difference(BigInteger[] a, BigInteger[] b) {
        return reducedFraction(a[0].multiply(b[1]).subtract(b[0].multiply(a[1])), a[1].multiply(b[1]));
    }

    private static BigInteger[] reducedFraction(BigInteger numerator, BigInteger denominator) {
        BigInteger gcd = numerator.gcd(denominator);
        if (gcd.signum() == 0) {
            return new BigInteger[]{BigInteger.ZERO, BigInteger.ONE};
        }
        return new BigInteger[]{numerator.divide(gcd), denominator.divide(gcd)};
    }

    private Expression<E> fractionExpression(BigInteger[] fraction) {
        Expression<E> numerator = new Value<>(integer(fraction[0].abs()));
        Expression<E> quotient = fraction[1].equals(BigInteger.ONE) ? numerator : new BinaryOperation<>(DIVISION, numerator, new Value<>(integer(fraction[1])));
        return fraction[0].signum() < 0 ? new UnaryOperation<>(NEGATION, quotient) : quotient;
    }

    /**
     * Whether a term has {@code n}-th roots of numbers that {@link #numberRoots} takes together: one to another power
     * than {@code 1}, or two with the same index.
     */
    private boolean numberRootsReducible(Monomial<E> monomial) {
        Set<BigInteger> indices = new HashSet<>();
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            Optional<BigInteger[]> root = numberRootFactor(factor.getKey());
            if (root.isPresent() && (factor.getValue() != 1 || !indices.add(root.get()[1]))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The positive integer as {@code s² r}, with {@code r} not divisible by a square: {@code {s, r}}, like {@code {2, 2}}
     * of {@code 8}. Squares of numbers above {@link #MAX_SQUARE_SEARCH} are not looked for.
     */
    static BigInteger[] squareFactor(BigInteger n) {
        BigInteger root = n.sqrt();
        if (root.multiply(root).equals(n)) {
            return new BigInteger[]{root, BigInteger.ONE};
        }
        BigInteger square = BigInteger.ONE;
        BigInteger rest = n;
        for (long p = 2; p <= MAX_SQUARE_SEARCH && BigInteger.valueOf(p * p).compareTo(rest) <= 0; p++) {
            BigInteger pp = BigInteger.valueOf(p * p);
            while (rest.mod(pp).signum() == 0) {
                rest = rest.divide(pp);
                square = square.multiply(BigInteger.valueOf(p));
            }
        }
        return new BigInteger[]{square, rest};
    }

    /**
     * Of real numbers, the sum with even powers of absolute values without them: {@code |u|²ᵏ = u²ᵏ}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Absolute_value#Real_numbers">Wikipedia: Absolute value, Real numbers</a>
     */
    private Map<Monomial<E>, E> absolutes(Map<Monomial<E>, E> sum) {
        if (!collect || !(structure instanceof ScalarField<?, ?>) || sum.keySet().stream().noneMatch(this::evenAbsolute)) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            Map<Monomial<E>, E> product = constant(term.getValue());
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getKey() instanceof FunctionApplication<E> abs && abs.getFunction() == BasicFunction.ABS && factor.getValue() % 2 == 0) {
                    product = times(product, power(sum(abs.getArgument()), factor.getValue()));
                } else {
                    rest.put(factor.getKey(), factor.getValue());
                }
            }
            Map<Monomial<E>, E> restTerm = new LinkedHashMap<>();
            restTerm.put(new Monomial<>(Collections.unmodifiableMap(rest)), one);
            result = plus(result, times(product, restTerm));
        }
        return result;
    }

    private boolean evenAbsolute(Monomial<E> monomial) {
        return monomial.factors().entrySet().stream()
            .anyMatch(f -> f.getKey() instanceof FunctionApplication<E> abs && abs.getFunction() == BasicFunction.ABS && f.getValue() % 2 == 0);
    }

    /**
     * The sum, with the square roots in its terms reduced: {@code √u √u = u}, so {@code √x √x = x}, and
     * {@code (√2)³ = 2 √2}, and {@code x / √x = √x}. Roots of positive integers are also taken together, and out of the denominator:
     * {@code √2 √6 = √12 = 2 √3}, and {@code 1 / √2 = √2 / 2}.
     */
    private Map<Monomial<E>, E> roots(Map<Monomial<E>, E> sum) {
        if (!collect || sum.keySet().stream().noneMatch(this::reducible)) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Monomial<E>, E> reduced;
            if (reducible(term.getKey())) {
                reduced = rootsReduced(term.getKey(), term.getValue());
            } else {
                reduced = new LinkedHashMap<>();
                reduced.put(term.getKey(), term.getValue());
            }
            result = plus(result, reduced);
        }
        return result;
    }

    private boolean reducible(Monomial<E> monomial) {
        int integers = 0;
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            Optional<Expression<E>> radicand = radicand(factor.getKey());
            if (radicand.isEmpty()) {
                continue;
            }
            if (Math.abs(factor.getValue()) >= 2) {
                return true;
            }
            // not of numbers, which are factors only if they are not exact, like 3⁻¹ of real numbers
            Long power = positiveInteger(radicand.get()).isPresent() ? null : monomial.factors().get(radicand.get());
            if (power != null) {
                // uᵃ (√u)ᵇ, which is reduced to u^(c / 2) (√u)^(c % 2), with c = 2a + b
                long c = 2 * power + factor.getValue();
                if (power != c / 2 || factor.getValue() != c % 2) {
                    return true;
                }
            }
            if (positiveInteger(radicand.get()).isPresent()) {
                if (factor.getValue() < 0 && divisible) {
                    return true;
                }
                integers++;
            }
        }
        return integers > 1;
    }

    private Map<Monomial<E>, E> rootsReduced(Monomial<E> monomial, E coefficient) {
        Map<Monomial<E>, E> result = constant(coefficient);
        Map<Expression<E>, Long> kept = new LinkedHashMap<>();
        BigInteger integers = BigInteger.ONE;
        // what is also under a root: u √u = (√u)³
        Set<Expression<E>> radicands = new HashSet<>();
        monomial.factors().keySet().forEach(factor -> radicand(factor)
            .filter(radicand -> positiveInteger(radicand).isEmpty())
            .ifPresent(radicands::add));
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            long exponent = factor.getValue();
            Optional<Expression<E>> radicand = radicand(factor.getKey());
            if (radicand.isEmpty()) {
                if (!radicands.contains(factor.getKey())) {
                    kept.put(factor.getKey(), exponent);
                }
                continue;
            }
            if (radicands.contains(radicand.get())) {
                exponent += 2 * monomial.factors().getOrDefault(radicand.get(), 0L);
            }
            Optional<BigInteger> integer = positiveInteger(radicand.get());
            if (integer.isPresent() && divisible) {
                // so that what is left is √n, not 1 / √n
                long k = Math.floorDiv(exponent, 2);
                if (k != 0) {
                    result = times(result, k > 0 ? fraction(integer.get().pow((int) k), BigInteger.ONE) : fraction(BigInteger.ONE, integer.get().pow((int) -k)));
                }
                if (Math.floorMod(exponent, 2) != 0) {
                    integers = integers.multiply(integer.get());
                }
            } else {
                long k = exponent / 2;
                if (k != 0) {
                    result = times(result, power(sum(radicand.get()), k));
                }
                if (exponent % 2 != 0) {
                    kept.put(factor.getKey(), exponent % 2);
                }
            }
        }
        Map<Monomial<E>, E> rest = new LinkedHashMap<>();
        rest.put(new Monomial<>(Collections.unmodifiableMap(kept)), one);
        result = times(result, rest);
        if (!integers.equals(BigInteger.ONE)) {
            result = times(result, root(constant(integer(integers))));
        }
        return result;
    }

    /**
     * What a factor is the square root of, if it is one.
     */
    private Optional<Expression<E>> radicand(Expression<E> factor) {
        return factor instanceof UnaryOperation<E> unary && unary.getOperator() == SQRT ? Optional.of(unary.getOperand()) : Optional.empty();
    }

    private Optional<BigInteger> positiveInteger(Expression<E> expression) {
        if (!(expression instanceof Value<E> value)) {
            return Optional.empty();
        }
        return rational(value.getValue())
            .filter(r -> r[1].abs().equals(BigInteger.ONE) && r[0].signum() * r[1].signum() > 0)
            .map(r -> r[0].abs());
    }

    /**
     * The reciprocal of a sum that {@link #isNumber is a number}, with square roots of positive integers in it, without
     * a root in its denominator: of {@code A + B √r}, with {@code A} and {@code B} without {@code √r},
     * {@code (A - B √r) / (A² - B² r)}, of which the denominator is rationalized again, if it still has roots in it. Like
     * {@code 1 / (√2 - 1) = √2 + 1}, and {@code 1 / (√2 + √3) = √3 - √2}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rationalisation_(mathematics)">Wikipedia: Rationalisation (mathematics)</a>
     */
    private Optional<Map<Monomial<E>, E>> rationalizedReciprocal(Map<Monomial<E>, E> base) {
        return rationalizedReciprocal(base, MAX_RATIONALIZATIONS);
    }

    private Optional<Map<Monomial<E>, E>> rationalizedReciprocal(Map<Monomial<E>, E> base, int depth) {
        if (!negatable || depth == 0 || !isNumber(base)) {
            return Optional.empty();
        }
        if (base.size() == 1 && base.keySet().iterator().next().isOne()) {
            return Optional.of(power(base, -1));
        }
        Optional<Expression<E>> root = base.keySet().stream()
            .flatMap(m -> m.factors().entrySet().stream())
            .filter(f -> f.getValue() == 1 && radicand(f.getKey()).flatMap(this::positiveInteger).isPresent())
            .map(Map.Entry::getKey)
            .findFirst();
        if (root.isEmpty()) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> a = new LinkedHashMap<>();
        Map<Monomial<E>, E> b = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : base.entrySet()) {
            Long exponent = term.getKey().factors().get(root.get());
            if (exponent == null) {
                a.put(term.getKey(), term.getValue());
            } else if (exponent == 1) {
                b.put(term.getKey().times(Monomial.of(root.get(), -1)), term.getValue());
            } else {
                return Optional.empty();
            }
        }
        Map<Monomial<E>, E> conjugate = plus(a, negate(times(b, atom(root.get()))));
        Map<Monomial<E>, E> norm = times(base, conjugate);
        if (norm.isEmpty() || norm.keySet().stream().anyMatch(m -> m.factors().containsKey(root.get()))) {
            return Optional.empty();
        }
        return rationalizedReciprocal(norm, depth - 1).map(reciprocal -> times(conjugate, reciprocal));
    }

    /**
     * {@code n / d} as a sum: of real numbers, which can't be exactly {@code 1 / d}, with {@code d} as a factor to the
     * power {@code -1}, see {@link #power(Map, long)}.
     */
    private Map<Monomial<E>, E> fraction(BigInteger numerator, BigInteger denominator) {
        Map<Monomial<E>, E> result = constant(integer(numerator));
        return denominator.equals(BigInteger.ONE) ? result : times(result, power(constant(integer(denominator)), -1));
    }

    /**
     * {@code e} to a power with logarithms in it: {@code exp(n ln(u) + v) = uⁿ exp(v)}, for integers {@code n}, like
     * {@code exp(ln(x)) = x} and {@code exp(2 ln(x)) = x²}, and halves: {@code exp(ln(x) / 2) = √x}. Empty if there is no
     * such logarithm.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Natural_logarithm">Wikipedia: Natural logarithm</a>
     */
    private Optional<Map<Monomial<E>, E>> exponentOfLogarithms(Map<Monomial<E>, E> exponent) {
        Map<Monomial<E>, E> result = constant(one);
        Map<Monomial<E>, E> rest = new LinkedHashMap<>();
        boolean found = false;
        for (Map.Entry<Monomial<E>, E> term : exponent.entrySet()) {
            Map<Expression<E>, Long> factors = term.getKey().factors();
            if (factors.size() == 1 && factors.values().iterator().next() == 1
                && factors.keySet().iterator().next() instanceof UnaryOperation<E> ln && ln.getOperator() == LN) {
                Optional<Long> n = integer(constant(term.getValue()));
                if (n.isPresent()) {
                    result = times(result, power(sum(ln.getOperand()), n.get()));
                    found = true;
                    continue;
                }
                Optional<Long> halves = divisible ? integer(constant(MULTIPLICATION.apply(term.getValue(), integer(BigInteger.TWO)))) : Optional.empty();
                if (halves.isPresent()) {
                    result = times(result, power(root(sum(ln.getOperand())), halves.get()));
                    found = true;
                    continue;
                }
            }
            rest.put(term.getKey(), term.getValue());
        }
        if (!found) {
            return Optional.empty();
        }
        if (!rest.isEmpty()) {
            // simplified itself, like exp(ln(3) + i π) = 3 exp(i π) = -3
            result = times(result, sum(new UnaryOperation<>(EXP, expression(rest))));
        }
        return Optional.of(result);
    }

    private static final Set<AlgebraicUnaryOperator> INVERSE = Set.of(ASIN, ACOS, ATAN);

    /**
     * The constant {@code π} of the structure, if it has one.
     */
    /**
     * Whether the expression is a number without variables, of which the approximation is a negative real number, like
     * {@code 1 - √2}.
     */
    /**
     * The sign of the expression, if it has no variables, and its approximation is a real number that is not close to
     * zero: how close is our choice.
     */
    private Optional<Integer> realSign(Expression<E> expression) {
        if (contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return Optional.empty();
        }
        Optional<ComplexNumber> approximation = approximation(expression);
        if (approximation.isEmpty() || approximation.get().getImaginary().doubleValue() != 0) {
            return Optional.empty();
        }
        double value = approximation.get().getReal().doubleValue();
        return Math.abs(value) > 1e-9 && Double.isFinite(value) ? Optional.of(value > 0 ? 1 : -1) : Optional.empty();
    }

    private boolean negativeReal(Expression<E> expression) {
        if (contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
            return false;
        }
        Optional<ComplexNumber> approximation = approximation(expression);
        return approximation.isPresent() && approximation.get().getImaginary().doubleValue() == 0 && approximation.get().getReal().doubleValue() < -1e-12;
    }

    /**
     * The imaginary unit {@code i}, if the structure is one of complex numbers (that are not real ones).
     */
    @SuppressWarnings("unchecked")
    private Optional<E> imaginaryUnit() {
        return structure instanceof AbstractComplexNumbers<?, ?, ?, ?> complexNumbers && !(structure instanceof ScalarField<?, ?>)
            ? Optional.of((E) complexNumbers.i()) : Optional.empty();
    }

    private Optional<Expression<E>> pi() {
        return structure.getConstant("pi").map(value -> new Variable<>("pi", () -> value));
    }

    /**
     * The inverse trigonometric functions of the values that {@link #exactValue} has: {@code asin(1 / 2) = π / 6},
     * {@code acos(-1) = π}, {@code atan(√3) = π / 3}. Their values are of {@code asin} and {@code atan} from
     * {@code -π / 2} to {@code π / 2}, and of {@code acos} from {@code 0} to {@code π}, see
     * <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Principal_values">Principal values</a>.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions">Wikipedia: Inverse trigonometric functions</a>
     */
    private Optional<Map<Monomial<E>, E>> inverse(AlgebraicUnaryOperator operator, Map<Monomial<E>, E> argument) {
        if (contains(expression(argument), variable -> structure.getConstant(variable.getName()).isEmpty())) {
            return Optional.empty();
        }
        Optional<Expression<E>> pi = pi();
        if (pi.isEmpty()) {
            return Optional.empty();
        }
        int max = operator == ATAN ? 5 : 6;
        for (int m = -max; m <= max; m++) {
            Optional<Map<Monomial<E>, E>> value = exactValue(operator == ATAN ? TAN : SIN, m);
            if (value.isPresent() && value.get().equals(argument)) {
                // acos(v) = π / 2 - asin(v)
                int twelfths = operator == ACOS ? 6 - m : m;
                return Optional.of(times(fraction(BigInteger.valueOf(twelfths), BigInteger.valueOf(12)), atom(pi.get())));
            }
        }
        return Optional.empty();
    }

    /**
     * The functions that are {@link #trigonometric even or odd}.
     */
    private static final Set<AlgebraicUnaryOperator> SYMMETRIC = Set.of(SIN, COS, TAN, COT, SINH, COSH, ASIN, ATAN);

    /**
     * The functions of which the period is {@code 2π}, or, if they are in {@link #HALF_PERIOD} too, {@code π}.
     */
    private static final Set<AlgebraicUnaryOperator> PERIODIC = Set.of(SIN, COS, TAN, COT);

    private static final Set<AlgebraicUnaryOperator> HALF_PERIOD = Set.of(TAN, COT);

    /**
     * A trigonometric (or hyperbolic) function of a sum, if more can be said about it:
     * <ul>
     *     <li>its value, if the sum is a multiple of {@code π / 12}, and it has one: {@code sin(π / 6) = 1 / 2},
     *     {@code cos(3 π / 4) = -√2 / 2}, {@code tan(π / 12) = 2 - √3},</li>
     *     <li>a multiple of the period taken from it, so that the multiple of {@code π} in it is more than minus half
     *     a period, and at most half a period: {@code sin(x + 2 π) = sin(x)}, {@code tan(x + π) = tan(x)},</li>
     *     <li>a multiple of {@code π / 2} taken from it: {@code sin(x + π) = -sin(x)}, {@code sin(x + π / 2) = cos(x)},
     *     {@code tan(x + π / 2) = -cot(x)},</li>
     *     <li>the minus sign taken from it, if its first term, as written, has one: of the odd functions,
     *     {@code sin(-x) = -sin(x)}, and of the even ones {@code cos(-x) = cos(x)}. So {@code sin(π - x) = sin(x)}.</li>
     * </ul>
     * That the first term is not negative is our choice, to have only one form of a function of {@code u} and of
     * {@code -u}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Trigonometric_functions#Simple_algebraic_values">Wikipedia: Trigonometric functions, Simple algebraic values</a>
     * @see <a href="https://en.wikipedia.org/wiki/Exact_trigonometric_values#Common_angles">Wikipedia: Exact trigonometric values, Common angles</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_trigonometric_identities#Shifts_and_periodicity">Wikipedia: List of trigonometric identities, Shifts and periodicity</a>
     * @see <a href="https://en.wikipedia.org/wiki/Even_and_odd_functions">Wikipedia: Even and odd functions</a>
     */
    private Optional<Map<Monomial<E>, E>> trigonometric(AlgebraicUnaryOperator operator, Map<Monomial<E>, E> argument) {
        boolean odd = operator != COS && operator != COSH;
        Map<Monomial<E>, E> rest = new LinkedHashMap<>(argument);
        // the multiple of π, as numerator and denominator
        BigInteger[] multiple = {BigInteger.ZERO, BigInteger.ONE};
        Expression<E> pi = null;
        if (PERIODIC.contains(operator)) {
            for (Map.Entry<Monomial<E>, E> term : argument.entrySet()) {
                Optional<Expression<E>> constant = pi(term.getKey());
                Optional<BigInteger[]> m = constant.flatMap(c -> rational(term.getKey().times(Monomial.of(c, -1)), term.getValue()));
                if (m.isPresent()) {
                    pi = constant.get();
                    multiple = m.get();
                    rest.remove(term.getKey());
                    break;
                }
            }
        }
        boolean minus = false;
        if (negatable && leadingNegative(rest)) {
            rest = negate(rest);
            multiple = new BigInteger[]{multiple[0].negate(), multiple[1]};
            minus = odd;
        }
        if (pi == null && !(rest.isEmpty() && PERIODIC.contains(operator))) {
            if (!minus && rest.equals(argument)) {
                return Optional.empty();
            }
            Map<Monomial<E>, E> result = atom(new UnaryOperation<>(operator, expression(rest)));
            return Optional.of(minus ? negate(result) : result);
        }
        // reduced to more than minus half a period, and at most half a period
        BigInteger period = BigInteger.valueOf(HALF_PERIOD.contains(operator) ? 1 : 2);
        BigInteger numerator = multiple[0];
        BigInteger denominator = multiple[1];
        // the number of periods: ⌈(n / d - p / 2) / p⌉ = -⌊-(2 n - p d) / (2 p d)⌋
        BigInteger shifts = IntegerUtils.floorDiv(period.multiply(denominator).subtract(numerator.multiply(BigInteger.TWO)),
            period.multiply(denominator).multiply(BigInteger.TWO)).negate();
        BigInteger reduced = numerator.subtract(shifts.multiply(period).multiply(denominator));
        if (rest.isEmpty() && reduced.signum() < 0) {
            // like cos(-π / 5) = cos(π / 5)
            reduced = reduced.negate();
            minus ^= odd;
        }
        Map<Monomial<E>, E> multipleOfPi = pi == null ? constant(zero) : times(fraction(reduced, denominator), atom(pi));
        Map<Monomial<E>, E> result;
        if (rest.isEmpty()) {
            Optional<Map<Monomial<E>, E>> value = BigInteger.valueOf(12).mod(denominator).signum() == 0
                ? exactValue(operator, reduced.multiply(BigInteger.valueOf(12)).divide(denominator).intValueExact())
                : Optional.empty();
            result = value.orElseGet(() -> atom(new UnaryOperation<>(operator, expression(multipleOfPi))));
        } else if (BigInteger.TWO.mod(denominator).signum() == 0) {
            result = shifted(operator, reduced.multiply(BigInteger.TWO).divide(denominator).intValueExact(), expression(rest));
        } else {
            result = atom(new UnaryOperation<>(operator, expression(plus(rest, multipleOfPi))));
        }
        return Optional.of(minus ? negate(result) : result);
    }

    /**
     * The function of {@code u + h π / 2}, as a function of {@code u}.
     */
    private Map<Monomial<E>, E> shifted(AlgebraicUnaryOperator operator, int h, Expression<E> u) {
        if (h == 0) {
            return atom(new UnaryOperation<>(operator, u));
        }
        if (operator == TAN || operator == COT) {
            // h is 1: tan(u + π / 2) = -cot(u), cot(u + π / 2) = -tan(u)
            return negate(atom(new UnaryOperation<>(operator == TAN ? COT : TAN, u)));
        }
        // sin(u + h π / 2) is sin(u), cos(u), -sin(u), -cos(u), for h = 0, 1, 2, 3 (or -1)
        int quarter = Math.floorMod(h + (operator == COS ? 1 : 0), 4);
        Map<Monomial<E>, E> result = atom(new UnaryOperation<>(quarter % 2 == 0 ? SIN : COS, u));
        return quarter >= 2 ? negate(result) : result;
    }

    /**
     * The value of the function of {@code m π / 12}, with {@code m} more than minus half a period, and at most half a
     * period, if it has one, and it is one of the known values.
     */
    private Optional<Map<Monomial<E>, E>> exactValue(AlgebraicUnaryOperator operator, int m) {
        if (operator == COS) {
            // cos(θ) = sin(π / 2 - θ)
            int shifted = 6 - m;
            return exactValue(SIN, shifted > 12 ? shifted - 24 : shifted);
        }
        if (operator == COT) {
            // cot(θ) = tan(π / 2 - θ)
            int shifted = 6 - m;
            return exactValue(TAN, shifted > 6 ? shifted - 12 : shifted);
        }
        if (m < 0) {
            return exactValue(operator, -m).map(this::negate);
        }
        if (operator == SIN && m > 6) {
            return exactValue(SIN, 12 - m);
        }
        Map<Monomial<E>, E> root2 = root(constant(integer(BigInteger.TWO)));
        Map<Monomial<E>, E> root3 = root(constant(integer(BigInteger.valueOf(3))));
        Map<Monomial<E>, E> root6 = root(constant(integer(BigInteger.valueOf(6))));
        Map<Monomial<E>, E> quarter = fraction(BigInteger.ONE, BigInteger.valueOf(4));
        Map<Monomial<E>, E> half = fraction(BigInteger.ONE, BigInteger.TWO);
        if (operator == SIN) {
            return Optional.of(switch (m) {
                case 0 -> constant(zero);
                case 1 -> times(plus(root6, negate(root2)), quarter);
                case 2 -> half;
                case 3 -> times(root2, half);
                case 4 -> times(root3, half);
                case 5 -> times(plus(root6, root2), quarter);
                default -> constant(one);
            });
        }
        // tan
        return switch (m) {
            case 0 -> Optional.of(constant(zero));
            case 1 -> Optional.of(plus(constant(integer(BigInteger.TWO)), negate(root3)));
            case 2 -> Optional.of(times(root3, fraction(BigInteger.ONE, BigInteger.valueOf(3))));
            case 3 -> Optional.of(constant(one));
            case 4 -> Optional.of(root3);
            case 5 -> Optional.of(plus(constant(integer(BigInteger.TWO)), root3));
            default -> Optional.empty();
        };
    }

    /**
     * The factor that is {@code π} in a monomial, if it is one of its factors, to the power {@code 1}.
     */
    private Optional<Expression<E>> pi(Monomial<E> monomial) {
        return monomial.factors().entrySet().stream()
            .filter(f -> f.getValue() == 1 && f.getKey() instanceof Variable<E> variable
                && Set.of("pi", "π", "𝜋").contains(variable.getName()) && structure.getConstant(variable.getName()).isPresent())
            .map(Map.Entry::getKey)
            .findFirst();
    }

    /**
     * A term that is a number, as a fraction of integers, if it is one: its coefficient times the numbers that are its
     * factors (like {@code 3⁻¹} of real numbers).
     */
    private Optional<BigInteger[]> rational(Monomial<E> monomial, E coefficient) {
        Optional<BigInteger[]> result = rational(coefficient);
        if (result.isEmpty()) {
            return result;
        }
        BigInteger numerator = result.get()[0];
        BigInteger denominator = result.get()[1];
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            if (!(factor.getKey() instanceof Value<E> value) || Math.abs(factor.getValue()) > MAX_EXPONENT) {
                return Optional.empty();
            }
            Optional<BigInteger[]> r = rational(value.getValue());
            if (r.isEmpty() || r.get()[0].signum() == 0) {
                return Optional.empty();
            }
            int n = (int) Math.abs(factor.getValue());
            BigInteger[] power = {r.get()[0].pow(n), r.get()[1].pow(n)};
            if (factor.getValue() < 0) {
                power = new BigInteger[]{power[1], power[0]};
            }
            numerator = numerator.multiply(power[0]);
            denominator = denominator.multiply(power[1]);
        }
        if (denominator.signum() < 0) {
            numerator = numerator.negate();
            denominator = denominator.negate();
        }
        BigInteger gcd = numerator.gcd(denominator);
        return Optional.of(new BigInteger[]{numerator.divide(gcd), denominator.divide(gcd)});
    }

    /**
     * Whether the sum, in the order of its terms in which it is {@link #expression(Map) written}, starts with a minus
     * sign (even if it is written with another term first).
     */
    private boolean leadingNegative(Map<Monomial<E>, E> sum) {
        if (sum.isEmpty()) {
            return false;
        }
        Expression<E> first = expression(sum, false);
        while (first instanceof BinaryOperation<E> binary && (binary.getOperator() == ADDITION || binary.getOperator() == SUBTRACTION)) {
            first = binary.getLeft();
        }
        return (first instanceof UnaryOperation<E> unary && unary.getOperator() == NEGATION)
            || (first instanceof Value<E> value && isNegative(value.getValue()));
    }

    /**
     * The number of halves the sum is, if it is a number that is a whole number of halves.
     */
    private Optional<Long> halves(Map<Monomial<E>, E> sum) {
        return divisible ? integer(times(sum, constant(integer(BigInteger.TWO)))) : Optional.empty();
    }

    /**
     * The exponents of the trigonometric functions of the same argument in a term, as powers of {@code sin} and
     * {@code cos}: {@code tan = sin / cos}, {@code cot = cos / sin}.
     */
    private static final class Angle {
        long sin;
        long cos;
        long tan;
        long cot;
    }

    /**
     * The sum with in each term the trigonometric functions of the same argument written in one way:
     * <ul>
     *     <li>{@code sin / cos} as {@code tan}, and {@code cos / sin} as {@code cot}, so {@code tan(x) cos(x) = sin(x)},
     *     and {@code 1 / tan(x) = cot(x)},</li>
     *     <li>if {@code doubling}, {@code sinᵏ(u) cosᵏ(u)} as {@code sinᵏ(2 u) / 2ᵏ}, so
     *     {@code 2 sin(x) cos(x) = sin(2 x)}. That is done only when the sum is {@link #written(Map) written}, unless
     *     it is {@link #trigExpand expanded}, so that {@link #pythagoras} still sees the squares in
     *     {@code sin⁴x + sin²x cos²x}.</li>
     * </ul>
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_trigonometric_identities#Double-angle_formulae">Wikipedia: List of trigonometric identities, Double-angle formulae</a>
     */
    private Map<Monomial<E>, E> trigonometricFactors(Map<Monomial<E>, E> sum, boolean doubling) {
        if (!collect || !divisible) {
            return sum;
        }
        Map<Monomial<E>, E> result = null;
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Optional<Map<Monomial<E>, E>> written = trigonometricFactors(term.getKey(), term.getValue(), doubling);
            if (written.isPresent() && result == null) {
                result = new LinkedHashMap<>();
                for (Map.Entry<Monomial<E>, E> before : sum.entrySet()) {
                    if (before.getKey().equals(term.getKey())) {
                        break;
                    }
                    add(result, before.getKey(), before.getValue());
                }
            }
            if (result != null) {
                Map<Monomial<E>, E> r = result;
                written.orElseGet(() -> {
                    Map<Monomial<E>, E> t = new LinkedHashMap<>();
                    t.put(term.getKey(), term.getValue());
                    return t;
                }).forEach((m, c) -> add(r, m, c));
            }
        }
        if (result == null) {
            return sum;
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    private Optional<Map<Monomial<E>, E>> trigonometricFactors(Monomial<E> monomial, E coefficient, boolean doubling) {
        Map<Expression<E>, Angle> angles = new LinkedHashMap<>();
        Map<Expression<E>, Long> rest = new LinkedHashMap<>();
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            if (factor.getKey() instanceof UnaryOperation<E> unary
                && Set.of(SIN, COS, TAN, COT).contains(unary.getOperator())) {
                Angle angle = angles.computeIfAbsent(unary.getOperand(), k -> new Angle());
                long e = factor.getValue();
                if (unary.getOperator() == SIN) {
                    angle.sin += e;
                } else if (unary.getOperator() == COS) {
                    angle.cos += e;
                } else if (unary.getOperator() == TAN) {
                    angle.tan += e;
                } else {
                    angle.cot += e;
                }
            } else {
                rest.put(factor.getKey(), factor.getValue());
            }
        }
        boolean changed = false;
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        result.put(new Monomial<>(Collections.unmodifiableMap(rest)), coefficient);
        for (Map.Entry<Expression<E>, Angle> entry : angles.entrySet()) {
            Angle angle = entry.getValue();
            long sin = angle.sin + angle.tan - angle.cot;
            long cos = angle.cos - angle.tan + angle.cot;
            long tan = 0;
            if (sin > 0 && cos < 0) {
                tan = Math.min(sin, -cos);
            } else if (sin < 0 && cos > 0) {
                tan = -Math.min(-sin, cos);
            }
            sin -= tan;
            cos += tan;
            long doubled = doubling && sin > 0 && sin == cos ? sin : 0;
            changed |= doubled > 0 || (angle.tan != 0 && angle.cot != 0) || angle.tan < 0 || angle.cot < 0
                || sin != angle.sin || cos != angle.cos || tan != angle.tan - angle.cot;
            Expression<E> u = entry.getKey();
            Map<Monomial<E>, E> factors;
            if (doubled > 0) {
                Map<Monomial<E>, E> twice = sum(new UnaryOperation<>(SIN, expression(times(constant(integer(BigInteger.TWO)), sum(u)))));
                factors = times(power(twice, doubled), fraction(BigInteger.ONE, BigInteger.TWO.pow((int) doubled)));
            } else {
                factors = new LinkedHashMap<>();
                Map<Expression<E>, Long> f = new LinkedHashMap<>();
                if (sin != 0) {
                    f.put(new UnaryOperation<>(SIN, u), sin);
                }
                if (cos != 0) {
                    f.put(new UnaryOperation<>(COS, u), cos);
                }
                if (tan != 0) {
                    f.put(new UnaryOperation<>(tan > 0 ? TAN : COT, u), Math.abs(tan));
                }
                factors.put(new Monomial<>(Collections.unmodifiableMap(f)), one);
            }
            result = product(result, factors);
        }
        return changed ? Optional.of(result) : Optional.empty();
    }

    /**
     * The product of two sums, with its terms multiplied, but not {@link #trigonometricFactors written again}.
     */
    private Map<Monomial<E>, E> product(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> left : a.entrySet()) {
            for (Map.Entry<Monomial<E>, E> right : b.entrySet()) {
                multiply(result, left, right);
            }
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * The sum, with its sines and cosines expanded, see {@link #trigExpand}.
     */
    private Map<Monomial<E>, E> trigExpanded(Map<Monomial<E>, E> sum) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Monomial<E>, E> product = constant(term.getValue());
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                Map<Monomial<E>, E> f;
                if (factor.getValue() > 0 && factor.getKey() instanceof UnaryOperation<E> unary
                    && (unary.getOperator() == SIN || unary.getOperator() == COS)) {
                    f = power(expanded(trigExpanded(unary.getOperator(), sum(unary.getOperand()))), factor.getValue());
                } else if (factor.getKey() instanceof UnaryOperation<E> unary && unary.getOperator() == TAN && divisible
                    && !trigExpanded(SIN, sum(unary.getOperand())).equals(sum(new UnaryOperation<>(SIN, unary.getOperand())))) {
                    // tan(u) = sin(u) / cos(u), if those are expanded
                    Map<Monomial<E>, E> u = sum(unary.getOperand());
                    f = power(times(expanded(trigExpanded(SIN, u)), power(expanded(trigExpanded(COS, u)), -1)), factor.getValue());
                } else {
                    f = new LinkedHashMap<>();
                    f.put(Monomial.of(factor.getKey(), factor.getValue()), one);
                }
                product = expanded(times(product, f));
            }
            result = plus(result, product);
        }
        return result;
    }

    /**
     * {@code sin(u)} or {@code cos(u)}, expanded, see {@link #trigExpand}.
     */
    private Map<Monomial<E>, E> trigExpanded(AlgebraicUnaryOperator operator, Map<Monomial<E>, E> u) {
        if (u.size() > 1) {
            Map.Entry<Monomial<E>, E> first = u.entrySet().iterator().next();
            Map<Monomial<E>, E> a = new LinkedHashMap<>();
            a.put(first.getKey(), first.getValue());
            Map<Monomial<E>, E> b = new LinkedHashMap<>(u);
            b.remove(first.getKey());
            return angleSum(operator, a, b);
        }
        if (u.size() == 1) {
            Map.Entry<Monomial<E>, E> term = u.entrySet().iterator().next();
            Optional<Long> n = integer(constant(term.getValue()));
            if (n.isPresent() && n.get() < 0) {
                // sin(-u) = -sin(u), cos(-u) = cos(u)
                Map<Monomial<E>, E> positive = trigExpanded(operator, negate(u));
                return operator == SIN ? negate(positive) : positive;
            }
            if (n.isPresent() && n.get() > 1 && n.get() <= MAX_TRIG_EXPAND && !term.getKey().isOne()) {
                Map<Monomial<E>, E> a = new LinkedHashMap<>();
                a.put(term.getKey(), one);
                Map<Monomial<E>, E> b = new LinkedHashMap<>();
                b.put(term.getKey(), integer(BigInteger.valueOf(n.get() - 1)));
                return angleSum(operator, a, b);
            }
        }
        return sum(new UnaryOperation<>(operator, expression(u)));
    }

    /**
     * {@code sin(a + b) = sin(a) cos(b) + cos(a) sin(b)} and {@code cos(a + b) = cos(a) cos(b) - sin(a) sin(b)}, each
     * of them expanded.
     */
    private Map<Monomial<E>, E> angleSum(AlgebraicUnaryOperator operator, Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Map<Monomial<E>, E> sinA = trigExpanded(SIN, a);
        Map<Monomial<E>, E> cosA = trigExpanded(COS, a);
        Map<Monomial<E>, E> sinB = trigExpanded(SIN, b);
        Map<Monomial<E>, E> cosB = trigExpanded(COS, b);
        return operator == SIN
            ? plus(expanded(times(sinA, cosB)), expanded(times(cosA, sinB)))
            : plus(expanded(times(cosA, cosB)), negate(expanded(times(sinA, sinB))));
    }

    /**
     * The sum, with the products and powers of sines and cosines in its terms reduced, see {@link #trigReduce}.
     */
    private Map<Monomial<E>, E> trigReduced(Map<Monomial<E>, E> sum) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            List<UnaryOperation<E>> trigonometric = new ArrayList<>();
            List<UnaryOperation<E>> hyperbolic = new ArrayList<>();
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getValue() > 0 && factor.getValue() <= MAX_EXPONENT && factor.getKey() instanceof UnaryOperation<E> unary
                    && (TRIGONOMETRIC.contains(unary.getOperator()) || HYPERBOLIC.contains(unary.getOperator()))) {
                    for (long i = 0; i < factor.getValue(); i++) {
                        (TRIGONOMETRIC.contains(unary.getOperator()) ? trigonometric : hyperbolic).add(unary);
                    }
                } else {
                    rest.put(factor.getKey(), factor.getValue());
                }
            }
            Map<Monomial<E>, E> r = new LinkedHashMap<>();
            r.put(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
            result = plus(result, times(r, times(productsToSums(trigonometric, TRIGONOMETRIC), productsToSums(hyperbolic, HYPERBOLIC))));
        }
        return result;
    }

    private static final Set<AlgebraicUnaryOperator> TRIGONOMETRIC = Set.of(SIN, COS);
    private static final Set<AlgebraicUnaryOperator> HYPERBOLIC = Set.of(SINH, COSH);

    /**
     * The product of sines and cosines, or of hyperbolic sines and cosines, as a sum of terms with at most one each.
     */
    private Map<Monomial<E>, E> productsToSums(List<UnaryOperation<E>> factors, Set<AlgebraicUnaryOperator> family) {
        Map<Monomial<E>, E> reduced = constant(one);
        for (UnaryOperation<E> f : factors) {
            Map<Monomial<E>, E> next = new LinkedHashMap<>();
            for (Map.Entry<Monomial<E>, E> t : reduced.entrySet()) {
                Optional<Expression<E>> g = t.getKey().factors().keySet().stream()
                    .filter(e -> e instanceof UnaryOperation<E> unary && family.contains(unary.getOperator()))
                    .findFirst();
                Map<Monomial<E>, E> single = new LinkedHashMap<>();
                single.put(g.map(e -> t.getKey().times(Monomial.of(e, -1))).orElse(t.getKey()), t.getValue());
                Map<Monomial<E>, E> product = g.isPresent()
                    ? productToSum((UnaryOperation<E>) g.get(), f)
                    : atom(f);
                next = plus(next, times(single, product));
            }
            reduced = next;
        }
        return reduced;
    }

    /**
     * The product of two sines or cosines as a sum, see {@link #trigReduce}.
     */
    private Map<Monomial<E>, E> productToSum(UnaryOperation<E> f, UnaryOperation<E> g) {
        Map<Monomial<E>, E> a = sum(f.getOperand());
        Map<Monomial<E>, E> b = sum(g.getOperand());
        Expression<E> sum = expression(plus(a, b));
        Expression<E> difference = expression(plus(a, negate(b)));
        Map<Monomial<E>, E> result;
        if (HYPERBOLIC.contains(f.getOperator())) {
            // sinh(a) sinh(b) = (cosh(a + b) - cosh(a - b)) / 2, cosh(a) cosh(b) = (cosh(a + b) + cosh(a - b)) / 2,
            // sinh(a) cosh(b) = (sinh(a + b) + sinh(a - b)) / 2, and cosh(a) sinh(b) = (sinh(a + b) - sinh(a - b)) / 2
            if (f.getOperator() == g.getOperator()) {
                Map<Monomial<E>, E> coshDifference = sum(new UnaryOperation<>(COSH, difference));
                result = plus(sum(new UnaryOperation<>(COSH, sum)), f.getOperator() == SINH ? negate(coshDifference) : coshDifference);
            } else {
                Map<Monomial<E>, E> sinhDifference = sum(new UnaryOperation<>(SINH, difference));
                result = plus(sum(new UnaryOperation<>(SINH, sum)), f.getOperator() == SINH ? sinhDifference : negate(sinhDifference));
            }
        } else if (f.getOperator() == SIN && g.getOperator() == SIN) {
            result = plus(sum(new UnaryOperation<>(COS, difference)), negate(sum(new UnaryOperation<>(COS, sum))));
        } else if (f.getOperator() == COS && g.getOperator() == COS) {
            result = plus(sum(new UnaryOperation<>(COS, difference)), sum(new UnaryOperation<>(COS, sum)));
        } else {
            // sin(a) cos(b) = (sin(a + b) + sin(a - b)) / 2, and cos(a) sin(b) = (sin(a + b) - sin(a - b)) / 2
            Map<Monomial<E>, E> sinDifference = sum(new UnaryOperation<>(SIN, difference));
            result = plus(sum(new UnaryOperation<>(SIN, sum)), f.getOperator() == SIN ? sinDifference : negate(sinDifference));
        }
        return times(result, fraction(BigInteger.ONE, BigInteger.TWO));
    }

    /**
     * The sum with, by {@code sin²u + cos²u = 1}, the squares of the cosines replaced by {@code 1 - sin²u}, or those of
     * the sines by {@code 1 - cos²u}, if that is simpler: of a lower degree in sines and cosines, or with fewer terms.
     * So {@code sin⁴x - cos⁴x}, which is {@code (sin²x - cos²x) (sin²x + cos²x)}, is {@code 2 sin²x - 1}, and
     * {@code sin⁴x + 2 sin²x cos²x + cos⁴x} is {@code 1}. What is simpler is our choice.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pythagorean_trigonometric_identity">Wikipedia: Pythagorean trigonometric identity</a>
     */
    private Map<Monomial<E>, E> reducedSquares(Map<Monomial<E>, E> sum) {
        if (!negatable || sum.size() < 2) {
            return sum;
        }
        Map<Monomial<E>, E> best = sum;
        for (AlgebraicUnaryOperator squared : List.of(COS, SIN)) {
            Map<Monomial<E>, E> candidate = squaresReplaced(sum, squared, squared == COS ? SIN : COS);
            if (candidate != null && simpler(candidate, best)) {
                best = candidate;
            }
        }
        return best;
    }

    /**
     * The sum with each {@code f(u)ᵏ}, for {@code k ≥ 2}, replaced by {@code f(u)ᵏ ᵐᵒᵈ ² (1 - g(u)²)ᵏ ᐟ ²}, multiplied out,
     * or {@code null} if there is nothing to replace.
     */
    private Map<Monomial<E>, E> squaresReplaced(Map<Monomial<E>, E> sum, AlgebraicUnaryOperator f, AlgebraicUnaryOperator g) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        boolean replaced = false;
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            Map<Monomial<E>, E> product = null;
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getValue() >= 2 && factor.getValue() <= MAX_EXPONENT && factor.getKey() instanceof UnaryOperation<E> unary && unary.getOperator() == f) {
                    replaced = true;
                    if (factor.getValue() % 2 == 1) {
                        rest.put(factor.getKey(), 1L);
                    }
                    // 1 - g(u)²
                    Map<Monomial<E>, E> oneMinus = new LinkedHashMap<>();
                    oneMinus.put(Monomial.one(), one);
                    oneMinus.put(Monomial.of(new UnaryOperation<>(g, unary.getOperand()), 2), NEGATION.apply(one));
                    for (long i = 0; i < factor.getValue() / 2; i++) {
                        product = product == null ? oneMinus : multiplied(product, oneMinus);
                    }
                } else {
                    rest.put(factor.getKey(), factor.getValue());
                }
            }
            Map<Monomial<E>, E> t = new LinkedHashMap<>();
            t.put(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
            if (product != null) {
                t = multiplied(t, product);
            }
            t.forEach((monomial, coefficient) -> add(result, monomial, coefficient));
        }
        result.values().removeIf(this::isZero);
        return replaced ? result : null;
    }

    /**
     * The product of two sums, multiplied out, without more.
     */
    private Map<Monomial<E>, E> multiplied(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> left : a.entrySet()) {
            for (Map.Entry<Monomial<E>, E> right : b.entrySet()) {
                multiply(result, left, right);
            }
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * Whether a sum is simpler than another: of a lower degree in sines and cosines, or of the same, with fewer terms.
     */
    private boolean simpler(Map<Monomial<E>, E> a, Map<Monomial<E>, E> b) {
        long degreeA = trigonometricDegree(a);
        long degreeB = trigonometricDegree(b);
        return degreeA < degreeB || (degreeA == degreeB && a.size() < b.size());
    }

    private long trigonometricDegree(Map<Monomial<E>, E> sum) {
        return sum.keySet().stream()
            .mapToLong(m -> m.factors().entrySet().stream()
                .filter(f -> f.getKey() instanceof UnaryOperation<E> unary && (unary.getOperator() == SIN || unary.getOperator() == COS))
                .mapToLong(f -> Math.abs(f.getValue()))
                .sum())
            .max()
            .orElse(0);
    }

    /**
     * {@code cos²u - sin²u = cos(2 u)}: two terms that are the same but for those squares, and have opposite
     * coefficients, are replaced by one with {@code cos(2 u)}, unless {@link #trigExpand expanded}. And so are
     * {@code 2 cos²u - 1} and {@code 1 - 2 sin²u}: a term with the square, and one without it with minus half its
     * coefficient.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_trigonometric_identities#Double-angle_formulae">Wikipedia: List of trigonometric identities, Double-angle formulae</a>
     */
    private Map<Monomial<E>, E> doubleAngles(Map<Monomial<E>, E> sum) {
        if (!contract || !negatable || sum.size() < 2) {
            return sum;
        }
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                if (factor.getValue() == 2 && factor.getKey() instanceof UnaryOperation<E> sin && sin.getOperator() == SIN) {
                    Optional<Map<Monomial<E>, E>> halved = halfAngle(sum, term, term.getKey().times(Monomial.of(sin, -2)), sin, false);
                    if (halved.isPresent()) {
                        return doubleAngles(halved.get());
                    }
                }
                if (factor.getValue() < 2 || !(factor.getKey() instanceof UnaryOperation<E> cos) || cos.getOperator() != COS) {
                    continue;
                }
                Monomial<E> common = term.getKey().times(Monomial.of(factor.getKey(), -2));
                Optional<Map<Monomial<E>, E>> halved = halfAngle(sum, term, common, cos, true);
                if (halved.isPresent()) {
                    return doubleAngles(halved.get());
                }
                Monomial<E> other = common.times(Monomial.of(new UnaryOperation<>(SIN, cos.getOperand()), 2));
                E coefficient = sum.get(other);
                if (coefficient != null && coefficient.equals(NEGATION.apply(term.getValue()))) {
                    Map<Monomial<E>, E> result = new LinkedHashMap<>(sum);
                    result.remove(term.getKey());
                    result.remove(other);
                    Map<Monomial<E>, E> doubled = sum(new UnaryOperation<>(COS, expression(times(constant(integer(BigInteger.TWO)), sum(cos.getOperand())))));
                    Map<Monomial<E>, E> c = new LinkedHashMap<>();
                    c.put(common, term.getValue());
                    // there may be more
                    return doubleAngles(plus(result, times(c, doubled)));
                }
            }
        }
        return sum;
    }

    /**
     * {@code c cos²u - c / 2 = (c / 2) cos(2 u)}, and {@code c sin²u - c / 2 = -(c / 2) cos(2 u)}: the sum with the term
     * with the square, and the one with its common factors and minus half its coefficient, replaced, if it has that.
     */
    private Optional<Map<Monomial<E>, E>> halfAngle(Map<Monomial<E>, E> sum, Map.Entry<Monomial<E>, E> term, Monomial<E> common, UnaryOperation<E> f, boolean cosine) {
        if (!divisible) {
            return Optional.empty();
        }
        E half = DIVISION.apply(term.getValue(), integer(BigInteger.TWO));
        E coefficient = sum.get(common);
        if (coefficient == null || !coefficient.equals(NEGATION.apply(half))) {
            return Optional.empty();
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>(sum);
        result.remove(term.getKey());
        result.remove(common);
        Map<Monomial<E>, E> doubled = sum(new UnaryOperation<>(COS, expression(times(constant(integer(BigInteger.TWO)), sum(f.getOperand())))));
        Map<Monomial<E>, E> c = new LinkedHashMap<>();
        c.put(common, cosine ? half : NEGATION.apply(half));
        return Optional.of(plus(result, times(c, doubled)));
    }

    /**
     * Whether the sum is a number: its terms are numbers times square roots of numbers, like {@code 1 + √2}, without
     * variables or constants like {@code π}. Products of those are multiplied out, see {@link #times}.
     */
    private boolean isNumber(Map<Monomial<E>, E> sum) {
        return sum.keySet().stream().allMatch(m -> m.factors().keySet().stream().allMatch(f ->
            f instanceof Value<E>
                || (f instanceof UnaryOperation<E> root && root.getOperator() == SQRT && !contains(root, v -> true))));
    }

    /**
     * The logarithm of a sum, if more can be said about it: {@code ln(1) = 0}, {@code ln(1 / a) = -ln(a)} of an integer
     * {@code a > 1}, {@code ln(eᵏ u) = k + ln(u)} (as
     * {@code eᵏ} is positive), and {@code ln(√u) = ln(u) / 2}. Not {@code ln(x y) = ln(x) + ln(y)}, which is not so if
     * {@code x} and {@code y} are both negative.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Logarithm#Product,_quotient,_power,_and_root">Wikipedia: Logarithm, Product, quotient, power, and root</a>
     */
    private Optional<Map<Monomial<E>, E>> logarithm(Map<Monomial<E>, E> argument) {
        if (argument.size() != 1) {
            return Optional.empty();
        }
        Map.Entry<Monomial<E>, E> term = argument.entrySet().iterator().next();
        if (term.getKey().isOne() && isOne(term.getValue())) {
            return Optional.of(new LinkedHashMap<>());
        }
        Optional<BigInteger[]> number = rational(term.getKey(), term.getValue());
        if (number.isPresent() && number.get()[0].equals(BigInteger.ONE) && number.get()[1].compareTo(BigInteger.ONE) > 0) {
            // ln(1 / a) = -ln(a), for a > 0
            return Optional.of(negate(sum(new UnaryOperation<>(LN, new Value<>(integer(number.get()[1]))))));
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        Map<Expression<E>, Long> rest = new LinkedHashMap<>();
        boolean found = false;
        for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
            if (isE(factor.getKey())) {
                result = plus(result, constant(integer(BigInteger.valueOf(factor.getValue()))));
                found = true;
            } else {
                rest.put(factor.getKey(), factor.getValue());
            }
        }
        if (!found) {
            if (rest.size() == 1 && isOne(term.getValue()) && rest.values().iterator().next() == 1
                && rest.keySet().iterator().next() instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
                // ln(√u) = ln(u) / 2
                return Optional.of(times(sum(new UnaryOperation<>(LN, root.getOperand())), fraction(BigInteger.ONE, BigInteger.TWO)));
            }
            return Optional.empty();
        }
        Map<Monomial<E>, E> u = new LinkedHashMap<>();
        u.put(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
        return Optional.of(plus(result, sum(new UnaryOperation<>(LN, expression(u)))));
    }

    /**
     * Whether it is the constant {@code e}.
     */
    private boolean isE(Expression<E> expression) {
        return expression instanceof Variable<E> variable && variable.getName().equals("e")
            && structure.getConstant(variable.getName()).isPresent();
    }

    /**
     * The base of a factor that is a power, {@code b^u} (or, for {@code exp(u)}, {@link #euler}), and its exponent.
     */
    private record Power<E extends AlgebraicElement<E>>(Expression<E> base, Expression<E> exponent) {
    }

    /**
     * Stands for the base of {@code exp(u)}, in {@link #powers}.
     */
    private final Variable<E> euler = new Variable<>("exp", () -> {
        throw new UnsupportedOperationException("A base");
    });

    private Optional<Power<E>> power(Expression<E> factor) {
        if (factor instanceof UnaryOperation<E> unary && unary.getOperator() == EXP) {
            return Optional.of(new Power<>(euler, unary.getOperand()));
        }
        if (factor instanceof BinaryOperation<E> binary && binary.getOperator() == POWER && !(binary instanceof IntPowerOperation<E>)) {
            return Optional.of(new Power<>(binary.getLeft(), binary.getRight()));
        }
        return Optional.empty();
    }

    /**
     * The sum, with in each term the powers of the same base together, as one power of the sum of their exponents:
     * {@code exp(u) exp(v) = exp(u + v)}, {@code xᵃ xᵇ = x^(a + b)}, {@code xᵃ x = x^(a + 1)}, and
     * {@code (xᵃ)ⁿ = x^(n a)}, for integers {@code n}, and {@code e exp(x) = exp(x + 1)}. So {@code exp(x) exp(-x) = 1}. An exponent that is an integer
     * gives a power with that exponent, and one of halves a power of the square root, see {@link #power(BinaryOperation)}.
     * Numbers are not taken into powers: {@code 2 · 2ˣ} stays what it is.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation#Identities_and_properties">Wikipedia: Exponentiation, Identities and properties</a>
     */
    private Map<Monomial<E>, E> powers(Map<Monomial<E>, E> sum) {
        if (!collect || sum.keySet().stream().noneMatch(this::combinable)) {
            return sum;
        }
        Map<Monomial<E>, E> result = new LinkedHashMap<>();
        for (Map.Entry<Monomial<E>, E> term : sum.entrySet()) {
            if (!combinable(term.getKey())) {
                add(result, term.getKey(), term.getValue());
                continue;
            }
            Map<Expression<E>, Map<Monomial<E>, E>> exponents = new LinkedHashMap<>();
            Map<Expression<E>, Long> rest = new LinkedHashMap<>();
            for (Map.Entry<Expression<E>, Long> factor : term.getKey().factors().entrySet()) {
                Optional<Power<E>> power = power(factor.getKey());
                if (power.isPresent()) {
                    exponents.merge(power.get().base(), times(constant(integer(BigInteger.valueOf(factor.getValue()))), sum(power.get().exponent())), this::plus);
                } else {
                    rest.put(factor.getKey(), factor.getValue());
                }
            }
            // a factor that is the base of a power, is that to the power of its exponent
            rest.entrySet().removeIf(factor -> {
                Expression<E> base = isE(factor.getKey()) ? euler : factor.getKey();
                Map<Monomial<E>, E> exponent = exponents.get(base);
                if (exponent == null) {
                    return false;
                }
                exponents.put(base, plus(exponent, constant(integer(BigInteger.valueOf(factor.getValue())))));
                return true;
            });
            Map<Monomial<E>, E> product = new LinkedHashMap<>();
            product.put(new Monomial<>(Collections.unmodifiableMap(rest)), term.getValue());
            for (Map.Entry<Expression<E>, Map<Monomial<E>, E>> power : exponents.entrySet()) {
                Expression<E> exponent = expression(power.getValue());
                Map<Monomial<E>, E> factor = power.getKey() == euler
                    ? sum(new UnaryOperation<>(EXP, exponent))
                    : power(new BinaryOperation<>(POWER, power.getKey(), exponent));
                product = times(product, factor);
            }
            product.forEach((m, c) -> add(result, m, c));
        }
        result.values().removeIf(this::isZero);
        return result;
    }

    /**
     * Whether a term has powers that {@link #powers} puts together: two of the same base, or one with an exponent
     * other than {@code 1}, or a power and its base.
     */
    private boolean combinable(Monomial<E> monomial) {
        Set<Expression<E>> bases = new HashSet<>();
        for (Map.Entry<Expression<E>, Long> factor : monomial.factors().entrySet()) {
            Optional<Power<E>> power = power(factor.getKey());
            if (power.isPresent() && (factor.getValue() != 1 || !bases.add(power.get().base()))) {
                return true;
            }
        }
        return monomial.factors().keySet().stream().anyMatch(f -> bases.contains(f) || (isE(f) && bases.contains(euler)));
    }

    private Optional<Long> integer(Map<Monomial<E>, E> sum) {
        if (sum.isEmpty()) {
            return Optional.of(0L);
        }
        if (sum.size() == 1 && sum.keySet().iterator().next().isOne()) {
            Optional<BigInteger[]> rational = rational(sum.values().iterator().next());
            if (rational.isPresent() && rational.get()[0].mod(rational.get()[1].abs()).signum() == 0) {
                BigInteger n = rational.get()[0].divide(rational.get()[1]);
                if (n.abs().compareTo(BigInteger.valueOf(MAX_EXPONENT)) <= 0) {
                    return Optional.of(n.longValue());
                }
            }
        }
        return Optional.empty();
    }

    /**
     * The value of an expression without variables, if it can be calculated, and is {@link #acceptable}.
     */
    private Optional<E> fold(Expression<E> expression) {
        if (expression instanceof Value<E> value) {
            return Optional.of(value.getValue());
        }
        if (contains(expression, variable -> true)) {
            return Optional.empty();
        }
        try {
            if (slowRoot(expression)) {
                return Optional.empty();
            }
            E value = expression.eval();
            return acceptable(value) ? Optional.of(value) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Whether an expression without variables has a root of an algebraic number of a field of a degree larger than
     * {@link #MAX_ROOT_DEGREE}, the exact calculation of which is slow (as it needs a field of a higher degree still), so
     * that it is not {@link #fold folded}, but stays written as a root.
     */
    private boolean slowRoot(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            return slowRoot(unary.getOperand()) || (unary.getOperator() == SQRT && largeDegree(unary.getOperand()));
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if (slowRoot(binary.getLeft()) || slowRoot(binary.getRight())) {
                return true;
            }
            return binary.getOperator() == POWER && !(binary.getRight() instanceof Value<E> exponent && rational(exponent.getValue()).filter(r -> r[1].abs().equals(BigInteger.ONE)).isPresent())
                && largeDegree(binary.getLeft());
        }
        return false;
    }

    private boolean largeDegree(Expression<E> expression) {
        try {
            if (expression.eval() instanceof ComplexAlgebraicNumber number) {
                return number.getReal().getStructure().getDegree() > MAX_ROOT_DEGREE || number.getImaginary().getStructure().getDegree() > MAX_ROOT_DEGREE;
            }
        } catch (RuntimeException e) {
            // no value
        }
        return false;
    }

    /**
     * Whether a number may replace the calculation it results from: if it is {@link Uncertain#isExact() exact}, or
     * has no uncertainty, like a fraction.
     */
    private boolean acceptable(E value) {
        return !(value instanceof Uncertain uncertain) || uncertain.isExact();
    }

    /**
     * The integer in the structure.
     */
    static <E extends AlgebraicElement<E>> E integer(long value, AlgebraicStructure<E> structure) {
        return new Simplifier<>(structure).integer(BigInteger.valueOf(value));
    }

    /**
     * The zero of the structure, as an expression.
     */
    static <E extends AlgebraicElement<E>> Expression<E> zero(AlgebraicStructure<E> structure) {
        return new Value<>(new Simplifier<>(structure).zero);
    }

    /**
     * Whether the value is the zero of the structure.
     */
    static <E extends AlgebraicElement<E>> boolean isZero(E value, AlgebraicStructure<E> structure) {
        return new Simplifier<>(structure).isZero(value);
    }

    private boolean isZero(E value) {
        return zero != null && (zero.equals(value) || value.equals(zero));
    }

    private boolean isOne(E value) {
        return one != null && (one.equals(value) || value.equals(one));
    }

    /**
     * Whether it is written with a minus sign: if it is negative, or, of a complex number, if the first of its real and
     * imaginary parts that is not zero is.
     */
    private boolean isNegative(E value) {
        if (!negatable) {
            return false;
        }
        if (value instanceof AbstractComplexNumber<?, ?, ?, ?> complex) {
            return complex.getReal().isZero() ? negative(complex.getImaginary()) : negative(complex.getReal());
        }
        return negative(value);
    }

    private static boolean negative(Object value) {
        return value instanceof SignedNumber<?> signed && signed.isNegative();
    }

    /**
     * The expression with every variable with the name replaced, like {@code i} by the imaginary unit.
     *
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> substitute(Expression<E> expression, String name, Expression<E> replacement) {
        return Integrator.replace(expression, new Variable<E>(name, () -> {
            throw new UnsupportedOperationException(name);
        }), replacement);
    }

    /**
     * The sum, written as an expression: its terms by degree, highest first, and else by how they are written.
     */
    private Expression<E> expression(Map<Monomial<E>, E> sum) {
        return expression(sum, true);
    }

    /**
     * The sum, written as an expression, see {@link #expression(Map)}; if {@code positiveFirst}, with, if the first term
     * is negative, the first one that is not in front, so {@code y - x}, and not {@code -x + y}. That is how it is
     * written; which term is first in the order, decides whether {@link #leadingNegative a minus sign is taken out}.
     */
    private Expression<E> expression(Map<Monomial<E>, E> sum, boolean positiveFirst) {
        if (sum.isEmpty()) {
            return new Value<>(zero);
        }
        record Term<E extends AlgebraicElement<E>>(Monomial<E> monomial, String text, Expression<E> expression, boolean negative) {
        }
        List<Term<E>> terms = new ArrayList<>();
        // a number that is a fraction is written as one, also on its own, like 1 / 2, and not like 0.5
        boolean fractions = true;
        sum.forEach((monomial, coefficient) -> {
            boolean negative = isNegative(coefficient);
            Expression<E> expression = term(monomial, negative ? NEGATION.apply(coefficient) : coefficient, fractions);
            terms.add(new Term<>(monomial, ExpressionFormatter.unicode(term(monomial, one, false)), expression, negative));
        });
        // the factors in the order in which they are written
        List<Expression<E>> factors = sum.keySet().stream()
            .flatMap(m -> m.factors().keySet().stream())
            // not numbers, like the 3 of √3 / 3
            .filter(f -> !(f instanceof Value<E>))
            .distinct()
            .sorted(Comparator.comparingInt((Expression<E> f) -> kind(f, structure)).thenComparing(ExpressionFormatter::unicode))
            .toList();
        Comparator<Term<E>> exponents = (a, b) -> {
            for (Expression<E> factor : factors) {
                int compared = Long.compare(b.monomial().factors().getOrDefault(factor, 0L), a.monomial().factors().getOrDefault(factor, 0L));
                if (compared != 0) {
                    return compared;
                }
            }
            return 0;
        };
        // by degree, not counting factors without variables, like √2, and then like x³ + x² y + x y² + y³
        ToLongFunction<Term<E>> degree = t -> t.monomial().factors().entrySet().stream()
            .filter(f -> kind(f.getKey(), structure) > 1)
            .mapToLong(Map.Entry::getValue)
            .sum();
        terms.sort(Comparator.comparingLong((Term<E> t) -> -degree.applyAsLong(t)).thenComparing(exponents).thenComparing(Term::text));
        if (positiveFirst && terms.get(0).negative()) {
            terms.stream().filter(t -> !t.negative()).findFirst().ifPresent(positive -> {
                terms.remove(positive);
                terms.add(0, positive);
            });
        }
        Expression<E> result = null;
        for (Term<E> term : terms) {
            if (result == null) {
                result = term.negative() ? negative(term.expression()) : term.expression();
            } else {
                result = new BinaryOperation<>(term.negative() ? SUBTRACTION : ADDITION, result, term.expression());
            }
        }
        return result;
    }

    private Expression<E> negative(Expression<E> expression) {
        if (expression instanceof Value<E> value) {
            return new Value<>(NEGATION.apply(value.getValue()));
        }
        return new UnaryOperation<>(NEGATION, expression);
    }

    /**
     * A term: its coefficient, unless it is {@code 1}, times the factors with a positive exponent, divided by those with a
     * negative one. Numbers first, then constants, like {@code π}, then the other variables, then the others, each by how
     * they are written. A coefficient that is a fraction of integers, exactly, is written as one, like {@code x² / 2},
     * and not like {@code 0.5 x²}, also if the term is only a number, if {@code fractions}. So is a complex number with
     * parts that are fractions, unless the term is only a number: {@code i √3 / 2}, and not {@code 0.5i √3}.
     */
    private Expression<E> term(Monomial<E> monomial, E coefficient, boolean fractions) {
        List<Map.Entry<Expression<E>, Long>> factors = new ArrayList<>(monomial.factors().entrySet());
        factors.sort(Comparator.comparingInt((Map.Entry<Expression<E>, Long> f) -> kind(f.getKey(), structure))
            .thenComparing(f -> ExpressionFormatter.unicode(f.getKey())));
        Expression<E> denominator = null;
        Optional<RationalNumber> fraction = fraction(coefficient)
            .filter(f -> fractions || !factors.isEmpty());
        if (fraction.isPresent()) {
            coefficient = integer(fraction.get().getNumerator());
            denominator = new Value<>(integer(fraction.get().getDenominator()));
        } else if (!factors.isEmpty() && imaginaryUnit().isPresent()) {
            // a complex number with parts that are fractions, like i √3 / 2, and not 0.5i √3
            Optional<RationalNumber[]> parts = complexParts(coefficient);
            if (parts.isPresent()) {
                BigInteger lcm = lcm(parts.get()[0].getDenominator(), parts.get()[1].getDenominator());
                if (!lcm.equals(BigInteger.ONE)) {
                    E integral = ADDITION.apply(
                        integer(parts.get()[0].getNumerator().multiply(lcm.divide(parts.get()[0].getDenominator()))),
                        MULTIPLICATION.apply(integer(parts.get()[1].getNumerator().multiply(lcm.divide(parts.get()[1].getDenominator()))), imaginaryUnit().get()));
                    if (acceptable(integral)) {
                        coefficient = integral;
                        denominator = new Value<>(integer(lcm));
                    }
                }
            }
        }
        Expression<E> numerator = isOne(coefficient) && factors.stream().anyMatch(f -> f.getValue() > 0) ? null : new Value<>(coefficient);
        for (Map.Entry<Expression<E>, Long> factor : factors) {
            if (factor.getValue() > 0) {
                Expression<E> power = power(factor.getKey(), factor.getValue());
                numerator = numerator == null ? power : new BinaryOperation<>(MULTIPLICATION, numerator, power);
            } else {
                Expression<E> power = power(factor.getKey(), -factor.getValue());
                denominator = denominator == null ? power : new BinaryOperation<>(MULTIPLICATION, denominator, power);
            }
        }
        if (numerator == null) {
            numerator = new Value<>(one);
        }
        return denominator == null ? numerator : new BinaryOperation<>(DIVISION, numerator, denominator);
    }

    /**
     * In which order factors are written: numbers, then constants and their square roots (like {@code π} and
     * {@code √2}), then variables, then the rest.
     */
    private static int kind(Expression<?> factor, AlgebraicStructure<?> structure) {
        if (factor instanceof Value<?>) {
            return 0;
        }
        if (factor instanceof Variable<?> variable) {
            return structure.getConstant(variable.getName()).isPresent() ? 1 : 2;
        }
        if (factor instanceof UnaryOperation<?> root && root.getOperator() == SQRT
            && !contains(factor, variable -> structure.getConstant(variable.getName()).isEmpty())) {
            return 1;
        }
        return 3;
    }

    /**
     * {@code base^n}: a power of two elements, or else an integer power, or else repeated multiplication, like the
     * parser does, see {@link org.meeuw.math.arithmetic.ast.infix.InfixParser}.
     */
    private Expression<E> power(Expression<E> base, long n) {
        if (n == 1) {
            return base;
        }
        if (structure.getSupportedOperators().contains(POWER)) {
            return new BinaryOperation<>(POWER, base, new Value<>(integer(n)));
        }
        if (structure.getSupportedIntOperators().contains(BasicAlgebraicIntOperator.POWER)) {
            return new IntPowerOperation<>(base, new Value<>(integer(n)));
        }
        Expression<E> result = base;
        for (long i = 1; i < Math.abs(n); i++) {
            result = new BinaryOperation<>(MULTIPLICATION, result, base);
        }
        return n < 0 ? new BinaryOperation<>(DIVISION, new Value<>(one), result) : result;
    }

    private E integer(long n) {
        return integer(BigInteger.valueOf(n));
    }

    /**
     * Without the normal form: only identities, and the calculation of numbers, from the bottom up.
     */
    private Expression<E> local(Expression<E> expression) {
        Optional<E> folded = fold(expression);
        if (folded.isPresent()) {
            return new Value<>(folded.get());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            Expression<E> left = local(binary.getLeft());
            Expression<E> right = local(binary.getRight());
            AlgebraicBinaryOperator operator = binary.getOperator();
            if (operator == ADDITION && isZero(left)) {
                return right;
            }
            if ((operator == ADDITION || operator == SUBTRACTION) && isZero(right)) {
                return left;
            }
            if (operator == SUBTRACTION && zero != null && left.equals(right)) {
                return new Value<>(zero);
            }
            if (isMultiplication(operator, structure)) {
                if (isOne(left)) {
                    return right;
                }
                if (isOne(right)) {
                    return left;
                }
                if (isZero(left) || isZero(right)) {
                    return new Value<>(zero);
                }
            }
            if ((operator == DIVISION || operator == POWER) && isOne(right)) {
                return left;
            }
            if (operator == POWER && isZero(right) && one != null) {
                return new Value<>(one);
            }
            if (binary instanceof IntPowerOperation<E> power) {
                return new IntPowerOperation<>(left, right, power.getMaxExponent());
            }
            return new BinaryOperation<>(operator, left, right);
        }
        if (expression instanceof UnaryOperation<E> unary) {
            Expression<E> operand = local(unary.getOperand());
            if (unary.getOperator() == IDENTIFY) {
                return operand;
            }
            if (unary.getOperator() == NEGATION && operand instanceof UnaryOperation<E> inner && inner.getOperator() == NEGATION) {
                return inner.getOperand();
            }
            return new UnaryOperation<>(unary.getOperator(), operand);
        }
        if (expression instanceof FunctionApplication<E> application) {
            return new FunctionApplication<>(application.getFunction(), local(application.getArgument()));
        }
        if (expression instanceof ProductLog<E> productLog) {
            return new ProductLog<>(local(productLog.getBranch()), local(productLog.getArgument()));
        }
        return expression;
    }

    private boolean isZero(Expression<E> expression) {
        return expression instanceof Value<E> value && isZero(value.getValue());
    }

    private boolean isOne(Expression<E> expression) {
        return expression instanceof Value<E> value && isOne(value.getValue());
    }
}

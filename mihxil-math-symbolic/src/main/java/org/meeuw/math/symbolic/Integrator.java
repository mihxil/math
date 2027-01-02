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

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumberField;
import org.meeuw.math.abstractalgebra.polynomial.Factorization;
import org.meeuw.math.abstractalgebra.polynomial.Polynomial;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.operators.*;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.abstractalgebra.polynomial.PolynomialRing.RATIONAL_POLYNOMIALS;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.*;

/**
 * Integrates {@link Expression expressions}: finds an antiderivative, see
 * {@link #integral(Expression, String, AlgebraicStructure)}.
 *
 * @param <E> the type of the elements
 * @see <a href="https://en.wikipedia.org/wiki/Antiderivative">Wikipedia: Antiderivative</a>
 * @since 1.1
 */
public final class Integrator<E extends AlgebraicElement<E>> {

    /**
     * How often an expression is rewritten (multiplied out, or integrated by parts) before it is given up. Our choice.
     */
    private static final int MAX_DEPTH = 20;

    /**
     * Whether {@link #reciprocalSubstitution(Expression)} may be tried: not again in the integral it makes.
     */
    private boolean reciprocalSubstitution = true;

    /**
     * The name of the variable of the roots in a {@link LogarithmicSum}.
     */
    private static final String ROOT = "α";

    private final String name;
    private final Variable<E> variable;
    private final AlgebraicStructure<E> structure;
    private final Simplifier<E> simplifier;
    private final Expression<E> zero;
    private final Expression<E> one;
    private int depth = 0;

    /**
     * The integrals that were found, that are being calculated, and that could not be found, and at what depth, shared
     * with the integrators of substitutions. Remembered so that an integral that leads back to itself, like
     * {@code ∫ x² atan(x)²}, which is not elementary, fails, instead of being tried again and again, until
     * {@link #MAX_DEPTH}. Our choice.
     */
    private Memory<E> memory = new Memory<>();

    private record Key<E extends AlgebraicElement<E>>(String variable, Expression<E> expression) {
    }

    /**
     * Stands for the variable in the integrals in {@link Memory}, so that {@code ∫ f(u) du} is known as {@code ∫ f(x) dx}:
     * substitutions that lead back, like {@code u = ln(x² + 1)} and then {@code v = √(exp(u) - 1)}, which is {@code x},
     * give the same integral of another variable.
     */
    private static final String REMEMBERED = "#x";

    private static final class Memory<E extends AlgebraicElement<E>> {
        private final Map<Key<E>, Expression<E>> found = new HashMap<>();
        private final Map<Key<E>, Integer> failed = new HashMap<>();
        private final Set<Key<E>> calculating = new HashSet<>();
        private final Map<Key<E>, Optional<Expression<E>>> inverses = new HashMap<>();
        /**
         * How often an integral was found that was being calculated: failures after that may be because of it, and are
         * not remembered.
         */
        private long cycles = 0;
    }

    @SuppressWarnings("unchecked")
    private Integrator(Variable<E> variable, AlgebraicStructure<E> structure) {
        if (!(structure instanceof AdditiveMonoid<?> additive) || !(structure instanceof MultiplicativeMonoid<?> multiplicative)) {
            throw new IllegalArgumentException("Can't integrate in " + structure + ", which has no 0 and 1");
        }
        this.name = variable.getName();
        this.variable = variable;
        this.structure = structure;
        this.simplifier = new Simplifier<>(structure);
        this.zero = new Value<>((E) additive.zero());
        this.one = new Value<>((E) multiplicative.one());
    }

    /**
     * An antiderivative of the expression to the variable, like {@code Integrate} of Mathematica: an expression of which
     * the {@link Differentiator#derivative derivative} is the given one. Like there, no constant of integration is
     * added, and the logarithms have no absolute values: {@code 1 / x} gives {@code ln(x)}, which is only real for
     * positive {@code x}, but has the right derivative. Found are the integrals of
     * <ul>
     *     <li>sums, and numbers (expressions without the variable) times expressions, of which the integral is found,</li>
     *     <li>quotients of polynomials with rational coefficients, by
     *     <a href="https://en.wikipedia.org/wiki/Partial_fraction_decomposition">partial fractions</a> of the
     *     {@link Simplifier#factor factors} of the denominator, if those are of degree 1 or 2: {@code 1 / (x² - 1)} gives
     *     {@code ln(x - 1) / 2 - ln(x + 1) / 2}, and {@code 1 / (x² + 1)} gives {@code atan(x)},</li>
     *     <li>{@code u^n}, {@code e^u}, {@code a^u}, {@code ln(u)}, {@code √u}, the trigonometric and hyperbolic functions of
     *     {@code u}, and their inverses, for {@code u} linear in the variable, like {@code 2 x + 1}, or {@code k x},</li>
     *     <li>{@code sin²u} and {@code cos²u}, and other products and powers of sines and cosines, as sines and cosines
     *     of multiple angles (see {@link Simplifier#trigReduce}), like {@code cos³x},</li>
     *     <li>{@code e^u sin(v)} and {@code e^u cos(v)}, for linear {@code u} and {@code v},</li>
     *     <li>{@code √q}, {@code 1 / √q} and {@code (a x + b) / √q}, for {@code q} of degree 2 (and the last two of degree
     *     1), like {@code 1 / √(1 - x²)}, which gives {@code asin(x)},</li>
     *     <li>polynomials times {@code e^u}, {@code sin(u)}, {@code cos(u)}, {@code sinh(u)}, {@code cosh(u)}, and
     *     {@code e^u sin(v)} and {@code e^u cos(v)} (by parts, repeatedly), and times {@code ln(u)} and {@code atan(u)}
     *     (by parts, once),</li>
     *     <li>products that can be multiplied out to sums of those.</li>
     * </ul>
     *
     * @param variable  the name of the variable, like {@code x}
     * @param structure the structure of its elements, in which it must be possible to divide
     * @return the integral, simplified
     * @throws IllegalArgumentException if no integral is found, also if it isn't an elementary function, like that of
     *                                  {@code e^(x²)}
     * @see <a href="https://reference.wolfram.com/language/ref/Integrate.html">Wolfram Language: Integrate</a>
     * @see <a href="https://en.wikipedia.org/wiki/Lists_of_integrals">Wikipedia: Lists of integrals</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_rational_functions">Wikipedia: List of integrals of
     * rational functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_parts#Tabular_integration_by_parts">Wikipedia: Integration
     * by parts, Tabular integration by parts</a>
     * @see <a href="https://en.wikipedia.org/wiki/Liouville%27s_theorem_(differential_algebra)">Wikipedia: Liouville's
     * theorem (differential algebra)</a>
     */
    public static <E extends AlgebraicElement<E>> Expression<E> integral(Expression<E> expression, String variable, AlgebraicStructure<E> structure) {
        Variable<E> v = find(expression, variable)
            .orElseGet(() -> new Variable<>(variable, () -> {
                throw new IllegalStateException("No value for " + variable);
            }));
        Integrator<E> integrator = new Integrator<>(v, structure);
        Set<Expression<E>> domain = new HashSet<>();
        logarithmsOf(expression, domain);
        return Simplifier.simplify(integrator.realLogarithms(integrator.integral(expression), domain), structure);
    }

    /**
     * Of real numbers, the logarithms in an integral of what can be negative with its absolute value, {@code ln|u|}, of
     * which the derivative is {@code u' / u} too, and which has a real value where {@code u} is negative, like
     * {@code ln|x|} of {@code 1 / x}; and of what is negative everywhere, like {@code sin(x) - 2}, of its negation,
     * {@code ln(2 - sin(x))}. What is positive everywhere, like {@code x² + 1} or {@code exp(x) + 1}, stays. Of complex
     * numbers the logarithm is that of complex numbers, and nothing changes. Nor do the logarithms of what the integrand
     * has logarithms of itself, like {@code x ln(x) - x} of {@code ln(x)}, which is only real where that is positive.
     *
     * @param domain what the integrand has logarithms of
     * @see <a href="https://en.wikipedia.org/wiki/Lists_of_integrals#Integrals_of_simple_functions">Wikipedia: Lists
     * of integrals, Integrals of simple functions</a>
     */
    private Expression<E> realLogarithms(Expression<E> integral, Set<Expression<E>> domain) {
        if (!(structure instanceof ScalarField<?, ?>)) {
            return integral;
        }
        if (integral instanceof UnaryOperation<E> ln && ln.getOperator() == LN && depends(ln.getOperand())
            && !(ln.getOperand() instanceof FunctionApplication<E> application && application.getFunction() == BasicFunction.ABS)) {
            Expression<E> u = realLogarithms(ln.getOperand(), domain);
            double[] bounds = bounds(u);
            if (domain.contains(u) || domain.contains(Simplifier.simplify(u, structure)) || bounds[0] > 0 || !mayBeNegative(u, variable, false) || rootDominates(u)) {
                return ln(u);
            }
            if (bounds[1] < 0) {
                return ln(Simplifier.simplify(negate(u), structure));
            }
            return ln(new FunctionApplication<>(BasicFunction.ABS, u));
        }
        if (integral instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(realLogarithms(power.getLeft(), domain), power.getRight(), power.getMaxExponent());
        }
        if (integral instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), realLogarithms(binary.getLeft(), domain), realLogarithms(binary.getRight(), domain));
        }
        if (integral instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), realLogarithms(unary.getOperand(), domain));
        }
        if (integral instanceof FunctionApplication<E> application) {
            return new FunctionApplication<>(application.getFunction(), realLogarithms(application.getArgument(), domain));
        }
        return integral;
    }

    private static <E extends AlgebraicElement<E>> void logarithmsOf(Expression<E> expression, Set<Expression<E>> result) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN) {
                result.add(unary.getOperand());
            }
            logarithmsOf(unary.getOperand(), result);
        } else if (expression instanceof BinaryOperation<E> binary) {
            logarithmsOf(binary.getLeft(), result);
            logarithmsOf(binary.getRight(), result);
        } else if (expression instanceof FunctionApplication<E> application) {
            logarithmsOf(application.getArgument(), result);
        }
    }

    /**
     * Whether it is {@code a + √b}, where {@code b - a²} is not negative, so that it is not negative either, as
     * {@code √b ≥ |a|}, like {@code x + √(x² + 1)}, or {@code √(x² + 1) - 1}.
     */
    private boolean rootDominates(Expression<E> u) {
        if (u instanceof BinaryOperation<E> sum && (sum.getOperator() == ADDITION || sum.getOperator() == SUBTRACTION)) {
            // √b - c is √b + a with a = -c
            int last = sum.getOperator() == ADDITION ? 2 : 1;
            for (int i = 0; i < last; i++) {
                Expression<E> root = i == 0 && last == 2 ? sum.getRight() : sum.getLeft();
                Expression<E> a = last == 1 ? negate(sum.getRight()) : i == 0 ? sum.getLeft() : sum.getRight();
                if (root instanceof UnaryOperation<E> sqrt && sqrt.getOperator() == SQRT
                    && bounds(Simplifier.simplify(minus(sqrt.getOperand(), times(a, a)), structure))[0] >= 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static final double[] UNBOUNDED = {Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY};

    /**
     * Bounds of the real values of an expression, for all values of its variables, by interval arithmetic: {@code sin}
     * and {@code cos} are between {@code -1} and {@code 1}, {@code exp} is positive, and an even power not negative. So
     * {@code sin(x) - 2} is between {@code -3} and {@code -1}. They may be wider than the values are, as a variable
     * that occurs more than once is bounded each time on its own (like {@code x² - 2 x + 2}): that is how interval
     * arithmetic works.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Interval_arithmetic">Wikipedia: Interval arithmetic</a>
     */
    private double[] bounds(Expression<E> expression) {
        try {
            if (!Simplifier.contains(expression, v -> structure.getConstant(v.getName()).isEmpty())) {
                double value = Simplifier.simplify(expression, structure).eval() instanceof Scalar<?> scalar ? scalar.doubleValue() : Double.NaN;
                return Double.isNaN(value) ? UNBOUNDED : new double[]{value, value};
            }
            if (expression instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)) {
                double[] base = bounds(power.getLeft());
                double[] exponent = bounds(power.getRight());
                if (exponent[0] != exponent[1] || exponent[0] != Math.rint(exponent[0]) || exponent[0] < 1) {
                    return UNBOUNDED;
                }
                double lo = Math.pow(base[0], exponent[0]);
                double hi = Math.pow(base[1], exponent[0]);
                if (exponent[0] % 2 != 0) {
                    return new double[]{lo, hi};
                }
                double max = Math.max(lo, hi);
                return base[0] <= 0 && base[1] >= 0 ? new double[]{0, max} : new double[]{Math.min(lo, hi), max};
            }
            if (expression instanceof BinaryOperation<E> binary) {
                double[] a = bounds(binary.getLeft());
                double[] b = bounds(binary.getRight());
                if (binary.getOperator() == ADDITION) {
                    return new double[]{a[0] + b[0], a[1] + b[1]};
                }
                if (binary.getOperator() == SUBTRACTION) {
                    return new double[]{a[0] - b[1], a[1] - b[0]};
                }
                if (binary.getOperator() == MULTIPLICATION) {
                    return product(a, b);
                }
                if (binary.getOperator() == DIVISION && (b[0] > 0 || b[1] < 0)) {
                    return product(a, new double[]{1 / b[1], 1 / b[0]});
                }
                return UNBOUNDED;
            }
            if (expression instanceof UnaryOperation<E> unary) {
                double[] a = bounds(unary.getOperand());
                return switch ((BasicAlgebraicUnaryOperator) unary.getOperator()) {
                    case NEGATION -> new double[]{-a[1], -a[0]};
                    case SIN, COS -> new double[]{-1, 1};
                    // positive, also for -∞
                    case EXP -> new double[]{Math.max(Math.exp(a[0]), Double.MIN_VALUE), Math.exp(a[1])};
                    case SQRT -> new double[]{Math.sqrt(Math.max(a[0], 0)), Math.sqrt(Math.max(a[1], 0))};
                    case COSH -> new double[]{1, Double.POSITIVE_INFINITY};
                    case ATAN -> new double[]{-Math.PI / 2, Math.PI / 2};
                    case SQR -> a[0] <= 0 && a[1] >= 0 ? new double[]{0, Math.max(a[0] * a[0], a[1] * a[1])} : new double[]{Math.min(a[0] * a[0], a[1] * a[1]), Math.max(a[0] * a[0], a[1] * a[1])};
                    default -> UNBOUNDED;
                };
            }
            if (expression instanceof FunctionApplication<E> application && application.getFunction() == BasicFunction.ABS) {
                double[] a = bounds(application.getArgument());
                double max = Math.max(Math.abs(a[0]), Math.abs(a[1]));
                return a[0] <= 0 && a[1] >= 0 ? new double[]{0, max} : new double[]{Math.min(Math.abs(a[0]), Math.abs(a[1])), max};
            }
        } catch (RuntimeException e) {
            return UNBOUNDED;
        }
        return UNBOUNDED;
    }

    private static double[] product(double[] a, double[] b) {
        double[] products = {a[0] * b[0], a[0] * b[1], a[1] * b[0], a[1] * b[1]};
        double lo = Double.POSITIVE_INFINITY;
        double hi = Double.NEGATIVE_INFINITY;
        for (double p : products) {
            if (Double.isNaN(p)) {
                // like 0 · ∞
                return UNBOUNDED;
            }
            lo = Math.min(lo, p);
            hi = Math.max(hi, p);
        }
        return new double[]{lo, hi};
    }

    private static <E extends AlgebraicElement<E>> Optional<Variable<E>> find(Expression<E> expression, String name) {
        if (expression instanceof Variable<E> v && v.getName().equals(name)) {
            return Optional.of(v);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return find(binary.getLeft(), name).or(() -> find(binary.getRight(), name));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return find(unary.getOperand(), name);
        }
        if (expression instanceof FunctionApplication<E> application) {
            return find(application.getArgument(), name);
        }
        return Optional.empty();
    }

    private boolean depends(Expression<E> expression) {
        return Simplifier.contains(expression, v -> v.getName().equals(name));
    }

    private Expression<E> integral(Expression<E> expression) {
        if (!depends(expression)) {
            return times(expression, variable);
        }
        Variable<E> remembered = new Variable<>(REMEMBERED, () -> {
            throw new IllegalStateException("No value for " + REMEMBERED);
        });
        Key<E> key = new Key<>(REMEMBERED, replace(expression, variable, remembered));
        Expression<E> found = memory.found.get(key);
        if (found != null) {
            return replace(found, remembered, variable);
        }
        Integer failedAt = memory.failed.get(key);
        if (failedAt != null && depth >= failedAt) {
            throw new IllegalArgumentException("Can't integrate " + ExpressionFormatter.unicode(expression));
        }
        if (!memory.calculating.add(key)) {
            memory.cycles++;
            throw new IllegalArgumentException("Can't integrate " + ExpressionFormatter.unicode(expression) + ", which leads to itself");
        }
        long cycles = memory.cycles;
        try {
            Expression<E> result = calculated(expression);
            memory.found.put(key, replace(result, variable, remembered));
            return result;
        } catch (IllegalArgumentException e) {
            if (memory.cycles == cycles) {
                memory.failed.merge(key, depth, Math::min);
            }
            throw e;
        } finally {
            memory.calculating.remove(key);
        }
    }

    private Expression<E> calculated(Expression<E> expression) {
        Optional<Simplifier.RationalFunction> rational = simplifier.rationalFunction(expression, name);
        if (rational.isPresent()) {
            return rational(rational.get().numerator(), rational.get().denominator());
        }
        Optional<Expression<E>> result = Optional.empty();
        if (expression instanceof BinaryOperation<E> binary) {
            result = binary(binary);
        } else if (expression instanceof UnaryOperation<E> unary) {
            result = unary(unary.getOperator(), unary.getOperand());
        }
        if (result.isEmpty() && depth < MAX_DEPTH) {
            depth++;
            try {
                // first, as it only applies to functions of exponentials only, and gives a rational function, which
                // the others may take long to find, if they find it: exp(3 x) / (2 + exp(x))
                result = exponential(expression);
                if (result.isEmpty()) {
                    result = substituted(expression);
                }
                if (result.isEmpty()) {
                    result = rootsSubstituted(expression);
                }
                if (result.isEmpty()) {
                    result = exponentialTimesRational(expression);
                }
            } finally {
                depth--;
            }
        }
        if (result.isEmpty() && expression instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure)
            && depends(product.getLeft()) && depends(product.getRight())) {
            // like x tan²x
            result = byParts(product.getLeft(), product.getRight(), true).or(() -> byParts(product.getRight(), product.getLeft(), true));
        }
        if (result.isEmpty() && depth < MAX_DEPTH) {
            Expression<E> expanded = Simplifier.expand(expression, structure);
            if (!expanded.equals(expression)) {
                depth++;
                try {
                    result = Optional.of(integral(expanded));
                } catch (IllegalArgumentException e) {
                    // perhaps with its sines and cosines reduced
                } finally {
                    depth--;
                }
            }
        }
        if (result.isEmpty() && depth < MAX_DEPTH) {
            // products and powers of sines and cosines, as sines and cosines of multiple angles
            Expression<E> reduced = Simplifier.trigReduce(expression, structure);
            if (!reduced.equals(expression)) {
                depth++;
                try {
                    result = Optional.of(integral(reduced));
                } catch (IllegalArgumentException e) {
                    // perhaps by the substitution of Weierstrass
                } finally {
                    depth--;
                }
            }
        }
        if (result.isEmpty() && depth < MAX_DEPTH) {
            depth++;
            try {
                result = weierstrass(expression).or(() -> reciprocalSubstitution(expression));
            } finally {
                depth--;
            }
        }
        return result.orElseThrow(() -> new IllegalArgumentException("Can't integrate " + ExpressionFormatter.unicode(expression)));
    }

    /**
     * Of a function of {@code exp(k a x)} only, for integers {@code k}, by the substitution {@code u = exp(a x)}, with
     * {@code dx = du / (a u)}, which makes it a rational function of {@code u}: {@code ∫ 1 / (1 + exp(x))} is
     * {@code x - ln(exp(x) + 1)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>
     */
    private Optional<Expression<E>> exponential(Expression<E> expression) {
        Set<UnaryOperation<E>> kernels = new LinkedHashSet<>();
        collect(expression, Set.of(EXP), kernels);
        for (UnaryOperation<E> base : kernels) {
            Expression<E> slope = Differentiator.derivative(base.getOperand(), name, structure);
            if (depends(slope) || isZero(slope)) {
                continue;
            }
            Variable<E> u = substitute(expression, "u");
            Expression<E> replaced = expression;
            boolean ok = true;
            for (UnaryOperation<E> kernel : kernels) {
                Optional<Long> k = integerRatio(kernel.getOperand(), base.getOperand());
                if (k.isEmpty()) {
                    ok = false;
                    break;
                }
                int n = (int) (long) k.get();
                replaced = replace(replaced, kernel, n < 0 ? divide(one, power(u, -n)) : power(u, n));
            }
            if (!ok) {
                continue;
            }
            Expression<E> inU = divide(replaced, times(slope, u));
            Optional<Expression<E>> integral = integralIn(inU, u);
            if (integral.isPresent()) {
                return Optional.of(replace(absoluteLogarithms(integral.get(), u, true), u, base));
            }
        }
        return Optional.empty();
    }

    /**
     * Of a function of {@code sin(g)}, {@code cos(g)} and {@code tan(g)} only, for {@code g} linear, by the
     * substitution of Weierstrass, {@code t = tan(g / 2)}, with {@code sin(g) = 2 t / (1 + t²)},
     * {@code cos(g) = (1 - t²) / (1 + t²)}, {@code tan(g) = 2 t / (1 - t²)} and {@code dx = 2 dt / (g' (1 + t²))},
     * which makes it a rational function of {@code t}: {@code ∫ 1 / sin(x)} is {@code ln(tan(x / 2))}. An {@code atan(t)} in the
     * result is written as {@code g / 2}, which differs from it by a constant on each interval on which {@code tan(g / 2)}
     * is continuous, so that it is an antiderivative too, and simpler.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Tangent_half-angle_substitution">Wikipedia: Tangent half-angle
     * substitution</a>
     */
    private Optional<Expression<E>> weierstrass(Expression<E> expression) {
        if (!structure.getSupportedUnaryOperators().contains(TAN)) {
            return Optional.empty();
        }
        Set<UnaryOperation<E>> kernels = new LinkedHashSet<>();
        collect(expression, Set.of(SIN, COS, TAN), kernels);
        if (kernels.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> g = kernels.iterator().next().getOperand();
        Expression<E> slope = Differentiator.derivative(g, name, structure);
        if (depends(slope) || isZero(slope) || !kernels.stream().allMatch(k -> k.getOperand().equals(g))) {
            return Optional.empty();
        }
        Variable<E> t = substitute(expression, "t");
        Expression<E> two = constant(integer(2));
        Expression<E> onePlus = plus(one, power(t, 2));
        Expression<E> replaced = replace(expression, new UnaryOperation<>(SIN, g), divide(times(two, t), onePlus));
        replaced = replace(replaced, new UnaryOperation<>(COS, g), divide(minus(one, power(t, 2)), onePlus));
        replaced = replace(replaced, new UnaryOperation<>(TAN, g), divide(times(two, t), minus(one, power(t, 2))));
        Expression<E> inT = divide(times(two, replaced), times(slope, onePlus));
        // atan(t) is g / 2, but for a constant on each interval where tan(g / 2) is continuous
        return integralIn(inT, t)
            .map(integral -> replace(replace(absoluteLogarithms(integral, t, false), new UnaryOperation<>(ATAN, t), divide(g, two)), t, new UnaryOperation<>(TAN, divide(g, two))));
    }

    /**
     * Of a rational function of the variable and the square root of a quadratic polynomial {@code q = α x² + β x + γ},
     * with {@code γ ≠ 0}, by the substitution {@code x = 1 / u}, with {@code √q = √Q / u} (for {@code u > 0}),
     * {@code Q = γ u² + β u + α}, and {@code dx = -du / u²}, which makes {@code x⁻ᵐ √q} and {@code x⁻ᵐ / √q} polynomials
     * in {@code u} times {@code √Q} or divided by it, of which {@code √Q} is written as {@code Q / √Q}. So
     * {@code ∫ 1 / (x² √(1 + x²))} is {@code -√(x² + 1) / x}. The result, with {@code u = 1 / x} and
     * {@code √Q = √q / x}, has only {@code x} and {@code √q}, of which the derivative is the integrand also if
     * {@code x < 0}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>
     */
    private Optional<Expression<E>> reciprocalSubstitution(Expression<E> expression) {
        if (!reciprocalSubstitution || depth > 1) {
            return Optional.empty();
        }
        Set<UnaryOperation<E>> roots = new LinkedHashSet<>();
        squareRoots(expression, roots);
        if (roots.size() != 1) {
            return Optional.empty();
        }
        UnaryOperation<E> root = roots.iterator().next();
        Optional<Polynomial<RationalNumber>> q = polynomial(root.getOperand());
        if (q.isEmpty() || q.get().degree() != 2 || q.get().getCoefficient(0).isZero()) {
            return Optional.empty();
        }
        Variable<E> u = substitute(expression, "u");
        Polynomial<RationalNumber> bigQ = RATIONAL_POLYNOMIALS.newElement(q.get().getCoefficient(2), q.get().getCoefficient(1), q.get().getCoefficient(0));
        Expression<E> inU = polynomial(bigQ, u);
        Expression<E> rootQ = new UnaryOperation<>(SQRT, inU);
        Integrator<E> inner = new Integrator<>(u, structure);
        inner.depth = depth + 1;
        inner.memory = memory;
        inner.reciprocalSubstitution = false;
        Expression<E> integral = null;
        // √q = √Q / u, or, with √Q = Q / √Q, so that √Q is only in denominators, √q = Q / (u √Q)
        for (Expression<E> rootInU : List.of(divide(rootQ, u), divide(inU, times(u, rootQ)))) {
            Expression<E> replaced = replace(replace(expression, root, rootInU), variable, divide(one, u));
            Expression<E> integrand = Simplifier.together(Simplifier.simplify(negate(divide(replaced, power(u, 2))), structure), structure);
            try {
                integral = inner.integral(integrand);
                break;
            } catch (IllegalArgumentException | UnsupportedOperationException e) {
                // perhaps the other way
            }
        }
        if (integral == null) {
            return Optional.empty();
        }
        // back: √Q = √q / x, and u = 1 / x
        Set<UnaryOperation<E>> innerRoots = new LinkedHashSet<>();
        squareRoots(integral, innerRoots);
        Expression<E> back = integral;
        for (UnaryOperation<E> innerRoot : innerRoots) {
            if (inner.polynomial(innerRoot.getOperand()).filter(bigQ::equals).isEmpty()) {
                return Optional.empty();
            }
            back = replace(back, innerRoot, divide(root, variable));
        }
        back = replace(back, u, divide(one, variable));
        if (uses(back, u.getName())) {
            return Optional.empty();
        }
        Expression<E> result = Simplifier.simplify(back, structure);
        // √q = √Q / u is so for positive x only
        return verified(result, expression) ? Optional.of(result) : Optional.empty();
    }

    /**
     * The points at which {@link #verified} checks an integral, at both sides of zero. Our choice.
     */
    private static final int[][] CHECK_POINTS = {{-5, 2}, {-3, 2}, {-7, 10}, {-3, 10}, {3, 10}, {7, 10}, {3, 2}, {5, 2}};

    /**
     * Whether the derivative of the integral is the integrand, of real numbers at the {@link #CHECK_POINTS} at which
     * the integrand has a real value, for integrals found by a substitution that is so for some values of the variable
     * only. Else it is not checked.
     */
    private boolean verified(Expression<E> integral, Expression<E> integrand) {
        if (!(structure instanceof ScalarField<?, ?>)) {
            return true;
        }
        Expression<E> derivative;
        try {
            derivative = Differentiator.derivative(integral, name, structure);
        } catch (RuntimeException e) {
            return false;
        }
        for (int[] point : CHECK_POINTS) {
            Expression<E> x = divide(constant(integer(point[0])), constant(integer(point[1])));
            Optional<double[]> expected = realValue(Simplifier.substitute(integrand, name, x));
            if (expected.isEmpty()) {
                continue;
            }
            Optional<double[]> actual = realValue(Simplifier.substitute(derivative, name, x));
            if (actual.isEmpty() || Math.abs(actual.get()[0] - expected.get()[0]) > 1e-9 * (1 + Math.abs(expected.get()[0]))) {
                return false;
            }
        }
        return true;
    }

    private static <E extends AlgebraicElement<E>> Optional<double[]> realValue(Expression<E> expression) {
        try {
            return Simplifier.approximation(expression)
                .filter(c -> Math.abs(c.getImaginary().doubleValue()) < 1e-12)
                .map(c -> new double[] {c.getReal().doubleValue()})
                .filter(v -> Double.isFinite(v[0]));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Collects the square roots in the expression.
     */
    private static <E extends AlgebraicElement<E>> void squareRoots(Expression<E> expression, Set<UnaryOperation<E>> result) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == SQRT) {
                result.add(unary);
            }
            squareRoots(unary.getOperand(), result);
        } else if (expression instanceof BinaryOperation<E> binary) {
            squareRoots(binary.getLeft(), result);
            squareRoots(binary.getRight(), result);
        }
    }

    /**
     * Of real numbers, the logarithms in an integral in a substituted variable {@code s}, of polynomials in it that can
     * be negative, with the absolute value of those: {@code ln|p(s)|}, of which the derivative is {@code p'(s) / p(s)}
     * too, and which has a real value where {@code p(s)} is negative, like {@code tan(x / 2) - 1} for
     * {@code |x| < π / 2}. A polynomial is not negative if it has no real zeros, and is positive somewhere, or, if
     * {@code s} is positive, like {@code exp(x)}, if its coefficients are not negative. Of complex numbers the
     * logarithm is that of complex numbers, and nothing changes.
     *
     * @param positive whether {@code s} is positive
     * @see <a href="https://en.wikipedia.org/wiki/Lists_of_integrals#Integrals_of_simple_functions">Wikipedia: Lists
     * of integrals, Integrals of simple functions</a>
     */
    private Expression<E> absoluteLogarithms(Expression<E> integral, Variable<E> s, boolean positive) {
        if (!(structure instanceof ScalarField<?, ?>)) {
            return integral;
        }
        if (integral instanceof UnaryOperation<E> ln && ln.getOperator() == LN
            && Simplifier.contains(ln.getOperand(), v -> v.getName().equals(s.getName())) && mayBeNegative(ln.getOperand(), s, positive)) {
            return new UnaryOperation<>(LN, new FunctionApplication<>(BasicFunction.ABS, ln.getOperand()));
        }
        if (integral instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(absoluteLogarithms(power.getLeft(), s, positive), power.getRight(), power.getMaxExponent());
        }
        if (integral instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), absoluteLogarithms(binary.getLeft(), s, positive), absoluteLogarithms(binary.getRight(), s, positive));
        }
        if (integral instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), absoluteLogarithms(unary.getOperand(), s, positive));
        }
        return integral;
    }

    private boolean mayBeNegative(Expression<E> argument, Variable<E> s, boolean positive) {
        if (positive && argument.equals(s)) {
            return false;
        }
        Optional<Simplifier.RationalFunction> function = simplifier.rationalFunction(argument, s.getName());
        if (function.isEmpty() || function.get().denominator().degree() != 0) {
            return true;
        }
        Polynomial<RationalNumber> p = function.get().numerator();
        if (positive) {
            for (int i = 0; i <= p.degree(); i++) {
                if (p.getCoefficient(i).signum() < 0) {
                    return true;
                }
            }
            return function.get().denominator().getCoefficient(0).signum() < 0;
        }
        // of even degree, without real zeros: of the sign of its leading coefficient everywhere
        return p.degree() % 2 != 0 || p.getLeadingCoefficient().signum() * function.get().denominator().getCoefficient(0).signum() < 0
            || Factorization.of(p).factors().keySet().stream().anyMatch(f -> f.degree() % 2 != 0 || (f.degree() == 2
                && f.getCoefficient(1).times(f.getCoefficient(1)).minus(f.getCoefficient(2).times(f.getCoefficient(0)).times(4)).signum() >= 0)
                || f.degree() > 2);
    }

    /**
     * The integral of an expression in a new variable, as a rational function of it, if it is one.
     */
    private Optional<Expression<E>> integralIn(Expression<E> expression, Variable<E> substitute) {
        // as one fraction, as the substitution makes fractions in fractions
        Expression<E> simplified = Simplifier.together(Simplifier.simplify(expression, structure), structure);
        if (depends(simplified) || simplifier.rationalFunction(simplified, substitute.getName()).isEmpty()) {
            return Optional.empty();
        }
        Integrator<E> inner = new Integrator<>(substitute, structure);
        inner.depth = depth + 1;
        inner.memory = memory;
        try {
            return Optional.of(Simplifier.simplify(inner.integral(simplified), structure));
        } catch (IllegalArgumentException | UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    /**
     * A new variable, with a name that the expression doesn't have.
     */
    private Variable<E> substitute(Expression<E> expression, String prefix) {
        String candidate = prefix;
        for (int i = 1; uses(expression, candidate); i++) {
            candidate = prefix + i;
        }
        final String n = candidate;
        return new Variable<>(n, () -> {
            throw new IllegalStateException("No value for " + n);
        });
    }

    /**
     * {@code a / b}, if that is an integer.
     */
    private Optional<Long> integerRatio(Expression<E> a, Expression<E> b) {
        Expression<E> ratio = Simplifier.simplify(divide(a, b), structure);
        if (depends(ratio)) {
            return Optional.empty();
        }
        try {
            if (!(ratio.eval() instanceof Number number)) {
                return Optional.empty();
            }
            double value = number.doubleValue();
            return value == Math.rint(value) && Math.abs(value) <= 20 && value != 0 ? Optional.of((long) value) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /**
     * Collects the applications of the operators that depend on the variable, if it is in nothing else; else the set is
     * emptied.
     */
    private void collect(Expression<E> expression, Set<AlgebraicUnaryOperator> operators, Set<UnaryOperation<E>> result) {
        if (!collected(expression, operators, result)) {
            result.clear();
        }
    }

    private boolean collected(Expression<E> expression, Set<AlgebraicUnaryOperator> operators, Set<UnaryOperation<E>> result) {
        if (!depends(expression)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary && operators.contains(unary.getOperator())) {
            result.add(unary);
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return collected(unary.getOperand(), operators, result);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) && depends(binary.getRight())) {
                return false;
            }
            return collected(binary.getLeft(), operators, result) && collected(binary.getRight(), operators, result);
        }
        return false;
    }

    /**
     * By substitution: {@code ∫ f(g(x)) g'(x) dx = ∫ f(u) du}, with {@code u = g(x)}. Of each expression {@code g} in the
     * integrand that is not linear (the argument of a function, the base of a power, or such a function itself), the
     * integrand is divided by {@code g'}, and if that is a function of {@code g} only, that is integrated in
     * {@code u}. So {@code ∫ x exp(x²) = exp(x²) / 2}, with {@code u = x²}, and {@code ∫ 1 / (x ln(x)) = ln(ln(x))},
     * with {@code u = ln(x)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>
     */
    private Optional<Expression<E>> substituted(Expression<E> expression) {
        Set<Expression<E>> candidates = new LinkedHashSet<>();
        candidates(expression, candidates);
        String u = "u";
        for (int i = 1; uses(expression, u); i++) {
            u = "u" + i;
        }
        final String uName = u;
        Variable<E> substitute = new Variable<>(uName, () -> {
            throw new IllegalStateException("No value for " + uName);
        });
        for (Expression<E> g : candidates) {
            Expression<E> derivative = Differentiator.derivative(g, name, structure);
            if (!depends(derivative) || isZero(derivative)) {
                // linear: that is done already
                continue;
            }
            Expression<E> quotient = Simplifier.simplify(divide(expression, derivative), structure);
            Expression<E> inU = replace(quotient, Simplifier.simplify(g, structure), substitute);
            boolean inverted = depends(inU);
            Optional<Expression<E>> inverse = Optional.empty();
            if (inverted) {
                // with x = g⁻¹(u) for what is left of x, like x sin(u) for ∫ sin(ln(x)), which is exp(u) sin(u)
                inverse = inverse(g, substitute);
                if (inverse.isEmpty()) {
                    continue;
                }
                inU = Simplifier.simplify(Simplifier.substitute(inU, name, inverse.get()), structure);
                if (depends(inU)) {
                    continue;
                }
            }
            try {
                Integrator<E> inner = new Integrator<>(substitute, structure);
                // so that substituting again and again ends
                inner.depth = depth + 1;
                inner.memory = memory;
                Expression<E> raw = inner.integral(inU);
                Expression<E> integral = Simplifier.simplify(raw, structure);
                Expression<E> result;
                if (inverse.isPresent()) {
                    // g⁻¹(u) is x again, also for the x for which it is not the inverse, like √(u² + 9) of
                    // u = √(x² - 9), which is not √(x²) = |x|, but x, also if x is negative
                    Expression<E> x = Simplifier.simplify(inverse.get(), structure);
                    result = replace(replace(integral, x, variable), substitute, g);
                    // also before simplifying, as that may factor what is in the root, like u² - 1 = (u + 1) (u - 1)
                    result = shortest(result, Simplifier.simplify(replace(replace(raw, x, variable), substitute, g), structure));
                } else {
                    result = replace(integral, substitute, g);
                }
                // x = g⁻¹(u) may be so for some x only, like √(1 - u²) of √(1 - x²) for positive x
                if (inverted && !verified(result, expression)) {
                    continue;
                }
                return Optional.of(result);
            } catch (IllegalArgumentException | UnsupportedOperationException e) {
                // another one, perhaps
            }
        }
        return Optional.empty();
    }

    /**
     * By the substitution {@code x = uᴸ}, with {@code L} the least common multiple of the denominators of the
     * exponents of the roots of {@code x} in the integrand, of which it is then a rational function of {@code u}:
     * {@code ∫ f(x) dx = ∫ f(uᴸ) L uᴸ⁻¹ du}. So {@code ∫ √x / (1 + ∛x)}, with {@code x = u⁶}, is
     * {@code ∫ 6 u⁸ / (1 + u²)}. Only if {@code x} is in nothing else than roots and rational functions.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Integration_by_substitution">Wikipedia: Integration by substitution</a>
     */
    private Optional<Expression<E>> rootsSubstituted(Expression<E> expression) {
        Set<Long> denominators = new HashSet<>();
        if (!rootsOfVariable(expression, denominators) || denominators.isEmpty()) {
            return Optional.empty();
        }
        long l = 1;
        for (long d : denominators) {
            l = IntegerUtils.lcm(l, d);
        }
        if (l > MAX_ROOT_SUBSTITUTION) {
            return Optional.empty();
        }
        String u = "u";
        for (int i = 1; uses(expression, u); i++) {
            u = "u" + i;
        }
        final String uName = u;
        Variable<E> substitute = new Variable<>(uName, () -> {
            throw new IllegalStateException("No value for " + uName);
        });
        final long lcm = l;
        Expression<E> inU = times(times(constant(integer(lcm)), intPower(substitute, lcm - 1)), withRootsReplaced(expression, substitute, lcm));
        try {
            Integrator<E> inner = new Integrator<>(substitute, structure);
            inner.depth = depth + 1;
        inner.memory = memory;
            Expression<E> integral = Simplifier.simplify(inner.integral(Simplifier.simplify(inU, structure)), structure);
            Expression<E> root = new BinaryOperation<>(POWER, variable, divide(one, constant(integer(lcm))));
            Expression<E> result = Simplifier.simplify(Simplifier.substitute(integral, uName, root), structure);
            return verified(result, expression) ? Optional.of(result) : Optional.empty();
        } catch (IllegalArgumentException | UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    /**
     * {@code ∫ exp(a x + b) R(x) = exp(a x + b) S(x)}, for rational functions {@code R = N / D} and {@code S}, with
     * {@code S' + a S = R}, if there is one: with {@code S = T / E}, for {@code E = gcd(D, D')}, that is
     * {@code (T' E - T E' + a T E) D = N E²}, of which the polynomial {@code T} is found by solving the linear equations
     * of its coefficients. So {@code ∫ x exp(x) / (x + 1)² = exp(x) / (x + 1)}. Calculated by us.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Risch_algorithm">Wikipedia: Risch algorithm</a>, of which this is the
     * simplest case
     */
    private Optional<Expression<E>> exponentialTimesRational(Expression<E> expression) {
        Set<UnaryOperation<E>> exponentials = new LinkedHashSet<>();
        exponentials(expression, exponentials);
        if (exponentials.size() != 1) {
            return Optional.empty();
        }
        UnaryOperation<E> exp = exponentials.iterator().next();
        Optional<RationalNumber> a = slope(exp.getOperand()).flatMap(this::rationalConstant);
        if (a.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> rest = Simplifier.simplify(divide(expression, exp), structure);
        Optional<Simplifier.RationalFunction> r = simplifier.rationalFunction(rest, name);
        if (r.isEmpty() || r.get().denominator().degree() == 0) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> n = r.get().numerator();
        Polynomial<RationalNumber> d = r.get().denominator();
        Polynomial<RationalNumber> e = d.gcd(d.derivative());
        int degree = n.degree() + e.degree() - d.degree();
        if (degree < 0) {
            return Optional.empty();
        }
        // the columns (T' E - T E' + a T E) D of T = xʲ, and N E²
        List<Polynomial<RationalNumber>> columns = new ArrayList<>();
        Polynomial<RationalNumber> x = RATIONAL_POLYNOMIALS.newElement(RationalNumber.ZERO, RationalNumber.ONE);
        Polynomial<RationalNumber> power = constantPolynomial(RationalNumber.ONE);
        for (int j = 0; j <= degree; j++) {
            Polynomial<RationalNumber> column = power.derivative().times(e).minus(power.times(e.derivative())).plus(power.times(e).times(constantPolynomial(a.get())));
            columns.add(column.times(d));
            power = power.times(x);
        }
        Optional<RationalNumber[]> t = solved(columns, n.times(e).times(e));
        if (t.isEmpty()) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> bigT = RATIONAL_POLYNOMIALS.newElement(t.get());
        return Optional.of(times(exp, divide(polynomial(bigT), polynomial(e))));
    }

    private void exponentials(Expression<E> expression, Set<UnaryOperation<E>> result) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == EXP && depends(unary)) {
                result.add(unary);
            } else {
                exponentials(unary.getOperand(), result);
            }
        } else if (expression instanceof BinaryOperation<E> binary) {
            exponentials(binary.getLeft(), result);
            exponentials(binary.getRight(), result);
        } else if (expression instanceof FunctionApplication<E> application) {
            exponentials(application.getArgument(), result);
        }
    }

    /**
     * The coefficients {@code tⱼ} with {@code Σ tⱼ cⱼ = r}, of the polynomials {@code cⱼ}, if there are, by Gaussian
     * elimination of the equations of their coefficients.
     */
    private static Optional<RationalNumber[]> solved(List<Polynomial<RationalNumber>> columns, Polynomial<RationalNumber> right) {
        int rows = right.degree() + 1;
        for (Polynomial<RationalNumber> c : columns) {
            rows = Math.max(rows, c.degree() + 1);
        }
        int unknowns = columns.size();
        RationalNumber[][] matrix = new RationalNumber[rows][unknowns + 1];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < unknowns; j++) {
                matrix[i][j] = columns.get(j).getCoefficient(i);
            }
            matrix[i][unknowns] = right.getCoefficient(i);
        }
        int[] pivots = new int[unknowns];
        Arrays.fill(pivots, -1);
        int row = 0;
        for (int j = 0; j < unknowns && row < rows; j++) {
            int pivot = -1;
            for (int i = row; i < rows; i++) {
                if (!matrix[i][j].isZero()) {
                    pivot = i;
                    break;
                }
            }
            if (pivot < 0) {
                continue;
            }
            RationalNumber[] swap = matrix[row];
            matrix[row] = matrix[pivot];
            matrix[pivot] = swap;
            for (int i = 0; i < rows; i++) {
                if (i != row && !matrix[i][j].isZero()) {
                    RationalNumber factor = matrix[i][j].dividedBy(matrix[row][j]);
                    for (int k = j; k <= unknowns; k++) {
                        matrix[i][k] = matrix[i][k].minus(factor.times(matrix[row][k]));
                    }
                }
            }
            pivots[j] = row++;
        }
        for (int i = row; i < rows; i++) {
            if (!matrix[i][unknowns].isZero()) {
                // inconsistent
                return Optional.empty();
            }
        }
        RationalNumber[] result = new RationalNumber[unknowns];
        for (int j = 0; j < unknowns; j++) {
            result[j] = pivots[j] < 0 ? RationalNumber.ZERO : matrix[pivots[j]][unknowns].dividedBy(matrix[pivots[j]][j]);
        }
        return Optional.of(result);
    }

    private Expression<E> shortest(Expression<E> a, Expression<E> b) {
        return ExpressionFormatter.unicode(b).length() < ExpressionFormatter.unicode(a).length() ? b : a;
    }

    /**
     * The largest {@code L} of {@link #rootsSubstituted}: our choice.
     */
    private static final long MAX_ROOT_SUBSTITUTION = 60;

    private Expression<E> intPower(Expression<E> base, long exponent) {
        return exponent == 1 ? base : new IntPowerOperation<>(base, constant(integer(exponent)));
    }

    /**
     * Whether the variable is in the expression only in roots of it, {@code x^(p / q)} or {@code √x}, and in rational
     * functions, of which the denominators {@code q} are collected.
     */
    private boolean rootsOfVariable(Expression<E> expression, Set<Long> denominators) {
        if (!depends(expression) || expression.equals(variable)) {
            return true;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == SQRT && unary.getOperand().equals(variable)) {
                denominators.add(2L);
                return true;
            }
            return unary.getOperator() == NEGATION && rootsOfVariable(unary.getOperand(), denominators);
        }
        if (expression instanceof BinaryOperation<E> binary) {
            if (binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) {
                if (depends(binary.getRight())) {
                    return false;
                }
                if (binary.getLeft().equals(variable)) {
                    Optional<RationalNumber> exponent = rationalConstant(binary.getRight());
                    if (exponent.isEmpty()) {
                        return false;
                    }
                    if (!exponent.get().getDenominator().equals(BigInteger.ONE)) {
                        denominators.add(exponent.get().getDenominator().longValueExact());
                    }
                    return true;
                }
                return (binary instanceof IntPowerOperation<E> || rationalConstant(binary.getRight()).filter(r -> r.getDenominator().equals(BigInteger.ONE)).isPresent())
                    && rootsOfVariable(binary.getLeft(), denominators);
            }
            AlgebraicBinaryOperator operator = binary.getOperator();
            return (operator == ADDITION || operator == SUBTRACTION || operator == DIVISION || Simplifier.isMultiplication(operator, structure))
                && rootsOfVariable(binary.getLeft(), denominators) && rootsOfVariable(binary.getRight(), denominators);
        }
        return false;
    }

    private Optional<RationalNumber> rationalConstant(Expression<E> expression) {
        return polynomial(expression).filter(p -> p.degree() <= 0).map(p -> p.getCoefficient(0));
    }

    /**
     * The expression with {@code x^(p / q)} replaced by {@code u^(p L / q)}, and {@code x} by {@code uᴸ}, see
     * {@link #rootsSubstituted}.
     */
    private Expression<E> withRootsReplaced(Expression<E> expression, Variable<E> u, long l) {
        if (!depends(expression)) {
            return expression;
        }
        if (expression.equals(variable)) {
            return intPower(u, l);
        }
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == SQRT && unary.getOperand().equals(variable)) {
                return intPower(u, l / 2);
            }
            return new UnaryOperation<>(unary.getOperator(), withRootsReplaced(unary.getOperand(), u, l));
        }
        BinaryOperation<E> binary = (BinaryOperation<E>) expression;
        if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) && binary.getLeft().equals(variable)) {
            RationalNumber exponent = rationalConstant(binary.getRight()).orElseThrow();
            RationalNumber times = exponent.times(integer(l));
            long k = times.getNumerator().longValueExact();
            return k >= 0 ? intPower(u, k) : divide(one, intPower(u, -k));
        }
        if (binary instanceof IntPowerOperation<E>) {
            return new IntPowerOperation<>(withRootsReplaced(binary.getLeft(), u, l), binary.getRight());
        }
        return new BinaryOperation<>(binary.getOperator(), withRootsReplaced(binary.getLeft(), u, l), withRootsReplaced(binary.getRight(), u, l));
    }

    /**
     * {@code x} as a function of {@code u = g(x)}, if {@code g(x) = u} has one solution, or two, of which then the
     * largest: {@code exp(u)} of {@code ln(x)}, {@code u²} of {@code √x}, and {@code √(u² - 1)} of {@code √(x² + 1)}.
     * Which one is our choice: the integral is then that for the {@code x} for which it is the inverse.
     */
    private Optional<Expression<E>> inverse(Expression<E> g, Variable<E> u) {
        if (!(g instanceof UnaryOperation<E> unary) || (unary.getOperator() != LN && unary.getOperator() != SQRT && unary.getOperator() != EXP)) {
            return Optional.empty();
        }
        // the same substitutions are tried again and again, and solving them takes long
        Key<E> key = new Key<>(name + " " + u.getName(), g);
        Optional<Expression<E>> known = memory.inverses.get(key);
        if (known == null) {
            known = solvedInverse(g, u);
            memory.inverses.put(key, known);
        }
        return known;
    }

    private Optional<Expression<E>> solvedInverse(Expression<E> g, Variable<E> u) {
        try {
            List<Equation<E>> solutions = Solver.solve(new Equation<>(g, u), name, structure).equations();
            if (solutions.isEmpty() || solutions.size() > 2) {
                return Optional.empty();
            }
            Expression<E> x = solutions.get(solutions.size() - 1).right();
            if (depends(x) || Simplifier.contains(x, v -> !v.getName().equals(u.getName()) && structure.getConstant(v.getName()).isEmpty())) {
                return Optional.empty();
            }
            return Optional.of(x);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private boolean uses(Expression<E> expression, String candidate) {
        return candidate.equals(name) || Simplifier.contains(expression, v -> v.getName().equals(candidate));
    }

    /**
     * Collects the expressions that may be substituted: the arguments of functions, the bases of powers, and functions
     * themselves, that depend on the variable, but are not the variable itself.
     */
    private void candidates(Expression<E> expression, Set<Expression<E>> result) {
        if (!depends(expression) || expression.equals(variable)) {
            return;
        }
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() != NEGATION) {
                result.add(unary);
                if (!unary.getOperand().equals(variable) && depends(unary.getOperand())) {
                    result.add(unary.getOperand());
                }
            }
            candidates(unary.getOperand(), result);
        } else if (expression instanceof BinaryOperation<E> binary) {
            if ((binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) && !binary.getLeft().equals(variable) && depends(binary.getLeft())) {
                result.add(binary.getLeft());
            }
            if (binary instanceof IntPowerOperation<E> || binary.getOperator() == POWER) {
                // x² in exp(x²), or x² + 1 in 1 / (x² + 1)²
                if (depends(binary.getLeft()) && !depends(binary.getRight())) {
                    result.add(binary);
                }
            }
            candidates(binary.getLeft(), result);
            candidates(binary.getRight(), result);
        } else if (expression instanceof FunctionApplication<E> application) {
            candidates(application.getArgument(), result);
        }
    }

    private Optional<Expression<E>> binary(BinaryOperation<E> binary) {
        Expression<E> u = binary.getLeft();
        Expression<E> v = binary.getRight();
        AlgebraicBinaryOperator operator = binary.getOperator();
        if (operator == ADDITION || operator == SUBTRACTION) {
            return Optional.of(new BinaryOperation<>(operator, integral(u), integral(v)));
        }
        if (Simplifier.isMultiplication(operator, structure)) {
            if (!depends(u)) {
                return Optional.of(times(u, integral(v)));
            }
            if (!depends(v)) {
                return Optional.of(times(integral(u), v));
            }
            Optional<Expression<E>> timesRoot = polynomialTimesRoot(u, v).or(() -> polynomialTimesRoot(v, u));
            if (timesRoot.isPresent()) {
                return timesRoot;
            }
            return exponentialTrigonometric(u, v)
                .or(() -> exponentialTrigonometric(v, u))
                .or(() -> byParts(u, v))
                .or(() -> byParts(v, u))
                .or(() -> polynomialTimes(binary));
        }
        if (operator == DIVISION && !depends(v)) {
            return Optional.of(divide(integral(u), v));
        }
        if (operator == DIVISION && !depends(u)) {
            Optional<Expression<E>> reciprocalSquare = reciprocalSquare(v);
            if (reciprocalSquare.isPresent()) {
                return Optional.of(times(u, reciprocalSquare.get()));
            }
            Optional<Expression<E>> reciprocalPower = reciprocalPower(v);
            if (reciprocalPower.isPresent()) {
                return Optional.of(times(u, reciprocalPower.get()));
            }
            Optional<Expression<E>> hyperbolic = reciprocalHyperbolic(v);
            if (hyperbolic.isPresent()) {
                return Optional.of(times(u, hyperbolic.get()));
            }
        }
        if (operator == DIVISION && v instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure)
            && (!depends(product.getLeft()) || !depends(product.getRight()))) {
            // u / (c w) = (u / w) / c
            Expression<E> c = depends(product.getLeft()) ? product.getRight() : product.getLeft();
            Expression<E> w = depends(product.getLeft()) ? product.getLeft() : product.getRight();
            return Optional.of(divide(integral(divide(u, w)), c));
        }
        if (operator == DIVISION && simplifier.rationalFunction(u, name).filter(r -> r.denominator().degree() == 0 && r.numerator().degree() > 0).isPresent()
            && transcendental(v)) {
            // like x / cos²x, as x times 1 / cos²x
            Optional<Expression<E>> parts = byParts(u, divide(one, v), true);
            if (parts.isPresent()) {
                return parts;
            }
        }
        if (operator == DIVISION && u instanceof UnaryOperation<E> f && once(f.getOperator())) {
            // like ln(x) / x², as ln(x) times 1 / x²
            Optional<Expression<E>> parts = byParts(divide(one, v), u);
            if (parts.isPresent()) {
                return parts;
            }
        }
        if (operator == DIVISION && u instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure)) {
            // like x asin(x) / √(1 - x²), as asin(x) times x / √(1 - x²)
            for (Expression<E> f : List.of(product.getLeft(), product.getRight())) {
                if (f instanceof UnaryOperation<E> g && once(g.getOperator())) {
                    Expression<E> other = f == product.getLeft() ? product.getRight() : product.getLeft();
                    Optional<Expression<E>> parts = byParts(Simplifier.simplify(divide(other, v), structure), f);
                    if (parts.isPresent()) {
                        return parts;
                    }
                }
            }
        }
        if (operator == DIVISION && v instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
            return polynomial(u).flatMap(p -> polynomial(root.getOperand()).flatMap(q -> rootOfQuadratic(p, q)));
        }
        if (operator == DIVISION) {
            Optional<Expression<E>> cubed = rootCubed(u, v);
            if (cubed.isPresent()) {
                return cubed;
            }
        }
        if (operator == POWER || binary instanceof IntPowerOperation<E>) {
            return power(u, v);
        }
        return Optional.empty();
    }

    /**
     * {@code ∫ p √q = ∫ p q / √q}, for polynomials {@code p} and {@code q}, of degree 2, see {@link #rootOfQuadratic}.
     */
    private Optional<Expression<E>> polynomialTimesRoot(Expression<E> p, Expression<E> root) {
        if (!(root instanceof UnaryOperation<E> sqrt && sqrt.getOperator() == SQRT)) {
            return Optional.empty();
        }
        return polynomial(p).flatMap(pp -> polynomial(sqrt.getOperand())
            .filter(q -> q.degree() == 2)
            .flatMap(q -> rootOfQuadratic(pp.times(q), q)));
    }

    /**
     * {@code ∫ u^n = u^(n + 1) / ((n + 1) a)}, or {@code ln(u) / a} if {@code n} is {@code -1} (also for
     * {@code (√u)^n = u^(n / 2)}), and
     * {@code ∫ c^u = c^u / (ln(c) a)}, for {@code u} linear, with slope {@code a}. And {@code sin²u}, {@code cos²u}.
     */
    private Optional<Expression<E>> power(Expression<E> base, Expression<E> exponent) {
        if (!depends(exponent)) {
            Optional<Expression<E>> tangent = tangentPower(base, exponent);
            if (tangent.isPresent()) {
                return tangent;
            }
            Expression<E> n = Simplifier.simplify(exponent, structure);
            if (isTwo(n) && base instanceof UnaryOperation<E> unary) {
                Optional<Expression<E>> square = square(unary.getOperator(), unary.getOperand());
                if (square.isPresent()) {
                    return square;
                }
            }
            if (base instanceof UnaryOperation<E> g && once(g.getOperator()) && slope(g.getOperand()).isPresent() && depth < MAX_DEPTH) {
                // by parts: ∫ gⁿ = x gⁿ - ∫ x n gⁿ⁻¹ g', like ∫ asin(x)² = x asin(x)² - ∫ 2 x asin(x) / √(1 - x²)
                Expression<E> power = new IntPowerOperation<>(base, n);
                depth++;
                try {
                    return Optional.of(minus(times(variable, power), integral(Simplifier.simplify(times(variable, Differentiator.derivative(power, name, structure)), structure))));
                } catch (IllegalArgumentException e) {
                    return Optional.empty();
                } finally {
                    depth--;
                }
            }
            Expression<E> u = base;
            if (base instanceof UnaryOperation<E> root && root.getOperator() == SQRT) {
                // (√u)^n = u^(n / 2)
                u = root.getOperand();
                n = Simplifier.simplify(divide(n, plus(one, one)), structure);
            }
            Optional<Expression<E>> a = slope(u);
            if (a.isEmpty()) {
                return Optional.empty();
            }
            Expression<E> m = Simplifier.simplify(plus(n, one), structure);
            if (isZero(m)) {
                return Optional.of(divide(ln(u), a.get()));
            }
            return Optional.of(divide(new BinaryOperation<>(POWER, u, m), times(m, a.get())));
        }
        if (!depends(base)) {
            return slope(exponent).map(a -> divide(new BinaryOperation<>(POWER, base, exponent), times(ln(base), a)));
        }
        return Optional.empty();
    }

    /**
     * {@code ∫ 1 / cos²u = tan(u) / a}, and {@code ∫ 1 / sin²u = -cot(u) / a}, for {@code u} linear, with slope
     * {@code a}, of which the derivatives are those.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_trigonometric_functions">Wikipedia: List of
     * integrals of trigonometric functions</a>
     */
    private Optional<Expression<E>> reciprocalSquare(Expression<E> denominator) {
        Expression<E> base;
        if (denominator instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER) && isTwo(power.getRight())) {
            base = power.getLeft();
        } else if (denominator instanceof UnaryOperation<E> square && square.getOperator() == SQR) {
            base = square.getOperand();
        } else {
            return Optional.empty();
        }
        if (!(base instanceof UnaryOperation<E> trigonometric) || (trigonometric.getOperator() != COS && trigonometric.getOperator() != SIN)) {
            return Optional.empty();
        }
        Expression<E> u = trigonometric.getOperand();
        return slope(u).map(a -> divide(trigonometric.getOperator() == COS ? new UnaryOperation<>(TAN, u) : negate(new UnaryOperation<>(COT, u)), a));
    }

    /**
     * {@code ∫ 1 / cosⁿu = sin(u) / ((n - 1) a cosⁿ⁻¹u) + (n - 2) / (n - 1) ∫ 1 / cosⁿ⁻²u}, and
     * {@code ∫ 1 / sinⁿu = -cos(u) / ((n - 1) a sinⁿ⁻¹u) + (n - 2) / (n - 1) ∫ 1 / sinⁿ⁻²u}, for {@code n ≥ 3} (up to
     * {@link #MAX_TANGENT_POWER}), and {@code u} linear, with slope {@code a}: so {@code ∫ 1 / cos³x} is
     * {@code sin(x) / (2 cos²x)} and half of {@code ∫ 1 / cos(x)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_trigonometric_functions#Integrands_involving_only_cosine">Wikipedia:
     * List of integrals of trigonometric functions, Integrands involving only cosine</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_trigonometric_functions#Integrands_involving_only_sine">Wikipedia:
     * List of integrals of trigonometric functions, Integrands involving only sine</a>
     */
    private Optional<Expression<E>> reciprocalPower(Expression<E> denominator) {
        if (!(denominator instanceof BinaryOperation<E> power) || !(power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            || !(power.getLeft() instanceof UnaryOperation<E> trigonometric) || (trigonometric.getOperator() != COS && trigonometric.getOperator() != SIN)) {
            return Optional.empty();
        }
        OptionalLong n = integerValue(power.getRight());
        Optional<Expression<E>> a = slope(trigonometric.getOperand());
        if (a.isEmpty() || n.isEmpty() || n.getAsLong() < 3 || n.getAsLong() > MAX_TANGENT_POWER) {
            return Optional.empty();
        }
        long k = n.getAsLong();
        Expression<E> u = trigonometric.getOperand();
        boolean cosine = trigonometric.getOperator() == COS;
        Expression<E> other = new UnaryOperation<>(cosine ? SIN : COS, u);
        Expression<E> first = divide(cosine ? other : negate(other),
            times(times(constant(integer(k - 1)), a.get()), new IntPowerOperation<>(trigonometric, constant(integer(k - 1)))));
        Expression<E> lower = k == 3 ? trigonometric : new IntPowerOperation<>(trigonometric, constant(integer(k - 2)));
        Expression<E> rest = times(divide(constant(integer(k - 2)), constant(integer(k - 1))), integral(divide(one, lower)));
        return Optional.of(plus(first, rest));
    }

    /**
     * {@code ∫ 1 / cosh(u) = atan(sinh(u)) / a}, and {@code ∫ 1 / sinh(u) = (ln|e^u - 1| - ln(e^u + 1)) / a}, which is
     * {@code ln|tanh(u / 2)| / a}, for {@code u} linear, with slope {@code a}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_hyperbolic_functions">Wikipedia: List of integrals of hyperbolic functions</a>
     */
    private Optional<Expression<E>> reciprocalHyperbolic(Expression<E> denominator) {
        if (!(denominator instanceof UnaryOperation<E> hyperbolic) || (hyperbolic.getOperator() != COSH && hyperbolic.getOperator() != SINH)) {
            return Optional.empty();
        }
        Expression<E> u = hyperbolic.getOperand();
        return slope(u).map(a -> {
            if (hyperbolic.getOperator() == COSH) {
                return divide(new UnaryOperation<>(ATAN, new UnaryOperation<>(SINH, u)), a);
            }
            Expression<E> exp = new UnaryOperation<>(EXP, u);
            return divide(minus(ln(minus(exp, one)), ln(plus(exp, one))), a);
        });
    }

    /**
     * The largest power of {@code tan} or {@code cot} that {@link #tangentPower} reduces: our choice, as each step is an
     * integral of its own.
     */
    private static final int MAX_TANGENT_POWER = 12;

    /**
     * {@code ∫ tanⁿu = tanⁿ⁻¹u / ((n - 1) a) - ∫ tanⁿ⁻²u}, and {@code ∫ cotⁿu = -cotⁿ⁻¹u / ((n - 1) a) - ∫ cotⁿ⁻²u},
     * for {@code n ≥ 2}, as {@code tan²u = 1 / cos²u - 1}, so {@code ∫ tan³x = tan²x / 2 + ln|cos(x)|}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_trigonometric_functions#Integrands_involving_only_tangent">Wikipedia:
     * List of integrals of trigonometric functions, Integrands involving only tangent</a>
     */
    private Optional<Expression<E>> tangentPower(Expression<E> base, Expression<E> exponent) {
        if (!(base instanceof UnaryOperation<E> trigonometric) || (trigonometric.getOperator() != TAN && trigonometric.getOperator() != COT)) {
            return Optional.empty();
        }
        Optional<Expression<E>> a = slope(trigonometric.getOperand());
        OptionalLong n = integerValue(exponent);
        if (a.isEmpty() || n.isEmpty() || n.getAsLong() < 2 || n.getAsLong() > MAX_TANGENT_POWER) {
            return Optional.empty();
        }
        long k = n.getAsLong();
        Expression<E> first = divide(k == 2 ? base : new IntPowerOperation<>(base, constant(integer(k - 1))), times(constant(integer(k - 1)), a.get()));
        Expression<E> rest = k == 2 ? variable : integral(k == 3 ? base : new IntPowerOperation<>(base, constant(integer(k - 2))));
        return Optional.of(minus(trigonometric.getOperator() == TAN ? first : negate(first), rest));
    }

    private OptionalLong integerValue(Expression<E> expression) {
        try {
            if (Simplifier.simplify(expression, structure).eval() instanceof Scalar<?> scalar) {
                double v = scalar.doubleValue();
                return v == Math.rint(v) ? OptionalLong.of((long) v) : OptionalLong.empty();
            }
        } catch (RuntimeException e) {
            // no value
        }
        return OptionalLong.empty();
    }

    private boolean isTwo(Expression<E> expression) {
        return Simplifier.simplify(minus(expression, plus(one, one)), structure) instanceof Value<E> value && isZero(value);
    }

    /**
     * The integrals of the functions of {@code u}, linear with slope {@code a}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_trigonometric_functions">Wikipedia: List of
     * integrals of trigonometric functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_hyperbolic_functions">Wikipedia: List of integrals
     * of hyperbolic functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_exponential_functions">Wikipedia: List of integrals
     * of exponential functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_logarithmic_functions">Wikipedia: List of integrals
     * of logarithmic functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_inverse_trigonometric_functions">Wikipedia: List of
     * integrals of inverse trigonometric functions</a>
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_irrational_functions">Wikipedia: List of integrals
     * of irrational functions</a>
     */
    private Optional<Expression<E>> unary(AlgebraicUnaryOperator operator, Expression<E> u) {
        if (operator == IDENTIFY) {
            return Optional.of(integral(u));
        }
        if (operator == NEGATION) {
            return Optional.of(new UnaryOperation<>(NEGATION, integral(u)));
        }
        if (operator == SQR && u instanceof UnaryOperation<E> inner) {
            Optional<Expression<E>> square = square(inner.getOperator(), inner.getOperand());
            if (square.isPresent()) {
                return square;
            }
        }
        if (!(operator instanceof BasicAlgebraicUnaryOperator basic)) {
            return Optional.empty();
        }
        Optional<Expression<E>> a = slope(u);
        if (a.isEmpty()) {
            if (basic == SQRT) {
                return polynomial(u).flatMap(this::root);
            }
            if ((basic == LN || basic == ATAN) && depth < MAX_DEPTH) {
                // by parts: ∫ f(u) = x f(u) - ∫ x f'(u) u', like ∫ ln(x² + 1) = x ln(x² + 1) - ∫ 2 x² / (x² + 1)
                Expression<E> f = new UnaryOperation<>(basic, u);
                depth++;
                try {
                    return Optional.of(minus(times(variable, f), integral(Simplifier.simplify(times(variable, Differentiator.derivative(f, name, structure)), structure))));
                } catch (IllegalArgumentException e) {
                    return Optional.empty();
                } finally {
                    depth--;
                }
            }
            return Optional.empty();
        }
        Expression<E> antiderivative = switch (basic) {
            case SIN -> negate(new UnaryOperation<>(COS, u));
            case COS -> new UnaryOperation<>(SIN, u);
            case EXP -> new UnaryOperation<>(EXP, u);
            case SINH -> new UnaryOperation<>(COSH, u);
            case COSH -> new UnaryOperation<>(SINH, u);
            // ∫ tan = -ln(cos), ∫ cot = ln(sin)
            case TAN -> negate(ln(new UnaryOperation<>(COS, u)));
            case COT -> ln(new UnaryOperation<>(SIN, u));
            case RECIPROCAL -> ln(u);
            // ∫ ln(u) = u ln(u) - u
            case LN -> minus(times(u, ln(u)), u);
            // ∫ √u = 2 u √u / 3
            case SQRT -> divide(times(times(plus(one, one), u), new UnaryOperation<>(SQRT, u)), plus(plus(one, one), one));
            // ∫ atan(u) = u atan(u) - ln(1 + u²) / 2
            case ATAN -> minus(times(u, new UnaryOperation<>(ATAN, u)), divide(ln(plus(one, new UnaryOperation<>(SQR, u))), plus(one, one)));
            // ∫ asin(u) = u asin(u) + √(1 - u²), ∫ acos(u) = u acos(u) - √(1 - u²)
            case ASIN -> plus(times(u, new UnaryOperation<>(ASIN, u)), new UnaryOperation<>(SQRT, minus(one, new UnaryOperation<>(SQR, u))));
            case ACOS -> minus(times(u, new UnaryOperation<>(ACOS, u)), new UnaryOperation<>(SQRT, minus(one, new UnaryOperation<>(SQR, u))));
            default -> null;
        };
        return Optional.ofNullable(antiderivative).map(f -> divide(f, a.get()));
    }

    /**
     * {@code ∫ sin²u = u / 2 - sin(2 u) / 4}, and {@code ∫ cos²u = u / 2 + sin(2 u) / 4}, divided by the slope of
     * {@code u}.
     */
    private Optional<Expression<E>> square(AlgebraicUnaryOperator operator, Expression<E> u) {
        if (operator != SIN && operator != COS) {
            return Optional.empty();
        }
        return slope(u).map(a -> {
            Expression<E> two = plus(one, one);
            Expression<E> half = divide(u, two);
            Expression<E> sine = divide(new UnaryOperation<>(SIN, times(two, u)), times(two, two));
            return divide(operator == SIN ? minus(half, sine) : plus(half, sine), a);
        });
    }

    /**
     * {@code ∫ p g}, for a polynomial {@code p}, by parts: repeatedly, if {@code g} is {@code e^u}, {@code sin(u)},
     * {@code cos(u)}, {@code sinh(u)} or {@code cosh(u)} ({@code p G₁ - p' G₂ + p'' G₃ - ...}, with {@code Gₖ} the
     * {@code k}-th integral of {@code g}), and once, if {@code g} is {@code ln(u)}, {@code atan(u)}, {@code asin(u)} or
     * {@code acos(u)} ({@code P g - ∫ P g'}, with {@code P} the integral of {@code p}), for {@code u} linear.
     */
    private Optional<Expression<E>> byParts(Expression<E> p, Expression<E> g) {
        return byParts(p, g, false);
    }

    /**
     * See {@link #byParts(Expression, Expression)}, and if {@code general}, also for every {@code g} that can be
     * integrated, see {@link #integrableByParts}. That is only tried after substitution, as finding out that {@code g}
     * can't be integrated, like {@code exp(x²)} of {@code x exp(x²)}, can take long.
     */
    private Optional<Expression<E>> byParts(Expression<E> p, Expression<E> g, boolean general) {
        if (depth >= MAX_DEPTH) {
            return Optional.empty();
        }
        Optional<Simplifier.RationalFunction> polynomial = simplifier.rationalFunction(p, name);
        if (polynomial.isEmpty() || polynomial.get().denominator().degree() != 0) {
            // like √x ln(x): P g - ∫ P g', with P = ∫ p, if that is one
            if (g instanceof UnaryOperation<E> unary && once(unary.getOperator()) && slope(unary.getOperand()).isPresent()
                && !Simplifier.contains(p, v -> false) && !hasLogarithm(p)) {
                depth++;
                try {
                    Expression<E> integral = Simplifier.simplify(integral(p), structure);
                    return Optional.of(minus(times(integral, g), integral(Simplifier.simplify(times(integral, Differentiator.derivative(g, name, structure)), structure))));
                } catch (IllegalArgumentException e) {
                    return Optional.empty();
                } finally {
                    depth--;
                }
            }
            return Optional.empty();
        }
        Optional<Expression<E>> ofPower = byPartsOfPower(polynomial.get().numerator().times(constantPolynomial(RationalNumber.ONE.dividedBy(polynomial.get().denominator().getCoefficient(0)))), g);
        if (ofPower.isPresent()) {
            return ofPower;
        }
        boolean repeatable = g instanceof BinaryOperation<E> product && Simplifier.isMultiplication(product.getOperator(), structure)
            && (exponentialTrigonometric(product.getLeft(), product.getRight()).isPresent()
            || exponentialTrigonometric(product.getRight(), product.getLeft()).isPresent());
        if (!repeatable && (!(g instanceof UnaryOperation<E> unary) || slope(unary.getOperand()).isEmpty())) {
            return general ? integrableByParts(p, g) : Optional.empty();
        }
        AlgebraicUnaryOperator operator = g instanceof UnaryOperation<E> unary ? unary.getOperator() : null;
        depth++;
        try {
            if (repeatable || operator == EXP || operator == SIN || operator == COS || operator == SINH || operator == COSH) {
                Expression<E> result = zero;
                Expression<E> derivative = p;
                Expression<E> integral = integral(g);
                boolean negative = false;
                while (!isZero(derivative)) {
                    Expression<E> term = times(derivative, integral);
                    result = negative ? minus(result, term) : plus(result, term);
                    derivative = Differentiator.derivative(derivative, name, structure);
                    integral = integral(integral);
                    negative = !negative;
                }
                return Optional.of(result);
            }
            if (once(operator)) {
                Expression<E> integral = Simplifier.simplify(integral(p), structure);
                return Optional.of(minus(times(integral, g), integral(Simplifier.simplify(times(integral, Differentiator.derivative(g, name, structure)), structure))));
            }
            return Optional.empty();
        } finally {
            depth--;
        }
    }

    /**
     * {@code ∫ p fⁿ = P fⁿ - ∫ P n fⁿ⁻¹ f'}, for a polynomial {@code p}, with {@code P} its integral, and {@code f} one of
     * the functions of which the derivative is algebraic, see {@link #once}, of a linear argument: so
     * {@code ∫ x asin(x)² = x² asin(x)² / 2 - ∫ x² asin(x) / √(1 - x²)}. Of {@code atan(u)}, the constant of {@code P}
     * is chosen so that it is a multiple of {@code 1 + u²}, if there is one, so that {@code P f'} is a polynomial:
     * {@code ∫ x atan(x)² = (x² + 1) atan(x)² / 2 - ∫ atan(x)}. Our choice.
     */
    private Optional<Expression<E>> byPartsOfPower(Polynomial<RationalNumber> p, Expression<E> g) {
        if (!(g instanceof BinaryOperation<E> power && (power instanceof IntPowerOperation<E> || power.getOperator() == POWER)
            && power.getLeft() instanceof UnaryOperation<E> f && once(f.getOperator()) && slope(f.getOperand()).isPresent())) {
            return Optional.empty();
        }
        Optional<RationalNumber> n = rationalConstant(power.getRight());
        if (n.isEmpty() || !n.get().getDenominator().equals(BigInteger.ONE) || n.get().signum() <= 0) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> integral = polynomial(polynomialIntegral(p)).orElseThrow();
        if (f.getOperator() == ATAN) {
            Optional<Polynomial<RationalNumber>> q = polynomial(plus(one, times(f.getOperand(), f.getOperand())));
            if (q.isPresent()) {
                Polynomial<RationalNumber> remainder = integral.dividedWithRemainder(q.get()).remainder();
                if (remainder.degree() <= 0) {
                    integral = integral.minus(remainder);
                }
            }
        }
        Expression<E> bigP = polynomial(integral);
        depth++;
        try {
            Expression<E> rest = Simplifier.simplify(times(bigP, Differentiator.derivative(g, name, structure)), structure);
            return Optional.of(minus(times(bigP, g), integral(rest)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        } finally {
            depth--;
        }
    }

    /**
     * {@code ∫ p g = p G - ∫ p' G}, for a polynomial {@code p}, if the integral {@code G} of {@code g} can be calculated,
     * and then that of {@code p' G}, of which the polynomial has a lower degree. So {@code ∫ x / cos²x} is
     * {@code x tan(x) + ln|cos(x)|}, and {@code ∫ x tan²x} is {@code x tan(x) + ln|cos(x)| - x² / 2}.
     */
    private Optional<Expression<E>> integrableByParts(Expression<E> p, Expression<E> g) {
        if (isZero(Differentiator.derivative(p, name, structure)) || !Simplifier.contains(g, v -> v.getName().equals(name))) {
            return Optional.empty();
        }
        depth++;
        try {
            Expression<E> integral = Simplifier.simplify(integral(g), structure);
            Expression<E> rest = Simplifier.simplify(times(Differentiator.derivative(p, name, structure), integral), structure);
            return Optional.of(minus(times(p, integral), integral(rest)));
        } catch (RuntimeException e) {
            return Optional.empty();
        } finally {
            depth--;
        }
    }

    /**
     * Whether {@link #byParts} integrates by parts once with it: of functions of which the derivative is algebraic.
     */
    private static boolean once(AlgebraicUnaryOperator operator) {
        return operator == LN || operator == ATAN || operator == ASIN || operator == ACOS;
    }

    private static <E extends AlgebraicElement<E>> boolean hasLogarithm(Expression<E> expression) {
        Set<Expression<E>> logarithms = new HashSet<>();
        logarithmsOf(expression, logarithms);
        return !logarithms.isEmpty();
    }

    /**
     * {@code ∫ e^u sin(v) = e^u (a sin(v) - b cos(v)) / (a² + b²)}, and
     * {@code ∫ e^u cos(v) = e^u (a cos(v) + b sin(v)) / (a² + b²)}, for {@code u} and {@code v} linear, with slopes
     * {@code a} and {@code b}. Which is what integrating by parts twice gives, and solving for the integral.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_exponential_functions#Integrals_involving_exponential_and_trigonometric_functions">Wikipedia: List of integrals of exponential functions, Integrals involving exponential and trigonometric functions</a>
     */
    private Optional<Expression<E>> exponentialTrigonometric(Expression<E> exponential, Expression<E> trigonometric) {
        if (!(exponential instanceof UnaryOperation<E> exp) || exp.getOperator() != EXP
            || !(trigonometric instanceof UnaryOperation<E> trig) || (trig.getOperator() != SIN && trig.getOperator() != COS)) {
            return Optional.empty();
        }
        Optional<Expression<E>> a = slope(exp.getOperand());
        Optional<Expression<E>> b = slope(trig.getOperand());
        if (a.isEmpty() || b.isEmpty()) {
            return Optional.empty();
        }
        Expression<E> sin = new UnaryOperation<>(SIN, trig.getOperand());
        Expression<E> cos = new UnaryOperation<>(COS, trig.getOperand());
        Expression<E> combination = trig.getOperator() == SIN
            ? minus(times(a.get(), sin), times(b.get(), cos))
            : plus(times(a.get(), cos), times(b.get(), sin));
        Expression<E> norm = plus(times(a.get(), a.get()), times(b.get(), b.get()));
        return Optional.of(divide(times(exponential, combination), norm));
    }

    /**
     * A product of more factors, of which some are polynomials, as the product of those times that of the others,
     * {@link #byParts by parts}, like {@code x e^x sin(x)}.
     */
    private Optional<Expression<E>> polynomialTimes(BinaryOperation<E> product) {
        List<Expression<E>> factors = new ArrayList<>();
        flatten(product, factors);
        Expression<E> p = one;
        Expression<E> g = null;
        for (Expression<E> factor : factors) {
            if (polynomial(factor).isPresent()) {
                p = times(p, factor);
            } else {
                g = g == null ? factor : times(g, factor);
            }
        }
        if (g == null || p == one || g.equals(product)) {
            return Optional.empty();
        }
        return byParts(p, g);
    }

    private void flatten(Expression<E> expression, List<Expression<E>> factors) {
        if (expression instanceof BinaryOperation<E> binary && Simplifier.isMultiplication(binary.getOperator(), structure)) {
            flatten(binary.getLeft(), factors);
            flatten(binary.getRight(), factors);
        } else {
            factors.add(expression);
        }
    }

    /**
     * The expression as a polynomial in the variable with rational coefficients, if it is one.
     */
    private Optional<Polynomial<RationalNumber>> polynomial(Expression<E> expression) {
        return simplifier.rationalFunction(expression, name)
            .filter(f -> f.denominator().degree() == 0)
            .map(f -> f.numerator().times(constantPolynomial(RationalNumber.ONE.dividedBy(f.denominator().getCoefficient(0)))));
    }

    /**
     * {@code ∫ √q}, for a polynomial {@code q} of degree 2.
     */
    private Optional<Expression<E>> root(Polynomial<RationalNumber> q) {
        return root(null, q);
    }

    /**
     * {@code ∫ p / √q}, for a polynomial {@code p}, and {@code q} of degree 2: {@code P √q + λ ∫ 1 / √q}, with
     * {@code P} a polynomial of one degree less than {@code p}, and {@code λ} a number, for which
     * {@code p = P' q + P q' / 2 + λ}, the derivative of that times {@code √q}; those are found from the highest
     * coefficient down. So {@code ∫ x² / √(1 - x²)} is {@code asin(x) / 2 - x √(1 - x²) / 2}, and, as
     * {@code p √q = p q / √q}, {@code ∫ x² √(1 - x²)} likewise. Of lower degrees, see {@link #root(Polynomial, Polynomial)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ostrogradsky%E2%80%93Hermite_method">Wikipedia: Ostrogradsky–Hermite method</a>
     */
    private Optional<Expression<E>> rootOfQuadratic(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q) {
        if (q.degree() != 2 || p.degree() <= 1) {
            return root(p, q);
        }
        RationalNumber alpha = q.getCoefficient(2);
        RationalNumber beta = q.getCoefficient(1);
        RationalNumber gamma = q.getCoefficient(0);
        int n = p.degree();
        RationalNumber[] rest = new RationalNumber[n + 1];
        for (int k = 0; k <= n; k++) {
            rest[k] = p.getCoefficient(k);
        }
        RationalNumber[] c = new RationalNumber[n];
        // x^j in P gives (j x^(j - 1)) q + x^j q' / 2 = α (j + 1) x^(j + 1) + β (j + 1 / 2) x^j + γ j x^(j - 1)
        for (int j = n - 1; j >= 0; j--) {
            c[j] = rest[j + 1].dividedBy(alpha.times(integer(j + 1)));
            rest[j + 1] = RationalNumber.ZERO;
            rest[j] = rest[j].minus(c[j].times(beta).times(integer(2 * j + 1)).dividedBy(integer(2)));
            if (j >= 1) {
                rest[j - 1] = rest[j - 1].minus(c[j].times(gamma).times(integer(j)));
            }
        }
        Expression<E> result = times(polynomial(RATIONAL_POLYNOMIALS.newElement(c)), new UnaryOperation<>(SQRT, polynomial(q)));
        if (!rest[0].isZero()) {
            Optional<Expression<E>> reciprocal = root(RATIONAL_POLYNOMIALS.newElement(rest[0]), q);
            if (reciprocal.isEmpty()) {
                return Optional.empty();
            }
            result = plus(result, reciprocal.get());
        }
        return Optional.of(result);
    }

    /**
     * {@code ∫ p / (qᵐ √q)}, for polynomials {@code p} and {@code q}, of degree 2, and {@code m ≥ 1} (so also
     * {@code p / q^(3/2)} and {@code p / q^(5/2)}): with {@code p = P q + A x + B}, it is {@code ∫ P / (qᵐ⁻¹ √q)}, plus
     * {@code (a x + b) / (qᵐ⁻¹ √q) + c ∫ 1 / (qᵐ⁻¹ √q)}, with {@code k = m - 1/2}, {@code c = (2 m - 2) a},
     * {@code a β - 2 α b = A / k} and {@code 2 γ a - β b = B / k}, for {@code q = α x² + β x + γ}, as the derivative
     * of {@code (a x + b) / q^k} is {@code (a q - k (a x + b) q') / q^(k + 1)}. Those have one solution if {@code q}
     * has no double root, as their determinant is {@code 4 α γ - β²}. Until {@code m = 0}, see
     * {@link #rootOfQuadratic}. So {@code ∫ 1 / (x² + 4)^(3/2)} is {@code x / (4 √(x² + 4))}. Calculated by us.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_irrational_functions">Wikipedia: List of integrals of irrational functions</a>
     */
    private Optional<Expression<E>> rootCubed(Expression<E> u, Expression<E> v) {
        Optional<Polynomial<RationalNumber>> p = polynomial(u);
        Optional<UnaryOperation<E>> root = squareRoot(v);
        if (p.isEmpty() || root.isEmpty()) {
            return Optional.empty();
        }
        Optional<Polynomial<RationalNumber>> q = polynomial(root.get().getOperand()).filter(polynomial -> polynomial.degree() == 2);
        Optional<Polynomial<RationalNumber>> rest = polynomial(Simplifier.simplify(divide(v, root.get()), structure));
        if (q.isEmpty() || rest.isEmpty() || rest.get().degree() < 2 || rest.get().degree() % 2 != 0) {
            return Optional.empty();
        }
        int m = rest.get().degree() / 2;
        Polynomial<RationalNumber> qm = q.get();
        for (int i = 1; i < m; i++) {
            qm = qm.times(q.get());
        }
        RationalNumber c = rest.get().getCoefficient(2 * m).dividedBy(qm.getCoefficient(2 * m));
        if (!rest.get().equals(qm.times(c))) {
            return Optional.empty();
        }
        RationalNumber alpha = q.get().getCoefficient(2);
        RationalNumber beta = q.get().getCoefficient(1);
        RationalNumber gamma = q.get().getCoefficient(0);
        if (alpha.times(gamma).times(integer(4)).minus(beta.times(beta)).isZero()) {
            return Optional.empty();
        }
        return reducedRoot(p.get().times(RationalNumber.ONE.dividedBy(c)), q.get(), root.get(), m);
    }

    /**
     * {@code ∫ p / (qᵐ √q)}, see {@link #rootCubed}.
     */
    private Optional<Expression<E>> reducedRoot(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q, UnaryOperation<E> root, int m) {
        if (p.isZero()) {
            return Optional.of(zero);
        }
        if (m == 0) {
            return rootOfQuadratic(p, q);
        }
        RationalNumber alpha = q.getCoefficient(2);
        RationalNumber beta = q.getCoefficient(1);
        RationalNumber gamma = q.getCoefficient(0);
        RationalNumber determinant = alpha.times(gamma).times(integer(4)).minus(beta.times(beta));
        Polynomial.Division<RationalNumber> division = p.dividedWithRemainder(q);
        Polynomial<RationalNumber> r = division.remainder();
        RationalNumber k = RationalNumber.of(BigInteger.valueOf(2L * m - 1), BigInteger.TWO);
        RationalNumber bigA = (r.degree() >= 1 ? r.getCoefficient(1) : RationalNumber.ZERO).dividedBy(k);
        RationalNumber bigB = (r.isZero() ? RationalNumber.ZERO : r.getCoefficient(0)).dividedBy(k);
        // a β - 2 α b = A / k, 2 γ a - β b = B / k, by Cramer's rule
        RationalNumber a = alpha.times(bigB).times(integer(2)).minus(beta.times(bigA)).dividedBy(determinant);
        RationalNumber b = beta.times(bigB).minus(gamma.times(bigA).times(integer(2))).dividedBy(determinant);
        // (√q)^(2m - 1), so that it is x^(2m - 1) again, if √q is x after a substitution
        Expression<E> denominator = m == 1 ? root : intPower(root, 2L * m - 1);
        Expression<E> result = divide(polynomial(RATIONAL_POLYNOMIALS.newElement(b, a)), denominator);
        RationalNumber c = a.times(integer(2L * m - 2));
        if (!c.isZero()) {
            Optional<Expression<E>> lower = reducedRoot(constantPolynomial(c), q, root, m - 1);
            if (lower.isEmpty()) {
                return Optional.empty();
            }
            result = plus(result, lower.get());
        }
        if (!division.quotient().isZero()) {
            Optional<Expression<E>> quotient = reducedRoot(division.quotient(), q, root, m - 1);
            if (quotient.isEmpty()) {
                return Optional.empty();
            }
            result = plus(quotient.get(), result);
        }
        return Optional.of(result);
    }

    /**
     * Whether the expression has a trigonometric or hyperbolic function, or an exponential, of the variable.
     */
    private boolean transcendental(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            AlgebraicUnaryOperator operator = unary.getOperator();
            if (depends(unary.getOperand()) && (operator == SIN || operator == COS || operator == TAN || operator == COT
                || operator == SINH || operator == COSH || operator == EXP)) {
                return true;
            }
            return transcendental(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return transcendental(binary.getLeft()) || transcendental(binary.getRight());
        }
        return false;
    }

    /**
     * A square root in the expression, of which the operand depends on the variable.
     */
    private Optional<UnaryOperation<E>> squareRoot(Expression<E> expression) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == SQRT && depends(unary.getOperand())) {
                return Optional.of(unary);
            }
            return squareRoot(unary.getOperand());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return squareRoot(binary.getLeft()).or(() -> squareRoot(binary.getRight()));
        }
        return Optional.empty();
    }

    /**
     * {@code ∫ p / √q}, for a polynomial {@code p} of degree at most 1, and {@code q} of degree 1 or 2, or, if {@code p}
     * is {@code null}, {@code ∫ √q}, for {@code q} of degree 2. With {@code q = α t² + D}, {@code t = x + β / (2 α)}:
     * <ul>
     *     <li>{@code ∫ 1 / √q = asin(√(-α / D) t) / √-α}, if {@code α < 0} (and {@code D > 0}, else {@code q} is negative),
     *     and {@code ln(√α t + √q) / √α}, if {@code α > 0},</li>
     *     <li>{@code ∫ (2 α x + β) / √q = 2 √q}, so that a linear numerator is that, plus a number,</li>
     *     <li>{@code ∫ √q = t √q / 2 + D / 2 ∫ 1 / √q}.</li>
     * </ul>
     * Of degree 1, with {@code q = a x + b}: {@code ∫ (A x + B) / √q = 2 B √q / a + A (2 q √q / 3 - 2 b √q) / a²}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_irrational_functions">Wikipedia: List of integrals of irrational functions</a>
     */
    private Optional<Expression<E>> root(Polynomial<RationalNumber> p, Polynomial<RationalNumber> q) {
        if ((p != null && p.degree() > 1) || q.degree() < 1 || q.degree() > 2) {
            return Optional.empty();
        }
        Expression<E> sqrtQ = new UnaryOperation<>(SQRT, polynomial(q));
        RationalNumber pA = p == null || p.degree() < 1 ? RationalNumber.ZERO : p.getCoefficient(1);
        RationalNumber pB = p == null || p.isZero() ? RationalNumber.ZERO : p.getCoefficient(0);
        if (q.degree() == 1) {
            if (p == null) {
                return Optional.empty();
            }
            RationalNumber a = q.getCoefficient(1);
            RationalNumber b = q.getCoefficient(0);
            Expression<E> result = times(constant(integer(2).times(pB).dividedBy(a)), sqrtQ);
            if (!pA.isZero()) {
                Expression<E> inner = minus(divide(times(times(constant(integer(2)), polynomial(q)), sqrtQ), constant(integer(3))),
                    times(constant(integer(2).times(b)), sqrtQ));
                result = plus(result, times(constant(pA.dividedBy(a.times(a))), inner));
            }
            return Optional.of(result);
        }
        RationalNumber alpha = q.getCoefficient(2);
        RationalNumber beta = q.getCoefficient(1);
        RationalNumber gamma = q.getCoefficient(0);
        RationalNumber twoAlpha = integer(2).times(alpha);
        RationalNumber d = gamma.minus(beta.times(beta).dividedBy(integer(4).times(alpha)));
        Expression<E> t = polynomial(RATIONAL_POLYNOMIALS.newElement(beta.dividedBy(twoAlpha), RationalNumber.ONE));
        Expression<E> reciprocal;
        if (alpha.signum() < 0) {
            if (d.signum() <= 0) {
                return Optional.empty();
            }
            reciprocal = divide(new UnaryOperation<>(ASIN, times(squareRoot(alpha.negation().dividedBy(d)), t)), squareRoot(alpha.negation()));
        } else {
            Expression<E> rootAlpha = squareRoot(alpha);
            reciprocal = divide(ln(plus(times(rootAlpha, t), sqrtQ)), rootAlpha);
        }
        if (p == null) {
            return Optional.of(plus(divide(times(t, sqrtQ), constant(integer(2))), times(constant(d.dividedBy(integer(2))), reciprocal)));
        }
        // (A x + B) = A / (2 α) (2 α x + β) + (B - A β / (2 α))
        Expression<E> result = times(constant(pA.dividedBy(alpha)), sqrtQ);
        RationalNumber rest = pB.minus(pA.times(beta).dividedBy(twoAlpha));
        return Optional.of(rest.isZero() ? result : plus(result, times(constant(rest), reciprocal)));
    }

    /**
     * The slope of {@code u}, if it is linear in the variable: its derivative, if that does not depend on the variable,
     * and is not zero.
     */
    private Optional<Expression<E>> slope(Expression<E> u) {
        if (!depends(u)) {
            return Optional.empty();
        }
        try {
            Expression<E> a = Differentiator.derivative(u, name, structure);
            return depends(a) || isZero(a) ? Optional.empty() : Optional.of(a);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * The integral of a quotient of polynomials: the polynomial part, and the partial fractions of the rest, of which
     * the denominators are the powers of the factors of the denominator.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Partial_fraction_decomposition">Wikipedia: Partial fraction
     * decomposition</a>
     */
    private Expression<E> rational(Polynomial<RationalNumber> numerator, Polynomial<RationalNumber> denominator) {
        Polynomial.Division<RationalNumber> division = numerator.dividedWithRemainder(denominator);
        Expression<E> result = polynomialIntegral(division.quotient());
        Polynomial<RationalNumber> remainder = division.remainder();
        if (remainder.isZero()) {
            return result;
        }
        Factorization factorization = Factorization.of(denominator);
        List<Polynomial<RationalNumber>> factors = new ArrayList<>();
        List<Integer> exponents = new ArrayList<>();
        factorization.factors().forEach((factor, exponent) -> {
            factors.add(factor);
            exponents.add(exponent);
        });
        RationalNumber content = factorization.constant();
        for (int i = 0; i < factors.size(); i++) {
            Polynomial<RationalNumber> f = factors.get(i);
            Polynomial<RationalNumber> power = f.pow(exponents.get(i));
            Polynomial<RationalNumber> others = RATIONAL_POLYNOMIALS.one();
            for (int j = 0; j < factors.size(); j++) {
                if (j != i) {
                    others = others.times(factors.get(j).pow(exponents.get(j)));
                }
            }
            // remainder / (content power others) = (b / power + ...) / content, with b = remainder / others modulo power,
            // and the inverse of others modulo power from s others + t power = 1
            Polynomial<RationalNumber> inverse = others.extendedGcd(power).s();
            Polynomial<RationalNumber> b = remainder.times(inverse).dividedWithRemainder(power).remainder()
                .times(constantPolynomial(RationalNumber.ONE.dividedBy(content)));
            if (f.degree() > 2) {
                // at once: the logarithmic parts of the terms of the sum below need not be elementary, only their sum
                result = plus(result, partialFraction(b, f, exponents.get(i)));
                continue;
            }
            // b as a sum of a_k f^k, of which each a_k has a lower degree than f, so b / f^e is a sum of a_k / f^(e - k)
            for (int k = 0; !b.isZero(); k++) {
                Polynomial.Division<RationalNumber> digits = b.dividedWithRemainder(f);
                if (!digits.remainder().isZero()) {
                    result = plus(result, partialFraction(digits.remainder(), f, exponents.get(i) - k));
                }
                b = digits.quotient();
            }
        }
        return result;
    }

    private static Polynomial<RationalNumber> constantPolynomial(RationalNumber c) {
        return RATIONAL_POLYNOMIALS.newElement(c);
    }

    /**
     * {@code ∫ a / f^j}, for an irreducible {@code f}, and {@code a} of a lower degree (than {@code f}, or, if that is of
     * a degree higher than 2, than {@code f^j}). Of degree 1 or 2 by the lists of integrals, and of a higher degree by {@link #hermite(Polynomial, Polynomial, int) Hermite's reduction} and the
     * {@link #logarithmic(Polynomial, Polynomial) algorithm of Rothstein and Trager}.
     */
    private Expression<E> partialFraction(Polynomial<RationalNumber> a, Polynomial<RationalNumber> f, int j) {
        if (f.degree() > 2) {
            if (j > 1) {
                return hermite(a, f, j);
            }
            // a / f is proper, as what remains of a proper fraction after Hermite's reduction, which subtracts the
            // derivative of a proper fraction
            Polynomial.Division<RationalNumber> division = a.dividedWithRemainder(f);
            return plus(polynomialIntegral(division.quotient()), logarithmic(division.remainder(), f));
        }
        Expression<E> fx = polynomial(f);
        if (f.degree() == 1) {
            // ∫ γ / (α x + β)^j = γ ln(α x + β) / α, or γ / (α (1 - j) (α x + β)^(j - 1))
            RationalNumber coefficient = a.getCoefficient(0).dividedBy(f.getCoefficient(1));
            return j == 1 ? times(constant(coefficient), ln(fx)) : divide(constant(coefficient.dividedBy(integer(1 - j))), power(fx, j - 1));
        }
        // a x² + b x + c, and the numerator B x + C = β f' + γ
        RationalNumber qa = f.getCoefficient(2);
        RationalNumber qb = f.getCoefficient(1);
        RationalNumber qc = f.getCoefficient(0);
        RationalNumber bigB = a.getCoefficient(1);
        RationalNumber bigC = a.getCoefficient(0);
        RationalNumber beta = bigB.dividedBy(qa.times(integer(2)));
        RationalNumber gamma = bigC.plus(beta.times(qb).negation());
        Expression<E> result = zero;
        if (beta.signum() != 0) {
            result = j == 1 ? times(constant(beta), ln(fx)) : divide(constant(beta.dividedBy(integer(1 - j))), power(fx, j - 1));
        }
        if (gamma.signum() != 0) {
            result = plus(result, times(constant(gamma), reciprocalPower(qa, qb, qc, j)));
        }
        return result;
    }

    /**
     * {@code ∫ a / f^j}, with {@code j > 1}, by one step of Hermite's reduction: as {@code f} is irreducible, it has no
     * common factor with its derivative, so {@code a = s f + t f'}, with {@code t} of a lower degree than {@code f}, from
     * {@code u f + v f' = 1}: {@code t} is {@code a v} modulo {@code f}. Then, integrating {@code t f' / f^j} by parts,
     * {@code ∫ a / f^j = -t / ((j - 1) f^(j - 1)) + ∫ (s + t' / (j - 1)) / f^(j - 1)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Hermite_reduction">Wikipedia: Hermite reduction</a>
     */
    private Expression<E> hermite(Polynomial<RationalNumber> a, Polynomial<RationalNumber> f, int j) {
        Polynomial<RationalNumber> derivative = f.derivative();
        Polynomial<RationalNumber> v = f.extendedGcd(derivative).t();
        Polynomial<RationalNumber> t = a.times(v).dividedWithRemainder(f).remainder();
        Polynomial<RationalNumber> s = a.minus(t.times(derivative)).dividedWithRemainder(f).quotient();
        RationalNumber factor = RationalNumber.ONE.dividedBy(integer(j - 1));
        Expression<E> result = zero;
        if (!t.isZero()) {
            result = divide(polynomial(t.times(factor.negation())), power(polynomial(f), j - 1));
        }
        Polynomial<RationalNumber> rest = s.plus(t.derivative().times(factor));
        return rest.isZero() ? result : plus(result, partialFraction(rest, f, j - 1));
    }

    /**
     * {@code ∫ a / f}, for an irreducible {@code f}, and {@code a} of a lower degree, by the algorithm of Rothstein and
     * Trager: it is the sum of {@code c ln(gcd(f, a - c f'))}, over the roots {@code c} of the resultant
     * {@code R(z) = res(f, a - z f')} (as polynomials in {@code x}). Those roots are rational, or else
     * {@link AlgebraicNumberField algebraic numbers}, of which those of a quadratic factor of {@code R} with real roots
     * are written with a square root. If some can't be written like that, it is written as a {@link LogarithmicSum} over
     * the roots of {@code f}. As {@code R} has a degree
     * of at most that of {@code f}, it is interpolated from its values at as many integers, and one more.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Resultant#Symbolic_integration">Wikipedia: Resultant, Symbolic integration</a>
     */
    private Expression<E> logarithmic(Polynomial<RationalNumber> a, Polynomial<RationalNumber> f) {
        Polynomial<RationalNumber> derivative = f.derivative();
        List<RationalNumber> points = new ArrayList<>();
        List<RationalNumber> values = new ArrayList<>();
        for (int k = 0; k <= f.degree(); k++) {
            RationalNumber z = integer(k);
            points.add(z);
            values.add(f.resultant(a.minus(derivative.times(z))));
        }
        Polynomial<RationalNumber> resultant = RATIONAL_POLYNOMIALS.interpolate(points, values);
        Set<Polynomial<RationalNumber>> roots = Factorization.of(resultant).factors().keySet();
        if (!roots.stream().allMatch(Integrator::writable)) {
            return rootSum(a, f);
        }
        Expression<E> result = zero;
        for (Polynomial<RationalNumber> g : roots) {
            if (g.degree() == 1) {
                RationalNumber c = g.getCoefficient(0).negation().dividedBy(g.getCoefficient(1));
                Polynomial<RationalNumber> log = f.gcd(a.minus(derivative.times(c)));
                result = plus(result, times(constant(c), ln(polynomial(log))));
                continue;
            }
            RationalNumber ga = g.getCoefficient(2);
            RationalNumber gb = g.getCoefficient(1);
            RationalNumber gc = g.getCoefficient(0);
            RationalNumber discriminant = gb.times(gb).minus(integer(4).times(ga).times(gc));
            for (int index = 0; index < 2; index++) {
                AlgebraicNumberField field = AlgebraicNumberField.of(g, index);
                AlgebraicNumber c = field.generator();
                // c = -b / (2 a) ± √(Δ / (4 a²))
                Expression<E> root = squareRoot(discriminant.dividedBy(integer(4).times(ga).times(ga)));
                Expression<E> cx = index == 0 ? minus(constant(gb.negation().dividedBy(integer(2).times(ga))), root) :
                    plus(constant(gb.negation().dividedBy(integer(2).times(ga))), root);
                Polynomial<AlgebraicNumber> fc = f.map(field, field::element);
                Polynomial<AlgebraicNumber> ac = a.map(field, field::element);
                Polynomial<AlgebraicNumber> log = fc.gcd(ac.minus(derivative.map(field, field::element).times(c)));
                result = plus(result, times(cx, ln(algebraicPolynomial(log, cx))));
            }
        }
        return result;
    }

    /**
     * Whether the roots of a factor of the resultant of {@link #logarithmic(Polynomial, Polynomial)} can be written: if
     * they are rational, or real square roots.
     */
    private static boolean writable(Polynomial<RationalNumber> g) {
        if (g.degree() == 1) {
            return true;
        }
        RationalNumber b = g.getCoefficient(1);
        return g.degree() == 2 && b.times(b).minus(integer(4).times(g.getCoefficient(2)).times(g.getCoefficient(0))).signum() >= 0;
    }

    /**
     * {@code ∫ a / f} as a {@link LogarithmicSum}: the sum of {@code c(α) ln(x - α)} over the roots {@code α} of
     * {@code f}, with {@code c = a / f'}, as a polynomial in {@code α} modulo {@code f}, so with its inverse modulo
     * {@code f}, from {@code s f' + t f = 1}.
     */
    private Expression<E> rootSum(Polynomial<RationalNumber> a, Polynomial<RationalNumber> f) {
        Polynomial<RationalNumber> inverse = f.derivative().extendedGcd(f).s();
        Polynomial<RationalNumber> c = a.times(inverse).dividedWithRemainder(f).remainder();
        Variable<E> alpha = new Variable<>(ROOT, () -> {
            throw new UnsupportedOperationException(ROOT + " is a root of " + f);
        });
        Expression<E> polynomial = Simplifier.simplify(polynomial(f, alpha), structure);
        // factored, so that c is not multiplied out with the logarithm
        Expression<E> summand = Simplifier.factor(times(polynomial(c, alpha), ln(minus(variable, alpha))), structure);
        return new LogarithmicSum<>(alpha, polynomial, summand, f, c, variable, fraction(a, f));
    }

    /**
     * A sum over roots as a {@link LogarithmicSum}, if it is one: of {@code c(α) ln(x - α)}, over the roots {@code α} of a
     * polynomial {@code f} with rational coefficients, without repeated roots, and with {@code c} a quotient of
     * polynomials with rational coefficients, of which the denominator has no root in common with {@code f}. It is then
     * the integral of {@code a / f}, with {@code a = c f'} modulo {@code f}, which is written like that integral, so like
     * what {@link #integral(Expression, String, AlgebraicStructure)} gives. As the residue of {@code a / f} at a root
     * {@code α} is {@code a(α) / f'(α) = c(α)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Partial_fraction_decomposition#Residue_method">Wikipedia: Partial
     * fraction decomposition, Residue method</a>
     */
    @SuppressWarnings("unchecked")
    static <E extends AlgebraicElement<E>> Optional<Expression<E>> logarithmicSum(RootSum<E> sum, AlgebraicStructure<E> structure) {
        if (sum instanceof LogarithmicSum<E>) {
            return Optional.of(sum);
        }
        Simplifier<E> simplifier = new Simplifier<>(structure);
        String root = sum.getRoot().getName();
        Optional<Simplifier.RationalFunction> polynomial = simplifier.rationalFunction(sum.getPolynomial(), root);
        if (polynomial.isEmpty() || polynomial.get().denominator().degree() != 0 || polynomial.get().numerator().degree() < 1) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> f = polynomial.get().numerator().monic();
        Polynomial<RationalNumber> derivative = f.derivative();
        if (f.extendedGcd(derivative).gcd().degree() != 0) {
            return Optional.empty();
        }
        Set<UnaryOperation<E>> logarithms = new HashSet<>();
        logarithms(sum.getSummand(), root, logarithms);
        if (logarithms.size() != 1) {
            return Optional.empty();
        }
        UnaryOperation<E> logarithm = logarithms.iterator().next();
        Expression<E> argument = Simplifier.simplify(new BinaryOperation<>(ADDITION, logarithm.getOperand(), sum.getRoot()), structure);
        if (Simplifier.contains(argument, v -> v.getName().equals(root))) {
            return Optional.empty();
        }
        if (!(argument instanceof Variable<E> x)) {
            // of an expression g, like tan(x / 2): as that of a variable for it, with g back in it
            Variable<E> g = new Variable<>(GENERIC_ARGUMENT, () -> {
                throw new IllegalStateException("No value for " + GENERIC_ARGUMENT);
            });
            RootSum<E> inG = new RootSum<>(sum.getRoot(), sum.getPolynomial(), replace(sum.getSummand(), argument, g));
            if (Simplifier.contains(inG.getSummand(), v -> !v.getName().equals(root) && !v.getName().equals(GENERIC_ARGUMENT) && structure.getConstant(v.getName()).isEmpty())) {
                return Optional.empty();
            }
            return logarithmicSum(inG, structure).map(r -> replace(r, g, argument));
        }
        Integrator<E> integrator = new Integrator<>(x, structure);
        Expression<E> coefficient = replace(sum.getSummand(), logarithm, integrator.one);
        // the summand must be the coefficient times the logarithm
        Expression<E> rest = new BinaryOperation<>(SUBTRACTION, sum.getSummand(), new BinaryOperation<>(MULTIPLICATION, coefficient, logarithm));
        if (!Simplifier.simplify(rest, structure).equals(integrator.zero)) {
            return Optional.empty();
        }
        Optional<Simplifier.RationalFunction> c = simplifier.rationalFunction(coefficient, root);
        if (c.isEmpty()) {
            return Optional.empty();
        }
        Polynomial.Bezout<RationalNumber> inverse = c.get().denominator().extendedGcd(f);
        if (inverse.gcd().degree() != 0) {
            return Optional.empty();
        }
        Polynomial<RationalNumber> a = c.get().numerator().times(inverse.s()).times(derivative).dividedWithRemainder(f).remainder();
        return Optional.of(a.isZero() ? integrator.zero : integrator.rootSum(a, f));
    }

    /**
     * The name of the variable for the argument of a {@link LogarithmicSum} that is not a variable, while it is
     * recognized, see {@link #logarithmicSum}. Not a name that can be parsed.
     */
    private static final String GENERIC_ARGUMENT = "#g";

    /**
     * The logarithms in the expression of something with the root in it.
     */
    private static <E extends AlgebraicElement<E>> void logarithms(Expression<E> expression, String root, Set<UnaryOperation<E>> result) {
        if (expression instanceof UnaryOperation<E> unary) {
            if (unary.getOperator() == LN && Simplifier.contains(unary.getOperand(), v -> v.getName().equals(root))) {
                result.add(unary);
            } else {
                logarithms(unary.getOperand(), root, result);
            }
        } else if (expression instanceof BinaryOperation<E> binary) {
            logarithms(binary.getLeft(), root, result);
            logarithms(binary.getRight(), root, result);
        } else if (expression instanceof FunctionApplication<E> application) {
            logarithms(application.getArgument(), root, result);
        }
    }

    /**
     * The expression, with {@code target} replaced by {@code replacement} everywhere in it.
     */
    static <E extends AlgebraicElement<E>> Expression<E> replace(Expression<E> expression, Expression<E> target, Expression<E> replacement) {
        if (expression.equals(target)) {
            return replacement;
        }
        if (expression instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(replace(power.getLeft(), target, replacement), replace(power.getRight(), target, replacement), power.getMaxExponent());
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return new BinaryOperation<>(binary.getOperator(), replace(binary.getLeft(), target, replacement), replace(binary.getRight(), target, replacement));
        }
        if (expression instanceof UnaryOperation<E> unary) {
            return new UnaryOperation<>(unary.getOperator(), replace(unary.getOperand(), target, replacement));
        }
        if (expression instanceof FunctionApplication<E> application) {
            return new FunctionApplication<>(application.getFunction(), replace(application.getArgument(), target, replacement));
        }
        if (expression instanceof ProductLog<E> productLog) {
            return new ProductLog<>(replace(productLog.getBranch(), target, replacement), replace(productLog.getArgument(), target, replacement));
        }
        if (expression instanceof RootSum<E> sum) {
            return replaceInRootSum(sum, target, replacement);
        }
        return expression;
    }

    /**
     * The sum over the roots, with {@code target} replaced in its polynomial and its summand: not its root, which is
     * bound by it, and which is renamed first if the replacement has a variable with its name, like {@code t} for
     * {@code tan(x / 2)} back in {@code RootSum[α⁴ + 1, ln(t - α) / α]}.
     */
    private static <E extends AlgebraicElement<E>> Expression<E> replaceInRootSum(RootSum<E> sum, Expression<E> target, Expression<E> replacement) {
        Variable<E> root = sum.getRoot();
        String rootName = root.getName();
        Predicate<Variable<?>> isRoot = v -> v.getName().equals(rootName);
        if (Simplifier.contains(target, isRoot)) {
            // the root is not free in the sum
            return sum;
        }
        Expression<E> polynomial = sum.getPolynomial();
        Expression<E> summand = sum.getSummand();
        if (Simplifier.contains(replacement, isRoot)) {
            String name = root.getName() + 1;
            for (int i = 2; isFree(replacement, name) || isFree(summand, name) || isFree(polynomial, name); i++) {
                name = root.getName() + i;
            }
            String fresh = name;
            Variable<E> renamed = new Variable<>(fresh, () -> {
                throw new IllegalStateException("No value for " + fresh);
            });
            polynomial = replace(polynomial, root, renamed);
            summand = replace(summand, root, renamed);
            root = renamed;
        }
        Expression<E> replacedPolynomial = replace(polynomial, target, replacement);
        Expression<E> replacedSummand = replace(summand, target, replacement);
        if (sum instanceof LogarithmicSum<E> logarithmic) {
            // so that it can still be evaluated and differentiated
            return logarithmic.with(root, replacedPolynomial, replacedSummand, target, replacement);
        }
        return new RootSum<>(root, replacedPolynomial, replacedSummand);
    }

    private static <E extends AlgebraicElement<E>> boolean isFree(Expression<E> expression, String name) {
        return Simplifier.contains(expression, v -> v.getName().equals(name));
    }

    /**
     * A polynomial of which the coefficients are numbers {@code p + q c} of a quadratic field, with {@code c} written as
     * {@code cx}.
     */
    private Expression<E> algebraicPolynomial(Polynomial<AlgebraicNumber> polynomial, Expression<E> cx) {
        Expression<E> result = zero;
        for (int i = polynomial.degree(); i >= 0; i--) {
            Polynomial<RationalNumber> c = polynomial.getCoefficient(i).getPolynomial();
            if (!c.isZero()) {
                Expression<E> coefficient = plus(constant(c.getCoefficient(0)), times(constant(c.getCoefficient(1)), cx));
                result = plus(result, times(coefficient, power(variable, i)));
            }
        }
        return result;
    }

    /**
     * {@code ∫ 1 / f^k}, for {@code f = a x² + b x + c} irreducible, by the reduction formula
     * {@code ∫ 1 / f^k = (2 a x + b) / ((k - 1) Δ f^(k - 1)) + (2 k - 3) 2 a / ((k - 1) Δ) ∫ 1 / f^(k - 1)}, with
     * {@code Δ = 4 a c - b²}, and {@code ∫ 1 / f = 2 atan((2 a x + b) / √Δ) / √Δ} if {@code Δ > 0}, and
     * {@code (ln(2 a x + b - √-Δ) - ln(2 a x + b + √-Δ)) / √-Δ} otherwise, written as
     * {@code (ln(x + b / (2 a) - r) - ln(x + b / (2 a) + r)) / (2 a r)}, with {@code r = √-Δ / (2 a)}, which differs
     * by a constant (for positive {@code a}, which the factors have).
     *
     * @see <a href="https://en.wikipedia.org/wiki/List_of_integrals_of_rational_functions#Integrands_of_the_form_xm_/_(a_x2_+_b_x_+_c)n">Wikipedia:
     * List of integrals of rational functions, integrands of the form xᵐ / (a x² + b x + c)ⁿ</a>
     */
    private Expression<E> reciprocalPower(RationalNumber a, RationalNumber b, RationalNumber c, int k) {
        RationalNumber discriminant = integer(4).times(a).times(c).plus(b.times(b).negation());
        Expression<E> linear = polynomial(RATIONAL_POLYNOMIALS.newElement(b, integer(2).times(a)));
        if (k == 1) {
            if (discriminant.signum() > 0) {
                Expression<E> root = squareRoot(discriminant);
                return divide(times(plus(one, one), new UnaryOperation<>(ATAN, divide(linear, root))), root);
            }
            // with r = √-Δ / (2 a): (ln(x + b / (2 a) - r) - ln(x + b / (2 a) + r)) / (2 a r), which differs by a constant only
            RationalNumber twoA = integer(2).times(a);
            Expression<E> r = squareRoot(discriminant.negation().dividedBy(twoA.times(twoA)));
            Expression<E> shifted = polynomial(RATIONAL_POLYNOMIALS.newElement(b.dividedBy(twoA), RationalNumber.ONE));
            return divide(minus(ln(minus(shifted, r)), ln(plus(shifted, r))), times(constant(twoA), r));
        }
        RationalNumber denominator = integer(k - 1).times(discriminant);
        Polynomial<RationalNumber> f = RATIONAL_POLYNOMIALS.newElement(c, b, a);
        Expression<E> first = divide(times(constant(RationalNumber.ONE.dividedBy(denominator)), linear), power(polynomial(f), k - 1));
        RationalNumber factor = integer(2 * k - 3).times(integer(2)).times(a).dividedBy(denominator);
        return plus(first, times(constant(factor), reciprocalPower(a, b, c, k - 1)));
    }

    /**
     * The square root of a positive rational number, with its square factors taken out: {@code √(n / d) = s √r / d}, with
     * {@code n d = s² r}.
     */
    private Expression<E> squareRoot(RationalNumber value) {
        IntegerUtils.SimplifiedRoot square = IntegerUtils.simplifiedRoot(value.getNumerator().multiply(value.getDenominator()), 2, Simplifier.MAX_SQUARE_SEARCH);
        Expression<E> outside = constant(RationalNumber.of(square.outside(), value.getDenominator()));
        BigInteger inside = square.radicands().getOrDefault(2, BigInteger.ONE);
        return inside.equals(BigInteger.ONE) ? outside : times(outside, new UnaryOperation<>(SQRT, new Value<>(simplifier.integer(inside))));
    }

    private Expression<E> polynomialIntegral(Polynomial<RationalNumber> polynomial) {
        Expression<E> result = zero;
        for (int i = polynomial.degree(); i >= 0; i--) {
            RationalNumber c = polynomial.getCoefficient(i);
            if (!c.isZero()) {
                result = plus(result, times(constant(c.dividedBy(integer(i + 1))), power(variable, i + 1)));
            }
        }
        return result;
    }

    private Expression<E> polynomial(Polynomial<RationalNumber> polynomial) {
        return polynomial(polynomial, variable);
    }

    private Expression<E> polynomial(Polynomial<RationalNumber> polynomial, Expression<E> in) {
        Expression<E> result = zero;
        for (int i = polynomial.degree(); i >= 0; i--) {
            RationalNumber c = polynomial.getCoefficient(i);
            if (!c.isZero()) {
                result = plus(result, times(constant(c), power(in, i)));
            }
        }
        return result;
    }

    private String unicode(Expression<E> expression) {
        return ExpressionFormatter.unicode(Simplifier.simplify(expression, structure));
    }

    private Expression<E> fraction(Polynomial<RationalNumber> numerator, Polynomial<RationalNumber> denominator) {
        return divide(polynomial(numerator), polynomial(denominator));
    }

    /**
     * A rational number, as a quotient of integers, which may be exact if the quotient itself is not, like {@code 1 / 3}
     * of real numbers.
     */
    private Expression<E> constant(RationalNumber rational) {
        Expression<E> numerator = new Value<>(simplifier.integer(rational.getNumerator()));
        return rational.getDenominator().equals(BigInteger.ONE) ? numerator : divide(numerator, new Value<>(simplifier.integer(rational.getDenominator())));
    }

    private static RationalNumber integer(long value) {
        return RationalNumber.of(BigInteger.valueOf(value));
    }

    private Expression<E> power(Expression<E> base, int n) {
        Expression<E> result = one;
        for (int i = 0; i < n; i++) {
            result = times(result, base);
        }
        return result;
    }

    private boolean isZero(Expression<E> expression) {
        return expression instanceof Value<E> value && value.equals(zero);
    }

    private Expression<E> ln(Expression<E> u) {
        return new UnaryOperation<>(LN, u);
    }

    private Expression<E> negate(Expression<E> u) {
        return new UnaryOperation<>(NEGATION, u);
    }

    private Expression<E> plus(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(ADDITION, a, b);
    }

    private Expression<E> minus(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(SUBTRACTION, a, b);
    }

    private Expression<E> times(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(MULTIPLICATION, a, b);
    }

    private Expression<E> divide(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(DIVISION, a, b);
    }
}

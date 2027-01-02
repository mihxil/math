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

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.AlgebraicBinaryOperator;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.NEGATION;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.SQRT;

/**
 * Writes {@link ComplexAlgebraicNumber algebraic numbers} in expressions as they are usually written: with square roots
 * and {@code i}, like {@code √2 / 2 + √3 i}, rather than as a number, so that they are written like that by
 * {@link ExpressionFormatter} too, also as formulas that can be parsed again. See {@link AlgebraicNumber#terms()}.
 *
 * @since 1.1
 */
public final class AlgebraicNumbers {

    private static final ComplexAlgebraicNumbers FIELD = ComplexAlgebraicNumbers.INSTANCE;

    /**
     * Below which primes the {@code n}-th powers are taken out of the rational numbers in a root. Our choice.
     */
    private static final long MAX_PRIME = 10_000;

    /**
     * How many of the {@link #exactRoot roots} that were calculated last are kept. Our choice.
     */
    private static final int CACHED_ROOTS = 64;

    /**
     * The roots that were calculated last, also those that are not written with roots: while solving, the same ones
     * are asked for again and again (thousands of times, in a system like {@code x² + x + y = 5, y² + x + y = 7}), and
     * their calculation is slow. In the order in which they were asked for, so that the one that was not asked for the
     * longest is removed.
     */
    private static final Map<Root, Optional<ComplexAlgebraicNumber>> ROOTS = Collections.synchronizedMap(
        new LinkedHashMap<>(CACHED_ROOTS, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Root, Optional<ComplexAlgebraicNumber>> eldest) {
                return size() > CACHED_ROOTS;
            }
        });

    private record Root(ComplexAlgebraicNumber number, int n) {
    }

    private AlgebraicNumbers() {
    }

    /**
     * The principal {@code n}-th root of a number, if that is written with roots ({@link #withRoots}), and if it is
     * calculated quickly: always of non-negative real numbers, and else only of those of which the real and imaginary
     * parts are rational, or square roots of rational numbers, or sums of those, in fields of a degree of at most
     * {@code 2} (our choice: the {@link ComplexAlgebraicNumber#exactRoot(int) calculation} of the roots of others needs a
     * field of a high degree, and is slow). The last ones are kept, see {@link #CACHED_ROOTS}.
     * <p>
     * So {@code ∛-8} is {@code 1 + √3 i}, and {@code ∛(2 + 11 i)} is {@code 2 + i}, but the cube roots of
     * {@code ω = (-1 + √3 i) / 2} are not written with roots: their real parts are the roots of the irreducible
     * {@code 8 x³ - 6 x + 1}, which has three real roots, and can't be written with real roots (casus irreducibilis).
     *
     * @see <a href="https://en.wikipedia.org/wiki/Casus_irreducibilis">Wikipedia: Casus irreducibilis</a>
     * @since 1.1
     */
    public static Optional<ComplexAlgebraicNumber> exactRoot(ComplexAlgebraicNumber number, int n) {
        boolean nonNegative = number.getImaginary().isZero() && number.getReal().signum() >= 0;
        if (!nonNegative && (number.getReal().getStructure().getDegree() > 2 || number.getImaginary().getStructure().getDegree() > 2)) {
            return Optional.empty();
        }
        Root key = new Root(number, n);
        Optional<ComplexAlgebraicNumber> cached = ROOTS.get(key);
        if (cached == null) {
            // not calculated while the map is locked, as that may take long
            ComplexAlgebraicNumber root = number.exactRoot(n);
            cached = withRoots(root) ? Optional.of(root) : Optional.empty();
            ROOTS.put(key, cached);
        }
        return cached;
    }

    /**
     * Whether a number is {@link #written(ComplexAlgebraicNumber) written} with rational numbers, roots (of numbers
     * that are written with roots too) and {@code i} only, and not with the generator of a field that is not a root,
     * like {@code α}, the root of {@code 8 x³ - 6 x + 1}.
     *
     * @since 1.1
     */
    public static boolean withRoots(ComplexAlgebraicNumber number) {
        return withRoots(number.getReal()) && withRoots(number.getImaginary());
    }

    private static boolean withRoots(AlgebraicNumber number) {
        if (number.isRational()) {
            return true;
        }
        for (Map<AlgebraicNumber, Integer> product : number.terms().keySet()) {
            for (AlgebraicNumber generator : product.keySet()) {
                Optional<AlgebraicNumber> radicand = generator.getStructure().getRadicand();
                if (radicand.isEmpty() || !withRoots(radicand.get())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * The expression, with every number in it that is not an integer written as an expression of integers, square
     * roots and {@code i}.
     */
    public static Expression<ComplexAlgebraicNumber> written(Expression<ComplexAlgebraicNumber> expression) {
        if (expression instanceof Value<ComplexAlgebraicNumber> value) {
            return written(value.getValue());
        }
        if (expression instanceof IntPowerOperation<ComplexAlgebraicNumber> power) {
            return new IntPowerOperation<>(written(power.getLeft()), written(power.getRight()), power.getMaxExponent());
        }
        if (expression instanceof BinaryOperation<ComplexAlgebraicNumber> binary) {
            if ((binary.getOperator() == ADDITION || binary.getOperator() == SUBTRACTION) && binary.getRight() instanceof Value<ComplexAlgebraicNumber>) {
                // x - (√2 / 2 + √2 i / 2) as x - √2 / 2 - √2 i / 2
                return appended(written(binary.getLeft()), binary.getOperator(), written(binary.getRight()));
            }
            return new BinaryOperation<>(binary.getOperator(), written(binary.getLeft()), written(binary.getRight()));
        }
        if (expression instanceof UnaryOperation<ComplexAlgebraicNumber> unary) {
            return new UnaryOperation<>(unary.getOperator(), written(unary.getOperand()));
        }
        if (expression instanceof FunctionApplication<ComplexAlgebraicNumber> application) {
            return new FunctionApplication<>(application.getFunction(), written(application.getArgument()));
        }
        return expression;
    }

    /**
     * {@code a + b} or {@code a - b}, with the terms of {@code b}, if it is a sum, as terms of it.
     */
    private static Expression<ComplexAlgebraicNumber> appended(Expression<ComplexAlgebraicNumber> a, AlgebraicBinaryOperator operator, Expression<ComplexAlgebraicNumber> b) {
        if (b instanceof BinaryOperation<ComplexAlgebraicNumber> sum && (sum.getOperator() == ADDITION || sum.getOperator() == SUBTRACTION)) {
            AlgebraicBinaryOperator last = operator == SUBTRACTION ? (sum.getOperator() == ADDITION ? SUBTRACTION : ADDITION) : sum.getOperator();
            return new BinaryOperation<>(last, appended(a, operator, sum.getLeft()), sum.getRight());
        }
        if (b instanceof UnaryOperation<ComplexAlgebraicNumber> negation && negation.getOperator() == NEGATION) {
            return new BinaryOperation<>(operator == SUBTRACTION ? ADDITION : SUBTRACTION, a, negation.getOperand());
        }
        if (b instanceof BinaryOperation<ComplexAlgebraicNumber> quotient && quotient.getOperator() == DIVISION
            && quotient.getLeft() instanceof UnaryOperation<ComplexAlgebraicNumber> negation && negation.getOperator() == NEGATION) {
            // a - -b / c as a + b / c
            return new BinaryOperation<>(operator == SUBTRACTION ? ADDITION : SUBTRACTION, a, new BinaryOperation<>(DIVISION, negation.getOperand(), quotient.getRight()));
        }
        return new BinaryOperation<>(operator, a, b);
    }

    /**
     * The number, as {@code a + b i}, with {@code a} and {@code b} written with square roots.
     */
    public static Expression<ComplexAlgebraicNumber> written(ComplexAlgebraicNumber number) {
        AlgebraicNumber real = number.getReal();
        AlgebraicNumber imaginary = number.getImaginary();
        if (imaginary.isZero()) {
            return written(real);
        }
        Value<ComplexAlgebraicNumber> i = new Value<>(FIELD.i());
        boolean negative = imaginary.signum() < 0;
        if (negative) {
            imaginary = imaginary.negation();
        }
        Expression<ComplexAlgebraicNumber> imaginaryPart;
        if (imaginary.isOne()) {
            imaginaryPart = i;
        } else {
            Expression<ComplexAlgebraicNumber> b = written(imaginary);
            // i / 3, rather than (1 / 3) i
            if (b instanceof BinaryOperation<ComplexAlgebraicNumber> quotient && quotient.getOperator() == DIVISION) {
                Expression<ComplexAlgebraicNumber> numerator = quotient.getLeft();
                imaginaryPart = new BinaryOperation<>(DIVISION, isOne(numerator) ? i : new BinaryOperation<>(MULTIPLICATION, numerator, i), quotient.getRight());
            } else {
                imaginaryPart = new BinaryOperation<>(MULTIPLICATION, b, i);
            }
        }
        if (real.isZero()) {
            return negative ? new UnaryOperation<>(NEGATION, imaginaryPart) : imaginaryPart;
        }
        return new BinaryOperation<>(negative ? SUBTRACTION : ADDITION, written(real), imaginaryPart);
    }

    /**
     * A real algebraic number, as the sum of its {@link AlgebraicNumber#terms()}: rational numbers, as integers divided
     * by integers, times products of square roots (or of other generators, as numbers). With a positive term first, if
     * there is one.
     */
    public static Expression<ComplexAlgebraicNumber> written(AlgebraicNumber number) {
        if (number.isRational()) {
            return rational(number.toRational());
        }
        return written(number.terms());
    }

    /**
     * The sum, and, if it has more than one term, and a square root {@code h} of a rational number is a factor of all of
     * them, as {@code (s) h}: {@code (∛4 - ∛2) √3}, with the rational number by which all terms of {@code s} can be
     * divided taken out too: {@code √3 ∛4 / 2 - √3 ∛2 / 2} is {@code (∛4 - ∛2) √3 / 2}.
     */
    private static Expression<ComplexAlgebraicNumber> written(Map<Map<AlgebraicNumber, Integer>, RationalNumber> sum) {
        if (sum.isEmpty()) {
            return integer(0);
        }
        if (sum.size() > 1) {
            Optional<AlgebraicNumber> h = commonSquareRoot(sum);
            if (h.isPresent()) {
                Map<Map<AlgebraicNumber, Integer>, RationalNumber> inner = new LinkedHashMap<>();
                sum.forEach((key, c) -> {
                    Map<AlgebraicNumber, Integer> k = new LinkedHashMap<>(key);
                    k.remove(h.get());
                    inner.put(Map.copyOf(k), c);
                });
                List<Term> terms = terms(inner);
                BigInteger numerators = BigInteger.ZERO;
                BigInteger denominators = BigInteger.ONE;
                for (Term term : terms) {
                    numerators = numerators.gcd(term.coefficient().getNumerator());
                    BigInteger d = term.coefficient().getDenominator();
                    denominators = IntegerUtils.lcm(denominators, d);
                }
                RationalNumber content = RationalNumber.of(numerators, denominators);
                List<Term> divided = terms.stream().map(t -> new Term(t.coefficient().dividedBy(content), t.product())).toList();
                return times(content, new BinaryOperation<>(MULTIPLICATION, sum(divided), generator(h.get(), 1)));
            }
        }
        return sum(terms(sum));
    }

    /**
     * A term of a sum: a rational number times a product, which is {@code null} for {@code 1}.
     */
    private record Term(RationalNumber coefficient, Expression<ComplexAlgebraicNumber> product) {
    }

    /**
     * The terms, with a positive one first, if there is one, like {@code √3 - √2}, and not {@code -√2 + √3}.
     */
    private static Expression<ComplexAlgebraicNumber> sum(List<Term> list) {
        List<Term> terms = new ArrayList<>(list);
        if (terms.get(0).coefficient().signum() < 0) {
            terms.stream().filter(t -> t.coefficient().signum() > 0).findFirst().ifPresent(positive -> {
                terms.remove(positive);
                terms.add(0, positive);
            });
        }
        Expression<ComplexAlgebraicNumber> result = null;
        for (Term term : terms) {
            RationalNumber c = term.coefficient();
            boolean negative = result != null && c.signum() < 0;
            if (negative) {
                c = c.negation();
            }
            Expression<ComplexAlgebraicNumber> written = times(c, term.product());
            result = result == null ? written : new BinaryOperation<>(negative ? SUBTRACTION : ADDITION, result, written);
        }
        return result;
    }

    /**
     * The terms of a sum of products of powers of generators, with those that are {@link #regrouped regrouped} as one.
     */
    private static List<Term> terms(Map<Map<AlgebraicNumber, Integer>, RationalNumber> sum) {
        Optional<List<Term>> regrouped = regrouped(sum);
        if (regrouped.isPresent()) {
            return regrouped.get();
        }
        List<Term> result = new ArrayList<>();
        for (Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber> term : sum.entrySet()) {
            Expression<ComplexAlgebraicNumber> product = null;
            List<Map.Entry<AlgebraicNumber, Integer>> factors = new ArrayList<>(term.getKey().entrySet());
            factors.sort(Comparator.comparing(f -> f.getKey().toString()));
            for (Map.Entry<AlgebraicNumber, Integer> factor : factors) {
                Expression<ComplexAlgebraicNumber> generator = generator(factor.getKey(), factor.getValue());
                product = product == null ? generator : new BinaryOperation<>(MULTIPLICATION, product, generator);
            }
            result.add(new Term(term.getValue(), product));
        }
        return result;
    }

    /**
     * The terms with the same power {@code gᵏ} of a root {@code g = ⁿ√r} of a number {@code r} that is not rational,
     * as one root: {@code c gᵏ = ⁿ√(cⁿ rᵏ)}, if {@code c} is a sum, and {@code cⁿ rᵏ} has no more terms than it (our
     * choice), with the {@code n}-th powers of the rational numbers in it taken out. So {@code -9 g² / 2 - √93 g² / 2}, for {@code g = ∛(√93 / 18 - 1 / 2)}, which is how
     * {@code -1 / (3 g)} is written in the field of {@code g}, is {@code -∛(√93 / 18 + 1 / 2)}, as in Cardano's formula.
     */
    private static Optional<List<Term>> regrouped(Map<Map<AlgebraicNumber, Integer>, RationalNumber> terms) {
        Set<AlgebraicNumber> generators = new LinkedHashSet<>();
        terms.keySet().forEach(k -> generators.addAll(k.keySet()));
        for (AlgebraicNumber g : generators) {
            Optional<AlgebraicNumber> r = g.getStructure().getRadicand();
            if (r.isEmpty() || r.get().isRational()) {
                continue;
            }
            int n = g.getStructure().getRootIndex();
            for (int k = 1; k < n; k++) {
                AlgebraicNumber c = null;
                int count = 0;
                Map<Map<AlgebraicNumber, Integer>, RationalNumber> rest = new LinkedHashMap<>();
                for (Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber> term : terms.entrySet()) {
                    if (term.getKey().getOrDefault(g, 0) != k) {
                        rest.put(term.getKey(), term.getValue());
                        continue;
                    }
                    AlgebraicNumber product = RealAlgebraicNumbers.INSTANCE.of(term.getValue());
                    for (Map.Entry<AlgebraicNumber, Integer> factor : term.getKey().entrySet()) {
                        if (!factor.getKey().equals(g)) {
                            product = product.times(factor.getKey().pow(factor.getValue()));
                        }
                    }
                    c = c == null ? product : c.plus(product);
                    count++;
                }
                if (count < 2) {
                    continue;
                }
                AlgebraicNumber radicand = c.pow(n).times(r.get().pow(k));
                if (radicand.terms().size() > count) {
                    continue;
                }
                // of an even n, cⁿ rᵏ is positive, and g too, so c gᵏ has the sign of c
                boolean negative = n % 2 == 0 ? c.signum() < 0 : radicand.signum() < 0;
                if (radicand.signum() < 0) {
                    radicand = radicand.negation();
                }
                // a square root h = √s in all terms out of it, for odd n: ⁿ√(h S) = h ⁿ√(S / s^((n - 1) / 2))
                Expression<ComplexAlgebraicNumber> factor = null;
                if (n % 2 == 1) {
                    Optional<AlgebraicNumber> h = commonSquareRoot(radicand.terms());
                    if (h.isPresent()) {
                        RationalNumber square = h.get().getStructure().getRadicand().orElseThrow().toRational();
                        radicand = radicand.dividedBy(h.get()).times(square.pow((n - 1) / 2).reciprocal());
                        factor = generator(h.get(), 1);
                    }
                }
                // the n-th powers out of the rational numbers in it: ∛(1 / 16 + √93 / 144) = ∛(1 / 2 + √93 / 18) / 2
                BigInteger numerators = BigInteger.ZERO;
                BigInteger denominators = BigInteger.ONE;
                for (RationalNumber coefficient : radicand.terms().values()) {
                    numerators = numerators.gcd(coefficient.getNumerator());
                    BigInteger d = coefficient.getDenominator();
                    denominators = IntegerUtils.lcm(denominators, d);
                }
                RationalNumber outside = RationalNumber.of(
                    IntegerUtils.simplifiedRoot(numerators.abs(), n, MAX_PRIME).outside(),
                    IntegerUtils.simplifiedRoot(denominators, n, MAX_PRIME).outside());
                radicand = radicand.times(outside.reciprocal().pow(n));
                Expression<ComplexAlgebraicNumber> root = root(written(radicand), n);
                List<Term> result = rest.isEmpty() ? new ArrayList<>() : new ArrayList<>(terms(rest));
                result.add(new Term(negative ? outside.negation() : outside, factor == null ? root : new BinaryOperation<>(MULTIPLICATION, factor, root)));
                return Optional.of(result);
            }
        }
        return Optional.empty();
    }

    /**
     * The square root of a rational number that is a factor of every term, once, if there is one.
     */
    private static Optional<AlgebraicNumber> commonSquareRoot(Map<Map<AlgebraicNumber, Integer>, RationalNumber> terms) {
        Set<AlgebraicNumber> common = null;
        for (Map<AlgebraicNumber, Integer> product : terms.keySet()) {
            Set<AlgebraicNumber> once = new LinkedHashSet<>();
            product.forEach((g, e) -> {
                if (e == 1 && g.getStructure().getRootIndex() == 2 && g.getStructure().getDegree() == 2
                    && g.getStructure().getRadicand().filter(AlgebraicNumber::isRational).isPresent()) {
                    once.add(g);
                }
            });
            if (common == null) {
                common = once;
            } else {
                common.retainAll(once);
            }
        }
        return common == null ? Optional.empty() : common.stream().findFirst();
    }

    /**
     * {@code c} times the product, as {@code p product / q}, for {@code c = p / q}.
     */
    private static Expression<ComplexAlgebraicNumber> times(RationalNumber c, Expression<ComplexAlgebraicNumber> product) {
        if (product == null) {
            return rational(c);
        }
        Expression<ComplexAlgebraicNumber> result = product;
        if (c.getNumerator().abs().equals(BigInteger.ONE)) {
            if (c.signum() < 0) {
                result = new UnaryOperation<>(NEGATION, result);
            }
        } else {
            result = new BinaryOperation<>(MULTIPLICATION, integer(c.getNumerator()), result);
        }
        if (!c.getDenominator().equals(BigInteger.ONE)) {
            result = new BinaryOperation<>(DIVISION, result, integer(c.getDenominator()));
        }
        return result;
    }

    /**
     * A power of a generator: of the root of an integer as the root of the power of it, {@code ∛4} rather than
     * {@code (∛2)²}, and {@code √2} rather than {@code (∜2)²}.
     */
    private static Expression<ComplexAlgebraicNumber> generator(AlgebraicNumber generator, int exponent) {
        Optional<AlgebraicNumber> radicand = generator.getStructure().getRadicand();
        if (exponent > 1 && radicand.isPresent() && radicand.get().isRational()
            && radicand.get().toRational().getDenominator().equals(BigInteger.ONE)) {
            int n = generator.getStructure().getRootIndex();
            int g = IntegerUtils.gcd(n, exponent);
            return root(new Value<>(ComplexAlgebraicNumber.of(RationalNumber.of(radicand.get().toRational().getNumerator().pow(exponent / g)))), n / g);
        }
        Expression<ComplexAlgebraicNumber> result = generator(generator);
        return exponent > 1 ? new IntPowerOperation<>(result, integer(exponent)) : result;
    }

    /**
     * The {@code n}-th root: {@code √u}, or, as a power, {@code u^(1 / n)}, which is written {@code ∛u}.
     */
    private static Expression<ComplexAlgebraicNumber> root(Expression<ComplexAlgebraicNumber> radicand, int n) {
        if (n == 1) {
            return radicand;
        }
        if (n == 2) {
            return new UnaryOperation<>(SQRT, radicand);
        }
        return new BinaryOperation<>(POWER, radicand, new BinaryOperation<>(DIVISION, integer(1), integer(n)));
    }

    /**
     * A generator, as the root of its radicand, if it is one: {@code √2}, or {@code ∛2}.
     */
    private static Expression<ComplexAlgebraicNumber> generator(AlgebraicNumber generator) {
        Optional<AlgebraicNumber> radicand = generator.getStructure().getRadicand();
        if (radicand.isPresent()) {
            return root(written(radicand.get()), generator.getStructure().getRootIndex());
        }
        return new Value<>(ComplexAlgebraicNumber.of(generator, generator.getStructure().zero()));
    }

    private static boolean isOne(Expression<ComplexAlgebraicNumber> expression) {
        return expression instanceof Value<ComplexAlgebraicNumber> value && value.getValue().isOne();
    }

    private static Expression<ComplexAlgebraicNumber> rational(RationalNumber r) {
        if (r.getDenominator().equals(BigInteger.ONE)) {
            return integer(r.getNumerator());
        }
        return new BinaryOperation<>(DIVISION, integer(r.getNumerator()), integer(r.getDenominator()));
    }

    private static Value<ComplexAlgebraicNumber> integer(long i) {
        return integer(BigInteger.valueOf(i));
    }

    private static Value<ComplexAlgebraicNumber> integer(BigInteger i) {
        return new Value<>(ComplexAlgebraicNumber.of(RationalNumber.of(i)));
    }
}

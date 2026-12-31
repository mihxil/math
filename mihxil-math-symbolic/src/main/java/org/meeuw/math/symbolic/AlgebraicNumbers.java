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

import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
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

    private AlgebraicNumbers() {
    }

    /**
     * The principal {@code n}-th root of a number, if that is written with roots ({@link #withRoots}), and if it is
     * calculated quickly: always of non-negative real numbers, and else only of those of which the real and imaginary
     * parts are rational, or square roots of rational numbers, or sums of those, in fields of a degree of at most
     * {@code 2} (our choice: the {@link ComplexAlgebraicNumber#exactRoot(int) calculation} of the roots of others needs a
     * field of a high degree, and is slow).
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
        ComplexAlgebraicNumber root = number.exactRoot(n);
        return withRoots(root) ? Optional.of(root) : Optional.empty();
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
        Expression<ComplexAlgebraicNumber> result = null;
        List<Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber>> terms = new ArrayList<>(number.terms().entrySet());
        if (terms.get(0).getValue().signum() < 0) {
            // a positive term first, like √3 - √2, and not -√2 + √3
            terms.stream().filter(t -> t.getValue().signum() > 0).findFirst().ifPresent(positive -> {
                terms.remove(positive);
                terms.add(0, positive);
            });
        }
        for (Map.Entry<Map<AlgebraicNumber, Integer>, RationalNumber> term : terms) {
            RationalNumber c = term.getValue();
            boolean negative = result != null && c.signum() < 0;
            if (negative) {
                c = c.negation();
            }
            Expression<ComplexAlgebraicNumber> product = null;
            List<Map.Entry<AlgebraicNumber, Integer>> factors = new ArrayList<>(term.getKey().entrySet());
            factors.sort(Comparator.comparing(f -> f.getKey().toString()));
            for (Map.Entry<AlgebraicNumber, Integer> factor : factors) {
                Expression<ComplexAlgebraicNumber> generator = generator(factor.getKey(), factor.getValue());
                product = product == null ? generator : new BinaryOperation<>(MULTIPLICATION, product, generator);
            }
            Expression<ComplexAlgebraicNumber> written = times(c, product);
            result = result == null ? written : new BinaryOperation<>(negative ? SUBTRACTION : ADDITION, result, written);
        }
        return result;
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
            int g = BigInteger.valueOf(n).gcd(BigInteger.valueOf(exponent)).intValue();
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

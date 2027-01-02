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
package org.meeuw.math.arithmetic.ast;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.Optional;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.operators.BasicAlgebraicBinaryOperator;
import org.meeuw.math.operators.BasicAlgebraicIntOperator;

import static org.meeuw.configuration.ConfigurationService.getConfigurationAspect;

/**
 * {@code a^n} in a structure without a {@link BasicAlgebraicBinaryOperator#POWER power} of two of its elements, but with
 * an {@link BasicAlgebraicIntOperator#POWER integer power}, like the rational numbers: the exponent must be an integer
 * then, or, of an element with {@link ExactRootElement exact roots}, like the algebraic numbers, a fraction
 * {@code p / q}, of which the power is {@code (ᵠ√a)ᵖ}, the principal value: {@code 8^(2/3)} is {@code 4}. It is written
 * as a power of two elements.
 *
 * @param <E> the type of the elements
 * @since 1.1
 */
@EqualsAndHashCode(callSuper = true)
public class IntPowerOperation<E extends AlgebraicElement<E>> extends BinaryOperation<E> {

    /**
     * The largest absolute value the exponent may have.
     */
    @Getter
    private final int maxExponent;

    /**
     * With any exponent that fits in an {@code int}.
     */
    public IntPowerOperation(Expression<E> base, Expression<E> exponent) {
        this(base, exponent, Integer.MAX_VALUE);
    }

    /**
     * @param maxExponent the largest absolute value the exponent may have, to keep results from becoming too large
     *                    to calculate
     */
    public IntPowerOperation(Expression<E> base, Expression<E> exponent, int maxExponent) {
        super(BasicAlgebraicBinaryOperator.POWER, base, exponent);
        this.maxExponent = maxExponent;
    }

    /**
     * @throws IllegalPowerException if the exponent is not an integer, nor a fraction of which the root can be taken
     *         exactly (with a denominator of at most {@link EvaluationConfiguration#getMaxRootIndex()}), or if its
     *         numerator is larger than the {@link #getMaxExponent() maximum}
     */
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public E eval() {
        E exponent = getRight().eval();
        E base = getLeft().eval();
        Optional<Long> integer = integer(exponent);
        long n;
        int root = 1;
        if (integer.isPresent()) {
            n = integer.get();
        } else if (base instanceof ExactRootElement && exponent instanceof AdditiveGroupElement fraction) {
            // the smallest q for which q times the exponent is an integer
            int max = getConfigurationAspect(EvaluationConfiguration.class).getMaxRootIndex();
            Optional<Long> numerator = Optional.empty();
            for (int q = 2; q <= max && numerator.isEmpty(); q++) {
                numerator = integer((E) fraction.repeatedPlus(q));
                root = q;
            }
            n = numerator.orElseThrow(() -> notInteger(exponent));
        } else {
            throw notInteger(exponent);
        }
        if (Math.abs(n) > maxExponent) {
            throw new IllegalPowerException("The exponent is larger than " + maxExponent + ": " + exponent, getLeft() + "^" + exponent);
        }
        if (root > 1) {
            base = (E) ((ExactRootElement) base).exactRoot(root);
        }
        return BasicAlgebraicIntOperator.POWER.apply(base, (int) n);
    }

    private IllegalPowerException notInteger(E exponent) {
        return new IllegalPowerException("The exponent is not an integer: " + exponent, getLeft() + "^" + exponent);
    }

    /**
     * The exponent as an integer: a {@link Number} that is one, or else an element that is written as one, and is
     * equal to that integer as an element of its structure (like the complex number {@code 2}).
     */
    private Optional<Long> integer(E exponent) {
        if (exponent instanceof Number number) {
            if (number.doubleValue() == Math.rint(number.doubleValue())) {
                return Optional.of(number.longValue());
            }
        } else {
            String text = exponent.toString().strip();
            if (text.matches("-?\\d{1,18}")) {
                try {
                    if (exponent.getStructure().fromString(text).equals(exponent)) {
                        return Optional.of(Long.parseLong(text));
                    }
                } catch (RuntimeException e) {
                    // not an integer then
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public BinaryOperation<E> canonize(AlgebraicStructure<E> structure) {
        Expression<E> left = getLeft().canonize(structure);
        Expression<E> right = getRight().canonize(structure);
        return left == getLeft() && right == getRight() ? this : new IntPowerOperation<>(left, right, maxExponent);
    }
}

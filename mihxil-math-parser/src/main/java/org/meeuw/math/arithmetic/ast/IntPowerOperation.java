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

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.operators.BasicAlgebraicBinaryOperator;
import org.meeuw.math.operators.BasicAlgebraicIntOperator;

/**
 * {@code a^n} in a structure without a {@link BasicAlgebraicBinaryOperator#POWER power} of two of its elements, but with
 * an {@link BasicAlgebraicIntOperator#POWER integer power}, like the rational numbers: the exponent must be an integer
 * then. It is written as a power of two elements.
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
     * @throws IllegalPowerException if the exponent is not an integer, or if it is larger than the
     *         {@link #getMaxExponent() maximum}
     */
    @Override
    public E eval() {
        E exponent = getRight().eval();
        if (!(exponent instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())) {
            throw new IllegalPowerException("The exponent is not an integer: " + exponent, getLeft() + "^" + exponent);
        }
        if (Math.abs(number.doubleValue()) > maxExponent) {
            throw new IllegalPowerException("The exponent is larger than " + maxExponent + ": " + exponent, getLeft() + "^" + exponent);
        }
        return BasicAlgebraicIntOperator.POWER.apply(getLeft().eval(), number.intValue());
    }

    @Override
    public BinaryOperation<E> canonize(AlgebraicStructure<E> structure) {
        Expression<E> left = getLeft().canonize(structure);
        Expression<E> right = getRight().canonize(structure);
        return left == getLeft() && right == getRight() ? this : new IntPowerOperation<>(left, right, maxExponent);
    }
}

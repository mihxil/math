/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.math.numbers;

import java.math.*;

import java.util.*;

import org.meeuw.math.exceptions.IllegalLogarithmException;
import org.meeuw.math.exceptions.NotFiniteException;
import org.meeuw.math.text.SplitNumber;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

/**
 * This interface generalises numeric operations for  {@link BigDecimal} and {@link Double}.
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public interface NumberOperations<N extends Number> {

    @SuppressWarnings("unchecked")
    static <N extends Number> NumberOperations<N> of(N n) {
        if (n instanceof BigDecimal) {
            return (NumberOperations<N>) BigDecimalOperations.INSTANCE;
        } else {
            return (NumberOperations<N>) DoubleOperations.INSTANCE;
        }
    }
    static <N extends Number> NumberOperations<N> ofClass(Class<N> numberClass) {
        if (BigDecimal.class.isAssignableFrom(numberClass)) {
            return (NumberOperations<N>) BigDecimalOperations.INSTANCE;
        } else {
            return (NumberOperations<N>) DoubleOperations.INSTANCE;
        }
    }

    /**
     * The uncertainty relative to the size of the value, about {@code Δa / (|a| + Δa)}. That the uncertainty is added to
     * the size is our choice: so it is also defined for zero, and at most 1.
     */
    N  getFractionalUncertainty(N value, N unc);

    N sqr(N v);

    UncertainNumber<N> sqrt(N radicand);

    /**
     * Calculates the n'th root of radicant.
     */
    UncertainNumber<N> root(N radicand, int n);


    N abs(N v);

    UncertainNumber<N> reciprocal(N v);

    N negate(N v);

    N multiply(N n1, N n2);

    @SuppressWarnings("unchecked")
    N multiply(N... n1);

    UncertainNumber<N> ln(N n) throws IllegalLogarithmException;

     N multiply(N n1, int n2);

    N multiply(N n1, Factor factor);

    N round(N number, MathContext mathContext);


    default N scaleByPowerOfTen(N number, int exponent) {
        return scaleByPowerOfTenExact(number, exponent);
    }


    default Optional<SplitNumber<N>> split(N number) {

        if (number == null) {
            return Optional.empty();
        }
        if (!isFinite(number)) {
            throw new NotFiniteException("Not a finite number: " + number);
        }
        if (isZero(number)) {
            return Optional.empty();
        }

        boolean negative = signum( number) < 0;
        N coefficient = abs(number);

        int exponent    = 0;
        if (!isZero(coefficient)) {
            exponent = orderOfMagnitude(coefficient).getAsInt();
            coefficient = scaleByPowerOfTenExact(coefficient, -1 * exponent);
        }
        if (negative) { // put sign back
            coefficient = negate(coefficient);
        }
        // This is kind of a hack. Perhaps the whole thing must be redone.
        while(coefficient.intValue() >= 10) {
            coefficient = scaleByPowerOfTenExact(coefficient, -1);
            exponent++;
        }

        return Optional.of(new SplitNumber<>(this, coefficient, exponent));
    }

    N scaleByPowerOfTenExact(N number, int exponent);

    /**
     * The order of magnitude of the given number, i.e. the exponent of its highest decimal digit.
     * @return empty if the number is zero
     */
    OptionalInt orderOfMagnitude(N in);

    N multiply(N n1, BigInteger n2);

    default UncertainNumber<N> multiply(N n2, int n, int d) {
        return divide(multiply(n2, n), d);
    }

    UncertainNumber<N> multiplyPrimitiveDouble(N n2, double d);

    UncertainNumber<N> divide(N n1, N n2);

    UncertainNumber<N> divide(N n1, int n2);

    N divideInt(N n1, int n2);

    N add(N n1, N n2);

    @SuppressWarnings("unchecked")
    N add(N... n);

    default N minus(N n1, N n2) {
        return add(n1, negate(n2));
    }

    N pow(N n1, int exponent);

    UncertainNumber<N> exp(N e);

    UncertainNumber<N> pow(N n1, N exponent);

    boolean lt(N n1, N n2);

    boolean lt(N n1, long i);

    boolean lte(N n1, N n2);

    default boolean gt(N n1, N n2) {
        return ! lte(n1, n2);
    }

    default boolean gte(N n1, N n2) {
        return ! lt(n1, n2);
    }
    boolean gte(N n1, long i);


    default int compare(N n1, N n2) {
        if (lt(n1, n2)) {
            return -1;
        } else if (gt(n1, n2)) {
            return 1;
        } else {
            return 0;
        }
    }

    @SuppressWarnings({"varargs", "unchecked"})
    default N max(N... n) {
        return Arrays.stream(n).max(this::compare).orElse(null);
    }


    @SuppressWarnings("unchecked")
    default N min(N... n) {
        return Arrays.stream(n).min(this::compare).orElse(null);
    }

    boolean isFinite(N n1);

    boolean isNaN(N n1);

    int signum(N n);

    BigDecimal bigDecimalValue(N n);

    UncertainNumber<N> sin(N n);

    UncertainNumber<N> asin(N n);

    UncertainNumber<N> cos(N n);

    UncertainNumber<N> acos(N n);

    UncertainNumber<N> tan(N n);

    UncertainNumber<N> atan2(N y, N x);


    boolean isZero(N n);

    N fromString(String s);

    N zero();

    /**
     * @since 0.19
     */
    int precision(N coefficient);


}

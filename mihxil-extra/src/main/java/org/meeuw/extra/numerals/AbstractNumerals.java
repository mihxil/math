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
package org.meeuw.extra.numerals;

import java.math.*;

import org.meeuw.math.text.configuration.NumeralsConfiguration;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.text.numerals.RadixNumerals;
import org.meeuw.math.uncertainnumbers.UncertainDouble;

/**
 * What the numerals have in common: the sign, and the notation for numbers that are too large or too small for them. None of
 * these are historical: they are our own additions, made of the numerals themselves. E.g. {@code VI × X^XXIII} for 6·10²³,
 * and {@code VI / X^IX} for 6·10⁻⁹.
 *
 * @since 1.1
 */
abstract class AbstractNumerals implements Numerals {

    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    @Override
    public final String format(UncertainDouble<?> number) {
        BigDecimal value = BigDecimal.valueOf(number.doubleValue());
        return format(value, RadixNumerals.tolerance(value, number.isExact() ? 0 : number.doubleUncertainty()));
    }


    static boolean isInteger(BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 0;
    }

    /**
     * @param value     the value to write
     * @param tolerance how much the result may differ from the value. If the notation is not precise enough, it may differ more.
     */
    final String format(BigDecimal value, BigDecimal tolerance) {
        if (value.signum() == 0) {
            return zero();
        }
        if (value.signum() < 0) {
            return negative(format(value.negate(), tolerance));
        }
        tolerance = tolerance.min(value.multiply(BigDecimal.valueOf(NumeralsConfiguration.get().getMaximalTolerance())));
        BigDecimal rounded = round(value, tolerance);
        if (rounded.compareTo(upperBound()) >= 0 || rounded.compareTo(lowerBound()) < 0) {
            return power(rounded);
        }
        return positive(value, tolerance);
    }

    /**
     * Rounds to the largest power of ten that doesn't differ more than the tolerance, but to at least one digit.
     */
    static BigDecimal round(BigDecimal value, BigDecimal tolerance) {
        if (tolerance.signum() == 0) {
            return value;
        }
        int scale = tolerance.multiply(TWO).round(new MathContext(1, RoundingMode.DOWN)).stripTrailingZeros().scale();
        // at least one digit must remain
        scale = Math.max(scale, 1 - (value.precision() - value.scale()));
        while (value.setScale(scale, RoundingMode.HALF_UP).subtract(value).abs().compareTo(tolerance) > 0) {
            scale++;
        }
        return value.setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * Our own notation, as some digits multiplied with or divided by a power of ten.
     */
    private String power(BigDecimal value) {
        BigDecimal stripped = value.round(new MathContext(4)).stripTrailingZeros();
        int exponent = -stripped.scale();
        String digits = positive(new BigDecimal(stripped.unscaledValue()), BigDecimal.ZERO);
        return digits + (exponent < 0 ? " / " : " × ") + positive(BigDecimal.TEN, BigDecimal.ZERO) + "^"
            + positive(BigDecimal.valueOf(Math.abs(exponent)), BigDecimal.ZERO);
    }

    abstract String zero();

    /** Makes a written positive value negative. */
    String negative(String positive) {
        return "-" + positive;
    }

    /** The first value that is too large. At least a million, and integers below it can be written exactly. */
    abstract BigDecimal upperBound();

    /** The smallest value that can be written with a reasonable precision. */
    abstract BigDecimal lowerBound();

    /** Writes a value that is positive and within the bounds. */
    abstract String positive(BigDecimal value, BigDecimal tolerance);
}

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

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.math.*;
import java.util.LinkedList;
import java.util.List;

import org.meeuw.math.text.TextUtils;
import org.meeuw.math.text.numerals.*;
import org.meeuw.math.uncertainnumbers.UncertainDouble;

/**
 * Modern positional numerals, which are written like {@link RadixNumerals}, so with a point before the fraction, and a power of the base
 * for numbers that would need a lot of zeros. But the digits are different, and may be negative.
 *
 * @since 1.1
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
abstract class PointNumerals implements Numerals {

    /** However uncertain a value is, something must be written. */
    private static final BigDecimal MAX_TOLERANCE = new BigDecimal("0.05");

    /** Larger integers are not exact in a double, so further digits have no meaning. */
    private static final BigDecimal MAX_EXACT = BigDecimal.valueOf(2).pow(53);

    /** Smaller values than this power of the base are not written as a plain fraction. */
    private static final int MIN_EXPONENT = -4;

    private final int base;

    /** The value of the smallest digit. Normally zero, but if it is negative, no minus sign is needed. */
    private final int smallestDigit;

    abstract String digit(int value);

    /** Makes an exponent of the given numeral. */
    abstract String exponent(String numeral);

    /** Marks the numeral as one of this kind, if that isn't obvious from the digits. */
    String mark(String numeral, boolean power) {
        return numeral;
    }

    @Override
    public final String format(UncertainDouble<?> number) {
        double value = number.doubleValue();
        if (!Double.isFinite(value)) {
            return Double.toString(value);
        }
        if (value < 0 && smallestDigit == 0) {
            return "-" + format(BigDecimal.valueOf(-value), number);
        }
        return format(BigDecimal.valueOf(value), number);
    }

    private String format(BigDecimal value, UncertainDouble<?> number) {
        if (value.signum() == 0) {
            return mark(digit(0), false);
        }
        BigDecimal tolerance = tolerance(value, number.isExact() ? 0 : number.doubleUncertainty());
        // the number of digits after (or if negative, before) the point to round to
        int scale = tolerance.signum() == 0 ? 0 : -exponent(value.abs());
        while (scale(round(value, scale), -scale).subtract(value).abs().compareTo(tolerance) > 0) {
            scale++;
        }
        List<Integer> digits = digits(round(value, scale).toBigInteger());
        int exponent = digits.size() - 1 - scale;
        if (exponent >= MIN_EXPONENT && scale >= 0) {
            while (digits.size() <= scale) {
                digits.add(0, 0);
            }
            return mark(write(digits, digits.size() - scale), false);
        }
        while (digits.get(digits.size() - 1) == 0) {
            digits.remove(digits.size() - 1);
        }
        return mark(write(digits, 1) + TextUtils.TIMES + digit(1) + digit(0) + exponent(integer(exponent)), true);
    }

    private static BigDecimal tolerance(BigDecimal value, double uncertainty) {
        BigDecimal absolute = value.abs();
        BigDecimal tolerance = AbstractNumerals.tolerance(value, uncertainty);
        if (absolute.compareTo(MAX_EXACT) > 0) {
            tolerance = tolerance.max(absolute.divide(MAX_EXACT, MathContext.DECIMAL64));
        }
        return tolerance.min(absolute.multiply(MAX_TOLERANCE));
    }

    private String integer(int value) {
        if (value < 0 && smallestDigit == 0) {
            return "-" + integer(-value);
        }
        List<Integer> digits = digits(BigInteger.valueOf(value));
        return write(digits, digits.size());
    }

    /** The values of the digits, the most significant one first. */
    private List<Integer> digits(BigInteger value) {
        LinkedList<Integer> digits = new LinkedList<>();
        BigInteger radix = BigInteger.valueOf(base);
        do {
            int digit = value.mod(radix).intValue();
            if (digit >= base + smallestDigit) {
                digit -= base;
            }
            digits.addFirst(digit);
            value = value.subtract(BigInteger.valueOf(digit)).divide(radix);
        } while (value.signum() != 0);
        return digits;
    }

    private String write(List<Integer> digits, int point) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < digits.size(); i++) {
            builder.append(i == point ? "." : "").append(digit(digits.get(i)));
        }
        return builder.toString();
    }

    /** The largest power of the base that is not larger than the value. */
    private int exponent(BigDecimal value) {
        // the logarithm may be slightly off
        int exponent = (int) Math.floor(Math.log(value.doubleValue()) / Math.log(base)) + 1;
        while (scale(BigDecimal.ONE, exponent).compareTo(value) > 0) {
            exponent--;
        }
        return exponent;
    }

    private BigDecimal round(BigDecimal value, int power) {
        BigDecimal factor = BigDecimal.valueOf(base).pow(Math.abs(power));
        return power >= 0 ? value.multiply(factor).setScale(0, RoundingMode.HALF_UP) : value.divide(factor, 0, RoundingMode.HALF_UP);
    }

    /** The value multiplied with a power of the base. */
    private BigDecimal scale(BigDecimal value, int power) {
        BigDecimal factor = BigDecimal.valueOf(base).pow(Math.abs(power));
        return power >= 0 ? value.multiply(factor) : value.divide(factor, MathContext.DECIMAL128);
    }
}

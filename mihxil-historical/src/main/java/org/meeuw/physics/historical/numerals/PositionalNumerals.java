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
package org.meeuw.physics.historical.numerals;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.math.*;

/**
 * Positional numerals with some base, with the digits separated by spaces. A {@code ;} before the fraction is our own addition,
 * none of these numerals had such a thing.
 *
 * @since 1.1
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
abstract class PositionalNumerals extends AbstractNumerals {

    private final BigInteger base;
    private final int maxDigits;
    private final int maxFractionDigits;

    abstract String digit(int value);

    @Override
    final String zero() {
        return digit(0);
    }

    @Override
    final BigDecimal upperBound() {
        return new BigDecimal(base.pow(maxDigits));
    }

    @Override
    final BigDecimal lowerBound() {
        return BigDecimal.ONE.divide(new BigDecimal(base.pow(maxFractionDigits / 2)), MathContext.DECIMAL64);
    }

    @Override
    String positive(BigDecimal value, BigDecimal tolerance) {
        // the number of digits after (or if negative, before) the separator to round to
        int digits = 1 - maxDigits;
        BigDecimal scaled = scale(value, digits);
        while (digits < maxFractionDigits
            && (scaled.signum() == 0 || unscale(scaled, digits).subtract(value).abs().compareTo(tolerance) > 0)) {
            digits++;
            scaled = scale(value, digits);
        }
        BigInteger number = scaled.toBigInteger();
        if (digits < 0) {
            number = number.multiply(base.pow(-digits));
            digits = 0;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < digits || number.signum() > 0; i++) {
            BigInteger[] division = number.divideAndRemainder(base);
            builder.insert(0, digit(division[1].intValue()) + (i == 0 ? "" : i == digits ? " ; " : " "));
            number = division[0];
        }
        return digits > 0 && value.compareTo(BigDecimal.ONE) < 0 && !builder.toString().contains(";") ? zero() + " ; " + builder : builder.toString();
    }

    /** The value, rounded to an integer number of base⁻ᵈⁱᵍⁱᵗˢ */
    private BigDecimal scale(BigDecimal value, int digits) {
        BigDecimal power = new BigDecimal(base.pow(Math.abs(digits)));
        return digits >= 0 ? value.multiply(power).setScale(0, RoundingMode.HALF_UP) : value.divide(power, 0, RoundingMode.HALF_UP);
    }

    private BigDecimal unscale(BigDecimal value, int digits) {
        BigDecimal power = new BigDecimal(base.pow(Math.abs(digits)));
        return digits >= 0 ? value.divide(power, MathContext.DECIMAL128) : value.multiply(power);
    }
}

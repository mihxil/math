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

/**
 * Numerals that write fractions as a sum of different unit fractions, i.e. 'Egyptian fractions'. There may be special signs for 1/2 and 2/3.
 * <p>
 * The unit fractions are found by always taking the largest one that fits, and there are at most four of them. That is our own choice.
 *
 * @since 1.1
 */
abstract class UnitFractionNumerals extends AbstractNumerals {

    private static final int MAX_FRACTIONS = 4;
    /** More precision would result in absurd denominators. */
    private static final BigDecimal PRECISION = new BigDecimal("5e-5");

    /** Writes a positive integer */
    abstract String integer(long value);

    /** Writes 1/denominator */
    abstract String unitFraction(long denominator);

    abstract String twoThirds();

    @Override
    final BigDecimal lowerBound() {
        return new BigDecimal("1e-6");
    }

    @Override
    final String positive(BigDecimal value, BigDecimal tolerance) {
        if (tolerance.compareTo(BigDecimal.ONE) >= 0) {
            return integer(round(value, tolerance).longValue());
        }
        BigDecimal margin = tolerance.max(value.multiply(PRECISION));
        BigDecimal nearest = value.setScale(0, RoundingMode.HALF_UP);
        if (nearest.signum() > 0 && nearest.subtract(value).abs().compareTo(margin) <= 0) {
            return integer(nearest.longValue());
        }
        long integer = value.longValue();
        StringBuilder builder = new StringBuilder(integer == 0 ? "" : integer(integer));
        double rest = value.subtract(BigDecimal.valueOf(integer)).doubleValue();
        double smallest = margin.doubleValue();
        for (int i = 0; i < MAX_FRACTIONS && rest > smallest; i++) {
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            if (i == 0 && rest >= 2d / 3) {
                builder.append(twoThirds());
                rest -= 2d / 3;
            } else {
                long denominator = (long) Math.ceil(1 / rest - 1e-9);
                builder.append(unitFraction(denominator));
                rest -= 1d / denominator;
            }
        }
        return builder.toString();
    }
}

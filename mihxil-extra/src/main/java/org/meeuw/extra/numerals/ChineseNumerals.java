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

import java.math.BigDecimal;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;

/**
 * Chinese counting rod numerals. These are pictures of the rods that were laid on a counting board. It is a decimal positional
 * system: the orientation of the rods alternates, so that adjacent digits can be told apart. The rods of the units, the
 * hundreds, etc. are vertical, and those of the tens, the thousands, etc. are horizontal.
 * <h2>Sources</h2>
 * The system is from Wikipedia. A negative number has a slanted bar through its last digit, for which Unicode has a combining
 * character. The sign {@code 〇} for zero is of later date: in the Han dynasty that position just was left empty.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are the {@code ・} before the fraction, and the notation with powers of ten
 * for numbers from 10¹², or smaller than a ten thousandth. The alternation of the orientation just continues in the fraction.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Counting_rods">Wikipedia: Counting rods</a>
 * @since 1.1
 */
public final class ChineseNumerals extends AbstractNumerals {

    public static final ChineseNumerals INSTANCE = new ChineseNumerals();

    private static final String ZERO = "〇";
    /** The code points before those of the digit one. */
    private static final int HORIZONTAL = 0x1D35F;
    private static final int VERTICAL = 0x1D368;
    private static final char NEGATIVE = '\u20E5';

    private static final Description DESCRIPTION = Description.of(
        "counting rods",
        new Link("Wikipedia: Counting rods", "https://en.wikipedia.org/wiki/Counting_rods")
    );

    private ChineseNumerals() {
    }

    @Override
    public String getName() {
        return "Chinese";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String zero() {
        return ZERO;
    }

    @Override
    String negative(String positive) {
        return positive + NEGATIVE;
    }

    @Override
    BigDecimal upperBound() {
        return new BigDecimal("1e12");
    }

    @Override
    BigDecimal lowerBound() {
        return new BigDecimal("1e-4");
    }

    @Override
    String positive(BigDecimal value, BigDecimal tolerance) {
        BigDecimal rounded = round(value, tolerance).stripTrailingZeros();
        String plain = rounded.toPlainString();
        int point = plain.indexOf('.');
        int units = (point < 0 ? plain.length() : point) - 1;
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) {
            if (i == point) {
                builder.append('・');
            } else {
                int position = i < units ? units - i : i == units ? 0 : i - point;
                builder.append(digit(plain.charAt(i) - '0', position % 2 == 0));
            }
        }
        return builder.toString();
    }

    private static String digit(int digit, boolean vertical) {
        return digit == 0 ? ZERO : Character.toString((vertical ? VERTICAL : HORIZONTAL) + digit);
    }
}

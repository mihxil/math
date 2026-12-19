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

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;

/**
 * Japanese numerals, in kanji. The signs for the powers of ten are written: {@code 二百三十} is two hundreds and three tens. From
 * ten thousand on there is a new sign for every four digits. The digits of a decimal fraction are written one by one, after a
 * {@code ・}.
 * <h2>Sources</h2>
 * All of this is from Wikipedia. <strong>Our own choices</strong>, and not from a source, are the minus sign and the notation
 * with powers of ten for numbers from 10⁵², or smaller than a millionth.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Japanese_numerals">Wikipedia: Japanese numerals</a>
 * @since 1.1
 */
public final class JapaneseNumerals extends AbstractNumerals {

    public static final JapaneseNumerals INSTANCE = new JapaneseNumerals();

    private static final String[] DIGITS = {"〇", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
    private static final String[] TENS = {"", "十", "百", "千"};
    /** Powers of ten thousand */
    private static final String[] MYRIADS = {"", "万", "億", "兆", "京", "垓", "秭", "穣", "溝", "澗", "正", "載", "極"};

    private static final Description DESCRIPTION = Description.of(
        "kanji",
        new Link("Wikipedia: Japanese numerals", "https://en.wikipedia.org/wiki/Japanese_numerals")
    );

    private JapaneseNumerals() {
    }

    @Override
    public String getName() {
        return "Japanese";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String zero() {
        return DIGITS[0];
    }

    @Override
    BigDecimal upperBound() {
        return BigDecimal.TEN.pow(4 * MYRIADS.length);
    }

    @Override
    BigDecimal lowerBound() {
        return new BigDecimal("1e-6");
    }

    @Override
    String positive(BigDecimal value, BigDecimal tolerance) {
        BigDecimal rounded = round(value, tolerance).stripTrailingZeros();
        BigInteger integer = rounded.toBigInteger();
        StringBuilder builder = new StringBuilder(integer.signum() == 0 ? DIGITS[0] : integer(integer.toString()));
        if (rounded.scale() > 0) {
            builder.append('・');
            String plain = rounded.toPlainString();
            plain.substring(plain.indexOf('.') + 1).chars().forEach(c -> builder.append(DIGITS[c - '0']));
        }
        return builder.toString();
    }

    private static String integer(String digits) {
        StringBuilder builder = new StringBuilder();
        boolean empty = true; // whether there are no digits yet in the current group of four
        for (int i = 0; i < digits.length(); i++) {
            int position = digits.length() - i - 1;
            int digit = digits.charAt(i) - '0';
            if (digit > 0) {
                empty = false;
                // a one is not written before ten, hundred and thousand
                builder.append(digit == 1 && position % 4 > 0 ? "" : DIGITS[digit]).append(TENS[position % 4]);
            }
            if (position % 4 == 0) {
                if (!empty) {
                    builder.append(MYRIADS[position / 4]);
                }
                empty = true;
            }
        }
        return builder.toString();
    }
}

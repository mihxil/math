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

/**
 * Greek (Ionic) numerals. The letters of the alphabet are the digits, with separate ones for the units, the tens and the hundreds. Three
 * of them are obsolete as a letter: stigma ({@code ϛ}, 6), koppa ({@code ϟ}, 90) and sampi ({@code ϡ}, 900).
 * <ul>
 *     <li>A mark to the lower left makes thousands: {@code ͵α}, and myriads (10 000) are written before a {@code Μ}.</li>
 *     <li>Integers have a bar over them, to distinguish them from words.</li>
 *     <li>Fractions are sums of different unit fractions: the denominator, followed by a <em>keraia</em>: {@code δʹ} is 1/4. There are
 *     special signs for 1/2 and 2/3.</li>
 * </ul>
 * <h2>Sources</h2>
 * The notations are from Wikipedia. The bar was used in antiquity and the middle ages, in modern Greek integers have a keraia too. The
 * combination that is used here, a bar for the integer and a keraia for the fractions, is the one of a manuscript of
 * Hero of Alexandria that is shown there. A zero only existed in astronomical tables.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are to find the unit fractions by always taking the largest one that fits
 * (and at most four), the minus sign, and the notation with powers of ten for numbers from a hundred million, or smaller than a millionth.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Greek_numerals">Wikipedia: Greek numerals</a>
 * @since 1.1
 */
public final class GreekNumerals extends UnitFractionNumerals {

    public static final GreekNumerals INSTANCE = new GreekNumerals();

    private static final String UNITS = "αβγδεϛζηθ";
    private static final String TENS = "ικλμνξοπϟ";
    private static final String HUNDREDS = "ρστυφχψωϡ";
    private static final char THOUSANDS = '\u0375';
    private static final char KERAIA = '\u0374';
    private static final char OVERLINE = '\u0305';
    private static final char MYRIAD = 'Μ';
    private static final String HALF = "∠";
    private static final String TWO_THIRDS = "γ°";

    private GreekNumerals() {
    }

    @Override
    public String getName() {
        return "Greek";
    }

    @Override
    public String getDescription() {
        return "letters";
    }

    @Override
    String zero() {
        return "𐆊";
    }

    @Override
    BigDecimal upperBound() {
        return BigDecimal.valueOf(100_000_000);
    }

    @Override
    String integer(long value) {
        StringBuilder builder = new StringBuilder();
        for (char c : letters(value).toCharArray()) {
            builder.append(c);
            if (Character.isLowerCase(c)) {
                builder.append(OVERLINE);
            }
        }
        return builder.toString();
    }

    @Override
    String unitFraction(long denominator) {
        return (denominator == 2 ? HALF : letters(denominator)) + KERAIA;
    }

    @Override
    String twoThirds() {
        return TWO_THIRDS + KERAIA;
    }

    private static String letters(long value) {
        if (value >= 10_000) {
            long rest = value % 10_000;
            return letters(value / 10_000) + MYRIAD + (rest == 0 ? "" : " " + letters(rest));
        }
        int thousands = (int) (value / 1000);
        return (thousands == 0 ? "" : THOUSANDS + letter(UNITS, thousands))
            + letter(HUNDREDS, (int) (value / 100 % 10))
            + letter(TENS, (int) (value / 10 % 10))
            + letter(UNITS, (int) (value % 10));
    }

    private static String letter(String letters, int digit) {
        return digit == 0 ? "" : letters.substring(digit - 1, digit);
    }
}

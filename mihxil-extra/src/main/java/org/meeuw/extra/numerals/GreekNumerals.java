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
 * Greek (Ionic) numerals. The letters of the alphabet are the digits, with separate ones for the units, the tens and the hundreds. Three
 * of them are obsolete as a letter: stigma ({@code Ϛ}, 6), koppa ({@code Ϟ}, 90) and sampi ({@code Ϡ}, 900).
 * <p>
 * The letters are capitals, which is how the alphabet was written when the Ionic numerals were used in the classical period, next to the
 * Attic (acrophonic) numerals. Lowercase letters only came in use later: the manuscript below is Byzantine.
 * <ul>
 *     <li>A mark to the lower left makes thousands: {@code ͵Α}, and myriads (10 000) are written before a {@code Μ}.</li>
 *     <li>Integers have a bar over them, to distinguish them from words.</li>
 *     <li>Fractions are sums of different unit fractions: the denominator, followed by a <em>keraia</em>: {@code Δʹ} is 1/4. There are
 *     special signs for 1/2 and 2/3.</li>
 * </ul>
 * <h2>Sources</h2>
 * The notations are from Wikipedia. The bar was used in antiquity and the middle ages, in modern Greek integers have a keraia too. The
 * combination that is used here, a bar for the integer and a keraia for the fractions, is the one of a Byzantine manuscript (about 1100) of
 * Hero of Alexandria that is shown there, which is written in minuscule. A zero only existed in astronomical tables.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are the capitals (the notation is shown in lowercase there, and in the
 * manuscript), to find the unit fractions by always taking the largest one that fits
 * (and at most four), the minus sign, and the notation with powers of ten for numbers from a hundred million, or smaller than a millionth.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Greek_numerals">Wikipedia: Greek numerals</a>
 * @since 1.1
 */
public final class GreekNumerals extends UnitFractionNumerals {

    public static final GreekNumerals INSTANCE = new GreekNumerals();

    private static final String UNITS = "ΑΒΓΔΕϚΖΗΘ";
    private static final String TENS = "ΙΚΛΜΝΞΟΠϞ";
    private static final String HUNDREDS = "ΡΣΤΥΦΧΨΩϠ";
    private static final char THOUSANDS = '\u0375';
    private static final char KERAIA = '\u0374';
    private static final char OVERLINE = '\u0305';
    private static final char MYRIAD = 'Μ';
    private static final String HALF = "∠";
    private static final String TWO_THIRDS = "Γ°";

    private static final Description DESCRIPTION = Description.of("letters", new Link("Wikipedia: Greek numerals", "https://en.wikipedia.org/wiki/Greek_numerals"));

    private GreekNumerals() {
    }

    @Override
    public String getName() {
        return "Greek";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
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
        return letters(value, true);
    }

    @Override
    String unitFraction(long denominator) {
        return (denominator == 2 ? HALF : letters(denominator, false)) + KERAIA;
    }

    @Override
    String twoThirds() {
        return TWO_THIRDS + KERAIA;
    }

    /**
     * @param bar whether the letters get a bar. The myriad sign is a letter too (it is the same as the one for 40), and does not get one.
     */
    private static String letters(long value, boolean bar) {
        if (value >= 10_000) {
            long rest = value % 10_000;
            return letters(value / 10_000, bar) + MYRIAD + (rest == 0 ? "" : " " + letters(rest, bar));
        }
        int thousands = (int) (value / 1000);
        return (thousands == 0 ? "" : THOUSANDS + letter(UNITS, thousands, bar))
            + letter(HUNDREDS, (int) (value / 100 % 10), bar)
            + letter(TENS, (int) (value / 10 % 10), bar)
            + letter(UNITS, (int) (value % 10), bar);
    }

    private static String letter(String letters, int digit, boolean bar) {
        if (digit == 0) {
            return "";
        }
        return letters.substring(digit - 1, digit) + (bar ? OVERLINE : "");
    }
}

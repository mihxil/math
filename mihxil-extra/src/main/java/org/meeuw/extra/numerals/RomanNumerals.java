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
 * Roman numerals.
 * <ul>
 *     <li>Fractions are duodecimal: dots for the twelfths ({@code ·}, {@code :}, {@code ∴}, {@code ∷}, {@code ⁙}), and
 *     {@code S} (<em>semis</em>) for six of them. These are followed by the <em>semuncia</em> ({@code Є}, 1/24), the
 *     <em>sextula</em> ({@code 𐆓}, 1/72) and the <em>scripulum</em> ({@code ℈}, 1/288). Smaller ones are not used here.</li>
 *     <li>A bar (<em>vinculum</em>) multiplies by 1000, and a bar between vertical lines by 100 000.</li>
 * </ul>
 * <h2>Sources</h2>
 * The notations are from Wikipedia, also the remark that {@code M} for 1000 is medieval, and the word <em>nulla</em> for zero
 * too. <strong>Our own choices</strong>, and not from a source, are to combine several of the small fractions in one number,
 * the minus sign, and the notation with powers of ten for numbers from 400 million, or smaller than 1/24.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Roman_numerals">Wikipedia: Roman numerals</a>
 * @since 1.1
 */
public final class RomanNumerals extends AbstractNumerals {

    public static final RomanNumerals INSTANCE = new RomanNumerals();

    private static final int[] VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
    private static final String[] SYMBOLS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
    private static final String[] DOTS = {"", "·", ":", "∴", "∷", "⁙"};
    /** The fractions that are used as precision. */
    private static final int[] DENOMINATORS = {1, 12, 24, 72, 288};
    private static final char VINCULUM = '\u0305';

    private static final Description DESCRIPTION = Description.of(
        "letters",
        new Link("Wikipedia: Roman numerals", "https://en.wikipedia.org/wiki/Roman_numerals")
    );

    private RomanNumerals() {
    }

    @Override
    public String getName() {
        return "Roman";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String zero() {
        return "nulla";
    }

    @Override
    BigDecimal upperBound() {
        return BigDecimal.valueOf(400_000_000);
    }

    @Override
    BigDecimal lowerBound() {
        return BigDecimal.ONE.divide(BigDecimal.valueOf(24), MathContext.DECIMAL64);
    }

    @Override
    String positive(BigDecimal value, BigDecimal tolerance) {
        if (tolerance.compareTo(BigDecimal.ONE) >= 0) {
            value = round(value, tolerance);
        }
        long scruples = 0;
        for (int denominator : DENOMINATORS) {
            BigDecimal d = BigDecimal.valueOf(denominator);
            BigDecimal parts = value.multiply(d).setScale(0, RoundingMode.HALF_UP);
            scruples = parts.longValueExact() * (288 / denominator);
            if (parts.subtract(value.multiply(d)).abs().compareTo(tolerance.multiply(d)) <= 0) {
                break;
            }
        }
        return integer(scruples / 288) + fraction((int) (scruples % 288));
    }

    private static String integer(long value) {
        if (value < 4000) {
            return simple((int) value);
        }
        if (value < 4_000_000) {
            return overline(simple((int) (value / 1000))) + simple((int) (value % 1000));
        }
        return "|" + overline(simple((int) (value / 100_000))) + "|" + integer(value % 100_000);
    }

    private static String simple(int value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < VALUES.length; i++) {
            while (value >= VALUES[i]) {
                builder.append(SYMBOLS[i]);
                value -= VALUES[i];
            }
        }
        return builder.toString();
    }

    private static String overline(String numeral) {
        StringBuilder builder = new StringBuilder();
        numeral.chars().forEach(c -> builder.append((char) c).append(VINCULUM));
        return builder.toString();
    }

    private static String fraction(int scruples) {
        int twelfths = scruples / 24;
        int rest = scruples % 24;
        return (twelfths >= 6 ? "S" : "") + DOTS[twelfths % 6]
            + "Є".repeat(rest / 12)
            + "𐆓".repeat(rest % 12 / 4)
            + "℈".repeat(rest % 4);
    }
}

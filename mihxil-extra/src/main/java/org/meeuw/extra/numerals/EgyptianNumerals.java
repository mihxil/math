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
 * Egyptian numerals, in hieroglyphs. There is a sign for every power of ten up to a million, which is repeated as often as
 * needed. Fractions are sums of different unit fractions: a mouth ({@code 𓂋}) with the denominator. There are special signs
 * for 1/2 and 2/3.
 * <h2>Sources</h2>
 * The signs and the way to write fractions are from Wikipedia, also the sign <em>nfr</em> that is used for zero, which was
 * not really used as a number. <strong>Our own choices</strong>, and not from a source, are to write the denominator after
 * the mouth rather than below it, to find the unit fractions by always taking the largest one that fits (and at most four),
 * the minus sign, and the notation with powers of ten for numbers from ten million, or smaller than a millionth.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Egyptian_numerals">Wikipedia: Egyptian numerals</a>
 * @see <a href="https://en.wikipedia.org/wiki/Egyptian_fraction">Wikipedia: Egyptian fraction</a>
 * @since 1.1
 */
public final class EgyptianNumerals extends UnitFractionNumerals {

    public static final EgyptianNumerals INSTANCE = new EgyptianNumerals();

    /** The signs for 1, 10, 100 and 1000 and 10 000. Unicode also has signs for up to nine of them, directly following these. */
    private static final int[] GROUPED = {0x133FA, 0x13386, 0x13362, 0x131BC, 0x130AD};
    private static final String HUNDRED_THOUSAND = "𓆐";
    private static final String MILLION = "𓁨";
    private static final String MOUTH = "𓂋";
    private static final String HALF = "𓐞";
    private static final String TWO_THIRDS = "𓂌";

    private static final Description DESCRIPTION = Description.of(
        "hieroglyphs",
        new Link("Wikipedia: Egyptian numerals", "https://en.wikipedia.org/wiki/Egyptian_numerals"),
        new Link("Wikipedia: Egyptian fraction", "https://en.wikipedia.org/wiki/Egyptian_fraction")
    );

    private EgyptianNumerals() {
    }

    @Override
    public String getName() {
        return "Egyptian";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String zero() {
        return "𓄤";
    }

    @Override
    BigDecimal upperBound() {
        return BigDecimal.valueOf(10_000_000);
    }

    @Override
    String unitFraction(long denominator) {
        return denominator == 2 ? HALF : MOUTH + integer(denominator);
    }

    @Override
    String twoThirds() {
        return TWO_THIRDS;
    }

    @Override
    String integer(long value) {
        StringBuilder builder = new StringBuilder();
        builder.append(MILLION.repeat((int) (value / 1_000_000)));
        builder.append(HUNDRED_THOUSAND.repeat((int) (value / 100_000 % 10)));
        long power = 10_000;
        for (int i = GROUPED.length - 1; i >= 0; i--) {
            int digit = (int) (value / power % 10);
            if (digit > 0) {
                builder.appendCodePoint(GROUPED[i] + digit - 1);
            }
            power /= 10;
        }
        return builder.toString();
    }
}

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

import java.math.BigInteger;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;

/**
 * Maya numerals. This is a positional system with base 20. The digits are composed of dots for one and bars for five, and a shell
 * is zero.
 * <h2>Sources</h2>
 * The system is from Wikipedia. According to that, all known examples of large numbers are counts of days, in which the third
 * position is 18 × 20 in stead of 20 × 20. That is for dates only: we assume base 20 everywhere, which the source calls
 * reasonable, but unproven.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are to write the digits next to each other, separated by spaces (the Maya
 * wrote them from top to bottom), the fraction after a {@code ;}, the minus sign, and the notation with powers of ten for very
 * large and very small numbers.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Maya_numerals">Wikipedia: Maya numerals</a>
 * @since 1.1
 */
public final class MayaNumerals extends PositionalNumerals {

    public static final MayaNumerals INSTANCE = new MayaNumerals();

    /** The code point of the zero. Those of the other digits follow on it. */
    private static final int ZERO = 0x1D2E0;

    private static final Description DESCRIPTION = Description.of(
        "base 20",
        new Link("Wikipedia: Maya numerals", "https://en.wikipedia.org/wiki/Maya_numerals")
    );

    private MayaNumerals() {
        super(BigInteger.valueOf(20), 10, 6);
    }

    @Override
    public String getName() {
        return "Maya";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String digit(int value) {
        return Character.toString(ZERO + value);
    }
}

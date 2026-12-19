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
 * Babylonian numerals, in cuneiform. This is a positional system with base 60. The digits are composed of signs for ten and
 * one, and are separated by spaces here.
 * <h2>Sources</h2>
 * The system is from Wikipedia. According to that, there was no sign that separates the fraction, so the magnitude of a
 * number had to be clear from the context. Later texts had a sign for an empty position, but only between other digits.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are to make the magnitude clear nevertheless, with a {@code ;}
 * before the fraction, and the sign for an empty position also at the begin and at the end. The Unicode character for that
 * sign ({@code 𒑊}) was chosen by its looks. The minus sign and the notation with powers of ten for very large and very small
 * numbers are ours too.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Babylonian_cuneiform_numerals">Wikipedia: Babylonian cuneiform numerals</a>
 * @since 1.1
 */
public final class BabylonianNumerals extends PositionalNumerals {

    public static final BabylonianNumerals INSTANCE = new BabylonianNumerals();

    private static final String[] ONES = {"", "𒐕", "𒐖", "𒐗", "𒐘", "𒐙", "𒐚", "𒐛", "𒐜", "𒐝"};
    private static final String[] TENS = {"", "𒌋", "𒎙", "𒌍", "𒐏", "𒐐"};
    private static final String EMPTY = "𒑊";

    private static final Description DESCRIPTION = Description.of(
        "cuneiform, base 60",
        new Link("Wikipedia: Babylonian cuneiform numerals", "https://en.wikipedia.org/wiki/Babylonian_cuneiform_numerals")
    );

    private BabylonianNumerals() {
        super(BigInteger.valueOf(60), 8, 4);
    }

    @Override
    public String getName() {
        return "Babylonian";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String digit(int value) {
        return value == 0 ? EMPTY : TENS[value / 10] + ONES[value % 10];
    }
}

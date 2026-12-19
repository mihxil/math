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

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;

/**
 * Balanced ternary numerals. The base is three, but the digits are -1 (written as {@code T}), 0 and 1. So five is {@code 1TT}: 9 - 3 - 1.
 * No minus sign is needed, for the opposite of a number all {@code T}'s and {@code 1}'s are exchanged. It was used in the Setun, a
 * computer from the Soviet Union.
 * <h2>Sources</h2>
 * The system and the {@code T} are from Wikipedia, which also mentions other notations for that digit. <strong>Our own
 * choices</strong>, and not from a source, are the mark {@code ₍₃₎} after the number (ordinary ternary numbers, which may have the same digits, have a
 * {@code ₃}), and the notation with a power of three (which is {@code 10} in this system) for very large, very small and very uncertain
 * numbers: {@code (1.1·10¹ᵀ)₍₃₎}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Balanced_ternary">Wikipedia: Balanced ternary</a>
 * @see <a href="https://en.wikipedia.org/wiki/Setun">Wikipedia: Setun</a>
 * @since 1.1
 */
public final class BalancedTernaryNumerals extends PointNumerals {

    public static final BalancedTernaryNumerals INSTANCE = new BalancedTernaryNumerals();

    private static final String MARK = "₍₃₎";

    private static final Description DESCRIPTION = Description.of(
        "base 3, with the digits -1, 0 and 1",
        new Link("Wikipedia: Balanced ternary", "https://en.wikipedia.org/wiki/Balanced_ternary"),
        new Link("Wikipedia: Setun", "https://en.wikipedia.org/wiki/Setun")
    );

    private BalancedTernaryNumerals() {
        super(3, -1);
    }

    @Override
    public String getName() {
        return "balanced ternary";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String digit(int value) {
        return value < 0 ? "T" : String.valueOf(value);
    }

    @Override
    String exponent(String numeral) {
        return numeral.replace('T', 'ᵀ').replace('0', '⁰').replace('1', '¹');
    }

    @Override
    String mark(String numeral, boolean power) {
        return (power ? "(" + numeral + ")" : numeral) + MARK;
    }
}

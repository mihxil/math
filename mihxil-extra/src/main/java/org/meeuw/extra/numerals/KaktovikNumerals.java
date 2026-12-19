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
 * Kaktovik numerals, devised in 1994 by students in Kaktovik (Alaska), because the Iñupiaq language counts in twenties. This is a
 * positional system with base 20. The shape of a digit shows its value: the strokes below are ones, and those on top are fives.
 * <h2>Sources</h2>
 * The system is from Wikipedia, the code points of the digits are from Unicode. <strong>Our own choices</strong>, and not from a source,
 * are the point before the fraction, the minus sign, and the notation with a power of twenty (which is {@code 𝋁𝋀} in this system) for
 * very large, very small and very uncertain numbers: {@code 𝋁.𝋊·𝋁𝋀^𝋅}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Kaktovik_numerals">Wikipedia: Kaktovik numerals</a>
 * @see <a href="https://www.unicode.org/charts/PDF/U1D2C0.pdf">Unicode: Kaktovik Numerals</a>
 * @since 1.1
 */
public final class KaktovikNumerals extends PointNumerals {

    public static final KaktovikNumerals INSTANCE = new KaktovikNumerals();

    /** The code point of the zero. Those of the other digits follow on it. */
    private static final int ZERO = 0x1D2C0;

    private static final Description DESCRIPTION = Description.of(
        "base 20",
        new Link("Wikipedia: Kaktovik numerals", "https://en.wikipedia.org/wiki/Kaktovik_numerals"),
        new Link("Unicode: Kaktovik Numerals", "https://www.unicode.org/charts/PDF/U1D2C0.pdf")
    );

    private KaktovikNumerals() {
        super(20, 0);
    }

    @Override
    public String getName() {
        return "Kaktovik";
    }

    @Override
    public Description getDescription() {
        return DESCRIPTION;
    }

    @Override
    String digit(int value) {
        return Character.toString(ZERO + value);
    }

    @Override
    String exponent(String numeral) {
        return "^" + numeral;
    }
}

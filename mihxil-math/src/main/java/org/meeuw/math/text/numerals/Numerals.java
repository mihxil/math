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
package org.meeuw.math.text.numerals;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.uncertainnumbers.UncertainDouble;

/**
 * A way to write numbers, other than the usual one. E.g. with another base ({@link RadixNumerals}), or Roman ones.
 * <p>
 * The results are for display, they cannot be parsed. Uncertainties are not written, but they determine the precision.
 *
 * @see NumeralsService
 * @since 1.1
 */
public interface Numerals {

    /**
     * Writes the value in a precision that fits its uncertainty. Exact values are written completely if they are integer, and otherwise
     * in about six digits.
     */
    String format(UncertainDouble<?> number);

    /**
     * A short name, like {@code Roman}, which identifies these numerals in {@link NumeralsService}.
     */
    String getName();

    /**
     * A few words about what is special about them, like {@code base 20}, and where to read more about these numerals, and the sources of the notations.
     */
    Description getDescription();
}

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
package org.meeuw.physics.historical.numerals;

import java.math.*;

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
public final class BabylonianNumerals extends AbstractNumerals {

    public static final BabylonianNumerals INSTANCE = new BabylonianNumerals();

    private static final String[] ONES = {"", "𒐕", "𒐖", "𒐗", "𒐘", "𒐙", "𒐚", "𒐛", "𒐜", "𒐝"};
    private static final String[] TENS = {"", "𒌋", "𒎙", "𒌍", "𒐏", "𒐐"};
    private static final String EMPTY = "𒑊";
    private static final BigInteger SIXTY = BigInteger.valueOf(60);
    private static final int MAX_FRACTION_DIGITS = 4;

    private BabylonianNumerals() {
    }

    @Override
    String zero() {
        return EMPTY;
    }

    @Override
    BigDecimal upperBound() {
        return new BigDecimal(SIXTY.pow(8));
    }

    @Override
    BigDecimal lowerBound() {
        return BigDecimal.ONE.divide(BigDecimal.valueOf(3600), MathContext.DECIMAL64);
    }

    @Override
    String positive(BigDecimal value, BigDecimal tolerance) {
        // the number of digits after (or if negative, before) the separator to round to
        int digits = -7;
        BigDecimal scaled = scale(value, digits);
        while (digits < MAX_FRACTION_DIGITS
            && (scaled.signum() == 0 || unscale(scaled, digits).subtract(value).abs().compareTo(tolerance) > 0)) {
            digits++;
            scaled = scale(value, digits);
        }
        BigInteger number = scaled.toBigInteger();
        if (digits < 0) {
            number = number.multiply(SIXTY.pow(-digits));
            digits = 0;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < digits || number.signum() > 0; i++) {
            BigInteger[] division = number.divideAndRemainder(SIXTY);
            builder.insert(0, digit(division[1].intValue()) + (i == 0 ? "" : i == digits ? " ; " : " "));
            number = division[0];
        }
        return digits > 0 && value.compareTo(BigDecimal.ONE) < 0 && !builder.toString().contains(";") ? EMPTY + " ; " + builder : builder.toString();
    }

    /** The value, rounded to an integer number of 60⁻ᵈⁱᵍⁱᵗˢ */
    private static BigDecimal scale(BigDecimal value, int digits) {
        BigDecimal power = new BigDecimal(SIXTY.pow(Math.abs(digits)));
        return digits >= 0 ? value.multiply(power).setScale(0, RoundingMode.HALF_UP) : value.divide(power, 0, RoundingMode.HALF_UP);
    }

    private static BigDecimal unscale(BigDecimal value, int digits) {
        BigDecimal power = new BigDecimal(SIXTY.pow(Math.abs(digits)));
        return digits >= 0 ? value.divide(power, MathContext.DECIMAL128) : value.multiply(power);
    }

    private static String digit(int value) {
        return value == 0 ? EMPTY : TENS[value / 10] + ONES[value % 10];
    }
}

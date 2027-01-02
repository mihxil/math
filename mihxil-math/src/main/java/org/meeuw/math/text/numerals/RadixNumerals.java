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

import lombok.Getter;

import java.math.*;
import java.util.Locale;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.text.configuration.NumeralsConfiguration;
import org.meeuw.math.uncertainnumbers.UncertainDouble;

/**
 * Ordinary positional numerals, but with another base (radix) than ten, like {@link #BINARY} or {@link #HEXADECIMAL}. The digits are
 * {@code 0-9} and then {@code A-Z}, and the base follows as a (decimal) subscript: {@code FF₁₆}, {@code 10.1₂}.
 * <p>
 * Numbers that would need a lot of zeros, or digits that are not justified by the uncertainty, are written with a power of the base. That
 * is written in the same base too, so the base itself always is {@code 10}: {@code (7.F86·10¹³)₁₆} is 7.F86₁₆ times the 19th power of 16.
 * If the exponent has letters, those are superscript lower case ones, because not all capitals exist: {@code (1.E8·10ᵃ)₁₆}. This
 * is our own choice, analogous to {@code 6.022·10²³}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Radix">Wikipedia: Radix</a>
 * @since 1.1
 */
public final class RadixNumerals implements Numerals {

    private static final Link RADIX_LINK = new Link("Wikipedia: Radix", "https://en.wikipedia.org/wiki/Radix");

    public static final RadixNumerals BINARY = new RadixNumerals(2);
    public static final RadixNumerals OCTAL = new RadixNumerals(8);
    public static final RadixNumerals DUODECIMAL = new RadixNumerals(12);
    public static final RadixNumerals HEXADECIMAL = new RadixNumerals(16);

    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    /** Larger integers are not exact in a double, so further digits have no meaning. */
    private static final BigDecimal MAX_EXACT = TWO.pow(53);

    /** Smaller values than this power of the base are not written as a plain fraction. */
    private static final int MIN_EXPONENT = -4;

    /** The letters a-z. There is no (commonly supported) superscript q. */
    private static final String SUPERSCRIPT_LETTERS = "ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖ?ʳˢᵗᵘᵛʷˣʸᶻ";

    @Getter
    private final int radix;

    private final BigDecimal base;

    private final Description description;

    private RadixNumerals(int radix) {
        this.radix = radix;
        this.base = BigDecimal.valueOf(radix);
        this.description = Description.of("base " + radix, RADIX_LINK);
    }

    /**
     * @param radix the base, {@link Character#MIN_RADIX 2} to {@link Character#MAX_RADIX 36}
     * @throws IllegalArgumentException if there are not enough digits for the given base
     */
    public static RadixNumerals of(int radix) {
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            throw new IllegalArgumentException("Base must be between " + Character.MIN_RADIX + " and " + Character.MAX_RADIX + ", but is " + radix);
        }
        return new RadixNumerals(radix);
    }

    @Override
    public String format(UncertainDouble<?> number) {
        double value = number.doubleValue();
        if (!Double.isFinite(value)) {
            return Double.toString(value);
        }
        BigDecimal absolute = BigDecimal.valueOf(value).abs();
        if (absolute.signum() == 0) {
            return "0" + TextUtils.subscript(radix);
        }
        return (value < 0 ? "-" : "") + positive(absolute, number.isExact() ? 0 : number.doubleUncertainty());
    }

    private String positive(BigDecimal value, double uncertainty) {
        BigDecimal tolerance = tolerance(value, uncertainty);
        boolean exact = tolerance.signum() == 0;
        // the number of digits after (or if negative, before) the point to round to
        int scale = exact ? 0 : -exponent(value);
        BigDecimal rounded = scale(value, scale);
        while (scale(rounded, -scale, MathContext.DECIMAL128).subtract(value).abs().compareTo(tolerance) > 0) {
            rounded = scale(value, ++scale);
        }
        BigInteger number = rounded.toBigInteger();
        String digits = number.toString(radix).toUpperCase(Locale.ROOT);
        int exponent = digits.length() - 1 - scale;
        boolean plain = exponent >= MIN_EXPONENT && scale >= 0;
        if (plain) {
            return withPoint("0".repeat(Math.max(0, -exponent)) + digits, scale) + TextUtils.subscript(radix);
        }
        String stripped = digits.replaceFirst("0+$", "");
        return "(" + withPoint(stripped, stripped.length() - 1) + TextUtils.TIMES + "10" + superscript(exponent) + ")" + TextUtils.subscript(radix);
    }

    /**
     * How much a numeral written for {@code value} may differ from it: half its uncertainty, but for a value that is
     * not an integer at least {@link NumeralsConfiguration#getRelativePrecision() a part} of it, as further digits
     * often are just rounding errors, for an integer larger than {@code 2⁵³} (which is not exact in a {@code double})
     * at least {@code 2⁻⁵³} of it, and at most {@link NumeralsConfiguration#getMaximalTolerance() a part} of it, as
     * however uncertain a value is, something must be written. Of the absolute value.
     *
     * @param value the value to write
     * @param uncertainty its uncertainty, {@code 0} if it is exact
     * @return the tolerance, not negative
     * @see <a href="https://en.wikipedia.org/wiki/Double-precision_floating-point_format#Precision_limitations_on_integer_values">Wikipedia: Double-precision floating-point format, Precision limitations on integer values</a>
     * @since 1.1
     */
    public static BigDecimal tolerance(BigDecimal value, double uncertainty) {
        NumeralsConfiguration configuration = NumeralsConfiguration.get();
        BigDecimal absolute = value.abs();
        BigDecimal half = uncertainty > 0 && Double.isFinite(uncertainty) ?
            BigDecimal.valueOf(uncertainty).divide(TWO, MathContext.DECIMAL64) : BigDecimal.ZERO;
        boolean integer = absolute.stripTrailingZeros().scale() <= 0;
        if (!integer) {
            half = half.max(absolute.multiply(BigDecimal.valueOf(configuration.getRelativePrecision())));
        } else if (absolute.compareTo(MAX_EXACT) > 0) {
            half = half.max(absolute.divide(MAX_EXACT, MathContext.DECIMAL64));
        }
        return half.min(absolute.multiply(BigDecimal.valueOf(configuration.getMaximalTolerance())));
    }

    private static String withPoint(String digits, int fractionDigits) {
        int point = digits.length() - fractionDigits;
        return digits.substring(0, point) + (fractionDigits > 0 ? "." + digits.substring(point) : "");
    }

    /** The exponent, written with this base. */
    private String superscript(int exponent) {
        String digits = Integer.toString(exponent, radix);
        if (digits.indexOf('q') >= 0) {
            return "^" + digits.toUpperCase(Locale.ROOT);
        }
        StringBuilder builder = new StringBuilder();
        for (char c : digits.toCharArray()) {
            builder.append(c >= 'a' ? SUPERSCRIPT_LETTERS.charAt(c - 'a') : TextUtils.superscript(String.valueOf(c)));
        }
        return builder.toString();
    }

    /** The largest power of the base that is not larger than the value. */
    private int exponent(BigDecimal value) {
        // the logarithm may be slightly off
        int exponent = (int) Math.floor(Math.log(value.doubleValue()) / Math.log(radix)) + 1;
        while (scale(BigDecimal.ONE, exponent, MathContext.DECIMAL128).compareTo(value) > 0) {
            exponent--;
        }
        return exponent;
    }

    /** The value multiplied with a power of the base, rounded to an integer. */
    private BigDecimal scale(BigDecimal value, int power) {
        BigDecimal factor = base.pow(Math.abs(power));
        return power >= 0 ? value.multiply(factor).setScale(0, RoundingMode.HALF_UP) : value.divide(factor, 0, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal value, int power, MathContext context) {
        BigDecimal factor = base.pow(Math.abs(power));
        return power >= 0 ? value.multiply(factor) : value.divide(factor, context);
    }

    @Override
    public String getName() {
        return switch (radix) {
            case 2 -> "binary";
            case 8 -> "octal";
            case 12 -> "duodecimal";
            case 16 -> "hexadecimal";
            default -> description.text();
        };
    }

    @Override
    public Description getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return description.text();
    }
}

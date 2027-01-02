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
package org.meeuw.test.math.text.numerals;

import java.math.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.configuration.NumeralsConfiguration;
import org.meeuw.math.text.numerals.NumeralsService;
import org.meeuw.math.text.numerals.RadixNumerals;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;
import static org.meeuw.math.text.numerals.RadixNumerals.*;

class RadixNumeralsTest {

    @ParameterizedTest
    @CsvSource({
        "2, 0, 0₂", "2, 1, 1₂", "2, 10, 1010₂", "2, -5, -101₂", "2, 2.5, 10.1₂", "2, 0.0625, 0.0001₂", "2, 0.03125, (1·10⁻¹⁰¹)₂",
        "8, 64, 100₈", "12, 11, B₁₂", "12, 0.25, 0.3₁₂", "3, 10, 101₃", "36, 35, Z₃₆",
        "16, 255, FF₁₆", "16, 299792458, 11DE784A₁₆", "16, 26.5, 1A.8₁₆", "16, 0.1, 0.19999A₁₆",
        "16, 18446744073709551616, (1·10¹⁰)₁₆", "16, 1e-9, (4.4B83·10⁻⁸)₁₆", "16, 1099511627776.5, (1·10ᵃ)₁₆", "36, 1e42, (Y.D6Y85NWBJ·10^Q)₃₆"
    })
    void exact(int radix, double value, String expected) {
        assertThat(RadixNumerals.of(radix).format(exactly(value))).isEqualTo(expected);
    }

    @Test
    void precisionFollowsFromUncertainty() {
        assertThat(HEXADECIMAL.format(uncertain(3.4351, 0.2))).isEqualTo("3.7₁₆");
        assertThat(HEXADECIMAL.format(uncertain(3.4351, 0.004))).isEqualTo("3.6F₁₆");
        assertThat(HEXADECIMAL.format(uncertain(300, 50))).isEqualTo("(1.3·10²)₁₆");
    }

    /** What is written is as close to the value as it should be. */
    @Test
    void allMagnitudes() {
        for (int radix = Character.MIN_RADIX; radix <= Character.MAX_RADIX; radix++) {
            for (int exponent = -320; exponent <= 307; exponent += 3) {
                double value = new BigDecimal("3.14159265").scaleByPowerOfTen(exponent).doubleValue();
                assertThat(parse(RadixNumerals.of(radix).format(exactly(value)), radix)).isCloseTo(BigDecimal.valueOf(value),
                    within(BigDecimal.valueOf(value).multiply(new BigDecimal("6e-7"))));
            }
        }
    }

    private static BigDecimal parse(String formatted, int radix) {
        String[] split = formatted.replaceAll("[()₀-₉]", "").split("·10");
        String digits = split[0];
        int point = digits.indexOf('.');
        int power = point < 0 ? 0 : point + 1 - digits.length();
        if (split.length == 2) {
            StringBuilder exponent = new StringBuilder();
            for (char c : split[1].replace("^", "").toCharArray()) {
                int i = "⁰¹²³⁴⁵⁶⁷⁸⁹ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖ?ʳˢᵗᵘᵛʷˣʸᶻ".indexOf(c);
                exponent.append(c == '⁻' ? '-' : i < 0 ? c : Character.forDigit(i, Character.MAX_RADIX));
            }
            power += Integer.parseInt(exponent.toString(), radix);
        }
        BigDecimal unscaled = new BigDecimal(new BigInteger(digits.replace(".", ""), radix));
        BigDecimal factor = BigDecimal.valueOf(radix).pow(Math.abs(power));
        return power >= 0 ? unscaled.multiply(factor) : unscaled.divide(factor, MathContext.DECIMAL128);
    }

    @Test
    void notFinite() {
        assertThat(BINARY.format(exactly(Double.POSITIVE_INFINITY))).isEqualTo("Infinity");
    }

    @Test
    void illegalBase() {
        assertThatThrownBy(() -> RadixNumerals.of(1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RadixNumerals.of(37)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void names() {
        assertThat(RadixNumerals.HEXADECIMAL.getName()).isEqualTo("hexadecimal");
        assertThat(RadixNumerals.of(7).getName()).isEqualTo("base 7");
        assertThat(NumeralsService.get("binary")).containsSame(RadixNumerals.BINARY);
    }

    @Test
    void configuredPrecision() {
        assertThat(HEXADECIMAL.format(exactly(Math.PI))).isEqualTo("3.243F7₁₆");
        ConfigurationService.withAspect(NumeralsConfiguration.class, c -> c.withRelativePrecision(1e-3), () ->
            assertThat(HEXADECIMAL.format(exactly(Math.PI))).isEqualTo("3.24₁₆")
        );
        // the tolerance is of the absolute value
        assertThat(RadixNumerals.tolerance(BigDecimal.valueOf(-2), 0.5)).isEqualByComparingTo("0.1");
        assertThat(RadixNumerals.tolerance(BigDecimal.valueOf(-2.5), 0)).isEqualByComparingTo("0.00000125");
    }
}

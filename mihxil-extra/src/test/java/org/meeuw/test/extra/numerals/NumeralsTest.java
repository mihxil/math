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
package org.meeuw.test.extra.numerals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.extra.numerals.*;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.text.numerals.NumeralsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

class NumeralsTest {

    @ParameterizedTest
    @CsvSource({
        "1, I", "4, IV", "1999, MCMXCIX", "3999, MMMCMXCIX", "4000, I̅V̅", "25000, X̅X̅V̅", "1332000, M̅C̅C̅C̅X̅X̅X̅I̅I̅",
        "5032001, |L̅|X̅X̅X̅I̅I̅I", "0.5, S", "1.25, I∴", "2.75, IIS∴", "0.125, ·Є", "0, nulla", "-3, -III", "6e23, VI × X^XXIII", "6e-9, VI / X^IX"
    })
    void roman(double value, String expected) {
        assertThat(RomanNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 𓏺", "4622, 𓆿𓍧𓎇𓏻", "1000000, 𓁨", "200000, 𓆐𓆐", "0.5, 𓐞", "0.75, 𓂌 𓂋𓎆𓏻", "3.1, 𓏼 𓂋𓎆", "0.01, 𓂋𓍢", "0, 𓄤"
    })
    void egyptian(double value, String expected) {
        assertThat(EgyptianNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 𒐕", "23, 𒎙𒐗", "59, 𒐐𒐝", "60, 𒐕 𒑊", "8583, 𒐖 𒎙𒐗 𒐗", "0.5, 𒑊 ; 𒌍", "1.25, 𒐕 ; 𒌋𒐙", "0.01, 𒑊 ; 𒑊 𒌍𒐚", "0, 𒑊"
    })
    void babylonian(double value, String expected) {
        assertThat(BabylonianNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 一", "20, 二十", "4002, 四千二", "10000, 一万", "9836703, 九百八十三万六千七百三", "2036521801, 二十億三千六百五十二万千八百一",
        "42.195, 四十二・一九五", "0.05, 〇・〇五", "0, 〇"
    })
    void japanese(double value, String expected) {
        assertThat(JapaneseNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    /** The orientation alternates, starting with vertical units. */
    @ParameterizedTest
    @CsvSource({
        "1, 𝍩", "10, 𝍠〇", "11, 𝍠𝍩", "231, 𝍪𝍢𝍩", "6789, 𝍥𝍯𝍧𝍱", "108, 𝍩〇𝍰", "0.5, 〇・𝍤", "3.14, 𝍫・𝍠𝍬", "0, 〇", "-12, 𝍠𝍪⃥"
    })
    void chinese(double value, String expected) {
        assertThat(ChineseNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 𝋡", "13, 𝋭", "20, 𝋡 𝋠", "33, 𝋡 𝋭", "429, 𝋡 𝋡 𝋩", "0.5, 𝋠 ; 𝋪", "1.25, 𝋡 ; 𝋥", "0, 𝋠"
    })
    void maya(double value, String expected) {
        assertThat(MayaNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    /** A bar for the integer, a keraia for the fractions. */
    @ParameterizedTest
    @CsvSource({
        "1, Α̅", "241, Σ̅Μ̅Α̅", "666, Χ̅Ξ̅Ϛ̅", "1999, ͵Α̅Ϡ̅Ϟ̅Θ̅", "20000, Β̅Μ", "1234567, Ρ̅Κ̅Γ̅Μ ͵Δ̅Φ̅Ξ̅Ζ̅", "0.5, ∠\u0374", "0.41666666666666669, Γ\u0374 ΙΒ\u0374", "0.75, Γ°\u0374 ΙΒ\u0374",
        "84.5, Π̅Δ̅ ∠\u0374", "0, 𐆊", "-12, -Ι̅Β̅", "6e23, Ϛ̅ × Ι̅^Κ̅Γ̅", "40, Μ̅"
    })
    void greek(double value, String expected) {
        assertThat(GreekNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 𝋁", "19, 𝋓", "20, 𝋁𝋀", "78, 𝋃𝋒", "0.5, 𝋀.𝋊", "1.25, 𝋁.𝋅", "0, 𝋀", "-21, -𝋁𝋁", "4800000000000000000, 𝋂.𝋒𝋋𝋑𝋊·𝋁𝋀^𝋎", "0.00000234375, 𝋇.𝋊·𝋁𝋀^-𝋅"
    })
    void kaktovik(double value, String expected) {
        assertThat(KaktovikNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 1₍₃₎", "2, 1T₍₃₎", "3, 10₍₃₎", "5, 1TT₍₃₎", "10, 101₍₃₎", "-5, T11₍₃₎", "0, 0₍₃₎", "0.25, 0.1T1T1T1T1T1T1T₍₃₎"
    })
    void balancedTernary(double value, String expected) {
        assertThat(BalancedTernaryNumerals.INSTANCE.format(exactly(value))).isEqualTo(expected);
    }

    /** Reads it back, at every magnitude. */
    @Test
    void balancedTernaryHasTheRightValue() {
        for (int exponent = -30; exponent <= 30; exponent++) {
            for (double digits : new double[] {1, -1, 1.5, 3.14159265, -9.99999999}) {
                double value = digits * Math.pow(10, exponent);
                assertThat(parseBalancedTernary(BalancedTernaryNumerals.INSTANCE.format(exactly(value)))).isCloseTo(value, withPercentage(1e-4));
            }
        }
    }

    @Test
    void oppositeInBalancedTernary() {
        assertThat(BalancedTernaryNumerals.INSTANCE.format(uncertain(-300, 50))).isEqualTo("(T.T1·10¹ᵀᵀ)₍₃₎");
        assertThat(BalancedTernaryNumerals.INSTANCE.format(uncertain(300, 50))).isEqualTo("(1.1T·10¹ᵀᵀ)₍₃₎");
    }

    private static double parseBalancedTernary(String numeral) {
        String[] split = numeral.replace("₍₃₎", "").replaceAll("[()]", "").split("·10");
        int point = split[0].indexOf('.');
        double result = ternaryInteger(split[0].replace(".", "")) * Math.pow(3, point < 0 ? 0 : point + 1 - split[0].length());
        return split.length == 1 ? result : result * Math.pow(3, ternaryInteger(split[1].replace('ᵀ', 'T').replace('⁰', '0').replace('¹', '1')));
    }

    private static double ternaryInteger(String digits) {
        return digits.chars().mapToDouble(c -> c == 'T' ? -1 : c - '0').reduce(0, (a, b) -> 3 * a + b);
    }

    /** The uncertainty itself is not written, but there are no more digits than it justifies. */
    @Test
    void precisionFollowsFromUncertainty() {
        assertThat(JapaneseNumerals.INSTANCE.format(uncertain(3.4351, 0.007))).isEqualTo("三・四三五");
        assertThat(EgyptianNumerals.INSTANCE.format(uncertain(3.4351, 0.007))).isEqualTo("𓏼 𓂋𓏼 𓂋𓎆");
        assertThat(RomanNumerals.INSTANCE.format(uncertain(3.4351, 0.2))).isEqualTo("III⁙");
        assertThat(BabylonianNumerals.INSTANCE.format(uncertain(3.4351, 0.02))).isEqualTo("𒐗 ; 𒎙𒐚");
    }

    @Test
    void roundingErrorsAreNotWritten() {
        assertThat(JapaneseNumerals.INSTANCE.format(uncertain(18.666666666666668, 3e-15))).isEqualTo("十八・六六六六七");
        assertThat(RomanNumerals.INSTANCE.format(uncertain(2.0, 4e-16))).isEqualTo("II");
    }

    @Test
    void moreUncertainThanLarge() {
        assertThat(RomanNumerals.INSTANCE.format(uncertain(3, 15))).isEqualTo("III");
    }

    /** Something is written for every magnitude and every uncertainty. */
    @Test
    void allMagnitudes() {
        for (Numerals numerals : NumeralsService.stream().toList()) {
            for (int exponent = -60; exponent <= 60; exponent++) {
                for (String digits : new String[] {"1", "3.14159265", "9.99999999"}) {
                    BigDecimal value = new BigDecimal(digits).scaleByPowerOfTen(exponent);
                    assertThat(numerals.format(exactly(value.doubleValue()))).isNotBlank();
                    assertThat(numerals.format(uncertain(value.doubleValue(), value.doubleValue() / 100))).isNotBlank();
                    assertThat(numerals.format(uncertain(value.doubleValue(), value.doubleValue() * 5))).isNotBlank();
                }
            }
        }
    }

    @Test
    void areAllProvided() {
        assertThat(NumeralsService.stream().map(Numerals::getName)).containsExactly(
            "binary", "octal", "duodecimal", "hexadecimal",
            "balanced ternary", "Kaktovik", "Egyptian", "Greek", "Roman", "Babylonian", "Japanese", "Chinese", "Maya");
        assertThat(NumeralsService.stream().map(n -> n.getDescription().text())).allSatisfy(d -> assertThat(d).isNotBlank());
        assertThat(NumeralsService.stream()).allSatisfy(n -> assertThat(n.getDescription().links()).as(n.getName()).isNotEmpty());
        assertThat(NumeralsService.get("Roman")).containsSame(RomanNumerals.INSTANCE);
        assertThat(NumeralsService.get("Etruscan")).isEmpty();
    }
}

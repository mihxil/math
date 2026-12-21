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
package org.meeuw.test.math.text;

import java.text.*;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import org.meeuw.math.text.UncertainFormatUtils;
import org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation.*;

class UncertainFormatUtilsTest {

    final Format format = new DecimalFormat("0.00", DecimalFormatSymbols.getInstance(Locale.US));

    @Test
    void valuePlusMinErrorString() {
        assertThat(UncertainFormatUtils.valuePlusMinError("1.23", "0.05")).isEqualTo("1.23 ± 0.05");
        assertThat(UncertainFormatUtils.valuePlusMinError("1.23", "0.00")).isEqualTo("1.23");
    }

    @Test
    void valueAndErrorStringsInParentheses() {
        assertThat(UncertainFormatUtils.valueAndError("1.23", "0.05", PARENTHESES, false)).isEqualTo("1.23(5)");
        assertThat(UncertainFormatUtils.valueAndError("1.23", "0.00", PARENTHESES, false)).isEqualTo("1.23");
    }

    @Test
    void valueAndErrorStringsPlusMinus() {
        assertThat(UncertainFormatUtils.valueAndError("1.230", "0.050", PLUS_MINUS, false)).isEqualTo("1.230 ± 0.050");
        // only the last fraction is stripped
        assertThat(UncertainFormatUtils.valueAndError("1.230", "0.050", PLUS_MINUS, true)).isEqualTo("1.230 ± 0.05");
        assertThat(UncertainFormatUtils.valueAndError("1.230", "0.000", PLUS_MINUS, true)).isEqualTo("1.23");
    }

    @Test
    void valueAndErrorStringsRoundValue() {
        assertThat(UncertainFormatUtils.valueAndError("1.500", "0.1", ROUND_VALUE, false)).isEqualTo("1.500");
        assertThat(UncertainFormatUtils.valueAndError("1.500", "0.1", ROUND_VALUE, true)).isEqualTo("1.5");
        assertThat(UncertainFormatUtils.valueAndError("2.000", "0.1", ROUND_VALUE, true)).isEqualTo("2");
    }

    @Test
    void stripUntilExponent() {
        assertThat(UncertainFormatUtils.strip("1.500·10⁻¹⁶", new FieldPosition(0), true)).isEqualTo("1.5·10⁻¹⁶");
        assertThat(UncertainFormatUtils.strip("1500", new FieldPosition(0), true)).isEqualTo("1500");
    }

    @Test
    void plusMinus() {
        assertThat(format(1.5, 0.05, PLUS_MINUS)).isEqualTo("1.50 ± 0.05");
        assertThat(format(1.5, 0, PLUS_MINUS)).isEqualTo("1.50");
        assertThat(format(1.5, null, PLUS_MINUS)).isEqualTo("1.50");
    }

    @Test
    void parentheses() {
        assertThat(format(1.5, 0.05, PARENTHESES)).isEqualTo("1.50(5)");
        assertThat(format(1.5, 0, PARENTHESES)).isEqualTo("1.50");
        assertThat(format(1.5, null, PARENTHESES)).isEqualTo("1.50");
    }

    @Test
    void roundValue() {
        assertThat(format(1.5, 0.05, ROUND_VALUE)).isEqualTo("1.50");
    }

    @Test
    void unformattableError() {
        assertThatThrownBy(() -> format(1.5, "x", PLUS_MINUS))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageStartingWith("x:")
            .hasCauseInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> format(1.5, "x", PARENTHESES))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageStartingWith("x:")
            .hasCauseInstanceOf(IllegalArgumentException.class);
    }

    private String format(Object value, Object error, Notation notation) {
        StringBuffer buffer = new StringBuffer();
        UncertainFormatUtils.valueAndError(buffer, format, new FieldPosition(0), value, error, notation);
        return buffer.toString();
    }
}

/*
 * Copyright (C) 2012 All rights reserved
 * VPRO The Netherlands
 */

package org.meeuw.test.math.text;


import org.junit.jupiter.api.Test;
import org.assertj.core.api.Assertions;

import org.meeuw.math.text.TextUtils;

import static org.assertj.core.api.Assertions.assertThat;

/**
 *
 */
public class TextUtilsTest  {

    @Test
    void subscript() {
        Assertions.assertThat(TextUtils.subscript("-1234567890 P")).isEqualTo("₋₁₂₃₄₅₆₇₈₉₀ ₚ");
        assertThat(TextUtils.subscript("A")).isEqualTo("ₐ");
        assertThat(TextUtils.subscript(-123)).isEqualTo("₋₁₂₃");
        assertThat(TextUtils.subscript(0)).isEqualTo("₀");
    }

    @Test
    void superscript() {
        assertThat("+" + TextUtils.superscript("+-1234567890 P=(n)")).isEqualTo("+⁺⁻¹²³⁴⁵⁶⁷⁸⁹⁰ ᴾ⁼⁽ⁿ⁾");
        assertThat(TextUtils.superscript(-123)).isEqualTo("⁻¹²³");
    }

    @Test
    void underLine() {
        assertThat(TextUtils.underLine("foo bar 123")).isEqualTo("f̲o̲o̲ ̲b̲a̲r̲ ̲1̲2̲3̲");
    }

    @Test
    void underLineDouble() {
        assertThat(TextUtils.underLineDouble("foo bar 123")).isEqualTo("f̳o̳o̳ ̳b̳a̳r̳ ̳1̳2̳3̳");
    }

    @Test
    void overLine() {
        assertThat(TextUtils.overLine("foo bar 123eijk")).isEqualTo("f̅o̅o̅ ̅b̅a̅r̅ ̅1̅2̅3̅e̅i̅j̅k̅");
    }

    @Test
    void overLineDouble() {
        assertThat(TextUtils.overLineDouble("foo bar 123")).isEqualTo("f̿o̿o̿ ̿b̿a̿r̿ ̿1̿2̿3̿");
    }

    @Test
    void controlNull() {
        assertThat(TextUtils.controlEach(null, '\u033f')).isNull();
    }

    @Test
    void escapeXml() {
        assertThat(TextUtils.escapeXml("a < b && c > d")).isEqualTo("a &lt; b &amp;&amp; c &gt; d");
        assertThat(TextUtils.escapeXml("&lt;")).isEqualTo("&amp;lt;");
    }
}

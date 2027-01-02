package org.meeuw.test.math;

import lombok.extern.java.Log;

import java.math.BigDecimal;
import java.math.MathContext;

import org.junit.jupiter.api.Test;
import org.assertj.core.api.Assertions;

import org.meeuw.math.BigDecimalUtils;
import org.meeuw.math.exceptions.IllegalPowerException;

import static org.assertj.core.api.Assertions.assertThat;

@Log
public class BigDecimalUtilsTest {


    @Test
    void pow() {
        Assertions.assertThatThrownBy(()-> {
            BigDecimalUtils.pow(BigDecimal.ZERO, -1, MathContext.DECIMAL128);
        }).isInstanceOf(IllegalPowerException.class);
        assertThat(BigDecimalUtils.pow(BigDecimal.ZERO, 1, MathContext.DECIMAL128)).isEqualTo(BigDecimal.ONE);
    }


    /**
     * Also of very small numbers, and without big-math, which is an optional dependency.
     */
    @Test
    void sqrt() {
        assertThat(BigDecimalUtils.sqrt(new BigDecimal("2.25"), MathContext.DECIMAL128)).isEqualByComparingTo("1.5");
        assertThat(BigDecimalUtils.sqrt(new BigDecimal("4E-400"), MathContext.DECIMAL128)).isEqualByComparingTo("2E-200");
        Assertions.assertThatThrownBy(() -> BigDecimalUtils.sqrt(BigDecimal.ONE.negate(), MathContext.DECIMAL128))
            .isInstanceOf(ArithmeticException.class);
    }

    @Test
    void uncertaintyForBigDecimal() {
        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(BigDecimal.TEN, MathContext.DECIMAL128)).isEqualTo(BigDecimal.ZERO);
        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(new BigDecimal("0.123"), MathContext.DECIMAL32)).isEqualTo(new BigDecimal("1E-7"));

        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(new BigDecimal("0.123456"), new MathContext(2))).isEqualTo(new BigDecimal("0.01"));

        // integers with a fractional scale have no rounding uncertainty
        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(new BigDecimal("0.00"), MathContext.DECIMAL128)).isEqualTo(BigDecimal.ZERO);
        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(new BigDecimal("2.50"), MathContext.DECIMAL128)).isNotEqualTo(BigDecimal.ZERO);
        assertThat(BigDecimalUtils.uncertaintyForBigDecimal(new BigDecimal("4.00"), MathContext.DECIMAL128)).isEqualTo(BigDecimal.ZERO);
    }

}

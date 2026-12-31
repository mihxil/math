package org.meeuw.test.math.numbers;

import ch.obermuhlner.math.big.BigDecimalMath;
import lombok.extern.java.Log;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.assertj.core.data.Offset;

import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.numbers.*;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.withinPercentage;

/**
 * See UncertaintyNumberOperationsTest.BigDecimals for more tests on uncertainties.
 */
@Log
class BigDecimalOperationsTest {

    BigDecimalOperations operations = BigDecimalOperations.INSTANCE;
    @Test
    void uncertaintyContextTest() {
        operations.withUncertaintyContext(() -> {
            MathContext mc = MathContextConfiguration.get().getContext();
            assertThat(mc).isSameAs(MathContextConfiguration.get().getUncertaintyContext());

            BigDecimal one = new BigDecimal("1.00000000001");
            BigDecimal two = new BigDecimal("1.00000000002");
            BigDecimal dif = one.sqrt(mc).min(two.sqrt(mc));
            log.info("" + dif);
            return null;
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"-200", "-150.5", "-2", "-0.5", "0", "0.5", "2", "150.5", "200"})
    void pow(String exp) {
        final BigDecimal value = new BigDecimal("200");
        final BigDecimal exponent = new BigDecimal(exp);
        final MathContext context = new MathContext(6);
        long count = 10000;
        {
            BigDecimal result = null;
            long nano = System.nanoTime();
            for (int i = 0; i < count; i++) {
                result = BigDecimalMath.pow(value, exponent, context);
            }
            log.info("BigDecimalMath: %s^%s=%s\n(%s /calc)".formatted(value, exponent, result, Duration.ofNanos(System.nanoTime() - nano).dividedBy(count)));
        }
        {
            BigDecimal result = null;
            long nano = System.nanoTime();
            for (int i = 0; i < count; i++) {
                result = BigDecimalMath.pow(value, exponent, context);
            }
            log.info("BigDecimalUtils: %s^%s=%s\n(%s /calc)\n".formatted( value, exponent, result, Duration.ofNanos(System.nanoTime() - nano).dividedBy(count)));
        }
    }



    @Test
    void testPowLargeNegative() {
        BigDecimal pow = BigDecimalMath.pow(new BigDecimal("200"), new BigDecimal("-200"), new MathContext(6));

        assertThat(pow).isEqualTo("6.22302E-461");
    }

    @Test
    void testSqrt() {
        BigDecimal sqrt = BigDecimalMath.sqrt(new BigDecimal("1.23e-160"), new MathContext(6));

        assertThat(sqrt).isEqualTo("1.10905E-80");
    }

    @Test
    void fractionalUncertaintyWithExtremeScaleDifference() {
        BigDecimal enormous = BigDecimal.ONE.scaleByPowerOfTen(2_000_000_000);

        assertThat(operations.getFractionalUncertainty(enormous, BigDecimal.ONE))
            .isEqualTo(BigDecimal.ONE.scaleByPowerOfTen(-2_000_000_000));
        assertThat(operations.getFractionalUncertainty(BigDecimal.ONE, enormous))
            .isEqualTo(BigDecimal.ONE);
    }

    @Test
    void numberOperationsOf() {
        assertThat(NumberOperations.of(BigDecimal.ONE)).isSameAs(operations);
        assertThat(NumberOperations.ofClass(BigDecimal.class)).isSameAs(operations);
        assertThat(NumberOperations.ofClass(Double.class)).isSameAs(DoubleOperations.INSTANCE);
    }

    @Test
    void multiplyAndAddMany() {
        assertThat(operations.multiply(new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("-4")))
            .isEqualByComparingTo("-24");
        assertThat(operations.multiply()).isEqualByComparingTo("1");
        assertThat(operations.add(new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("-4")))
            .isEqualByComparingTo("1");
        assertThat(operations.add()).isEqualByComparingTo("0");
        assertThat(operations.multiply(new BigDecimal("1.5"), BigInteger.TWO)).isEqualByComparingTo("3");
    }

    @Test
    void multiplyByFactorIsNotSupported() {
        assertThatThrownBy(() -> operations.multiply(BigDecimal.ONE, (Factor) null))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void divide() {
        assertThat(operations.divide(BigDecimal.ONE, 4).getValue()).isEqualByComparingTo("0.25");
        assertThat(operations.divideInt(BigDecimal.ONE, 4)).isEqualByComparingTo("0.25");
        assertThatThrownBy(() -> operations.divide(BigDecimal.ONE, 0))
            .isInstanceOf(DivisionByZeroException.class);
        assertThatThrownBy(() -> operations.divide(BigDecimal.ONE, BigDecimal.ZERO))
            .isInstanceOf(DivisionByZeroException.class);
    }

    @Test
    void powWithIntExponent() {
        assertThat(operations.pow(new BigDecimal("1.5"), 2)).isEqualByComparingTo("2.25");
        assertThatThrownBy(() -> operations.pow(BigDecimal.TEN, -1))
            .isInstanceOf(IllegalPowerException.class);
    }

    @Test
    void exp() {
        assertThat(operations.exp(BigDecimal.ONE).getValue().doubleValue())
            .isCloseTo(Math.E, Offset.offset(1e-15));
    }

    @Test
    void comparisons() {
        assertThat(operations.lt(BigDecimal.ONE, 2)).isTrue();
        assertThat(operations.lt(new BigDecimal("2"), 2)).isFalse();
        assertThat(operations.gte(new BigDecimal("2"), 2)).isTrue();
        assertThat(operations.gte(BigDecimal.ONE, 2)).isFalse();
        assertThat(operations.signum(new BigDecimal("-3"))).isEqualTo(-1);
        assertThat(operations.isZero(BigDecimal.ZERO)).isTrue();
        assertThat(operations.isZero(BigDecimal.ONE)).isFalse();
    }

    @Test
    void conversions() {
        BigDecimal value = new BigDecimal("1.230");
        assertThat(operations.bigDecimalValue(value)).isSameAs(value);
        assertThat(operations.fromString("1.230")).isEqualTo(value);
        assertThat(operations.zero()).isEqualTo(BigDecimal.ZERO);
        assertThat(operations.precision(value)).isEqualTo(4);
        assertThat(operations.round(new BigDecimal("1.2345"), new MathContext(2))).isEqualTo(new BigDecimal("1.2"));
        assertThat(operations.scaleByPowerOfTenExact(value, 2)).isEqualByComparingTo("123");
    }

    @Test
    void orderOfMagnitude() {
        assertThat(operations.orderOfMagnitude(new BigDecimal("123456678"))).hasValue(8);
        assertThat(operations.orderOfMagnitude(new BigDecimal("0.0123"))).hasValue(-2);
        assertThat(operations.orderOfMagnitude(BigDecimal.ZERO)).isEmpty();
        assertThat(operations.orderOfMagnitude(null)).isEmpty();
    }

    // uncertainties are calculated with only 2 digits, see MathContextConfiguration#getUncertaintyContext

    @Test
    void sinWithUncertainty() {
        // the derivative of sin in 0 is 1
        UncertainNumber<BigDecimal> sin = operations.sin(BigDecimal.ZERO, new BigDecimal("0.01"));
        assertThat(sin.getValue()).isEqualByComparingTo("0");
        assertThat(sin.getUncertainty().doubleValue()).isCloseTo(0.01, withinPercentage(5));
    }

    @Test
    void cosWithUncertainty() {
        // the derivative of cos in 0 is 0, but cos(0.01) is still about 1 - 0.01²/2: the second order term remains
        UncertainNumber<BigDecimal> cos = operations.cos(BigDecimal.ZERO, new BigDecimal("0.01"));
        assertThat(cos.getValue()).isEqualByComparingTo("1");
        assertThat(cos.getUncertainty().doubleValue()).isCloseTo(0.01 * 0.01 / 2, withinPercentage(5));
    }

    @Test
    void asinWithUncertainty() {
        // the derivative in 0.5 is 1/√0.75
        UncertainNumber<BigDecimal> asin = operations.asin(new BigDecimal("0.5"), new BigDecimal("0.01"));
        assertThat(asin.getValue().doubleValue()).isCloseTo(Math.PI / 6, Offset.offset(1e-15));
        assertThat(asin.getUncertainty().doubleValue()).isCloseTo(0.01 / Math.sqrt(0.75), withinPercentage(5));
    }

    @Test
    void acosWithUncertainty() {
        UncertainNumber<BigDecimal> acos = operations.acos(new BigDecimal("0.5"), new BigDecimal("0.01"));
        assertThat(acos.getValue().doubleValue()).isCloseTo(Math.PI / 3, Offset.offset(1e-15));
        assertThat(acos.getUncertainty().doubleValue()).isCloseTo(0.01 / Math.sqrt(0.75), withinPercentage(5));
    }

    @Test
    void tanWithUncertainty() {
        // the derivative in π/4 is 2
        BigDecimal quarterPi = BigDecimalMath.pi(new MathContext(40)).divide(BigDecimal.valueOf(4));
        UncertainNumber<BigDecimal> tan = operations.tan(quarterPi, new BigDecimal("0.01"));
        assertThat(tan.getValue().doubleValue()).isCloseTo(1, Offset.offset(1e-15));
        assertThat(tan.getUncertainty().doubleValue()).isCloseTo(0.02, withinPercentage(5));
    }

    @Test
    void atan2WithUncertainty() {
        // in (1, 1) both partial derivatives are 1/2 in absolute value
        UncertainNumber<BigDecimal> atan2 = operations.atan2(
            BigDecimal.ONE, new BigDecimal("0.01"), BigDecimal.ONE, new BigDecimal("0.01"));
        assertThat(atan2.getValue().doubleValue()).isCloseTo(Math.PI / 4, Offset.offset(1e-15));
        assertThat(atan2.getUncertainty().doubleValue()).isCloseTo(Math.hypot(0.005, 0.005), withinPercentage(5));
    }

    @Test
    void atan2InOriginHasLargeUncertainty() {
        UncertainNumber<BigDecimal> atan2 = operations.atan2(
            BigDecimal.ZERO, new BigDecimal("0.01"), BigDecimal.ONE.negate(), new BigDecimal("0.01"));
        assertThat(atan2.getValue().doubleValue()).isCloseTo(Math.PI, Offset.offset(1e-15));

        assertThatThrownBy(() -> operations.atan2(
            BigDecimal.ZERO, new BigDecimal("0.01"), BigDecimal.ZERO, new BigDecimal("0.01")))
            .isInstanceOf(ArithmeticException.class);
    }
}

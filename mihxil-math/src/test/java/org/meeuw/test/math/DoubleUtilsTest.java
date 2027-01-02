package org.meeuw.test.math;

import lombok.extern.java.Log;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Random;

import org.junit.jupiter.api.Test;

import org.meeuw.math.DoubleUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log
public class DoubleUtilsTest {

    @Test
    void uncertaintyForDouble() {
        assertThat(DoubleUtils.uncertaintyForDouble(0)).isEqualTo(4.9E-324);
        assertThat(DoubleUtils.uncertaintyForDouble(1e-300)).isEqualTo(3.31561842E-316);
        assertThat(DoubleUtils.uncertaintyForDouble(1e-100)).isEqualTo(2.5379418373156492E-116);
        assertThat(DoubleUtils.uncertaintyForDouble(1e-16)).isEqualTo(2.465190328815662E-32);
        assertThat(DoubleUtils.uncertaintyForDouble(-1)).isEqualTo(4.440892098500626E-16);
        assertThat(DoubleUtils.uncertaintyForDouble(1)).isEqualTo(4.440892098500626E-16);
    }


    @Test
    void round() {
        assertThat(DoubleUtils.round(1.2)).isEqualTo(1);
        assertThat(DoubleUtils.round(1.5)).isEqualTo(2);
        assertThat(DoubleUtils.round(-1.5)).isEqualTo(-1);
        assertThat(DoubleUtils.round(Double.POSITIVE_INFINITY)).isEqualTo(Long.MAX_VALUE);
        assertThat(DoubleUtils.round(Double.NEGATIVE_INFINITY)).isEqualTo(Long.MIN_VALUE);

        assertThatThrownBy(() -> DoubleUtils.round(Double.NaN)).isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void log10() {
        long start = System.currentTimeMillis();
        int d = 0;
        for (int i = 0; i < 1000000L; i++) {
            d = DoubleUtils.log10(123456789);
        }
        log.info("%s : %s".formatted(d, System.currentTimeMillis() - start));
        assertThat(DoubleUtils.log10(10d)).isEqualTo(1);
        assertThat(DoubleUtils.log10(20d)).isEqualTo(1);
    }


    @Test
    void implicitUncertainty() {
        assertThat(DoubleUtils.implicitUncertaintyForDouble(1, "1")).isEqualTo(0.5d);
        assertThat(DoubleUtils.implicitUncertaintyForDouble(1, "1.00")).isEqualTo(0.005d);
        assertThat(DoubleUtils.implicitUncertaintyForDouble(0.1, "0.01")).isEqualTo(0.005d);
    }

    @Test
    void pow10() {
        assertThat(DoubleUtils.pow10(0)).isEqualTo(1.0);
        assertThat(DoubleUtils.pow10(1)).isEqualTo(10.0);
        assertThat(DoubleUtils.pow10(3)).isEqualTo(1000.0);
        assertThat(DoubleUtils.pow10(-1)).isEqualTo(0.1);
        assertThat(DoubleUtils.pow10(-3)).isEqualTo(0.001);
    }

    @Test
    void pow2() {
        assertThat(DoubleUtils.pow2(0)).isEqualTo(1.0);
        assertThat(DoubleUtils.pow2(1)).isEqualTo(2.0);
        assertThat(DoubleUtils.pow2(10)).isEqualTo(1024.0);
        assertThat(DoubleUtils.pow2(-1)).isEqualTo(0.5);
        assertThat(DoubleUtils.pow2(-10)).isEqualTo(1.0 / 1024.0);
        // the same as multiplying or dividing by 2, also for subnormal numbers and overflow
        for (int e = -1100; e <= 1100; e++) {
            assertThat(DoubleUtils.pow2(e)).as("2^" + e).isEqualTo(DoubleUtils.pow(2, e));
        }
        assertThat(DoubleUtils.pow2(-1074)).isEqualTo(Double.MIN_VALUE);
        assertThat(DoubleUtils.pow2(1024)).isEqualTo(Double.POSITIVE_INFINITY);
    }

    @Test
    void powIntBase() {
        assertThat(DoubleUtils.pow(3, 0)).isEqualTo(1.0);
        assertThat(DoubleUtils.pow(3, 1)).isEqualTo(3.0);
        assertThat(DoubleUtils.pow(3, 3)).isEqualTo(27.0);
        assertThat(DoubleUtils.pow(3, -1)).isEqualTo(1.0 / 3.0);
        assertThat(DoubleUtils.pow(2, -3)).isEqualTo(0.125);
    }

    @Test
    void powDoubleBase() {
        // When base is 0, the implementation returns 1 (regardless of exponent)
        assertThat(DoubleUtils.pow(0.0, 5)).isEqualTo(1.0);
        assertThat(DoubleUtils.pow(2.0, 0)).isEqualTo(1.0);
        assertThat(DoubleUtils.pow(2.5, 2)).isEqualTo(6.25);
        assertThat(DoubleUtils.pow(4.0, -1)).isEqualTo(0.25);
    }

    @Test
    void max() {
        assertThat(DoubleUtils.max(1.0, 3.0, 2.0)).isEqualTo(3.0);
        assertThat(DoubleUtils.max(-5.0, -1.0, -3.0)).isEqualTo(-1.0);
        assertThat(DoubleUtils.max(Double.NEGATIVE_INFINITY, 0.0)).isEqualTo(0.0);
        assertThat(DoubleUtils.max(7.0)).isEqualTo(7.0);
        assertThat(DoubleUtils.max(Double.POSITIVE_INFINITY, 1.0)).isEqualTo(Double.POSITIVE_INFINITY);
    }

    @Test
    void leastSignificantBit() {
        assertThat(DoubleUtils.leastSignificantBit(1.0)).isEqualTo(-51);
        assertThat(DoubleUtils.leastSignificantBit(2.0)).isEqualTo(-50);
        assertThat(DoubleUtils.leastSignificantBit(-1.0)).isEqualTo(-51);
    }

    @Test
    void isExactProductDoubles() {
        assertThat(DoubleUtils.isExactProduct(2.0, 3.0)).isTrue();
        assertThat(DoubleUtils.isExactProduct(0.5, 4.0)).isTrue();
        assertThat(DoubleUtils.isExactProduct(0.0, 999.0)).isTrue();
        assertThat(DoubleUtils.isExactProduct(1.0, 0.0)).isTrue();

        assertThat(DoubleUtils.isExactProduct(Double.NaN, 1.0)).isFalse();
        assertThat(DoubleUtils.isExactProduct(1.0, Double.NaN)).isFalse();
        assertThat(DoubleUtils.isExactProduct(Double.POSITIVE_INFINITY, 1.0)).isFalse();
        assertThat(DoubleUtils.isExactProduct(1.0, Double.NEGATIVE_INFINITY)).isFalse();

        // 0.1 * 0.2 is not exactly representable in IEEE 754
        assertThat(DoubleUtils.isExactProduct(0.1, 0.2)).isFalse();
    }

    @Test
    void isExactSum() {
        assertThat(DoubleUtils.isExactSum(1, 1)).isTrue();
        assertThat(DoubleUtils.isExactSum(0.5, -0.25)).isTrue();
        assertThat(DoubleUtils.isExactSum(1e16, 1)).isFalse();
        assertThat(DoubleUtils.isExactSum(0.1, 0.2)).isFalse();
        assertThat(DoubleUtils.isExactSum(Double.MAX_VALUE, Double.MAX_VALUE)).isFalse();
        assertThat(DoubleUtils.isExactSum(Double.NaN, 1)).isFalse();
        assertThat(DoubleUtils.isExactSum(0.25, 0.5)).isTrue();
        assertThat(DoubleUtils.isExactSum(1.5, 2.25)).isTrue();
        // the doubles add up without rounding, but not to the sum of the decimals, 307.699164958665
        assertThat(668.567668539949 + -360.868503581284).isEqualTo(307.69916495866494);
        assertThat(DoubleUtils.isExactSum(668.567668539949, -360.868503581284)).isFalse();
    }

    @Test
    void isExactPower() {
        assertThat(DoubleUtils.isExactPower(-2, 2, 4)).isTrue();
        assertThat(DoubleUtils.isExactPower(2, -1, 0.5)).isTrue();
        assertThat(DoubleUtils.isExactPower(3, -1, 1d / 3)).isFalse();
        assertThat(DoubleUtils.isExactPower(1.1, 2, Math.pow(1.1, 2))).isFalse();
        assertThat(DoubleUtils.isExactPower(0.5, 2, Math.pow(0.5, 2))).isTrue();
        assertThat(DoubleUtils.isExactPower(0.5, 3, 0.125)).isTrue();
        assertThat(DoubleUtils.isExactPower(7, 0, 1)).isTrue();
        assertThat(DoubleUtils.isExactPower(0, -1, Double.POSITIVE_INFINITY)).isFalse();
        assertThat(DoubleUtils.isExactPower(3, 40, Math.pow(3, 40))).isFalse();
        assertThat(DoubleUtils.isExactPower(3, 33, Math.pow(3, 33))).isTrue();
    }

    @Test
    void isExactProductBigInteger() {
        assertThat(DoubleUtils.isExactProduct(2.0, BigInteger.valueOf(3))).isTrue();
        assertThat(DoubleUtils.isExactProduct(0.5, BigInteger.valueOf(4))).isTrue();
        assertThat(DoubleUtils.isExactProduct(0.0, BigInteger.valueOf(999))).isTrue();
        assertThat(DoubleUtils.isExactProduct(1.0, BigInteger.ZERO)).isTrue();

        assertThat(DoubleUtils.isExactProduct(Double.NaN, BigInteger.ONE)).isFalse();
        assertThat(DoubleUtils.isExactProduct(Double.POSITIVE_INFINITY, BigInteger.ONE)).isFalse();
        assertThat(DoubleUtils.isExactProduct(1.0, null)).isFalse();
    }

    @Test
    void vectors() {
        double[] a = {1, 2, 3};
        double[] b = {4, 6, 8};
        assertThat(DoubleUtils.plus(a, b)).containsExactly(5, 8, 11);
        assertThat(DoubleUtils.minus(b, a)).containsExactly(3, 4, 5);
        assertThat(DoubleUtils.times(a, 2)).containsExactly(2, 4, 6);
        assertThat(DoubleUtils.midpoint(a, b)).containsExactly(2.5, 4, 5.5);
        assertThat(DoubleUtils.dot(a, b)).isEqualTo(40);
        assertThat(DoubleUtils.cross(new double[]{1, 0, 0}, new double[]{0, 1, 0})).containsExactly(0, 0, 1);
        assertThat(DoubleUtils.cross(a, b)).containsExactly(-2, 4, -2);
        assertThat(DoubleUtils.length(new double[]{3, 4})).isEqualTo(5);
        assertThat(DoubleUtils.distance(a, new double[]{4, 6, 3})).isEqualTo(5);
        assertThat(DoubleUtils.normalize(new double[]{0, 3, 4})).containsExactly(0, 0.6, 0.8);
    }


    private static final double[] EDGES = {
        0, -0.0, 0.125, -0.125, 1.005, 2.675, -0.001, -0.005, 0.004999, 1e-9, -1e-9, 12.5, -12.5, 100, 99.995, 0.5, -0.5,
        1e14, 1e16, -1e16, Double.MIN_VALUE, 0.1 + 0.2, 1.0 / 3, -2.0 / 3, Double.NaN
    };

    /**
     * The fast way gives the very same as {@link String#format} and {@link BigDecimal} do.
     */
    @Test
    void formatSameAsSlowWays() {
        Random random = new Random(1);
        for (int i = 0; i < 200_000; i++) {
            double value = i < EDGES.length ? EDGES[i] : (random.nextDouble() - 0.5) * Math.pow(10, random.nextInt(12) - 4);
            if (i % 7 == 0 && i >= EDGES.length) {
                // many that are, or are near, a half
                value = Math.round(value * 1000) / 1000.0;
            }
            for (int decimals = 0; decimals <= 7; decimals++) {
                assertThat(DoubleUtils.format(value, decimals, false)).as("%s with %s decimals", value, decimals)
                    .isEqualTo(String.format(Locale.ROOT, "%." + decimals + "f", value));
                if (Double.isFinite(value)) {
                    assertThat(DoubleUtils.format(value, decimals, true)).as("%s with at most %s decimals", value, decimals)
                        .isEqualTo(BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
                }
            }
        }
    }

    @Test
    void format() {
        assertThat(DoubleUtils.format(1.5, 2, false)).isEqualTo("1.50");
        assertThat(DoubleUtils.format(1.5, 2, true)).isEqualTo("1.5");
        assertThat(DoubleUtils.format(-0.001, 2, false)).isEqualTo("-0.00");
        assertThat(DoubleUtils.format(-0.001, 2, true)).isEqualTo("0");
        assertThat(DoubleUtils.format(0.125, 2, true)).isEqualTo("0.13");
    }
}

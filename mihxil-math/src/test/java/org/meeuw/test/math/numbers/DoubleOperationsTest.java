/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.test.math.numbers;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.assertj.core.data.Offset;
import org.meeuw.math.DoubleUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.numbers.DoubleOperations.INSTANCE;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
class DoubleOperationsTest {

    @Test
    void getFractionalUncertainty() {
        assertThat(INSTANCE.getFractionalUncertainty(1d, 0.5))
            .isEqualTo(0.3333333333333333);
    }

    @Test
    void  sqr() {
        assertThat(INSTANCE.sqr(5.d)).isEqualTo(25d);
    }

    @Test
    void sqrt() {
        assertThat(INSTANCE.sqrt(25.d).getValue()).isEqualTo(5d);
    }

    @Test
    void  abs() {
        assertThat(INSTANCE.abs(25.d)).isEqualTo(25d);
        assertThat(INSTANCE.abs(-25.d)).isEqualTo(25d);
        assertThat(INSTANCE.abs(0.d)).isEqualTo(0d);
    }

    @Test
    void reciprocal() {
        assertThat(INSTANCE.reciprocal(5d).getValue()).isEqualTo(0.2);
        assertThat(INSTANCE.reciprocal(-5d).getValue()).isEqualTo(-0.2);
        assertThatThrownBy(() -> INSTANCE.reciprocal(0d)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    void negate() {
        assertThat(INSTANCE.negate(5d)).isEqualTo(-5d);
    }

    @Test
    void multiply() {
        assertThat(INSTANCE.multiply((Double) 5d, (Double) 3d)).isEqualTo(15d);
        assertThat(INSTANCE.multiply(5d, 3d, -4d)).isEqualTo(-60);
        assertThat(INSTANCE.multiply(3d, 5)).isEqualTo(15);
    }

    @Test
    void divide() {
        assertThat(INSTANCE.divide(1d, 2d).getValue()).isEqualTo(0.5);
    }

    @Test
    void add() {
        assertThat(INSTANCE.add(1d, 2d)).isEqualTo(3.0);
    }

    @Test
    void testAdd() {
        assertThat(INSTANCE.add(1d, 2d, 3d)).isEqualTo(6d);
    }

    @Test
    void pow() {
        assertThat(INSTANCE.pow(2d, 3d).getValue()).isEqualTo(8d);
    }

    @Test
    void testPow() {
        assertThat(INSTANCE.pow(2d, 3)).isEqualTo(8d);
    }

    @Test
    void lt() {
        assertThat(INSTANCE.lt(1d, 2d)).isTrue();
        assertThat(INSTANCE.lt(2d, 2d)).isFalse();
    }

    @Test
    void lte() {
        assertThat(INSTANCE.lte(1d, 2d)).isTrue();
        assertThat(INSTANCE.lte(2d, 2d)).isTrue();
    }

    @Test
    void gte() {
        assertThat(INSTANCE.gte(1d, 2d)).isFalse();
        assertThat(INSTANCE.gte(2d, 1d)).isTrue();
        assertThat(INSTANCE.gte(2d, 2d)).isTrue();
    }

    @Test
    void isFinite() {
        assertThat(INSTANCE.isFinite(1d)).isTrue();
        assertThat(INSTANCE.isFinite(Double.NEGATIVE_INFINITY)).isFalse();
    }

    @Test
    void isNaN() {
        assertThat(INSTANCE.isNaN(1d)).isFalse();
        assertThat(INSTANCE.isNaN(Double.NEGATIVE_INFINITY)).isFalse();
        assertThat(INSTANCE.isNaN(Double.NaN)).isTrue();
    }

    @Test
    void signum() {
        assertThat(INSTANCE.signum(1d)).isEqualTo(1);
        assertThat(INSTANCE.signum(-10d)).isEqualTo(-1);
        assertThat(INSTANCE.signum(0d)).isEqualTo(0);
    }

    @Test
    void bigDecimalValue() {
        assertThat(INSTANCE.bigDecimalValue(123.456d)).isEqualTo(new BigDecimal("123.456"));
    }

    @Test
    void sin() {
        assertThat(INSTANCE.sin(Math.PI).getValue()).isCloseTo(0, Offset.offset(0.0001));
        assertThat(INSTANCE.sin(1d).getUncertainty()).isEqualTo(3.1401849173675503E-16);
    }

    @Test
    void cos() {
        assertThat(INSTANCE.cos(Math.PI).getValue()).isCloseTo(-1, Offset.offset(0.0001));
        double input = 1d;
        double expectedUncertainty = Math.hypot(
            DoubleUtils.uncertaintyForDouble(Math.cos(input)),
            Math.abs(Math.sin(input)) * DoubleUtils.uncertaintyForDouble(input)
        );
        assertThat(INSTANCE.cos(input).getUncertainty()).isEqualTo(expectedUncertainty);
    }

    @Test
    void asin() {
        double input = 0.5d;
        double derivative = Math.abs(1d / Math.sqrt(1d - (input * input)));
        double expectedUncertainty = Math.hypot(
            DoubleUtils.uncertaintyForDouble(Math.asin(input)),
            derivative * DoubleUtils.uncertaintyForDouble(input)
        );
        assertThat(INSTANCE.asin(input).getUncertainty()).isEqualTo(expectedUncertainty);
    }

    @Test
    void acos() {
        double input = 0.5d;
        double derivative = Math.abs(1d / Math.sqrt(1d - (input * input)));
        double expectedUncertainty = Math.hypot(
            DoubleUtils.uncertaintyForDouble(Math.acos(input)),
            derivative * DoubleUtils.uncertaintyForDouble(input)
        );
        assertThat(INSTANCE.acos(input).getUncertainty()).isEqualTo(expectedUncertainty);
    }

    @Test
    void max() {
        assertThat(INSTANCE.max(1d, 2d, 3d, 3d, 4d, 5d, -10d, -2d)).isEqualTo(5d);
    }
    @Test
    void min() {
        assertThat(INSTANCE.min(1d, 2d, 3d, 3d, 4d, 5d, -10d, -2d)).isEqualTo(-10d);
    }

    @Test
    void asinWithUncertainty() {
        // the derivative in 0.5 is 1/√0.75
        assertThat(INSTANCE.asin(0.5, 0.01).getUncertainty()).isCloseTo(0.01 / Math.sqrt(0.75), Offset.offset(1e-12));
        // where the derivative is infinite, the uncertainty is the whole range
        assertThat(INSTANCE.asin(1d, 0.01).getUncertainty()).isCloseTo(Math.PI, Offset.offset(1e-12));
    }

    @Test
    void acosWithUncertainty() {
        assertThat(INSTANCE.acos(0.5, 0.01).getValue()).isCloseTo(Math.PI / 3, Offset.offset(1e-12));
        assertThat(INSTANCE.acos(0.5, 0.01).getUncertainty()).isCloseTo(0.01 / Math.sqrt(0.75), Offset.offset(1e-12));
    }

    @Test
    void tanWithUncertainty() {
        // the derivative in π/4 is 2
        assertThat(INSTANCE.tan(Math.PI / 4, 0.01).getUncertainty()).isCloseTo(0.02, Offset.offset(1e-12));
    }

    @Test
    void atan2WithUncertainty() {
        // in (1, 1) both partial derivatives are 1/2 in absolute value
        assertThat(INSTANCE.atan2(1d, 0.01, 1d, 0.01).getUncertainty()).isCloseTo(Math.hypot(0.005, 0.005), Offset.offset(1e-12));
        assertThat(INSTANCE.atan2(0d, 0.01, 0d, 0.01).getUncertainty()).isGreaterThan(0d);
    }

    @Test
        void orderOfMagnitude() {
        assertThat(INSTANCE.orderOfMagnitude(123456678d)).hasValue(8);

       /* long nanos = System.nanoTime();
        for (long i = 1; i < 1_000_000; i++) {
            int r = INSTANCE.orderOfMagnitude((double) i).getAsInt();
            if (i % 10_000 == 0) {
                System.out.println(i + ":" + r);
            }
        }
        System.out.println(Duration.ofNanos(System.nanoTime() - nanos));
        nanos = System.nanoTime();
        for (long i = 1; i < 1_000_000; i++) {
            int r = (int) Math.floor(Math.log10((double) i));
            if (i % 10_000 == 0) {
                System.out.println(i + ":" + r);
            }
        }
        System.out.println(Duration.ofNanos(System.nanoTime() - nanos));*/

    }
}

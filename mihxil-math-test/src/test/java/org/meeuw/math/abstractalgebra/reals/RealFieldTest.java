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
package org.meeuw.math.abstractalgebra.reals;

import lombok.extern.java.Log;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.assertj.core.api.Assertions;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.jupiter.*;
import org.meeuw.math.DoubleUtils;
import org.meeuw.math.exceptions.InvalidUncertaintyException;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.theories.abstractalgebra.*;

import static java.lang.Double.NaN;
import static java.lang.Math.PI;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.DoubleUtils.uncertaintyForDouble;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.*;
import static org.meeuw.math.abstractalgebra.reals.RealField.INSTANCE;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;

/**
 * @author Michiel Meeuwissen
 * @since 0.4

 */
@Log
@WithUncertaintyConfiguration(notation = UncertaintyConfiguration.Notation.PLUS_MINUS, stripZeros = false)
class RealFieldTest implements
    CompleteScalarFieldTheory<RealNumber>,
    MetricSpaceTheory<RealNumber, RealNumber>,
    UncertainDoubleTheory<RealNumber> {

    /**
     * A name is no number, also in the notation that guesses the uncertainty from the digits, so it is no constant
     * either, unless the field has a method for it.
     */
    @Test
    void notANumber() {
        ConfigurationService.withAspect(UncertaintyConfiguration.class, c -> c.withNotation(UncertaintyConfiguration.Notation.ROUND_VALUE), () -> {
            assertThatThrownBy(() -> INSTANCE.fromString("a")).isInstanceOf(NotParsable.class);
            assertThat(INSTANCE.getConstant("a")).isEmpty();
            assertThat(INSTANCE.getConstant("pi")).isPresent();
        });
    }

    @Test
    void test() {
        assertThatThrownBy(() -> new DoubleElement(1, 0).immutableInstanceOfPrimitives(1, -1)).isInstanceOf(InvalidUncertaintyException.class);
        assertThatAlgebraically(exactly(5d).times(2).times(of(6d))).isEqualTo(exactly(60d));
        assertThat(of(0d).getConfidenceInterval().getLow()).isEqualTo(DoubleElement.EPSILON_FACTOR * -4.9E-324);
        assertThat(of(0d).getConfidenceInterval().getHigh()).isEqualTo(DoubleElement.EPSILON_FACTOR * 4.9E-324);
    }

    @Test
    void testToString() {
        DoubleElement uncertainDouble = new DoubleElement(5, 1);
        assertThat(uncertainDouble.toString()).isEqualTo("5.0 ± 1.0");
    }

    @Test
    @WithRounding
    void testRoundedToString() {
        DoubleElement uncertainDouble = DoubleElement.of(0.09999999999999995);
        assertThat(uncertainDouble.toString()).isEqualTo("0.1");
    }

    @Test
    void confidenceInterval() {
        assertThat(new DoubleElement(5, 0.5).eq(new DoubleElement(6, 2))).isTrue();
        assertThat(new DoubleElement(6, 2).eq(new DoubleElement(5, 0.5))).isTrue();
        assertThat(new DoubleElement(6, 2).eq(new DoubleElement(5, 1.5))).isTrue();
        assertThat(new DoubleElement(6, 0.1).eq(new DoubleElement(5, 0.1))).isFalse();
    }

    @Test
    void confidenceIntervalInf() {
        assertThat(new DoubleElement(Double.POSITIVE_INFINITY, 10).eq(new DoubleElement(Double.POSITIVE_INFINITY, 20))).isTrue();
    }

    @Test
    void string() {
        assertThat(DoubleElement.of(1).toString()).isEqualTo("1.000000000000000");
        RealNumber half  = of(1).dividedBy(of(2));
        assertThat(half.doubleUncertainty()).isEqualTo(6.661338147750939E-16);
        assertThat(half.toString()).isEqualTo("0.50000000000000"); // rounding errors only
        assertThat(new DoubleElement(5, 0.1).toString()).isEqualTo("5.00 ± 0.10");
    }

    @Test
    void stringOfExact() {
        //                              these digits are too exact
        double val = 0.1482401572043123_52345;
        RealNumber rn = RealNumber.of(val);
        assertThat(rn.toString())
            //.isEqualTo("" + val)
            .isEqualTo("0.148240157204312");
    }

    @Test
    void minus() {
        assertThatAlgebraically(of(1).minus(of(0))).isEqualTo(of(1));
    }

    @Test
    void fractionalUncertainty() {
        DoubleElement ex = new DoubleElement(2.36, 0.04);
        assertThat(ex.doubleFractionalUncertainty()).isEqualTo(0.016666666666666666);
        assertThat(ex.sqr().doubleFractionalUncertainty()).isEqualTo(0.03278688524590194);
        assertThat(ex.sqr().toString()).isEqualTo("5.57 ± 0.19");
    }

    @Test
    void nearZero() {
        DoubleElement zero = DoubleElement.SMALLEST;
        DoubleElement someNumber = new DoubleElement(5, 0.1);

        DoubleElement product = someNumber.times(zero);
        log.info("%s . %s = %s".formatted(someNumber, zero, product));
    }

    @Test
    void considerMultiplicationByZero() {
        DoubleElement nan = new DoubleElement(NaN, 1d);
        DoubleElement zero = new DoubleElement(0, 1d);

        Assertions.assertThat(DoubleElement.considerMultiplicationBySpecialValues(nan, zero).doubleValue()).isEqualTo(Double.valueOf(NaN));
        assertThat(DoubleElement.considerMultiplicationBySpecialValues(zero, nan).doubleValue()).isEqualTo(Double.valueOf(NaN));

        assertThatAlgebraically(new DoubleElement(5, 1).times(ZERO)).isEqualTo(ZERO);
        assertThat(new DoubleElement(5, 1).times(new DoubleElement(0, 1)).doubleValue()).isEqualTo(0);
        assertThat(new DoubleElement(5, 1).times(new DoubleElement(0, 1)).doubleUncertainty()).isEqualTo(6);
        assertThat(new DoubleElement(0, 1).times(new DoubleElement(0, 1)).doubleUncertainty()).isEqualTo(2);

    }

    @Test
    void considerMultiplicationByNaN() {
        DoubleElement a = new DoubleElement(NaN, 1d);
        DoubleElement b = new DoubleElement(1, 1d);


        assertThat(DoubleElement.considerMultiplicationBySpecialValues(a, b).doubleValue()).isEqualTo(Double.valueOf(NaN));
        assertThat(DoubleElement.considerMultiplicationBySpecialValues(b, a).doubleValue()).isEqualTo(Double.valueOf(NaN));

        assertThatAlgebraically(new DoubleElement(5, 1).times(ZERO)).isEqualTo(ZERO);
    }

    @Test
    void divideOne() {
        withLooseEquals(() -> {
            RealNumber divided = ONE.dividedBy(999999L);
            RealNumber multiplied = divided.times(999999L);
            assertThatAlgebraically(multiplied).isEqualTo(ONE);
        });
    }

    @Test
    void adjugate() {
        withLooseEquals(() -> {

            DoubleElement[][] realNumbers = new DoubleElement[][]{
                new DoubleElement[]{exactly(-3), exactly(2), exactly(-5)},
                new DoubleElement[]{exactly(-1), exactly(0), exactly(-2)},
                new DoubleElement[]{exactly(3), exactly(-4), exactly(-1)}
            };

            assertThat(INSTANCE.adjugate(realNumbers)).isDeepEqualTo(
                new DoubleElement[][]{
                    new DoubleElement[]{exactly(-8), exactly(22), exactly(-4)},
                    new DoubleElement[]{of(-7), of(18), of(-1)},
                    new DoubleElement[]{of(4), of(-6), of(2)}
                }
            );
        });
    }

    @Test
    void ln() {
        RealNumber ln = of(800).ln();
        log.info("ln(800) = " + ln);
        //                                                   6.68461172766792729628
        assertThat(ln.toString()).isEqualTo("6.68461172766793");

    }

    @Test
    void expUncertainty() {
        DoubleElement input = of(2d, 0.1d);
        RealNumber exp = input.exp();
        double result = Math.exp(2d);
        double expected = DoubleUtils.max(
            uncertaintyForDouble(result),
            result * Math.max(input.doubleUncertainty(), uncertaintyForDouble(2d))
        );
        assertThat(exp.doubleUncertainty()).isEqualTo(expected);
    }

    @Test
    void cosUncertainty() {
        DoubleElement input = of(2d, 0.1d);
        RealNumber cos = input.cos();
        double result = Math.cos(2d);
        double propagated = Math.abs(Math.sin(2d)) * Math.max(
            input.doubleUncertainty(),
            uncertaintyForDouble(2d)
        );
        double expected = Math.hypot(
            uncertaintyForDouble(result),
            propagated
        );
        assertThat(cos.doubleUncertainty()).isEqualTo(expected);
    }

    @Test
    void exactOnlyIfItIs() {
        assertThat(exactly(1).plus(exactly(1)).isExact()).isTrue();
        assertThat(exactly(0.1).plus(exactly(0.2)).isExact()).isFalse();
        assertThat(exactly(-2).pow(exactly(2)).doubleValue()).isEqualTo(4d);
        assertThat(exactly(-2).pow(exactly(2)).isExact()).isTrue();
        assertThat(exactly(2).pow(-1).isExact()).isTrue();
        assertThat(exactly(3).pow(-1).isExact()).isFalse();
        assertThat(exactly(1).dividedBy(exactly(3)).isExact()).isFalse();
        assertThat(exactly(1.1).pow(2).isExact()).isFalse();
        assertThat(exactly(4).sqrt().doubleValue()).isEqualTo(2d);
        assertThat(exactly(4).sqrt().isExact()).isTrue();
        assertThat(exactly(2).sqrt().isExact()).isFalse();
    }

    @Test
    void expExactStillHasRoundingUncertainty() {
        RealNumber exp = exactly(0d).exp();
        assertThat(exp.doubleUncertainty()).isEqualTo(uncertaintyForDouble(1d));
    }

    @Test
    void weightedAverageOfZeros() {
        RealNumber n1 = RealNumber.of(0);
        RealNumber n2 = RealNumber.of(0);
        RealNumber weighted = n1.weightedAverage(n2);
        assertThatAlgebraically(weighted).isEqualTo(DoubleElement.of(0));
    }

    @Test
    void determinant2() {
           DoubleElement[][] realNumbers = new DoubleElement[][] {
            new DoubleElement[]{DoubleElement.of(1), DoubleElement.of(2)},
            new DoubleElement[]{DoubleElement.of(3), DoubleElement.of(4)},
        };

        assertThatAlgebraically(RealField.INSTANCE.determinant(realNumbers)).isEqualTo(DoubleElement.of(-2));
    }

    @Test
    void weightedAverageOfZero() {
        withLooseEquals(() -> {
            DoubleElement n1 = DoubleElement.of(-906.2970587338823);
            DoubleElement n2 = DoubleElement.of(0);
            RealNumber weighted = n1.weightedAverage(n2);
            assertThatAlgebraically(weighted).isEqualTo(DoubleElement.of(0));
        });
    }

    @Override
    @Provide
    public Arbitrary<RealNumber> elements() {
        return
            Arbitraries.randomValue(
                (random) ->
                    RealNumber.of(2000 * random.nextDouble() - 1000))
                .injectDuplicates(0.1)
                .dontShrink()
                .edgeCases(realNumberConfig -> {
                    realNumberConfig.add(RealNumber.of(0));
                    realNumberConfig.add(RealNumber.of(-1));
                    realNumberConfig.add(ONE);
                    realNumberConfig.add(ZERO);
                    realNumberConfig.add(RealNumber.of(1));
                })
            ;
    }

    @Test
    void sinPi() {
        RealNumber sin = DoubleElement.of(PI).sin();
        assertThatAlgebraically(sin).isEqTo(INSTANCE.zero());
    }

    @Test
    void pow() {
        DoubleElement w = new DoubleElement(-1971, 680);
        assertThat(w.pow(-2).doubleUncertainty()).isPositive();
    }

    /** {@code vⁿ⁻¹} overflows here, but {@code vⁿ} itself doesn't. */
    @Test
    void uncertaintyOfLargePowerDoesNotOverflow() {
        // Math.pow gives 1.0000000000000006E306, so it is off by a rounding error
        assertThat(DoubleElement.exactly(1e-34).pow(-9).doubleFractionalUncertainty()).isBetween(0d, 1e-15);
        assertThat(new DoubleElement(1e-34, 1e-36).pow(-9).doubleFractionalUncertainty()).isBetween(0.08, 0.1);
    }
}

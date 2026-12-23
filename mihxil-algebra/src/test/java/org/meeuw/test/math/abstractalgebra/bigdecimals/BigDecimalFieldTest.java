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
package org.meeuw.test.math.abstractalgebra.bigdecimals;

import java.math.BigDecimal;
import java.math.MathContext;

import net.jqwik.api.*;
import net.jqwik.api.arbitraries.DoubleArbitrary;
import org.junit.jupiter.api.Test;
import org.assertj.core.data.Offset;
import org.assertj.core.data.Percentage;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.jupiter.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.numbers.BigDecimalOperations;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.text.FormatService;
import org.meeuw.math.text.UncertainNumberFormat;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.theories.abstractalgebra.CompleteScalarFieldTheory;
import org.meeuw.theories.abstractalgebra.MetricSpaceTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.configuration.ConfigurationService.withAspect;
import static org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement.of;
import static org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField.INSTANCE;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@WithUncertaintyConfiguration(notation = UncertaintyConfiguration.Notation.ROUND_VALUE, stripZeros = false)
class BigDecimalFieldTest implements
    CompleteScalarFieldTheory<BigDecimalElement>,
    MetricSpaceTheory<BigDecimalElement, BigDecimalElement> {

    @Test
    void test() {
        withLooseEquals(() -> {
            assertThat(
                of(5d).times(2).times(of(6d))
            ).isEqualTo(of(60d));
        });
    }

    @Test
    void uncertaintyOfDoubles() {

        // uncertainty in the double
        assertThat(of(5).getUncertainty()).isEqualTo("1.8E-15");
        assertThat(of(50).getUncertainty()).isEqualTo("1.4E-14");
        assertThat(of(5e-4).getUncertainty()).isEqualTo("2.2E-19");

        assertThat(of(5e-4).times(5).getUncertainty()).isEqualTo("1.1E-18");
        assertThat(of(4_503_599_627_370_497d).getUncertainty()).isEqualTo("2.0");
    }

    @Test
    void uncertaintyOfBigDecimal() {
        // BigDecimals intrinsically know their uncertainty, and can be exact.
        assertThat(of("5").getUncertainty()).isEqualTo("0");
    }
    @Test
    void uncertaintyPropagation() {
        assertThat(
            of(4_503_599_627_370_497d)
                .minus(
                    of(4_503_599_627_370_496d
                    )).getUncertainty())
            .isCloseTo(new BigDecimal("2.8"), Offset.offset(new BigDecimal("0.1")));
    }

    @Test
    void divisionUncertainty() {
        // by division, exactness gets lost
        BigDecimalElement half = of("1").dividedBy(of("2"));
        assertThat(half.getUncertainty()).isEqualTo("1e-" + BigDecimalOperations.INSTANCE.context().getPrecision()); //

    }

    @Test
    void divisionUncertaintyConfiguredLessPrecise() {
        withAspect(MathContextConfiguration.class, mc ->
            mc.withContext(new MathContext(2)), () -> {
            BigDecimalElement half = of("1").dividedBy(of("2"));
            assertThat(half.getUncertainty()).isEqualTo("0.01"); //
        });

    }

    /**
     * A name is no number, so it is no constant either, unless the field has a method for it.
     */
    @Test
    void notANumber() {
        assertThatThrownBy(() -> INSTANCE.fromString("a")).isInstanceOf(NotParsable.class);
        assertThat(INSTANCE.getConstant("a")).isEmpty();
        assertThat(INSTANCE.getConstant("pi")).isPresent();
    }

    @Test
    void basic() {
        assertThat(of(5).minus(of(4))).isEqualTo(of(1));
        assertThat(of(5).p(INSTANCE.zero())).isEqualTo(of(5));
        assertThat(of("-539.4562718339926").plus(INSTANCE.zero())).isEqualTo(of("-539.4562718339926"));
    }

    @Test
    void reciprocalExample() {
        BigDecimalElement e = of(-859.3420301563415);
        BigDecimalElement reciprocal = e.reciprocal();
        BigDecimalElement timesItself = reciprocal.times(e);
        assertThat(timesItself.eq(e.getStructure().one()))
            .withFailMessage("%s · %s ^ -1 = %s != 1", e, e, timesItself )
            .isTrue();
    }

    @Test
    void pow() {
        BigDecimalElement base = of(300);
        BigDecimalElement exponent = of(-30.1);
        assertThat(base.pow(exponent).doubleValue()).isNotEqualTo(0d);
    }

    @Test
    @WithNumberConfiguration(maxPrecision = 20)
    void epiminuspi() {
        BigDecimalElement twenty = INSTANCE.e().pow(INSTANCE.pi()).minus(INSTANCE.pi());
        assertThat(twenty.toString()).isEqualTo("19.99909997918947576727");
    }

    @Test
    void tetration() {

        BigDecimalElement two = of(2);

        withLooseEquals(() -> {

            assertThat(two.tetration(2)).isEqualTo(of(4));
            assertThat(two.tetration(3)).isEqualTo(of(16));
            assertThat(two.tetration(4)).isEqualTo(of(65_536));
            assertThat(two.tetration(5)).isEqualTo(of("2.003529930406846464979072351560255750447825475569751419265016973710894059556311453089506130880933348E+19728"));

        });

        BigDecimalElement three = of(3);

        withLooseEquals(() -> {
            assertThat(three.tetration(2)).isEqualTo(of(27));
            assertThat(three.tetration(3)).isEqualTo(of("7625597484987"));
        });

    }


    @Property
    void timesDouble(
        @ForAll(ELEMENTS) BigDecimalElement e,
        @ForAll("doubles") Double multiplier) {
        assertThat(e.times(multiplier).getValue().doubleValue())
            .isCloseTo(e.getValue().doubleValue() * multiplier, Percentage.withPercentage(0.001));
    }

    @Provide
    public DoubleArbitrary doubles() {
        return Arbitraries.doubles();
    }

    @Override
    @Provide
    public Arbitrary<BigDecimalElement> elements() {
        return Arbitraries.randomValue((random) -> of(2000 * random.nextDouble() - 1000))
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases(config -> {
                config.add(BigDecimalElement.ZERO);
                config.add(BigDecimalElement.ONE);
                config.add(BigDecimalElement.ONE.negation());
            })
            ;
    }

    @Test
    void simpleToString() {
        assertThat(of("1234").toString()).isEqualTo("1234");
    }

    @Test
    @WithUncertaintyConfiguration(stripZeros = false)
    @WithNumberConfiguration(maxPrecision = 10000)
    void simpleToStringKeepZeros() {
        BigDecimalElement parsed = of("1234.5678901234556890");
        assertThat(parsed.toString()).isEqualTo("1234.5678901234556890");
    }

    @Test
    @WithNumberConfiguration(maxPrecision =  2)
    void stringMaxPrecision() {
        var e = of("1234.5678901234556890");
        UncertainNumberFormat<?> format = FormatService.getFormat(e, ConfigurationService.getConfiguration())
            .filter(f -> f instanceof UncertainNumberFormat<?>)
            .map(f -> (UncertainNumberFormat<?>) f)
            .findFirst()
            .get();
        assertThat(format.getMaximalPrecision()).isEqualTo(2);
        assertThat(format.format(e)).isEqualTo("1234.57");
        assertThat(e.toString()).isEqualTo("1234.57");
        assertThat(of("1234").toString()).isEqualTo("1234");
    }
}

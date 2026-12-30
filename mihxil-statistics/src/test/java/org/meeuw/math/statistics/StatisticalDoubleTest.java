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
package org.meeuw.math.statistics;

import lombok.extern.java.Log;

import java.util.Random;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.jupiter.WithRounding;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.math.uncertainnumbers.CompareConfiguration;
import org.meeuw.theories.abstractalgebra.CompleteScalarFieldTheory;
import org.meeuw.theories.abstractalgebra.UncertainDoubleTheory;

import static net.jqwik.api.RandomDistribution.uniform;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.configuration.ConfigurationService.getConfigurationAspect;
import static org.meeuw.configuration.ConfigurationService.withAspect;


/**
 * @author Michiel Meeuwissen
 */
@WithRounding
@Log
public class StatisticalDoubleTest implements
    UncertainDoubleTheory<RealNumber>,
    CompleteScalarFieldTheory<RealNumber> {

    /**
     * The uncertainty of the elementary functions is propagated: that of the square root of {@code 100 ± 1} is
     * {@code 1 / (2 √100) = 0.05}, not the square root itself.
     */
    @Test
    void elementaryFunctionsPropagateUncertainty() {
        StatisticalDoubleImpl hundred = new StatisticalDoubleImpl().enter(99, 101);
        assertThat(hundred.getValue()).isEqualTo(100d);
        assertThat(hundred.getUncertainty()).isEqualTo(1d);
        RealNumber sqrt = hundred.sqrt();
        assertThat(sqrt.getValue()).isEqualTo(10d);
        assertThat(sqrt.getUncertainty()).isCloseTo(0.05, withPercentage(1));
        assertThat(hundred.root(3).getUncertainty()).isCloseTo(Math.cbrt(100) / 300, withPercentage(1));
        assertThat(hundred.ln().getUncertainty()).isCloseTo(0.01, withPercentage(1));
        assertThat(hundred.sin().getUncertainty()).isEqualTo(new DoubleElement(100, 1).sin().getUncertainty());
        assertThat(hundred.toDoubleElement().sqrt()).isEqualTo(sqrt);
    }

    @Test
    void test1() {
        assertThat(new StatisticalDoubleImpl().enter(-10, 20).toString()).isEqualTo("5 ± 15");
    }

    @Test
    void test2() {
        assertThat(new StatisticalDoubleImpl().enter(0, 0).toString()).isEqualTo("0");
    }

    @Test
    void test3() {
        assertThat(new StatisticalDoubleImpl().enter(0, 1).toString()).isEqualTo("0.5 ± 0.5");
    }

    @Test
    void test4() {
        assertThat(new StatisticalDoubleImpl().enter(-0.001, -0.002).toString()).isEqualTo("-0.0015 ± 0.0005");
    }

    @Test
    void test5() {
        assertThat(new StatisticalDoubleImpl().enter(0.5, 1.5).toString()).isEqualTo("1.0 ± 0.5");
    }

    @Test
    void test6() {
        assertThat(new StatisticalDoubleImpl().enter(20000, 20001, 20002, 20003).toString()).isEqualTo("20001.5 ± 1.1");
    }

    @Test
    void test7() {
        assertThat(new StatisticalDoubleImpl().enter(20000, 20010, 20020, 20030).toString()).isEqualTo("20015 ± 11");
    }

    @Test
    void test8() {
        assertThat(new StatisticalDoubleImpl().enter(20000, 20100, 20200, 20300).toString()).isEqualTo("(2.015 ± 0.011)·10⁴");
    }

    @Test
    void test9 () {
        assertThat(new StatisticalDoubleImpl().enter(0.000002, 0.0000021, 0.0000022, 0.0000023).toString()).isEqualTo("(2.15 ± 0.11)·10⁻⁶");
    }

    @Test
    void test10() {
        StatisticalDoubleImpl mes = new StatisticalDoubleImpl().enter(0.0000002, 0.000000201, 0.000000202, 0.000000203);
        assertThat(mes.getUncertainty()).isCloseTo(0.011E-7, withPercentage(2));

        assertThat(mes.toString()).isEqualTo("(2.015 ± 0.011)·10⁻⁷");
        StatisticalDoubleImpl plusone = mes.plus(1d);
        assertThat(plusone.getUncertainty()).isCloseTo(0.0000000011, withPercentage(2));
        assertThat(plusone.toString()).isEqualTo("1.0000002015 ± 0.0000000011");

        StatisticalDoubleImpl quotient = mes.dividedBy(2d);
        assertThat(quotient.toString()).isEqualTo("(1.008 ± 0.006)·10⁻⁷");
    }

    @Test
    void testEqualsWhenNoValues() {
        StatisticalDoubleImpl d1 = new StatisticalDoubleImpl();
        StatisticalDoubleImpl d2 = new StatisticalDoubleImpl();
        assertThat(d1).isEqualTo(d2);

        assertThat(d1.eq(d2)).isTrue();
    }

    @Test
    void testEqualsWhenOnlyOne() {
        StatisticalDoubleImpl d1 = new StatisticalDoubleImpl();
        StatisticalDoubleImpl d2 = new StatisticalDoubleImpl();
        d1.enter(0.5);
        d2.enter(0.5);
        assertThat(d1).isEqualTo(d2);
        assertThat(d1.eq(d2)).isTrue();
    }

    @Test
    void testWhenNoValues() {
        StatisticalDouble<?> d1 = new StatisticalDoubleImpl();
        assertThatThrownBy(d1::getMean).isInstanceOf(DivisionByZeroException.class);
    }

    @Test
    void reset() {
        StatisticalDoubleImpl d = new StatisticalDoubleImpl();
        d.enter(1, 2, 3);
        d.reset();
        d.enter(3, 4, 5);
        assertThat(d.doubleValue()).isEqualTo(4);
        assertThat(d.doubleValue()).isEqualTo(4);
        assertThat(d.getMin()).isEqualTo(3);
        assertThat(d.getMax()).isEqualTo(5);
    }

    @Property
    void testString(@ForAll(ELEMENTS) AlgebraicElement<?> e) {
        StatisticalDoubleImpl casted = (StatisticalDoubleImpl) e;
        log.info(casted.getCount() + " " + e);
    }

    @Test
    void intransitiveEq() {

        log.info("SDS: " + getConfigurationAspect(UncertaintyConfiguration.class).getWidthOfConfidenceInterval());
        StatisticalDoubleImpl d1 = new StatisticalDoubleImpl();
        d1.enter(0, 5, 10);
        StatisticalDoubleImpl d2 = new StatisticalDoubleImpl();
        d2.enter(5, 10, 15);
        StatisticalDoubleImpl d3 = new StatisticalDoubleImpl();
        d3.enter(10, 15, 20);
        assertThat(d1.eq(d2)).isTrue();
        assertThat(d2.eq(d3)).isTrue();
        assertThat(d1.eq(d3)).isFalse();

        withAspect(CompareConfiguration.class, compareConfiguration -> compareConfiguration.withEqualsIsStrict(false), () -> {

            assertThat(d1.equals(d2)).isTrue();
            assertThat(d2.equals(d3)).isTrue();
            assertThat(d1.equals(d3)).isFalse();
        });
        withAspect(CompareConfiguration.class, compareConfiguration -> compareConfiguration.withEqualsIsStrict(true), () -> {

            assertThat(d1.equals(d2)).isFalse();
            assertThat(d2.equals(d3)).isFalse();
            assertThat(d1.equals(d3)).isFalse();
        });
    }

    @Test
    void anotherZero () {
        StatisticalDoubleImpl zero = new StatisticalDoubleImpl();
        zero.enter(0d, 0d, 0d, 0d, 0d, 0d, 0d);
        assertThat(zero.getStructure().zero().eq(zero)).isTrue();
        assertThat(zero.isZero()).isTrue();

        zero.enter(5e-324);

        assertThat(zero.isExactlyZero()).isFalse(); // it _is_ not zero
        assertThat(zero.getStructure().zero().eq(zero)).isTrue();
        assertThat(zero.isZero()).isTrue();
// but it is close enough
    }

    @Test
    void multipleEq() {
        StatisticalDoubleImpl instance = new StatisticalDoubleImpl();
        instance.enter(1d, 2d, 1d, 2d, 1d, 1d, 1d);
        instance.eq(instance);
        RealNumber uncertainDoubleElement = instance.immutableCopy();
        instance.eq(uncertainDoubleElement);
    }

    @Override
    public Arbitrary<RealNumber> elements() {
        Arbitrary<@NonNull Integer> amounts = Arbitraries.integers()
            .between(1, 100)
            .shrinkTowards(2)
            .withDistribution(uniform());
        Arbitrary<@NonNull Double> averages = Arbitraries
            .doubles()
            .between(-1000d, 1000d);
        Arbitrary<@NonNull Random> randoms = Arbitraries.randoms();
        return Combinators.combine(amounts, averages, randoms)
            .flatAs((am, av, r) -> {
                StatisticalDoubleImpl sd = new StatisticalDoubleImpl();
                r.doubles(am).forEach(d ->
                    sd.accept(av + d * av / 3)
                );
                return Arbitraries.of(sd);
            });
    }
}

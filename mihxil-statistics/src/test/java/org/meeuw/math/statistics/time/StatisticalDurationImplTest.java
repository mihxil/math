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
package org.meeuw.math.statistics.time;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

import org.meeuw.math.exceptions.OverflowException;
import org.meeuw.math.statistics.NoValues;
import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.BasicUncertainInstant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticalDurationImplTest {

    static final Instant INSTANT = Instant.parse("2021-08-22T20:00:14Z");

    /** The same as {@code StatisticalLongTest#timesAndPlus}. */
    @Test
    void timesAndPlus() {
        StatisticalDurationImpl mes = new StatisticalDurationImpl();

        assertThat(mes.optionalDurationValue()).isNotPresent();
        assertThat(mes.getStandardDeviation()).isNaN();

        mes.enter(Duration.ofSeconds(100), Duration.ofSeconds(90), Duration.ofSeconds(110));

        StatisticalDurationImpl mesTimes3 = mes.times(3);

        assertThat(mesTimes3.durationValue()).isEqualTo(Duration.ofMinutes(5));
        assertThat(mesTimes3.toString()).isEqualTo("PT5M ± PT24S");

        StatisticalDurationImpl mesPlus1 = mesTimes3.plus(Duration.ofMinutes(1));
        assertThat(mesPlus1.toString()).isEqualTo("PT6M ± PT24S");
    }

    /** The same as {@code StatisticalLongTest#timesAndPlusMs}. */
    @Test
    void timesAndPlusNanos() {
        StatisticalDurationImpl mes = new StatisticalDurationImpl(ChronoUnit.NANOS);

        mes.enter(Duration.ofSeconds(90).plusMillis(1), Duration.ofSeconds(90), Duration.ofSeconds(90).minusMillis(1));

        StatisticalDurationImpl mesTimes3 = mes.times(3);

        assertThat(mesTimes3.durationValue()).isEqualTo(Duration.ofSeconds(90 * 3));
        assertThat(mesTimes3.toString()).isEqualTo("PT4M30S ± PT0.002S");
        assertThat(mesTimes3.plus(Duration.ofSeconds(1)).toString()).isEqualTo("PT4M31S ± PT0.002S");
    }

    /** The same as {@code StatisticalLongTest#nanoDurations}. */
    @Test
    void nanoDurations() {
        // tag::nanoduration[]
        StatisticalDurationImpl mes = new StatisticalDurationImpl(ChronoUnit.NANOS);

        mes.enter(Duration.ofNanos(10), Duration.ofNanos(20));
        assertThat(mes.durationValue()).isEqualTo(Duration.ofNanos(15));
        assertThat(mes.getStandardDeviation()).isEqualTo(5.0d); // 5 ns
        assertThat(mes.durationUncertainty()).isEqualTo(Duration.ofNanos(5));

        mes.enter(Duration.ofMinutes(5));
        assertThat(mes.optionalDurationValue()).contains(Duration.parse("PT1M40.00000001S"));
        // end::nanoduration[]
        assertThatThrownBy(mes::getStandardDeviation).isInstanceOf(OverflowException.class);
    }

    @Test
    void uncertainty() {
        StatisticalDurationImpl mes = new StatisticalDurationImpl().enter(Duration.ofMillis(500), Duration.ofMillis(1500));

        assertThat(mes.durationValue()).isEqualTo(Duration.ofSeconds(1));
        assertThat(mes.durationUncertainty()).isEqualTo(Duration.ofMillis(500));
        assertThat(mes.toUncertainDuration())
            .isEqualTo(new BasicUncertainDuration(Duration.ofSeconds(1), Duration.ofMillis(500)));
    }

    @Test
    void addToAndSubtractFrom() {
        StatisticalDurationImpl minute = new StatisticalDurationImpl().enter(Duration.ofMillis(59_500), Duration.ofMillis(60_500));

        // an exact instant is just shifted
        assertThat(INSTANT.plus(minute)).isEqualTo(INSTANT.plusSeconds(60));
        assertThat(INSTANT.minus(minute)).isEqualTo(INSTANT.minusSeconds(60));

        // an uncertain one gets the combined uncertainty: √(0.5² + 1.2²) = 1.3
        BasicUncertainInstant uncertain = new BasicUncertainInstant(INSTANT, Duration.ofMillis(1200));
        assertThat(minute.addTo(uncertain))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plusSeconds(60), Duration.ofMillis(1300)));
        assertThat(minute.subtractFrom(uncertain))
            .isEqualTo(new BasicUncertainInstant(INSTANT.minusSeconds(60), Duration.ofMillis(1300)));
    }

    @Test
    void precision() {
        assertThat(new StatisticalDurationImpl().getPrecision()).isEqualTo(ChronoUnit.MILLIS);
        assertThat(new StatisticalDurationImpl(ChronoUnit.NANOS).getPrecision()).isEqualTo(ChronoUnit.NANOS);
        assertThatThrownBy(() -> new StatisticalDurationImpl(ChronoUnit.SECONDS))
            .isInstanceOf(IllegalArgumentException.class);

        // sub-millisecond parts are dropped in milliseconds
        assertThat(new StatisticalDurationImpl().enter(Duration.ofNanos(1_500_000)).durationValue())
            .isEqualTo(Duration.ofMillis(1));
        assertThat(new StatisticalDurationImpl().enter(Duration.ofNanos(-1_500_000)).durationValue())
            .isEqualTo(Duration.ofMillis(-2));
    }

    @Test
    void empty() {
        StatisticalDurationImpl empty = new StatisticalDurationImpl();

        assertThat(empty.optionalDurationValue()).isEmpty();
        assertThatThrownBy(empty::durationValue).isInstanceOf(NoValues.class);
        assertThatThrownBy(empty::durationUncertainty).isInstanceOf(NoValues.class);
    }

    @Test
    void copy() {
        StatisticalDurationImpl mes = new StatisticalDurationImpl(ChronoUnit.NANOS).enter(Duration.ofNanos(10));
        StatisticalDurationImpl copy = mes.copy();
        copy.enter(Duration.ofNanos(20));

        assertThat(copy.getPrecision()).isEqualTo(ChronoUnit.NANOS);
        assertThat(copy.durationValue()).isEqualTo(Duration.ofNanos(15));
        assertThat(mes.durationValue()).isEqualTo(Duration.ofNanos(10));
    }
}

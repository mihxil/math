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
package org.meeuw.test.time;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.BasicUncertainInstant;

import static org.assertj.core.api.Assertions.assertThat;

class BasicUncertainDurationTest {

    static final Instant INSTANT = Instant.parse("2021-08-22T20:00:14Z");

    final BasicUncertainDuration minute = new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(1200));

    @Test
    void valueAndUncertainty() {
        assertThat(minute.durationValue()).isEqualTo(Duration.ofMinutes(1));
        assertThat(minute.durationUncertainty()).isEqualTo(Duration.ofMillis(1200));
        assertThat(minute.getValue()).isEqualTo(60_000d);
        assertThat(minute.getUncertainty()).isEqualTo(1200d);
    }

    @Test
    void ofMillis() {
        BasicUncertainDuration ofMillis = BasicUncertainDuration.ofMillis(1500.5, 0.25);

        assertThat(ofMillis.durationValue()).isEqualTo(Duration.ofNanos(1_500_500_000));
        assertThat(ofMillis.durationUncertainty()).isEqualTo(Duration.ofNanos(250_000));
        assertThat(ofMillis.getValue()).isEqualTo(1500.5);
        assertThat(ofMillis.getUncertainty()).isEqualTo(0.25);
    }

    /** Five years in milliseconds: the conversion must not introduce rounding errors in the nanoseconds. */
    @Test
    void largeMillisAreExact() {
        assertThat(BasicUncertainDuration.ofMillis(157_736_812_894d, 0).durationValue())
            .isEqualTo(Duration.ofMillis(157_736_812_894L));
    }

    @Test
    void negativeMillis() {
        assertThat(BasicUncertainDuration.ofMillis(-1500.5, 0).durationValue()).isEqualTo(Duration.ofNanos(-1_500_500_000));
    }

    @Test
    void addToAndSubtractFromExactInstant() {
        // an exact temporal just shifts, the result is not uncertain
        assertThat(INSTANT.plus(minute)).isEqualTo(INSTANT.plusSeconds(60));
        assertThat(INSTANT.minus(minute)).isEqualTo(INSTANT.minusSeconds(60));
    }

    @Test
    void addToAndSubtractFromUncertainInstant() {
        BasicUncertainInstant instant = new BasicUncertainInstant(INSTANT, Duration.ofMillis(500));

        assertThat(minute.addTo(instant))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plusSeconds(60), Duration.ofMillis(1300)));
        assertThat(minute.subtractFrom(instant))
            .isEqualTo(new BasicUncertainInstant(INSTANT.minusSeconds(60), Duration.ofMillis(1300)));
    }

    @Test
    void temporalAmount() {
        assertThat(minute.getUnits()).containsExactly(ChronoUnit.SECONDS, ChronoUnit.NANOS);
        assertThat(minute.get(ChronoUnit.SECONDS)).isEqualTo(60);
    }

    @Test
    void largeUncertaintiesDontOverflow() {
        Duration millennium = ChronoUnit.MILLENNIA.getDuration();
        BasicUncertainDuration uncertain = new BasicUncertainDuration(Duration.ZERO, millennium);

        BasicUncertainInstant instant = (BasicUncertainInstant) uncertain.addTo(new BasicUncertainInstant(INSTANT, millennium));
        assertThat(instant.instantUncertainty().toDays())
            .isEqualTo(Math.round(millennium.toDays() * Math.sqrt(2)));
    }

    @Test
    void equality() {
        BasicUncertainDuration same = new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(1200));

        assertThat(minute).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(minute.strictlyEquals(same)).isTrue();
        assertThat(minute.strictlyEquals(Duration.ofMinutes(1))).isFalse();
    }

    @Test
    void string() {
        assertThat(minute.toString()).isEqualTo("PT1M ± PT1.2S");
    }
}

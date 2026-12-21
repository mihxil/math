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

import java.time.*;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.BasicUncertainInstant;
import org.meeuw.time.text.TimeConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class BasicUncertainInstantTest {

    static final Instant INSTANT = Instant.parse("2021-08-22T20:00:14Z");

    final BasicUncertainInstant instant = new BasicUncertainInstant(INSTANT, Duration.ofMillis(500));

    @Test
    void valueAndUncertainty() {
        assertThat(instant.instantValue()).isEqualTo(INSTANT);
        assertThat(instant.instantUncertainty()).isEqualTo(Duration.ofMillis(500));
        assertThat(instant.getValue()).isEqualTo((double) INSTANT.toEpochMilli());
        assertThat(instant.getUncertainty()).isEqualTo(500d);
    }

    @Test
    void ofEpochMillis() {
        BasicUncertainInstant ofMillis = BasicUncertainInstant.ofEpochMillis(1500.25, 2);

        assertThat(ofMillis.instantValue()).isEqualTo(Instant.EPOCH.plusNanos(1_500_250_000));
        assertThat(ofMillis.instantUncertainty()).isEqualTo(Duration.ofMillis(2));
        assertThat(ofMillis.getValue()).isEqualTo(1500.25);
    }

    @Test
    void exactShiftKeepsUncertainty() {
        assertThat(instant.plus(Duration.ofMinutes(1)))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plusSeconds(60), Duration.ofMillis(500)));
        assertThat(instant.minus(Duration.ofMinutes(1)))
            .isEqualTo(new BasicUncertainInstant(INSTANT.minusSeconds(60), Duration.ofMillis(500)));
        assertThat(instant.plus(2, ChronoUnit.HOURS))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plus(2, ChronoUnit.HOURS), Duration.ofMillis(500)));
    }

    @Test
    void uncertainShiftCombinesUncertainties() {
        BasicUncertainDuration minute = new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(1200));

        // √(0.5² + 1.2²) = 1.3
        assertThat(instant.plus(minute))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plusSeconds(60), Duration.ofMillis(1300)));
        assertThat(instant.minus(minute))
            .isEqualTo(new BasicUncertainInstant(INSTANT.minusSeconds(60), Duration.ofMillis(1300)));
    }

    @Test
    void untilInstant() {
        assertThat(instant.until(INSTANT.plusSeconds(60)))
            .isEqualTo(new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(500)));
        assertThat(instant.until(INSTANT.plusSeconds(60), ChronoUnit.MINUTES)).isEqualTo(1);
    }

    @Test
    void untilUncertainInstantCombinesUncertainties() {
        BasicUncertainInstant later = new BasicUncertainInstant(INSTANT.plusSeconds(60), Duration.ofMillis(1200));

        assertThat(instant.until(later))
            .isEqualTo(new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(1300)));
        assertThat(instant.until(later, ChronoUnit.SECONDS)).isEqualTo(60);
    }

    @Test
    void withKeepsUncertainty() {
        assertThat(instant.with(ChronoField.MILLI_OF_SECOND, 250))
            .isEqualTo(new BasicUncertainInstant(INSTANT.plusMillis(250), Duration.ofMillis(500)));
    }

    @Test
    void temporal() {
        assertThat(instant.isSupported(ChronoUnit.SECONDS)).isTrue();
        assertThat(instant.isSupported(ChronoField.INSTANT_SECONDS)).isTrue();
        assertThat(instant.getLong(ChronoField.INSTANT_SECONDS)).isEqualTo(INSTANT.getEpochSecond());
        assertThat(instant.adjustInto(Instant.EPOCH)).isEqualTo(INSTANT);
        assertThat(Instant.from(instant)).isEqualTo(INSTANT);
    }

    @Test
    void equality() {
        BasicUncertainInstant same = new BasicUncertainInstant(INSTANT, Duration.ofMillis(500));

        assertThat(instant).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(instant.strictlyEquals(same)).isTrue();
        assertThat(instant.strictlyEquals(new BasicUncertainInstant(INSTANT, Duration.ofMillis(400)))).isFalse();
        assertThat(instant.strictlyEquals(INSTANT)).isFalse();
    }

    @Test
    void string() {
        try (var reset = ConfigurationService.withAspect(TimeConfiguration.class, c -> c.withZoneId(ZoneOffset.UTC))) {
            assertThat(instant.toString()).isEqualTo("2021-08-22T20:00:14 ± PT0.5S");
        }
    }
}

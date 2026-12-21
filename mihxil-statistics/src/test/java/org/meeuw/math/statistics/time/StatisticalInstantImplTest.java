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

import java.time.*;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.statistics.NoValues;
import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.BasicUncertainInstant;
import org.meeuw.time.text.TimeConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatisticalInstantImplTest {

    static final Instant NOW = Instant.ofEpochMilli(1593070087406L);

    /** The same values as in {@code StatisticalLongTest#instants}. */
    StatisticalInstantImpl instants() {
        return new StatisticalInstantImpl().enter(NOW, NOW.minusMillis(400), NOW.minusMillis(500));
    }

    @Test
    void meanAndStandardDeviation() {
        StatisticalInstantImpl mes = instants();

        assertThat(mes.getRoundedMean()).isEqualTo(1593070087100L);
        assertThat(mes.instantValue()).isEqualTo(Instant.ofEpochMilli(1593070087106L));
        assertThat(mes.instantUncertainty().toMillis()).isEqualTo(216);
        assertThat(mes.toUncertainInstant())
            .isEqualTo(new BasicUncertainInstant(mes.instantValue(), mes.instantUncertainty()));
    }

    @Test
    void string() {
        try (var reset = ConfigurationService.withAspect(TimeConfiguration.class, c -> c.withZoneId(ZoneId.of("Europe/Amsterdam")))) {
            assertThat(instants().toString()).isEqualTo("2020-06-25T09:28:07.106 ± PT0.216S");
        }
    }

    @Test
    void temporal() {
        StatisticalInstantImpl mes = instants();

        assertThat(mes.with(ChronoField.MILLI_OF_SECOND, 0)).isEqualTo(Instant.parse("2020-06-25T07:28:07Z"));
        assertThat(mes.until(Instant.parse("2025-06-24T23:15:00Z"), ChronoUnit.DAYS)).isEqualTo(1825L);
        assertThat(mes.until(Instant.parse("2025-06-24T23:15:00Z")))
            .isEqualTo(new BasicUncertainDuration(
                Duration.between(mes.instantValue(), Instant.parse("2025-06-24T23:15:00Z")),
                mes.instantUncertainty()));
    }

    @Test
    void plusShiftsAllInstants() {
        StatisticalInstantImpl mes = instants();

        StatisticalInstantImpl later = mes.plus(Duration.ofMinutes(1));
        assertThat(later.instantValue()).isEqualTo(mes.instantValue().plusSeconds(60));
        assertThat(later.instantUncertainty()).isEqualTo(mes.instantUncertainty());
        assertThat(later.getCount()).isEqualTo(3);

        assertThat(mes.plus(2, ChronoUnit.SECONDS).instantValue()).isEqualTo(mes.instantValue().plusSeconds(2));
        // the original is unchanged
        assertThat(mes.instantValue()).isEqualTo(instants().instantValue());
    }

    @Test
    void addUncertainDuration() {
        StatisticalInstantImpl mes = new StatisticalInstantImpl().enter(NOW.minusMillis(500), NOW.plusMillis(500));
        BasicUncertainDuration minute = new BasicUncertainDuration(Duration.ofMinutes(1), Duration.ofMillis(1200));

        // standard deviation 0.5 s, combined with 1.2 s
        assertThat(minute.addTo(mes))
            .isEqualTo(new BasicUncertainInstant(NOW.plusSeconds(60), Duration.ofMillis(1300)));
    }

    @Test
    void empty() {
        StatisticalInstantImpl empty = new StatisticalInstantImpl();

        assertThat(empty.optionalInstantValue()).isEmpty();
        assertThatThrownBy(empty::instantValue).isInstanceOf(NoValues.class);
        assertThatThrownBy(empty::instantUncertainty).isInstanceOf(NoValues.class);
    }

    @Test
    void copy() {
        StatisticalInstantImpl mes = instants();
        StatisticalInstantImpl copy = mes.copy();
        copy.enter(NOW.plusSeconds(10));

        assertThat(copy.getCount()).isEqualTo(4);
        assertThat(mes.getCount()).isEqualTo(3);
    }
}

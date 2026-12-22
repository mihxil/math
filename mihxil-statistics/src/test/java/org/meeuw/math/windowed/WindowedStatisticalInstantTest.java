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
package org.meeuw.math.windowed;

import java.time.*;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.math.statistics.NoValues;
import org.meeuw.time.TestClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.windowed.Windowed.Event.WINDOW_COMPLETED;

class WindowedStatisticalInstantTest {

    final TestClock clock = new TestClock(ZoneId.of("Europe/Amsterdam"), Instant.parse("2022-10-23T09:00:00Z"));

    @Test
    void instants() {
        List<Windowed.Event> events = new ArrayList<>();
        WindowedStatisticalInstant impl = WindowedStatisticalInstant.builder()
            .bucketCount(20)
            .bucketDuration(Duration.ofMillis(10))
            .eventListeners((e, w) -> {
                if (e == WINDOW_COMPLETED) {
                    events.add(e);
                }
            })
            .clock(clock)
            .build();
        assertThat(impl.getTotalDuration()).isEqualTo(Duration.ofMillis(200));

        impl.accept(clock.instant());
        clock.sleep(1);
        impl.accept(clock.instant());
        clock.sleep(1);
        impl.accept(clock.instant(), clock.instant().plus(Duration.ofMillis(1)));
        clock.sleep(1);
        impl.accept(clock.instant());
        clock.sleep(1);
        impl.accept(clock.instant());
        clock.tick(Duration.ofNanos(1_000L));
        impl.accept(clock.instant());

        assertThat(impl.getWindowValue().getCount()).isEqualTo(7);
        assertThat(impl.getWindowValue().instantValue()).isEqualTo("2022-10-23T09:00:00.002428570Z");
        assertThat(impl.getWindowValue().instantUncertainty()).isEqualTo(Duration.parse("PT0.001399708S"));

        clock.sleep(impl.getStart().plus(impl.getTotalDuration()).toEpochMilli() - clock.millis() + 1);
        impl.shiftBuckets();
        assertThat(events).hasSize(1);
    }

    @Test
    void empty() {
        WindowedStatisticalInstant impl = WindowedStatisticalInstant.builder().clock(clock).build();

        assertThat(impl.getWindowValue().getCount()).isZero();
        assertThatThrownBy(() -> impl.getWindowValue().instantValue()).isInstanceOf(NoValues.class);
    }
}

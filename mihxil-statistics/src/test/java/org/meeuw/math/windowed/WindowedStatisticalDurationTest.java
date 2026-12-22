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

import java.time.Duration;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;

import org.meeuw.math.statistics.NoValues;
import org.meeuw.time.TestClock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WindowedStatisticalDurationTest {

    final TestClock clock = new TestClock();

    @Test
    void measure() {
        try (WindowedStatisticalDuration impl = WindowedStatisticalDuration.builder()
            .bucketDuration(Duration.ofMillis(4))
            .bucketCount(30)
            .clock(clock)
            .build()) {

            assertThat(impl.getPrecision()).isEqualTo(ChronoUnit.MILLIS);
            assertThatThrownBy(() -> impl.getWindowValue().durationValue()).isInstanceOf(NoValues.class);

            try (WindowedStatisticalDuration.RunningDuration ignored = impl.measure()) {
                clock.tick(10);
                // the running measurement is included, as far as it got
                assertThat(impl.getWindowValue().durationValue()).isEqualTo(Duration.ofMillis(10));
                assertThat(impl.getRunningDurations()).hasSize(1);
                clock.tick(10);
            }
            assertThat(impl.getWindowValue().durationValue()).isEqualTo(Duration.ofMillis(20));
            assertThat(impl.getRunningDurations()).isEmpty();
        }
    }

    @Test
    void closeForgetsRunningDurations() {
        WindowedStatisticalDuration impl = WindowedStatisticalDuration.builder().clock(clock).build();
        impl.measure();
        clock.tick(10);
        impl.close();

        assertThat(impl.getRunningDurations()).isEmpty();
        assertThat(impl.getWindowValue().getCount()).isZero();
    }

    @Test
    void accept() {
        WindowedStatisticalDuration impl = WindowedStatisticalDuration.builder().clock(clock).build();
        impl.accept(Duration.ofSeconds(1), Duration.ofSeconds(3));

        assertThat(impl.getWindowValue().getCount()).isEqualTo(2);
        assertThat(impl.getWindowValue().durationValue()).isEqualTo(Duration.ofSeconds(2));
        assertThat(impl.getWindowValue().durationUncertainty()).isEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void nanos() {
        WindowedStatisticalDuration impl = WindowedStatisticalDuration.builder()
            .precision(ChronoUnit.NANOS)
            .clock(clock)
            .build();
        impl.accept(Duration.ofNanos(10), Duration.ofNanos(20));

        assertThat(impl.getPrecision()).isEqualTo(ChronoUnit.NANOS);
        assertThat(impl.getWindowValue().durationValue()).isEqualTo(Duration.ofNanos(15));
        assertThat(impl.getWindowValue().getPrecision()).isEqualTo(ChronoUnit.NANOS);
    }

    @Test
    void unsupportedPrecision() {
        assertThatThrownBy(() -> WindowedStatisticalDuration.builder().precision(ChronoUnit.SECONDS).build())
            .isInstanceOf(IllegalArgumentException.class);
    }
}

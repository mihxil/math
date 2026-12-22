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
import java.util.function.BiConsumer;
import java.util.logging.Level;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.statistics.time.StatisticalInstantImpl;

/**
 * {@link StatisticalInstantImpl}s can be aggregated, and therefore {@link Windowed}. This keeps track of the
 * {@link Instant}s that were entered during the window.
 *
 * @see WindowedStatisticalDuration
 * @since 1.1
 */
public class WindowedStatisticalInstant
    extends WindowedStatisticalNumber<Double, StatisticalInstantImpl> {

    @lombok.Builder
    protected WindowedStatisticalInstant(
        @Nullable Duration window,
        @Nullable Duration bucketDuration,
        @Nullable Integer bucketCount,
        @NonNull BiConsumer<Event, Windowed<StatisticalInstantImpl>>@Nullable[] eventListenersArray,
        @Nullable Level eventListenersExceptionLevel,
        @Nullable Clock clock
    ) {
        super(StatisticalInstantImpl.class, window, bucketDuration, bucketCount, eventListenersArray, eventListenersExceptionLevel, clock);
    }

    @Override
    protected StatisticalInstantImpl initialValue() {
        return new StatisticalInstantImpl();
    }

    /**
     * Enters the given instants in the current bucket.
     */
    public void accept(Instant... instants) {
        currentBucket().enter(instants);
    }

    public static class Builder {
        @SafeVarargs
        public final Builder eventListeners(BiConsumer<Event, Windowed<StatisticalInstantImpl>>... eventListeners) {
            return eventListenersArray(eventListeners);
        }
    }
}

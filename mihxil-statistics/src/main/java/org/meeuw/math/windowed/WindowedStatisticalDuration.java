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

import lombok.Getter;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.logging.Level;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.statistics.time.StatisticalDurationImpl;

/**
 * {@link StatisticalDurationImpl}s can be aggregated, and therefore {@link Windowed}. This keeps track of the
 * {@link Duration}s that were entered, or {@link #measure() measured}, during the window.
 *
 * @see WindowedStatisticalInstant
 * @since 1.1
 */
public class WindowedStatisticalDuration
    extends WindowedStatisticalNumber<Double, StatisticalDurationImpl>
    implements AutoCloseable {

    /**
     * The precision of the durations: {@link ChronoUnit#MILLIS} (the default) or {@link ChronoUnit#NANOS}.
     */
    @Getter
    private final ChronoUnit precision;

    private final AtomicInteger runningDurationIdentifier = new AtomicInteger(0);
    private final Map<Integer, RunningDuration> runningDurations = new ConcurrentHashMap<>();

    /**
     * Representation of a duration that is currently being measured.
     */
    public class RunningDuration implements AutoCloseable {
        final Integer id = runningDurationIdentifier.incrementAndGet();
        final Instant started = clock.instant();

        {
            runningDurations.put(id, this);
        }

        /**
         * Completes the measurement of the duration. The {@link #currentValue()} is accepted in the parent
         * {@link WindowedStatisticalDuration}, and this object is removed from its {@link #getRunningDurations() running durations}.
         */
        public void complete() {
            accept(currentValue());
            runningDurations.remove(id);
        }

        /**
         * See {@link #complete}.
         */
        @Override
        public void close() {
            complete();
        }

        protected Duration currentValue() {
            return Duration.between(started, clock.instant());
        }
    }

    @lombok.Builder
    protected WindowedStatisticalDuration(
        @Nullable Duration window,
        @Nullable Duration bucketDuration,
        @Nullable Integer bucketCount,
        @Nullable ChronoUnit precision,
        @NonNull BiConsumer<Event, Windowed<StatisticalDurationImpl>>@Nullable[] eventListenersArray,
        @Nullable Level eventListenersExceptionLevel,
        @Nullable Clock clock
    ) {
        super(StatisticalDurationImpl.class, window, bucketDuration, bucketCount, eventListenersArray, eventListenersExceptionLevel, clock);
        this.precision = precision == null ? ChronoUnit.MILLIS : precision;
        initialValue(); // fails early on an unsupported precision
    }

    @Override
    protected StatisticalDurationImpl initialValue() {
        return new StatisticalDurationImpl(precision);
    }

    /**
     * Enters the given durations in the current bucket.
     */
    public void accept(Duration... durations) {
        currentBucket().enter(durations);
    }

    /**
     * The durations in the window, including the ones that are still being {@link #measure() measured}, as far as they
     * got. That is an underestimate, but leaving them out entirely may be even worse.
     */
    @Override
    public StatisticalDurationImpl getWindowValue() {
        StatisticalDurationImpl result = super.getWindowValue();
        for (RunningDuration runningDuration : runningDurations.values()) {
            result.enter(runningDuration.currentValue());
        }
        return result;
    }

    /**
     * Adds a duration by measuring it. Call this before the interval, and call {@link RunningDuration#complete()} (or
     * {@link RunningDuration#close()}) after it. Meanwhile, the duration so far is included in {@link #getWindowValue()}.
     */
    public RunningDuration measure() {
        return new RunningDuration();
    }

    public Collection<RunningDuration> getRunningDurations() {
        return runningDurations.values();
    }

    /**
     * Forgets the durations that are still being measured.
     */
    @Override
    public void close() {
        runningDurations.clear();
    }

    public static class Builder {
        @SafeVarargs
        public final Builder eventListeners(BiConsumer<Event, Windowed<StatisticalDurationImpl>>... eventListeners) {
            return eventListenersArray(eventListeners);
        }
    }
}

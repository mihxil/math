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
package org.meeuw.math.windowed;

import java.time.*;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.LongConsumer;

import java.util.logging.Level;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.statistics.StatisticalLong;
import org.meeuw.time.UncertainJavaTime;

/**
 * {@link StatisticalLong}s can be aggregated, and therefore {@link Windowed}.
 * <p>
 * The {@code mode} of the builder, and with it the methods for instants and durations, are deprecated. Use
 * {@link WindowedStatisticalInstant} and {@link WindowedStatisticalDuration} instead.
 *
 * @see WindowedLongSummaryStatistics
 * @author Michiel Meeuwissen
 * @since 1.66
 */
public class WindowedStatisticalLong
    extends WindowedStatisticalNumber<Double, StatisticalLong>
    implements LongConsumer, AutoCloseable {

    private final UncertainJavaTime.Mode mode;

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
         * Completes the measurement of the duration. The {@link #currentValue()} is accepted in the parent {@link WindowedStatisticalLong}, and this object is
         * removed from the set of {@link #runningDurations}.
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

        protected Duration currentValue(Instant now) {
            return Duration.between(started, now);
        }
        protected Duration currentValue() {
            return currentValue(clock.instant());
        }
    }

    /**
     * @param mode Deprecated, see {@link WindowedStatisticalInstant} and {@link WindowedStatisticalDuration}
     */
    @lombok.Builder
    @SuppressWarnings("deprecation")
    protected WindowedStatisticalLong(
        @Nullable Duration window,
        @Nullable Duration bucketDuration,
        @Nullable Integer bucketCount,
        UncertainJavaTime.@Nullable Mode mode,
        @NonNull BiConsumer<Event, Windowed<StatisticalLong>>@Nullable[] eventListenersArray,
        @Nullable Level eventListenersExceptionLevel,
        @Nullable Clock clock
    ) {
        super(StatisticalLong.class, window, bucketDuration, bucketCount, eventListenersArray, eventListenersExceptionLevel, clock);
        this.mode = mode == null ? UncertainJavaTime.Mode.LONG : mode;
    }

    @Override
    @SuppressWarnings("deprecation")
    protected StatisticalLong initialValue() {
        return new StatisticalLong(mode);
    }

    @Override
    public void accept(long value) {
        currentBucket().accept(value);
    }

    @Override
    public StatisticalLong getWindowValue() {
        StatisticalLong result = super.getWindowValue();
        for (RunningDuration runningDuration : runningDurations.values()) {
            result.enter(runningDuration.currentValue());
        }
        return result;
    }

    @Override
    public void close()  {
        runningDurations.clear();
    }

    public void accept(long... value) {
        StatisticalLong currentBucket = currentBucket();
        currentBucket.enter(value);
    }

    /**
     * @deprecated Use {@link WindowedStatisticalInstant#accept(Instant...)}
     */
    @Deprecated
    public void accept(Instant... instant) {
        StatisticalLong currentBucket = currentBucket();
        currentBucket.enter(instant);
    }

    /**
     * @deprecated Use {@link WindowedStatisticalDuration#accept(Duration...)}
     */
    @Deprecated
    public void accept(Duration... duration) {
        StatisticalLong currentBucket = currentBucket();
        currentBucket.enter(duration);
    }

    /**
     * Add a duration by measuring it. Call this before the interval, and call {@link RunningDuration#complete()} after it.
     * <p>
     * During this time the current duration is entered in {@link #getWindowValue()}
     * This is certainly an underestimate, but entering nothing at all may be even worse.
     * @deprecated Use {@link WindowedStatisticalDuration#measure()}
     */
    @Deprecated
    public RunningDuration measure() {
        if (mode != UncertainJavaTime.Mode.DURATION) {
            throw new IllegalStateException();
        }
        return new RunningDuration();
    }

    /**
     * @deprecated Use {@link WindowedStatisticalDuration#getRunningDurations()}
     */
    @Deprecated
    public Collection<RunningDuration> getRunningDurations() {
        if (mode != UncertainJavaTime.Mode.DURATION) {
            throw new IllegalStateException();
        }
        return runningDurations.values();
    }

    public static class Builder {

        /**
         * @deprecated Use {@link WindowedStatisticalInstant} or {@link WindowedStatisticalDuration} instead
         */
        @Deprecated
        public Builder mode(UncertainJavaTime.Mode mode) {
            this.mode = mode;
            return this;
        }

        @SafeVarargs
        public final Builder eventListeners(BiConsumer<Event, Windowed<StatisticalLong>>... eventListeners) {
            return eventListenersArray(eventListeners);
        }
    }
}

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

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.temporal.*;
import java.util.Optional;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.statistics.AbstractStatisticalLong;
import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.UncertainInstant;

/**
 * Keeps track of the mean and standard deviation of a number of {@link Duration}s. Internally, they are kept as a
 * number of milliseconds, or of nanoseconds (see {@link #getPrecision()}), so that is also what its
 * {@link #getValue() value} and {@link #getUncertainty() uncertainty} are.
 * <p>
 * Nanoseconds are more precise, but the sum of their squares overflows sooner: already for durations of a few seconds.
 * <p>
 * This replaces {@code new StatisticalLong(Mode.DURATION)} and {@code new StatisticalLong(Mode.DURATION_NS)}.
 *
 * @since 1.1
 */
public class StatisticalDurationImpl extends AbstractStatisticalLong<StatisticalDurationImpl>
    implements StatisticalDuration<StatisticalDurationImpl, Double, RealNumber> {

    /**
     * {@link ChronoUnit#MILLIS} or {@link ChronoUnit#NANOS}: the unit of the long values that are kept.
     */
    @Getter
    private final ChronoUnit precision;

    /**
     * Durations in milliseconds.
     */
    public StatisticalDurationImpl() {
        this(ChronoUnit.MILLIS);
    }

    /**
     * @param precision {@link ChronoUnit#MILLIS} or {@link ChronoUnit#NANOS}
     */
    public StatisticalDurationImpl(ChronoUnit precision) {
        if (precision != ChronoUnit.MILLIS && precision != ChronoUnit.NANOS) {
            throw new IllegalArgumentException("Precision must be MILLIS or NANOS, not " + precision);
        }
        this.precision = precision;
    }

    protected StatisticalDurationImpl(ChronoUnit precision, long sum, long squareSum, int count, long guessedMean) {
        super(sum, squareSum, count, guessedMean);
        this.precision = precision;
    }

    @Override
    protected StatisticalDurationImpl _copy() {
        return new StatisticalDurationImpl(precision, sum, squareSum, count, guessedMean);
    }

    /**
     * Enters new durations.
     * @return this
     */
    public StatisticalDurationImpl enter(Duration... durations) {
        for (Duration duration : durations) {
            enter(amountIn(duration, precision));
        }
        return this;
    }

    @Override
    public Optional<Duration> optionalDurationValue() {
        return getOptionalBigMean().map(this::durationOf);
    }

    /**
     * The standard deviation, as a {@link Duration}
     * @throws org.meeuw.math.statistics.NoValues if no values were entered yet
     */
    @Override
    public Duration durationUncertainty() {
        return durationOf(BigDecimal.valueOf(getUncertainty()));
    }

    /**
     * The current mean and standard deviation, as an immutable {@link BasicUncertainDuration}.
     */
    public BasicUncertainDuration toUncertainDuration() {
        return new BasicUncertainDuration(durationValue(), durationUncertainty());
    }

    /**
     * Adds the mean duration to the given temporal. If that is an {@link UncertainInstant}, the result is uncertain
     * too, and the uncertainties are combined.
     */
    @Override
    public Temporal addTo(Temporal temporal) {
        return toUncertainDuration().addTo(temporal);
    }

    /**
     * Subtracts the mean duration from the given temporal. If that is an {@link UncertainInstant}, the result is
     * uncertain too, and the uncertainties are combined.
     */
    @Override
    public Temporal subtractFrom(Temporal temporal) {
        return toUncertainDuration().subtractFrom(temporal);
    }

    /**
     * Adds the given amount to all entered durations.
     * @return a new {@link StatisticalDurationImpl}
     */
    public StatisticalDurationImpl plus(TemporalAmount amount) {
        return copy()._add(amountIn(amount, precision));
    }

    private Duration durationOf(BigDecimal amount) {
        BigDecimal nanos = precision == ChronoUnit.MILLIS ? amount.movePointRight(6) : amount;
        return Duration.ofNanos(nanos.setScale(0, RoundingMode.HALF_UP).longValueExact());
    }

    /**
     * The given amount, as a number of the given unit
     */
    static long amountIn(TemporalAmount amount, ChronoUnit unit) {
        long result = 0;
        for (TemporalUnit amountUnit : amount.getUnits()) {
            result = Math.addExact(result,
                Math.multiplyExact(amount.get(amountUnit), amountUnit.getDuration().toNanos()) / unit.getDuration().toNanos());
        }
        return result;
    }
}

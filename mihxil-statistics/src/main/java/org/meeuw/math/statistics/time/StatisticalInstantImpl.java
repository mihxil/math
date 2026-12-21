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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.*;
import java.util.Optional;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.statistics.AbstractStatisticalLong;
import org.meeuw.time.BasicUncertainDuration;
import org.meeuw.time.BasicUncertainInstant;

/**
 * Keeps track of the mean and standard deviation of a number of {@link Instant}s. Internally, they are kept as
 * milliseconds since the {@link Instant#EPOCH epoch}, so that is also what its {@link #getValue() value} and
 * {@link #getUncertainty() uncertainty} are.
 * <p>
 * This replaces {@code new StatisticalLong(Mode.INSTANT)}.
 *
 * @since 1.1
 */
public class StatisticalInstantImpl extends AbstractStatisticalLong<StatisticalInstantImpl>
    implements StatisticalInstant<StatisticalInstantImpl, Double, RealNumber> {

    private static final BigDecimal NANOS_PER_MILLI = BigDecimal.valueOf(1_000_000);

    public StatisticalInstantImpl() {
    }

    protected StatisticalInstantImpl(long sum, long squareSum, int count, long guessedMean) {
        super(sum, squareSum, count, guessedMean);
    }

    @Override
    protected StatisticalInstantImpl _copy() {
        return new StatisticalInstantImpl(sum, squareSum, count, guessedMean);
    }

    /**
     * Enters new instants.
     * @return this
     */
    public StatisticalInstantImpl enter(Instant... instants) {
        for (Instant instant : instants) {
            enter(instant.toEpochMilli());
        }
        return this;
    }

    @Override
    public Optional<Instant> optionalInstantValue() {
        return getOptionalBigMean()
            .map(millis -> {
                BigDecimal[] wholeAndFraction = millis.divideAndRemainder(BigDecimal.ONE);
                return Instant.ofEpochMilli(wholeAndFraction[0].longValueExact())
                    .plusNanos(wholeAndFraction[1].multiply(NANOS_PER_MILLI).longValue());
            });
    }

    /**
     * The standard deviation, as a {@link Duration}
     * @throws org.meeuw.math.statistics.NoValues if no values were entered yet
     */
    @Override
    public Duration instantUncertainty() {
        return durationOfMillis(getUncertainty());
    }

    /**
     * The current mean and standard deviation, as an immutable {@link BasicUncertainInstant}.
     */
    public BasicUncertainInstant toUncertainInstant() {
        return new BasicUncertainInstant(instantValue(), instantUncertainty());
    }

    /**
     * The duration until the given temporal, with the standard deviation of this as uncertainty. If the given temporal
     * is uncertain too, the uncertainties are combined.
     */
    @Override
    public BasicUncertainDuration until(Temporal endExclusive) {
        return toUncertainInstant().until(endExclusive);
    }

    /**
     * Shifts all entered instants by the given amount.
     * @return a new {@link StatisticalInstantImpl}
     */
    @Override
    public StatisticalInstantImpl plus(long amountToAdd, TemporalUnit unit) {
        return plus(Duration.of(amountToAdd, unit));
    }

    /**
     * Shifts all entered instants by the given amount.
     * @return a new {@link StatisticalInstantImpl}
     */
    @Override
    public StatisticalInstantImpl plus(TemporalAmount amount) {
        return copy()._add(StatisticalDurationImpl.amountIn(amount, ChronoUnit.MILLIS));
    }

    static Duration durationOfMillis(double millis) {
        return Duration.ofNanos(Math.round(millis * 1_000_000d));
    }
}

package org.meeuw.time;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.*;

import org.meeuw.math.text.FormatService;
import org.meeuw.time.text.spi.UncertainTemporalFormatProvider;

/**
 * An {@link Instant} with an uncertainty, which is a {@link Duration}. As an {@link UncertainInstant} its
 * {@link #getValue() value} is the number of milliseconds since the {@link Instant#EPOCH epoch}, and its
 * {@link #getUncertainty() uncertainty} a number of milliseconds.
 * <p>
 * Shifting it by an exact amount (like a {@link Duration}) keeps the uncertainty. Shifting it by an
 * {@link UncertainDuration}, or taking the duration {@link #until(Temporal) until} another {@link UncertainInstant},
 * combines the uncertainties.
 *
 * @param instantValue The instant itself
 * @param instantUncertainty The uncertainty of the instant (a standard deviation)
 * @since 0.18
 */
public record BasicUncertainInstant(Instant instantValue, Duration instantUncertainty) implements UncertainInstant<Double> {

    /**
     * @param value A number of milliseconds since the epoch
     * @param uncertainty A number of milliseconds
     * @since 1.1
     */
    public static BasicUncertainInstant ofEpochMillis(double value, double uncertainty) {
        return new BasicUncertainInstant(
            Instant.EPOCH.plus(BasicUncertainDuration.durationOfMillis(value)),
            BasicUncertainDuration.durationOfMillis(uncertainty)
        );
    }

    /**
     * The instant as a number of milliseconds since the epoch.
     */
    @Override
    public Double getValue() {
        return BasicUncertainDuration.millis(Duration.between(Instant.EPOCH, instantValue));
    }

    /**
     * The uncertainty as a number of milliseconds.
     */
    @Override
    public Double getUncertainty() {
        return BasicUncertainDuration.millis(instantUncertainty);
    }

    /**
     * The duration until the given temporal. If that is an {@link UncertainInstant} too, the uncertainties of both are
     * combined.
     */
    @Override
    public BasicUncertainDuration until(Temporal endExclusive) {
        Duration uncertainty = endExclusive instanceof UncertainInstant<?> end
            ? BasicUncertainDuration.combine(instantUncertainty, end.instantUncertainty())
            : instantUncertainty;
        return new BasicUncertainDuration(Duration.between(instantValue, Instant.from(endExclusive)), uncertainty);
    }

    /**
     * Shifts the instant by an exact amount, so the uncertainty is kept.
     */
    @Override
    public BasicUncertainInstant plus(long amountToAdd, TemporalUnit unit) {
        return new BasicUncertainInstant(instantValue.plus(amountToAdd, unit), instantUncertainty);
    }

    /**
     * Shifts the instant by an uncertain duration, combining the uncertainties.
     * <p>
     * This also makes {@code instant.plus(duration)} unambiguous: an {@link UncertainDuration} is both a
     * {@link TemporalAmount} and an {@link org.meeuw.math.uncertainnumbers.UncertainNumber}.
     * @since 1.1
     */
    public BasicUncertainInstant plus(UncertainDuration<Double> duration) {
        return new BasicUncertainInstant(
            instantValue.plus(duration.durationValue()),
            BasicUncertainDuration.combine(instantUncertainty, duration.durationUncertainty())
        );
    }

    /**
     * Shifts the instant back by an uncertain duration, combining the uncertainties.
     * @see #plus(UncertainDuration)
     * @since 1.1
     */
    public BasicUncertainInstant minus(UncertainDuration<Double> duration) {
        return new BasicUncertainInstant(
            instantValue.minus(duration.durationValue()),
            BasicUncertainDuration.combine(instantUncertainty, duration.durationUncertainty())
        );
    }

    /**
     * Like {@link Instant#with(TemporalField, long)}, keeping the uncertainty.
     */
    @Override
    public BasicUncertainInstant with(TemporalField field, long newValue) {
        return new BasicUncertainInstant(instantValue.with(field, newValue), instantUncertainty);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return equals(o);
    }

    @Override
    public String toString() {
        return FormatService.getFormat(UncertainTemporalFormatProvider.class).format(this);
    }
}

package org.meeuw.time;

import java.time.Duration;
import java.time.temporal.Temporal;

import org.meeuw.math.text.FormatService;
import org.meeuw.time.text.spi.UncertainTemporalFormatProvider;

/**
 * A {@link Duration} with an uncertainty, which is a {@link Duration} too. As an {@link UncertainDuration} its
 * {@link #getValue() value} and {@link #getUncertainty() uncertainty} are numbers of milliseconds.
 * <p>
 * When it is added to (or subtracted from) an {@link UncertainInstant}, the uncertainties of both are combined: as
 * independent uncertainties, the result is the square root of the sum of their squares.
 *
 * @param durationValue The duration itself
 * @param durationUncertainty The uncertainty of the duration (a standard deviation)
 * @since 0.18
 */
public record BasicUncertainDuration(Duration durationValue, Duration durationUncertainty) implements UncertainDuration<Double> {

    /**
     * @param value A number of milliseconds
     * @param uncertainty A number of milliseconds
     * @since 1.1
     */
    public static BasicUncertainDuration ofMillis(double value, double uncertainty) {
        return new BasicUncertainDuration(durationOfMillis(value), durationOfMillis(uncertainty));
    }

    /**
     * The duration as a number of milliseconds
     */
    @Override
    public Double getValue() {
        return millis(durationValue);
    }

    /**
     * The uncertainty as a number of milliseconds
     */
    @Override
    public Double getUncertainty() {
        return millis(durationUncertainty);
    }

    /**
     * Adds this duration to the given temporal. If that is an {@link UncertainInstant} too, the result is a
     * {@link BasicUncertainInstant}, with the uncertainties of both combined.
     */
    @Override
    public Temporal addTo(Temporal temporal) {
        if (temporal instanceof UncertainInstant<?> instant) {
            return new BasicUncertainInstant(
                instant.instantValue().plus(durationValue),
                combine(instant.instantUncertainty(), durationUncertainty)
            );
        }
        return temporal.plus(durationValue);
    }

    /**
     * Subtracts this duration from the given temporal. If that is an {@link UncertainInstant} too, the result is a
     * {@link BasicUncertainInstant}, with the uncertainties of both combined.
     */
    @Override
    public Temporal subtractFrom(Temporal temporal) {
        if (temporal instanceof UncertainInstant<?> instant) {
            return new BasicUncertainInstant(
                instant.instantValue().minus(durationValue),
                combine(instant.instantUncertainty(), durationUncertainty)
            );
        }
        return temporal.minus(durationValue);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return equals(o);
    }

    @Override
    public String toString() {
        return FormatService.getFormat(UncertainTemporalFormatProvider.class).format(this);
    }

    /**
     * Combines two independent uncertainties: the square root of the sum of their squares.
     */
    static Duration combine(Duration uncertainty1, Duration uncertainty2) {
        return durationOfSeconds(Math.hypot(seconds(uncertainty1), seconds(uncertainty2)));
    }

    static double millis(Duration duration) {
        return duration.getSeconds() * 1000d + duration.getNano() / 1_000_000d;
    }

    private static double seconds(Duration duration) {
        return duration.getSeconds() + duration.getNano() / 1_000_000_000d;
    }

    static Duration durationOfMillis(double millis) {
        // whole milliseconds are exact in a double, so only the fraction can introduce rounding errors
        long wholeMillis = (long) Math.floor(millis);
        return Duration.ofMillis(wholeMillis).plusNanos(Math.round((millis - wholeMillis) * 1_000_000d));
    }

    private static Duration durationOfSeconds(double seconds) {
        long wholeSeconds = (long) Math.floor(seconds);
        return Duration.ofSeconds(wholeSeconds, Math.round((seconds - wholeSeconds) * 1_000_000_000d));
    }
}

package org.meeuw.time.parser;

import lombok.Getter;
import lombok.With;

import java.time.*;
import java.time.chrono.Chronology;
import java.time.temporal.WeekFields;
import java.util.Locale;
import java.util.Random;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.functional.ThrowingFunction;
import org.meeuw.functional.ThrowingSupplier;
import org.meeuw.time.Range;
import org.meeuw.time.eventsearchers.EventSearcherService;

import static java.lang.System.Logger.Level.DEBUG;


/**
 * A parser for dynamic date and time strings, which can be used to parse various date-time formats.
 * It uses a {@link DateParser} internally to handle the parsing logic.
 * <p>
 * This class is designed to be flexible and can be configured with different locales and time zones.
 * It also provides methods to get the current date-time, reset to the epoch, and set the time zone.
 * <p>
 * It is implemented as a {@link java.util.function.Function} (actually a {@link ThrowingFunction}) that takes a string as input and returns a {@link ZonedDateTime} object.
 * @see DateParser
 * @see <a href="https://mihxil.github.io/math/DEMO.html#demo_dynamicdate">Live demo</a>
 * @since 0.19
 */
public class DynamicDateTime implements ThrowingFunction<String, ZonedDateTime, ParseException> {

    private static final System.Logger log = System.getLogger(DynamicDateTime.class.getName());

    public static final DynamicDateTime DEFAULT = new DynamicDateTime();;

    @With
    @NonNull
    final Random random;

    @Getter
    @With
    @NonNull
    Clock clock;

    @With
    @NonNull
    final Locale locale;

    public DynamicDateTime() {
        this(null, null, null);
    }
    @lombok.Builder
    private DynamicDateTime(@Nullable Random random, @Nullable Clock clock, @Nullable Locale locale) {
        this.random = random == null ? new Random() : random;
        this.clock = clock == null ? Clock.systemDefaultZone() : clock;
        this.locale = locale == null ? Locale.getDefault() : locale;
    }


    /**
     * Parses the given string into a {@link ZonedDateTime}.
     * @param string The string to be parsed.
     * @return A ZonedDateTime object representing the parsed date and time
     * @throws DateTimeNotParsable If the string could not be parsed
     */
    @Override
    public ZonedDateTime applyWithException(String string) throws DateTimeNotParsable {
        try {
            DateParser parser = new DateParser(string);
            parser.setDynamicDateTime(this);
            parser.start();
            return parser.get();
        } catch (ParseException e) {
            log.log(DEBUG, e.getMessage());
            String [] lines = string.split("\n");
            String value = lines[e.currentToken.beginLine -1] + "\n" + (" ".repeat(e.currentToken.beginColumn - 1)) + "^" + e.currentToken.image;
            throw new DateTimeNotParsable(e.getMessage() + "\n" + value, e, string);
        } catch (TokenMgrException e) {
            // like a character it knows no word with
            log.log(DEBUG, e.getMessage());
            throw new DateTimeNotParsable(e.getMessage(), e, string);
        }
    }

    /**
     * Return a supplier that can be used to parse a string into a {@link ZonedDateTime}.
     * This is useful for lazy evaluation or when you want to delay the parsing and evaluation of the string until it is actually needed. E.g. the every time the Supplier is called with for `now` a different ZonedDateTime is returned.
     * @param string The string to be parsed into a ZonedDateTime.
     * @return A Supplier that can be used to parse the string into a ZonedDateTime.
     */
    public ThrowingSupplier<ZonedDateTime, ParseException> supplier(String string)  {
        return () -> {
            DateParser parser = new DateParser(string);
            parser.setDynamicDateTime(this);
            parser.start();
            return parser.get();
        };
    }

    public static ZonedDateTime parse(String string, ZoneId zoneId) {
        return new DynamicDateTime().setZoneId(zoneId).applyWithException(string);
    }


    public static void main(String[] argv) throws DateTimeNotParsable {
        DynamicDateTime parser = new DynamicDateTime();
        System.out.println("" + parser.applyWithException(argv[1]));
    }



    protected DayOfWeek getFirstDayOfWeek() {
        return WeekFields.of(locale).getFirstDayOfWeek();
    }
    protected Chronology getChronology() {
        return Chronology.ofLocale(locale);
    }
    protected ZonedDateTime getInstance() {
        return ZonedDateTime.now(clock);
    }
    protected DynamicDateTime setZoneId(@NonNull ZoneId timeZone) {
        clock = clock.withZone(timeZone);
        return this;
    }

    /**
     * Shortcut for calling the EventSearcherService. Used in the javacc-file.
     */
    protected ZonedDateTime getForEvent(ZonedDateTime cal, String eventName, Boolean searchDown) {
        if (searchDown == null) { // 'this'
            return EventSearcherService.INSTANCE.findEvents(
                    Range.fromYear(cal.getYear()), cal.getZone(), eventName)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("No such event " + eventName))
                .atZone(cal.getZone());
        } else if (!searchDown) {
            return EventSearcherService.INSTANCE.findNextEvents(
                    cal,
                    eventName)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("No such event " + eventName + " after " + cal));
        } else {
            return EventSearcherService.INSTANCE.findPreviousEvents(
                    cal,
                    eventName)
                .findFirst().orElseThrow(() -> new IllegalArgumentException("No such event " + eventName + " before " + cal));
        }
    }

    protected ZonedDateTime resetToEra() {
        clock = clock.withZone(ZoneId.of("UTC"));
        return Instant.ofEpochMilli(0).atZone(clock.getZone());
    }

}

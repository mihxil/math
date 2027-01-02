package org.meeuw.time.eventsearchers.impl;

import java.util.*;

/**
 * @since 0.19
 */
public interface Event {

    String getDescription();

    /**
     * For {@code fromDescription} of an enum of events: a map of their descriptions and their names, in lower case, to
     * them.
     *
     * @param values the events, like {@code values()} of the enum
     * @since 1.1
     */
    static <E extends Enum<E> & Event> Map<String, E> lookup(E[] values) {
        Map<String, E> result = new HashMap<>();
        for (E event : values) {
            result.put(event.getDescription().toLowerCase(Locale.ROOT), event);
            result.put(event.name().toLowerCase(Locale.ROOT), event);
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * The event with the given description or name, case-insensitively, in a map made by {@link #lookup(Enum[])}.
     *
     * @param lookup the map
     * @param description the description or name, may be {@code null}
     * @since 1.1
     */
    static <E> Optional<E> fromDescription(Map<String, E> lookup, String description) {
        if (description == null || description.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(lookup.get(description.strip().toLowerCase(Locale.ROOT)));
    }
}

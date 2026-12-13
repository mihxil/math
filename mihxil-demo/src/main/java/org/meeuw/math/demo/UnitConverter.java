package org.meeuw.math.demo;

import java.util.*;
import java.util.stream.Collectors;

import org.meeuw.physics.*;

/**
 * Backend of the 'physical value converter' demo: shows a {@link PhysicalNumber} in the units of any
 * {@link SystemOfMeasurements}.
 * <p>
 * Everything is exchanged as plain strings (one entry per line), which is easy to use from javascript.
 */
public class UnitConverter {

    public static final String ALL = "all";

    private UnitConverter() {
    }

    /**
     * Example input, one per line, as {@code value<TAB>description}: the known physical constants.
     */
    public static String examples() {
        return PhysicalConstant.all().stream()
            .map(c -> c.toString() + "\t" + c.getSymbol() + ": " + c.getName())
            .collect(Collectors.joining("\n"));
    }

    /**
     * The known systems of measurements, one per line, as {@code name<TAB>description}.
     */
    public static String systems() {
        return systemsByName().entrySet().stream()
            .map(e -> e.getKey() + "\t" + Objects.toString(e.getValue().getDescription(), ""))
            .collect(Collectors.joining("\n"));
    }

    /**
     * Converts the given physical value (e.g. {@code 3 ± 0.1 km/h}) to the given system (or to {@link #ALL}), one
     * line per system. Systems that cannot express the value are reported with the reason.
     */
    public static String convert(String input, String system) {
        PhysicalNumber number = PhysicalNumbers.INSTANCE.fromString(input);
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        if (ALL.equals(system)) {
            return systems.keySet().stream()
                .map(name -> name + ": " + convert(number, systems.get(name)))
                .collect(Collectors.joining("\n"));
        }
        SystemOfMeasurements<?> target = systems.get(system);
        if (target == null) {
            throw new IllegalArgumentException("Unknown system " + system);
        }
        return convert(number, target);
    }

    private static String convert(PhysicalNumber number, SystemOfMeasurements<?> system) {
        try {
            return number.toUnits(system).toString();
        } catch (RuntimeException e) {
            return "(" + e.getMessage() + ")";
        }
    }

    private static Map<String, SystemOfMeasurements<?>> systemsByName() {
        Map<String, SystemOfMeasurements<?>> result = new LinkedHashMap<>();
        SystemsOfMeasurements.INSTANCE.stream()
            .forEach(s -> result.put(s.getName(), s));
        return result;
    }
}

package org.meeuw.math.demo;

import java.util.*;
import java.util.stream.Collectors;

import org.meeuw.configuration.ConfigurationService;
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
     * The known context tags of all systems that have {@link SystemOfMeasurements#getPreferences() preferences}, one per line.
     */
    public static String contexts() {
        return String.join("\n", systemsByName().values().stream()
            .flatMap(s -> s.getPreferences().stream())
            .flatMap(p -> p.getTags().stream())
            .collect(Collectors.toCollection(TreeSet::new)));
    }

    /**
     * Converts the given physical value to the units preferred in the given context (one of {@link #contexts()}).
     * The preferences of the given system are used, if it knows the context, otherwise those of the first system that does.
     */
    public static String convert(String input, String system, String context) {
        if (context == null || context.isBlank()) {
            return convert(input, system);
        }
        SystemOfMeasurements<?> chosen = systemsByName().get(system);
        SystemOfMeasurements<?> target = chosen != null && knows(chosen, context) ? chosen :
            systemsByName().values().stream().filter(s -> knows(s, context)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown context " + context));
        return inSystem(target, UnitContext.of(context), input);
    }

    private static boolean knows(SystemOfMeasurements<?> system, String context) {
        return system.getPreferences().map(p -> p.getTags().contains(context)).orElse(false);
    }

    /**
     * Parses the input with the symbols of the given system taking precedence, and shows it in the preferred units of that system.
     */
    private static String inSystem(SystemOfMeasurements<?> system, UnitContext context, String input) {
        return ConfigurationService.withAspect(UnitsConfiguration.class,
            c -> c.withPreferredSystem(system).withContext(context),
            () -> {
                try {
                    return PhysicalNumbers.INSTANCE.fromString(input).toPreferredUnits().toString();
                } catch (RuntimeException e) {
                    return "(" + e.getMessage() + ")";
                }
            });
    }

    /**
     * Converts the given physical value (e.g. {@code 3 ± 0.1 km/h}) to the given system (or to {@link #ALL}), one
     * line per system. Systems that cannot express the value are reported with the reason.
     */
    public static String convert(String input, String system) {
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        if (ALL.equals(system)) {
            return systems.keySet().stream()
                .map(name -> name + ": " + inSystem(systems.get(name), UnitContext.NONE, input))
                .collect(Collectors.joining("\n"));
        }
        SystemOfMeasurements<?> target = systems.get(system);
        if (target == null) {
            throw new IllegalArgumentException("Unknown system " + system);
        }
        return inSystem(target, UnitContext.NONE, input);
    }

    private static Map<String, SystemOfMeasurements<?>> systemsByName() {
        Map<String, SystemOfMeasurements<?>> result = new LinkedHashMap<>();
        SystemsOfMeasurements.INSTANCE.stream()
            .forEach(s -> result.put(s.getName(), s));
        return result;
    }
}

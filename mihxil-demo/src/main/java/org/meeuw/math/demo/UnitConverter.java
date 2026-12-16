package org.meeuw.math.demo;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
     * The base units of all {@link #systems()}, one per line, as {@code system<TAB>symbol<TAB>name<TAB>dimension<TAB>kind}.
     * <p>
     * The kind is {@code base}, or {@code filler} if the system has no base unit of its own for the dimension, and just falls
     * back to a unit from elsewhere (e.g. the kelvin in CGS).
     *
     * @since 1.1
     */
    public static String baseUnits() {
        return systemsByName().entrySet().stream()
            .flatMap(e -> baseUnits(e.getKey(), e.getValue()))
            .collect(Collectors.joining("\n"));
    }

    private static <D extends Dimension> Stream<String> baseUnits(String name, SystemOfMeasurements<D> system) {
        Set<D> own = system.getBaseUnits().stream()
            .map(BaseUnit::getDimension)
            .collect(Collectors.toSet());
        return Arrays.stream(system.getDimensionType().getEnumConstants())
            .map(dimension -> {
                Unit<D> unit = system.forDimension(dimension);
                return String.join("\t",
                    name,
                    unit.getSymbol(),
                    Objects.toString(unit.getDescription(), ""),
                    dimension.getName(),
                    own.contains(dimension) ? "base" : "filler");
            });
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
        return convert(input, system, context, "");
    }

    /**
     * Like {@link #convert(String, String, String)}, but the symbols in the input that are ambiguous between systems
     * (like {@code gal}) are read as in the given {@code preferredSystem} (one of {@link #systems()}, empty for none).
     * This is the {@link UnitsConfiguration} setting.
     */
    public static String convert(String input, String system, String context, String preferredSystem) {
        return convert(input, system, context, preferredSystem, "");
    }

    /**
     * Like {@link #convert(String, String, String, String)}, but if {@code numerals} is not empty, the result is also shown in
     * the numerals of the system, if it has its own.
     */
    public static String convert(String input, String system, String context, String preferredSystem, String numerals) {
        boolean inNumerals = numerals != null && !numerals.isBlank();
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        UnitsConfiguration configuration = new UnitsConfiguration().withPreferredSystem(systems.get(preferredSystem));
        return ConfigurationService.withAspect(configuration, () -> {
            PhysicalNumber number = PhysicalNumbers.INSTANCE.fromString(input);
            if (context != null && !context.isBlank()) {
                SystemOfMeasurements<?> chosen = systems.get(system);
                SystemOfMeasurements<?> target = chosen != null && knows(chosen, context) ? chosen :
                    systems.values().stream().filter(s -> knows(s, context)).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown context " + context));
                return show(target, inNumerals, () -> number.toUnits(target, UnitContext.of(context)));
            }
            if (ALL.equals(system)) {
                return systems.keySet().stream()
                    .map(name -> name + ": " + show(systems.get(name), inNumerals, () -> number.toUnits(systems.get(name), UnitContext.NONE)))
                    .collect(Collectors.joining("\n"));
            }
            SystemOfMeasurements<?> target = systems.get(system);
            if (target == null) {
                throw new IllegalArgumentException("Unknown system " + system);
            }
            return show(target, inNumerals, () -> number.toUnits(target, UnitContext.NONE));
        });
    }

    /**
     * Converts the given physical value (e.g. {@code 3 ± 0.1 km/h}) to the given system (or to {@link #ALL}), one
     * line per system. Systems that cannot express the value are reported with the reason.
     */
    public static String convert(String input, String system) {
        return convert(input, system, "", "");
    }

    private static boolean knows(SystemOfMeasurements<?> system, String context) {
        return system.getPreferences().map(p -> p.getTags().contains(context)).orElse(false);
    }

    private static String show(SystemOfMeasurements<?> system, boolean inNumerals, Supplier<PhysicalNumber> number) {
        try {
            PhysicalNumber result = number.get();
            return result + (inNumerals ? system.formatInNumerals(result).map(s -> " ≈ " + s).orElse("") : "");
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

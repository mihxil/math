package org.meeuw.math.demo;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.meeuw.configuration.Configuration;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.text.numerals.NumeralsService;
import org.meeuw.physics.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Backend of the 'physical value converter' demo: shows a {@link PhysicalNumber} in the units of any
 * {@link SystemOfMeasurements}.
 * <p>
 * Everything is exchanged as plain strings (one entry per line), which is easy to use from javascript.
 */
public class UnitConverter {

    public static final String ALL = "all";

    /**
     * @since 1.1
     */
    public static final String OWN_NUMERALS = "own";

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
     * All units that are recognized in the input, one per line, as
     * {@code system<TAB>symbols<TAB>name<TAB>dimensions<TAB>kind}, where the symbols are separated by spaces.
     * <p>
     * The kind is {@code ok}, or {@code ambiguous} if the first symbol means something else with the given {@code preferredSystem}, so it
     * is only read as this unit if its own system is the preferred one. Units that are the same in several systems (like the second) are
     * only listed for the first one.
     *
     * @param preferredSystem one of {@link #systems()}, or empty for none
     * @since 1.1
     */
    public static String units(String preferredSystem) {
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        Map<String, List<Units>> listed = new HashMap<>();
        return ConfigurationService.withAspect(new UnitsConfiguration().withPreferredSystem(systems.get(preferredSystem)), () ->
            systems.entrySet().stream()
                .flatMap(e -> units(e.getKey(), e.getValue(), listed))
                .collect(Collectors.joining("\n")));
    }

    private static Stream<String> units(String name, SystemOfMeasurements<?> system, Map<String, List<Units>> listed) {
        Map<Units, List<String>> symbols = new IdentityHashMap<>();
        List<Units> units = new ArrayList<>();
        UnitsParser.symbolsOf(system).forEach((symbol, u) -> {
            if (!symbol.contains(" ")) { // like 'fl oz', cannot be parsed
                symbols.computeIfAbsent(u, k -> {
                    units.add(k);
                    return new ArrayList<>();
                }).add(symbol);
            }
        });
        return units.stream()
            .filter(u -> {
                List<Units> same = listed.computeIfAbsent(symbols.get(u).get(0), k -> new ArrayList<>());
                return same.stream().noneMatch(s -> Units.equals(s, u)) && same.add(u);
            })
            .map(u -> {
                List<String> unambiguous = symbols.get(u).stream().filter(s -> isReadAs(s, u)).toList();
                return String.join("\t",
                    name,
                    String.join(" ", unambiguous.isEmpty() ? symbols.get(u) : unambiguous),
                    u instanceof Unit<?> unit ? Objects.toString(unit.getDescription(), "") : "",
                    u.getPhysicalDimensions().toString(),
                    unambiguous.isEmpty() ? "ambiguous" : "ok");
            });
    }

    /**
     * The systems for which it makes sense to prefer them, one per line, as {@code name<TAB>symbols}. These are the ones with symbols that
     * mean something else in another system (like {@code gal}). The symbols are separated by spaces.
     *
     * @since 1.1
     */
    public static String preferableSystems() {
        Map<String, List<Units>> meanings = new HashMap<>();
        systemsByName().values().forEach(system -> UnitsParser.symbolsOf(system).forEach((symbol, units) ->
            meanings.computeIfAbsent(symbol, k -> new ArrayList<>()).add(units)));
        return systemsByName().entrySet().stream()
            .map(e -> e.getKey() + "\t" + UnitsParser.symbolsOf(e.getValue()).entrySet().stream()
                .filter(s -> !s.getKey().contains(" ")) // like 'fl oz', cannot be parsed
                .filter(s -> meanings.get(s.getKey()).stream().anyMatch(other -> !Units.equals(other, s.getValue())))
                .map(Map.Entry::getKey)
                .collect(Collectors.joining(" ")))
            .filter(line -> !line.endsWith("\t"))
            .collect(Collectors.joining("\n"));
    }

    /**
     * The preferred system that is needed to read the symbol of one of the {@link #baseUnits()} as that unit.
     *
     * @param system          one of {@link #systems()}
     * @param symbol          the symbol of one of its base units
     * @param preferredSystem the currently preferred system, or empty for none. This is returned if it doesn't need to change
     * @return one of {@link #systems()}, or empty for none
     * @since 1.1
     */
    public static String preferredSystemFor(String system, String symbol, String preferredSystem) {
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        Units unit = baseUnit(systems.get(system), symbol);
        return Stream.of(preferredSystem, "", system)
            .filter(preferred -> ConfigurationService.withAspect(new UnitsConfiguration().withPreferredSystem(systems.get(preferred)),
                () -> isReadAs(symbol, unit)))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Cannot parse " + symbol + " of " + system));
    }

    private static <D extends Dimension> Units baseUnit(SystemOfMeasurements<D> system, String symbol) {
        return Arrays.stream(system.getDimensionType().getEnumConstants())
            .map(system::forDimension)
            .filter(unit -> unit.getSymbol().equals(symbol))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No base unit " + symbol + " in " + system.getName()));
    }

    private static boolean isReadAs(String symbol, Units units) {
        try {
            return Units.equals(UnitsParser.parse(symbol), units);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * The {@link UnitContext contexts}, one per line, as {@code name<TAB>description}.
     */
    public static String contexts() {
        return Arrays.stream(UnitContext.values())
            .filter(c -> c != UnitContext.NONE)
            .map(c -> c.getName() + "\t" + c.getDescription())
            .collect(Collectors.joining("\n"));
    }

    /**
     * The known numerals, one per line, as {@code name<TAB>description<TAB>example}. The example is how ten is written. It is empty if
     * that needs characters which many devices have no font for.
     *
     * @since 1.1
     */
    public static String numerals() {
        return NumeralsService.stream()
            .map(n -> {
                String ten = n.format(exactly(10));
                boolean common = ten.chars().noneMatch(c -> Character.isSurrogate((char) c));
                return String.join("\t", n.getName(), n.getDescription(), common ? ten : "");
            })
            .collect(Collectors.joining("\n"));
    }

    /**
     * Converts the given physical value to the given system (or to {@link #ALL}), in the units preferred in the given context (one of
     * {@link #contexts()}). Systems that have no preferences for that context ignore it.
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
        return convert(input, system, context, preferredSystem, "", "", "");
    }

    /**
     * Like {@link #convert(String, String, String, String)}, but if {@code numerals} is not empty, the result is also shown in
     * other numerals: {@link #OWN_NUMERALS} for those of the system (if it has its own), or the name of one of the {@link #numerals()}, which
     * can be used with any system. The {@code notation} is the name of a {@link UnitsConfiguration.Notation}, and {@code uncertainty} that
     * of a {@link UncertaintyConfiguration.Notation}. Both can be empty for the default one.
     *
     * @since 1.1
     */
    public static String convert(String input, String system, String context, String preferredSystem, String numerals, String notation, String uncertainty) {
        Function<SystemOfMeasurements<?>, Optional<Numerals>> inNumerals = numerals(numerals);
        UnitContext unitContext = context == null || context.isBlank() ? UnitContext.NONE : UnitContext.valueOf(context.toUpperCase(Locale.ROOT));
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        UnitsConfiguration units = new UnitsConfiguration().withPreferredSystem(systems.get(preferredSystem));
        if (notation != null && !notation.isBlank()) {
            units = units.withNotation(UnitsConfiguration.Notation.valueOf(notation));
        }
        Configuration.Builder configuration = ConfigurationService.getConfiguration().toBuilder().aspectValue(units);
        if (uncertainty != null && !uncertainty.isBlank()) {
            configuration.configure(UncertaintyConfiguration.class,
                c -> c.withNotation(UncertaintyConfiguration.Notation.valueOf(uncertainty)));
        }
        return ConfigurationService.withConfiguration(configuration.build(), () -> {
            PhysicalNumber number = PhysicalNumbers.INSTANCE.fromString(input);
            if (ALL.equals(system)) {
                Map<String, String> results = new LinkedHashMap<>();
                systems.forEach((name, s) -> results.put(name, show(s, inNumerals, () -> number.toUnits(s, unitContext))));
                if (new HashSet<>(results.values()).size() == 1) { // just a number, which is the same in every system
                    return results.values().iterator().next();
                }
                return results.entrySet().stream()
                    .map(e -> e.getKey() + ": " + e.getValue())
                    .collect(Collectors.joining("\n"));
            }
            SystemOfMeasurements<?> target = systems.get(system);
            if (target == null) {
                throw new IllegalArgumentException("Unknown system " + system);
            }
            return show(target, inNumerals, () -> number.toUnits(target, unitContext));
        });
    }

    /**
     * Converts the given physical value (e.g. {@code 3 ± 0.1 km/h}) to the given system (or to {@link #ALL}), one
     * line per system. Systems that cannot express the value are reported with the reason. If the result is the same in all
     * systems (because it has no units), it is given only once, without the name of a system.
     */
    public static String convert(String input, String system) {
        return convert(input, system, "", "");
    }

    private static Function<SystemOfMeasurements<?>, Optional<Numerals>> numerals(String numerals) {
        if (numerals == null || numerals.isBlank()) {
            return system -> Optional.empty();
        }
        if (OWN_NUMERALS.equals(numerals)) {
            return SystemOfMeasurements::getNumerals;
        }
        Optional<Numerals> chosen = NumeralsService.get(numerals);
        if (chosen.isEmpty()) {
            throw new IllegalArgumentException("Unknown numerals " + numerals);
        }
        return system -> chosen;
    }

    private static String show(SystemOfMeasurements<?> system, Function<SystemOfMeasurements<?>, Optional<Numerals>> inNumerals, Supplier<PhysicalNumber> number) {
        try {
            PhysicalNumber result = number.get();
            // strip, because without units there may be a space at the end
            return result.toString().strip() + inNumerals.apply(system).map(n -> " ≈ " + result.toString(n).strip()).orElse("");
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

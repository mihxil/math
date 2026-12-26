package org.meeuw.math.demo;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.meeuw.configuration.Configuration;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.Link;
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
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And it is a REST service of a server ({@code mihxil-demo-server}), by its JAX-RS annotations, with the
 * methods the demo uses, and their parameters by name. cheerpj has no JAX-RS, so it ignores the annotations, which are
 * only needed while compiling.
 */
@Path("unitconverter")
public class UnitConverter {

    public static final String ALL = "all";

    /**
     * @since 1.1
     */
    public static final String OWN_NUMERALS = "own";

    /**
     * Only for JAX-RS, which makes an instance to call the methods on, though they are static.
     *
     * @since 1.1
     */
    public UnitConverter() {
    }

    /**
     * A physical constant, as example input.
     *
     * @param value  how it can be entered
     * @param links  where to read more about the constant, e.g. its source
     * @since 1.1
     */
    public record Example(String value, String symbol, String name, List<Link> links) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("value", value, "symbol", symbol, "name", name, "links", links);
        }
    }

    /**
     * @param baseUnits for every dimension of the system, the unit that it uses
     * @param links where to read more about the system
     * @param numerals the name of the {@link SystemOfMeasurements#getNumerals() numerals} of the system, or {@code null} if it has none
     * @since 1.1
     */
    public record SystemInfo(String name, String description, List<BaseUnitInfo> baseUnits, List<Link> links, String numerals) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("name", name, "description", description, "baseUnits", baseUnits, "links", links, "numerals", numerals);
        }
    }

    /**
     * @param own whether it is a base unit of the system itself, and not one from elsewhere that it falls back to (like the kelvin in CGS)
     * @param links where to read more about the unit
     * @since 1.1
     */
    public record BaseUnitInfo(String symbol, String name, String dimension, boolean own, List<Link> links) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("symbol", symbol, "name", name, "dimension", dimension, "own", own, "links", links);
        }
    }

    /**
     * A unit that is recognized in the input.
     *
     * @param ambiguous whether the first symbol means something else with the current preferred system, so that it is only read as this unit
     *                  if its own system is the preferred one
     * @param links     where to read more about the unit
     * @since 1.1
     */
    public record KnownUnit(String system, List<String> symbols, String name, String dimensions, boolean ambiguous, List<Link> links) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("system", system, "symbols", symbols, "name", name, "dimensions", dimensions, "ambiguous", ambiguous, "links", links);
        }
    }

    /**
     * @since 1.1
     */
    public record ContextInfo(String name, String description) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("name", name, "description", description);
        }
    }

    /**
     * @param example how ten is written, or {@code null} if that needs characters which many devices have no font for
     * @param links where to read more about the numerals
     * @since 1.1
     */
    public record NumeralsInfo(String name, String description, String example, List<Link> links) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("name", name, "description", description, "example", example, "links", links);
        }
    }

    /**
     * A system that makes sense to prefer, because it has symbols that mean something else in another system (like {@code gal}).
     *
     * @since 1.1
     */
    public record Preferable(String system, List<String> symbols) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("system", system, "symbols", symbols);
        }
    }

    /**
     * The result of a conversion for one system. Either the error is {@code null}, or the value is.
     *
     * @param system     {@code null} if the result is the same in every system
     * @param units      may be empty
     * @param inNumerals the value with its units in other numerals, if asked for, or {@code null}
     * @since 1.1
     */
    public record Row(String system, String value, String units, String inNumerals, String error) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("system", system, "value", value, "units", units, "inNumerals", inNumerals, "error", error);
        }

        String text() {
            if (error != null) {
                return "(" + error + ")";
            }
            return (value + " " + units).strip() + (inNumerals == null ? "" : " ≈ " + inNumerals);
        }
    }

    /**
     * Example input: the known physical constants.
     *
     * @since 1.1
     */
    public static List<Example> examples() {
        Map<Object, List<Link>> links = linksOfStaticFields(PhysicalConstant.class);
        return PhysicalConstant.all().stream()
            .map(c -> new Example(c.toString(), c.getSymbol(), c.getName(), links.getOrDefault(c, List.of())))
            .toList();
    }

    /**
     * The links of the Javadoc of the public static fields of the given class, by the object they hold. Only the fields that have links are included.
     * The identity of the objects counts, because units that are equal can still be different things.
     */
    private static Map<Object, List<Link>> linksOfStaticFields(Class<?> type) {
        Map<Object, List<Link>> result = new IdentityHashMap<>();
        for (Field field : type.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                List<Link> links = JavadocLinks.of(field);
                if (!links.isEmpty()) {
                    try {
                        result.put(field.get(null), links);
                    } catch (IllegalAccessException e) {
                        // not accessible, so not a constant to show
                    }
                }
            }
        }
        return result;
    }

    /**
     * The links of a unit of the system: those of its {@link Unit#getDescription() description} (the Javadoc of its enum constant, for the base units), and of the public static field of the system itself that holds it.
     *
     * @param fieldLinks see {@link #linksOfStaticFields(Class)}
     */
    private static List<Link> linksOf(Object unit, Map<Object, List<Link>> fieldLinks) {
        Description description = unit instanceof Unit<?> u ? u.getDescription() : null;
        return JavadocLinks.merge(description == null ? List.of() : description.links(), fieldLinks.getOrDefault(unit, List.of()));
    }

    /**
     * {@link #examples()} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("examples")
    @Produces(MediaType.APPLICATION_JSON)
    public static String examplesJson() {
        return Json.of(examples());
    }

    /**
     * The known systems of measurements, with their base units.
     *
     * @since 1.1
     */
    public static List<SystemInfo> systems() {
        return systemsByName().entrySet().stream()
            .map(e -> new SystemInfo(e.getKey(), e.getValue().getDescription().map(Description::text).orElse(""), baseUnits(e.getValue()),
                e.getValue().getDescription().map(Description::links).orElse(List.of()),
                e.getValue().getNumerals().map(Numerals::getName).orElse(null)))
            .toList();
    }

    /**
     * {@link #systems()} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("systems")
    @Produces(MediaType.APPLICATION_JSON)
    public static String systemsJson() {
        return Json.of(systems());
    }

    private static <D extends Dimension> List<BaseUnitInfo> baseUnits(SystemOfMeasurements<D> system) {
        Set<D> own = system.getBaseUnits().stream()
            .map(BaseUnit::getDimension)
            .collect(Collectors.toSet());
        Map<Object, List<Link>> fieldLinks = linksOfStaticFields(system.getClass());
        return Arrays.stream(system.getDimensionType().getEnumConstants())
            .map(dimension -> {
                Unit<D> unit = system.forDimension(dimension);
                return new BaseUnitInfo(unit.getSymbol(), Objects.toString(unit.getDescription(), ""), dimension.getName(), own.contains(dimension), linksOf(unit, fieldLinks));
            })
            .toList();
    }

    /**
     * All units that are recognized in the input. Units that are the same in several systems (like the second) are only listed for the first
     * one.
     *
     * @param preferredSystem the name of one of the {@link #systems()}, or empty for none
     * @since 1.1
     */
    public static List<KnownUnit> units(String preferredSystem) {
        Map<String, SystemOfMeasurements<?>> systems = systemsByName();
        Map<String, List<Units>> listed = new HashMap<>();
        return ConfigurationService.withAspect(new UnitsConfiguration().withPreferredSystem(systems.get(preferredSystem)), () ->
            systems.entrySet().stream()
                .flatMap(e -> units(e.getKey(), e.getValue(), listed))
                .toList());
    }

    /**
     * {@link #units(String)} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("units")
    @Produces(MediaType.APPLICATION_JSON)
    public static String unitsJson(
        @QueryParam("preferredSystem") @DefaultValue("") String preferredSystem) {
        return Json.of(units(preferredSystem));
    }

    private static Stream<KnownUnit> units(String name, SystemOfMeasurements<?> system, Map<String, List<Units>> listed) {
        Map<Units, List<String>> symbols = new IdentityHashMap<>();
        Map<Object, List<Link>> fieldLinks = linksOfStaticFields(system.getClass());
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
                return new KnownUnit(
                    name,
                    unambiguous.isEmpty() ? symbols.get(u) : unambiguous,
                    u instanceof Unit<?> unit ? Objects.toString(unit.getDescription(), "") : "",
                    u.getPhysicalDimensions().toString(),
                    unambiguous.isEmpty(),
                    linksOf(u, fieldLinks));
            });
    }

    /**
     * The systems for which it makes sense to prefer them.
     *
     * @since 1.1
     */
    public static List<Preferable> preferableSystems() {
        Map<String, List<Units>> meanings = new HashMap<>();
        systemsByName().values().forEach(system -> UnitsParser.symbolsOf(system).forEach((symbol, units) ->
            meanings.computeIfAbsent(symbol, k -> new ArrayList<>()).add(units)));
        return systemsByName().entrySet().stream()
            .map(e -> new Preferable(e.getKey(), UnitsParser.symbolsOf(e.getValue()).entrySet().stream()
                .filter(s -> !s.getKey().contains(" ")) // like 'fl oz', cannot be parsed
                .filter(s -> meanings.get(s.getKey()).stream().anyMatch(other -> !Units.equals(other, s.getValue())))
                .map(Map.Entry::getKey)
                .toList()))
            .filter(p -> !p.symbols().isEmpty())
            .toList();
    }

    /**
     * {@link #preferableSystems()} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("preferableSystems")
    @Produces(MediaType.APPLICATION_JSON)
    public static String preferableSystemsJson() {
        return Json.of(preferableSystems());
    }

    /**
     * The preferred system that is needed to read the symbol of one of the {@link SystemInfo#baseUnits() base units} as that unit.
     *
     * @param system          one of {@link #systems()}
     * @param symbol          the symbol of one of its base units
     * @param preferredSystem the currently preferred system, or empty for none. This is returned if it doesn't need to change
     * @return one of {@link #systems()}, or empty for none
     * @since 1.1
     */
    @GET
    @Path("preferredSystemFor")
    @Produces(MediaType.TEXT_PLAIN)
    public static String preferredSystemFor(
        @QueryParam("system") @DefaultValue("") String system,
        @QueryParam("symbol") @DefaultValue("") String symbol,
        @QueryParam("preferredSystem") @DefaultValue("") String preferredSystem) {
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
     * The {@link UnitContext contexts}, except {@link UnitContext#NONE}.
     *
     * @since 1.1
     */
    public static List<ContextInfo> contexts() {
        return Arrays.stream(UnitContext.values())
            .filter(c -> c != UnitContext.NONE)
            .map(c -> new ContextInfo(c.getName(), c.getDescription()))
            .toList();
    }

    /**
     * {@link #contexts()} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("contexts")
    @Produces(MediaType.APPLICATION_JSON)
    public static String contextsJson() {
        return Json.of(contexts());
    }

    /**
     * The known numerals.
     *
     * @since 1.1
     */
    public static List<NumeralsInfo> numerals() {
        return NumeralsService.stream()
            .map(n -> {
                String ten = n.format(exactly(10));
                boolean common = ten.chars().noneMatch(c -> Character.isSurrogate((char) c));
                return new NumeralsInfo(n.getName(), n.getDescription().text(), common ? ten : null, n.getDescription().links());
            })
            .toList();
    }

    /**
     * {@link #numerals()} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("numerals")
    @Produces(MediaType.APPLICATION_JSON)
    public static String numeralsJson() {
        return Json.of(numerals());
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
        List<Row> rows = rows(input, system, context, preferredSystem, numerals, notation, uncertainty, 0);
        if (rows.size() == 1) {
            return rows.get(0).text();
        }
        return rows.stream()
            .map(row -> row.system() + ": " + row.text())
            .collect(Collectors.joining("\n"));
    }

    /**
     * Like {@link #convert(String, String, String, String, String, String, String)}, but one {@link Row} per system, to show as a table. If
     * the result is the same in all systems, there is only one, without a system.
     * <p>
     * The value is rounded to at most {@code digits} significant digits (0 for no limit). Not if the uncertainty already allows fewer
     * digits: then that is used, as usual.
     *
     * @since 1.1
     */
    public static List<Row> table(String input, String system, String context, String preferredSystem, String numerals, String notation, String uncertainty, int digits) {
        return rows(input, system, context, preferredSystem, numerals, notation, uncertainty, digits);
    }

    /**
     * {@link #table(String, String, String, String, String, String, String, int)} as JSON.
     *
     * @since 1.1
     */
    @GET
    @Path("table")
    @Produces(MediaType.APPLICATION_JSON)
    public static String tableJson(
        @QueryParam("input") @DefaultValue("") String input,
        @QueryParam("system") @DefaultValue("") String system,
        @QueryParam("context") @DefaultValue("") String context,
        @QueryParam("preferredSystem") @DefaultValue("") String preferredSystem,
        @QueryParam("numerals") @DefaultValue("") String numerals,
        @QueryParam("notation") @DefaultValue("") String notation,
        @QueryParam("uncertainty") @DefaultValue("") String uncertainty,
        @QueryParam("digits") @DefaultValue("0") int digits) {
        return Json.of(table(input, system, context, preferredSystem, numerals, notation, uncertainty, digits));
    }

    private static List<Row> rows(String input, String system, String context, String preferredSystem, String numerals, String notation, String uncertainty, int digits) {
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
                List<Row> rows = new ArrayList<>();
                systems.forEach((name, s) -> rows.add(row(name, s, inNumerals, digits, () -> number.toUnits(s, unitContext))));
                if (rows.stream().map(r -> r.text()).distinct().count() == 1) { // just a number, which is the same in every system
                    Row row = rows.get(0);
                    return List.of(new Row(null, row.value(), row.units(), row.inNumerals(), row.error()));
                }
                return rows;
            }
            SystemOfMeasurements<?> target = systems.get(system);
            if (target == null) {
                throw new IllegalArgumentException("Unknown system " + system);
            }
            return List.of(row(system, target, inNumerals, digits, () -> number.toUnits(target, unitContext)));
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

    private static Row row(String name, SystemOfMeasurements<?> system, Function<SystemOfMeasurements<?>, Optional<Numerals>> inNumerals, int digits, Supplier<PhysicalNumber> number) {
        try {
            PhysicalNumber result = number.get().round(digits);
            String units = result.getUnitsAsString();
            // strip, because without units there may be a space at the end
            String all = result.toString().strip();
            String value = all.endsWith(units) ? all.substring(0, all.length() - units.length()).strip() : all;
            return new Row(name, value, all.endsWith(units) ? units : "", inNumerals.apply(system).map(n -> result.toString(n).strip()).orElse(null), null);
        } catch (RuntimeException e) {
            return new Row(name, null, null, null, String.valueOf(e.getMessage()));
        }
    }

    private static Map<String, SystemOfMeasurements<?>> systemsByName() {
        Map<String, SystemOfMeasurements<?>> result = new LinkedHashMap<>();
        SystemsOfMeasurements.INSTANCE.stream()
            .forEach(s -> result.put(s.getName(), s));
        return result;
    }
}

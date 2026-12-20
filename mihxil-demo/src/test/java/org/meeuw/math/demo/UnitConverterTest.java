package org.meeuw.math.demo;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.math.demo.UnitConverter.*;
import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class UnitConverterTest {

    @Test
    void lists() {
        assertThat(UnitConverter.examples()).anyMatch(e -> e.symbol().equals("c") && e.name().equals("speed of light"));
        assertThat(UnitConverter.systems()).anyMatch(s -> s.name().equals("SI"));
        assertThat(UnitConverter.systems()).anyMatch(s -> s.name().equals("Natural") && s.description().length() > 10);
        assertThat(UnitConverter.systems()).filteredOn(s -> s.name().equals("Ancient Greek")).singleElement()
            .satisfies(s -> {
                assertThat(s.links()).isNotEmpty();
                assertThat(s.numerals()).isEqualTo("Greek");
            });
        assertThat(UnitConverter.systemsJson()).contains("\"links\":[{\"title\":\"Wikipedia: Ancient Greek units of measurement\",\"url\":\"https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement\"}");
    }

    @Test
    void linksOfConstantsAndUnitsAreNotLinksOfTheSystem() {
        assertThat(UnitConverter.examples()).filteredOn(e -> e.symbol().equals("c")).singleElement()
            .satisfies(e -> assertThat(e.links()).extracting(Link::url).containsExactly("https://physics.nist.gov/cgi-bin/cuu/Value?c"));
        // a base unit (an enum constant)
        assertThat(baseUnits("Ancient Greek")).filteredOn(u -> u.name().startsWith("drachma")).singleElement()
            .satisfies(u -> assertThat(u.links()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Ancient_drachma"));
        assertThat(baseUnits("Technical")).filteredOn(u -> u.symbol().equals("kgf")).singleElement()
            .satisfies(u -> assertThat(u.links()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Kilogram-force"));
        // another unit (a static field)
        assertThat(UnitConverter.units("")).filteredOn(u -> u.system().equals("Ancient Greek") && u.symbols().contains("ΣΤΑΔΙΟΝ")).singleElement()
            .satisfies(u -> assertThat(u.links()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Stadion_(unit)"));
        assertThat(UnitConverter.systems()).filteredOn(s -> s.name().equals("Ancient Greek")).singleElement()
            .satisfies(s -> assertThat(s.links()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement"));
    }

    @Test
    void convertsToOneSystem() {
        assertThat(UnitConverter.convert("299792458 m/s", "SI")).isEqualTo("2.99792458·10⁸ m·s⁻¹");
        assertThat(UnitConverter.convert("299792458 m/s", "7C")).contains("c");
    }

    @Test
    void convertsAnyValue() {
        assertThat(UnitConverter.convert("36 km/h", "SI")).isEqualTo("10 m·s⁻¹");
    }

    @Test
    void convertsInContext() {
        assertThat(UnitConverter.contexts()).hasSize(17)
            .contains(new ContextInfo("nutrition", "energy of food"), new ContextInfo("road", "distances and speeds on the road"));
        assertThat(UnitConverter.convert("100 km/h", "US customary", "road")).endsWith("mph");
        assertThat(UnitConverter.convert("25 m/s", "SI", "road")).isEqualTo("90 km·h⁻¹");
        // has no preferences for it
        assertThat(UnitConverter.convert("100 km/h", "SI", "pub")).isEqualTo(UnitConverter.convert("100 km/h", "SI"));
        assertThat(UnitConverter.convert("100 km/h", UnitConverter.ALL, "road").lines())
            .hasSameSizeAs(UnitConverter.convert("100 km/h", UnitConverter.ALL).lines().toList())
            .contains("SI: 100 km·h⁻¹", "CGS: " + UnitConverter.convert("100 km/h", "CGS"))
            .anyMatch(l -> l.startsWith("US customary: ") && l.endsWith(" mph"));
        assertThat(UnitConverter.convert("36 km/h", "SI", "")).isEqualTo("10 m·s⁻¹");
        assertThat(UnitConverter.convert("70 kg", "British imperial", "person")).endsWith("st");
    }

    @Test
    void preferredSystemDecidesAmbiguousSymbols() {
        assertThat(UnitConverter.convert("1 gal", "SI", "", "British imperial")).startsWith("0.00454609");
        assertThat(UnitConverter.convert("1 gal", "SI", "", "US customary")).startsWith("0.003785");
    }

    @Test
    void listsBaseUnitsOfEverySystem() {
        assertThat(baseUnits("SI")).contains(new BaseUnitInfo("A", "ampere", "electric current", true, List.of()));
        assertThat(baseUnits("7C")).hasSize(7).contains(new BaseUnitInfo("C₄", "middle C", "frequency", true,
            List.of(new Link("Middle C", "https://en.wikipedia.org/wiki/Middle_C"))));
    }

    @Test
    void indicatesUnitsThatAreJustFillers() {
        assertThat(baseUnits("CGS")).containsExactly(
            new BaseUnitInfo("cm", "centimeter", "length", true, List.of()),
            new BaseUnitInfo("g", "gram", "mass", true, List.of()),
            new BaseUnitInfo("s", "second", "time", true, List.of()),
            new BaseUnitInfo("A", "ampere", "electric current", false, List.of()),
            new BaseUnitInfo("K", "kelvin", "thermodynamic temperature", false, List.of()),
            new BaseUnitInfo("mol", "mole", "amount of substance", false, List.of()),
            new BaseUnitInfo("cd", "candela", "luminous intensity", false, List.of())
        );
        // has really no separate dimension for electric current
        assertThat(baseUnits("Gaussian")).hasSize(6).allMatch(BaseUnitInfo::own);
    }

    /** Whatever system is preferred. */
    @Test
    void allBaseUnitsCanBeChosen() {
        assertThat(UnitConverter.systems()).allSatisfy(system -> {
            for (BaseUnitInfo unit : system.baseUnits()) {
                for (String preferred : new String[] {"", "US customary", "Japanese", system.name()}) {
                    String needed = UnitConverter.preferredSystemFor(system.name(), unit.symbol(), preferred);
                    assertThat(UnitConverter.convert("1 " + unit.symbol(), system.name(), "", needed)).doesNotStartWith("(");
                }
            }
        });
    }

    private static List<BaseUnitInfo> baseUnits(String system) {
        return UnitConverter.systems().stream().filter(s -> s.name().equals(system)).findFirst().orElseThrow().baseUnits();
    }

    @Test
    void preferredSystemOnlyChangesIfNeeded() {
        assertThat(UnitConverter.preferredSystemFor("SI", "m", "US customary")).isEqualTo("US customary");
        assertThat(UnitConverter.preferredSystemFor("Ancient Roman", "PES", "")).isEqualTo("");
        assertThat(UnitConverter.preferredSystemFor("Ancient Chinese", "尺", "")).isEqualTo("Ancient Chinese");
    }

    /**
     * The examples about 'someone' in the demo draw random values, see unitconverter.js. Those include extremes.
     */
    @Test
    void someone() {
        for (String value : new String[] {"0.5 m", "1.65 m", "2.3 m"}) {
            assertThat(UnitConverter.convert(value, "Planck", "", "", "own", "", "")).isNotBlank();
        }
        for (String value : new String[] {"3 kg", "62 kg", "180 kg"}) {
            assertThat(UnitConverter.convert(value, "Potrzebie", "", "", "own", "", "")).isNotBlank();
        }
        for (String value : new String[] {"0 a", "32 a", "110 a"}) {
            assertThat(UnitConverter.convert(value, "Maya", "", "", "own", "", "")).isNotBlank();
        }
    }

    @Test
    void convertsToAllSystems() {
        assertThat(UnitConverter.convert("1.05457181764615650·10⁻³⁴ J·s", UnitConverter.ALL).lines())
            .hasSize(UnitConverter.systems().size());
    }

    @Test
    void ownNumerals() {
        assertThat(UnitConverter.convert("3 MILLE PASSVS", "Ancient Roman", "", "", "own", "", "")).isEqualTo("3 MILLE PASSVS ≈ III MILLE PASSVS");
        assertThat(UnitConverter.convert("3 MILLE PASSVS", "Ancient Roman", "", "", "", "", "")).isEqualTo("3 MILLE PASSVS");
        assertThat(UnitConverter.convert("3 m", "SI", "", "", "own", "", "")).isEqualTo("3 m");
    }

    @Test
    void numeralsWithOtherBase() {
        assertThat(UnitConverter.convert("255 m", "SI", "", "", "hexadecimal", "", "")).isEqualTo("255 m ≈ FF₁₆ m");
        assertThat(UnitConverter.convert("5 m", "SI", "", "", "binary", "", "")).isEqualTo("5 m ≈ 101₂ m");
        assertThat(UnitConverter.convert("3 MILLE PASSVS", "Ancient Roman", "", "", "binary", "", "")).isEqualTo("3 MILLE PASSVS ≈ 11₂ MILLE PASSVS");
    }

    @Test
    void otherNumerals() {
        assertThat(UnitConverter.convert("5 m", "SI", "", "", "balanced ternary", "", "")).isEqualTo("5 m ≈ 1TT₍₃₎ m");
        assertThat(UnitConverter.convert("78 m", "SI", "", "", "Kaktovik", "", "")).isEqualTo("78 m ≈ 𝋃𝋒 m");
    }

    @Test
    void historicalNumeralsWithAnySystem() {
        assertThat(UnitConverter.convert("12 km", "SI", "", "", "Roman", "", "")).isEqualTo("12000 m ≈ X̅I̅I̅ m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Greek", "", "")).isEqualTo("12 m ≈ Ι̅Β̅ m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Egyptian", "", "")).isEqualTo("12 m ≈ 𓎆𓏻 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Babylonian", "", "")).isEqualTo("10 m ≈ 𒌋 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Chinese", "", "")).isEqualTo("10 m ≈ 𝍠〇 m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Japanese", "", "")).isEqualTo("12 m ≈ 十二 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Maya", "", "")).isEqualTo("10 m ≈ 𝋪 m");
    }

    @Test
    void table() {
        List<Row> rows = UnitConverter.table("100 km/h", "all", "", "", "", "DIVISION", "", 6);
        assertThat(rows).contains(new Row("SI", "27.7778", "m/s", null, null), new Row("Planck (constants)", "9.26567·10⁻⁸", "c", null, null));
        assertThat(rows).hasSameSizeAs(UnitConverter.convert("100 km/h", UnitConverter.ALL).lines().toList());
        // the same everywhere: only once
        assertThat(UnitConverter.table("2026", "all", "", "", "Roman", "", "", 6)).containsExactly(new Row(null, "2026", "", "MMXXVI", null));
        assertThat(UnitConverter.table("3 l", "Ancient Roman", "", "", "own", "", "", 6).get(0).inNumerals()).isNotBlank();
    }

    @Test
    void tableJson() {
        assertThat(UnitConverter.tableJson("100 km/h", "SI", "", "", "", "", "", 6))
            .isEqualTo("[{\"system\":\"SI\",\"value\":\"27.7778\",\"units\":\"m·s⁻¹\",\"inNumerals\":null,\"error\":null}]");
    }

    @Test
    void digits() {
        assertThat(UnitConverter.table("100 km/h", "SI", "", "", "", "", "", 0).get(0).value()).isEqualTo("27.7777777777778");
        assertThat(UnitConverter.table("100 km/h", "SI", "", "", "", "", "", 3).get(0).value()).isEqualTo("27.8");
        // a real uncertainty that leaves fewer digits is still shown as such
        assertThat(UnitConverter.table("100 ± 1 km/h", "SI", "", "", "", "", "PLUS_MINUS", 6).get(0).value()).isEqualTo("27.8 ± 0.3");
        assertThat(UnitConverter.table("20 °C", "SI", "", "", "", "", "", 6).get(0).value()).isEqualTo("293.15");
    }

    @Test
    void preferableSystems() {
        assertThat(UnitConverter.preferableSystems())
            .contains(new Preferable("US customary", List.of("mi", "gal", "floz")), new Preferable("British imperial", List.of("mi", "gal", "floz")), new Preferable("Potrzebie", List.of("mi")))
            .noneMatch(p -> p.system().equals("SI") || p.system().equals("Maya"));
        // whatever is preferred, every system that is needed for the ambiguous units can be chosen
        List<String> names = UnitConverter.preferableSystems().stream().map(Preferable::system).toList();
        for (String preferred : names) {
            assertThat(UnitConverter.units(preferred).stream()
                .filter(KnownUnit::ambiguous)
                .map(KnownUnit::system)).isSubsetOf(names);
        }
    }

    @Test
    void numerals() {
        assertThat(UnitConverter.numerals()).hasSize(13)
            .extracting(NumeralsInfo::name, NumeralsInfo::description, NumeralsInfo::example)
            .contains(tuple("hexadecimal", "base 16", "A₁₆"), tuple("Roman", "letters", "X"), tuple("Kaktovik", "base 20", null), tuple("Egyptian", "hieroglyphs", null));
        assertThatThrownBy(() -> UnitConverter.convert("3 m", "SI", "", "", "Etruscan", "", ""))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void plainNumbers() {
        assertThat(UnitConverter.convert("2026", "SI", "", "", "Roman", "", "")).isEqualTo("2026 ≈ MMXXVI");
        // the same in every system, so only shown once
        assertThat(UnitConverter.convert("2026", UnitConverter.ALL, "", "", "Roman", "", "")).isEqualTo("2026 ≈ MMXXVI");
        assertThat(UnitConverter.convert("2026", UnitConverter.ALL)).isEqualTo("2026");
        // but the numerals of the systems differ
        assertThat(UnitConverter.convert("2026", UnitConverter.ALL, "", "", UnitConverter.OWN_NUMERALS, "", "").lines())
            .contains("SI: 2026", "Ancient Roman: 2026 ≈ MMXXVI", "Japanese: 2026 ≈ 二千二十六");
    }

    @Test
    void divisionNotation() {
        assertThat(UnitConverter.convert("3 m/s", "SI", "", "", "", "", "")).isEqualTo("3 m·s⁻¹");
        assertThat(UnitConverter.convert("3 m/s", "SI", "", "", "", "DIVISION", "")).isEqualTo("3 m/s");
        assertThat(UnitConverter.convert("1 m/s", "Ancient Roman", "", "", "own", "DIVISION", "")).contains(" PES/DIES ≈ ").endsWith(" PES/DIES");
    }

    @Test
    void uncertaintyNotation() {
        String value = "2.54 ± 0.03 m";
        assertThat(UnitConverter.convert(value, "SI", "", "", "", "", "PLUS_MINUS")).isEqualTo("2.54 ± 0.03 m");
        assertThat(UnitConverter.convert(value, "SI", "", "", "", "", "PARENTHESES")).isEqualTo("2.54(3) m");
        assertThat(UnitConverter.convert(value, "SI", "", "", "", "", "ROUND_VALUE")).isEqualTo("2.54 m");
    }

    @Test
    void exactValuesHaveNoRoundingErrors() {
        assertThat(UnitConverter.convert("440 Hz", "SI")).isEqualTo("440 Hz");
        for (String notation : new String[] {"", "ROUND_VALUE", "PLUS_MINUS", "PARENTHESES"}) {
            assertThat(UnitConverter.convert("6 h", "French Revolutionary", "", "", "", "", notation)).isEqualTo("2.5 heure");
            assertThat(UnitConverter.convert("6 h", "Ancient Roman", "", "", "", "", notation)).isEqualTo("6 HORA");
        }
    }

    @Test
    void units() {
        assertThat(UnitConverter.units(""))
            .contains(new KnownUnit("SI", List.of("m"), "meter", "L", false, List.of()))
            .contains(new KnownUnit("British imperial", List.of("gal"), "imperial gallon", "L³", true, List.of()))
            .filteredOn(u -> u.symbols().contains("mol")).hasSize(1);
        assertThat(UnitConverter.units("British imperial"))
            .contains(new KnownUnit("British imperial", List.of("gal"), "imperial gallon", "L³", false, List.of()));
    }

    @Test
    void allListedUnitsCanBeConverted() {
        assertThat(UnitConverter.units("")).allSatisfy(unit -> {
            String preferredSystem = unit.ambiguous() ? unit.system() : "";
            for (String symbol : unit.symbols()) {
                assertThat(UnitConverter.convert("1 " + symbol, "SI", "", preferredSystem)).doesNotStartWith("(");
            }
            assertThat(unit.name()).isNotEmpty();
        });
    }
}

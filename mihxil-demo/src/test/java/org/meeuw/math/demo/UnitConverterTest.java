package org.meeuw.math.demo;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UnitConverterTest {

    @Test
    void lists() {
        assertThat(UnitConverter.examples().lines()).anyMatch(l -> l.endsWith("c: speed of light"));
        assertThat(UnitConverter.systems().lines()).anyMatch(l -> l.startsWith("SI\t"));
        assertThat(UnitConverter.systems().lines()).anyMatch(l -> l.startsWith("Natural\t") && l.length() > 10);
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
        assertThat(UnitConverter.contexts().lines()).hasSize(17).contains("nutrition\tenergy of food", "road\tdistances and speeds on the road");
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
        assertThat(UnitConverter.baseUnits().lines())
            .contains("SI\tA\tampere\telectric current\tbase", "7C\tC₄\tmiddle C\tfrequency\tbase")
            .allMatch(line -> line.split("\t").length == 5);
        assertThat(UnitConverter.baseUnits().lines().filter(line -> line.startsWith("7C\t"))).hasSize(7);
        assertThat(UnitConverter.baseUnits().lines().map(line -> line.split("\t")[0]).distinct())
            .containsExactlyElementsOf(UnitConverter.systems().lines().map(line -> line.split("\t")[0]).toList());
    }

    @Test
    void indicatesUnitsThatAreJustFillers() {
        assertThat(UnitConverter.baseUnits().lines().filter(line -> line.startsWith("CGS\t"))).containsExactly(
            "CGS\tcm\tcentimeter\tlength\tbase",
            "CGS\tg\tgram\tmass\tbase",
            "CGS\ts\tsecond\ttime\tbase",
            "CGS\tA\tampere\telectric current\tfiller",
            "CGS\tK\tkelvin\tthermodynamic temperature\tfiller",
            "CGS\tmol\tmole\tamount of substance\tfiller",
            "CGS\tcd\tcandela\tluminous intensity\tfiller"
        );
        // has really no separate dimension for electric current
        assertThat(UnitConverter.baseUnits().lines().filter(line -> line.startsWith("Gaussian\t")))
            .hasSize(6)
            .allMatch(line -> line.endsWith("\tbase"));
    }

    /** Whatever system is preferred. */
    @Test
    void allBaseUnitsCanBeChosen() {
        assertThat(UnitConverter.baseUnits().lines()).allSatisfy(line -> {
            String[] unit = line.split("\t");
            for (String preferred : new String[] {"", "US customary", "Japanese", unit[0]}) {
                String needed = UnitConverter.preferredSystemFor(unit[0], unit[1], preferred);
                assertThat(UnitConverter.convert("1 " + unit[1], unit[0], "", needed)).doesNotStartWith("(");
            }
        });
    }

    @Test
    void preferredSystemOnlyChangesIfNeeded() {
        assertThat(UnitConverter.preferredSystemFor("SI", "m", "US customary")).isEqualTo("US customary");
        assertThat(UnitConverter.preferredSystemFor("Ancient Roman", "pes", "")).isEqualTo("");
        assertThat(UnitConverter.preferredSystemFor("Ancient Chinese", "尺", "")).isEqualTo("Ancient Chinese");
    }

    @Test
    void convertsToAllSystems() {
        assertThat(UnitConverter.convert("1.05457181764615650·10⁻³⁴ J·s", UnitConverter.ALL).lines())
            .hasSize((int) UnitConverter.systems().lines().count());
    }

    @Test
    void ownNumerals() {
        assertThat(UnitConverter.convert("3 milliarium", "Ancient Roman", "", "", "own", "", "")).isEqualTo("3 milliarium ≈ III milliarium");
        assertThat(UnitConverter.convert("3 milliarium", "Ancient Roman", "", "", "", "", "")).isEqualTo("3 milliarium");
        assertThat(UnitConverter.convert("3 m", "SI", "", "", "own", "", "")).isEqualTo("3 m");
    }

    @Test
    void numeralsWithOtherBase() {
        assertThat(UnitConverter.convert("255 m", "SI", "", "", "hexadecimal", "", "")).isEqualTo("255 m ≈ FF₁₆ m");
        assertThat(UnitConverter.convert("5 m", "SI", "", "", "binary", "", "")).isEqualTo("5 m ≈ 101₂ m");
        assertThat(UnitConverter.convert("3 milliarium", "Ancient Roman", "", "", "binary", "", "")).isEqualTo("3 milliarium ≈ 11₂ milliarium");
    }

    @Test
    void otherNumerals() {
        assertThat(UnitConverter.convert("5 m", "SI", "", "", "balanced ternary", "", "")).isEqualTo("5 m ≈ 1TT₍₃₎ m");
        assertThat(UnitConverter.convert("78 m", "SI", "", "", "Kaktovik", "", "")).isEqualTo("78 m ≈ 𝋃𝋒 m");
    }

    @Test
    void historicalNumeralsWithAnySystem() {
        assertThat(UnitConverter.convert("12 km", "SI", "", "", "Roman", "", "")).isEqualTo("12000 m ≈ X̅I̅I̅ m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Greek", "", "")).isEqualTo("12 m ≈ ι̅β̅ m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Egyptian", "", "")).isEqualTo("12 m ≈ 𓎆𓏻 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Babylonian", "", "")).isEqualTo("10 m ≈ 𒌋 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Chinese", "", "")).isEqualTo("10 m ≈ 𝍠〇 m");
        assertThat(UnitConverter.convert("12 m", "SI", "", "", "Japanese", "", "")).isEqualTo("12 m ≈ 十二 m");
        assertThat(UnitConverter.convert("10 m", "SI", "", "", "Maya", "", "")).isEqualTo("10 m ≈ 𝋪 m");
    }

    @Test
    void preferableSystems() {
        assertThat(UnitConverter.preferableSystems().lines())
            .contains("US customary\tmi gal floz", "British imperial\tmi gal floz", "Potrzebie\tmi")
            .noneMatch(l -> l.startsWith("SI\t") || l.startsWith("Maya\t"));
        // whatever is preferred, every system that is needed for the ambiguous units can be chosen
        List<String> names = UnitConverter.preferableSystems().lines().map(l -> l.split("\t")[0]).toList();
        for (String preferred : names) {
            assertThat(UnitConverter.units(preferred).lines()
                .filter(l -> l.endsWith("\tambiguous"))
                .map(l -> l.split("\t")[0])).isSubsetOf(names);
        }
    }

    @Test
    void numerals() {
        assertThat(UnitConverter.numerals().lines()).hasSize(13)
            .contains("hexadecimal\tbase 16\tA₁₆", "Roman\tletters\tX", "Kaktovik\tbase 20\t", "Egyptian\thieroglyphs\t");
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
        assertThat(UnitConverter.convert("1 m/s", "Ancient Roman", "", "", "own", "DIVISION", "")).contains(" pes/dies ≈ ").endsWith(" pes/dies");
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
            assertThat(UnitConverter.convert("6 h", "Ancient Roman", "", "", "", "", notation)).isEqualTo("6 hora");
        }
    }

    @Test
    void units() {
        assertThat(UnitConverter.units("").lines())
            .contains("SI\tm\tmeter\tL\tok")
            .contains("British imperial\tgal\timperial gallon\tL³\tambiguous")
            .filteredOn(l -> l.split("\t")[1].equals("mol")).hasSize(1);
        assertThat(UnitConverter.units("British imperial").lines())
            .contains("British imperial\tgal\timperial gallon\tL³\tok");
    }

    @Test
    void allListedUnitsCanBeConverted() {
        assertThat(UnitConverter.units("").lines()).allSatisfy(line -> {
            String[] unit = line.split("\t");
            String preferredSystem = unit[4].equals("ambiguous") ? unit[0] : "";
            for (String symbol : unit[1].split(" ")) {
                assertThat(UnitConverter.convert("1 " + symbol, "SI", "", preferredSystem)).doesNotStartWith("(");
            }
            assertThat(unit[2]).isNotEmpty();
        });
    }
}

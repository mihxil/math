package org.meeuw.math.demo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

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
        assertThat(UnitConverter.contexts().lines()).contains("nutrition", "road", "cooking");
        assertThat(UnitConverter.convert("100 km/h", "SI", "road")).endsWith("mph");
        assertThat(UnitConverter.convert("36 km/h", "SI", "")).isEqualTo("10 m·s⁻¹");
        assertThat(UnitConverter.convert("70 kg", "British imperial", "body")).endsWith("st");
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

    @Test
    void convertsToAllSystems() {
        assertThat(UnitConverter.convert("1.05457181764615650·10⁻³⁴ J·s", UnitConverter.ALL).lines())
            .hasSize((int) UnitConverter.systems().lines().count());
    }

    @Test
    void ownNumerals() {
        assertThat(UnitConverter.convert("3 milliarium", "Ancient Roman", "", "", "own")).isEqualTo("3 milliarium ≈ III milliarium");
        assertThat(UnitConverter.convert("3 milliarium", "Ancient Roman", "", "", "")).isEqualTo("3 milliarium");
        assertThat(UnitConverter.convert("3 m", "SI", "", "", "own")).isEqualTo("3 m");
    }
}

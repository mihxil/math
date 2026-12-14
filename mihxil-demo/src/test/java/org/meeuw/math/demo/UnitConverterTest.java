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
    void convertsToAllSystems() {
        assertThat(UnitConverter.convert("1.05457181764615650·10⁻³⁴ J·s", UnitConverter.ALL).lines())
            .hasSize((int) UnitConverter.systems().lines().count());
    }
}

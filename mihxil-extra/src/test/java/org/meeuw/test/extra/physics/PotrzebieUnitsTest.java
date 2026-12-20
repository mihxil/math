/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.test.extra.physics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.extra.physics.potrzebie.PotrzebiePrefix;
import org.meeuw.extra.physics.potrzebie.PotrzebieUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;

class PotrzebieUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return PotrzebieUnits.INSTANCE;
    }

    /**
     * The conversions that are stated in the table itself.
     */
    @ParameterizedTest
    @CsvSource({
        "1 in,          potrzebie,      11.222",
        "1 cm,          potrzebie,      4.4182",
        "1 wood,        min,            144",
        "1 kovac,       s,              0.864",
        "1 clarke,      wolverton,      1e8",
        "1 a,           cowznofski,     3.6524",
        "1 blintz,      g,              36.42538631",
        "1 kiloblintz,  lb,             80.3048",
        "1 ngogn,       cm^3,           11.59455",
        "1 vreeble,     hah,            574.8",
        "1 vreeble,     cal,            34.330",
        "1 aeolipower,  W,              28931",
        "299792458 m/s, Fp/kovac,       114440",
        "9.80665 m/s^2, potrzebie/kovac^2, 3234.4",
        "300 K,         °S,             100"
    })
    void statedConversions(String value, String units, double expected) {
        assertThat(PhysicalNumbers.INSTANCE.fromString(value).toUnits(UnitsParser.parse(units)).doubleValue())
            .isCloseTo(expected, withPercentage(0.05));
    }

    @ParameterizedTest
    @CsvSource({
        "1 m,      NONE,      p",
        "1.8 m,    PERSON,    p",
        "100 km,   NONE,      Fp",
        "70 kg,    NONE,      Kb",
        "1 l,      NONE,      n",
        "1 s,      NONE,      kv",
        "1 d,      NONE,      cl",
        "1 a,      NONE,      cow",
        "1 N,      NONE,      bal",
        "1 J,      NONE,      hh",
        "2000 kJ,  NUTRITION, Vreeble",
        "60 W,     NONE,      WMW",
        "100 kW,   NONE,      AP",
        "20 °C,    NONE,      °S"
    })
    void unitThatFits(String value, UnitContext context, String expected) {
        assertThat(PhysicalNumbers.INSTANCE.fromString(value).toUnits(PotrzebieUnits.INSTANCE, context).getUnitsAsString()).isEqualTo(expected);
    }

    @Test
    void usualUnitsCanStillBeParsedIfPreferred() {
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(PotrzebieUnits.INSTANCE), () -> {
            assertThat(UnitsParser.parse("km/h").toString()).isEqualTo("km·h⁻¹");
            assertThat(UnitsParser.parse("V")).isEqualTo(SI.V);
            assertThat(UnitsParser.parse("cl")).isEqualTo(PotrzebieUnits.cl);
        });
        assertThat(UnitsParser.parse("cl").toString()).isEqualTo("cl");
        assertThat(UnitsParser.parse("cl")).isNotEqualTo(PotrzebieUnits.cl);
    }

    @Test
    void prefixes() {
        assertThat(PotrzebieUnits.Fp.getDescription()).hasToString("furshlugginer potrzebie");
        assertThat(PotrzebiePrefix.furshlugginer.reciprocal()).contains(PotrzebiePrefix.farshimmelt);
        assertThat(PotrzebiePrefix.kilo.times(PotrzebiePrefix.kilo)).contains(PotrzebiePrefix.furshlugginer);
        assertThat(PotrzebiePrefix.kilo.reciprocal()).isEmpty();
        assertThat(PotrzebiePrefix.furshlugginer.dividedBy(PotrzebiePrefix.farshimmelt)).isEmpty();
        assertThat(PotrzebiePrefix.kilo.inc()).contains(PotrzebiePrefix.furshlugginer);
        assertThat(PotrzebiePrefix.farshimmelt.dec()).isEmpty();
    }
}

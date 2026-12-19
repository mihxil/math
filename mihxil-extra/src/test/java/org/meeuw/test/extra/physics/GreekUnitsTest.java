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

import java.util.Map;

import org.junit.jupiter.api.Test;

import org.meeuw.extra.physics.greek.GreekUnits;
import org.meeuw.extra.physics.greek.GreekUnits.Greek;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class GreekUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return GreekUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(GreekUnits.stadion).toUnits(m).doubleValue()).isCloseTo(184.9, withPercentage(2.1));
        assertThat(one(GreekUnits.metretes).toUnits(SI.litre).doubleValue()).isCloseTo(39.3, withPercentage(0.1));
        assertThat(one(GreekUnits.chous).toUnits(SI.litre).doubleValue()).isCloseTo(3.27, withPercentage(0.2));
        assertThat(one(GreekUnits.medimnos).toUnits(SI.litre).doubleValue()).isCloseTo(52.4, withPercentage(0.1));
        assertThat(one(GreekUnits.obolos).toUnits(SI.g).doubleValue()).isCloseTo(0.72, withPercentage(0.5));
        assertThat(one(GreekUnits.talanton).toUnits(kg).doubleValue()).isCloseTo(25.86, withPercentage(0.1));
        assertThat(one(GreekUnits.men).toUnits(Greek.hemera).doubleValue()).isCloseTo(29.5309, withPercentage(0.001));
    }

    @Test
    void sizesAreUncertain() {
        assertThat(one(Greek.pous).toUnits(SI.INSTANCE).isExact()).isFalse();
        assertThat(one(GreekUnits.kotyle).toUnits(SI.litre).isExact()).isFalse();
    }

    @Test
    void unitThatFits() {
        assertThat(inGreek("2 cm")).isEqualTo("ΔΑΚΤΥΛΟΣ");
        assertThat(inGreek("1 m")).isEqualTo("ΠΟΥΣ");
        assertThat(inGreek("42 km")).isEqualTo("ΣΤΑΔΙΟΝ");
        assertThat(inGreek("0.75 l")).isEqualTo("ΚΟΤΥΛΗ");
        assertThat(inGreek("70 kg")).isEqualTo("ΤΑΛΑΝΤΟΝ");
        assertThat(inGreek("2 h")).isEqualTo("ΩΡΑ");
        assertThat(inGreek("2 a")).isEqualTo("ΕΤΟΣ");
    }

    @Test
    void greekNumerals() {
        assertThat(GreekUnits.INSTANCE.formatInNumerals(PhysicalNumbers.INSTANCE.fromString("24 stadion"))).contains("Κ̅Δ̅ ΣΤΑΔΙΟΝ");
    }

    @Test
    void symbolsAndNamesCanBeParsed() {
        for (Units unit : GreekUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
        for (Map.Entry<String, Units> alias : GreekUnits.INSTANCE.getAliases().entrySet()) {
            assertThat(UnitsParser.parse(alias.getKey())).isEqualTo(alias.getValue());
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String inGreek(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(GreekUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

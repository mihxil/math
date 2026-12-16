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

import org.meeuw.extra.physics.french.FrenchRevolutionaryUnits;
import org.meeuw.extra.physics.french.FrenchRevolutionaryUnits.Revolutionary;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class FrenchRevolutionaryUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return FrenchRevolutionaryUnits.INSTANCE;
    }

    @Test
    void decimalTime() {
        assertThat(one(FrenchRevolutionaryUnits.jour).toUnits(Revolutionary.seconde).doubleValue()).isCloseTo(100_000, withPercentage(1e-9));
        assertThat(one(FrenchRevolutionaryUnits.minute).toUnits(s).doubleValue()).isCloseTo(86.4, withPercentage(1e-9));
        assertThat(one(FrenchRevolutionaryUnits.heure).toUnits(s).doubleValue()).isCloseTo(144 * 60, withPercentage(1e-9));
    }

    /** The definitive metre was 0.03% smaller, the kilogram is a bit lighter too. */
    @Test
    void provisionalSizes() {
        assertThat(one(Revolutionary.mètre).toUnits(m).doubleValue()).isCloseTo(1.000325, withPercentage(1e-4));
        assertThat(one(Revolutionary.grave).toUnits(kg).doubleValue()).isCloseTo(1 / 0.999265, withPercentage(1e-4));
        assertThat(one(FrenchRevolutionaryUnits.cadil).toUnits(SI.litre).doubleValue()).isCloseTo(1, withPercentage(0.1));
    }

    /** It was not yet the are of 1795 */
    @Test
    void areWasAHectare() {
        assertThat(one(FrenchRevolutionaryUnits.are).toUnits(SI.ha).doubleValue()).isCloseTo(1, withPercentage(0.1));
    }

    @Test
    void unitThatFits() {
        assertThat(inRevolutionary("2 cm")).isEqualTo("centimètre");
        assertThat(inRevolutionary("42 km")).isEqualTo("millaire");
        assertThat(inRevolutionary("3 ha")).isEqualTo("are");
        assertThat(inRevolutionary("2 l")).isEqualTo("cadil");
        assertThat(inRevolutionary("70 kg")).isEqualTo("grave");
        assertThat(inRevolutionary("5 g")).isEqualTo("gravet");
        assertThat(inRevolutionary("5 s")).isEqualTo("seconde");
        assertThat(inRevolutionary("6 h")).isEqualTo("heure");
        assertThat(inRevolutionary("14 d")).isEqualTo("décade");
    }

    @Test
    void symbolsCanBeParsed() {
        for (Units unit : FrenchRevolutionaryUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String inRevolutionary(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(FrenchRevolutionaryUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

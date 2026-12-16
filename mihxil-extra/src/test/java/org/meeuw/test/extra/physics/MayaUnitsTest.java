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

import org.meeuw.extra.physics.maya.MayaUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

class MayaUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return MayaUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(MayaUnits.baktun).toUnits(SI.day).doubleValue()).isCloseTo(144_000, withPercentage(1e-9));
        assertThat(one(MayaUnits.katun).toUnits(SI.day).doubleValue()).isCloseTo(7_200, withPercentage(1e-9));
        assertThat(one(MayaUnits.Maya.zapal).toUnits(MayaUnits.xoot).doubleValue()).isCloseTo(144, withPercentage(1e-9));
        assertThat(one(MayaUnits.kab).toUnits(MayaUnits.xoot).doubleValue()).isCloseTo(9, withPercentage(1e-9));
        assertThat(one(MayaUnits.oc).toUnits(MayaUnits.xoot).doubleValue()).isCloseTo(16, withPercentage(1e-9));
    }

    @Test
    void unitThatFits() {
        assertThat(symbolFor("1.8 m")).isEqualTo("zapal");
        assertThat(symbolFor("10 cm")).isEqualTo("kab");
        assertThat(symbolFor("3 d")).isEqualTo("kʼin");
        assertThat(symbolFor("2 a")).isEqualTo("tun");
        assertThat(symbolFor("2000 a")).isEqualTo("bʼakʼtun");
    }

    @Test
    void symbolsCanBeParsed() {
        for (Units unit : MayaUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String symbolFor(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(MayaUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

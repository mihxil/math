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

import org.meeuw.extra.physics.fff.FFFUnits;
import org.meeuw.extra.physics.fff.FFFUnits.FFF;
import org.meeuw.physics.*;
import org.meeuw.physics.british.BritishImperialUnits;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.s;

class FFFUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return FFFUnits.INSTANCE;
    }

    @Test
    void sizes() {
        assertThat(one(FFF.fur).toUnits(BritishImperialUnits.Imperial.yd).doubleValue()).isCloseTo(220, withPercentage(1e-9));
        assertThat(one(FFF.fir).toUnits(BritishImperialUnits.Imperial.lb).doubleValue()).isCloseTo(90, withPercentage(1e-9));
        assertThat(one(FFF.ftn).toUnits(SI.day).doubleValue()).isCloseTo(14, withPercentage(1e-9));
        assertThat(one(FFFUnits.microfortnight).toUnits(s).doubleValue()).isCloseTo(1.2096, withPercentage(1e-9));
    }

    @Test
    void speedOfLight() {
        PhysicalNumber c = PhysicalConstant.c.toUnits(FFFUnits.INSTANCE);
        assertThat(c.getUnitsAsString()).isEqualTo("fur·ftn⁻¹");
        assertThat(c.doubleValue()).isCloseTo(1.8026e12, withPercentage(0.01));
    }

    @Test
    void unitThatFits() {
        assertThat(inFFF("2 s")).isEqualTo("μftn");
        assertThat(inFFF("1 h")).isEqualTo("mftn");
        assertThat(inFFF("1 a")).isEqualTo("ftn");
        assertThat(inFFF("70 kg")).isEqualTo("fir");
        assertThat(inFFF("1 km")).isEqualTo("fur");
        assertThat(inFFF("20 °C")).isEqualTo("°F");
    }

    @Test
    void canBeParsed() {
        // with the Greek letter, the micro sign, and as a word
        for (String microfortnight : new String[] {"μftn", "µftn", "microfortnight"}) {
            assertThat(PhysicalNumbers.INSTANCE.fromString("1 " + microfortnight).toUnits(s).doubleValue()).isCloseTo(1.2096, withPercentage(1e-9));
        }
        assertThat(PhysicalNumbers.INSTANCE.fromString("2 firkin").toUnits(FFF.fir).doubleValue()).isCloseTo(2, withPercentage(1e-9));
        assertThat(PhysicalNumbers.INSTANCE.fromString("1 furlong/fortnight").toUnits(FFFUnits.INSTANCE).doubleValue()).isCloseTo(1, withPercentage(1e-9));
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String inFFF(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(FFFUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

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

import org.meeuw.extra.physics.japanese.JapaneseUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class JapaneseUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return JapaneseUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(JapaneseUnits.sun).toUnits(m).doubleValue()).isCloseTo(0.03030, withPercentage(0.02));
        assertThat(one(JapaneseUnits.ri).toUnits(m).doubleValue()).isCloseTo(3927, withPercentage(0.01));
        assertThat(one(JapaneseUnits.tsubo).toUnits(m.pow(2)).doubleValue()).isCloseTo(3.306, withPercentage(0.02));
        assertThat(one(JapaneseUnits.chobu).toUnits(SI.ha).doubleValue()).isCloseTo(0.9917, withPercentage(0.01));
        assertThat(one(JapaneseUnits.go).toUnits(SI.litre).doubleValue()).isCloseTo(0.1804, withPercentage(0.02));
        assertThat(one(JapaneseUnits.koku).toUnits(SI.litre).doubleValue()).isCloseTo(180.4, withPercentage(0.02));
        assertThat(one(JapaneseUnits.momme).toUnits(SI.g).doubleValue()).isCloseTo(3.75, withPercentage(1e-9));
        assertThat(one(JapaneseUnits.kin).toUnits(SI.g).doubleValue()).isCloseTo(600, withPercentage(1e-9));
    }

    @Test
    void unitThatFits() {
        assertThat(symbolFor("5 mm")).isEqualTo("分");
        assertThat(symbolFor("1.8 m")).isEqualTo("尺");
        assertThat(symbolFor("3 m")).isEqualTo("間");
        assertThat(symbolFor("42 km")).isEqualTo("里");
        assertThat(symbolFor("10 m²")).isEqualTo("坪");
        assertThat(symbolFor("1 ha")).isEqualTo("町歩");
        assertThat(symbolFor("0.75 l")).isEqualTo("合");
        assertThat(symbolFor("5 g")).isEqualTo("匁");
        assertThat(symbolFor("70 kg")).isEqualTo("貫");
    }


    @Test
    void symbolsCanBeParsed() {
        for (Units unit : JapaneseUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String symbolFor(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(JapaneseUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

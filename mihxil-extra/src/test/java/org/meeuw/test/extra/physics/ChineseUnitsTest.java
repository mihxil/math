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

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.extra.physics.chinese.ChineseUnits;
import org.meeuw.extra.physics.japanese.JapaneseUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class ChineseUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return ChineseUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(ChineseUnits.li).toUnits(m).doubleValue()).isCloseTo(415.8, withPercentage(1e-6));
        assertThat(one(ChineseUnits.bu).toUnits(m).doubleValue()).isCloseTo(1.386, withPercentage(1e-6));
        assertThat(one(ChineseUnits.dan).toUnits(kg).doubleValue()).isCloseTo(29.76, withPercentage(1e-6));
        assertThat(one(ChineseUnits.liang).toUnits(SI.g).doubleValue()).isCloseTo(15.5, withPercentage(1e-6));
        assertThat(one(ChineseUnits.zhu).toUnits(SI.g).doubleValue()).isCloseTo(0.6458, withPercentage(0.01));
        assertThat(one(ChineseUnits.hu).toUnits(SI.litre).doubleValue()).isCloseTo(20, withPercentage(1e-6));
        assertThat(one(ChineseUnits.ke).toUnits(SI.min).doubleValue()).isCloseTo(14.4, withPercentage(1e-6));
    }

    @Test
    void unitThatFits() {
        assertThat(symbolFor("1.8 m")).isEqualTo("步");
        assertThat(symbolFor("42 km")).isEqualTo("里");
        assertThat(symbolFor("1 ha")).isEqualTo("畝");
        assertThat(symbolFor("1 l")).isEqualTo("升");
        assertThat(symbolFor("70 kg")).isEqualTo("石");
        assertThat(symbolFor("1 h")).isEqualTo("刻");
        assertThat(symbolFor("66 a")).isEqualTo("歲");
    }

    /** Some signs are used in Japan too, for units with another size. */
    @Test
    void signsAreReadAccordingToPreferredSystem() {
        assertThat(UnitsParser.parse("尺")).isEqualTo(JapaneseUnits.Japanese.shaku);
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(ChineseUnits.INSTANCE), () -> {
            for (Units unit : ChineseUnits.INSTANCE.getUnits()) {
                assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
            }
            assertThat(UnitsParser.parse("尺")).isEqualTo(ChineseUnits.Chinese.chi);
        });
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String symbolFor(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(ChineseUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

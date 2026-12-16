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

import org.meeuw.extra.physics.babylonian.BabylonianUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class BabylonianUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return BabylonianUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(BabylonianUnits.ush).toUnits(m).doubleValue()).isCloseTo(357.8, withPercentage(1));
        assertThat(one(BabylonianUnits.sar).toUnits(m.pow(2)).doubleValue()).isCloseTo(36, withPercentage(1));
        assertThat(one(BabylonianUnits.she).toUnits(SI.g).doubleValue()).isCloseTo(0.0466, withPercentage(0.5));
        assertThat(one(BabylonianUnits.gin).toUnits(SI.g).doubleValue()).isCloseTo(8.40, withPercentage(0.5));
        assertThat(one(BabylonianUnits.gun).toUnits(kg).doubleValue()).isCloseTo(30.2, withPercentage(0.5));
        assertThat(one(BabylonianUnits.gesh).toUnits(SI.min).doubleValue()).isCloseTo(4, withPercentage(1e-9));
    }

    @Test
    void unitThatFits() {
        assertThat(symbolFor("2 cm")).isEqualTo("𒋗𒋛");
        assertThat(symbolFor("1.8 m")).isEqualTo("𒌑");
        assertThat(symbolFor("42 km")).isEqualTo("𒁕𒈾");
        assertThat(symbolFor("1 ha")).isEqualTo("𒃷");
        assertThat(symbolFor("2 l")).isEqualTo("𒋡");
        assertThat(symbolFor("10 g")).isEqualTo("𒂆");
        assertThat(symbolFor("70 kg")).isEqualTo("𒄘");
        assertThat(symbolFor("3 d")).isEqualTo("𒌓");
        assertThat(symbolFor("2 a")).isEqualTo("𒈬");
    }


    /** A sila is about a litre, so a litre is about a sila. */
    @Test
    void uncertaintyIsNotLost() {
        PhysicalNumber sila = PhysicalNumbers.INSTANCE.fromString("1 l").toUnits(BabylonianUnits.sila);
        assertThat(sila.isExact()).isFalse();
        assertThat(sila.doubleUncertainty()).isCloseTo(0.05, withPercentage(1));
    }

    @Test
    void baseUnitsAreShownWithTheirSymbol() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("1.8 m").toUnits(BabylonianUnits.INSTANCE).toString()).endsWith(" 𒌑");
    }

    @Test
    void symbolsCanBeParsed() {
        for (Units unit : BabylonianUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String symbolFor(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(BabylonianUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

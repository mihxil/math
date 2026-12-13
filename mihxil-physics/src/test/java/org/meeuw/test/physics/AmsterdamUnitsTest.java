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
package org.meeuw.test.physics;

import org.junit.jupiter.api.Test;

import org.meeuw.physics.*;
import org.meeuw.physics.amsterdam.AmsterdamUnits;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.of;
import static org.meeuw.physics.si.SIUnit.kg;
import static org.meeuw.physics.si.SIUnit.m;

class AmsterdamUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return AmsterdamUnits.INSTANCE;
    }

    @Test
    void roedeIsThirteenFeetAndElevenInchesAreAFoot() {
        PhysicalNumber roede = new Measurement(of(1, 0.001), AmsterdamUnits.roede);
        assertThat(roede.toUnits(m).doubleValue()).isCloseTo(3.680729, within(1e-6));
        assertThat(roede.toUnits(AmsterdamUnits.Amsterdam.voet).doubleValue()).isCloseTo(13d, within(1e-9));
        assertThat(roede.toUnits(AmsterdamUnits.duim).doubleValue()).isCloseTo(143d, within(1e-9));
    }

    @Test
    void timeIsShownInTheUnitThatFits() {
        assertThat(units(30)).isEqualTo(SIUnit.s);
        assertThat(units(90)).isEqualTo(SI.min);
        assertThat(units(7200)).isEqualTo(AmsterdamUnits.uur);
        assertThat(units(3 * 24 * 3600)).isEqualTo(AmsterdamUnits.dag);
        assertThat(units(0.5)).isEqualTo(SIUnit.s);
        assertThat(new Measurement(of(7200, 1), SIUnit.s).toUnits(AmsterdamUnits.PREFERENCES, UnitContext.NONE).doubleValue())
            .isCloseTo(2d, within(1e-9));
    }

    private static Units units(double seconds) {
        return new Measurement(of(seconds, 0.001), SIUnit.s).toUnits(AmsterdamUnits.PREFERENCES, UnitContext.NONE).getUnits();
    }

    @Test
    void pond() {
        PhysicalNumber pond = new Measurement(of(1, 0.001), AmsterdamUnits.Amsterdam.pond);
        assertThat(pond.toUnits(kg).doubleValue()).isCloseTo(0.49409042, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), kg).toUnits(AmsterdamUnits.INSTANCE).toString()).contains("pond");
    }

    @Test
    void tradeMassesAreShownInTheUnitThatFits() {
        assertThat(massUnits(0.01)).isEqualTo(AmsterdamUnits.lood);
        assertThat(massUnits(0.2)).isEqualTo(AmsterdamUnits.ons);
        assertThat(massUnits(5)).isEqualTo(AmsterdamUnits.Amsterdam.pond);
    }

    private static Units massUnits(double kilograms) {
        return new Measurement(of(kilograms, 0.0001), kg).toUnits(AmsterdamUnits.PREFERENCES, UnitContext.of("trade")).getUnits();
    }
}

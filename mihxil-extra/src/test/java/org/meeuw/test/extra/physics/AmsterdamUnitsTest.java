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
import org.meeuw.extra.physics.amsterdam.AmsterdamUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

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

    @Test
    void volumesAreNotShownAsCubicFeet() {
        PhysicalNumber litre = new Measurement(of(3, 0.001), SI.litre);
        assertThat(litre.toUnits(AmsterdamUnits.INSTANCE, UnitContext.NONE).getUnits()).isEqualTo(AmsterdamUnits.stoop);
        assertThat(new Measurement(of(1, 0.001), m.pow(3)).toUnits(AmsterdamUnits.INSTANCE, UnitContext.NONE).getUnits())
            .isEqualTo(AmsterdamUnits.okshoofd);
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.aam).toUnits(AmsterdamUnits.anker).doubleValue()).isCloseTo(4d, within(1e-9));
    }

    @Test
    void ellMileAndLast() {
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.mijl).toUnits(m).doubleValue()).isCloseTo(5662.66, within(1e-6));
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.last).toUnits(kg).doubleValue()).isCloseTo(1976.36, within(0.01));
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.el).toUnits(m).doubleValue()).isCloseTo(0.6878, within(1e-9));
    }

    @Test
    void morgenAndApothecaries() {
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.morgen).toUnits(AmsterdamUnits.hont).doubleValue()).isCloseTo(6d, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.apothekerspond).toUnits(kg).doubleValue()).isCloseTo(0.37324172, within(1e-8));
        assertThat(new Measurement(of(1, 0.001), AmsterdamUnits.apothekersons).toUnits(AmsterdamUnits.grein).doubleValue()).isCloseTo(480d, within(1e-9));
        assertThat(new Measurement(of(0.002, 0.00001), kg).toUnits(AmsterdamUnits.INSTANCE, UnitContext.of("pharmacy")).getUnits())
            .isEqualTo(AmsterdamUnits.scrupel);
    }

    @Test
    void divisionNotation() {
        PhysicalNumber speed = PhysicalNumbers.INSTANCE.fromString("1 m/s").toUnits(AmsterdamUnits.INSTANCE);
        assertThat(speed.getUnitsAsString()).isEqualTo("voet·s⁻¹");
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withNotation(UnitsConfiguration.Notation.DIVISION),
            () -> assertThat(speed.getUnitsAsString()).isEqualTo("voet/s"));
    }

    /**
     * It could also be a decagram
     */
    @Test
    void dagIsADay() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("1 dag").toUnits(SI.INSTANCE).getUnitsAsString()).isEqualTo("s");
    }
}

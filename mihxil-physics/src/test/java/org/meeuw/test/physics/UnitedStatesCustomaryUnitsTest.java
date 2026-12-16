/*
 *  Copyright 2022 Michiel Meeuwissen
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

import lombok.extern.java.Log;

import org.junit.jupiter.api.Test;

import org.meeuw.physics.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.physics.si.SIDimension;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.of;

import org.meeuw.physics.si.SI;

import static org.meeuw.physics.si.SI.DecimalPrefix.k;
import static org.meeuw.physics.si.SIUnit.m;
import static org.meeuw.physics.si.SIDimension.L;

import org.meeuw.physics.uscustomary.UnitedStatesCustomaryUnits;

@Log
class UnitedStatesCustomaryUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return UnitedStatesCustomaryUnits.INSTANCE;
    }


    @Test
    void inchCmYd() {
        PhysicalNumber oneInch = new Measurement(of(1, 0.01), UnitedStatesCustomaryUnits.in);
        PhysicalNumber inCm = oneInch.toUnits(m.withPrefix(SI.DecimalPrefix.c));
        assertThat(inCm.toString()).isEqualTo("2.54 ± 0.03 cm");

        assertThat(oneInch.eq(inCm)).isTrue();

        PhysicalNumber inYd = inCm.toUnits(UnitedStatesCustomaryUnits.INSTANCE.forDimension(L));

        assertThat(inYd.eq(inCm)).isTrue();
        assertThat(inYd.toString()).isEqualTo("0.0278 ± 0.0003 yd");

        assertThat(UnitedStatesCustomaryUnits.US.yd.reciprocal().toString()).isEqualTo("/yd");
    }

    @Test
    void mileKm() {
        PhysicalNumber twoMile = new Measurement(of(2, 0.01), UnitedStatesCustomaryUnits.mi);
        PhysicalNumber inKm = twoMile.toUnits(m.withPrefix(k));
        assertThat(inKm.toString()).isEqualTo("3.219 ± 0.016 km");
    }

    @Test
    void fahrenheit() {
        PhysicalNumber boiling = new Measurement(of(212, 0.01), SI.degF);
        assertThat(boiling.toUnits(SI.degC).doubleValue()).isCloseTo(100d, within(1e-9));
        assertThat(boiling.toUnits(SIUnit.K).doubleValue()).isCloseTo(373.15, within(1e-9));
        assertThat(boiling.toUnits(SI.degR).doubleValue()).isCloseTo(671.67, within(1e-9));
        assertThat(boiling.toUnits(SI.degC).doubleUncertainty()).isCloseTo(0.01 * 5 / 9, within(1e-9));
        assertThat(UnitedStatesCustomaryUnits.INSTANCE.forDimension(SIDimension.Θ)).isEqualTo(SI.degF);
    }

    @Test
    void preferencesDependOnContext() {
        UnitPreferences preferences = UnitPreferences.on(UnitedStatesCustomaryUnits.INSTANCE)
            .prefer(Quantity.LENGTH, UnitedStatesCustomaryUnits.in, UnitContext.SHOES)
            .prefer(Quantity.LENGTH, UnitedStatesCustomaryUnits.ft, UnitContext.CLOTH, UnitContext.LAND)
            .prefer(Quantity.ENERGY, SI.eV)
            .build();
        PhysicalNumber length = new Measurement(of(0.3, 0.01), m);

        assertThat(preferences.getContexts()).containsExactly(UnitContext.SHOES, UnitContext.CLOTH, UnitContext.LAND);
        assertThat(length.toUnits(preferences, UnitContext.NONE).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.US.yd);
        assertThat(length.toUnits(preferences, UnitContext.SHOES).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.in);
        assertThat(length.toUnits(preferences, UnitContext.CLOTH).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.ft);
        assertThat(length.toUnits(preferences, UnitContext.LAND).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.ft);
        // no preference for that, so it is ignored
        assertThat(length.toUnits(preferences, UnitContext.PUB).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.US.yd);
        assertThat(new Measurement(of(1, 0.01), SI.J).toUnits(preferences, UnitContext.NONE).getUnits()).isEqualTo(SI.eV);
    }

    @Test
    void severalContexts() {
        UnitPreferences p = UnitedStatesCustomaryUnits.EVERYDAY;
        PhysicalNumber speed = new Measurement(of(100, 1), SI.km.times(SI.hour.reciprocal()));
        // the first one wins
        assertThat(speed.toUnits(p, UnitContext.ROAD, UnitContext.SEA).getUnits()).isEqualTo(UnitedStatesCustomaryUnits.mph);
        assertThat(speed.toUnits(p, UnitContext.SEA, UnitContext.ROAD).getUnits()).isEqualTo(SI.kn);
        // but these are about something else
        assertThat(speed.toUnits(p, UnitContext.NONE, UnitContext.NUTRITION, UnitContext.TIRES, UnitContext.ROAD).getUnits())
            .isEqualTo(UnitedStatesCustomaryUnits.mph);
        assertThat(new Measurement(of(0.5, 0.01), SI.litre).toUnits(p, UnitContext.ROAD, UnitContext.COOKING).getUnits())
            .isEqualTo(UnitedStatesCustomaryUnits.cup);
    }

    @Test
    void everydayPreferences() {
        UnitPreferences p = UnitedStatesCustomaryUnits.EVERYDAY;
        assertThat(new Measurement(of(2000, 1), SI.J.withPrefix(k)).toUnits(p, UnitContext.NUTRITION).toString())
            .startsWith("478");
        assertThat(new Measurement(of(0.5, 0.01), SI.litre).toUnits(p, UnitContext.COOKING).getUnits())
            .isEqualTo(UnitedStatesCustomaryUnits.cup);
        assertThat(new Measurement(of(100, 1), SI.km.times(SI.hour.reciprocal())).toUnits(p, UnitContext.ROAD).getUnits())
            .isEqualTo(UnitedStatesCustomaryUnits.mph);
        assertThat(new Measurement(of(1, 0.01), SI.bar).toUnits(UnitedStatesCustomaryUnits.psi).doubleValue())
            .isCloseTo(14.5038, within(1e-3));
        assertThat(new Measurement(of(1, 0.01), UnitedStatesCustomaryUnits.gal).toUnits(SI.litre).doubleValue())
            .isCloseTo(3.785411784, within(1e-9));
        assertThat(new Measurement(of(1, 0.01), SI.nmi).toUnits(m).doubleValue()).isCloseTo(1852d, within(1e-9));
    }

    @Test
    void preferenceMustMatchQuantity() {
        assertThatThrownBy(() -> UnitPreferences.on(UnitedStatesCustomaryUnits.INSTANCE).prefer(Quantity.LENGTH, SI.J))
            .isInstanceOf(DimensionsMismatchException.class);
    }

    @Test
    void temperatureDifferencesAreNotOffset() {
        PhysicalNumber sum = new Measurement(of(20, 0.01), SI.degC).plus(new Measurement(of(9, 0.01), SI.degR));
        assertThat(sum.doubleValue()).isCloseTo(25d, within(1e-9));
    }


}

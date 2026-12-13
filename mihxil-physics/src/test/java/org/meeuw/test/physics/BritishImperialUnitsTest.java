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

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.physics.uscustomary.UnitedStatesCustomaryUnits;

import org.meeuw.physics.*;
import org.meeuw.physics.british.BritishImperialUnits;
import org.meeuw.physics.si.SI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.of;
import static org.meeuw.physics.si.SIUnit.kg;
import static org.meeuw.physics.si.SIUnit.m;

class BritishImperialUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return BritishImperialUnits.INSTANCE;
    }

    @Test
    void lengthsAndMasses() {
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.mi).toUnits(m).doubleValue()).isCloseTo(1609.344, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.furlong).toUnits(BritishImperialUnits.chain).doubleValue()).isCloseTo(10d, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.st).toUnits(kg).doubleValue()).isCloseTo(6.35029318, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.ton).toUnits(BritishImperialUnits.cwt).doubleValue()).isCloseTo(20d, within(1e-9));
    }

    @Test
    void imperialGallonIsLargerThanUsGallon() {
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.gal).toUnits(SI.litre).doubleValue()).isCloseTo(4.54609, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), BritishImperialUnits.pt).toUnits(BritishImperialUnits.floz).doubleValue()).isCloseTo(20d, within(1e-9));
    }

    @Test
    void contextsAndMagnitudes() {
        assertThat(units(m, 0.1, UnitContext.NONE)).isEqualTo(BritishImperialUnits.in);
        assertThat(units(m, 5000, UnitContext.NONE)).isEqualTo(BritishImperialUnits.mi);
        assertThat(units(kg, 70, UnitContext.of("body"))).isEqualTo(BritishImperialUnits.st);
        assertThat(units(SI.litre, 0.568, UnitContext.of("pub"))).isEqualTo(BritishImperialUnits.pt);
    }

    private static Units units(Units from, double value, UnitContext context) {
        return new Measurement(of(value, 0.0001), from).toUnits(BritishImperialUnits.PREFERENCES, context).getUnits();
    }

    @Test
    void preferredSystemResolvesAmbiguousSymbols() {
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(BritishImperialUnits.INSTANCE), () ->
            assertThat(UnitsParser.parse("gal")).isEqualTo(BritishImperialUnits.gal));
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(UnitedStatesCustomaryUnits.INSTANCE), () ->
            assertThat(UnitsParser.parse("gal")).isEqualTo(UnitedStatesCustomaryUnits.gal));
    }

    @Test
    void preferredUnitsDependOnConfiguredContext() {
        PhysicalNumber mass = new Measurement(of(70, 0.001), kg);
        ConfigurationService.withAspect(UnitsConfiguration.class,
            c -> c.withPreferredSystem(BritishImperialUnits.INSTANCE).withContext(UnitContext.of("body")), () ->
            assertThat(mass.toPreferredUnits().getUnits()).isEqualTo(BritishImperialUnits.st));
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(BritishImperialUnits.INSTANCE), () ->
            assertThat(mass.toPreferredUnits().getUnits()).isNotEqualTo(BritishImperialUnits.st));
    }

    @Test
    void toPreferredUnits() {
        PhysicalNumber length = new Measurement(of(1609.344, 0.001), m);
        assertThat(length.toPreferredUnits().getUnits()).isEqualTo(m);
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withPreferredSystem(BritishImperialUnits.INSTANCE), () ->
            assertThat(length.toPreferredUnits().getUnits()).isEqualTo(BritishImperialUnits.mi));
    }
}

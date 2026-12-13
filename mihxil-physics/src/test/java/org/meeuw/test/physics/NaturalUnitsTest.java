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
import org.meeuw.physics.natural.NaturalUnits;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for {@link NaturalUnits}: ħ = c = k<sub>B</sub> = ε₀ = 1, so everything is a power of eV.
 */
class NaturalUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return NaturalUnits.INSTANCE;
    }

    @Test
    void metreIsInverseEnergy() {
        PhysicalNumber metre = new Measurement(exactly(1), SIUnit.m).toUnits(NaturalUnits.INSTANCE);
        assertThat(metre.getUnitsAsString()).isEqualTo("eV⁻¹");
        // 1 m = 5.068·10⁶ eV⁻¹
        assertThat(metre.get().doubleValue()).isCloseTo(5.0677307e6, withPercentage(1e-5));
    }

    @Test
    void kilogramIsEnergy() {
        PhysicalNumber kilogram = new Measurement(exactly(1), SIUnit.kg).toUnits(NaturalUnits.INSTANCE);
        assertThat(kilogram.getUnitsAsString()).isEqualTo("eV");
        // 1 kg = 5.609·10³⁵ eV
        assertThat(kilogram.get().doubleValue()).isCloseTo(5.6095886e35, withPercentage(1e-5));
    }

    @Test
    void kelvinInElectronvolt() {
        PhysicalNumber kelvin = new Measurement(exactly(1), SIUnit.K).toUnits(NaturalUnits.INSTANCE);
        assertThat(kelvin.getUnitsAsString()).isEqualTo("eV");
        assertThat(kelvin.get().doubleValue()).isCloseTo(8.617333262e-5, withPercentage(1e-6));
    }

    @Test
    void chargeIsDimensionless() {
        PhysicalNumber coulomb = new Measurement(exactly(1), Units.of(SIUnit.A, SIUnit.s)).toUnits(NaturalUnits.INSTANCE);
        assertThat(coulomb.getUnitsAsString()).isEmpty();
        // Heaviside–Lorentz: e = √(4πα) ≈ 0.3028
        PhysicalNumber e = new Measurement(exactly(1.602176634e-19), Units.of(SIUnit.A, SIUnit.s)).toUnits(NaturalUnits.INSTANCE);
        assertThat(e.get().doubleValue()).isCloseTo(0.30282212, withPercentage(1e-5));
    }
}

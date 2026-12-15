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
import org.meeuw.physics.emu.EmuUnits;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for {@link EmuUnits}: electromagnetic CGS, in which μ₀ (and not ε₀, as in Gaussian CGS) is dimensionless.
 */
class EmuUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return EmuUnits.INSTANCE;
    }

    /** An ampere is 0.1 abampere. */
    @Test
    void ampereInAbampere() {
        PhysicalNumber ampere = new Measurement(exactly(1), SIUnit.A).toUnits(EmuUnits.INSTANCE);
        assertThat(ampere.getUnitsAsString()).isEqualTo("cm¹⁄₂·g¹⁄₂·s⁻¹");
        assertThat(ampere.toUnits(EmuUnits.abA).get().doubleValue()).isCloseTo(0.1, withPercentage(1e-6));
    }

    /** μ₀ is 4π in EMU. */
    @Test
    void permeabilityIsDimensionless() {
        PhysicalNumber mu0 = PhysicalConstant.mu0.toUnits(EmuUnits.INSTANCE);
        assertThat(mu0.getUnits().getPhysicalDimensions()).isEqualTo(Units.DIMENSIONLESS.getPhysicalDimensions());
        assertThat(mu0.get().doubleValue()).isCloseTo(4 * Math.PI, withPercentage(1e-9));
    }

    /** Mechanical CGS units are known in this system too, so they remain as they are. */
    @Test
    void mechanicalUnits() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("3 erg/s").toUnits(EmuUnits.INSTANCE).getUnitsAsString()).isEqualTo("erg·s⁻¹");
        assertThat(new Measurement(exactly(2), EmuUnits.dyne).toUnits(EmuUnits.INSTANCE).getUnitsAsString()).isEqualTo("dyn");
        assertThat(EmuUnits.INSTANCE.forQuantity(Quantity.ENERGY)).isEqualTo(EmuUnits.erg);
        assertThat(new Measurement(exactly(1), SI.J).toUnits(EmuUnits.INSTANCE).getUnitsAsString()).isEqualTo("cm²·g·s⁻²");
    }
}

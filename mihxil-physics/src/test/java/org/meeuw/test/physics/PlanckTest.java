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

import org.junit.jupiter.api.Test;

import org.meeuw.jupiter.WithUncertaintyConfiguration;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.physics.*;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.si.SI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;

@WithUncertaintyConfiguration(notation = UncertaintyConfiguration.Notation.PLUS_MINUS, stripZeros = true)
class PlanckTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return Planck.INSTANCE;
    }

    @Test
    void c() {
        assertThat(Planck.c.toString()).isEqualTo("1 ℓₚ·tₚ⁻¹");
        Units units = Planck.c.getUnits();
        assertThat(units.toString()).isEqualTo("ℓₚ·tₚ⁻¹");

        PhysicalNumber cSI = Planck.c.toUnits(SI.INSTANCE);
        assertThat(cSI.toString()).isEqualTo("(2.99792 ± 0.00007)·10⁸ m·s⁻¹");

        assertThat(cSI.toUnits(Planck.INSTANCE).toString()).isEqualTo("1.00000 ± 0.00004 ℓₚ·tₚ⁻¹");
    }

    @Test
    void BoltzmannConstant() {
        assertThat(Planck.kB.doubleValue()).isEqualTo(1d);
        PhysicalNumber inSI = Planck.kB.toUnits(PhysicalConstant.kB.getUnits());
        assertThat(inSI.doubleValue()).isCloseTo(PhysicalConstant.kB.doubleValue(), withPercentage(0.01));
    }

    /** It is the Planck charge that is 1. The square of the elementary charge is the fine-structure constant then. */
    @Test
    void elementaryCharge() {
        assertThat(Math.pow(Planck.e.doubleValue(), 2)).isCloseTo(1 / 137.035999, withPercentage(0.001));
        PhysicalNumber inSI = Planck.e.toUnits(PhysicalConstant.e.getUnits());
        assertThat(inSI.doubleValue()).isCloseTo(PhysicalConstant.e.doubleValue(), withPercentage(0.001));
    }

}

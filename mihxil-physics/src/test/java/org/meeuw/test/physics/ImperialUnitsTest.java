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

import org.meeuw.physics.Measurement;
import org.meeuw.physics.PhysicalNumber;
import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.imperial.ImperialUnits;
import org.meeuw.physics.imperial.ImperialUnits.ImperialUnit;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for {@link ImperialUnits}, the British gravitational system where force (lbf) rather than mass is a base
 * dimension.
 */
class ImperialUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return ImperialUnits.INSTANCE;
    }

    /** A pound-force is 4.4482216 N. */
    @Test
    void poundForceInNewton() {
        PhysicalNumber newton = new Measurement(exactly(1), ImperialUnit.lbf).toUnits(SI.INSTANCE);
        assertThat(newton.get().doubleValue()).isCloseTo(4.4482216152605, withPercentage(1e-9));
    }

    /** Mass is derived, in slugs (lbf·s²/ft): a kilogram is 0.0685 slug. */
    @Test
    void massIsDerived() {
        PhysicalNumber kilogram = new Measurement(exactly(1), SIUnit.kg).toUnits(ImperialUnits.INSTANCE);
        assertThat(kilogram.getUnitsAsString()).isEqualTo("ft⁻¹·lbf·s²");
        assertThat(kilogram.get().doubleValue()).isCloseTo(0.0685217659, withPercentage(1e-6));
    }
}

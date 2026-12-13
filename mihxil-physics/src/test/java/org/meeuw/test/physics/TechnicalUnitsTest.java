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
import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.physics.technical.TechnicalUnits;
import org.meeuw.physics.technical.TechnicalUnits.TechnicalUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for the {@link TechnicalUnits} system, where force (kgf) rather than mass is a base dimension. The generic
 * round-trip tests are inherited from {@link SystemOfMeasurementsTheory}.
 */
class TechnicalUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return TechnicalUnits.INSTANCE;
    }

    /** One kilogram-force is a base unit, and equals 9.80665 N in SI. */
    @Test
    void kilogramForceInNewton() {
        assertThat(new Measurement(exactly(1), TechnicalUnit.kgf).toUnits(SI.INSTANCE).toString())
            .isEqualTo("9.80665000000000000 m·kg·s⁻²");
    }

    /** Mass is derived: one kg in SI is kgf·s²/m (about 0.102 of the technical mass unit). */
    @Test
    void massIsDerived() {
        assertThat(new Measurement(exactly(1), SIUnit.kg).toUnits(TechnicalUnits.INSTANCE).getUnits().toString())
            .isEqualTo("m⁻¹·kgf·s²");
    }
}

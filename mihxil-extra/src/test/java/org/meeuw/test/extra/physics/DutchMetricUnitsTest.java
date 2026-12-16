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

import org.meeuw.extra.physics.dutchmetric.DutchMetricUnits;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.of;
import static org.meeuw.physics.si.SIUnit.kg;
import static org.meeuw.physics.si.SIUnit.m;

class DutchMetricUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return DutchMetricUnits.INSTANCE;
    }

    @Test
    void oldNamesForMetricUnits() {
        assertThat(new Measurement(of(1, 0.001), DutchMetricUnits.mijl).toUnits(m).doubleValue()).isCloseTo(1000d, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), DutchMetricUnits.duim).toUnits(DutchMetricUnits.streep).doubleValue()).isCloseTo(10d, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), DutchMetricUnits.ons).toUnits(kg).doubleValue()).isCloseTo(0.1, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), DutchMetricUnits.mud).toUnits(SI.litre).doubleValue()).isCloseTo(100d, within(1e-9));
        assertThat(new Measurement(of(1, 0.001), DutchMetricUnits.bunder).toUnits(m.pow(2)).doubleValue()).isCloseTo(10_000d, within(1e-9));
    }

    @Test
    void sameNamesAsInAmsterdamButOtherSize() {
        assertThat(DutchMetricUnits.ons.getSIFactor().doubleValue()).isGreaterThan(3 * org.meeuw.extra.physics.amsterdam.AmsterdamUnits.ons.getSIFactor().doubleValue());
    }

    @Test
    void lengthsAreShownInTheUnitThatFits() {
        assertThat(new Measurement(of(0.5, 0.001), m).toUnits(DutchMetricUnits.INSTANCE, UnitContext.NONE).getUnits())
            .isEqualTo(DutchMetricUnits.palm);
        assertThat(PhysicalNumbers.INSTANCE.fromString("5 km").toUnits(DutchMetricUnits.INSTANCE, UnitContext.NONE).getUnitsAsString())
            .isEqualTo("mijl");
        assertThat(PhysicalNumbers.INSTANCE.fromString("1 ha").toUnits(DutchMetricUnits.INSTANCE, UnitContext.NONE).getUnitsAsString())
            .isEqualTo("bunder");
    }

    /** The el is exactly a metre, and the pond a kilogram, but they still are different units. */
    @Test
    void equalUnitsAreConvertedToo() {
        assertThat(PhysicalConstant.h.toUnits(DutchMetricUnits.INSTANCE).getUnits().toString()).isEqualTo("el²·pond·s⁻¹");
        assertThat(new Measurement(exactly(1), DutchMetricUnits.Dutch.el).toUnits(SI.INSTANCE).getUnits().toString()).isEqualTo("m");
        // but units that are known in the target system remain as they are
        assertThat(PhysicalConstant.h.toUnits(SI.INSTANCE).getUnits().toString()).isEqualTo("J·s");
        assertThat(PhysicalNumbers.INSTANCE.fromString("2 J·s").toUnits(SI.INSTANCE).getUnits().toString()).isEqualTo("J·s");
        assertThat(PhysicalNumbers.INSTANCE.fromString("2 J·s").toUnits(DutchMetricUnits.INSTANCE).getUnits().toString()).isEqualTo("el²·pond·s⁻¹");
        assertThat(PhysicalNumbers.INSTANCE.fromString("2 J/K").toUnits(SI.INSTANCE).getUnits().toString()).isEqualTo("J·K⁻¹");
    }
}

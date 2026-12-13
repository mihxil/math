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

import net.jqwik.api.Arbitrary;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.meeuw.physics.*;

import static org.assertj.core.api.Assertions.assertThat;

import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.sevenc.SevenCUnits;
import org.meeuw.physics.si.SI;

/**
 * Property tests (jqwik) that combine systems and constants at random, complementing the per-system tests that
 * implement {@link SystemOfMeasurementsTheory}.
 */
class SystemOfMeasurementsTest {

    /** Systems that can express all fundamental constants: SI, CGS, Planck and the 7C system. */
    @Provide
    Arbitrary<SystemOfMeasurements<?>> siSystems() {
        return Arbitraries.of(
            SI.INSTANCE,
            CGS.INSTANCE,
            Planck.INSTANCE,
            SevenCUnits.INSTANCE
        );
    }

    /** A selection of fundamental constants with different dimensions. */
    @Provide
    Arbitrary<PhysicalConstant> constants() {
        return Arbitraries.of(
            PhysicalConstant.c,
            PhysicalConstant.h,
            PhysicalConstant.hbar,
            PhysicalConstant.G,
            PhysicalConstant.kB
        );
    }

    /**
     * Converts a constant into an arbitrary system and back: via SI, and via the constant's own units. Both must give
     * the original value, whichever basis (also a non-axis-aligned one like 7C) the system uses.
     */
    @Property
    void physicalConstantsRoundTrip(
        @ForAll("siSystems") SystemOfMeasurements<?> system,
        @ForAll("constants") PhysicalConstant constant) {
        PhysicalNumber inSystem = constant.toUnits(system);

        assertThat(inSystem.toUnits(SI.INSTANCE).eq(constant)).isTrue();
        assertThat(inSystem.toUnits(constant.getUnits()).eq(constant)).isTrue();
    }

}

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

import net.jqwik.api.*;

import java.util.List;

import org.meeuw.extra.physics.amsterdam.AmsterdamUnits;
import org.meeuw.extra.physics.sevenc.SevenCUnits;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.SystemsOfMeasurements;
import org.meeuw.test.physics.SystemOfMeasurementsTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the property tests again, now that the systems of this module are registered too.
 */
class ExtraSystemsTest extends SystemOfMeasurementsTest {

    @Override
    @Provide
    protected Arbitrary<SystemOfMeasurements<?>> siSystems() {
        return Arbitraries.oneOf(super.siSystems(), Arbitraries.just(SevenCUnits.INSTANCE));
    }

    /** The order determines how ambiguous symbols are read, so the systems of this module must not come before the usual ones. */
    @Example
    void systemsAreRegisteredAfterTheUsualOnes() {
        assertThat(SystemsOfMeasurements.INSTANCE.stream().map(SystemOfMeasurements::getName))
            .startsWith(SI.INSTANCE.getName())
            .endsWith("7C", AmsterdamUnits.INSTANCE.getName(), "Dutch metric 1816", "French Revolutionary", "Ancient Egyptian", "Ancient Greek", "Ancient Roman", "Babylonian", "Japanese", "Ancient Chinese", "Maya", "FFF", "Potrzebie")
            .doesNotHaveDuplicates();
    }

    /** The sources of the units are shown to the user, so the systems of this module (which all cite some) must provide them. */
    @Example
    void systemsHaveLinks() {
        assertThat(SystemsOfMeasurements.INSTANCE.stream()
            .filter(s -> s.getClass().getName().startsWith("org.meeuw.extra.") && !s.getName().equals("7C")))
            .isNotEmpty()
            .allSatisfy(s -> assertThat(s.getDescription().map(Description::links).orElse(List.of())).as(s.getName()).isNotEmpty());
    }
}

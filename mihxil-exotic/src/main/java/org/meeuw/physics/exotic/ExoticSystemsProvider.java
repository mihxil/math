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
package org.meeuw.physics.exotic;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.SystemsOfMeasurementsProvider;
import org.meeuw.physics.amsterdam.AmsterdamUnits;
import org.meeuw.physics.babylonian.BabylonianUnits;
import org.meeuw.physics.chinese.ChineseUnits;
import org.meeuw.physics.dutchmetric.DutchMetricUnits;
import org.meeuw.physics.egyptian.EgyptianUnits;
import org.meeuw.physics.fff.FFFUnits;
import org.meeuw.physics.japanese.JapaneseUnits;
import org.meeuw.physics.maya.MayaUnits;
import org.meeuw.physics.roman.RomanUnits;
import org.meeuw.physics.sevenc.SevenCUnits;

/**
 * Provides the systems of measurements defined in this module: the historical ones, and the joke systems
 * {@link SevenCUnits} and {@link FFFUnits}.
 *
 * @since 1.1
 */
public class ExoticSystemsProvider implements SystemsOfMeasurementsProvider {

    private static final List<SystemOfMeasurements<?>> SYSTEMS = List.of(
            SevenCUnits.INSTANCE,
            AmsterdamUnits.INSTANCE,
            DutchMetricUnits.INSTANCE,
            EgyptianUnits.INSTANCE,
            RomanUnits.INSTANCE,
            BabylonianUnits.INSTANCE,
            JapaneseUnits.INSTANCE,
            ChineseUnits.INSTANCE,
            MayaUnits.INSTANCE,
            FFFUnits.INSTANCE
    );

    @Override
    public Stream<SystemOfMeasurements<?>> systems() {
        return SYSTEMS.stream();
    }
}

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
package org.meeuw.extra.physics;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.extra.physics.amsterdam.AmsterdamUnits;
import org.meeuw.extra.physics.babylonian.BabylonianUnits;
import org.meeuw.extra.physics.chinese.ChineseUnits;
import org.meeuw.extra.physics.dutchmetric.DutchMetricUnits;
import org.meeuw.extra.physics.egyptian.EgyptianUnits;
import org.meeuw.extra.physics.fff.FFFUnits;
import org.meeuw.extra.physics.french.FrenchRevolutionaryUnits;
import org.meeuw.extra.physics.greek.GreekUnits;
import org.meeuw.extra.physics.japanese.JapaneseUnits;
import org.meeuw.extra.physics.maya.MayaUnits;
import org.meeuw.extra.physics.potrzebie.PotrzebieUnits;
import org.meeuw.extra.physics.roman.RomanUnits;
import org.meeuw.extra.physics.sevenc.SevenCUnits;
import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.SystemsOfMeasurementsProvider;

/**
 * Provides the systems of measurements defined in this module: the historical ones, and the joke systems
 * {@link SevenCUnits}, {@link FFFUnits} and {@link PotrzebieUnits}.
 *
 * @since 1.1
 */
public class ExtraSystemsProvider implements SystemsOfMeasurementsProvider {

    private static final List<SystemOfMeasurements<?>> SYSTEMS = List.of(
            SevenCUnits.INSTANCE,
            AmsterdamUnits.INSTANCE,
            DutchMetricUnits.INSTANCE,
            FrenchRevolutionaryUnits.INSTANCE,
            EgyptianUnits.INSTANCE,
            GreekUnits.INSTANCE,
            RomanUnits.INSTANCE,
            BabylonianUnits.INSTANCE,
            JapaneseUnits.INSTANCE,
            ChineseUnits.INSTANCE,
            MayaUnits.INSTANCE,
            FFFUnits.INSTANCE,
            PotrzebieUnits.INSTANCE
    );

    @Override
    public Stream<SystemOfMeasurements<?>> systems() {
        return SYSTEMS.stream();
    }
}

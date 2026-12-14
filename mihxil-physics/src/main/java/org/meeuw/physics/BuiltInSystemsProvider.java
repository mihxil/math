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
package org.meeuw.physics;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.physics.amsterdam.AmsterdamUnits;
import org.meeuw.physics.atomic.AtomicUnits;
import org.meeuw.physics.british.BritishImperialUnits;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.dutchmetric.DutchMetricUnits;
import org.meeuw.physics.emu.EmuUnits;
import org.meeuw.physics.gaussian.GaussianUnits;
import org.meeuw.physics.geometrized.GeometrizedUnits;
import org.meeuw.physics.imperial.ImperialUnits;
import org.meeuw.physics.natural.NaturalUnits;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.planck.PlanckSystem;
import org.meeuw.physics.sevenc.SevenCUnits;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.stoney.StoneyUnits;
import org.meeuw.physics.technical.TechnicalUnits;
import org.meeuw.physics.uscustomary.UnitedStatesCustomaryUnits;

/**
 * Provides the systems of measurements defined in this module.
 *
 * @since 1.0
 */
public class BuiltInSystemsProvider implements SystemsOfMeasurementsProvider {

    private static final List<SystemOfMeasurements<?>> SYSTEMS = List.of(
            SI.INSTANCE,
            CGS.INSTANCE,
            Planck.INSTANCE,
            PlanckSystem.INSTANCE,
            SevenCUnits.INSTANCE,
            TechnicalUnits.INSTANCE,
            GaussianUnits.INSTANCE,
            EmuUnits.INSTANCE,
            NaturalUnits.INSTANCE,
            AtomicUnits.INSTANCE,
            GeometrizedUnits.INSTANCE,
            StoneyUnits.INSTANCE,
            ImperialUnits.INSTANCE,
            UnitedStatesCustomaryUnits.INSTANCE,
            AmsterdamUnits.INSTANCE,
            DutchMetricUnits.INSTANCE,
            BritishImperialUnits.INSTANCE
    );

    @Override
    public Stream<SystemOfMeasurements<?>> systems() {
        return SYSTEMS.stream();
    }
}

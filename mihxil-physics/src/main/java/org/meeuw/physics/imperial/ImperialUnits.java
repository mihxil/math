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
package org.meeuw.physics.imperial;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.SystemOfMeasurements;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * The British gravitational system (foot–slug–second): foot, pound-force, second, ampere, degree Rankine, mole and
 * candela. Force rather than mass is a base dimension, so the pound-force is a base unit and the unit of mass, the
 * slug ({@code lbf·s²/ft}), is derived.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Foot%E2%80%93pound%E2%80%93second_system#Pound_as_a_unit_of_force">Foot–pound–second system</a>
 * @see <a href="https://en.wikipedia.org/wiki/Slug_(unit)">Slug</a>
 * @see <a href="https://en.wikipedia.org/wiki/Pound_(force)">Pound (force)</a>
 * @since 1.0
 */
public final class ImperialUnits implements SystemOfMeasurements<ImperialDimension> {

    private static final double FOOT = 0.3048d;
    /** Pound-force: the pound-mass times standard gravity. */
    private static final double POUND_FORCE = 0.45359237d * 9.80665d;
    private static final double RANKINE = 5d / 9d;

    public static final ImperialUnits INSTANCE = new ImperialUnits();

    private static final Description DESCRIPTION = Description.of(
        "The British gravitational system: foot, pound-force, second. Force is a base unit and mass is the slug.",
        new Link("Foot–pound–second system", "https://en.wikipedia.org/wiki/Foot%E2%80%93pound%E2%80%93second_system#Pound_as_a_unit_of_force"),
        new Link("Slug", "https://en.wikipedia.org/wiki/Slug_(unit)"),
        new Link("Pound (force)", "https://en.wikipedia.org/wiki/Pound_(force)")
    );

    @Override
    public String getName() {
        return "Imperial gravitational";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private ImperialUnits() {
    }

    @Override
    public Class<ImperialDimension> getDimensionType() {
        return ImperialDimension.class;
    }

    @Override
    @NonNull
    public ImperialUnit forDimension(ImperialDimension dimension) {
        return ImperialUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<ImperialUnit> getBaseUnits() {
        return Arrays.asList(ImperialUnit.values());
    }

    @RequiredArgsConstructor
    public enum ImperialUnit implements BaseUnit<ImperialDimension> {
        ft(ImperialDimension.LENGTH, "ft", "foot", exactly(FOOT)),
        lbf(ImperialDimension.FORCE, "lbf", "pound-force", exactly(POUND_FORCE)),
        s(ImperialDimension.TIME, "s", "second", exactly(1d)),
        A(ImperialDimension.CURRENT, "A", "ampere", exactly(1d)),
        R(ImperialDimension.TEMPERATURE, "°R", "degree Rankine", exactly(RANKINE)),
        mol(ImperialDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(ImperialDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final ImperialDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String description;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<ImperialDimension> getSystem() {
            return INSTANCE;
        }
    }
}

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
package org.meeuw.physics.technical;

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
 * The technical (gravitational) metric system: metre, kilogram-force, second, ampere, kelvin, mole and candela.
 * It differs from SI in that force rather than mass is a base dimension, so a kilogram-force is a base unit and
 * the unit of mass (the 'hyl', 'TME' or 'metric slug') is derived.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Metric_system#Gravitational_systems">Gravitational metric systems</a>
 * @see <a href="https://en.wikipedia.org/wiki/Kilogram-force">Kilogram-force</a>
 * @see <a href="https://en.wikipedia.org/wiki/Metric_slug">Metric slug (hyl, TME)</a>
 * @since 1.0
 */
public final class TechnicalUnits implements SystemOfMeasurements<TechnicalDimension> {

    /** Standard gravity in m/s², defining the kilogram-force in newtons. */
    private static final double STANDARD_GRAVITY = 9.80665d;

    public static final TechnicalUnits INSTANCE = new TechnicalUnits();

    private static final Description DESCRIPTION = Description.of(
        "The technical metric system: meter, kilogram-force, second. Force is a base unit, and mass is derived from it.",
        new Link("Gravitational metric systems", "https://en.wikipedia.org/wiki/Metric_system#Gravitational_systems"),
        new Link("Kilogram-force", "https://en.wikipedia.org/wiki/Kilogram-force"),
        new Link("Metric slug (hyl, TME)", "https://en.wikipedia.org/wiki/Metric_slug")
    );

    @Override
    public String getName() {
        return "Technical";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private TechnicalUnits() {
    }

    @Override
    public Class<TechnicalDimension> getDimensionType() {
        return TechnicalDimension.class;
    }

    @Override
    @NonNull
    public TechnicalUnit forDimension(TechnicalDimension dimension) {
        return TechnicalUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<TechnicalUnit> getBaseUnits() {
        return Arrays.asList(TechnicalUnit.values());
    }

    @RequiredArgsConstructor
    public enum TechnicalUnit implements BaseUnit<TechnicalDimension> {
        m(TechnicalDimension.LENGTH, "m", "metre", exactly(1d)),
        kgf(TechnicalDimension.FORCE, "kgf", "kilogram-force", exactly(STANDARD_GRAVITY)),
        s(TechnicalDimension.TIME, "s", "second", exactly(1d)),
        A(TechnicalDimension.CURRENT, "A", "ampere", exactly(1d)),
        K(TechnicalDimension.TEMPERATURE, "K", "kelvin", exactly(1d)),
        mol(TechnicalDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(TechnicalDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final TechnicalDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String description;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<TechnicalDimension> getSystem() {
            return INSTANCE;
        }
    }
}

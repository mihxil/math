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
package org.meeuw.physics.stoney;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Formula;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.SystemOfMeasurements;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Stoney units, the oldest 'natural' system (1881): the speed of light c, the gravitational constant G, the
 * elementary charge e and the Coulomb constant 1/(4πε₀) are 1 (as is k<sub>B</sub>). These constants are the base
 * units. It is like {@link org.meeuw.physics.planck.Planck Planck units}, but with the elementary charge instead of
 * ħ.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Stoney_units">Stoney units</a>
 * @since 1.0
 */
public final class StoneyUnits implements SystemOfMeasurements<StoneyDimension> {

    public static final StoneyUnits INSTANCE = new StoneyUnits();

    private static final Description DESCRIPTION = Description.of(
        "Stoney units: c, G, e and 4πε₀ are 1. Historically the first 'natural' units, from before Planck.",
        JavadocLinks.of(StoneyUnits.class)
    );

    @Override
    public String getName() {
        return "Stoney";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private static final double C = PhysicalConstant.c.get().doubleValue();
    private static final double G = PhysicalConstant.G.get().doubleValue();
    private static final double E = PhysicalConstant.e.get().doubleValue();
    private static final double FOUR_PI_EPSILON0 = 4 * Math.PI * PhysicalConstant.epsilon0.get().doubleValue();
    private static final double KB = PhysicalConstant.kB.get().doubleValue();

    // the Stoney energy m·c², with the Stoney mass m = e/√(4πε₀G), as a temperature
    private static final double STONEY_TEMPERATURE = E / Math.sqrt(FOUR_PI_EPSILON0 * G) * C * C / KB;

    private StoneyUnits() {
    }

    @Override
    public Class<StoneyDimension> getDimensionType() {
        return StoneyDimension.class;
    }

    @Override
    @NonNull
    public StoneyUnit forDimension(StoneyDimension dimension) {
        return StoneyUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<StoneyUnit> getBaseUnits() {
        return Arrays.asList(StoneyUnit.values());
    }

    @RequiredArgsConstructor
    public enum StoneyUnit implements BaseUnit<StoneyDimension> {
        c(StoneyDimension.SPEED, "c", "speed of light", exactly(C)),
        G(StoneyDimension.GRAVITATION, "G", "gravitational constant", exactly(StoneyUnits.G)),
        e(StoneyDimension.CHARGE, "e", "elementary charge", exactly(E)),
        k(StoneyDimension.PERMITTIVITY, "4πε₀", "Coulomb constant inverse", exactly(FOUR_PI_EPSILON0)),
        /**
         * The Stoney energy {@code m c²}, with the Stoney mass {@code m = e √(kₑ / G) = e / √(4π ε₀ G)}, as a temperature.
         * That temperature is calculated by us.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Natural_units#Stoney_units">Wikipedia: Natural units, Stoney units</a>
         */
        @Formula(of = "getSIFactor", value = "e * c^2 / (sqrt(4 * pi * epsilon0 * G) * kB)")
        Ts(StoneyDimension.TEMPERATURE, "Tₛ", "Stoney temperature", exactly(STONEY_TEMPERATURE)),
        mol(StoneyDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(StoneyDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final StoneyDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String descriptionText;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<StoneyDimension> getSystem() {
            return INSTANCE;
        }
    }
}

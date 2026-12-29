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
package org.meeuw.physics.planck;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Formula;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.SystemOfMeasurements;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Planck units in the full sense: the speed of light c, the gravitational constant G, the reduced Planck constant ħ,
 * the Coulomb constant 1/(4πε₀) and the Boltzmann constant k<sub>B</sub> are all 1. In contrast to {@link Planck},
 * which is expressed in SI dimensions and has the Planck length, mass, time, charge and temperature as base units,
 * this system takes the <em>constants</em> as base units, and thereby spans the full seven-dimensional space.
 * The Planck length, for example, is {@code ħ^½·G^½·c^-3/2}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Planck_units">Planck units</a>
 * @since 1.0
 */
public final class PlanckSystem implements SystemOfMeasurements<PlanckSystemDimension> {

    public static final PlanckSystem INSTANCE = new PlanckSystem();

    @Override
    public String getName() {
        return "Planck (constants)";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of("Planck units, expressed in the constants themselves: c, G, ħ, 4πε₀ and k are all 1, so the base units are the speed of light, G, ħ, 4πε₀, the Planck temperature, the mole and the candela."));
    }

    private static final double C = PhysicalConstant.c.get().doubleValue();
    private static final double G = PhysicalConstant.G.get().doubleValue();
    private static final double HBAR = PhysicalConstant.hbar.get().doubleValue();
    private static final double FOUR_PI_EPSILON0 = 4 * Math.PI * PhysicalConstant.epsilon0.get().doubleValue();
    private static final double KB = PhysicalConstant.kB.get().doubleValue();

    // the Planck energy √(ħc⁵/G), as a temperature
    private static final double PLANCK_TEMPERATURE = Math.sqrt(HBAR * Math.pow(C, 5) / G) / KB;

    private PlanckSystem() {
    }

    @Override
    public Class<PlanckSystemDimension> getDimensionType() {
        return PlanckSystemDimension.class;
    }

    @Override
    @NonNull
    public PlanckSystemUnit forDimension(PlanckSystemDimension dimension) {
        return PlanckSystemUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<PlanckSystemUnit> getBaseUnits() {
        return Arrays.asList(PlanckSystemUnit.values());
    }

    @RequiredArgsConstructor
    public enum PlanckSystemUnit implements BaseUnit<PlanckSystemDimension> {
        c(PlanckSystemDimension.SPEED, "c", "speed of light", exactly(C)),
        G(PlanckSystemDimension.GRAVITATION, "G", "gravitational constant", exactly(PlanckSystem.G)),
        hbar(PlanckSystemDimension.ACTION, "ħ", "reduced Planck constant", exactly(HBAR)),
        k(PlanckSystemDimension.PERMITTIVITY, "4πε₀", "Coulomb constant inverse", exactly(FOUR_PI_EPSILON0)),
        /**
         * @see <a href="https://en.wikipedia.org/wiki/Natural_units#Planck_units">Wikipedia: Natural units, Planck units</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(hbar * c^5 / G) / kB")
        Tp(PlanckSystemDimension.TEMPERATURE, "Tₚ", "Planck temperature", exactly(PLANCK_TEMPERATURE)),
        mol(PlanckSystemDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(PlanckSystemDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final PlanckSystemDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String descriptionText;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<PlanckSystemDimension> getSystem() {
            return INSTANCE;
        }
    }
}

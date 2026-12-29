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

package org.meeuw.physics.natural;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Formula;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SIDimension;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Natural units as used in particle physics: ħ = c = k<sub>B</sub> = 1, and (Heaviside–Lorentz) ε₀ = 1, so that
 * everything is expressed in powers of the electronvolt: length and time are eV⁻¹, mass and temperature are eV, and
 * electric charge is dimensionless. Amount of substance (mol) and luminous intensity (cd) stay independent.
 * <p>
 * This system only has three base units, so the conversion from physical dimensions is done in
 * {@link #forPhysicalDimensions(DimensionalAnalysis)}. The resulting units keep the physical dimensions of the
 * quantity (so energy, mass and temperature can still be told apart), but are displayed as a power of eV; their SI
 * factor is what the power of eV amounts to in that dimension, e.g. 1 eV⁻¹ as a length is ħc/e metres.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Natural_units#Particle_physics_and_cosmology">Natural units</a>
 * @see <a href="https://en.wikipedia.org/wiki/Heaviside%E2%80%93Lorentz_units">Heaviside–Lorentz units</a>
 * @since 1.0
 */
public final class NaturalUnits implements SystemOfMeasurements<NaturalDimension> {

    public static final NaturalUnits INSTANCE = new NaturalUnits();

    private static final Description DESCRIPTION = Description.of(
        "Particle physics natural units: ħ = c = e = k = 1, so everything is expressed in powers of the electron-volt.",
        JavadocLinks.of(NaturalUnits.class)
    );

    @Override
    public String getName() {
        return "Natural";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private static final double C = PhysicalConstant.c.get().doubleValue();
    private static final double E = PhysicalConstant.e.get().doubleValue();
    private static final double HBAR = PhysicalConstant.hbar.get().doubleValue();
    private static final double KB = PhysicalConstant.kB.get().doubleValue();
    private static final double EPSILON0 = PhysicalConstant.epsilon0.get().doubleValue();

    // The SI value of one eV^n, for the dimension that n is the energy power of. With ħ = c = 1, calculated by us.

    /**
     * Of one eV⁻¹: {@code ħ c} divided by one eV.
     */
    @Formula("hbar * c / e")
    private static final double LENGTH = HBAR * C / E;

    /**
     * Of one eV: one eV divided by {@code c²}.
     */
    @Formula("e / c^2")
    private static final double MASS = E / (C * C);

    /**
     * Of one eV⁻¹: {@code ħ} divided by one eV.
     */
    @Formula("hbar / e")
    private static final double TIME = HBAR / E;

    /**
     * Of one eV: the Heaviside–Lorentz unit of charge {@code √(ε₀ ħ c)}, divided by the {@link #TIME}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Natural_units#Natural_units_(particle_and_atomic_physics)">Wikipedia: Natural units, Natural units (particle and atomic physics)</a>
     */
    @Formula("sqrt(epsilon0 * hbar * c) * e / hbar")
    private static final double CURRENT = Math.sqrt(EPSILON0 * HBAR * C) * E / HBAR;

    /**
     * Of one eV: one eV divided by {@code k}.
     */
    @Formula("e / kB")
    private static final double TEMPERATURE = E / KB;

    private NaturalUnits() {
    }

    @Override
    public Class<NaturalDimension> getDimensionType() {
        return NaturalDimension.class;
    }

    @Override
    @NonNull
    public NaturalUnit forDimension(NaturalDimension dimension) {
        return NaturalUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<NaturalUnit> getBaseUnits() {
        return Arrays.asList(NaturalUnit.values());
    }

    @Override
    public Units forPhysicalDimensions(DimensionalAnalysis<SIDimension> dimensionalAnalysis) {
        Fraction[] p = dimensionalAnalysis.getPhysicalDimensions().getExponents();
        Fraction energy = p[SIDimension.M.ordinal()]
            .minus(p[SIDimension.L.ordinal()])
            .minus(p[SIDimension.T.ordinal()])
            .plus(p[SIDimension.I.ordinal()])
            .plus(p[SIDimension.Θ.ordinal()]);
        double factor = Math.pow(LENGTH, p[SIDimension.L.ordinal()].doubleValue())
            * Math.pow(MASS, p[SIDimension.M.ordinal()].doubleValue())
            * Math.pow(TIME, p[SIDimension.T.ordinal()].doubleValue())
            * Math.pow(CURRENT, p[SIDimension.I.ordinal()].doubleValue())
            * Math.pow(TEMPERATURE, p[SIDimension.Θ.ordinal()].doubleValue());
        StringBuilder name = new StringBuilder();
        append(name, NaturalUnit.eV, energy);
        append(name, NaturalUnit.mol, p[SIDimension.N.ordinal()]);
        append(name, NaturalUnit.cd, p[SIDimension.J.ordinal()]);
        return DerivedUnit.builder()
            .siFactor(exactly(factor))
            .name(name.toString())
            .exponents(p.clone())
            .build();
    }

    private static void append(StringBuilder name, NaturalUnit unit, Fraction exponent) {
        if (exponent.isZero()) {
            return;
        }
        if (name.length() > 0) {
            name.append('·');
        }
        name.append(unit.name());
        if (!exponent.equals(Fraction.ONE)) {
            name.append(exponent.toSuperscript());
        }
    }

    @RequiredArgsConstructor
    public enum NaturalUnit implements BaseUnit<NaturalDimension> {
        eV(NaturalDimension.ENERGY, "electronvolt", exactly(E)),
        mol(NaturalDimension.AMOUNT, "mole", exactly(1d)),
        cd(NaturalDimension.INTENSITY, "candela", exactly(1d));

        @Getter
        private final NaturalDimension dimension;
        @Getter
        private final String descriptionText;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<NaturalDimension> getSystem() {
            return INSTANCE;
        }
    }
}

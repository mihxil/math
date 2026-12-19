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
package org.meeuw.physics.emu;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.si.SIDimension;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Electromagnetic CGS (EMU): centimetre, gram, second, but with μ₀ = 4π dimensionless, so that electric current is
 * expressed as {@code g^½·cm^½·s^-1} (the abampere or biot). Like {@link org.meeuw.physics.gaussian.GaussianUnits},
 * this system has only six base units, and the current dimension is substituted, see
 * {@link #forPhysicalDimensions(DimensionalAnalysis)}.
 * <p>
 * The electrostatic variant (ESU) is the same as the electric part of Gaussian CGS, see
 * {@link org.meeuw.physics.gaussian.GaussianUnits}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Centimetre%E2%80%93gram%E2%80%93second_system_of_units#Definitions_and_conversion_factors_of_CGS_units_in_electromagnetism">CGS electromagnetic units</a>
 * @see <a href="https://en.wikipedia.org/wiki/Abampere">Abampere</a>
 * @since 1.0
 */
public final class EmuUnits implements SystemOfMeasurements<EmuDimension> {

    public static final EmuUnits INSTANCE = new EmuUnits();

    private static final Description DESCRIPTION = Description.of(
        "The electromagnetic CGS system (abampere), in which μ₀ is dimensionless. It has no independent current dimension.",
        new Link("CGS electromagnetic units", "https://en.wikipedia.org/wiki/Centimetre%E2%80%93gram%E2%80%93second_system_of_units#Definitions_and_conversion_factors_of_CGS_units_in_electromagnetism"),
        new Link("Abampere", "https://en.wikipedia.org/wiki/Abampere")
    );

    @Override
    public String getName() {
        return "EMU";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private EmuUnits() {
    }

    @Override
    public Class<EmuDimension> getDimensionType() {
        return EmuDimension.class;
    }

    @Override
    @NonNull
    public EmuUnit forDimension(EmuDimension dimension) {
        return EmuUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<EmuUnit> getBaseUnits() {
        return Arrays.asList(EmuUnit.values());
    }

    /**
     * Projects the physical dimensions onto the EMU ones: the current exponent <em>e</em> is traded for
     * {@code M^(e/2)·L^(e/2)·T^(-e)}, which is the same dimension if μ₀ (dimension {@code kg·m·s⁻²·A⁻²}) is
     * dimensionless. The remaining six exponents are the coordinates in the EMU base units.
     */
    @Override
    public Units forPhysicalDimensions(DimensionalAnalysis<SIDimension> dimensionalAnalysis) {
        Fraction[] p = dimensionalAnalysis.getPhysicalDimensions().getExponents();
        Fraction current = p[ReducedDimension.CURRENT];
        Fraction half = current.dividedBy(Fraction.of(2));
        Fraction[] exponents = new Fraction[EmuDimension.values().length];
        exponents[EmuDimension.LENGTH.ordinal()] = p[0].plus(half);
        exponents[EmuDimension.MASS.ordinal()] = p[1].plus(half);
        exponents[EmuDimension.TIME.ordinal()] = p[2].minus(current);
        exponents[EmuDimension.TEMPERATURE.ordinal()] = p[4];
        exponents[EmuDimension.AMOUNT.ordinal()] = p[5];
        exponents[EmuDimension.INTENSITY.ordinal()] = p[6];
        Units result = forDimensions(new DimensionalAnalysis<>(exponents, EmuDimension.class));
        if (Arrays.stream(exponents).allMatch(Fraction::isZero)) {
            // dimensionless numbers (like μ₀) must still know they were expressed in EMU
            return DerivedUnit.builder()
                .siFactor(result.getSIFactor())
                .name("")
                .exponents(DimensionalAnalysis.zeros(SIDimension.values().length))
                .reduction(ReducedDimension.Convention.PERMEABILITY)
                .build();
        }
        return result;
    }

    @RequiredArgsConstructor
    public enum EmuUnit implements BaseUnit<EmuDimension> {
        cm(EmuDimension.LENGTH, "centimetre", exactly(0.01)),
        g(EmuDimension.MASS, "gram", exactly(0.001)),
        s(EmuDimension.TIME, "second", exactly(1d)),
        K(EmuDimension.TEMPERATURE, "kelvin", exactly(1d)),
        mol(EmuDimension.AMOUNT, "mole", exactly(1d)),
        cd(EmuDimension.INTENSITY, "candela", exactly(1d));

        @Getter
        private final EmuDimension dimension;
        @Getter
        private final String description;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<EmuDimension> getSystem() {
            return INSTANCE;
        }
    }

    /**
     * Abampere (biot): {@code g^½·cm^½·s^-1}, 10 A.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Abampere">Abampere</a>
     */
    public static final DerivedUnit<SIDimension> abA = new DerivedUnit<SIDimension>("abA", "abampere",
        UnitExponent.of(EmuUnit.g, Fraction.of(1, 2)),
        UnitExponent.of(EmuUnit.cm, Fraction.of(1, 2)),
        UnitExponent.of(EmuUnit.s, -1));

    /**
     * The unit of force, as in {@link CGS}. Mechanics is the same in this system.
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> dyne = CGS.dyne;

    /**
     * The unit of energy, as in {@link CGS}.
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> erg = CGS.erg;
}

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
package org.meeuw.physics.gaussian;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.si.SIDimension;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Gaussian CGS: centimetre, gram, second, but with ε₀ dimensionless (4πε₀ = 1), so that electric charge is
 * expressed as {@code g^½·cm^3/2·s^-1} (the statcoulomb). This system has only 6 base units, so it cannot span the
 * full 7-dimensional physical space on its own. Instead, the electric current dimension is substituted by
 * {@code M^½·L^3/2·T^-2}, see {@link #forPhysicalDimensions(DimensionalAnalysis)}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Gaussian_units">Gaussian units</a>
 * @see <a href="https://en.wikipedia.org/wiki/Centimetre%E2%80%93gram%E2%80%93second_system_of_units#Alternative_derivations_of_CGS_units_in_electromagnetism">CGS electromagnetic units</a>
 * @since 1.0
 */
public final class GaussianUnits implements SystemOfMeasurements<GaussianDimension> {

    public static final GaussianUnits INSTANCE = new GaussianUnits();

    private static final Description DESCRIPTION = Description.of(
        "The Gaussian CGS system for electromagnetism, in which ε₀ is dimensionless. It has no independent current dimension.",
        new Link("Gaussian units", "https://en.wikipedia.org/wiki/Gaussian_units"),
        new Link("CGS electromagnetic units", "https://en.wikipedia.org/wiki/Centimetre%E2%80%93gram%E2%80%93second_system_of_units#Alternative_derivations_of_CGS_units_in_electromagnetism")
    );

    @Override
    public String getName() {
        return "Gaussian";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private GaussianUnits() {
    }

    @Override
    public Class<GaussianDimension> getDimensionType() {
        return GaussianDimension.class;
    }

    @Override
    @NonNull
    public GaussianUnit forDimension(GaussianDimension dimension) {
        return GaussianUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<GaussianUnit> getBaseUnits() {
        return Arrays.asList(GaussianUnit.values());
    }

    /**
     * Projects the physical dimensions onto the Gaussian ones: the current exponent <em>e</em> is traded for
     * {@code M^(e/2)·L^(3e/2)·T^(-2e)}, which is the same dimension if ε₀ (dimension {@code A²s⁴kg⁻¹m⁻³}) is dimensionless.
     * The remaining six exponents are the coordinates in the Gaussian base units.
     */
    @Override
    public Units forPhysicalDimensions(DimensionalAnalysis<SIDimension> dimensionalAnalysis) {
        Fraction[] p = dimensionalAnalysis.getPhysicalDimensions().getExponents();
        Fraction current = p[ReducedDimension.CURRENT];
        Fraction half = current.dividedBy(Fraction.of(2));
        Fraction[] exponents = new Fraction[GaussianDimension.values().length];
        exponents[GaussianDimension.LENGTH.ordinal()] = p[0].plus(half.times(3));
        exponents[GaussianDimension.MASS.ordinal()] = p[1].plus(half);
        exponents[GaussianDimension.TIME.ordinal()] = p[2].minus(half.times(4));
        exponents[GaussianDimension.TEMPERATURE.ordinal()] = p[4];
        exponents[GaussianDimension.AMOUNT.ordinal()] = p[5];
        exponents[GaussianDimension.INTENSITY.ordinal()] = p[6];
        Units result = forDimensions(new DimensionalAnalysis<>(exponents, GaussianDimension.class));
        if (Arrays.stream(exponents).allMatch(Fraction::isZero)) {
            // dimensionless numbers (like ε₀) must still know they were expressed in Gaussian units
            return DerivedUnit.builder()
                .siFactor(result.getSIFactor())
                .name("")
                .exponents(DimensionalAnalysis.zeros(SIDimension.values().length))
                .reduction(ReducedDimension.Convention.PERMITTIVITY)
                .build();
        }
        return result;
    }

    @RequiredArgsConstructor
    public enum GaussianUnit implements BaseUnit<GaussianDimension> {
        cm(GaussianDimension.LENGTH, "centimetre", exactly(0.01)),
        g(GaussianDimension.MASS, "gram", exactly(0.001)),
        s(GaussianDimension.TIME, "second", exactly(1d)),
        K(GaussianDimension.TEMPERATURE, "kelvin", exactly(1d)),
        mol(GaussianDimension.AMOUNT, "mole", exactly(1d)),
        cd(GaussianDimension.INTENSITY, "candela", exactly(1d));

        @Getter
        private final GaussianDimension dimension;
        @Getter
        private final String description;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<GaussianDimension> getSystem() {
            return INSTANCE;
        }
    }

    /**
     * Statcoulomb (franklin): {@code g^½·cm^3/2·s^-1}. The only Gaussian unit with fractional exponents.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Statcoulomb">Statcoulomb</a>
     */
    public static final DerivedUnit<SIDimension> statC = new DerivedUnit<SIDimension>("statC", "statcoulomb",
        UnitExponent.of(GaussianUnit.g, Fraction.of(1, 2)),
        UnitExponent.of(GaussianUnit.cm, Fraction.of(3, 2)),
        UnitExponent.of(GaussianUnit.s, -1));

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

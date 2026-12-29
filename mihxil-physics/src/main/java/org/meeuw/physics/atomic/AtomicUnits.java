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
package org.meeuw.physics.atomic;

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
 * Hartree atomic units: the electron mass mₑ, the elementary charge e, the reduced Planck constant ħ and the Coulomb
 * constant 1/(4πε₀) are all 1 (as is k<sub>B</sub>). These constants are the base units, so e.g. a length is
 * expressed as {@code mₑ⁻¹·e⁻²·ħ²·4πε₀}, which is the Bohr radius.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Atomic_units">Atomic units</a>
 * @since 1.0
 */
public final class AtomicUnits implements SystemOfMeasurements<AtomicDimension> {

    public static final AtomicUnits INSTANCE = new AtomicUnits();

    private static final Description DESCRIPTION = Description.of(
        "Hartree atomic units: the electron mass, elementary charge, ħ and 4πε₀ are all 1.",
        JavadocLinks.of(AtomicUnits.class)
    );

    @Override
    public String getName() {
        return "Hartree atomic";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private static final double ME = PhysicalConstant.me.get().doubleValue();
    private static final double E = PhysicalConstant.e.get().doubleValue();
    private static final double HBAR = PhysicalConstant.hbar.get().doubleValue();
    private static final double FOUR_PI_EPSILON0 = 4 * Math.PI * PhysicalConstant.epsilon0.get().doubleValue();
    private static final double KB = PhysicalConstant.kB.get().doubleValue();

    // the Hartree energy mₑe⁴/((4πε₀)²ħ²), as a temperature
    private static final double HARTREE_TEMPERATURE =
        ME * Math.pow(E, 4) / (FOUR_PI_EPSILON0 * FOUR_PI_EPSILON0 * HBAR * HBAR) / KB;

    private AtomicUnits() {
    }

    @Override
    public Class<AtomicDimension> getDimensionType() {
        return AtomicDimension.class;
    }

    @Override
    @NonNull
    public AtomicUnit forDimension(AtomicDimension dimension) {
        return AtomicUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<AtomicUnit> getBaseUnits() {
        return Arrays.asList(AtomicUnit.values());
    }

    @RequiredArgsConstructor
    public enum AtomicUnit implements BaseUnit<AtomicDimension> {
        me(AtomicDimension.MASS, "mₑ", "electron mass", exactly(ME)),
        e(AtomicDimension.CHARGE, "e", "elementary charge", exactly(E)),
        hbar(AtomicDimension.ACTION, "ħ", "reduced Planck constant", exactly(HBAR)),
        k(AtomicDimension.PERMITTIVITY, "4πε₀", "Coulomb constant inverse", exactly(FOUR_PI_EPSILON0)),
        /**
         * The Hartree energy as a temperature, calculated by us from the defining constants of atomic units. Its
         * formula is in the Hartree energy itself, so it is checked against that.
         *
         * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?hr">NIST: Hartree energy</a>
         */
        @Formula(of = "getSIFactor", value = "Eh / kB")
        Th(AtomicDimension.TEMPERATURE, "Tₕ", "Hartree temperature", exactly(HARTREE_TEMPERATURE)),
        mol(AtomicDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(AtomicDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final AtomicDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String descriptionText;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<AtomicDimension> getSystem() {
            return INSTANCE;
        }
    }
}

/*
 *  Copyright 2022 Michiel Meeuwissen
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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Formula;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import static org.meeuw.math.text.TextUtils.subscript;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SIDimension;

import static org.meeuw.physics.si.SIDimension.*;
import static org.meeuw.physics.planck.Planck.PlanckUnit.*;

import org.meeuw.physics.si.SIUnit;

/**
 * @author Michiel Meeuwissen
 * @since 0.6
 */
public class Planck  implements SystemOfMeasurements<SIDimension> {

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    public static final Planck INSTANCE = new Planck();

    @Override
    public String getName() {
        return "Planck";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of("Planck units for length, mass, time, current and temperature, next to the mole and the candela of SI."));
    }

    private Planck() {
    }

    @Override
    @NonNull
    public Unit<SIDimension> forDimension(SIDimension dimension) {
        switch(dimension) {
            case L: return PlanckLength;
            case M: return PlanckMass;
            case T: return PlanckTime;
            case I: return PlanckCurrent;
            case Θ: return PlanckTemperature;
            case N: return SIUnit.mol;
            case J: return SIUnit.cd;
            default:
                throw new IllegalArgumentException();
        }
    }


    public static final String sub = subscript("P");

    /**
     * CODATA doesn't list the Planck charge. This is calculated by us, as {@code e/√α}, with the values of the 2022 adjustment.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?e">NIST: elementary charge</a>
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?alph">NIST: fine-structure constant</a>
     */
    private static RealNumber planckCharge() {
        return uncertain(1.875_546_038_42e-18, 0.000_000_000_14e-18);
    }

    @Override
    public List<PlanckUnit> getBaseUnits() {
        return Arrays.asList(PlanckUnit.values());
    }

    enum PlanckUnit implements BaseUnit<SIDimension> {

        /**
         * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?plkl">NIST: Planck length</a>
         * @see <a href="https://en.wikipedia.org/wiki/Planck_units#History_and_definition">Wikipedia: Planck units, History and definition</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(hbar * G / c^3)")
        PlanckLength(
            L, "ℓ" + sub,
            "Planck length",
            uncertain(1.616_255e-35, 0.000_018e-35)
        ),
        /**
         * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?plkm">NIST: Planck mass</a>
         * @see <a href="https://en.wikipedia.org/wiki/Planck_units#History_and_definition">Wikipedia: Planck units, History and definition</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(hbar * c / G)")
        PlanckMass(
            M, "m" + sub,
            "Planck mass",
            uncertain(2.176_434e-8, 0.000_024e-8)
        ),
        /**
         * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?plkt">NIST: Planck time</a>
         * @see <a href="https://en.wikipedia.org/wiki/Planck_units#History_and_definition">Wikipedia: Planck units, History and definition</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(hbar * G / c^5)")
        PlanckTime(
            T, "t" + sub,
            "Planck time",
            uncertain(5.391_247e-44, 0.000_060e-44)
        ),
        /**
         * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?plktmp">NIST: Planck temperature</a>
         * @see <a href="https://en.wikipedia.org/wiki/Planck_units#History_and_definition">Wikipedia: Planck units, History and definition</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(hbar * c^5 / (G * kB^2))")
        PlanckTemperature(
            Θ, "T" + sub,
            "Planck temperature",
            uncertain(1.416_784e32, 0.000_016e32)
        ),
        /**
         * The Planck charge divided by the {@link #PlanckTime}. CODATA lists neither the Planck charge nor the Planck
         * current, so this is calculated by us. Its formula is that of the Planck charge, {@code √(4π ε₀ ħ c)}, divided by
         * that of the Planck time.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Planck_units#History_and_definition">Wikipedia: Planck units, History and definition</a>
         */
        @Formula(of = "getSIFactor", value = "sqrt(4 * pi * epsilon0 * hbar * c) / sqrt(hbar * G / c^5)")
        PlanckCurrent(
            I, "I" + sub,
            "Planck current",
            planckCharge().dividedBy(uncertain(5.391_247e-44, 0.000_060e-44))
        );

        @Getter
        private final SIDimension dimension;

        @Getter
        private final RealNumber SIFactor;

        @Getter
        private final String symbol;

        @Getter
        private final String descriptionText;

        PlanckUnit(SIDimension dimension, String symbol, String description, RealNumber siFactor) {
            this.dimension = dimension;
            this.symbol = symbol;
            this.descriptionText = description;
            this.SIFactor = siFactor;
        }

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return Planck.INSTANCE;
        }
    }

    /**
     * The elementary charge in Planck units. It is the Planck charge that is 1, the elementary charge is the square root of the
     * fine-structure constant.
     */
    public static final PhysicalConstant e = new PhysicalConstant(
        "e",
        PhysicalConstant.e.get().dividedBy(planckCharge()),
        PlanckCurrent.times(PlanckTime),
        "Elementary charge"
    );

    /**
     * Light speed in Planck units. 1 by definition.
     */
    public static final PhysicalConstant c = new PhysicalConstant(
        "c",
        exactly(1),
        PlanckLength.dividedBy(PlanckTime),
        "c"
    );

    /**
     * Boltzmann constant. 1 by definition.
     */
    public static final PhysicalConstant kB = new PhysicalConstant(
        "k",
        exactly(1),
        PlanckMass.times(PlanckLength.pow(2)).dividedBy(PlanckTime.pow(2)).dividedBy(PlanckTemperature),
        "Boltzmann constant"
    );

}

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

import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;
import org.meeuw.physics.ReducedDimension;

/**
 * Coordinates of the electromagnetic CGS dimension system. Like {@link org.meeuw.physics.gaussian.GaussianDimension}
 * it has six independent dimensions, but here it is μ₀ that is dimensionless, so charge is
 * {@code mass^½·length^½}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Centimetre%E2%80%93gram%E2%80%93second_system_of_units#Definitions_and_conversion_factors_of_CGS_units_in_electromagnetism">CGS electromagnetic units</a>
 * @since 1.0
 */
public enum EmuDimension implements ReducedDimension, DimensionExponent<EmuDimension> {
    LENGTH("length", 1, 0, 0, 0, 0, 0, 0),
    MASS("mass", 0, 1, 0, 0, 0, 0, 0),
    TIME("time", 0, 0, 1, 0, 0, 0, 0),
    TEMPERATURE("temperature", 0, 0, 0, 0, 1, 0, 0),
    AMOUNT("amount", 0, 0, 0, 0, 0, 1, 0),
    INTENSITY("intensity", 0, 0, 0, 0, 0, 0, 1);

    @Getter
    private final String name;
    private final Fraction[] physicalExponents;

    EmuDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = Dimension.fractions(physicalExponents);
    }

    @Override
    public EmuDimension getDimension() {
        return this;
    }

    @Override
    public Fraction getExponent() {
        return Fraction.ONE;
    }

    @Override
    public Convention getConvention() {
        return Convention.PERMEABILITY;
    }

    @Override
    public Fraction[] getPhysicalExponents() {
        return physicalExponents.clone();
    }
}

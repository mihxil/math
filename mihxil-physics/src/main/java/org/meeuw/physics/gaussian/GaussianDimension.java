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

import org.meeuw.physics.*;

/**
 * Coordinates of the Gaussian CGS dimension system. It has only six independent dimensions: there is no dimension for
 * electric current, because ε₀ is dimensionless. Charge is {@code mass^½·length^3/2·time^-1}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Gaussian_units">Gaussian units</a>
 * @since 1.0
 */
public enum GaussianDimension implements ReducedDimension, DimensionExponent<GaussianDimension> {
    LENGTH("length", 1, 0, 0, 0, 0, 0, 0),
    MASS("mass", 0, 1, 0, 0, 0, 0, 0),
    TIME("time", 0, 0, 1, 0, 0, 0, 0),
    TEMPERATURE("temperature", 0, 0, 0, 0, 1, 0, 0),
    AMOUNT("amount", 0, 0, 0, 0, 0, 1, 0),
    INTENSITY("intensity", 0, 0, 0, 0, 0, 0, 1);

    @Getter
    private final String name;
    private final Fraction[] physicalExponents;

    GaussianDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = Dimension.fractions(physicalExponents);
    }

    @Override
    public GaussianDimension getDimension() {
        return this;
    }

    @Override
    public Fraction getExponent() {
        return Fraction.ONE;
    }

    @Override
    public Convention getConvention() {
        return Convention.PERMITTIVITY;
    }

    @Override
    public Fraction[] getPhysicalExponents() {
        return physicalExponents.clone();
    }
}

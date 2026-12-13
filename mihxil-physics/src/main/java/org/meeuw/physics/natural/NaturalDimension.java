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

import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * Coordinates of the natural (particle physics) dimension system. Since ħ = c = k<sub>B</sub> = ε₀ = 1, length, time,
 * mass, temperature and electric current are all powers of one dimension: energy. Only amount of substance and
 * luminous intensity are independent.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Natural_units#Particle_physics_and_cosmology">Natural units</a>
 * @since 1.0
 */
public enum NaturalDimension implements Dimension, DimensionExponent<NaturalDimension> {
    ENERGY("energy", 2, 1, -2, 0, 0, 0, 0),
    AMOUNT("amount", 0, 0, 0, 0, 0, 1, 0),
    INTENSITY("intensity", 0, 0, 0, 0, 0, 0, 1);

    @Getter
    private final String name;
    private final Fraction[] physicalExponents;

    NaturalDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = Dimension.fractions(physicalExponents);
    }

    @Override
    public NaturalDimension getDimension() {
        return this;
    }

    @Override
    public Fraction getExponent() {
        return Fraction.ONE;
    }

    @Override
    public Fraction[] getPhysicalExponents() {
        return physicalExponents.clone();
    }
}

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

import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * Coordinates of the Stoney dimension system. Its axes are the dimensions of the constants that are set to 1: speed
 * (c), gravitation (G), charge (e) and permittivity (4πε₀), plus temperature (via k<sub>B</sub>), amount and luminous
 * intensity.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Stoney_units">Stoney units</a>
 * @since 1.0
 */
public enum StoneyDimension implements Dimension, DimensionExponent<StoneyDimension> {
    SPEED("speed", 1, 0, -1, 0, 0, 0, 0),
    GRAVITATION("gravitation", 3, -1, -2, 0, 0, 0, 0),
    CHARGE("charge", 0, 0, 1, 1, 0, 0, 0),
    PERMITTIVITY("permittivity", -3, -1, 4, 2, 0, 0, 0),
    TEMPERATURE("temperature", 0, 0, 0, 0, 1, 0, 0),
    AMOUNT("amount", 0, 0, 0, 0, 0, 1, 0),
    INTENSITY("intensity", 0, 0, 0, 0, 0, 0, 1);

    @Getter
    private final String name;
    private final Fraction[] physicalExponents;

    StoneyDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = Dimension.fractions(physicalExponents);
    }

    @Override
    public StoneyDimension getDimension() {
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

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
package org.meeuw.physics.sevenc;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * Coordinates of the independent 7C dimension system.
 * @since 1.0
 */
public enum SevenCDimension implements Dimension, DimensionExponent<SevenCDimension> {
    SPEED("speed", 1, 0, -1, 0, 0, 0, 0),
    ENERGY("energy", 2, 1, -2, 0, 0, 0, 0),
    FREQUENCY("frequency", 0, 0, -1, 0, 0, 0, 0),
    CHARGE("charge", 0, 0, 1, 1, 0, 0, 0),
    TEMPERATURE("temperature"),
    AMOUNT("amount"),
    INTENSITY("intensity");

    private final String name;
    private final Fraction[] physicalExponents;

    SevenCDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = physicalExponents.length == 0
            ? Dimension.super.getPhysicalExponents()
            : Dimension.fractions(physicalExponents);
    }

    public String getName() {
        return name;
    }

    @Override
    public SevenCDimension getDimension() {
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

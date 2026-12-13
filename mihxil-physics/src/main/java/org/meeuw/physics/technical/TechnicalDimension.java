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
package org.meeuw.physics.technical;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * Coordinates of the technical (gravitational) dimension system, in which <em>force</em> is a base dimension and
 * mass is derived from it (mass = force·time²/length).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Metric_system#Gravitational_systems">Gravitational metric systems</a>
 * @since 1.0
 */
public enum TechnicalDimension implements Dimension, DimensionExponent<TechnicalDimension> {
    LENGTH("length", 1, 0, 0, 0, 0, 0, 0),
    FORCE("force", 1, 1, -2, 0, 0, 0, 0),
    TIME("time", 0, 0, 1, 0, 0, 0, 0),
    CURRENT("current", 0, 0, 0, 1, 0, 0, 0),
    TEMPERATURE("temperature", 0, 0, 0, 0, 1, 0, 0),
    AMOUNT("amount", 0, 0, 0, 0, 0, 1, 0),
    INTENSITY("intensity", 0, 0, 0, 0, 0, 0, 1);

    private final String name;
    private final Fraction[] physicalExponents;

    TechnicalDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = Dimension.fractions(physicalExponents);
    }

    public String getName() {
        return name;
    }

    @Override
    public TechnicalDimension getDimension() {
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

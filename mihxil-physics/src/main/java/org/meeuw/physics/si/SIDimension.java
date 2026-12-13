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
package org.meeuw.physics.si;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import lombok.Getter;
import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * The seven SI dimensions.
 * @since 1.0
 */
public enum SIDimension implements Dimension, DimensionExponent<SIDimension> {
    L("length"),
    M("mass"),
    T("time"),
    I("electric current"),
    Θ("thermodynamic temperature"),
    N("amount of substance"),
    J("luminous intensity");

    public static final SIDimension TH = Θ;
    public static final int NUMBER = values().length;

    @Getter
    private final String name;

    SIDimension(String name) {
        this.name = name;
    }

    @Override
    public SIDimension getDimension() {
        return this;
    }

    @Override
    public Fraction getExponent() {
        return Fraction.ONE;
    }

    @Override
    public String toString() {
        return this == Θ ? "Θ" : name();
    }
}

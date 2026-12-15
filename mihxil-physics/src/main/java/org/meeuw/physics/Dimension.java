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
package org.meeuw.physics;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import java.util.Arrays;

import org.meeuw.physics.si.SIDimension;

/**
 * A coordinate in a dimension system.
 *
 * <p>Concrete systems define their own enum implementing this interface. The
 * ordinal is used as the coordinate in a dimensional-analysis vector.</p>
 */
public interface Dimension {

    int ordinal();

    /**
     * A human-readable name for this dimension, e.g. {@code electric current}.
     * @since 1.1
     */
    default String getName() {
        return toString();
    }

    /**
     * The vector of canonical physical dimensions represented by one unit of
     * this coordinate. The default is one canonical axis per coordinate.
     */
    default Fraction[] getPhysicalExponents() {
        Fraction[] result = new Fraction[SIDimension.values().length];
        Arrays.fill(result, Fraction.ZERO);
        result[ordinal()] = Fraction.ONE;
        return result;
    }

    /**
     * Helper for implementations that define their vector with integers.
     */
    static Fraction[] fractions(int... exponents) {
        return Arrays.stream(exponents).mapToObj(Fraction::of).toArray(Fraction[]::new);
    }
}

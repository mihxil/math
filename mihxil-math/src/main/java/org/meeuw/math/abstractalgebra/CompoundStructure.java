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
package org.meeuw.math.abstractalgebra;

/**
 * An algebraic structure of which the elements are built from elements of another structure. E.g. complex numbers and quaternions consist of real numbers
 * (or some other {@link ScalarField}), matrices and vectors of their entries, polynomials of their coefficients.
 *
 * @param <ES> the type of the structure of the building blocks
 * @since 0.24
 */
public interface CompoundStructure<ES extends AlgebraicStructure<?>> {

    /**
     * @return the structure of which the elements are the building blocks of the elements of this structure
     */
    ES getElementStructure();

    /**
     * Whether every element consists of a fixed number of elements of the {@link #getElementStructure() element structure} (e.g. 2 for complex numbers, 4 for quaternions).
     * This is not the case for e.g. polynomials, which can have any number of coefficients.
     */
    default boolean isFiniteDimensional() {
        return true;
    }
}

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

import org.meeuw.math.NonAlgebraic;
import org.meeuw.math.exceptions.IllegalSqrtException;

/**
 * An element of which the square root can be taken exactly, in its own structure, if it is there: like {@code 9/4} in
 * the rational numbers, of which it is {@code 3/2}, or {@code 3 + 2√2} in
 * {@link org.meeuw.math.abstractalgebra.ScalarField fields} with square roots, of which it is {@code 1 + √2}.
 * <p>
 * The square root of {@link org.meeuw.math.numbers.TranscendentalFunctionsNumber#sqrt() sqrt()} is in another, complete,
 * structure, and only approximated there.
 *
 * @param <E> the type of the element itself
 * @since 1.1
 */
public interface ExactSquareRootElement<E extends ExactSquareRootElement<E>> {

    /**
     * The non-negative square root, exactly.
     *
     * @throws IllegalSqrtException if it is negative, or if its square root is not in the structure
     */
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value = "Only for elements of which the square root is in the structure")
    E exactSqrt() throws IllegalSqrtException;

    /**
     * The non-negative square root of any element, exactly, in its own structure, if it is an
     * {@link ExactSquareRootElement}. Useful in code that is generic in the type of the elements.
     *
     * @throws IllegalSqrtException if it is negative, if its square root is not in the structure, or if it is not an
     *         {@link ExactSquareRootElement}
     */
    @SuppressWarnings("unchecked")
    static <E extends AlgebraicElement<E>> E exactSqrt(E e) throws IllegalSqrtException {
        if (e instanceof ExactSquareRootElement<?> exact) {
            return (E) exact.exactSqrt();
        }
        throw new IllegalSqrtException("There are no exact square roots in " + e.getStructure(), e.toString());
    }
}

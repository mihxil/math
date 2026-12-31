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
 * An element of which also other roots than the {@link #exactSqrt() square root} can be taken exactly, in its own
 * structure, if they are there: like {@code ∛2} of {@code 2} in the algebraic numbers.
 *
 * @param <E> the type of the element itself
 * @see <a href="https://en.wikipedia.org/wiki/Nth_root">Wikipedia: nth root</a>
 * @since 1.1
 */
public interface ExactRootElement<E extends ExactRootElement<E>> extends ExactSquareRootElement<E> {

    /**
     * The principal {@code n}-th root, exactly: of a positive real number the positive real one.
     *
     * @param n the index of the root, at least {@code 1}
     * @throws IllegalSqrtException if the root is not in the structure, or can't be calculated
     */
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value = "Only for elements of which the root is in the structure")
    E exactRoot(int n) throws IllegalSqrtException;
}

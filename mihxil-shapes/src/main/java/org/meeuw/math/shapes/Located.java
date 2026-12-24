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
package org.meeuw.math.shapes;

import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;

/**
 * A {@link Shape} placed somewhere: a shape itself has only a size and a form, and is defined around its own origin.
 * Placed, it is also turned, and moved to a location. Together, those are a rigid motion, which changes nothing of
 * the shape itself, like its area or its volume, but does change things like the rectangle around it, with its sides
 * parallel to the axes.
 *
 * @param <F> the type of the coordinates of the location
 * @param <C> the completion of that type
 * @param <S> the type of the shape
 * @since 1.1
 */
public interface Located<
    F extends ScalarFieldElement<F, C>,
    C extends CompleteScalarFieldElement<C>,
    S extends Shape<F, C, ?, ?>> {

    /**
     * The shape itself, around its own origin, not turned.
     */
    S shape();

    /**
     * Where the shape is placed, and how it is turned, like {@code turned 30° at (1,2)}, or an empty string if it is at
     * the origin and not turned. The {@code toString()} is the shape, followed by this.
     *
     * @since 1.1
     */
    String placementString();

    /**
     * What there is to know about the shape as it is placed: by default, that of the {@link #shape()} itself.
     */
    default Stream<Info> info() {
        return shape().info();
    }
}

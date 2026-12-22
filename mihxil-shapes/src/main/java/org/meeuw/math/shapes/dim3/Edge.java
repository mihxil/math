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
package org.meeuw.math.shapes.dim3;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

import static java.util.Objects.requireNonNull;

/**
 * An edge of a {@link Polyhedron}: the line segment between two of its vertices.
 *
 * @param from one end
 * @param to   the other end
 * @since 1.1
 */
public record Edge<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>(FieldVector3<E, C> from, FieldVector3<E, C> to) {

    public Edge {
        requireNonNull(from, "from must not be null");
        requireNonNull(to, "to must not be null");
    }

    /**
     * @return the vector from {@link #from()} to {@link #to()}
     */
    public FieldVector3<E, C> asVector() {
        return to.minus(from);
    }

    /**
     * @return the length of the edge
     */
    public C length() {
        return asVector().abs();
    }

    public Edge<C, C> complete() {
        return new Edge<>(from.complete(), to.complete());
    }
}

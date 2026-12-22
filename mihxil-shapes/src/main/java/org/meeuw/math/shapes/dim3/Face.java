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

import java.util.List;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

import static java.util.Objects.requireNonNull;

/**
 * A face of a {@link Polyhedron}: a flat polygon in space.
 *
 * @param vertices the vertices, in order around the face: counterclockwise as seen from outside the polyhedron
 * @param normal   a vector perpendicular to the face, pointing outwards. Its length is not specified.
 * @since 1.1
 */
public record Face<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>(List<FieldVector3<E, C>> vertices, FieldVector3<E, C> normal) {

    public Face {
        vertices = List.copyOf(requireNonNull(vertices, "vertices must not be null"));
        requireNonNull(normal, "normal must not be null");
        if (vertices.size() < 3) {
            throw new IllegalArgumentException("A face needs at least 3 vertices, not " + vertices.size());
        }
    }
}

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
package org.meeuw.math.svg.dim3;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.shapes.dim3.projection.Projection;

/**
 * A group drawing a solid at some place, that {@link SVGSolidsDocument} draws from far to near, and that can hide other
 * solids.
 *
 * @since 1.1
 */
interface SVGSolidGroup<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> extends SVG3DGroup<E, C> {

    /**
     * How far the solid is from the viewer, to draw the farther ones first.
     */
    double distance(Projection<C, C> projection);

    /**
     * How the solid hides what is behind it, or {@code null} if it doesn't (for example because it turns).
     */
    Occluder occluder(Projection<C, C> projection);
}

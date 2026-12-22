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

import lombok.EqualsAndHashCode;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;

import static org.meeuw.math.abstractalgebra.dim3.FieldVector3.origin;

/**
 * Solids only have a size, and are defined at the origin. By combining a solid with a location, it can be anywhere in
 * space. This is the three-dimensional counterpart of {@link org.meeuw.math.shapes.dim2.LocatedFigure}.
 *
 * @since 1.1
 */
@EqualsAndHashCode
public class LocatedSolid<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>, S extends Solid<F, C>> {

    private final S shape;
    private final FieldVector3<F, C> location;

    public LocatedSolid(S shape, FieldVector3<F, C> location) {
        this.shape = shape;
        this.location = location;
    }

    public static <
        F extends ScalarFieldElement<F, C>,
        C extends CompleteScalarFieldElement<C>,
        S extends Solid<F, C>> LocatedSolid<F, C, S> atOrigin(S shape) {
        return new LocatedSolid<>(shape, origin(shape.field()));
    }

    public S shape() {
        return shape;
    }

    public FieldVector3<F, C> location() {
        return location;
    }

    @SuppressWarnings("unchecked")
    public <S2 extends Solid<C, C>> LocatedSolid<C, C, S2> complete() {
        S2 complete = (S2) shape().complete();
        return new LocatedSolid<>(complete, location.complete());
    }

    public String parametersString() {
        return shape.parametersString() + "," + location;
    }

    @Override
    public String toString() {
        return shape() + (location.isZero() ? "" : (" at " + location()));
    }
}

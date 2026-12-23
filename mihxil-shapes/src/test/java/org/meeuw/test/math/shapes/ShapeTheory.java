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
package org.meeuw.test.math.shapes;

import java.util.Optional;

import org.meeuw.math.Formulas;
import org.meeuw.math.shapes.Shape;
import org.meeuw.theories.FormulaTheory;

/**
 * Properties of every {@link Shape}. Like that all its {@link org.meeuw.math.Formula formulas} hold, also those the
 * shape has elsewhere than on its methods, like a {@link org.meeuw.math.shapes.dim3.PlatonicSolid} on its type.
 *
 * @since 1.1
 */
public interface ShapeTheory<S extends Shape<?, ?, ?, ?>> extends FormulaTheory<S> {

    @Override
    default Optional<String> formula(S shape, String method) {
        return shape.formula(method).map(Formulas.Known::formula);
    }
}

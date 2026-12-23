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
package org.meeuw.math;

import java.util.Optional;
import java.util.ServiceLoader;
import java.util.function.Function;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;

/**
 * Evaluates {@link Formula formulas}. A service: {@code mihxil-math-parser} provides one, which can be found with
 * {@link #get()} if it is there. So code that doesn't depend on the parser, like theories, can still evaluate
 * formulas.
 *
 * @since 1.1
 */
public interface FormulaEvaluator {

    /**
     * Evaluates the formula in the field.
     *
     * @param values the values of the names in it; names without one may be constants of the field, like {@code pi}
     * @throws IllegalArgumentException if it can't be parsed, or a name is unknown
     */
    <E extends AlgebraicElement<E>> E evaluate(String formula, AlgebraicStructure<E> field, Function<String, Optional<E>> values);

    /**
     * The evaluator that is available, if one is.
     */
    static Optional<FormulaEvaluator> get() {
        return ServiceLoader.load(FormulaEvaluator.class).findFirst();
    }
}

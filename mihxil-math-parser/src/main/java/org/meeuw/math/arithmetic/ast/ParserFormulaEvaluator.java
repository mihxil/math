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
package org.meeuw.math.arithmetic.ast;

import java.util.Optional;
import java.util.function.Function;

import org.meeuw.math.FormulaEvaluator;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;

/**
 * Evaluates {@link org.meeuw.math.Formula formulas} with the infix parser: see {@link AST#formula(String,
 * AlgebraicStructure, Function)}.
 *
 * @since 1.1
 */
public class ParserFormulaEvaluator implements FormulaEvaluator {

    @Override
    public <E extends AlgebraicElement<E>> E evaluate(String formula, AlgebraicStructure<E> field, Function<String, Optional<E>> values) {
        return AST.formula(formula, field, values).eval();
    }
}

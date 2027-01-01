/*
 *  Copyright 2027 Michiel Meeuwissen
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

import java.util.function.UnaryOperator;

import org.meeuw.math.abstractalgebra.AlgebraicElement;

/**
 * An equation of two expressions, like {@code x^2 = 5}. It is not an {@link Expression} itself, as it has no value in
 * the structure of its sides. The infix parser reads it with {@link AST#equation(String, org.meeuw.math.abstractalgebra.AlgebraicStructure)},
 * and {@link ExpressionFormatter} writes it.
 *
 * @param left  the left-hand side
 * @param right the right-hand side
 * @since 1.1
 */
public record Equation<E extends AlgebraicElement<E>>(Expression<E> left, Expression<E> right) {

    /**
     * The equation with both sides changed in the same way, like simplified.
     */
    public Equation<E> map(UnaryOperator<Expression<E>> function) {
        return new Equation<>(function.apply(left), function.apply(right));
    }

    @Override
    public String toString() {
        return ExpressionFormatter.format(this, ExpressionFormatter.Style.UNICODE);
    }
}

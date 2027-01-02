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

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.operators.SpecialFunction;

/**
 * A branch of the Lambert W function applied to an expression, like {@code ProductLog[k, z]} of Mathematica, and written
 * as {@code Wₖ(z)}: the {@code w} of branch {@code k} with {@code w eʷ = z}. Its real branches are also
 * {@link SpecialFunction#LAMBERTW} and {@link SpecialFunction#LAMBERTWM1}, but its branch is an expression too, like an
 * integer variable {@code n}, so that {@code x eˣ = 1} has the complex solutions {@code x = Wₙ(1)}, for every integer
 * {@code n}. Its values are calculated with {@link SpecialFunction#lambertW(long, double, double)}.
 * <p>
 * This can't be {@link #eval() evaluated}, as its values are complex numbers, which the structure of its argument may
 * not have.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/ProductLog.html">Wolfram Language: ProductLog</a>
 * @see <a href="https://en.wikipedia.org/wiki/Lambert_W_function">Wikipedia: Lambert W function</a>
 * @since 1.1
 */
@Getter
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ProductLog<E extends AlgebraicElement<E>> extends AbstractExpression<E> {

    /**
     * The branch, an integer, or an expression of which the value is one
     */
    private final Expression<E> branch;
    private final Expression<E> argument;

    /**
     * @throws UnsupportedOperationException as its value may not be in the structure of its argument
     */
    @Override
    public E eval() {
        throw new UnsupportedOperationException("Can't evaluate " + ExpressionFormatter.unicode(this));
    }

    @Override
    public int compareTo(Expression<E> o) {
        return toString().compareTo(o.toString());
    }

    @Override
    public String toString() {
        return "(productlog:" + branch + ": " + argument + ")";
    }
}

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

import org.meeuw.math.abstractalgebra.AlgebraicElement;

/**
 * A root of a polynomial, by its number, like {@code Root} of Mathematica: {@code Root[α⁵ - α - 1, 1]} is the first root
 * of {@code α⁵ - α - 1}, in which {@code α} is the {@link #getRoot() root} variable. Its real roots come first, from
 * small to large, as in Mathematica, and then the others, in pairs of complex conjugates, by their real parts, and
 * then by their imaginary parts, which is our choice.
 * The roots of polynomials of which they can't be written with radicals, like those of {@code x⁵ - x - 1}, can be
 * written with it.
 * <p>
 * The infix parser reads it as it is written, like {@code Root[α^5 - α - 1, 1]}: its root is the one name in the
 * polynomial that is not a constant, and its number is an integer.
 * <p>
 * This can't be {@link #eval() evaluated}, as that needs the roots. Extensions of it may.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/Root.html">Wolfram Language: Root</a>
 * @since 1.1
 */
@Getter
@EqualsAndHashCode(callSuper = true)
public class Root<E extends AlgebraicElement<E>> extends AbstractExpression<E> {

    private final Variable<E> root;
    private final Expression<E> polynomial;
    private final int index;

    /**
     * @param root       the variable of the root, in the polynomial
     * @param polynomial a polynomial in {@code root}
     * @param index      which of its roots, counted from {@code 1}
     */
    public Root(Variable<E> root, Expression<E> polynomial, int index) {
        if (index < 1) {
            throw new IllegalArgumentException("The roots are counted from 1, not " + index);
        }
        this.root = root;
        this.polynomial = polynomial;
        this.index = index;
    }

    /**
     * @throws UnsupportedOperationException as the roots of the polynomial aren't known here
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
        return "(root:" + root + ": " + polynomial + ": " + index + ")";
    }
}

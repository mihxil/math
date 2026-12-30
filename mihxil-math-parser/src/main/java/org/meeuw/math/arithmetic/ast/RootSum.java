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

import lombok.EqualsAndHashCode;
import lombok.Getter;

import org.meeuw.math.abstractalgebra.AlgebraicElement;

/**
 * The sum of an expression over the roots of a polynomial: of {@code summand(α)}, for every (complex) root {@code α} of
 * {@code polynomial(α)}, in which {@code α} is the {@link #getRoot() root} variable, like {@code RootSum} of
 * Mathematica. Integrals of quotients of polynomials can be written with it, also if the roots of their denominators
 * can't be written with radicals, like those of {@code x³ + x + 1}: {@code ∫ 1 / (x³ + x + 1) = Σ ln(x - α) / (3 α² + 1)}.
 * <p>
 * The infix parser reads it as it is written, like {@code RootSum[α^3 + α + 1, ln(x - α) / (3 * α^2 + 1)]}: its root is
 * the one name in the polynomial that is not a constant. In the summand, that name is the root, also if it is that of a
 * variable outside it, or of the root of a sum around it.
 * <p>
 * This can't be {@link #eval() evaluated}, as that needs the roots. Extensions of it may.
 *
 * @see <a href="https://reference.wolfram.com/language/ref/RootSum.html">Wolfram Language: RootSum</a>
 * @since 1.1
 */
@Getter
@EqualsAndHashCode(callSuper = true)
public class RootSum<E extends AlgebraicElement<E>> extends AbstractExpression<E> {

    private final Variable<E> root;
    private final Expression<E> polynomial;
    private final Expression<E> summand;

    /**
     * @param root       the variable of the root, in the polynomial, and in the summand
     * @param polynomial a polynomial in {@code root}
     * @param summand    what is summed for each of its roots
     */
    public RootSum(Variable<E> root, Expression<E> polynomial, Expression<E> summand) {
        this.root = root;
        this.polynomial = polynomial;
        this.summand = summand;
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
        return "(rootsum:" + root + ": " + polynomial + ": " + summand + ")";
    }
}

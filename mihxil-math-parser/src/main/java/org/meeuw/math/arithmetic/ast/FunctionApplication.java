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
import lombok.RequiredArgsConstructor;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.operators.GenericFunction;

/**
 * A {@link GenericFunction function}, like {@code abs}, applied to an expression. Its value must be in the same structure
 * as the value of that expression, which is not so for every function: the absolute value of a complex number is a real
 * number.
 *
 * @since 1.1
 */
@Getter
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class FunctionApplication<E extends AlgebraicElement<E>> extends AbstractExpression<E> {

    private final GenericFunction function;
    private final Expression<E> argument;

    /**
     * @throws IllegalArgumentException if the value of the function is not in the structure of its argument
     */
    @Override
    public E eval() {
        E value = argument.eval();
        Object result = function.apply(value);
        Class<E> elementClass = value.getStructure().getElementClass();
        if (!elementClass.isInstance(result)) {
            throw new IllegalArgumentException(function.stringify(value) + " = " + result + " is not in " + value.getStructure());
        }
        return elementClass.cast(result);
    }

    @Override
    public int compareTo(Expression<E> o) {
        return toString().compareTo(o.toString());
    }

    @Override
    public String toString() {
        return "(function:" + function.stringify(argument.toString()) + ")";
    }
}

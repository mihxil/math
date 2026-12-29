/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.math.abstractalgebra.quaternions;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.FieldIncompleteException;
import org.meeuw.math.numbers.Sizeable;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 * @see org.meeuw.math.abstractalgebra.quaternions
 * @param <E> The type of the 4 {@link ScalarFieldElement}'s {@link #a}, {@link #b}, {@link #c} and {@link #d} that constitute the Quarternion.
 */
@Getter
@EqualsAndHashCode
public class Quaternion<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    implements
    DivisionRingElement<Quaternion<E, C>>,
    Sizeable<E>,
    Serializable,
    WithScalarOperations<Quaternion<E, C>, E> {

    @Serial
    private static final long serialVersionUID = 0L;

    @Symbol("a")
    final E a;
    @Symbol("b")
    final E b;
    @Symbol("c")
    final E c;
    @Symbol("d")
    final E d;

    public Quaternion(E a, E b, E c, E d) {
        this.a = a;
        this.b = b;
        this.c = c;
        this.d = d;
    }

    @Override
    public @NonNull Quaternions<E, C> getStructure() {
        return Quaternions.of(a.getStructure());
    }

    /**
     * Hamilton product
     */
    @Override
    public Quaternion<E, C> times(Quaternion<E, C> multiplier) {
        return new Quaternion<>(
            a.times(multiplier.a).minus(b.times(multiplier.b)).minus(c.times(multiplier.c)).minus(d.times(multiplier.d)),
            a.times(multiplier.b).plus(b.times(multiplier.a)).plus(c.times(multiplier.d)).minus(d.times(multiplier.c)),
            a.times(multiplier.c).minus(b.times(multiplier.d)).plus(c.times(multiplier.a)).plus(d.times(multiplier.b)),
            a.times(multiplier.d).plus(b.times(multiplier.c)).minus(c.times(multiplier.b)).plus(d.times(multiplier.a))
        );
    }

    @Override
    public Quaternion<E, C> times(E multiplier) {
        return new Quaternion<>(
            a.times(multiplier),
            b.times(multiplier),
            c.times(multiplier),
            d.times(multiplier)
        );
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public Quaternion<E, C> dividedBy(Quaternion<E, C> divisor) throws DivisionByZeroException {
        return DivisionRingElement.super.dividedBy(divisor);
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public Quaternion<E, C> dividedBy(E divisor) {
        return new Quaternion<>(
            a.dividedBy(divisor),
            b.dividedBy(divisor),
            c.dividedBy(divisor),
            d.dividedBy(divisor)
        );
    }

    @Override
    public Quaternion<E, C> reciprocal() {
        E divisor = a.sqr().plus(b.sqr()).plus(c.sqr()).plus(d.sqr());
        return new Quaternion<>(
            a.dividedBy(divisor),
            b.negation().dividedBy(divisor),
            c.negation().dividedBy(divisor),
            d.negation().dividedBy(divisor)
        );
    }

    @Override
    public Quaternion<E, C> plus(Quaternion<E, C> summand) {
         return new Quaternion<>(
             a.plus(summand.a),
             b.plus(summand.b),
             c.plus(summand.c),
             d.plus(summand.d)
         );
    }

    @Override
    public Quaternion<E, C> negation() {
        return new Quaternion<>(
            a.negation(),
            b.negation(),
            c.negation(),
            d.negation()
        );
    }

    public Quaternion<E, C> conjugate() {
        return new Quaternion<>(
            a,
            b.negation(),
            c.negation(),
            d.negation()
        );
    }


    /**
     * The norm of the quaternion.
     *
     * @throws FieldIncompleteException if the field of its components is not complete
     * @see <a href="https://en.wikipedia.org/wiki/Quaternion#Conjugation,_the_norm,_and_reciprocal">Wikipedia: Quaternion, Conjugation, the norm, and reciprocal</a>
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    @NonAlgebraic
    @Formula("sqrt(a^2 + b^2 + c^2 + d^2)")
    public E abs() {
        if (getStructure().getElementStructure() instanceof CompleteField) {
            return (E) ((CompleteFieldElement) (a.sqr().plus(b.sqr()).plus(c.sqr()).plus(d.sqr()))).sqrt();
        } else {
            throw new FieldIncompleteException("Field of " + this + " is not complete");
        }
    }


    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();

        if (! a.isZero()) {
            result.append(a);
        }
        append(b, result, 'i');
        append(c, result, 'j');
        append(d, result, 'k');
        if (result.isEmpty()) {
            result.append('0');
        }
        return result.toString();
    }


    protected void append(E value, StringBuilder result, char i) {
        boolean hasValues = !result.isEmpty();
        if (!value.isZero()) {
            if (hasValues) {
                result.append(' ');
            }
            if (value.isNegative()) {
                result.append('-');
            } else {
                if (hasValues) {
                    result.append('+');
                }
            }
            if (hasValues) {
                result.append(' ');
            }
            E abs = value.abs();
            if (! abs.isOne()) {
                result.append(abs);
            }
            result.append(i);
        }
    }

}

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
package org.meeuw.math.abstractalgebra.dim2;

import lombok.Getter;
import lombok.With;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Iterator;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.numbers.Sizeable;
import org.meeuw.math.validation.NotZero;

import static java.math.BigDecimal.ZERO;

/**
 * A 2-dimensional vector on a {@link ScalarField}.
 *
 * @author Michiel Meeuwissen
 * @param <E> type of the both elements of the vector
 * @param <C> type of completion
 */
public class FieldVector2<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    implements
    Sizeable<C>,
    Vector<FieldVector2<E, C>, E>,
    WithScalarOperations<FieldVector2<E, C>, E> {

    @With
    @Getter
    @Symbol("x")
    final E x;
    @With
    @Getter
    @Symbol("y")
    final E y;


    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> FieldVector2<E, C> of(E x, E y) {
        return new FieldVector2<>(x, y);
    }

    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> FieldVector2<E, C> origin(ScalarField<E, C> field) {
        return new FieldVector2<>(field.zero(), field.zero());
    }

    public static FieldVector2<RealNumber, RealNumber> of(double x, double y) {
        return new FieldVector2<>(RealNumber.of(x), RealNumber.of(y));
    }

    public static FieldVector2<BigDecimalElement, BigDecimalElement> of(BigDecimal x, BigDecimal y) {
        return of(new BigDecimalElement(x, ZERO), new BigDecimalElement(y, ZERO));
    }

    public FieldVector2(E x, E y) {
        this.x = x;
        this.y = y;
    }

    public FieldVector2<E, C> times(RingMatrix2<E> matrix2) {
        return of(
            matrix2.values[0][0].times(x).plus(matrix2.values[0][1].times(y)),
            matrix2.values[1][0].times(x).plus(matrix2.values[1][1].times(y))
        );
    }

    @Override
    @NonAlgebraic
    /**
     * The length of the vector.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Norm_(mathematics)#Euclidean_norm">Wikipedia: Norm, Euclidean norm</a>
     */
    @Formula("sqrt(x^2 + y^2)")
    public C abs() {
        E result  = (x.sqr().plus(y.sqr()));
        return result.complete().sqrt();
    }

    @Override
    public FieldVector2<E, C> normalize() {
        return dividedBy(abs().approx( x.getStructure()));
    }


    @Override
    public FieldVector2<E, C> times(E multiplier) {
        return of(x.times(multiplier), y.times(multiplier));
    }

    @Override
    public FieldVector2<E, C> plus(FieldVector2<E, C> summand) {
        return of(
            x.plus(summand.x),
            y.plus(summand.y)
        );
    }

    @Override
    public E dot(FieldVector2<E, C> multiplier) {
        return (x.times(multiplier.x)).plus(y.times(multiplier.y));
    }

    @Override
    public FieldVector2<E, C> negation() {
        return of(x.negation(), y.negation());
    }

    @Override
    public E get(int i) {
        return switch (i) {
            case 0 -> x;
            case 1 -> y;
            default -> throw new ArrayIndexOutOfBoundsException();
        };
    }



    @Override
    public VectorSpace<E, FieldVector2<E, C>> getSpace() {
        return FieldVector2Space.of(x.getStructure());
    }

    @Override
    public FieldVector2<E, C> dividedBy(E divisor) {
        return new FieldVector2<>(x.dividedBy(divisor), y.dividedBy(divisor));
    }

    public FieldVector2<E, C> dividedBy(@NotZero long divisor) {
        return new FieldVector2<>(x.dividedBy(divisor), y.dividedBy(divisor));
    }


    @Override
    @lombok.NonNull
    public Iterator<E> iterator() {
        return Arrays.asList(x, y).iterator();
    }

    @SuppressWarnings("rawtypes")
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        FieldVector2<?, ?> vector3 = (FieldVector2) o;

        return x.equals(vector3.x) &&
            y.equals(vector3.y);
    }

    @Override
    public boolean eq(FieldVector2<E, C> o) {
        if (this == o) return true;

        return x.eq(o.x) &&
            y.eq(o.y);
    }

    @Override
    public int hashCode() {
        int result = x.hashCode();
        result = 31 * result + y.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y  + ")";
    }

    @Override
    public @NonNull AbelianRing<FieldVector2<E, C>> getStructure() {
        return getSpace();
    }

    @Override
    public FieldVector2<E, C> times(FieldVector2<E, C> multiplier) {
        return new FieldVector2<>(x.times(multiplier.x), y.times(multiplier.y));
    }

    public FieldVector2<C, C> complete() {
        return new FieldVector2<>(x.complete(), y.complete());
    }
}

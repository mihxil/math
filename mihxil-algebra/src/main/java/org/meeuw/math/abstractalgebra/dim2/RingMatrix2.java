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
package org.meeuw.math.abstractalgebra.dim2;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.stream.Collectors;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.RingElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.validation.Square;

/**
 * A square 2x2 matrix of elements of some {@link org.meeuw.math.abstractalgebra.Ring}. Unlike {@link Matrix2}, which is backed by primitive {@code double}s, this is generic. These matrices form a (non-commutative) ring themselves.
 * <p>
 * Not all of them are invertible, so there is no {@code reciprocal()}. See {@link org.meeuw.math.abstractalgebra.linear.GeneralLinearGroup} for the invertible ones.
 * The {@link #adjugate()} and {@link #determinant()} are available though, which is all that is needed to invert a matrix if the determinant is invertible.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 * @param <E> the type of the entries
 * @see Matrix2 which is a 2x2 matrix of {@code double}s
 */
public class RingMatrix2<E extends RingElement<E>> implements RingElement<RingMatrix2<E>> {

    @Square(2)
    final E[][] values;

    final RingMatrix2Group<E> structure;

    public static <E extends RingElement<E>> RingMatrix2<E> of(
        E v00, E v01,
        E v10, E v11) {
        return of(RingMatrix2Group.of(v00.getStructure()), v00, v01, v10, v11);
    }

    /**
     * Creates a matrix of {@link RealNumber}s, from {@code double}s
     */
    public static RingMatrix2<RealNumber> of(
        double v00, double v01,
        double v10, double v11) {
        return of(
            RealNumber.of(v00), RealNumber.of(v01),
            RealNumber.of(v10), RealNumber.of(v11)
        );
    }

    static <E extends RingElement<E>> RingMatrix2<E> of(
        RingMatrix2Group<E> structure,
        E v00, E v01,
        E v10, E v11) {
        E[][] values = newValues(structure.getElementStructure().getElementClass());
        values[0][0] = v00;
        values[0][1] = v01;
        values[1][0] = v10;
        values[1][1] = v11;
        return new RingMatrix2<>(structure, values);
    }

    @SuppressWarnings("unchecked")
    private static <E> E[][] newValues(Class<E> clazz) {
        return (E[][]) Array.newInstance(clazz, 2, 2);
    }

    RingMatrix2(RingMatrix2Group<E> structure, @Square(2) E[][] values) {
        this.values = values;
        this.structure = structure;
    }

    @Override
    public @NonNull RingMatrix2Group<E> getStructure() {
        return structure;
    }

    @Override
    public RingMatrix2<E> plus(RingMatrix2<E> summand) {
        return of(structure,
            values[0][0].plus(summand.values[0][0]), values[0][1].plus(summand.values[0][1]),
            values[1][0].plus(summand.values[1][0]), values[1][1].plus(summand.values[1][1])
        );
    }

    @Override
    public RingMatrix2<E> negation() {
        return of(structure,
            values[0][0].negation(), values[0][1].negation(),
            values[1][0].negation(), values[1][1].negation()
        );
    }

    @Override
    public RingMatrix2<E> times(RingMatrix2<E> multiplier) {
        return of(structure,
            dot(0, multiplier, 0), dot(0, multiplier, 1),
            dot(1, multiplier, 0), dot(1, multiplier, 1)
        );
    }

    private E dot(int row, RingMatrix2<E> multiplier, int column) {
        return values[row][0].times(multiplier.values[0][column])
            .plus(values[row][1].times(multiplier.values[1][column]));
    }

    /**
     * Multiplies every entry with a scalar.
     */
    public RingMatrix2<E> times(E scalar) {
        return of(structure,
            values[0][0].times(scalar), values[0][1].times(scalar),
            values[1][0].times(scalar), values[1][1].times(scalar)
        );
    }

    public E determinant() {
        return determinant2x2(values[0][0], values[0][1], values[1][0], values[1][1]);
    }

    /**
     * The determinant of the matrix {@code (a, b), (c, d)}
     */
    public static <E extends RingElement<E>> E determinant2x2(E a, E b, E c, E d) {

        return a.times(d).minus(b.times(c));
    }

    /**
     * The adjugate of this matrix. If the {@link #determinant()} is invertible, then the inverse of this matrix is the adjugate divided by it.
     * @see <a href="https://www.mathsisfun.com/algebra/matrix-inverse-minors-cofactors-adjugate.html">Matrix inverse, minors, cofactors and adjugate</a>
     */
    public RingMatrix2<E> adjugate() {
        return of(structure,
            values[1][1], values[0][1].negation(),
            values[1][0].negation(), values[0][0]
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        @SuppressWarnings("unchecked")
        RingMatrix2<E> that = (RingMatrix2<E>) o;
        return structure.getEquivalence().test(this, that);
    }

    @Override
    public int hashCode() {
        return 0;
    }

    @Override
    public String toString() {
        return "(" + Arrays.stream(values)
            .map(row -> "(" + Arrays.stream(row).map(Object::toString).collect(Collectors.joining(", ")) + ")")
            .collect(Collectors.joining(", ")) + ")";
    }

    @Square(2)
    public E[][] getValues() {
        E[][] result = newValues(structure.getElementStructure().getElementClass());
        for (int i = 0; i < 2; i++) {
            result[i] = values[i].clone();
        }
        return result;
    }
}

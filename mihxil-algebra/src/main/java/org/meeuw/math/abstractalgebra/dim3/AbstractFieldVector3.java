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
package org.meeuw.math.abstractalgebra.dim3;

import lombok.Getter;

import java.util.Arrays;
import java.util.Iterator;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.numbers.Sizeable;
import org.meeuw.math.validation.NotZero;

/**
 * A 3-dimension vector on a {@link ScalarField}.
 *
 * @author Michiel Meeuwissen
 */
public abstract class AbstractFieldVector3<E extends ScalarFieldElement<E,C>, C extends CompleteScalarFieldElement<C>, SELF extends AbstractFieldVector3<E, C, SELF>>
    implements
    Sizeable<C>,
    Vector<SELF, E>,
    WithScalarOperations<SELF, E> {

    @Getter
    @Symbol("x")
    final E x;
    @Getter
    @Symbol("y")
    final E y;
    @Getter
    @Symbol("z")
    final E z;

    public AbstractFieldVector3(E x, E y, E z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    abstract SELF _of(E x, E y, E z);

    public SELF times(FieldMatrix3<E, C> matrix3) {
        return _of(
            matrix3.values[0][0].times(x).plus(matrix3.values[0][1].times(y)).plus(matrix3.values[0][2].times(z)),
            matrix3.values[1][0].times(x).plus(matrix3.values[1][1].times(y)).plus(matrix3.values[1][2].times(z)),
            matrix3.values[2][0].times(x).plus(matrix3.values[2][1].times(y)).plus(matrix3.values[2][2].times(z))
        );
    }

 /*   public FieldVector3<E> times(double multiplier) {

        return of(x.times(multiplier), y.times(multiplier), z.times(multiplier));
    }*/

    /**
     * The coordinates as {@code double}s, {@code {x, y, z}}, e.g. to draw the vector.
     *
     * @since 1.1
     */
    public double[] doubleValues() {
        return new double[]{x.doubleValue(), y.doubleValue(), z.doubleValue()};
    }

    @Override
    @NonAlgebraic
    /**
     * The length of the vector.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Norm_(mathematics)#Euclidean_norm">Wikipedia: Norm, Euclidean norm</a>
     */
    @Formula("sqrt(x^2 + y^2 + z^2)")
    public C abs() {
        C result  = (x.sqr().plus(y.sqr()).plus(z.sqr())).complete();
        return result.sqrt();
    }

    @Override
    public SELF normalize() {
        return dividedBy(abs().approx( getElementStructure()));
    }

    @Override
    public SELF times(E multiplier) {
        return _of(x.times(multiplier), y.times(multiplier), z.times(multiplier));
    }

    @Override
    public SELF plus(SELF summand) {
        return _of(
            x.plus(summand.x),
            y.plus(summand.y),
            z.plus(summand.z)
        );
    }

    @Override
    public E dot(SELF multiplier) {
        return (x.times(multiplier.x)).plus(y.times(multiplier.y)).plus(z.times(multiplier.z));
    }

    /**
     * The cross product: a vector perpendicular to both this one and the other, with the length of the area of the
     * parallelogram they span, and pointing as the right-hand rule says.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Cross_product">Wikipedia: Cross product</a>
     * @since 1.1
     */
    public SELF cross(SELF other) {
        return _of(
            y.times(other.z).minus(z.times(other.y)),
            z.times(other.x).minus(x.times(other.z)),
            x.times(other.y).minus(y.times(other.x))
        );
    }

    @Override
    public SELF negation() {
        return _of(x.negation(), y.negation(), z.negation());
    }

    @Override
    public E get(int i) {
        return switch (i) {
            case 0 -> x;
            case 1 -> y;
            case 2 -> z;
            default -> throw new ArrayIndexOutOfBoundsException();
        };
    }

    @Override
    public SELF dividedBy(E divisor) {
        return _of(x.dividedBy(divisor), y.dividedBy(divisor), z.dividedBy(divisor));
    }


    public SELF dividedBy(@NotZero int divisor) {
        return _of(x.dividedBy(divisor), y.dividedBy(divisor), z.dividedBy(divisor));
    }


    @Override
    @lombok.NonNull
    public Iterator<E> iterator() {
        return Arrays.asList(x, y, z).iterator();
    }

    @SuppressWarnings("unchecked")
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        SELF vector3 = (SELF) o;

        return x.equals(vector3.x) &&
            y.equals(vector3.y) &&
            z.equals(vector3.z);
    }

    @Override
    public boolean eq(SELF o) {
        if (this == o) return true;

        return x.eq(o.x) &&
            y.eq(o.y) &&
            z.eq(o.z);
    }

    @Override
    public int hashCode() {
        int result = x.hashCode();
        result = 31 * result + y.hashCode();
        result = 31 * result + z.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "(" + x + "," + y + "," + z + ")";
    }

    @Override
    public @NonNull AbelianRing<SELF> getStructure() {
        return getSpace();
    }
    public @NonNull ScalarField<E, C> getElementStructure() {
        return x.getStructure();
    }

    @Override
    public SELF times(SELF multiplier) {
        return _of(x.times(multiplier.x), y.times(multiplier.y), z.times(multiplier.z));
    }

    public SELF withX(E x) {
        return _of(x, y, z);
    }

    public SELF withY(E y) {
        return _of(x, y, z);
    }

    public SELF withZ(E z) {
        return _of(x, y, z);
    }
}

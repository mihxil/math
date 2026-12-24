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

import java.util.function.UnaryOperator;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.MultiplicativeGroupElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

/**
 * A rotation in three dimensions: an element of {@link RotationGroup SO(3)}, as a matrix with elements of a complete
 * scalar field.
 *
 * @param <E> the type of the elements of the matrix, and of the vectors it rotates
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class Rotation<E extends CompleteScalarFieldElement<E>> implements
    MultiplicativeGroupElement<Rotation<E>>,
    UnaryOperator<CompleteFieldVector3<E>> {

    /**
     * The rotation that rotates nothing, with real numbers.
     */
    public static final Rotation<RealNumber> ONE = RotationGroup.of(RealField.INSTANCE).one();

    final FieldMatrix3<E, E> rot;
    final RotationGroup<E> structure;

    Rotation(FieldMatrix3<E, E> rot, RotationGroup<E> structure) {
        this.rot = rot;
        this.structure = structure;
    }

    /**
     * A rotation around the x-axis, with real numbers.
     * @param phi the angle, in radians
     */
    public static Rotation<RealNumber> Rx(double phi) {
        return RotationGroup.of(RealField.INSTANCE).rotationX(RealNumber.of(phi));
    }

    /**
     * A rotation around the y-axis, with real numbers.
     * @param phi the angle, in radians
     */
    public static Rotation<RealNumber> Ry(double phi) {
        return RotationGroup.of(RealField.INSTANCE).rotationY(RealNumber.of(phi));
    }

    /**
     * A rotation around the z-axis, with real numbers.
     * @param phi the angle, in radians
     */
    public static Rotation<RealNumber> Rz(double phi) {
        return RotationGroup.of(RealField.INSTANCE).rotationZ(RealNumber.of(phi));
    }

    @Override
    public @NonNull RotationGroup<E> getStructure() {
        return structure;
    }

    @Override
    public Rotation<E> times(Rotation<E> multiplier) {
        return new Rotation<>(rot.times(multiplier.rot), structure);
    }

    /**
     * Rotates a vector: the matrix times the vector. Like {@link #apply(CompleteFieldVector3)}, for every kind of vector
     * with elements of the field.
     *
     * @since 1.1
     */
    public <V extends AbstractFieldVector3<E, E, V>> V rotate(V in) {
        return in.times(rot);
    }

    public FieldMatrix3<E, E> asMatrix() {
        return rot;
    }

    @Override
    public CompleteFieldVector3<E> apply(CompleteFieldVector3<E> in) {
        return rotate(in);
    }

    /**
     * {@inheritDoc}
     * <p>
     * The matrix of a rotation is orthogonal, so its inverse is its transpose.
     */
    @Override
    public Rotation<E> reciprocal() {
        E[][] v = rot.values;
        return new Rotation<>(FieldMatrix3.of(
            v[0][0], v[1][0], v[2][0],
            v[0][1], v[1][1], v[2][1],
            v[0][2], v[1][2], v[2][2]
        ), structure);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Rotation<E> rotation = (Rotation<E>) o;
        return structure.equals(rotation.structure) && getStructure().getEquivalence().test(this, rotation);
    }

    @Override
    public int hashCode() {
        return rot.hashCode();
    }

    @Override
    public String toString() {
        return rot.toString();
    }

}

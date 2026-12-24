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

import java.util.*;

import org.meeuw.math.Equivalence;
import org.meeuw.math.abstractalgebra.*;


/**
 * SO(3) group, of the {@link Rotation rotations} in three dimensions, with elements of a complete scalar field. A
 * non-abelian multiplicative group.
 * <p>
 * As for every matrix here, a rotation is applied to a vector as the matrix times the vector: {@code R v}. The angles
 * are in radians, and a positive angle turns counterclockwise when looking from the end of the axis towards the origin.
 *
 * @param <E> the type of the elements of the matrices
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class RotationGroup<E extends CompleteScalarFieldElement<E>> extends AbstractAlgebraicStructure<Rotation<E>>
    implements MultiplicativeGroup<Rotation<E>> {

    private static final Map<CompleteScalarField<?>, RotationGroup<?>> INSTANCES = new HashMap<>();

    private final CompleteScalarField<E> field;
    private Rotation<E> one = null;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private RotationGroup(CompleteScalarField<E> field) {
        super((Class) Rotation.class);
        this.field = field;
    }

    /**
     * The rotations with elements of the given field.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public static <E extends CompleteScalarFieldElement<E>> RotationGroup<E> of(CompleteScalarField<E> field) {
        return (RotationGroup<E>) INSTANCES.computeIfAbsent(field, RotationGroup::new);
    }

    /**
     * @since 1.1
     */
    public CompleteScalarField<E> getField() {
        return field;
    }

    @Override
    public Rotation<E> one() {
        if (one == null) {
            E u = field.one();
            E z = field.zero();
            one = rotation(
                u, z, z,
                z, u, z,
                z, z, u);
        }
        return one;
    }

    /**
     * A rotation around the x-axis.
     *
     * @param angle the angle, in radians
     * @since 1.1
     */
    public Rotation<E> rotationX(E angle) {
        E u = field.one();
        E z = field.zero();
        E cos = angle.cos();
        E sin = angle.sin();
        return rotation(
            u, z, z,
            z, cos, sin.negation(),
            z, sin, cos);
    }

    /**
     * A rotation around the y-axis.
     *
     * @param angle the angle, in radians
     * @since 1.1
     */
    public Rotation<E> rotationY(E angle) {
        E u = field.one();
        E z = field.zero();
        E cos = angle.cos();
        E sin = angle.sin();
        return rotation(
            cos, z, sin,
            z, u, z,
            sin.negation(), z, cos);
    }

    /**
     * A rotation around the z-axis.
     *
     * @param angle the angle, in radians
     * @since 1.1
     */
    public Rotation<E> rotationZ(E angle) {
        E u = field.one();
        E z = field.zero();
        E cos = angle.cos();
        E sin = angle.sin();
        return rotation(
            cos, sin.negation(), z,
            sin, cos, z,
            z, z, u);
    }

    /**
     * A rotation by an angle around an axis through the origin, using the matrix form of Rodrigues' rotation formula:
     * {@code R = I + sin(θ) K + (1 - cos(θ)) K²}, where {@code K} is the cross product matrix of the axis as a unit
     * vector.
     *
     * @param axis  the direction of the axis, of any length but zero
     * @param angle the angle, in radians
     * @throws IllegalArgumentException if the axis is zero
     * @see <a href="https://en.wikipedia.org/wiki/Rotation_matrix#Rotation_matrix_from_axis_and_angle">Wikipedia: Rotation matrix from axis and angle</a>
     * @since 1.1
     */
    public Rotation<E> rotation(AbstractFieldVector3<E, E, ?> axis, E angle) {
        E length = axis.abs();
        if (length.isZero()) {
            throw new IllegalArgumentException("The axis of a rotation cannot be zero");
        }
        E x = axis.getX().dividedBy(length);
        E y = axis.getY().dividedBy(length);
        E z = axis.getZ().dividedBy(length);
        E cos = angle.cos();
        E sin = angle.sin();
        E t = field.one().minus(cos);
        return rotation(
            cos.plus(t.times(x).times(x)), t.times(x).times(y).minus(sin.times(z)), t.times(x).times(z).plus(sin.times(y)),
            t.times(x).times(y).plus(sin.times(z)), cos.plus(t.times(y).times(y)), t.times(y).times(z).minus(sin.times(x)),
            t.times(x).times(z).minus(sin.times(y)), t.times(y).times(z).plus(sin.times(x)), cos.plus(t.times(z).times(z))
        );
    }

    private Rotation<E> rotation(
        E v00, E v01, E v02,
        E v10, E v11, E v12,
        E v20, E v21, E v22) {
        return new Rotation<>(FieldMatrix3.of(v00, v01, v02, v10, v11, v12, v20, v21, v22), this);
    }

    @Override
    public Rotation<E> nextRandom(Random r) {
        E tau = field.pi().times(2);
        Rotation<E> rx = rotationX(tau.times(r.nextDouble()));
        Rotation<E> ry = rotationY(tau.times(r.nextDouble()));
        Rotation<E> rz = rotationZ(tau.times(r.nextDouble()));
        return rx.times(ry).times(rz);
    }

    @Override
    public Cardinality getCardinality() {
        return field.getCardinality().pow(3);
    }

    @Override
    public Equivalence<Rotation<E>> getEquivalence() {
        return (e1, e2) -> e1.rot.getStructure().getEquivalence().test(e1.rot, e2.rot);
    }

    @Override
    public String toString() {
        return "SO(3)";
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        return Objects.equals(field, ((RotationGroup<?>) o).field);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(field);
    }
}

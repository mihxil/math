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
package org.meeuw.test.math.abstractalgebra.dim3;

import lombok.extern.java.Log;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.dim3.*;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.TextUtils;
import org.meeuw.theories.abstractalgebra.MultiplicativeGroupTheory;

import static java.lang.Math.PI;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.Utils.Math_2PI;
import static org.meeuw.math.abstractalgebra.dim3.CompleteFieldVector3.of;
import static org.meeuw.math.abstractalgebra.dim3.Rotation.*;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Log
class RotationTest implements MultiplicativeGroupTheory<Rotation<RealNumber>> {

    static {
        FieldMatrix3Group.of(RealField.INSTANCE);

    }

    @Test
    void rotx() {
        withLooseEquals(() -> {
            Rotation<RealNumber> half = Rx(PI);

            CompleteFieldVector3<RealNumber> v = of(0, 1, 0);
            CompleteFieldVector3<RealNumber> rotated = half.apply(v);
            assertThatAlgebraically(rotated).isEqTo(of(0, -1, 0));

            Rotation<RealNumber> quarter = Rx(PI / 2);
            CompleteFieldVector3<RealNumber> rotatedQuarter = quarter.apply(v);
            assertThatAlgebraically(rotatedQuarter).isEqTo(of(0, 0, 1));

            RealNumber det = half.asMatrix().determinant();
            log.info("Determinant of %s: %s".formatted(half.asMatrix(), det));
            Rotation<RealNumber> reciprocal = half.reciprocal();
            log.info("" +  reciprocal);

            Rotation<RealNumber> pow = half.pow(-1);
            log.info("" +  pow);
        });
    }

    @Test
    void roty() {
        withLooseEquals(() -> {
            Rotation<RealNumber> y = Ry(PI);
            CompleteFieldVector3<RealNumber> v = of(1, 0, 0);
            CompleteFieldVector3<RealNumber> rotated = y.apply(v);
            assertThat(rotated).isEqualTo(of(-1, 0, 0));
        });
    }

    @Test
    void rotz() {
        withLooseEquals(() -> {
            Rotation<RealNumber> z = Rotation.Rz(PI);
            CompleteFieldVector3<RealNumber> v = of(0, 1, 0);
            CompleteFieldVector3<RealNumber> rotated = z.apply(v);
            assertThat(rotated).isEqualTo(of(0, -1, 0));
        });
    }

    @Property
    void determinantShouldBeOne(@ForAll(ELEMENTS) Rotation<RealNumber> r) {
        RealNumber determinant = r.asMatrix().determinant();
        assertThat(determinant.eq(RealNumber.ONE))
            .withFailMessage("det(" + r.asMatrix() + ") = " + determinant + " " + TextUtils.NOT_EQUALS + " 1").isTrue();
    }

    @Override
    public Arbitrary<Rotation<RealNumber>> elements() {
        return Arbitraries.doubles().ofScale(20).between(0, Math_2PI)
            .tuple3()
            .filter(t -> {
                log.info("Tuple " + t);
                return true;
            })
            .map(t -> Rx(t.get1()).times(Ry(t.get2())).times(Rz(t.get3())))
            ;
    }


    @Test
    void aroundAnAxis() {
        withLooseEquals(() -> {
            RotationGroup<RealNumber> group = RotationGroup.of(RealField.INSTANCE);
            assertThatAlgebraically(group.rotation(of(2, 0, 0), RealNumber.of(1))).isEqTo(Rx(1));
            assertThatAlgebraically(group.rotation(of(0, 3, 0), RealNumber.of(1))).isEqTo(Ry(1));
            assertThatAlgebraically(group.rotation(of(0, 0, 1), RealNumber.of(1))).isEqTo(Rz(1));
            // a third of a turn around the diagonal turns the axes into each other
            Rotation<RealNumber> third = group.rotation(of(1, 1, 1), RealNumber.of(2 * PI / 3));
            assertThatAlgebraically(third.apply(of(1, 0, 0))).isEqTo(of(0, 1, 0));
            assertThatAlgebraically(third.apply(of(0, 1, 0))).isEqTo(of(0, 0, 1));
        });
    }

    @Test
    void zeroAxis() {
        assertThatThrownBy(() -> RotationGroup.of(RealField.INSTANCE).rotation(of(0, 0, 0), RealNumber.of(1)))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void otherField() {
        withLooseEquals(() -> {
            RotationGroup<BigDecimalElement> group = RotationGroup.of(BigDecimalField.INSTANCE);
            assertThat(group).isNotEqualTo(RotationGroup.of(RealField.INSTANCE));
            assertThat(RotationGroup.of(BigDecimalField.INSTANCE)).isSameAs(group);
            BigDecimalElement quarter = BigDecimalField.INSTANCE.pi().dividedBy(2);
            FieldVector3<BigDecimalElement, BigDecimalElement> rotated = group.rotationZ(quarter)
                .rotate(FieldVector3.of(BigDecimalElement.ONE, BigDecimalElement.ZERO, BigDecimalElement.ZERO));
            assertThatAlgebraically(rotated).isEqTo(FieldVector3.of(BigDecimalElement.ZERO, BigDecimalElement.ONE, BigDecimalElement.ZERO));
            assertThatAlgebraically(group.rotationZ(quarter).reciprocal().times(group.rotationZ(quarter))).isEqTo(group.one());
        });
    }

    /**
     * C case that used to fila
     */
    @Test
    void reciprocalCase() {
        withLooseEquals(() -> {
            Rotation<RealNumber> rotation = Rx(5.956901712986539).times(Ry(1.1e-19)).times(Rz(4.108345485500838));
            Rotation<RealNumber> reciprocal = rotation.reciprocal();
            Rotation<RealNumber> reciprocal2 = reciprocal.reciprocal();
            log.info("Rotation: " +  rotation);
            log.info("Reciprocated: " +  reciprocal);
            log.info("Reciprocated again: " + reciprocal2);
            assertThatAlgebraically(reciprocal2).isEqTo(rotation);
        });
    }


}

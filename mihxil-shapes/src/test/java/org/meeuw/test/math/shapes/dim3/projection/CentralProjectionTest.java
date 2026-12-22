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
package org.meeuw.test.math.shapes.dim3.projection;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.Projection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CentralProjectionTest {

    static FieldVector3<RationalNumber, BigDecimalElement> p(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    static FieldVector2<RationalNumber, BigDecimalElement> q(RationalNumber x, RationalNumber y) {
        return FieldVector2.of(x, y);
    }

    final CentralProjection<RationalNumber, BigDecimalElement> projection = new CentralProjection<>(p(0, 0, 10));

    @Test
    void pointOnThePaperStays() {
        assertThat(projection.project(p(3, -4, 0))).isEqualTo(q(RationalNumber.of(3), RationalNumber.of(-4)));
    }

    @Test
    void behindThePaperIsSmaller() {
        // as far behind the paper as the eye is in front of it: half the distance to the eye's foot
        assertThat(projection.project(p(5, 7, -10))).isEqualTo(q(RationalNumber.of(5, 2), RationalNumber.of(7, 2)));
        assertThat(projection.project(p(3, 0, -5))).isEqualTo(q(RationalNumber.of(2), RationalNumber.ZERO));
    }

    @Test
    void inFrontOfThePaperIsLarger() {
        assertThat(projection.project(p(5, 7, 5))).isEqualTo(q(RationalNumber.of(10), RationalNumber.of(14)));
    }

    @Test
    void eyeNotAboveTheOrigin() {
        Projection<RationalNumber, BigDecimalElement> offCenter = new CentralProjection<>(p(100, 50, 200));

        assertThat(offCenter.project(p(0, 0, -200))).isEqualTo(q(RationalNumber.of(50), RationalNumber.of(25)));
        // the point right behind the eye stays where the eye is
        assertThat(offCenter.project(p(100, 50, -1000))).isEqualTo(q(RationalNumber.of(100), RationalNumber.of(50)));
    }

    @Test
    void parallelLinesConverge() {
        // two lines parallel to the z-axis, 10 apart
        for (long z : new long[] {0, -10, -90, -990}) {
            FieldVector2<RationalNumber, BigDecimalElement> a = projection.project(p(0, 0, z));
            FieldVector2<RationalNumber, BigDecimalElement> b = projection.project(p(10, 0, z));
            assertThat(b.getX().minus(a.getX())).isEqualTo(RationalNumber.of(100, 10 - z));
        }
    }

    @Test
    void notInFrontOfTheEye() {
        assertThatThrownBy(() -> projection.project(p(0, 0, 10))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> projection.project(p(1, 2, 11))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eyeMustBeInFrontOfThePaper() {
        assertThatThrownBy(() -> new CentralProjection<>(p(0, 0, 0))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CentralProjection<>(p(0, 0, -1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CentralProjection<RationalNumber, BigDecimalElement>(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void towardsViewer() {
        assertThat(projection.towardsViewer(p(1, 2, -3))).isEqualTo(p(-1, -2, 13));
    }

    @Test
    void doubles() {
        CentralProjection<?, ?> real = new CentralProjection<>(FieldVector3.of(0d, 0d, 4d));
        assertThat(real.toString()).contains("eye");
        assertThat(new CentralProjection<>(FieldVector3.of(0d, 0d, 4d)).project(FieldVector3.of(2d, 2d, -4d)))
            .isEqualTo(FieldVector2.of(1d, 1d));
    }
}

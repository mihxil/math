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
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.projection.ParallelProjection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.test.math.shapes.dim3.projection.CentralProjectionTest.p;

class ParallelProjectionTest {

    final ParallelProjection<RationalNumber, BigDecimalElement> projection = new ParallelProjection<>();

    @Test
    void dropsZ() {
        FieldVector2<RationalNumber, BigDecimalElement> expected = FieldVector2.of(RationalNumber.of(5), RationalNumber.of(-7));
        assertThat(projection.project(p(5, -7, 0))).isEqualTo(expected);
        assertThat(projection.project(p(5, -7, -1000))).isEqualTo(expected);
        assertThat(projection.project(p(5, -7, 1000))).isEqualTo(expected);
    }

    @Test
    void parallelLinesStayParallel() {
        for (long z : new long[] {0, -10, -990}) {
            assertThat(projection.project(p(10, 0, z)).getX().minus(projection.project(p(0, 0, z)).getX()))
                .isEqualTo(RationalNumber.of(10));
        }
    }

    @Test
    void towardsViewer() {
        assertThat(projection.towardsViewer(p(1, 2, -3))).isEqualTo(p(0, 0, 1));
    }

    @Test
    void equalsEachOther() {
        assertThat(projection).isEqualTo(new ParallelProjection<RationalNumber, BigDecimalElement>());
    }
}

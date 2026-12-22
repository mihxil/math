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
package org.meeuw.test.math.shapes.dim3;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.LocatedSolid;
import org.meeuw.math.shapes.dim3.RectangularCuboid;

import static org.assertj.core.api.Assertions.assertThat;

class LocatedSolidTest {

    final RectangularCuboid<RationalNumber, BigDecimalElement> cuboid = RectangularCuboid.of(2, 3, 4);

    static FieldVector3<RationalNumber, BigDecimalElement> p(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    @Test
    void atOrigin() {
        var located = LocatedSolid.atOrigin(cuboid);

        assertThat(located.shape()).isSameAs(cuboid);
        assertThat(located.location()).isEqualTo(p(0, 0, 0));
        assertThat(located.toString()).isEqualTo(cuboid.toString());
    }

    @Test
    void elsewhere() {
        var located = new LocatedSolid<>(cuboid, p(1, 2, -3));

        assertThat(located.location()).isEqualTo(p(1, 2, -3));
        assertThat(located.toString()).isEqualTo(cuboid + " at " + p(1, 2, -3));
        assertThat(located.parametersString()).isEqualTo("2x3x4," + p(1, 2, -3));
        assertThat(located).isEqualTo(new LocatedSolid<>(cuboid, p(1, 2, -3)));
        assertThat(located).isNotEqualTo(LocatedSolid.atOrigin(cuboid));
    }

    @Test
    void complete() {
        var completed = new LocatedSolid<>(cuboid, p(1, 2, -3)).complete();

        assertThat(completed.shape().strictlyEquals(cuboid.complete())).isTrue();
        assertThat(completed.location().eq(FieldVector3.of(BigDecimalElement.of(1), BigDecimalElement.of(2), BigDecimalElement.of(-3)))).isTrue();
    }
}

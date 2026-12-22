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
import org.meeuw.math.shapes.dim3.Edge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EdgeTest {

    static FieldVector3<RationalNumber, BigDecimalElement> p(long x, long y, long z) {
        return FieldVector3.of(RationalNumber.of(x), RationalNumber.of(y), RationalNumber.of(z));
    }

    @Test
    void edge() {
        Edge<RationalNumber, BigDecimalElement> edge = new Edge<>(p(1, 2, 3), p(4, 6, 3));

        assertThat(edge.asVector()).isEqualTo(p(3, 4, 0));
        assertThat(edge.length().doubleValue()).isEqualTo(5.0);
        assertThat(edge.complete().from().eq(p(1, 2, 3).complete())).isTrue();
        assertThat(edge.complete().to().eq(p(4, 6, 3).complete())).isTrue();
    }

    @Test
    void endsAreRequired() {
        assertThatThrownBy(() -> new Edge<>(null, p(0, 0, 0))).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Edge<>(p(0, 0, 0), null)).isInstanceOf(NullPointerException.class);
    }
}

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
package org.meeuw.test.math.shapes.dim2;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import net.jqwik.api.constraints.IntRange;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

class StarPolygonTest implements FigureTheory<RealNumber, RealNumber, StarPolygon<RealNumber, RealNumber>> {

    @Test
    void pentagram() {
        StarPolygon<RealNumber, RealNumber> pentagram = new StarPolygon<>(5, 2, element(1));
        assertThat(pentagram.parametersString()).isEqualTo("{5/2}, radius: 1");
        // 10 triangles between the center, a point and an inner corner, calculated by us
        double inner = Math.cos(2 * Math.PI / 5) / Math.cos(Math.PI / 5);
        assertThatAlgebraically(pentagram.area()).isEqTo(element(5 * inner * Math.sin(Math.PI / 5)));
        assertThatAlgebraically(pentagram.perimeter()).isEqTo(element(10 * Math.sin(2 * Math.PI / 5)));
    }

    @Test
    void noStar() {
        assertThatThrownBy(() -> new StarPolygon<>(6, 2, element(1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new StarPolygon<>(5, 3, element(1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Property
    void withMOneItIsRegular(@ForAll @IntRange(min = 3, max = 20) int n) {
        StarPolygon<RealNumber, RealNumber> star = new StarPolygon<>(n, 1, element(1));
        RegularPolygon<RealNumber, RealNumber> regular = new RegularPolygon<>(n, element(2 * Math.sin(Math.PI / n)));
        assertThatAlgebraically(star.area()).isEqTo(regular.area());
        assertThatAlgebraically(star.perimeter()).isEqTo(regular.perimeter());
    }


    @Override
    public Arbitrary<StarPolygon<RealNumber, RealNumber>> datapoints() {
        return Arbitraries.integers().between(3, 20).flatMap(n ->
            Arbitraries.integers().between(1, (n - 1) / 2).filter(m -> gcd(n, m) == 1).flatMap(m ->
                Combinators.combine(Arbitraries.doubles().ofScale(3).between(0.1, 100), Arbitraries.integers().between(0, 359).map(Angle::degrees)).as((r, angle) -> new StarPolygon<>(n, m, element(r), angle))));
    }

    static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}

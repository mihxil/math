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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber;
import org.meeuw.math.exceptions.IllegalSqrtException;
import org.meeuw.math.shapes.dim2.Rectangle;
import org.meeuw.math.shapes.dim2.Triangle;
import org.meeuw.test.math.shapes.ShapeTheory;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber.of;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber.sqrt;
import static org.meeuw.math.abstractalgebra.squareroots.SquareRootNumbers.INSTANCE;

/**
 * The exact methods of figures, like {@link Triangle#exactArea()}, with {@link SquareRootNumber}s.
 */
class ExactFigureFormulasTest {

    static Arbitrary<RationalNumber> sizes() {
        return Combinators.combine(Arbitraries.longs().between(1, 1000), Arbitraries.longs().between(1, 100))
            .as(RationalNumber::of);
    }

    @Test
    void triangle() {
        Triangle<SquareRootNumber, BigDecimalElement> equilateral = new Triangle<>(of(2), of(2), of(2));
        assertThat(equilateral.exactArea()).isEqualTo(sqrt(3));
        assertThat(equilateral.exactCircumradius()).isEqualTo(INSTANCE.fromString("2√3/3"));

        Triangle<SquareRootNumber, BigDecimalElement> right = new Triangle<>(of(1), of(1), sqrt(2));
        assertThat(right.exactArea()).isEqualTo(INSTANCE.fromString("1/2"));
        assertThat(right.exactCircumradius()).isEqualTo(INSTANCE.fromString("√2/2"));

        Triangle<RationalNumber, BigDecimalElement> rational = new Triangle<>(RationalNumber.of(3), RationalNumber.of(4), RationalNumber.of(5));
        assertThat(rational.exactArea()).isEqualTo(RationalNumber.of(6));
        // the area of an equilateral triangle with rational sides is not rational
        assertThatThrownBy(() -> new Triangle<>(RationalNumber.of(1), RationalNumber.of(1), RationalNumber.of(1)).exactArea())
            .isInstanceOf(IllegalSqrtException.class);
        // in the reals, nothing is calculated exactly
        assertThatThrownBy(() -> new Triangle<>(RealNumber.of(3), RealNumber.of(4), RealNumber.of(5)).exactArea())
            .isInstanceOf(IllegalSqrtException.class);
    }

    @Test
    void rectangle() {
        assertThat(new Rectangle<>(of(1), of(1)).exactDiagonal()).isEqualTo(sqrt(2));
        assertThat(new Rectangle<>(of(1), sqrt(3)).exactDiagonal()).isEqualTo(of(2));
        assertThat(new Rectangle<>(RationalNumber.of(3), RationalNumber.of(4)).exactDiagonal()).isEqualTo(RationalNumber.of(5));
    }

    @Nested
    @Group
    class TriangleTest implements ShapeTheory<Triangle<SquareRootNumber, BigDecimalElement>> {

        /**
         * Two rational sides, with an angle of 60°, 90° or 120° between them, so that the third, and the area, are in
         * the field too.
         */
        @Override
        public Arbitrary<Triangle<SquareRootNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes(), Arbitraries.of(-1L, 0L, 1L))
                .as((a, b, k) -> new Triangle<>(
                    of(a),
                    of(b),
                    SquareRootNumber.sqrt(a.sqr().plus(b.sqr()).minus(a.times(b).times(k)))
                ));
        }
    }

    @Nested
    @Group
    class RectangleTest implements ShapeTheory<Rectangle<SquareRootNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Rectangle<SquareRootNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes()).as((w, h) -> new Rectangle<>(of(w), of(h)));
        }
    }
}

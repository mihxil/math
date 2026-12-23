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
package org.meeuw.test.math.shapes;

import org.junit.jupiter.api.Test;

import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.math.shapes.dim2.Ellipse;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Which {@link org.meeuw.math.Formula formulas} there are, and how they are written. That they hold is checked by
 * {@link ShapeTheory}.
 */
class FormulaTest {

    @Test
    void none() {
        // a polyhedron in general adds up its faces: there is no formula for it
        assertThat(new RectangularCuboid<>(RationalNumber.of(1), RationalNumber.of(2), RationalNumber.of(3))
            .formula("volume")).isEmpty();
    }

    @Test
    void written() {
        assertThat(ExpressionFormatter.unicode(AST.formula(new ConicalFrustum<>(RationalNumber.of(3), RationalNumber.of(2), RationalNumber.of(4))
            .formula("volume").orElseThrow().formula(), RealField.INSTANCE)))
            .isEqualTo("π h (r₁² + r₁ r₂ + r₂²) / 3");
        assertThat(ExpressionFormatter.unicode(AST.formula(new PlatonicSolid<>(PlatonicSolidEnum.DODECAHEDRON, RationalNumber.of(1))
            .formula("surfaceArea").orElseThrow().formula(), RealField.INSTANCE)))
            .isEqualTo("3 √(25 + 10 √5) a²");
    }

    /**
     * The perimeter of an ellipse is Ramanujan's approximation, with a source of its own. Others have that of their class.
     */
    @Test
    void approximationAndSources() {
        Formulas.Known perimeter = new Ellipse<>(RationalNumber.of(2), RationalNumber.of(1)).formula("perimeter").orElseThrow();
        assertThat(perimeter.approximation()).isTrue();
        assertThat(perimeter.sources()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Ellipse#Circumference");

        Formulas.Known area = new Ellipse<>(RationalNumber.of(2), RationalNumber.of(1)).formula("area").orElseThrow();
        assertThat(area.approximation()).isFalse();
        assertThat(area.sources()).extracting(Link::url).containsExactly("https://en.wikipedia.org/wiki/Ellipse");

        assertThat(new PlatonicSolid<>(PlatonicSolidEnum.CUBE, RationalNumber.of(1)).formula("volume").orElseThrow().sources()).isNotEmpty();
    }
}

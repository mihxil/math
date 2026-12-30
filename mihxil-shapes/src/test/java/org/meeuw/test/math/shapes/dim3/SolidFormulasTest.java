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

import java.math.BigInteger;
import java.util.Arrays;

import net.jqwik.api.*;
import org.junit.jupiter.api.Nested;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.squareroots.SquareRootNumber;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.test.math.shapes.ShapeTheory;

/**
 * The {@link org.meeuw.math.Formula formulas} of the solids, for random sizes.
 */
class SolidFormulasTest {

    static Arbitrary<RationalNumber> sizes() {
        return Combinators.combine(Arbitraries.longs().between(1, 1000), Arbitraries.longs().between(1, 100))
            .as(RationalNumber::of);
    }

    @Nested
    @Group
    class CylinderTest implements ShapeTheory<Cylinder<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Cylinder<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes()).as(Cylinder::new);
        }
    }

    @Nested
    @Group
    class ConeTest implements ShapeTheory<Cone<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Cone<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes()).as(Cone::new);
        }
    }

    @Nested
    @Group
    class ConicalFrustumTest implements ShapeTheory<ConicalFrustum<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<ConicalFrustum<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes(), sizes()).as(ConicalFrustum::new);
        }
    }

    @Nested
    @Group
    class SphereTest implements ShapeTheory<Sphere<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Sphere<RationalNumber, BigDecimalElement>> datapoints() {
            return sizes().map(Sphere::new);
        }
    }

    @Nested
    @Group
    class PlatonicSolidTest implements ShapeTheory<PlatonicSolid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<PlatonicSolid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(Arbitraries.of(Arrays.asList(PlatonicSolidEnum.values())), sizes()).as(PlatonicSolid::new);
        }
    }

    /**
     * Like {@link #sizes()}, but possibly times the square root of 2, 3 or 5.
     */
    static Arbitrary<SquareRootNumber> squareRootSizes() {
        return Combinators.combine(sizes(), Arbitraries.of(1L, 2L, 3L, 5L))
            .as((size, radicand) -> SquareRootNumber.of(size, BigInteger.valueOf(radicand)));
    }

    /**
     * Checks also the exact methods, like {@link PlatonicSolid#exactVolume()}, which need square roots.
     */
    @Nested
    @Group
    class ExactPlatonicSolidTest implements ShapeTheory<PlatonicSolid<SquareRootNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<PlatonicSolid<SquareRootNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(Arbitraries.of(Arrays.asList(PlatonicSolidEnum.values())), squareRootSizes()).as(PlatonicSolid::new);
        }
    }

    static Arbitrary<Integer> sides() {
        return Arbitraries.integers().between(3, 12);
    }

    @Nested
    @Group
    class RectangularCuboidTest implements ShapeTheory<RectangularCuboid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<RectangularCuboid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sizes(), sizes(), sizes()).as(RectangularCuboid::new);
        }
    }

    @Nested
    @Group
    class PrismTest implements ShapeTheory<Prism<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Prism<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes(), sizes()).as(Prism::new);
        }
    }

    @Nested
    @Group
    class PyramidTest implements ShapeTheory<Pyramid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Pyramid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes(), sizes()).as(Pyramid::new);
        }
    }

    @Nested
    @Group
    class FrustumTest implements ShapeTheory<Frustum<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Frustum<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes(), sizes(), sizes()).as(Frustum::new);
        }
    }

    @Nested
    @Group
    class AntiprismTest implements ShapeTheory<Antiprism<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Antiprism<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes()).as(Antiprism::new);
        }
    }

    @Nested
    @Group
    class BipyramidTest implements ShapeTheory<Bipyramid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Bipyramid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes(), sizes()).as(Bipyramid::new);
        }
    }

    @Nested
    @Group
    class TrapezohedronTest implements ShapeTheory<Trapezohedron<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<Trapezohedron<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(sides(), sizes()).as(Trapezohedron::new);
        }
    }

    @Nested
    @Group
    class ArchimedeanSolidTest implements ShapeTheory<ArchimedeanSolid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<ArchimedeanSolid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(Arbitraries.of(ArchimedeanSolidEnum.values()), sizes()).as(ArchimedeanSolid::new);
        }
    }

    @Nested
    @Group
    class CatalanSolidTest implements ShapeTheory<CatalanSolid<RationalNumber, BigDecimalElement>> {
        @Override
        public Arbitrary<CatalanSolid<RationalNumber, BigDecimalElement>> datapoints() {
            return Combinators.combine(Arbitraries.of(CatalanSolidEnum.values()), sizes()).as(CatalanSolid::new);
        }
    }
}

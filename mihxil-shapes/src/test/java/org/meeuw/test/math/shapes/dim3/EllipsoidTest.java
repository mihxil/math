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

import java.util.List;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.*;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.Ellipsoid;
import org.meeuw.test.math.shapes.ShapeTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.data.Percentage.withPercentage;

class EllipsoidTest implements ShapeTheory<Ellipsoid<RationalNumber, BigDecimalElement>> {

    static Ellipsoid<RationalNumber, BigDecimalElement> of(long a, long b, long c) {
        return new Ellipsoid<>(RationalNumber.of(a), RationalNumber.of(b), RationalNumber.of(c));
    }

    @Test
    void volume() {
        assertThat(of(3, 2, 1).volume().doubleValue()).isCloseTo(8 * Math.PI, within(1e-12));
    }

    @Test
    void surfaceAreaOfSphere() {
        assertThat(of(2, 2, 2).surfaceArea().doubleValue()).isCloseTo(16 * Math.PI, withPercentage(1e-12));
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Spheroid#Surface_area">Wikipedia: Spheroid, Surface area</a>
     */
    @Test
    void surfaceAreaOfOblateSpheroid() {
        double a = 3;
        double c = 1;
        double e = Math.sqrt(1 - c * c / (a * a));
        double expected = 2 * Math.PI * a * a * (1 + (1 - e * e) / e * 0.5 * Math.log((1 + e) / (1 - e)));
        assertThat(of(3, 3, 1).surfaceArea().doubleValue()).isCloseTo(expected, withPercentage(1e-12));
        // in whichever order
        assertThat(of(3, 1, 3).surfaceArea().doubleValue()).isCloseTo(expected, withPercentage(1e-12));
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Spheroid#Surface_area">Wikipedia: Spheroid, Surface area</a>
     */
    @Test
    void surfaceAreaOfProlateSpheroid() {
        double a = 1;
        double c = 3;
        double e = Math.sqrt(1 - a * a / (c * c));
        double expected = 2 * Math.PI * a * a * (1 + c / (a * e) * Math.asin(e));
        assertThat(of(1, 1, 3).surfaceArea().doubleValue()).isCloseTo(expected, withPercentage(1e-12));
    }

    /**
     * Of semi-axes 3, 2 and 1, the surface area is about 48.882: as calculated with python by us, and by integrating
     * numerically.
     */
    @Test
    void surfaceAreaOfScaleneEllipsoid() {
        assertThat(of(3, 2, 1).surfaceArea().doubleValue()).isCloseTo(48.88214630258206, withPercentage(1e-12));
        assertThat(of(1, 3, 2).surfaceArea().doubleValue()).isCloseTo(48.88214630258206, withPercentage(1e-12));
    }

    /**
     * @see <a href="https://dlmf.nist.gov/19.36#E5">DLMF 19.36.5</a>
     */
    @Test
    void carlsonRF() {
        BigDecimalElement rf = Ellipsoid.carlsonRF(BigDecimalElement.of(1), BigDecimalElement.of(2), BigDecimalElement.of(4));
        assertThat(rf.doubleValue()).isCloseTo(0.6850858166, within(1e-10));
    }

    /**
     * The cuboid around a turned ellipsoid reaches as far as its points do, and it touches them there.
     */
    @Test
    void circumscribedCuboidTurned() {
        Ellipsoid<RealNumber, RealNumber> ellipsoid = new Ellipsoid<>(RealNumber.of(3.0), RealNumber.of(2.0), RealNumber.of(1.0));
        Rotation<RealNumber> rotation = RotationGroup.of(RealField.INSTANCE).rotation(FieldVector3.of(1, 2, 0), RealNumber.of(0.7));
        var cuboid = ellipsoid.circumscribedCuboid(rotation).shape();
        double[] reach = {0, 0, 0};
        int n = 300;
        for (int i = 0; i <= n; i++) {
            double theta = Math.PI * i / n;
            for (int j = 0; j < 2 * n; j++) {
                double phi = Math.PI * j / n;
                FieldVector3<RealNumber, RealNumber> point = rotation.rotate(FieldVector3.of(
                    3 * Math.sin(theta) * Math.cos(phi), 2 * Math.sin(theta) * Math.sin(phi), Math.cos(theta)));
                for (int k = 0; k < 3; k++) {
                    reach[k] = Math.max(reach[k], point.get(k).doubleValue());
                }
            }
        }
        assertThat(cuboid.width().doubleValue() / 2).isCloseTo(reach[0], within(1e-3));
        assertThat(cuboid.height().doubleValue() / 2).isCloseTo(reach[1], within(1e-3));
        assertThat(cuboid.depth().doubleValue() / 2).isCloseTo(reach[2], within(1e-3));

        List<FieldVector3<RealNumber, RealNumber>> touches = ellipsoid.circumscribedCuboidTouches(rotation);
        assertThat(touches).hasSize(6);
        for (int k = 0; k < 3; k++) {
            FieldVector3<RealNumber, RealNumber> touch = touches.get(2 * k + 1);
            assertThat(touch.get(k).doubleValue()).isCloseTo(reach[k], within(1e-3));
            // on the ellipsoid
            FieldVector3<RealNumber, RealNumber> back = rotation.reciprocal().rotate(touch);
            double x = back.get(0).doubleValue() / 3;
            double y = back.get(1).doubleValue() / 2;
            double z = back.get(2).doubleValue();
            assertThat(x * x + y * y + z * z).isCloseTo(1, within(1e-9));
        }
    }

    @Override
    public Arbitrary<Ellipsoid<RationalNumber, BigDecimalElement>> datapoints() {
        Arbitrary<RationalNumber> sizes = Combinators.combine(Arbitraries.longs().between(1, 1000), Arbitraries.longs().between(1, 100))
            .as(RationalNumber::of);
        return Combinators.combine(sizes, sizes, sizes).as(Ellipsoid::new);
    }
}

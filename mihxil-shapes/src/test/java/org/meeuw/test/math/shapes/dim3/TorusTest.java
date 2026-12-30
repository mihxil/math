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
import org.meeuw.math.shapes.dim3.Torus;
import org.meeuw.test.math.shapes.ShapeTheory;

import static org.assertj.core.api.Assertions.*;

class TorusTest implements ShapeTheory<Torus<RationalNumber, BigDecimalElement>> {

    static Torus<RationalNumber, BigDecimalElement> of(long major, long minor) {
        return new Torus<>(RationalNumber.of(major), RationalNumber.of(minor));
    }

    @Test
    void volumeAndSurfaceArea() {
        Torus<RationalNumber, BigDecimalElement> torus = of(3, 1);
        assertThat(torus.volume().doubleValue()).isCloseTo(2 * Math.PI * Math.PI * 3, within(1e-12));
        assertThat(torus.surfaceArea().doubleValue()).isCloseTo(4 * Math.PI * Math.PI * 3, within(1e-12));
        assertThat(torus.holes()).isEqualTo(1);
    }

    @Test
    void onlyRingTori() {
        assertThatThrownBy(() -> of(1, 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> of(1, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> of(1, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void circumscribedSphere() {
        Torus<RationalNumber, BigDecimalElement> torus = of(3, 1);
        assertThat(torus.circumscribedSphere().shape().radius().doubleValue()).isEqualTo(4);
        assertThat(torus.circumscribedSphereTouchingCircles().toList()).singleElement()
            .satisfies(circle -> {
                assertThat(circle.radius().doubleValue()).isEqualTo(4);
                assertThat(circle.axis().getY().doubleValue()).isEqualTo(1);
            });
        assertThat(torus.circumscribedCuboid().shape().width().doubleValue()).isEqualTo(8);
        assertThat(torus.circumscribedCuboid().shape().height().doubleValue()).isEqualTo(2);
        assertThat(torus.circumscribedCuboid().shape().depth().doubleValue()).isEqualTo(8);
    }

    /**
     * The cuboid around a turned torus reaches as far as its points do, and it touches them there.
     */
    @Test
    void circumscribedCuboidTurned() {
        double major = 3;
        double minor = 1;
        Torus<RealNumber, RealNumber> torus = new Torus<>(RealNumber.of(major), RealNumber.of(minor));
        Rotation<RealNumber> rotation = RotationGroup.of(RealField.INSTANCE).rotation(FieldVector3.of(1, 2, 0), RealNumber.of(0.7));
        var cuboid = torus.circumscribedCuboid(rotation).shape();
        double[] reach = {0, 0, 0};
        int n = 400;
        for (int i = 0; i < n; i++) {
            double phi = 2 * Math.PI * i / n;
            for (int j = 0; j < n; j++) {
                double theta = 2 * Math.PI * j / n;
                double distance = major + minor * Math.cos(theta);
                FieldVector3<RealNumber, RealNumber> point = rotation.rotate(FieldVector3.of(
                    distance * Math.cos(phi), minor * Math.sin(theta), distance * Math.sin(phi)));
                for (int k = 0; k < 3; k++) {
                    reach[k] = Math.max(reach[k], point.get(k).doubleValue());
                }
            }
        }
        assertThat(cuboid.width().doubleValue() / 2).isCloseTo(reach[0], within(1e-3));
        assertThat(cuboid.height().doubleValue() / 2).isCloseTo(reach[1], within(1e-3));
        assertThat(cuboid.depth().doubleValue() / 2).isCloseTo(reach[2], within(1e-3));

        List<FieldVector3<RealNumber, RealNumber>> touches = torus.circumscribedCuboidTouches(rotation);
        assertThat(touches).hasSize(6);
        for (int k = 0; k < 3; k++) {
            FieldVector3<RealNumber, RealNumber> touch = touches.get(2 * k + 1);
            assertThat(touch.get(k).doubleValue()).isCloseTo(reach[k], within(1e-3));
            // on the torus: at the distance r from the circle of radius R
            FieldVector3<RealNumber, RealNumber> back = rotation.reciprocal().rotate(touch);
            double x = back.get(0).doubleValue();
            double y = back.get(1).doubleValue();
            double z = back.get(2).doubleValue();
            double fromCircle = Math.hypot(Math.hypot(x, z) - major, y);
            assertThat(fromCircle).isCloseTo(minor, within(1e-9));
        }
    }

    @Override
    public Arbitrary<Torus<RationalNumber, BigDecimalElement>> datapoints() {
        Arbitrary<RationalNumber> minors = Combinators.combine(Arbitraries.longs().between(1, 1000), Arbitraries.longs().between(1, 100))
            .as(RationalNumber::of);
        Arbitrary<RationalNumber> extra = Combinators.combine(Arbitraries.longs().between(1, 1000), Arbitraries.longs().between(1, 100))
            .as(RationalNumber::of);
        return Combinators.combine(minors, extra).as((minor, more) -> new Torus<>(minor.plus(more), minor));
    }
}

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
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.Cone;
import org.meeuw.math.shapes.dim3.ConicalFrustum;
import org.meeuw.math.shapes.dim3.Cylinder;
import org.meeuw.math.shapes.dim3.Sphere;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CylinderAndConeTest {

    final Cylinder<RationalNumber, BigDecimalElement> cylinder = new Cylinder<>(RationalNumber.of(2), RationalNumber.of(5));
    final Cone<RationalNumber, BigDecimalElement> cone = new Cone<>(RationalNumber.of(3), RationalNumber.of(4));

    @Test
    void cylinder() {
        // π r² h
        assertThat(cylinder.volume().doubleValue()).isCloseTo(Math.PI * 4 * 5, within(1e-10));
        // 2 π r (r + h)
        assertThat(cylinder.surfaceArea().doubleValue()).isCloseTo(2 * Math.PI * 2 * 7, within(1e-10));
        assertThat(cylinder.times(RationalNumber.of(2))).isEqualTo(new Cylinder<>(RationalNumber.of(4), RationalNumber.of(10)));
        assertThat(cylinder.times(3).dividedBy(3)).isEqualTo(cylinder);
        assertThat(cylinder.times(0.5)).isEqualTo(new Cylinder<>(RationalNumber.of(1), RationalNumber.of(5, 2)));
        assertThat(cylinder.complete().volume().doubleValue()).isCloseTo(cylinder.volume().doubleValue(), within(1e-10));
        assertThat(cylinder.eq(new Cylinder<>(RationalNumber.of(2), RationalNumber.of(6)))).isFalse();
        assertThat(cylinder).isNotEqualTo(new Cone<>(RationalNumber.of(2), RationalNumber.of(5)));
        assertThat(cylinder.toString()).isEqualTo("Cylinder{radius: 2, height: 5}");
        assertThat(cylinder.strictlyEquals(new Cylinder<>(RationalNumber.of(2), RationalNumber.of(5)))).isTrue();
        assertThat(cylinder).hasSameHashCodeAs(new Cylinder<>(RationalNumber.of(2), RationalNumber.of(5)));
    }

    @Test
    void circumscribed() {
        // √(2² + 2.5²)
        assertThat(cylinder.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(Math.sqrt(4 + 6.25), within(1e-10));
        assertThat(cylinder.circumscribedCuboid().shape().width().doubleValue()).isCloseTo(4, within(1e-10));
        assertThat(cylinder.circumscribedCuboid().shape().height().doubleValue()).isCloseTo(5, within(1e-10));
        // r = 3 < h = 4: through apex and base, its center 9/8 below the middle
        assertThat(cone.circumscribedSphere().location().getY().doubleValue()).isCloseTo(9.0 / 8, within(1e-10));
        assertThat(cone.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(9.0 / 8 + 2, within(1e-10));
        assertThat(cone.circumscribedCuboid().shape().depth().doubleValue()).isCloseTo(6, within(1e-10));
        Sphere<RationalNumber, BigDecimalElement> sphere = new Sphere<>(RationalNumber.of(2));
        assertThat(sphere.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(2, within(1e-10));
        assertThat(sphere.circumscribedCuboid().shape().height().doubleValue()).isCloseTo(4, within(1e-10));
    }

    /**
     * Without a top it is the cone, with the top as wide as the base the cylinder.
     */
    @Test
    void conicalFrustum() {
        ConicalFrustum<RationalNumber, BigDecimalElement> asCone = new ConicalFrustum<>(RationalNumber.of(3), RationalNumber.of(0), RationalNumber.of(4));
        assertThat(asCone.volume().doubleValue()).isCloseTo(cone.volume().doubleValue(), within(1e-10));
        assertThat(asCone.surfaceArea().doubleValue()).isCloseTo(cone.surfaceArea().doubleValue(), within(1e-10));
        assertThat(asCone.circumscribedSphere().shape().radius().doubleValue())
            .isCloseTo(cone.circumscribedSphere().shape().radius().doubleValue(), within(1e-10));

        ConicalFrustum<RationalNumber, BigDecimalElement> asCylinder = new ConicalFrustum<>(RationalNumber.of(2), RationalNumber.of(2), RationalNumber.of(5));
        assertThat(asCylinder.volume().doubleValue()).isCloseTo(cylinder.volume().doubleValue(), within(1e-10));
        assertThat(asCylinder.surfaceArea().doubleValue()).isCloseTo(cylinder.surfaceArea().doubleValue(), within(1e-10));
        assertThat(asCylinder.circumscribedSphere().shape().radius().doubleValue())
            .isCloseTo(cylinder.circumscribedSphere().shape().radius().doubleValue(), within(1e-10));

        // the other way up: the top wider, and far wider than it is high, so the sphere is around the top
        ConicalFrustum<RationalNumber, BigDecimalElement> bowl = new ConicalFrustum<>(RationalNumber.of(1), RationalNumber.of(4), RationalNumber.of(1));
        assertThat(bowl.circumscribedSphere().shape().radius().doubleValue()).isCloseTo(4, within(1e-10));
        assertThat(bowl.circumscribedSphere().location().getY().doubleValue()).isCloseTo(-0.5, within(1e-10));
        assertThat(bowl.circumscribedCuboid().shape().width().doubleValue()).isCloseTo(8, within(1e-10));
        assertThat(bowl.slantHeight().doubleValue()).isCloseTo(Math.sqrt(10), within(1e-10));
        assertThat(bowl.toString()).isEqualTo("ConicalFrustum{radius: 1, top radius: 4, height: 1}");
        assertThat(bowl.times(2).dividedBy(2)).isEqualTo(bowl);
        assertThat(bowl).isNotEqualTo(asCone);
    }

    @Test
    void cone() {
        // 3, 4, 5
        assertThat(cone.slantHeight().doubleValue()).isCloseTo(5, within(1e-10));
        // π r² h / 3
        assertThat(cone.volume().doubleValue()).isCloseTo(Math.PI * 9 * 4 / 3, within(1e-10));
        // π r (r + s)
        assertThat(cone.surfaceArea().doubleValue()).isCloseTo(Math.PI * 3 * 8, within(1e-10));
        assertThat(cone.times(RationalNumber.of(2))).isEqualTo(new Cone<>(RationalNumber.of(6), RationalNumber.of(8)));
        assertThat(cone.times(2).dividedBy(2)).isEqualTo(cone);
        assertThat(cone.times(2.0)).isEqualTo(new Cone<>(RationalNumber.of(6), RationalNumber.of(8)));
        assertThat(cone.complete().slantHeight().doubleValue()).isCloseTo(5, within(1e-10));
        assertThat(cone.toString()).isEqualTo("Cone{radius: 3, height: 4}");
        assertThat(cone.field()).isEqualTo(RationalNumber.of(1).getStructure());
    }
}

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
import org.meeuw.math.abstractalgebra.dim3.*;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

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

    static Rotation<RealNumber> turned(double x, double y, double z, double degrees) {
        return RotationGroup.of(RealField.INSTANCE).rotation(CompleteFieldVector3.of(x, y, z), RealNumber.of(Math.toRadians(degrees)));
    }

    static void assertSize(LocatedSolid<RealNumber, RealNumber, RectangularCuboid<RealNumber, RealNumber>> cuboid, double width, double height, double depth) {
        assertThat(cuboid.shape().width().doubleValue()).isCloseTo(width, within(1e-9));
        assertThat(cuboid.shape().height().doubleValue()).isCloseTo(height, within(1e-9));
        assertThat(cuboid.shape().depth().doubleValue()).isCloseTo(depth, within(1e-9));
    }

    /**
     * A cube turned 45° around the vertical axis is wider and deeper, by √2.
     */
    @Test
    void turnedCube() {
        var cube = new RectangularCuboid<>(RealNumber.of(2), RealNumber.of(2), RealNumber.of(2));
        var located = LocatedSolid.atOrigin(cube, turned(0, 1, 0, 45));
        assertSize(located.circumscribedCuboid(), 2 * Math.sqrt(2), 2, 2 * Math.sqrt(2));
        assertSize(LocatedSolid.atOrigin(cube).circumscribedCuboid(), 2, 2, 2);
        assertThat(located.shape()).isSameAs(cube);
    }

    /**
     * A cylinder (or a cone) lying down, turned a quarter around the z-axis: as wide as it was high.
     */
    @Test
    void turnedCylinder() {
        var cylinder = new Cylinder<>(RealNumber.of(1), RealNumber.of(4));
        assertSize(LocatedSolid.atOrigin(cylinder, turned(0, 0, 1, 90)).circumscribedCuboid(), 4, 2, 2);
        assertSize(LocatedSolid.atOrigin(cylinder).circumscribedCuboid(), 2, 4, 2);
        // tilted 45°: each circle reaches √½ along x and y
        assertSize(LocatedSolid.atOrigin(cylinder, turned(0, 0, 1, 45)).circumscribedCuboid(), 4 * Math.sqrt(0.5) + 2 * Math.sqrt(0.5), 4 * Math.sqrt(0.5) + 2 * Math.sqrt(0.5), 2);
    }

    /**
     * Upside down, the base of a cone is on top: the rectangular cuboid around it is the same, its sphere has moved.
     */
    @Test
    void turnedCone() {
        var cone = new Cone<>(RealNumber.of(1), RealNumber.of(4));
        var located = new LocatedSolid<>(cone, FieldVector3.of(RealNumber.of(10), RealNumber.ZERO, RealNumber.ZERO), turned(1, 0, 0, 180));
        var cuboid = located.circumscribedCuboid();
        assertSize(cuboid, 2, 4, 2);
        assertThat(cuboid.location().getX().doubleValue()).isCloseTo(10, within(1e-9));
        var sphere = located.circumscribedSphere();
        var own = cone.circumscribedSphere();
        assertThat(sphere.location().getY().doubleValue()).isCloseTo(-own.location().getY().doubleValue(), within(1e-9));
        assertThat(sphere.location().getX().doubleValue()).isCloseTo(10, within(1e-9));
    }

    @Test
    void rotate() {
        var cube = RectangularCuboid.of(2, 2, 2);
        var located = LocatedSolid.atOrigin(cube);
        assertThat(located.orientation().isOne()).isTrue();
        assertThat(located.toString()).isEqualTo(cube.toString());
    }

    /**
     * The info about the cuboid around it is about the solid as it is placed, turned.
     */
    @Test
    void info() {
        var cube = new RectangularCuboid<>(RealNumber.of(2), RealNumber.of(2), RealNumber.of(2));
        var located = LocatedSolid.atOrigin(cube, turned(0, 1, 0, 45));
        String around = located.info().filter(i -> i.key() == Info.Key.CIRCUMSCRIBED_CUBOID).findFirst().orElseThrow().descriptionString();
        assertThat(around).isEqualTo(located.circumscribedCuboid().shape().parametersString());
        assertThat(around).isNotEqualTo(cube.circumscribedCuboid().shape().parametersString());
        assertThat(located.info().map(Info::key)).contains(Info.Key.CIRCUMSCRIBED_SPHERE);
    }
}

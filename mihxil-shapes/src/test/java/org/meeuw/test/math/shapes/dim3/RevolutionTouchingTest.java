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

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

/**
 * Where cylinders, cones, conical frusta and spheres touch their circumscribed sphere and cuboid.
 */
class RevolutionTouchingTest {

    private static final double DELTA = 1e-9;

    private static final Rotation<RealNumber> UPRIGHT = RotationGroup.of(RealField.INSTANCE).one();

    @Test
    void cylinder() {
        Cylinder<RealNumber, RealNumber> cylinder = new Cylinder<>(element(3), element(8));
        assertThat(cylinder.circumscribedSphereTouches()).isEmpty();
        List<CircleInSpace<RealNumber>> circles = cylinder.circumscribedSphereTouchingCircles().toList();
        assertThat(circles).hasSize(2);
        assertThat(circles.stream().mapToDouble(c -> Math.abs(c.center().getY().doubleValue()))).containsExactly(4d, 4d);
        // upright, the middle of where its side touches the sides, and the middle of the circles
        List<FieldVector3<RealNumber, RealNumber>> touches = cylinder.circumscribedCuboidTouches(UPRIGHT);
        assertPoint(touches.get(0), -3, 0, 0);
        assertPoint(touches.get(1), 3, 0, 0);
        assertPoint(touches.get(2), 0, -4, 0);
        assertPoint(touches.get(3), 0, 4, 0);
        assertPoint(touches.get(5), 0, 0, 3);
    }

    @Test
    void cone() {
        Cone<RealNumber, RealNumber> cone = new Cone<>(element(3), element(8));
        assertThat(cone.circumscribedSphereTouches().toList()).singleElement().satisfies(p -> assertPoint(p, 0, -4, 0));
        assertThat(cone.circumscribedSphereTouchingCircles().toList()).singleElement()
            .satisfies(c -> assertThat(c.radius().doubleValue()).isCloseTo(3, within(DELTA)));
        List<FieldVector3<RealNumber, RealNumber>> touches = cone.circumscribedCuboidTouches(UPRIGHT);
        assertPoint(touches.get(1), 3, 4, 0);
        assertPoint(touches.get(2), 0, -4, 0);
        // so flat that the sphere is around the base only
        Cone<RealNumber, RealNumber> flat = new Cone<>(element(8), element(3));
        assertThat(flat.circumscribedSphereTouches()).isEmpty();
        assertThat(flat.circumscribedSphereTouchingCircles()).hasSize(1);
    }

    /**
     * Turned a quarter around the z-axis, the cylinder lies down, so that its circles touch the left and right faces.
     */
    @Test
    void turned() {
        Rotation<RealNumber> quarter = RotationGroup.of(RealField.INSTANCE).rotation(FieldVector3.of(0, 0, 1), element(Math.PI / 2));
        LocatedSolid<RealNumber, RealNumber, Cylinder<RealNumber, RealNumber>> lying =
            new LocatedSolid<>(new Cylinder<>(element(3), element(8)), FieldVector3.of(1, 0, 0), quarter);
        List<FieldVector3<RealNumber, RealNumber>> touches = lying.circumscribedCuboidTouches();
        assertPoint(touches.get(0), -3, 0, 0);
        assertPoint(touches.get(1), 5, 0, 0);
        assertPoint(touches.get(3), 1, 3, 0);
        assertThat(lying.circumscribedSphereTouchingCircles().map(c -> c.center().getX().doubleValue()).sorted().toList())
            .satisfiesExactly(x -> assertThat(x).isCloseTo(-3, within(DELTA)), x -> assertThat(x).isCloseTo(5, within(DELTA)));
    }

    @Test
    void conicalFrustum() {
        // the sphere goes through both circles
        assertThat(new ConicalFrustum<>(element(3), element(2), element(4)).circumscribedSphereTouchingCircles()).hasSize(2);
        // one far wider: around that one only
        assertThat(new ConicalFrustum<>(element(10), element(1), element(1)).circumscribedSphereTouchingCircles()).hasSize(1);
    }

    /**
     * A sphere touches the cube around it in the middle of its faces, also when turned.
     */
    @Test
    void sphere() {
        Rotation<RealNumber> turned = RotationGroup.of(RealField.INSTANCE).rotation(FieldVector3.of(1, 1, 0), element(0.3));
        List<FieldVector3<RealNumber, RealNumber>> touches = new LocatedSolid<>(new Sphere<>(element(2)), FieldVector3.of(1, 0, 0), turned)
            .circumscribedCuboidTouches();
        assertThat(touches).hasSize(6);
        assertPoint(touches.get(0), -1, 0, 0);
        assertPoint(touches.get(1), 3, 0, 0);
        assertPoint(touches.get(4), 1, 0, -2);
        assertPoint(touches.get(5), 1, 0, 2);
    }

    private static void assertPoint(FieldVector3<RealNumber, RealNumber> p, double x, double y, double z) {
        assertThat(p.getX().doubleValue()).isCloseTo(x, within(DELTA));
        assertThat(p.getY().doubleValue()).isCloseTo(y, within(DELTA));
        assertThat(p.getZ().doubleValue()).isCloseTo(z, within(DELTA));
    }
}

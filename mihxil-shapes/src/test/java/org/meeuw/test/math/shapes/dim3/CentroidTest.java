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

import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim3.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

/**
 * The centroids of solids. That of a cone and a pyramid is a quarter of the height above the base, see
 * <a href="https://en.wikipedia.org/wiki/List_of_centroids">Wikipedia: List of centroids</a>.
 */
class CentroidTest {

    private static final double DELTA = 1e-9;

    /**
     * Standing with the base at {@code y = h/2}, the centroid is at {@code y = h/2 − h/4}.
     */
    @Test
    void cone() {
        assertCentroid(new Cone<>(element(3), element(4)).centroid(), 0, 1, 0);
    }

    /**
     * A conical frustum without a top is a cone, and with a top as large as the base a cylinder. In between, it is
     * calculated by us; compared with what the general calculation for polyhedra gives for a frustum of a pyramid of
     * many sides.
     */
    @Test
    void conicalFrustum() {
        assertCentroid(new ConicalFrustum<>(element(3), element(0), element(4)).centroid(), 0, 1, 0);
        assertCentroid(new ConicalFrustum<>(element(3), element(3), element(4)).centroid(), 0, 0, 0);
        // the frustum of a cone of height 8 cut off halfway: R = 2, r = 1, h = 4, so 4 (4 + 4 + 3) / (4 (4 + 2 + 1)) = 11/7
        assertCentroid(new ConicalFrustum<>(element(2), element(1), element(4)).centroid(), 0, 2 - 11d / 7, 0);
    }

    /**
     * The general calculation from the faces: for a pyramid a quarter of the height above the base, which is at
     * {@code y = h/2}, for a cube its middle.
     */
    @Test
    void polyhedra() {
        assertCentroid(new Pyramid<>(4, element(2), element(3)).centroid(), 0, 0.75, 0);
        assertCentroid(new Pyramid<>(7, element(2), element(5)).centroid(), 0, 1.25, 0);
        assertCentroid(new RectangularCuboid<>(element(2), element(3), element(4)).centroid(), 0, 0, 0);
    }

    /**
     * Turned around its centroid, a solid's centroid stays where it is.
     */
    @Test
    void rotateAroundCentroid() {
        RotationGroup<RealNumber> group = RotationGroup.of(RealField.INSTANCE);
        LocatedSolid<RealNumber, RealNumber, Cone<RealNumber, RealNumber>> located =
            new LocatedSolid<>(new Cone<>(element(3), element(4)), FieldVector3.of(element(10), element(20), element(30)),
                group.rotation(FieldVector3.of(element(1), element(0), element(0)), element(0.5)));
        LocatedSolid<RealNumber, RealNumber, Cone<RealNumber, RealNumber>> turned =
            located.rotate(group.rotation(FieldVector3.of(element(0), element(1), element(1)), element(1)), located.shape().centroid());
        FieldVector3<RealNumber, RealNumber> before = located.centroid();
        assertCentroid(turned.centroid(), before.getX().doubleValue(), before.getY().doubleValue(), before.getZ().doubleValue());
        assertThat(turned.location()).isNotEqualTo(located.location());
    }

    private static void assertCentroid(FieldVector3<RealNumber, RealNumber> centroid, double x, double y, double z) {
        assertThat(centroid.getX().doubleValue()).as("x of " + centroid).isCloseTo(x, within(DELTA));
        assertThat(centroid.getY().doubleValue()).as("y of " + centroid).isCloseTo(y, within(DELTA));
        assertThat(centroid.getZ().doubleValue()).as("z of " + centroid).isCloseTo(z, within(DELTA));
    }
}

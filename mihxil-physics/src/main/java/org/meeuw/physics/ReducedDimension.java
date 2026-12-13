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
package org.meeuw.physics;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;

/**
 * Marks a {@link Dimension} type of a system in which the vacuum permittivity ε₀ is dimensionless (like Gaussian
 * CGS). Such a system has no independent dimension for electric current: charge is expressed in mechanical
 * dimensions, e.g. statC = g<sup>½</sup>·cm<sup>3/2</sup>·s<sup>-1</sup>.
 * <p>
 * Physical dimension vectors that differ by a multiple of the dimension of ε₀ are then equivalent, and
 * conversion between them is done with a factor of (4πε₀)<sup>k</sup>.
 *
 * @since 1.0
 */
public interface ReducedDimension extends Dimension {

    /**
     * The dimension of ε₀ (A²s⁴kg⁻¹m⁻³) in the order of {@link org.meeuw.physics.si.SIDimension}.
     */
    Fraction[] PERMITTIVITY = Dimension.fractions(-3, -1, 4, 2, 0, 0, 0);

    /** Index of the electric current in the physical dimension vector. */
    int CURRENT = 3;

    /**
     * If {@code from} and {@code to} differ by a multiple <em>k</em> of the dimension of ε₀, and one of them is
     * expressed in a {@link ReducedDimension} system, returns <em>k</em>. Otherwise {@code null}.
     */
    static Fraction permittivityPower(Units from, Units to) {
        return permittivityPower(from, to, false);
    }

    /**
     * @param reducedTarget treat {@code to} as reduced, regardless of its own type
     */
    static Fraction permittivityPower(Units from, Units to, boolean reducedTarget) {
        if (!reducedTarget && !from.isReduced() && !to.isReduced()) {
            return null;
        }
        Fraction[] source = from.getPhysicalDimensions().getExponents();
        Fraction[] target = to.getPhysicalDimensions().getExponents();
        Fraction k = target[CURRENT].minus(source[CURRENT]).dividedBy(Fraction.of(2));
        for (int i = 0; i < source.length; i++) {
            if (!target[i].minus(source[i]).equals(PERMITTIVITY[i].times(k))) {
                return null;
            }
        }
        return k;
    }

    /**
     * The factor (4πε₀)<sup>k</sup> to multiply a value with when it is re-expressed in dimensions that
     * differ <em>k</em> times the dimension of ε₀.
     */
    static RealNumber permittivityFactor(Fraction k) {
        RealNumber fourPiEpsilon0 = PhysicalConstant.epsilon0.get().times(DoubleElement.exactly(4 * Math.PI));
        return k.powerOf(fourPiEpsilon0);
    }
}

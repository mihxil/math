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

import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

/**
 * Marks a {@link Dimension} type of a system in which the vacuum permittivity ε₀ (like Gaussian CGS) or the
 * vacuum permeability μ₀ (like electromagnetic CGS) is dimensionless. Such a system has no independent dimension
 * for electric current: charge is expressed in mechanical dimensions, e.g.
 * statC = g<sup>½</sup>·cm<sup>3/2</sup>·s<sup>-1</sup>.
 * <p>
 * Physical dimension vectors that differ by a multiple of the dimension of that constant are then equivalent, and
 * conversion between them is done with a factor of (4πε₀)<sup>k</sup> or (μ₀/4π)<sup>k</sup>.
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
     * The dimension of μ₀ (kg·m·s⁻²·A⁻²), which is dimensionless in electromagnetic CGS.
     */
    Fraction[] PERMEABILITY = Dimension.fractions(1, 1, -2, -2, 0, 0, 0);

    /**
     * If {@code from} and {@code to} differ by a multiple <em>k</em> of the dimension of ε₀ (or of μ₀), and one
     * of them is expressed in a {@link ReducedDimension} system, returns the factor to multiply a value with when
     * re-expressing it: (4πε₀)<sup>k</sup> or (μ₀/4π)<sup>k</sup>. Otherwise {@code null}.
     */
    static RealNumber reductionFactor(Units from, Units to) {
        return reductionFactor(from, to, false);
    }

    /**
     * @param reducedTarget treat {@code to} as reduced, regardless of its own type
     */
    static RealNumber reductionFactor(Units from, Units to, boolean reducedTarget) {
        if (!reducedTarget && !from.isReduced() && !to.isReduced()) {
            return null;
        }
        Fraction[] source = from.getPhysicalDimensions().getExponents();
        Fraction[] target = to.getPhysicalDimensions().getExponents();
        Fraction k = power(source, target, PERMITTIVITY);
        if (k != null) {
            RealNumber fourPiEpsilon0 = PhysicalConstant.epsilon0.get().times(DoubleElement.exactly(4 * Math.PI));
            return k.powerOf(fourPiEpsilon0);
        }
        k = power(source, target, PERMEABILITY);
        if (k != null) {
            RealNumber mu0Over4Pi = PhysicalConstant.mu0.get().dividedBy(DoubleElement.exactly(4 * Math.PI));
            return k.powerOf(mu0Over4Pi);
        }
        return null;
    }

    private static Fraction power(Fraction[] source, Fraction[] target, Fraction[] constant) {
        Fraction k = target[CURRENT].minus(source[CURRENT]).dividedBy(constant[CURRENT]);
        for (int i = 0; i < source.length; i++) {
            if (!target[i].minus(source[i]).equals(constant[i].times(k))) {
                return null;
            }
        }
        return k;
    }
}

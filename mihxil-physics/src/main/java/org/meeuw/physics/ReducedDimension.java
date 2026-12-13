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
     * Which constant is made dimensionless by a reduced system. Only that constant is used when converting.
     */
    enum Convention {
        /** ε₀ is dimensionless, e.g. Gaussian CGS. */
        PERMITTIVITY(Dimension.fractions(-3, -1, 4, 2, 0, 0, 0)),
        /** μ₀ is dimensionless, e.g. electromagnetic CGS. */
        PERMEABILITY(Dimension.fractions(1, 1, -2, -2, 0, 0, 0));

        private final Fraction[] constant;

        Convention(Fraction[] constant) {
            this.constant = constant;
        }

        /** The dimension of the constant, in the order of {@link org.meeuw.physics.si.SIDimension}. */
        public Fraction[] constant() {
            return constant.clone();
        }
    }

    /**
     * The convention of the system this dimension belongs to.
     */
    Convention getConvention();

    /**
     * The convention of a dimension type, or {@code null} if it is not a {@link ReducedDimension}.
     */
    static Convention conventionOf(Class<?> dimensionType) {
        if (dimensionType != null && ReducedDimension.class.isAssignableFrom(dimensionType)) {
            Object[] constants = dimensionType.getEnumConstants();
            if (constants != null && constants.length > 0) {
                return ((ReducedDimension) constants[0]).getConvention();
            }
        }
        return null;
    }

    /** Index of the electric current in the physical dimension vector. */
    int CURRENT = 3;

    /**
     * If {@code from} and {@code to} differ by a multiple <em>k</em> of the dimension of the constant made
     * dimensionless by the {@link Convention} of the reduced system involved, returns the factor to multiply a value
     * with when re-expressing it: (4πε₀)<sup>k</sup> or (μ₀/4π)<sup>k</sup>. Otherwise {@code null}.
     */
    static RealNumber reductionFactor(Units from, Units to) {
        return reductionFactor(from, to, null);
    }

    /**
     * @param target the convention of the target system, for when {@code to} cannot tell itself (e.g. because it is dimensionless)
     */
    static RealNumber reductionFactor(Units from, Units to, Convention target) {
        Convention convention = from.getReduction();
        for (Convention other : new Convention[] {to.getReduction(), target}) {
            if (other != null) {
                if (convention != null && convention != other) {
                    return null;
                }
                convention = other;
            }
        }
        if (convention == null) {
            return null;
        }
        Fraction[] source = from.getPhysicalDimensions().getExponents();
        Fraction[] destination = to.getPhysicalDimensions().getExponents();
        Fraction[] constant = convention.constant();
        Fraction k = destination[CURRENT].minus(source[CURRENT]).dividedBy(constant[CURRENT]);
        for (int i = 0; i < source.length; i++) {
            if (!destination[i].minus(source[i]).equals(constant[i].times(k))) {
                return null;
            }
        }
        if (convention == Convention.PERMITTIVITY) {
            return k.powerOf(PhysicalConstant.epsilon0.get().times(DoubleElement.exactly(4 * Math.PI)));
        }
        return k.powerOf(PhysicalConstant.mu0.get().dividedBy(DoubleElement.exactly(4 * Math.PI)));
    }
}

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
package org.meeuw.test.physics;

import org.junit.jupiter.api.Test;

import org.meeuw.physics.*;
import org.meeuw.physics.gaussian.GaussianDimension;
import org.meeuw.physics.gaussian.GaussianUnits;
import org.meeuw.physics.gaussian.GaussianUnits.GaussianUnit;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for {@link GaussianUnits}: a system with only six base units and fractional exponents, in which ε₀ is
 * dimensionless. The generic round-trip tests are inherited from {@link SystemOfMeasurementsTheory}.
 */
class GaussianUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return GaussianUnits.INSTANCE;
    }

    /** One coulomb is about 2.998·10⁹ statC (c/10 in the usual statement). */
    @Test
    void coulombInStatCoulomb() {
        PhysicalNumber coulomb = new Measurement(exactly(1), Units.of(SIUnit.A, SIUnit.s));
        PhysicalNumber inGaussian = coulomb.toUnits(GaussianUnits.INSTANCE).toUnits(GaussianUnits.statC);
        assertThat(inGaussian.get().doubleValue()).isCloseTo(2.99792458e9, org.assertj.core.data.Percentage.withPercentage(1e-4));
    }

    /** And the other way around. */
    @Test
    void statCoulombInCoulomb() {
        PhysicalNumber statC = new Measurement(exactly(1), GaussianUnits.statC);
        assertThat(statC.toUnits(SIUnit.A, SIUnit.s).get().doubleValue()).isCloseTo(3.3356409519e-10, org.assertj.core.data.Percentage.withPercentage(1e-4));
    }

    /** Charge needs fractional exponents. */
    @Test
    void chargeHasFractionalExponents() {
        PhysicalNumber charge = new Measurement(exactly(1), SIUnit.A.times(SIUnit.s)).toUnits(GaussianUnits.INSTANCE);
        assertThat(charge.getUnitsAsString()).isEqualTo("cm³⁄₂·g¹⁄₂·s⁻¹");
    }

    /** ε₀ becomes dimensionless, 1/(4π). */
    @Test
    void permittivityIsDimensionless() {
        PhysicalNumber epsilon0 = PhysicalConstant.epsilon0.toUnits(GaussianUnits.INSTANCE);
        assertThat(epsilon0.getUnits().getPhysicalDimensions()).isEqualTo(Units.DIMENSIONLESS.getPhysicalDimensions());
        assertThat(epsilon0.get().doubleValue()).isCloseTo(1 / (4 * Math.PI), org.assertj.core.data.Percentage.withPercentage(1e-9));
    }

    /** A non-SI system with too few base units and no projection opts out with a {@link DimensionRankException}. */
    @Test
    void dimensionRankException() {
        SystemOfMeasurements<GaussianDimension> fewer = new SystemOfMeasurements<>() {
            @Override
            public Class<GaussianDimension> getDimensionType() {
                return GaussianDimension.class;
            }
            @Override
            public Unit<GaussianDimension> forDimension(GaussianDimension d) {
                return GaussianUnit.values()[d.ordinal()];
            }
            @Override
            public java.util.List<? extends BaseUnit<GaussianDimension>> getBaseUnits() {
                return java.util.List.of(GaussianUnit.cm);
            }
        };
        PhysicalNumber ampere = new Measurement(exactly(1), SIUnit.A);
        assertThatThrownBy(() -> ampere.toUnits(fewer)).isInstanceOf(DimensionRankException.class);
    }

    /** Mechanical CGS units are known in this system too, so they remain as they are. */
    @Test
    void mechanicalUnits() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("3 erg/s").toUnits(GaussianUnits.INSTANCE).getUnitsAsString()).isEqualTo("erg·s⁻¹");
        assertThat(new Measurement(exactly(2), GaussianUnits.dyne).toUnits(GaussianUnits.INSTANCE).getUnitsAsString()).isEqualTo("dyn");
        assertThat(GaussianUnits.INSTANCE.forQuantity(Quantity.ENERGY)).isEqualTo(GaussianUnits.erg);
        assertThat(new Measurement(exactly(1), SI.J).toUnits(GaussianUnits.INSTANCE).getUnitsAsString()).isEqualTo("cm²·g·s⁻²");
    }
}

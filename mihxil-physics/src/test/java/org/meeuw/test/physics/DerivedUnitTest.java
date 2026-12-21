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

import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.physics.*;
import org.meeuw.physics.gaussian.GaussianUnits;
import org.meeuw.physics.si.SIDimension;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for {@link DerivedUnit}, mainly for units of a system in which a constant is dimensionless (a
 * {@link ReducedDimension.Convention}). Those can't keep track of their parts, like other units do.
 */
class DerivedUnitTest {

    /** Two metres, in a system where ε₀ is dimensionless. */
    final DerivedUnit<SIDimension> reduced = DerivedUnit.<SIDimension>builder()
        .siFactor(exactly(2))
        .name("r")
        .exponents(new int[] {1, 0, 0, 0, 0, 0, 0})
        .reduction(ReducedDimension.Convention.PERMITTIVITY)
        .build();

    @Test
    void timesKeepsReduction() {
        Units product = reduced.times(SIUnit.m);

        assertThat(product).isInstanceOf(DerivedUnit.class);
        assertThat(product.toString()).isEqualTo("r·m");
        assertThat(product.getSIFactor().doubleValue()).isEqualTo(2d);
        assertThat(product.getPhysicalDimensions()).isEqualTo(Units.of(SIUnit.m, SIUnit.m).getPhysicalDimensions());
        assertThat(product.getReduction()).isEqualTo(ReducedDimension.Convention.PERMITTIVITY);
    }

    @Test
    void reciprocal() {
        Units reciprocal = reduced.reciprocal();

        assertThat(reciprocal.toString()).isEqualTo("r⁻¹");
        assertThat(reciprocal.getSIFactor().doubleValue()).isEqualTo(0.5);
        assertThat(reciprocal.getPhysicalDimensions()).isEqualTo(SIUnit.m.reciprocal().getPhysicalDimensions());
        assertThat(reciprocal.getReduction()).isEqualTo(ReducedDimension.Convention.PERMITTIVITY);

        assertThat(reduced.times(SIUnit.m).reciprocal().toString()).isEqualTo("(r·m)⁻¹");
    }

    @Test
    void timesReciprocalIsDimensionless() {
        assertThat(reduced.times(reduced.reciprocal())).isSameAs(Units.DIMENSIONLESS);
    }

    @Test
    void reciprocalOfOneIsDimensionless() {
        DerivedUnit<SIDimension> one = DerivedUnit.<SIDimension>builder()
            .name("one")
            .exponents(new int[7])
            .reduction(ReducedDimension.Convention.PERMITTIVITY)
            .build();
        assertThat(one.reciprocal()).isSameAs(Units.DIMENSIONLESS);
    }

    /** ε₀ is dimensionless in Gaussian units, and remains so when squared. */
    @Test
    void permittivityInGaussianUnitsSquared() {
        Units epsilon0 = PhysicalConstant.epsilon0.toUnits(GaussianUnits.INSTANCE).getUnits();
        assertThat(epsilon0.getReduction()).isEqualTo(ReducedDimension.Convention.PERMITTIVITY);

        Units squared = epsilon0.times(SIUnit.m).times(epsilon0);
        assertThat(squared.getPhysicalDimensions()).isEqualTo(SIUnit.m.getPhysicalDimensions());
        assertThat(squared.getReduction()).isEqualTo(ReducedDimension.Convention.PERMITTIVITY);
    }

    @Test
    void timesInt() {
        assertThat(reduced.times(1)).isSameAs(reduced);

        DerivedUnit<SIDimension> times3 = reduced.times(3);
        assertThat(times3.toString()).isEqualTo("r·3");
        assertThat(times3.getSIFactor().doubleValue()).isEqualTo(6d);
        assertThat(times3.getReduction()).isEqualTo(ReducedDimension.Convention.PERMITTIVITY);
    }

    @Test
    void builder() {
        DerivedUnit<SIDimension> unit = DerivedUnit.<SIDimension>builder()
            .name("dm²")
            .description("square decimetre")
            .unitExponent(new UnitExponent<>(SIUnit.m, 2))
            .siFactor(exactly(0.01))
            .siOffset(exactly(1))
            .quantities(List.of(Quantity.AREA))
            .build();

        assertThat(unit.getName()).isEqualTo("dm²");
        assertThat(unit.getDescriptionText()).isEqualTo("square decimetre");
        assertThat(unit.getPhysicalDimensions()).isEqualTo(Units.of(SIUnit.m, SIUnit.m).getPhysicalDimensions());
        assertThat(unit.getSIFactor().doubleValue()).isEqualTo(0.01);
        assertThat(unit.getSIOffset().doubleValue()).isEqualTo(1d);
        assertThat(unit.getQuantities()).containsExactly(Quantity.AREA);
        assertThat(unit.getReduction()).isNull();
    }
}

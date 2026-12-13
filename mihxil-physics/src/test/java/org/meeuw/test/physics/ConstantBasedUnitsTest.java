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
import org.junit.jupiter.api.Nested;

import org.meeuw.physics.*;
import org.meeuw.physics.atomic.AtomicUnits;
import org.meeuw.physics.geometrized.GeometrizedUnits;
import org.meeuw.physics.planck.PlanckSystem;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.physics.stoney.StoneyUnits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for the systems that take fundamental constants as base units. Every system also gets the generic
 * round-trip tests from {@link SystemOfMeasurementsTheory}, via the nested classes.
 */
class ConstantBasedUnitsTest {

    static PhysicalNumber one(SIUnit unit, SystemOfMeasurements<?> system) {
        return new Measurement(exactly(1), unit).toUnits(system);
    }

    @Nested
    class Atomic implements SystemOfMeasurementsTheory {
        @Override
        public SystemOfMeasurements<?> system() {
            return AtomicUnits.INSTANCE;
        }

        /** The Bohr radius is 5.29177·10⁻¹¹ m, so a metre is 1.88973·10¹⁰ bohr. */
        @Test
        void metreInBohr() {
            PhysicalNumber metre = one(SIUnit.m, AtomicUnits.INSTANCE);
            assertThat(metre.getUnitsAsString()).isEqualTo("mₑ⁻¹·e⁻²·ħ²·4πε₀");
            assertThat(metre.get().doubleValue()).isCloseTo(1.8897261246e10, withPercentage(1e-6));
        }

        /** The Hartree energy is 4.3597447·10⁻¹⁸ J. */
        @Test
        void jouleInHartree() {
            PhysicalNumber joule = new Measurement(exactly(1), SIUnit.kg.times(SIUnit.m.pow(2)).per(SIUnit.s.pow(2)))
                .toUnits(AtomicUnits.INSTANCE);
            assertThat(joule.get().doubleValue()).isCloseTo(1 / 4.3597447222071e-18, withPercentage(1e-6));
        }
    }

    @Nested
    class Geometrized implements SystemOfMeasurementsTheory {
        @Override
        public SystemOfMeasurements<?> system() {
            return GeometrizedUnits.INSTANCE;
        }

        /** In geometrized units, 1 kg = G/c² m = 7.4261·10⁻²⁸ m. */
        @Test
        void kilogramIsLength() {
            PhysicalNumber kilogram = one(SIUnit.kg, GeometrizedUnits.INSTANCE);
            assertThat(kilogram.getUnitsAsString()).isEqualTo("c²·G⁻¹·m");
            assertThat(kilogram.get().doubleValue()).isCloseTo(7.4261e-28, withPercentage(1e-2));
        }
    }

    @Nested
    class Stoney implements SystemOfMeasurementsTheory {
        @Override
        public SystemOfMeasurements<?> system() {
            return StoneyUnits.INSTANCE;
        }

        /** The Stoney length is e·√(G/(4πε₀))/c² ≈ 1.38·10⁻³⁶ m. */
        @Test
        void stoneyLength() {
            PhysicalNumber metre = one(SIUnit.m, StoneyUnits.INSTANCE);
            assertThat(1 / metre.get().doubleValue()).isCloseTo(1.3807e-36, withPercentage(0.1));
        }
    }

    @Nested
    class Planck implements SystemOfMeasurementsTheory {
        @Override
        public SystemOfMeasurements<?> system() {
            return PlanckSystem.INSTANCE;
        }

        /** The Planck length is 1.616255·10⁻³⁵ m. */
        @Test
        void planckLength() {
            PhysicalNumber metre = one(SIUnit.m, PlanckSystem.INSTANCE);
            assertThat(1 / metre.get().doubleValue()).isCloseTo(1.616255e-35, withPercentage(1e-3));
        }
    }
}

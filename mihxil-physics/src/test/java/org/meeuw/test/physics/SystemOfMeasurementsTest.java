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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import net.jqwik.api.Arbitrary;
import net.jqwik.api.Assume;
import net.jqwik.api.Combinators;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.physics.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

import org.meeuw.physics.atomic.AtomicUnits;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.natural.NaturalUnits;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

/**
 * Property tests (jqwik) that combine systems and constants at random, complementing the per-system tests that
 * implement {@link SystemOfMeasurementsTheory}.
 * <p>
 * They run against all systems that are registered, so modules that provide more of them extend this class.
 */
public class SystemOfMeasurementsTest {

    /** Systems that can express all fundamental constants: SI, CGS and Planck. */
    @Provide
    protected Arbitrary<SystemOfMeasurements<?>> siSystems() {
        return Arbitraries.of(
            SI.INSTANCE,
            CGS.INSTANCE,
            Planck.INSTANCE
        );
    }

    /** A selection of fundamental constants with different dimensions. */
    @Provide
    Arbitrary<PhysicalConstant> constants() {
        return Arbitraries.of(
            PhysicalConstant.c,
            PhysicalConstant.h,
            PhysicalConstant.hbar,
            PhysicalConstant.G,
            PhysicalConstant.kB
        );
    }

    /**
     * Converts a constant into an arbitrary system and back: via SI, and via the constant's own units. Both must give
     * the original value, whichever basis (also a non-axis-aligned one like 7C) the system uses.
     */
    @Property
    void physicalConstantsRoundTrip(
        @ForAll("siSystems") SystemOfMeasurements<?> system,
        @ForAll("constants") PhysicalConstant constant) {
        PhysicalNumber inSystem = constant.toUnits(system);

        assertThat(inSystem.toUnits(SI.INSTANCE).eq(constant)).isTrue();
        assertThat(inSystem.toUnits(constant.getUnits()).eq(constant)).isTrue();
    }

    /**
     * A {@link ReducedDimension reduced} system (Gaussian, EMU) has no dimension for electric current, so a number
     * expressed in it has lost the information how to bring the current back. Only the way back to SI is defined
     * (when asked for explicit units, the value then gets the right factor of ε₀ or μ₀); going on to another system
     * is ambiguous.
     */
    static boolean isSafeHop(SystemOfMeasurements<?> from, SystemOfMeasurements<?> to) {
        return !ReducedDimension.class.isAssignableFrom(from.getDimensionType())
            || to == from;
    }

    /** Every system of measurements. */
    @Provide
    Arbitrary<SystemOfMeasurements<?>> allSystems() {
        return Arbitraries.of(SystemsOfMeasurements.INSTANCE.stream().collect(Collectors.toList()));
    }

    /** Measurements with a random value and random (small) exponents of the SI base units. */
    @Provide
    Arbitrary<PhysicalNumber> measurements() {
        Arbitrary<Integer> exponent = Arbitraries.integers().between(-1, 1);
        return Combinators.combine(
            Arbitraries.doubles().between(0.5, 100),
            exponent.list().ofSize(SIUnit.values().length)
        ).as((value, exponents) -> {
            Units units = Units.DIMENSIONLESS;
            for (int i = 0; i < exponents.size(); i++) {
                if (exponents.get(i) != 0) {
                    units = units.times(SIUnit.values()[i].pow(exponents.get(i)));
                }
            }
            return new Measurement(exactly(value), units);
        });
    }

    /**
     * Converts a quantity from SI into one system, from there into another system, and finally back to the original units. This must
     * give the original quantity, so conversions between any two systems are consistent. A system that cannot
     * express the quantity ({@link DimensionRankException}), or for which the value overflows a double, is skipped.
     */
    @Property
    void roundTripBetweenSystems(
        @ForAll("measurements") PhysicalNumber measurement,
        @ForAll("allSystems") SystemOfMeasurements<?> first,
        @ForAll("allSystems") SystemOfMeasurements<?> second) {
        Assume.that(isSafeHop(first, second));
        PhysicalNumber back;
        try {
            back = measurement.toUnits(first).toUnits(second).toUnits(measurement.getUnits());
        } catch (DimensionRankException | IllegalPowerException e) {
            Assume.that(false);
            return;
        }
        assertThat(back.eq(measurement))
            .as("%s via %s and %s gave %s", measurement, first.getClass().getSimpleName(), second.getClass().getSimpleName(), back)
            .isTrue();
    }

    /**
     * The factors of the individual atomic units overflow a double when just multiplied in order, though their product is
     * an ordinary number.
     */
    @Example
    void intermediateFactorsDontOverflow() {
        Units units = SIUnit.m.per(SIUnit.kg).times(SIUnit.s).per(SIUnit.A).times(SIUnit.K);
        PhysicalNumber measurement = new Measurement(exactly(3.33), units);
        PhysicalNumber atomic = measurement.toUnits(AtomicUnits.INSTANCE);

        assertThat(atomic.getUnits().getSIFactor().doubleValue()).isFinite().isPositive();
        assertThat(atomic.getUnits().toString()).contains("mₑ");
        assertThat(atomic.toUnits(units).eq(measurement)).isTrue();
    }

    /** Converting directly to a system or via another system gives the same result. */
    @Property
    void conversionIsPathIndependent(
        @ForAll("measurements") PhysicalNumber measurement,
        @ForAll("allSystems") SystemOfMeasurements<?> via,
        @ForAll("allSystems") SystemOfMeasurements<?> target) {
        Assume.that(isSafeHop(via, target));
        PhysicalNumber direct;
        PhysicalNumber indirect;
        try {
            direct = measurement.toUnits(target);
            indirect = measurement.toUnits(via).toUnits(target);
        } catch (DimensionRankException | IllegalPowerException e) {
            Assume.that(false);
            return;
        }
        assertThat(indirect.eq(direct))
            .as("%s to %s directly: %s, via %s: %s", measurement, target.getClass().getSimpleName(), direct, via.getClass().getSimpleName(), indirect)
            .isTrue();
    }

    @Example
    void parseOutputOfAllSystems() {
        for (UnitsConfiguration.Notation notation : UnitsConfiguration.Notation.values()) {
            ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withNotation(notation), this::assertOutputCanBeParsed);
        }
    }

    private void assertOutputCanBeParsed() {
        List<String> failures = new ArrayList<>();
        SystemsOfMeasurements.INSTANCE.stream().forEach(system -> {
            for (PhysicalConstant constant : PhysicalConstant.all()) {
                PhysicalNumber converted;
                try {
                    converted = constant.toUnits(system);
                } catch (DimensionsMismatchException | org.meeuw.math.exceptions.IllegalPowerException e) {
                    // not expressible in this system
                    continue;
                }
                try {
                    // symbols that are ambiguous between systems are read as in the system of the output
                    PhysicalNumber parsed = ConfigurationService.withAspect(UnitsConfiguration.class,
                        c -> c.withPreferredSystem(system), () -> PhysicalNumbers.INSTANCE.fromString(converted.toString()));
                    // reduced systems lost information (e.g. the current), so the value cannot be recovered
                    boolean lossless = !ReducedDimension.class.isAssignableFrom(system.getDimensionType())
                        && !(system instanceof NaturalUnits);
                    if (lossless) {
                        // if the units are uncertain (e.g. the Egyptian ones), the output is rounded accordingly
                        double uncertainty = converted.isExact() ? 0 : 100 * converted.doubleUncertainty() / Math.abs(converted.doubleValue());
                        assertThat(parsed.toUnits(SI.INSTANCE).doubleValue())
                            .isCloseTo(constant.doubleValue(), withinPercentage(Math.max(1e-2, uncertainty)));
                    }
                } catch (RuntimeException | AssertionError e) {
                    failures.add(system.getClass().getSimpleName() + " " + constant.getSymbol() + ": '" + converted + "' " + e.getMessage());
                }
            }
        });
        assertThat(failures).isEmpty();
    }
}

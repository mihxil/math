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

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.stream.Stream;
import java.util.logging.Logger;

import org.junit.jupiter.api.Assumptions;
import org.meeuw.physics.DimensionRankException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.ParameterizedTest;

import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;


/**
 * Contract that every {@link SystemOfMeasurements} must satisfy. A test class for a system implements this
 * interface and only has to provide {@link #system()}; the inherited tests then run against that system.
 * <p>
 * The idea behind both tests is the same: express something in the system's units and convert it back. If the
 * system's base units are a consistent basis of the dimension space, nothing may get lost on the way.
 * <p>
 * {@code PER_CLASS} lifecycle is required because {@link #canonicalBaseUnits()} is an instance method
 * ({@code @MethodSource} can only call instance methods in that mode), and it needs {@link #system()}.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public interface SystemOfMeasurementsTheory {

    Logger LOG = Logger.getLogger(SystemOfMeasurementsTheory.class.getName());

    /**
     * The system under test.
     */
    SystemOfMeasurements<?> system();


    /**
     * Converts to this system. A system that cannot represent the dimensions (it throws a
     * {@link DimensionRankException}) opts out of the test.
     */
    default PhysicalNumber inSystem(PhysicalNumber number) {
        try {
            return number.toUnits(system());
        } catch (DimensionRankException e) {
            return Assumptions.abort("Opted out: " + e.getMessage());
        }
    }

    /**
     * For every base unit of the system: take '1 of that unit', express it in SI and then back in this system's
     * units. The result must have the original value and be expressed in the original base unit again.
     */
    @ParameterizedTest
    @MethodSource("canonicalBaseUnits")
    default void baseUnitsRoundTrip(BaseUnit<?> baseUnit) {
        PhysicalNumber one = new Measurement(exactly(1), baseUnit);
        PhysicalNumber inSI = one.toUnits(SI.INSTANCE);
        PhysicalNumber back = inSystem(inSI);

        LOG.info(() -> one + " = " + inSI + " (SI) = " + back);

        assertThat(back.eq(one)).isTrue();
        assertThat(back.toUnits(baseUnit).eq(one)).isTrue();
    }

    /**
     * The other direction: for every SI base unit, express '1 of it' in this system's units and convert it back to
     * SI. This is where a system with a different basis (like the 7C system, which uses speed, energy and frequency
     * instead of length, mass and time) has to solve for the right combination of its own base units.
     */
    @ParameterizedTest
    @EnumSource(SIUnit.class)
    default void siBaseUnitsRoundTrip(SIUnit siUnit) {
        PhysicalNumber one = new Measurement(exactly(1), siUnit);
        PhysicalNumber inSystem = inSystem(one);

        LOG.info(() -> one + " = " + inSystem + " (" + system().getClass().getSimpleName() + ")");

        assertThat(inSystem.toUnits(siUnit).eq(one)).isTrue();
    }

    /**
     * Units can be parsed by their aliases too, also if no preferred system is configured.
     */
    @Test
    default void aliasesCanBeParsed() {
        system().getAliases().forEach((alias, unit) ->
            assertThat(UnitsParser.parse(alias).toString()).isEqualTo(unit.toString()));
    }

    /**
     * For every {@link PhysicalConstant} (c, h, G, ...): express it in this system's units and convert it back to
     * the constant's own units. The result must equal the original constant, which only works if the system can
     * represent every dimension combination of the constants.
     * <p>
     * The {@code MethodSource} name is fully qualified because static interface methods are not inherited by the
     * implementing test classes.
     */
    @ParameterizedTest
    @MethodSource("org.meeuw.test.physics.SystemOfMeasurementsTheory#physicalConstants")
    default void physicalConstantsRoundTrip(PhysicalConstant constant) {
        PhysicalNumber inSystem = inSystem(constant);

        LOG.info(() -> constant.getSymbol() + " (" + constant.get() + " " + constant.getUnitsAsString() + ") = " + inSystem);
        assertThat(inSystem.toUnits(constant.getUnits()).eq(constant)).isTrue();
    }


    /**
     * All public static {@link PhysicalConstant} fields of {@link PhysicalConstant}, found by reflection, so new
     * constants are tested automatically.
     */
    static Stream<PhysicalConstant> physicalConstants() {
        return Arrays.stream(PhysicalConstant.class.getFields())
            .filter(field -> Modifier.isStatic(field.getModifiers()))
            .filter(field -> field.getType() == PhysicalConstant.class)
            .map(SystemOfMeasurementsTheory::getConstant);
    }

    /**
     * The arguments for {@link #baseUnitsRoundTrip(BaseUnit)}: the base units of {@link #system()}, without
     * duplicates for the same dimension (see {@link #isCanonicalBaseUnit(BaseUnit)}).
     */
    default Stream<BaseUnit<?>> canonicalBaseUnits() {
        return system().getBaseUnits().stream()
            .filter(SystemOfMeasurementsTheory::isCanonicalBaseUnit)
            .map(unit -> (BaseUnit<?>) unit);
    }

    /**
     * Whether the system itself would choose this unit for its dimension. E.g. Planck charge is a base unit of
     * the Planck system, but the Planck system expresses electric current as charge per time, so Planck charge
     * would not survive a round trip as a 'current'.
     */
    private static <D extends Dimension> boolean isCanonicalBaseUnit(BaseUnit<D> baseUnit) {
        return baseUnit.getSystem().forDimension(baseUnit.getDimension())
            .getDimensions().equals(baseUnit.getDimensions());
    }

    /** Reads the value of a static constant field. */
    private static PhysicalConstant getConstant(Field field) {
        try {
            return (PhysicalConstant) field.get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read " + field, e);
        }
    }
}

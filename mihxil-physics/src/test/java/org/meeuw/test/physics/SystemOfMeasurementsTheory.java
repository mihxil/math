package org.meeuw.test.physics;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.stream.Stream;
import java.util.logging.Logger;

import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.ParameterizedTest;

import org.meeuw.physics.*;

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
interface SystemOfMeasurementsTheory {

    Logger LOG = Logger.getLogger(SystemOfMeasurementsTheory.class.getName());

    /**
     * The system under test.
     */
    SystemOfMeasurements<?> system();


    /**
     * For every base unit of the system: take '1 of that unit', express it in the system's units
     * ({@link PhysicalNumber#toUnits(SystemOfMeasurements)}) and convert it back to the base unit. The result must
     * equal the original.
     */
    @ParameterizedTest
    @MethodSource("canonicalBaseUnits")
    default void baseUnitsRoundTrip(BaseUnit<?> baseUnit) {
        PhysicalNumber one = new Measurement(exactly(1), baseUnit);
        PhysicalNumber inSystem = one.toUnits(system());

        LOG.info(() -> one + ": -> " + system().getClass().getSimpleName() + ": " + inSystem);

        assertThat(inSystem.toUnits(baseUnit).eq(one)).isTrue();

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
        PhysicalNumber inSystem = constant.toUnits(system());

        LOG.info(() -> system().getClass().getSimpleName() + ": " + constant.getSymbol() + " = " + inSystem);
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

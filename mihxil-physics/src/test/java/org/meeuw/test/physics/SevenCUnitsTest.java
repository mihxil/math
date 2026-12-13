package org.meeuw.test.physics;

import org.junit.jupiter.api.Test;

import org.meeuw.physics.SI;
import org.meeuw.physics.SevenCUnits;
import org.meeuw.physics.SevenCDimension;
import org.meeuw.physics.SystemOfMeasurements;
import org.meeuw.physics.Measurement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Tests for the {@link SevenCUnits} 'system of units', which uses seven base units (c, cal, middle C, ...) whose
 * dimensions (speed, energy, frequency, ...) are not the SI axes but combinations of them. The generic
 * round-trip tests are inherited from {@link SystemOfMeasurementsTheory}.
 */
class SevenCUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return SevenCUnits.INSTANCE;
    }

    /** There are seven base units, and the speed dimension is expressed in {@code c}. */
    @Test
    void definesSevenBaseUnits() {
        assertThat(SevenCUnits.INSTANCE.getBaseUnits()).hasSize(7);
        assertThat(SevenCUnits.INSTANCE.forDimension(SevenCDimension.SPEED).getSymbol()).isEqualTo("c");
    }

    /** Speed times frequency is expressed purely in 7C base units. */
    @Test
    void composesUnitsFromTheSevenCBaseUnits() {
        assertThat(SevenCUnits.INSTANCE.forDimensions(
            SevenCDimension.SPEED,
            SevenCDimension.FREQUENCY).toString()).isEqualTo("c·C₄");
    }

    /**
     * The 7C base units, converted to SI, have the expected SI dimensions: c is m/s, cal is kg·m²/s² (energy) and
     * C₄ is 1/s (frequency).
     */
    @Test
    void convertsWithSIUnits() {
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.c)
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(org.meeuw.physics.SIUnit.m.per(org.meeuw.physics.SIUnit.s));
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.cal)
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(org.meeuw.physics.SIUnit.kg
                .times(org.meeuw.physics.SIUnit.m.pow(2))
                .per(org.meeuw.physics.SIUnit.s.pow(2)));
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.C4)
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(org.meeuw.physics.SIUnit.s.reciprocal());
    }
}

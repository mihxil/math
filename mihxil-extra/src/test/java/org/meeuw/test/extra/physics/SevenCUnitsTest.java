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
package org.meeuw.test.extra.physics;

import org.junit.jupiter.api.Test;

import org.meeuw.extra.physics.sevenc.SevenCDimension;
import org.meeuw.extra.physics.sevenc.SevenCUnits;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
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

    /** The sources of the values are part of the description. */
    @Test
    void descriptionLinksToSources() {
        assertThat(SevenCUnits.INSTANCE.getDescription().orElseThrow().links())
            .extracting(Link::url)
            .contains(
                "https://en.wikipedia.org/wiki/Speed_of_light",
                "https://en.wikipedia.org/wiki/Calorie",
                "https://en.wikipedia.org/wiki/Middle_C",
                "https://www.reddit.com/r/a:t5_5dm7jp/comments/r044cz/this_is_the_7c_system/"
            );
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
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(SIUnit.m.per(SIUnit.s));
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.cal)
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(SIUnit.kg
                .times(SIUnit.m.pow(2))
                .per(SIUnit.s.pow(2)));
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.C4)
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(SIUnit.s.reciprocal());
        assertThat(PhysicalConstant.e.toUnits(SevenCUnits.INSTANCE).toString()).isEqualTo("1.60217663400000000·10⁻¹⁹ C");
        assertThat(new Measurement(exactly(1), SIUnit.mol)
            .toUnits(SevenCUnits.INSTANCE).getUnits().toString()).isEqualTo("cₙ");
        assertThat(new Measurement(exactly(1), SIUnit.cd)
            .toUnits(SevenCUnits.INSTANCE).getUnits().toString()).isEqualTo("cd");
    }

    /** The unit of amount is one thing, not a mole of them. So, the Avogadro constant is just 1 per thing. */
    @Test
    void countsThings() {
        PhysicalNumber mole = new Measurement(exactly(1), SIUnit.mol).toUnits(SevenCUnits.INSTANCE);
        assertThat(mole.getUnits().toString()).isEqualTo("cₙ");
        assertThat(mole.doubleValue()).isCloseTo(6.02214076e23, withPercentage(1e-10));

        PhysicalNumber avogadro = PhysicalConstant.NA.toUnits(SevenCUnits.INSTANCE);
        assertThat(avogadro.getUnits().toString()).isEqualTo("cₙ⁻¹");
        assertThat(avogadro.doubleValue()).isCloseTo(1d, withPercentage(1e-10));
    }

    /**
     * The symbols of temperature, amount and intensity can be parsed. Temperature and intensity use the same symbols as the
     * equal units {@link SI#degC} and {@link SIUnit#cd}, and amount is not confused with centinewton.
     */
    @Test
    void parsesSymbols() {
        assertThat(SevenCUnits.SevenCUnit.cΘ.getSymbol()).isEqualTo("°C");
        assertThat(SevenCUnits.SevenCUnit.cΘ.getSIOffset()).isEqualTo(SI.degC.getSIOffset());
        assertThat(UnitsParser.parse("°C").getSIOffset()).isEqualTo(SevenCUnits.SevenCUnit.cΘ.getSIOffset());
        assertThat(UnitsParser.parse("°C")).isEqualTo(Units.of(SevenCUnits.SevenCUnit.cΘ));
        assertThat(UnitsParser.parse("cₙ")).isEqualTo(SevenCUnits.SevenCUnit.cN);
        assertThat(Units.equals(UnitsParser.parse("cd"), SevenCUnits.SevenCUnit.cJ)).isTrue();
        assertThat(UnitsParser.parse("cN")).isEqualTo(SI.N.withPrefix(SI.DecimalPrefix.c));
    }

    /** Regression tests for mixing dimension systems and for edge cases of the physical-dimension mapping. */
    @Test
    void mixesDimensionSystems() {
        Units mixed = SIUnit.m.times(SevenCUnits.SevenCUnit.c);
        assertThat(mixed.getDimensions()).isEqualTo(mixed.getPhysicalDimensions());
        assertThat(Units.DIMENSIONLESS.withName("one")).isNotNull();
        assertThat(new Measurement(exactly(1), SevenCUnits.SevenCUnit.c.withName("speed"))
            .toUnits(SI.INSTANCE).getUnits()).isEqualTo(SIUnit.m.per(SIUnit.s));
        assertThat(SI.INSTANCE.forPhysicalDimensions(DimensionalAnalysis.of())).isEqualTo(Units.DIMENSIONLESS);
        assertThat(SevenCUnits.INSTANCE.forQuantity(Quantity.SPEED).toString()).isEqualTo("c");
        assertThat(DimensionExponent.of(SIDimension.L, 2)).isEqualTo(DimensionExponent.of(SIDimension.L, 2));
        assertThat(SI.INSTANCE.forDimensions(new DimensionalAnalysis<SIDimension>(new int[]{1, 0, 0, 0, 0, 0, 0})))
            .isEqualTo(SIUnit.m);
    }

    @Test
    void dimensionSystemsAreDistinct() {
        DimensionalAnalysis<SIDimension> siLength =
            DimensionalAnalysis.of(DimensionExponent.of(SIDimension.L, 1));
        DimensionalAnalysis<SevenCDimension> sevenCSpeed =
            DimensionalAnalysis.of(SevenCDimension.SPEED);

        assertThat(siLength.getExponents()).containsExactly(Dimension.fractions(1, 0, 0, 0, 0, 0, 0));
        assertThat(sevenCSpeed.getExponents()).containsExactly(Dimension.fractions(1, 0, 0, 0, 0, 0, 0));
        assertThat(siLength).isNotEqualTo(sevenCSpeed);
    }
}

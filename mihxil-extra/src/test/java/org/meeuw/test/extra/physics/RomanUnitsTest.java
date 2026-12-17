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

import org.meeuw.extra.physics.roman.RomanUnits;
import org.meeuw.extra.physics.roman.RomanUnits.Roman;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class RomanUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return RomanUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(RomanUnits.digitus).toUnits(m).doubleValue()).isCloseTo(0.0185, withPercentage(0.5));
        assertThat(one(RomanUnits.stadium).toUnits(m).doubleValue()).isCloseTo(185, withPercentage(0.5));
        assertThat(one(RomanUnits.millePassus).toUnits(m).doubleValue()).isCloseTo(1480, withPercentage(0.5));
        assertThat(one(RomanUnits.iugerum).toUnits(m.pow(2)).doubleValue()).isCloseTo(2523, withPercentage(0.5));
        assertThat(one(RomanUnits.centuria).toUnits(SI.ha).doubleValue()).isCloseTo(50.5, withPercentage(0.5));
        assertThat(one(RomanUnits.amphora).toUnits(SI.litre).doubleValue()).isCloseTo(25.9, withPercentage(0.5));
        assertThat(one(RomanUnits.sextarius).toUnits(SI.litre).doubleValue()).isCloseTo(0.5403, withPercentage(0.5));
        assertThat(one(RomanUnits.uncia).toUnits(SI.g).doubleValue()).isCloseTo(27.4, withPercentage(1.5));
        assertThat(one(RomanUnits.secunda).toUnits(s).doubleValue()).isCloseTo(24, withPercentage(1e-9));
    }

    @Test
    void sizesAreUncertain() {
        assertThat(one(Roman.pes).toUnits(SI.INSTANCE).isExact()).isFalse();
    }

    @Test
    void unitThatFits() {
        assertThat(inRoman("2 cm")).isEqualTo("DIGITVS");
        assertThat(inRoman("1 m")).isEqualTo("PES");
        assertThat(inRoman("42 km")).isEqualTo("MILLE PASSVS");
        assertThat(inRoman("2 m²")).isEqualTo("PES²");
        assertThat(inRoman("1 ha")).isEqualTo("IVGERVM");
        assertThat(inRoman("0.75 l")).isEqualTo("SEXTARIVS");
        assertThat(inRoman("70 kg")).isEqualTo("LIBRA");
        assertThat(inRoman("2 h")).isEqualTo("HORA");
        assertThat(inRoman("14 d")).isEqualTo("NVNDINAE");
        assertThat(inRoman("2 a")).isEqualTo("ANNVS");
    }

    @Test
    void romanNumerals() {
        PhysicalNumber stone = PhysicalNumbers.INSTANCE.fromString("3 MILLE PASSVS");
        assertThat(RomanUnits.INSTANCE.formatInNumerals(stone)).contains("III MILLE PASSVS");
        assertThat(SI.INSTANCE.formatInNumerals(stone)).isEmpty();
    }

    @Test
    void multiWordSymbolsCanBeParsed() {
        assertThat(UnitsParser.parse("MILLE PASSVS")).isEqualTo(RomanUnits.millePassus);
        assertThat(UnitsParser.parse("mille passus")).isEqualTo(RomanUnits.millePassus);
        assertThat(UnitsParser.parse("MILLE PASSVS/HORA").toString()).isEqualTo("MILLE PASSVS·HORA⁻¹");
        assertThat(PhysicalNumbers.INSTANCE.fromString("2 MILLE PASSVS").toUnits(m).doubleValue()).isCloseTo(2960, withPercentage(0.5));
        // a space between words that don't form a symbol together still means multiplication
        assertThat(UnitsParser.parse("PASSVS LIBRA").toString()).isEqualTo("PASSVS·LIBRA");
    }

    @Test
    void symbolsCanBeParsed() {
        for (Units unit : RomanUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String inRoman(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(RomanUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

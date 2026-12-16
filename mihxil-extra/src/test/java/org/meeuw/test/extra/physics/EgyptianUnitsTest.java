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

import org.meeuw.extra.physics.egyptian.EgyptianUnits;
import org.meeuw.extra.physics.egyptian.EgyptianUnits.Egyptian;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SI;
import org.meeuw.test.physics.SystemOfMeasurementsTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.si.SIUnit.*;

class EgyptianUnitsTest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return EgyptianUnits.INSTANCE;
    }

    /** The sizes as given in literature. */
    @Test
    void sizes() {
        assertThat(one(EgyptianUnits.djeba).toUnits(m).doubleValue()).isCloseTo(0.01875, withPercentage(0.5));
        assertThat(one(EgyptianUnits.iteru).toUnits(m).doubleValue()).isCloseTo(10_500, withPercentage(0.5));
        assertThat(one(EgyptianUnits.setat).toUnits(m.pow(2)).doubleValue()).isCloseTo(2756.5, withPercentage(0.5));
        assertThat(one(EgyptianUnits.hekat).toUnits(SI.litre).doubleValue()).isCloseTo(4.8, withPercentage(0.5));
        assertThat(one(EgyptianUnits.khar).toUnits(SI.litre).doubleValue()).isCloseTo(76.8, withPercentage(0.5));
        assertThat(one(EgyptianUnits.kite).toUnits(SI.g).doubleValue()).isCloseTo(9.1, withPercentage(0.5));
    }

    /** We don't know the exact size of the cubit, so neither the exact length of something expressed in it. */
    @Test
    void sizesAreUncertain() {
        assertThat(one(Egyptian.meh).toUnits(SI.INSTANCE).isExact()).isFalse();
    }

    @Test
    void unitThatFits() {
        assertThat(inEgyptian("230 m")).isEqualTo(EgyptianUnits.khet.getSymbol()); // the Great Pyramid
        assertThat(inEgyptian("6650 km")).isEqualTo(EgyptianUnits.iteru.getSymbol()); // the Nile
        assertThat(inEgyptian("2 cm")).isEqualTo(EgyptianUnits.djeba.getSymbol());
        assertThat(inEgyptian("0.5 l")).isEqualTo(EgyptianUnits.hin.getSymbol());
    }

    @Test
    void time() {
        assertThat(inEgyptian("30 s")).isEqualTo("min");
        assertThat(inEgyptian("2 h")).isEqualTo(EgyptianUnits.wenut.getSymbol());
        assertThat(inEgyptian("3 d")).isEqualTo("𓇳");
        assertThat(inEgyptian("20 d")).isEqualTo(EgyptianUnits.decan.getSymbol());
        assertThat(inEgyptian("70 d")).isEqualTo(EgyptianUnits.abed.getSymbol()); // embalming
        assertThat(inEgyptian("66 a")).isEqualTo(EgyptianUnits.renpet.getSymbol()); // the reign of Ramesses II
        assertThat(PhysicalNumbers.INSTANCE.fromString("1 a").toUnits(EgyptianUnits.renpet).doubleValue())
            .isCloseTo(365.25 / 365, withPercentage(1e-9));
        assertThat(PhysicalNumbers.INSTANCE.fromString("1 m/s").toUnits(EgyptianUnits.INSTANCE).getUnitsAsString())
            .isEqualTo("𓂣·𓇳⁻¹");
    }

    @Test
    void symbolsAreHieroglyphs() {
        assertThat(EgyptianUnits.INSTANCE.getUnits()).allSatisfy(unit ->
            assertThat(((Unit<?>) unit).getSymbol().codePoints()
                .allMatch(c -> Character.UnicodeBlock.of(c) == Character.UnicodeBlock.EGYPTIAN_HIEROGLYPHS)).isTrue());
    }

    @Test
    void parseHieroglyphs() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("3 𓂣").toString()).isEqualTo(PhysicalNumbers.INSTANCE.fromString("3 meh").toString());
        assertThat(UnitsParser.parse("𓂣²·𓂧𓃀𓈖𓄲/𓇳").toString()).isEqualTo("𓂣²·𓂧𓃀𓈖𓄲·𓇳⁻¹");
    }

    @Test
    void symbolsCanBeParsed() {
        for (Units unit : EgyptianUnits.INSTANCE.getUnits()) {
            assertThat(UnitsParser.parse(unit.toString())).isEqualTo(unit);
        }
    }

    private static PhysicalNumber one(Units units) {
        return new Measurement(exactly(1), units);
    }

    private static String inEgyptian(String value) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(EgyptianUnits.INSTANCE, UnitContext.NONE).getUnitsAsString();
    }
}

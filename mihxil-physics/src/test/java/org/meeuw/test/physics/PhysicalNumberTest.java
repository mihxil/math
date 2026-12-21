/*
 *  Copyright 2022 Michiel Meeuwissen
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

import lombok.extern.java.Log;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.math.text.numerals.RadixNumerals;
import org.meeuw.physics.*;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.si.SI;
import org.meeuw.theories.abstractalgebra.*;
import org.meeuw.theories.numbers.NumberTheory;
import org.meeuw.theories.numbers.ScalarTheory;

import static org.assertj.core.api.Assertions.assertThat;

// tag::imports[]
import static org.meeuw.physics.Measurement.measurement;
import static org.meeuw.physics.si.SI.DecimalPrefix.k;
import static org.meeuw.physics.si.SI.DecimalPrefix.none;
import static org.meeuw.physics.si.SI.*;
import static org.meeuw.physics.si.SIUnit.kg;
import static org.meeuw.physics.si.SIUnit.m;
// end::imports[]

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Log
class PhysicalNumberTest implements
    MultiplicativeAbelianGroupTheory<PhysicalNumber>,
    SignedNumberTheory<PhysicalNumber>,
    UncertainDoubleTheory<PhysicalNumber>,
    NumberTheory<PhysicalNumber>,
    ScalarTheory<PhysicalNumber> {

    @Test
    void add() {
        // tag::add[]
        PhysicalNumber twoLightYear = new Measurement(2, 0.1, ly);        //
        PhysicalNumber oneParsec = measurement(1, 0.1, pc); // using the static import as a shortcut

        assertThat(twoLightYear.plus(oneParsec).toString()).isEqualTo("5.3 ± 0.4 ly");
        assertThat(oneParsec.plus(twoLightYear).toString()).isEqualTo("1.61 ± 0.13 pc");
        assertThat(oneParsec.plus(twoLightYear).eq(twoLightYear.plus(oneParsec))).isTrue(); //different toString does not mean that they represent a different value
        log.info(twoLightYear + "+" + oneParsec + "=" + twoLightYear.plus(oneParsec));
        // end::add[]
    }

    @Test
    void toUnits() {
        Units kpc = SI.pc.withPrefix(k);
        PhysicalNumber two_kpc = measurement(2, 0.1, kpc);

        PhysicalNumber inLightYear = two_kpc.toUnits(Units.of(ly));
        assertThat(inLightYear.doubleValue()).isEqualTo(6523.1275543348665);
        assertThat(inLightYear.toString()).isEqualTo("6523 ± 327 ly");

        assertThat(inLightYear.toUnits(SI.INSTANCE).toString()).isEqualTo("(6.2 ± 0.3)·10¹⁹ m");
        assertThat(inLightYear.toUnits(CGS.INSTANCE).toString()).isEqualTo("(6.2 ± 0.3)·10²¹ cm");
        assertThat(inLightYear.toUnits(Planck.INSTANCE).toString()).isEqualTo("(3.82 ± 0.19)·10⁵⁴ ℓₚ");
    }

    @Test
    void prefix() {
        Unit<?> km = m.withPrefix(k);

        Measurement measurementInKm = measurement(1, 0.1, km);

        assertThat(measurementInKm.toString()).isEqualTo("1.00 ± 0.10 km");

        Measurement measurementInM = measurement(1010, 100, m);

        log.info(measurementInM + "=? " + measurementInKm);

        assertThat(measurementInM.eq(measurementInKm)).isTrue();
    }

    @Test
    void kilogramPrefix() {
        Measurement measurementInKg = measurement(1, 0.1, kg);

        assertThat(measurementInKg.toString()).isEqualTo("1.00 ± 0.10 kg");

        Units g = kg.withPrefix(none);
        Measurement measurementInG = measurement(1010, 100, g);

        log.info(measurementInKg + " =? " + measurementInG);

        assertThat(measurementInKg.eq(measurementInG)).isTrue();
    }

    @Test
    void lt() {
        PhysicalNumber two_lightyear = measurement(2, 0.1, ly);
        PhysicalNumber three_km = measurement(3, 0.1, m);
        assertThat(three_km.lt(two_lightyear)).isTrue();
    }

    @Test
    void equals() {
        PhysicalNumber two_lightyear = measurement(2, 0.1, ly);
        PhysicalNumber inm = measurement(3, 0.1, m);
    }

    @Test
    void zeroWithError() {
        PhysicalNumber ph = measurement(0, 0.001, mPerS);
        assertThat(ph.toString()).isEqualTo("0.0000 ± 0.0010 m·s⁻¹");
        PhysicalNumber rec = ph.reciprocal();
        log.info(ph + " = " + rec);
    }

    /**
     * Returns only velocities for now.
     *
     */
    @Override
    public Arbitrary<PhysicalNumber> elements() {
        Units[] units = new Units[ ] {mPerS, J};
        return
            Arbitraries
                .<PhysicalNumber>randomValue(
                    (random) -> measurement(
                        random.nextDouble() * 200 - 100,
                        Math.abs(random.nextDouble() * 10),
                        units[random.nextInt(units.length)]
                    )
                )
                .injectDuplicates(0.01)
                .dontShrink()
                .edgeCases(config -> {
                    config.add(measurement(0, 0.001, mPerS));
                    config.add(PhysicalConstant.c);
                });
    }

    @Test
    void inNumerals() {
        assertThat(PhysicalConstant.c.toString(RadixNumerals.HEXADECIMAL)).isEqualTo("11DE784A₁₆ m·s⁻¹");
        assertThat(PhysicalConstant.NA.toString(RadixNumerals.HEXADECIMAL)).startsWith("(7.F86").contains("·10¹³)₁₆ ");
    }

    @Test
    void round() {
        PhysicalNumber precise = measurement(1.23456789, 0.000000001, m);
        assertThat(precise.round(3).doubleValue()).isEqualTo(1.23);
        assertThat(precise.round(3).isExact()).isTrue();
        assertThat(precise.round(3).getUnits()).isEqualTo(m);

        PhysicalNumber imprecise = measurement(1.23456789, 0.1, m);
        assertThat(imprecise.round(5)).isSameAs(imprecise);
        assertThat(imprecise.round(0)).isSameAs(imprecise);
    }

    @Override
    public Arbitrary<PhysicalNumber> numbers() {
        return elements();
    }

}

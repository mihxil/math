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

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import lombok.extern.java.Log;

import net.jqwik.api.*;
import net.jqwik.api.arbitraries.IntegerArbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.physics.*;
import org.meeuw.physics.si.*;
import org.meeuw.theories.ComparableTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Log
class UnitExponentTest implements ComparableTheory<UnitExponent<SIDimension>> {

    @Override
    public Arbitrary<UnitExponent<SIDimension>> datapoints() {
        IntegerArbitrary unit = Arbitraries.integers()
            .between(0, SIUnit.values().length - 1);
        IntegerArbitrary exponent = Arbitraries.integers()
            .between(-5, 5);
        return Combinators.combine(
            unit, exponent
            ).as((u, e) -> new UnitExponent<SIDimension>(SIUnit.values()[u], e))
            .injectDuplicates(0.2);
    }

    @Test
    void times() {
        UnitExponent<SIDimension> g = UnitExponent.of(SI.g, 1);
        assertThat(g.times(g).getExponent()).isEqualTo(Fraction.of(2));

        assertThatThrownBy(() -> g.times(UnitExponent.of(SI.pc, 2))).isInstanceOf(IllegalArgumentException.class);


    }

    @Test
    void testEquals() {
    }
}

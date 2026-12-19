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
package org.meeuw.test.math.abstractalgebra.dim2;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.dim2.RingMatrix2;
import org.meeuw.math.abstractalgebra.dim2.RingMatrix2Group;
import org.meeuw.math.abstractalgebra.integers.IntegerElement;
import org.meeuw.math.abstractalgebra.integers.Integers;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.theories.abstractalgebra.RingTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber.of;

/**
 * @author Michiel Meeuwissen
 */
class RingMatrix2Test implements RingTheory<RingMatrix2<RationalNumber>> {

    @Override
    public Arbitrary<RingMatrix2<RationalNumber>> elements() {
        return Arbitraries.randoms().map(RationalNumbers.INSTANCE::nextRandom).list().ofSize(4)
            .map(l -> RingMatrix2.of(
                l.get(0), l.get(1),
                l.get(2), l.get(3)
            ));
    }

    @Test
    void notCommutative() {
        RingMatrix2<RationalNumber> a = RingMatrix2.of(of(1), of(2), of(3), of(4));
        RingMatrix2<RationalNumber> b = RingMatrix2.of(of(0), of(1), of(1), of(0));
        assertThat(a.times(b)).isNotEqualTo(b.times(a));
        assertThat(a.getStructure().multiplicationIsCommutative()).isFalse();
    }

    @Test
    void adjugate() {
        assertThat(RingMatrix2.of(of(3), of(0), of(2), of(1)).adjugate())
            .isEqualTo(RingMatrix2.of(of(1), of(0), of(-2), of(3)));
    }

    @Test
    void determinant() {
        assertThat(RingMatrix2.of(of(2), of(-3), of(2), of(0)).determinant()).isEqualTo(of(6));
        assertThat(RingMatrix2Group.of(RationalNumbers.INSTANCE).one().determinant()).isEqualTo(of(1));
    }

    @Test
    void overIntegers() {
        RingMatrix2<IntegerElement> m = RingMatrix2.of(
            IntegerElement.of(1), IntegerElement.of(2),
            IntegerElement.of(3), IntegerElement.of(4)
        );
        assertThat(m.getStructure()).isEqualTo(RingMatrix2Group.of(Integers.INSTANCE));
        assertThat(m.plus(m)).isEqualTo(m.times(IntegerElement.of(2)));
        assertThat(m.times(m)).isEqualTo(RingMatrix2.of(
            IntegerElement.of(7), IntegerElement.of(10),
            IntegerElement.of(15), IntegerElement.of(22)
        ));
        assertThat(m.determinant()).isEqualTo(IntegerElement.of(-2));
    }

    @Test
    void overReals() {
        RingMatrix2<RealNumber> example = RingMatrix2.of(
            1, 2,
            4, 5
        );
        assertThat(example.times(RealNumber.of(2)).getValues()[1][1].doubleValue()).isEqualTo(10);
        assertThat(example.times(RingMatrix2Group.REAL.one())).isEqualTo(example);
    }

    @Test
    void pow() {
        // https://www.youtube.com/watch?v=pSXQmxSSvZI&ab_channel=DrBarker
        RingMatrix2<RationalNumber> example = RingMatrix2.of(
            of(1), of(2),
            of(-2), of(5)
        );
        assertThat(example.pow(10)).isEqualTo(RingMatrix2.of(
            of(-334611), of(393660),
            of(-393660), of(452709)
        ));
    }
}

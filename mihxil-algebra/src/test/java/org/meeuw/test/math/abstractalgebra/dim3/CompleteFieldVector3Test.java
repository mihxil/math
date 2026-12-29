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
package org.meeuw.test.math.abstractalgebra.dim3;

import java.util.Random;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.Cardinality;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.dim3.CompleteFieldVector3;
import org.meeuw.math.abstractalgebra.dim3.CompleteFieldVector3Space;
import org.meeuw.math.abstractalgebra.reals.*;
import org.meeuw.theories.FormulaTheory;
import org.meeuw.theories.abstractalgebra.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link CompleteFieldVector3} and its {@link CompleteFieldVector3Space}.
 */
class CompleteFieldVector3Test implements
    FormulaTheory<CompleteFieldVector3<RealNumber>>,
    WithScalarTheory<CompleteFieldVector3<RealNumber>, RealNumber>,
    VectorSpaceTheory<CompleteFieldVector3<RealNumber>, RealNumber, RealNumber>,
    ElementTheory<CompleteFieldVector3<RealNumber>> {

    final CompleteFieldVector3Space<RealNumber> space = CompleteFieldVector3Space.of(RealField.INSTANCE);

    @Test
    void spaceOfVector() {
        assertThat(CompleteFieldVector3.of(1, 2, 3).getSpace()).isSameAs(space);
        assertThat(CompleteFieldVector3.of(1, 2, 3).getStructure()).isSameAs(space);
    }

    @Test
    void space() {
        assertThat(space.getDimension()).isEqualTo(3);
        assertThat(space.getField()).isSameAs(RealField.INSTANCE);
        assertThat(space.getCardinality()).isEqualTo(Cardinality.ALEPH_1);
        assertThat(space.getElementClass()).isEqualTo(CompleteFieldVector3.class);
    }

    @Test
    void zeroAndOne() {
        assertThat(space.zero()).isEqualTo(CompleteFieldVector3.of(0, 0, 0));
        assertThat(space.one()).isEqualTo(CompleteFieldVector3.of(1, 1, 1));
    }

    @Test
    void nextRandom() {
        CompleteFieldVector3<RealNumber> random = space.nextRandom(new Random(1));
        assertThat(random.getSpace()).isSameAs(space);
        assertThat(random).isNotEqualTo(space.nextRandom(new Random(2)));
    }

    @SuppressWarnings({"ConstantConditions", "EqualsBetweenInconvertibleTypes"})
    @Test
    void spaceEquals() {
        CompleteFieldVector3Space<RealNumber> other = new CompleteFieldVector3Space<>(RealField.INSTANCE);

        assertThat(space).isEqualTo(other).hasSameHashCodeAs(other);
        assertThat(space.equals(space)).isTrue();
        assertThat(space.equals(null)).isFalse();
        assertThat(space.equals(RealField.INSTANCE)).isFalse();
        assertThat(space).isNotEqualTo(CompleteFieldVector3Space.of(BigDecimalField.INSTANCE));
    }

    @Test
    void spaceIsCached() {
        assertThat(CompleteFieldVector3Space.of(RealField.INSTANCE)).isSameAs(space);
    }

    @Override
    public Arbitrary<RealNumber> scalars() {
        return Arbitraries.<RealNumber>randomValue(r ->
            DoubleElement.of(r.nextDouble() * 10, Math.abs(r.nextDouble()))
        )
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases((config) -> {
                config.add(RealNumber.ZERO);
                config.add(RealNumber.ONE);
            });
    }

    @Override
    public Arbitrary<CompleteFieldVector3<RealNumber>> elements() {
        return Arbitraries.doubles()
            .between(-100, 100)
            .tuple3()
            .map((t) -> CompleteFieldVector3.of(t.get1(), t.get2(), t.get3()))
            .injectDuplicates(0.5);
    }
}

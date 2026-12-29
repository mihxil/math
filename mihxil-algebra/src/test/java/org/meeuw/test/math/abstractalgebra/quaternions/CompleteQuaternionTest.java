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
package org.meeuw.test.math.abstractalgebra.quaternions;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.quaternions.Quaternion;
import org.meeuw.theories.FormulaTheory;

/**
 * Quaternions over a complete field, which have an {@link Quaternion#abs() absolute value}.
 */
class CompleteQuaternionTest implements FormulaTheory<Quaternion<BigDecimalElement, BigDecimalElement>> {

    @Override
    public Arbitrary<Quaternion<BigDecimalElement, BigDecimalElement>> datapoints() {
        return Arbitraries.randoms().map(r ->
            new Quaternion<>(
                BigDecimalField.INSTANCE.nextRandom(r),
                BigDecimalField.INSTANCE.nextRandom(r),
                BigDecimalField.INSTANCE.nextRandom(r),
                BigDecimalField.INSTANCE.nextRandom(r)
            ));
    }
}

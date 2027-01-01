/*
 *  Copyright 2027 Michiel Meeuwissen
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
package org.meeuw.test.math.operators;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.OperationException;

import static org.assertj.core.api.Assertions.*;
import static org.meeuw.math.operators.SpecialFunction.LAMBERTW;
import static org.meeuw.math.operators.SpecialFunction.LAMBERTWM1;

class SpecialFunctionTest {

    @ParameterizedTest
    @ValueSource(doubles = {-0.36787944117144233, -0.3, -0.1, 0, 1e-10, 0.5, 1, Math.E, 10, 100, 1e6, 1e100})
    void principalBranch(double x) {
        double w = LAMBERTW.applyAsDouble(x);
        assertThat(w).isGreaterThanOrEqualTo(-1);
        assertThat(w * Math.exp(w)).isCloseTo(x, within(1e-14 * Math.max(1, Math.abs(x))));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.36787944117144233, -0.3, -0.25, -0.1, -1e-5, -1e-100})
    void otherBranch(double x) {
        double w = LAMBERTWM1.applyAsDouble(x);
        assertThat(w).isLessThanOrEqualTo(-1);
        assertThat(w * Math.exp(w)).isCloseTo(x, within(1e-14));
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Omega_constant">Wikipedia: Omega constant</a>, {@code W(1) = 0.5671432904097838...}
     */
    @Test
    void values() {
        assertThat(LAMBERTW.applyAsDouble(1)).isCloseTo(0.5671432904097838, within(1e-15));
        assertThat(LAMBERTW.applyAsDouble(Math.E)).isCloseTo(1, within(1e-15));
        assertThat(LAMBERTW.applyAsDouble(2 * Math.exp(2))).isCloseTo(2, within(1e-15));
        assertThat(LAMBERTWM1.applyAsDouble(-2 * Math.exp(-2))).isCloseTo(-2, within(1e-14));
        assertThat(LAMBERTW.applyAsDouble(0)).isEqualTo(0);
    }

    @Test
    void outsideDomain() {
        assertThatThrownBy(() -> LAMBERTW.applyAsDouble(-1)).isInstanceOf(OperationException.class);
        assertThatThrownBy(() -> LAMBERTWM1.applyAsDouble(0)).isInstanceOf(OperationException.class);
        assertThatThrownBy(() -> LAMBERTWM1.applyAsDouble(1)).isInstanceOf(OperationException.class);
        assertThatThrownBy(() -> LAMBERTW.apply("x")).isInstanceOf(OperationException.class);
    }

    @Test
    void ofRealNumbers() {
        RealNumber w = LAMBERTW.apply(DoubleElement.uncertain(1, 0.01));
        assertThat(w.doubleValue()).isCloseTo(0.5671432904097838, within(1e-15));
        // W'(1) = W(1) / (1 + W(1))
        assertThat(w.doubleUncertainty()).isCloseTo(0.01 * 0.5671432904097838 / 1.5671432904097838, within(1e-12));
        assertThat(RealField.INSTANCE.getSupportedFunctions()).contains(LAMBERTW, LAMBERTWM1);
        assertThat(LAMBERTW.stringify("x")).isEqualTo("W(x)");
        assertThat(LAMBERTWM1.stringify("x")).isEqualTo("W₋₁(x)");
    }
}

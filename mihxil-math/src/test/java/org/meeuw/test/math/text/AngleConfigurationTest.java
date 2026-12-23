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
package org.meeuw.test.math.text;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.text.configuration.AngleConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class AngleConfigurationTest {

    /**
     * A quarter of a turn, in every unit.
     */
    @ParameterizedTest
    @CsvSource({
        "RADIANS, 1.5707963",
        "DEGREES, 90",
        "GRADIANS, 100",
        "TURNS, 0.25"
    })
    void string(AngleConfiguration.Unit unit, String expected) {
        String string = ConfigurationService.withAspect(AngleConfiguration.class, c -> c.withUnit(unit),
            () -> AngleConfiguration.string(RealField.INSTANCE.pi().dividedBy(2)));
        assertThat(string).startsWith(expected);
        switch (unit) {
            case DEGREES -> assertThat(string).endsWith("°");
            case GRADIANS -> assertThat(string).endsWith(" gon");
            case TURNS -> assertThat(string).endsWith(" turns");
            default -> { }
        }
    }
}

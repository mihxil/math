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
package org.meeuw.test.math.shapes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.text.configuration.AngleConfiguration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;

class AngleTest {

    /**
     * Thirty degrees, written in every unit: exactly, as a fraction, if it is not a whole number (except in radians).
     */
    @ParameterizedTest
    @CsvSource({
        "DEGREES, 30°",
        "GRADIANS, 33¹⁄₃ gon",
        "TURNS, ¹⁄₁₂ turns",
        "RADIANS, 0.52"
    })
    void toString(AngleConfiguration.Unit unit, String expected) {
        String string = ConfigurationService.withAspect(AngleConfiguration.class, c -> c.withUnit(unit),
            () -> Angle.degrees(30).toString());
        assertThat(string).startsWith(expected);
        if (unit == AngleConfiguration.Unit.GRADIANS) {
            assertThat(string).endsWith(" gon");
        }
    }

    /**
     * A placed figure writes how far it is turned after the figure, and nothing if not.
     */
    @Test
    void figuresWithAngle() {
        RealNumber one = RealNumber.of(1);
        RealNumber half = RealNumber.of(0.5);
        Angle thirty = Angle.degrees(30);
        ConfigurationService.withAspect(AngleConfiguration.class, c -> c.withUnit(AngleConfiguration.Unit.DEGREES), () -> {
            assertThat(LocatedFigure.atOrigin(new Ellipse<>(one, half), thirty).toString()).isEqualTo("Ellipse{1,0.5} turned 30°");
            assertThat(LocatedFigure.atOrigin(new Ellipse<>(one, half)).toString()).isEqualTo("Ellipse{1,0.5}");
            assertThat(LocatedFigure.atOrigin(new RegularPolygon<>(5, element(1.0)), thirty).toString()).isEqualTo("{5} turned 30°");
            assertThat(LocatedFigure.atOrigin(new Triangle<>(RealNumber.of(3), RealNumber.of(4), RealNumber.of(5)), thirty).toString()).isEqualTo("Triangle{a: 3, b: 4, c: 5} turned 30°");
        });
    }

    @Test
    void figureWithAngleInRadians() {
        ConfigurationService.withAspect(AngleConfiguration.class, c -> c.withUnit(AngleConfiguration.Unit.RADIANS), () ->
            assertThat(LocatedFigure.atOrigin(new Ellipse<>(RealNumber.of(1), RealNumber.of(0.5)), Angle.degrees(30)).toString()).startsWith("Ellipse{1,0.5} turned 0.52"));
    }

    @Test
    void gradians() {
        assertThat(Angle.degrees(90).gradians().toString()).isEqualTo("100");
    }
}

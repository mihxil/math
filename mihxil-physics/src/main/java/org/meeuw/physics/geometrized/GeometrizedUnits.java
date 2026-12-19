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
package org.meeuw.physics.geometrized;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.SystemOfMeasurements;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * Geometrized units, as used in general relativity: the speed of light c and the gravitational constant G are
 * 1, so time and mass are lengths. The base units are c, G and the metre (together spanning length, mass and time),
 * and ampere, kelvin, mole and candela. So a mass is expressed as {@code c²·G⁻¹·m}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Geometrized_unit_system">Geometrized unit system</a>
 * @since 1.0
 */
public final class GeometrizedUnits implements SystemOfMeasurements<GeometrizedDimension> {

    public static final GeometrizedUnits INSTANCE = new GeometrizedUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of general relativity: c = G = 1, so mass, time and length are all lengths.",
        new Link("Geometrized unit system", "https://en.wikipedia.org/wiki/Geometrized_unit_system")
    );

    @Override
    public String getName() {
        return "Geometrized";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    private static final double C = PhysicalConstant.c.get().doubleValue();
    private static final double G = PhysicalConstant.G.get().doubleValue();

    private GeometrizedUnits() {
    }

    @Override
    public Class<GeometrizedDimension> getDimensionType() {
        return GeometrizedDimension.class;
    }

    @Override
    @NonNull
    public GeometrizedUnit forDimension(GeometrizedDimension dimension) {
        return GeometrizedUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<GeometrizedUnit> getBaseUnits() {
        return Arrays.asList(GeometrizedUnit.values());
    }

    @RequiredArgsConstructor
    public enum GeometrizedUnit implements BaseUnit<GeometrizedDimension> {
        c(GeometrizedDimension.SPEED, "c", "speed of light", exactly(C)),
        G(GeometrizedDimension.GRAVITATION, "G", "gravitational constant", exactly(GeometrizedUnits.G)),
        m(GeometrizedDimension.LENGTH, "m", "metre", exactly(1d)),
        A(GeometrizedDimension.CURRENT, "A", "ampere", exactly(1d)),
        K(GeometrizedDimension.TEMPERATURE, "K", "kelvin", exactly(1d)),
        mol(GeometrizedDimension.AMOUNT, "mol", "mole", exactly(1d)),
        cd(GeometrizedDimension.INTENSITY, "cd", "candela", exactly(1d));

        @Getter
        private final GeometrizedDimension dimension;
        @Getter
        private final String symbol;
        @Getter
        private final String description;
        @Getter
        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<GeometrizedDimension> getSystem() {
            return INSTANCE;
        }
    }
}

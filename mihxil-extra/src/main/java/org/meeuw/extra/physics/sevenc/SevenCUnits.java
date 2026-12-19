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
package org.meeuw.extra.physics.sevenc;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.SystemOfMeasurements;

/**
 * The deliberately playful 7C system. Its seven base units form an alternative
 * basis for the physical dimensional space.
 * @since 1.0
 */
public final class SevenCUnits implements SystemOfMeasurements<SevenCDimension> {

    @Override
    public Class<SevenCDimension> getDimensionType() {
        return SevenCDimension.class;
    }

    /** The frequency of middle C, in Hz. */
    private static final double MIDDLE_C = 262d;

    public static final SevenCUnits INSTANCE = new SevenCUnits();

    @Override
    public String getName() {
        return "7C";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of("The joke system in which all seven base units are (some form of) c. It shows that the framework does not depend on SI."));
    }

    private SevenCUnits() {
    }

    @Override
    @NonNull
    public SevenCUnit forDimension(SevenCDimension dimension) {
        return SevenCUnit.values()[dimension.ordinal()];
    }

    @Override
    public List<SevenCUnit> getBaseUnits() {
        return Arrays.asList(SevenCUnit.values());
    }

    public enum SevenCUnit implements BaseUnit<SevenCDimension> {
        c(SevenCDimension.SPEED, "c", "speed of light",
            PhysicalConstant.c.get()),
        cal(SevenCDimension.ENERGY, "cal", "calorie",
            SI.cal.getSIFactor()),
        C4(SevenCDimension.FREQUENCY, "C₄", "middle C",
            exactly(MIDDLE_C)),
        C(SevenCDimension.CHARGE, "C", "coulomb",
            exactly(1d)),
        cΘ(SevenCDimension.TEMPERATURE, "°C", "degree Celsius",
            SI.degC.getSIFactor(), SI.degC.getSIOffset()),
        cN(SevenCDimension.AMOUNT, "cₙ", "count of things",
            PhysicalConstant.NA.get().reciprocal()),
        cJ(SevenCDimension.INTENSITY, "cd", "candela",
            exactly(1d));

        private final SevenCDimension dimension;
        private final String symbol;
        private final String description;
        private final RealNumber siFactor;

        @Getter
        private final RealNumber SIOffset;

        SevenCUnit(
            SevenCDimension dimension,
            String symbol,
            String description,
            RealNumber siFactor
        ) {
            this(dimension, symbol, description, siFactor, exactly(0d));
        }

        SevenCUnit(
            SevenCDimension dimension,
            String symbol,
            String description,
            RealNumber siFactor,
            RealNumber siOffset
        ) {
            this.SIOffset = siOffset;
            this.dimension = dimension;
            this.symbol = symbol;
            this.description = description;
            this.siFactor = siFactor;
        }

        @Override
        public String getSymbol() {
            return symbol;
        }

        @Override
        public SevenCDimension getDimension() {
            return dimension;
        }

        @Override
        public String getDescription() {
            return description;
        }

        @Override
        public RealNumber getSIFactor() {
            return siFactor;
        }

        @Override
        public SystemOfMeasurements<SevenCDimension> getSystem() {
            return INSTANCE;
        }
    }
}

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
import org.meeuw.math.text.JavadocLinks;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.BaseUnit;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.SystemOfMeasurements;

/**
 * The deliberately playful 7C system. Its seven base units form an alternative
 * basis for the physical dimensional space.
 * <p>
 * The idea of the system comes from the Reddit post linked below. How its units are expressed here (e.g. the rounding of middle C) is ours.
 * The values of the underlying quantities are sourced at the individual {@link SevenCUnit units}.
 *
 * @see <a href="https://www.reddit.com/r/a:t5_5dm7jp/comments/r044cz/this_is_the_7c_system/">Reddit: This is the 7C System!</a>
 * @since 1.0
 */
public final class SevenCUnits implements SystemOfMeasurements<SevenCDimension> {

    @Override
    public Class<SevenCDimension> getDimensionType() {
        return SevenCDimension.class;
    }

    /**
     * The frequency of middle C, in Hz. This is {@code 262}, which is the commonly cited 261.63 Hz <em>rounded by us</em> to
     * an integer. (The actual frequency depends on the pitch standard used.)
     *
     * @see <a href="https://en.wikipedia.org/wiki/Middle_C">Middle C</a>
     */
    private static final double MIDDLE_C = 262d;

    public static final SevenCUnits INSTANCE = new SevenCUnits();

    @Override
    public String getName() {
        return "7C";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The joke system in which all seven base units are (some form of) c. It shows that the framework does not depend on SI.",
            JavadocLinks.merge(
                JavadocLinks.of(SevenCUnits.class),
                Arrays.stream(SevenCUnit.values()).map(JavadocLinks::of).flatMap(List::stream).toList()
            )
        ));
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

    /**
     * The seven base units of the 7C system. Each of them is sourced at its constant.
     */
    public enum SevenCUnit implements BaseUnit<SevenCDimension> {
        /**
         * The speed of light in vacuum, 299 792 458 m/s, see {@link PhysicalConstant#c}.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Speed_of_light">Speed of light</a>
         */
        c(SevenCDimension.SPEED, "c", "speed of light",
            PhysicalConstant.c.get()),
        /**
         * The thermochemical calorie, exactly 4.184 J.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Calorie">Calorie</a>
         */
        cal(SevenCDimension.ENERGY, "cal", "calorie",
            SI.cal.getSIFactor()),
        /**
         * The frequency of {@link SevenCUnits#MIDDLE_C middle C}, rounded to 262 Hz by us.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Middle_C">Middle C</a>
         */
        C4(SevenCDimension.FREQUENCY, "C₄", "middle C",
            exactly(MIDDLE_C)),
        /**
         * The coulomb, the charge carried by a current of 1 ampere in 1 second, so 1 in SI units.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Coulomb">Coulomb</a>
         */
        C(SevenCDimension.CHARGE, "C", "coulomb",
            exactly(1d)),
        /**
         * The degree Celsius, the same size as a kelvin, with an offset of 273.15.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Celsius">Celsius</a>
         */
        cΘ(SevenCDimension.TEMPERATURE, "°C", "degree Celsius",
            SI.degC.getSIFactor(), SI.degC.getSIOffset()),
        /**
         * 'A count of things', which is by our definition one over the Avogadro constant (6.022 140 76 × 10²³ mol⁻¹, exact) mole.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Avogadro_constant">Avogadro constant</a>
         */
        cN(SevenCDimension.AMOUNT, "cₙ", "count of things",
            PhysicalConstant.NA.get().reciprocal()),
        /**
         * The candela, the SI unit of luminous intensity, so 1 in SI units.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Candela">Candela</a>
         */
        cJ(SevenCDimension.INTENSITY, "cd", "candela",
            exactly(1d));

        private final SevenCDimension dimension;
        private final String symbol;
        private final String descriptionText;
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
            this.descriptionText = description;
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
        public String getDescriptionText() {
            return descriptionText;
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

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
package org.meeuw.physics.uscustomary;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

/**
 * The customary system of units used in the United States, with the yard and pound as its
 * base units for length and mass. For background, see
 * <a href="https://en.wikipedia.org/wiki/United_States_customary_units">Wikipedia</a>.
 */
public class UnitedStatesCustomaryUnits implements SystemOfMeasurements<SIDimension> {

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    public static final UnitedStatesCustomaryUnits INSTANCE = new UnitedStatesCustomaryUnits();

    @Override
    public String getName() {
        return "US customary";
    }

    @Override
    public String getDescription() {
        return "The customary units of the United States, like the yard, pound and minute.";
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> US.yd;
            case M -> US.lb;
            case T -> SI.min;
            case I -> SIUnit.A;
            case Θ -> degF;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }


    @Override
    public List<US> getBaseUnits() {
        return Arrays.asList(US.values());
    }

    public enum US implements BaseUnit<SIDimension> {
        yd(SIDimension.L, "yard", exactly(0.9144)),
        lb(SIDimension.M, "pound", exactly(0.45359237))
        ;
        US(SIDimension dimension, String description, RealNumber siFactor) {
            this.dimension = dimension;
            this.description = description;
            this.SIFactor = siFactor;
        }
        @Override
        public DimensionalAnalysis getDimensions() {
            return DimensionalAnalysis.of(dimension);
        }

        @Getter
        private final SIDimension dimension;

        @Getter
        private final RealNumber SIFactor;

        @Getter
        private final String description;

        @Override
        public Units reciprocal() {
            return DerivedUnit.builder()
                .name("/" + this)
                .exponents(getDimensions().reciprocal().getExponents())
                .siFactor(SIFactor.reciprocal())
                .build();
        }

        @Override
        public Units times(Units multiplier) {
            return DerivedUnit.builder()
                .name(this + multiplier.toString())
                .exponents(getDimensions().times(multiplier.getDimensions()).getExponents())
                .siFactor(SIFactor.times(multiplier.getSIFactor()))
                .build();
        }

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return UnitedStatesCustomaryUnits.INSTANCE;
        }
    }

    /**
     * Degree Fahrenheit. An affine unit: {@code 0 °F} is {@code 255.372… K}.
     *
     * @since 1.0
     */
    public static final DerivedUnit degF =
        new DerivedUnit("°F", "degree Fahrenheit", exactly(5 / 9d), exactly(459.67 * 5 / 9), SIUnit.K)
            .withQuantity(Quantity.TEMPERATURE);

    /** Degree Rankine, the absolute temperature scale with Fahrenheit-sized degrees.
     *
     * @since 1.0
     */
    public static final DerivedUnit degR =
        new DerivedUnit("°R", "degree Rankine", exactly(5 / 9d), SIUnit.K)
            .withQuantity(Quantity.TEMPERATURE);

    public static final DerivedUnit in =
        new DerivedUnit("in", "inch", exactly(1/36d), US.yd);

     public static final DerivedUnit ft =
        new DerivedUnit("ft", "feet", exactly(1/3d), US.yd);

    public static final DerivedUnit mi =
        new DerivedUnit("mi", "miles", exactly(1760d), US.yd);

}

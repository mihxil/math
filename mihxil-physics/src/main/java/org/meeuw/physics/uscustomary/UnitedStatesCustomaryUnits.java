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
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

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

    private static final Description DESCRIPTION = Description.of(
        "The customary units of the United States, like the yard, pound and minute.",
        new Link("Wikipedia: United States customary units", "https://en.wikipedia.org/wiki/United_States_customary_units")
    );

    @Override
    public String getName() {
        return "US customary";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    /**
     * The symbol of the fluid ounce contains a space, so it cannot be parsed.
     *
     * @since 1.1
     */
    @Override
    public Map<String, Units> getAliases() {
        return Map.of("floz", floz);
    }

    @Override
    public Optional<UnitPreferences> getPreferences() {
        return Optional.of(EVERYDAY);
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> US.yd;
            case M -> US.lb;
            case T -> SI.min;
            case I -> SIUnit.A;
            case Θ -> SI.degF;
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
        public DimensionalAnalysis<SIDimension> getDimensions() {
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
            return DerivedUnit.<SIDimension>builder()
                .name("/" + this)
                .exponents(getDimensions().reciprocal().getExponents())
                .siFactor(SIFactor.reciprocal())
                .build();
        }

        @Override
        public Units times(Units multiplier) {
            return DerivedUnit.<SIDimension>builder()
                .name(this + multiplier.toString())
                .exponents(getDimensions().times(multiplier.getPhysicalDimensions()).getExponents())
                .siFactor(SIFactor.times(multiplier.getSIFactor()))
                .build();
        }

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return UnitedStatesCustomaryUnits.INSTANCE;
        }
    }

    public static final DerivedUnit<SIDimension> in =
        new DerivedUnit<>("in", "inch", exactly(1/36d), US.yd);

     public static final DerivedUnit<SIDimension> ft =
        new DerivedUnit<>("ft", "feet", exactly(1/3d), US.yd);

    public static final DerivedUnit<SIDimension> mi =
        new DerivedUnit<>("mi", "miles", exactly(1760d), US.yd);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> mph =
        new DerivedUnit<SIDimension>("mph", "miles per hour", exactly(1), mi.dividedBy(SI.hour))
            .withQuantity(Quantity.SPEED);

    /**
     * 4840 square yards, about 4047 m².
     * No quantity is associated with it, otherwise it would be used for every area, also without a {@link UnitContext context}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Acre">Wikipedia: Acre</a>
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> acre =
        new DerivedUnit<SIDimension>("acre", "acre", exactly(4840d), US.yd.pow(2));

    /**
     * The US liquid gallon.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> gal =
        new DerivedUnit<SIDimension>("gal", "US gallon", exactly(3.785411784), SI.litre)
            .withQuantity(Quantity.VOLUME);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> cup =
        new DerivedUnit<SIDimension>("cup", "US cup", exactly(1 / 16d), gal)
            .withQuantity(Quantity.VOLUME);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> floz =
        new DerivedUnit<SIDimension>("fl oz", "US fluid ounce", exactly(1 / 8d), cup)
            .withQuantity(Quantity.VOLUME);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> tbsp =
        new DerivedUnit<SIDimension>("tbsp", "US tablespoon", exactly(1 / 2d), floz)
            .withQuantity(Quantity.VOLUME);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> tsp =
        new DerivedUnit<SIDimension>("tsp", "US teaspoon", exactly(1 / 3d), tbsp)
            .withQuantity(Quantity.VOLUME);

    /**
     * Pound-force per square inch, e.g. for tire pressure.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> psi =
        new DerivedUnit<SIDimension>("psi", "pound-force per square inch", exactly(6894.757293168), SI.Pa)
            .withQuantity(Quantity.PRESSURE);

    /**
     * Preferred units in some everyday contexts (and times as seconds, minutes, hours or days, whichever fits):
     * {@link UnitContext#NUTRITION}, {@link UnitContext#COOKING}, {@link UnitContext#FUEL}, {@link UnitContext#SHOES},
     * {@link UnitContext#ROAD}, {@link UnitContext#SEA}, {@link UnitContext#AIR}, {@link UnitContext#TIRES},
     * {@link UnitContext#WEATHER}, {@link UnitContext#PERSON}, {@link UnitContext#FARMING} and {@link UnitContext#ASTRONOMY}. For everything else the
     * US customary system itself decides.
     *
     * @since 1.0
     */
    public static final UnitPreferences EVERYDAY = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.TIME, List.of(SIUnit.s, SI.min, SI.hour, SI.day))
        .prefer(Quantity.ENERGY, SI.cal.withPrefix(SI.DecimalPrefix.k), UnitContext.NUTRITION)
        .prefer(Quantity.VOLUME, cup, UnitContext.COOKING)
        .prefer(Quantity.VOLUME, gal, UnitContext.FUEL)
        .prefer(Quantity.LENGTH, in, UnitContext.SHOES)
        .prefer(Quantity.DISTANCE, mi, UnitContext.ROAD)
        .prefer(Quantity.DISTANCE, SI.nmi, UnitContext.SEA, UnitContext.AIR)
        .prefer(Quantity.SPEED, mph, UnitContext.ROAD, UnitContext.WEATHER)
        .prefer(Quantity.SPEED, SI.kn, UnitContext.SEA, UnitContext.AIR)
        .prefer(Quantity.PRESSURE, psi, UnitContext.TIRES)
        .preferOneOf(Quantity.LENGTH, List.of(in, ft), UnitContext.PERSON)
        .preferOneOf(Quantity.TIME, List.of(SI.day, SI.month, SI.a), UnitContext.PERSON)
        .preferOneOf(Quantity.AREA, List.of(US.yd.pow(2), acre), UnitContext.FARMING)
        .preferOneOf(Quantity.DISTANCE, List.of(mi, SI.AU, SI.ly), UnitContext.ASTRONOMY)
        .build();

}

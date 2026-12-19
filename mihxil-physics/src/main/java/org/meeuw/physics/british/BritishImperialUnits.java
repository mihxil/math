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
package org.meeuw.physics.british;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

/**
 * The British imperial units, in use in Britain from the Weights and Measures Act of 1824 until metrication (which started in
 * the 1960s). The yard and the (avoirdupois) pound are the base units for length and mass.
 * <p>
 * Not to be confused with {@link org.meeuw.physics.imperial.ImperialUnits}, the engineering 'British gravitational' system.
 * <p>
 * Unlike in the US customary system, the imperial gallon is based on the volume of ten pounds of water, and is therefore
 * about 20% larger than the US gallon; the stone, hundredweight and (long) ton are in use too. Temperature is expressed in
 * degrees Fahrenheit.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Imperial_units">Imperial units</a>
 * @since 1.0
 */
public class BritishImperialUnits implements SystemOfMeasurements<SIDimension> {

    public static final BritishImperialUnits INSTANCE = new BritishImperialUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units used in Britain before metrication, like the yard, pound, stone and the imperial gallon.",
        new Link("Imperial units", "https://en.wikipedia.org/wiki/Imperial_units")
    );

    private BritishImperialUnits() {
    }

    @Override
    public String getName() {
        return "British imperial";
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
        return Optional.of(PREFERENCES);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Imperial.yd;
            case M -> Imperial.lb;
            case T -> SIUnit.s;
            case I -> SIUnit.A;
            case Θ -> SI.degF;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Imperial> getBaseUnits() {
        return Arrays.asList(Imperial.values());
    }

    public enum Imperial implements BaseUnit<SIDimension> {
        yd(SIDimension.L, "yd", "yard", exactly(0.9144)),
        lb(SIDimension.M, "lb", "pound", exactly(0.45359237));

        Imperial(SIDimension dimension, String symbol, String description, RealNumber siFactor) {
            this.dimension = dimension;
            this.symbol = symbol;
            this.description = description;
            this.SIFactor = siFactor;
        }

        @Getter
        private final SIDimension dimension;

        @Getter
        private final String symbol;

        @Getter
        private final String description;

        @Getter
        private final RealNumber SIFactor;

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
            return BritishImperialUnits.INSTANCE;
        }
    }

    public static final DerivedUnit<SIDimension> in =
        new DerivedUnit<SIDimension>("in", "inch", exactly(1 / 36d), Imperial.yd).withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> ft =
        new DerivedUnit<SIDimension>("ft", "foot", exactly(1 / 3d), Imperial.yd).withQuantity(Quantity.LENGTH);

    /** 22 yards. */
    public static final DerivedUnit<SIDimension> chain =
        new DerivedUnit<SIDimension>("ch", "chain", exactly(22d), Imperial.yd).withQuantity(Quantity.DISTANCE);

    /** 220 yards. */
    public static final DerivedUnit<SIDimension> furlong =
        new DerivedUnit<SIDimension>("fur", "furlong", exactly(220d), Imperial.yd).withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> mi =
        new DerivedUnit<SIDimension>("mi", "mile", exactly(1760d), Imperial.yd).withQuantity(Quantity.DISTANCE);

    /**
     * Miles per hour, which is what speed limits are in.
     * No quantity is associated with it, otherwise it would be used for every speed, also without a {@link UnitContext context}.
     *
     * @see <a href="https://www.gov.uk/speed-limits">GOV.UK: Speed limits</a>
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> mph =
        new DerivedUnit<SIDimension>("mph", "miles per hour", exactly(1d), mi.dividedBy(SI.hour));

    /**
     * 4840 square yards, about 4047 m².
     * No quantity is associated with it, otherwise it would be used for every area, also without a {@link UnitContext context}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Acre">Wikipedia: Acre</a>
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> acre =
        new DerivedUnit<SIDimension>("acre", "acre", exactly(4840d), Imperial.yd.pow(2));

    public static final DerivedUnit<SIDimension> oz =
        new DerivedUnit<SIDimension>("oz", "ounce", exactly(1 / 16d), Imperial.lb).withQuantity(Quantity.MASS);

    /** 14 pounds, still commonly used for body weight in Britain. */
    public static final DerivedUnit<SIDimension> st =
        new DerivedUnit<SIDimension>("st", "stone", exactly(14d), Imperial.lb).withQuantity(Quantity.MASS);

    /** 112 pounds. */
    public static final DerivedUnit<SIDimension> cwt =
        new DerivedUnit<SIDimension>("cwt", "hundredweight", exactly(112d), Imperial.lb).withQuantity(Quantity.MASS);

    /** The long ton, 2240 pounds. */
    public static final DerivedUnit<SIDimension> ton =
        new DerivedUnit<SIDimension>("ton", "long ton", exactly(2240d), Imperial.lb).withQuantity(Quantity.MASS);

    /** Defined in 1824 as the volume of ten pounds of water, and since 1985 exactly 4.54609 litres. */
    public static final DerivedUnit<SIDimension> gal =
        new DerivedUnit<SIDimension>("gal", "imperial gallon", exactly(4.54609), SI.litre).withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> qt =
        new DerivedUnit<SIDimension>("qt", "imperial quart", exactly(1 / 4d), gal).withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> pt =
        new DerivedUnit<SIDimension>("pt", "imperial pint", exactly(1 / 8d), gal).withQuantity(Quantity.VOLUME);

    /** One twentieth of an imperial pint (unlike in the US, where it is a sixteenth). */
    public static final DerivedUnit<SIDimension> floz =
        new DerivedUnit<SIDimension>("fl oz", "imperial fluid ounce", exactly(1 / 160d), gal).withQuantity(Quantity.VOLUME);

    /**
     * Times are shown as seconds, minutes, hours or days, whichever fits. Lengths as inches, feet, yards or miles.
     * Contexts: {@link UnitContext#PERSON} (stones, feet, years and °C), {@link UnitContext#WEATHER} (°C, hPa and miles per hour),
     * {@link UnitContext#COOKING} (°C and millilitres), {@link UnitContext#NUTRITION} (kilocalories),
     * {@link UnitContext#FARMING} (acres), {@link UnitContext#ASTRONOMY} (light-years), {@link UnitContext#PUB} (pints), {@link UnitContext#FUEL} (gallons),
     * {@link UnitContext#ROAD} (miles, and miles per hour), {@link UnitContext#SEA} and {@link UnitContext#AIR} (nautical miles and knots),
     * {@link UnitContext#SHOES} (inches).
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.TIME, List.of(SIUnit.s, SI.min, SI.hour, SI.day))
        .preferOneOf(Quantity.LENGTH, List.of(in, ft, Imperial.yd, mi))
        .prefer(Quantity.MASS, st, UnitContext.PERSON)
        .preferOneOf(Quantity.LENGTH, List.of(in, ft), UnitContext.PERSON)
        .preferOneOf(Quantity.TIME, List.of(SI.day, SI.month, SI.a), UnitContext.PERSON)
        .prefer(Quantity.TEMPERATURE, SI.degC, UnitContext.PERSON, UnitContext.WEATHER, UnitContext.COOKING)
        .prefer(Quantity.PRESSURE, SI.Pa.withPrefix(SI.DecimalPrefix.h), UnitContext.WEATHER)
        .preferOneOf(Quantity.AREA, List.of(Imperial.yd.pow(2), acre), UnitContext.FARMING)
        .preferOneOf(Quantity.DISTANCE, List.of(mi, SI.AU, SI.ly), UnitContext.ASTRONOMY)
        .prefer(Quantity.VOLUME, pt, UnitContext.PUB)
        .preferOneOf(Quantity.VOLUME, List.of(SI.litre.withPrefix(SI.DecimalPrefix.m), SI.litre), UnitContext.COOKING)
        .prefer(Quantity.ENERGY, SI.cal.withPrefix(SI.DecimalPrefix.k), UnitContext.NUTRITION)
        .prefer(Quantity.VOLUME, gal, UnitContext.FUEL)
        .prefer(Quantity.LENGTH, in, UnitContext.SHOES)
        .prefer(Quantity.DISTANCE, mi, UnitContext.ROAD)
        .prefer(Quantity.SPEED, mph, UnitContext.ROAD, UnitContext.WEATHER)
        .prefer(Quantity.DISTANCE, SI.nmi, UnitContext.SEA, UnitContext.AIR)
        .prefer(Quantity.SPEED, SI.kn, UnitContext.SEA, UnitContext.AIR)
        .build();
}

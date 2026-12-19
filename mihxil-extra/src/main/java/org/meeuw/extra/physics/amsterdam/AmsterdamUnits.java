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
package org.meeuw.extra.physics.amsterdam;

import lombok.Getter;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * The units that were in use in Amsterdam in the early 1800s, before the metric system was introduced in the
 * Netherlands in 1816–1820. The Amsterdam foot (voet) and Amsterdam pound (pond) are the base units for length and mass.
 * <p>
 * Temperature is expressed in degrees Fahrenheit, which was the usual scale in the Dutch Republic (Fahrenheit
 * himself worked in Amsterdam). The other dimensions are SI.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Dutch_units_of_measurement">Dutch units of measurement</a>
 * @see <a href="https://www.sizes.com/units/charts/UTBLAmsterdam_mass.htm">Amsterdam units of mass</a>
 * @since 1.0
 */
public class AmsterdamUnits implements SystemOfMeasurements<SIDimension> {

    public static final AmsterdamUnits INSTANCE = new AmsterdamUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units used in Amsterdam in the early 1800s, like the voet and the pond, before metrication.",
        new Link("Dutch units of measurement", "https://en.wikipedia.org/wiki/Dutch_units_of_measurement"),
        new Link("Amsterdam units of mass", "https://www.sizes.com/units/charts/UTBLAmsterdam_mass.htm")
    );

    private AmsterdamUnits() {
    }

    @Override
    public String getName() {
        return "Amsterdam 1800s";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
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
            case L -> Amsterdam.voet;
            case M -> Amsterdam.pond;
            case T -> SIUnit.s;
            case I -> SIUnit.A;
            case Θ -> SI.degF;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Amsterdam> getBaseUnits() {
        return Arrays.asList(Amsterdam.values());
    }

    public enum Amsterdam implements BaseUnit<SIDimension> {
        voet(SIDimension.L, "voet", "Amsterdam foot", exactly(0.283133)),
        pond(SIDimension.M, "pond", "Amsterdam pound", exactly(0.49409042));

        Amsterdam(SIDimension dimension, String symbol, String description, RealNumber siFactor) {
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
            return AmsterdamUnits.INSTANCE;
        }
    }

    /** One eleventh of an Amsterdam foot. */
    public static final DerivedUnit<SIDimension> duim =
        new DerivedUnit<SIDimension>("duim", "Amsterdam inch", exactly(1 / 11d), Amsterdam.voet)
            .withQuantity(Quantity.LENGTH);

    /** An Amsterdam rod, which was 13 Amsterdam feet (in Rijnland it was 12 feet of a different size). */
    public static final DerivedUnit<SIDimension> roede =
        new DerivedUnit<SIDimension>("roede", "Amsterdam rod", exactly(13d), Amsterdam.voet)
            .withQuantity(Quantity.LENGTH);

    /**
     * The morgen, the amount of land that could be ploughed in a morning. The size varied; this is the Rijnland morgen of 8516 m², which was the most common
     * one in Holland.
     */
    public static final DerivedUnit<SIDimension> morgen =
        new DerivedUnit<SIDimension>("morgen", "morgen", exactly(8516d), SIUnit.m.pow(2))
            .withQuantity(Quantity.AREA);

    /** A sixth of a {@link #morgen}. */
    public static final DerivedUnit<SIDimension> hont =
        new DerivedUnit<SIDimension>("hont", "hont", exactly(1 / 6d), morgen)
            .withQuantity(Quantity.AREA);

    /** The grain of the apothecaries' system, 0.06479891 gram. */
    public static final DerivedUnit<SIDimension> grein =
        new DerivedUnit<SIDimension>("grein", "grain", exactly(0.00006479891), SIUnit.kg)
            .withQuantity(Quantity.MASS);

    /** 20 {@link #grein}. */
    public static final DerivedUnit<SIDimension> scrupel =
        new DerivedUnit<SIDimension>("scrupel", "scruple", exactly(20d), grein)
            .withQuantity(Quantity.MASS);

    /** 3 {@link #scrupel}. */
    public static final DerivedUnit<SIDimension> drachme =
        new DerivedUnit<SIDimension>("drachme", "drachm", exactly(3d), scrupel)
            .withQuantity(Quantity.MASS);

    /** The apothecaries' ounce, 8 {@link #drachme}. */
    public static final DerivedUnit<SIDimension> apothekersons =
        new DerivedUnit<SIDimension>("apothekersons", "apothecaries' ounce", exactly(8d), drachme)
            .withQuantity(Quantity.MASS);

    /** The apothecaries' pound, 12 {@link #apothekersons}. */
    public static final DerivedUnit<SIDimension> apothekerspond =
        new DerivedUnit<SIDimension>("apothekerspond", "apothecaries' pound", exactly(12d), apothekersons)
            .withQuantity(Quantity.MASS);

    /** The Amsterdam ell, 68.78 cm, mostly used for cloth. */
    public static final DerivedUnit<SIDimension> el =
        new DerivedUnit<SIDimension>("el", "Amsterdam ell", exactly(0.6878), SIUnit.m)
            .withQuantity(Quantity.LENGTH);

    /** The large palm (<em>grote palm</em>), 9.6 cm. */
    public static final DerivedUnit<SIDimension> palm =
        new DerivedUnit<SIDimension>("palm", "Amsterdam palm", exactly(0.096), SIUnit.m)
            .withQuantity(Quantity.LENGTH);

    /** The Dutch mile, or hour's walk: 20,000 Amsterdam feet (about 5.66 km). */
    public static final DerivedUnit<SIDimension> mijl =
        new DerivedUnit<SIDimension>("mijl", "Amsterdam mile", exactly(20_000d), Amsterdam.voet)
            .withQuantity(Quantity.LENGTH);

    /** A ship's load: 4000 Amsterdam pounds (about 1976 kg). */
    public static final DerivedUnit<SIDimension> last =
        new DerivedUnit<SIDimension>("last", "Amsterdam last", exactly(4000d), Amsterdam.pond)
            .withQuantity(Quantity.MASS);

    /** One sixteenth of an Amsterdam pound. */
    public static final DerivedUnit<SIDimension> ons =
        new DerivedUnit<SIDimension>("ons", "Amsterdam ounce", exactly(1 / 16d), Amsterdam.pond)
            .withQuantity(Quantity.MASS);

    /** One thirty-second of an Amsterdam pound. */
    public static final DerivedUnit<SIDimension> lood =
        new DerivedUnit<SIDimension>("lood", "Amsterdam lood", exactly(1 / 32d), Amsterdam.pond)
            .withQuantity(Quantity.MASS);

    /** An hour, which in Amsterdam was by far the most common unit for telling the time. */
    public static final DerivedUnit<SIDimension> uur =
        new DerivedUnit<SIDimension>("uur", "hour", exactly(60 * 60d), SIUnit.s)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> dag =
        new DerivedUnit<SIDimension>("dag", "day", exactly(24 * 60 * 60d), SIUnit.s)
            .withQuantity(Quantity.TIME);

    /**
     * A wine measure of about 38.75 litres. Volumes were not standardised, and this is an approximate value for the Dutch measure, not an exact
     * Amsterdam one.
     */
    public static final DerivedUnit<SIDimension> anker =
        new DerivedUnit<SIDimension>("anker", "anchor", exactly(38.75), SI.litre)
            .withQuantity(Quantity.VOLUME);

    /** One sixteenth of an {@link #anker} (about 2.4 litres). */
    public static final DerivedUnit<SIDimension> stoop =
        new DerivedUnit<SIDimension>("stoop", "stoop", exactly(1 / 16d), anker)
            .withQuantity(Quantity.VOLUME);

    /** Half a {@link #stoop} (about 1.2 litres). */
    public static final DerivedUnit<SIDimension> mingel =
        new DerivedUnit<SIDimension>("mingel", "mingel", exactly(1 / 2d), stoop)
            .withQuantity(Quantity.VOLUME);

    /** Four {@link #anker}s (about 155 litres). */
    public static final DerivedUnit<SIDimension> aam =
        new DerivedUnit<SIDimension>("aam", "aam", exactly(4d), anker)
            .withQuantity(Quantity.VOLUME);

    /** Six {@link #anker}s (about 232 litres). */
    public static final DerivedUnit<SIDimension> okshoofd =
        new DerivedUnit<SIDimension>("okshoofd", "oxhead", exactly(6d), anker)
            .withQuantity(Quantity.VOLUME);

    /**
     * Seconds were hardly used for daily life, so times are shown as seconds, minutes, hours or days, whichever fits.
     * Lengths are shown as inches, feet, rods or miles, and volumes as mingel, stoop, anker, aam or okshoofd (not as cubic feet).
     * Contexts: {@link UnitContext#TRADE} (masses as lood, ons, pond or last, whichever fits), {@link UnitContext#LAND} (rods),
     * {@link UnitContext#CLOTH} (palm or el) and {@link UnitContext#PHARMACY} (the apothecaries' system). Areas are shown as hont or morgen.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.TIME, List.of(SIUnit.s, SI.min, uur, dag))
        .preferOneOf(Quantity.LENGTH, List.of(duim, Amsterdam.voet, roede, mijl))
        .preferOneOf(Quantity.VOLUME, List.of(mingel, stoop, anker, aam, okshoofd))
        .preferOneOf(Quantity.AREA, List.of(hont, morgen))
        .preferOneOf(Quantity.MASS, List.of(grein, scrupel, drachme, apothekersons, apothekerspond), UnitContext.PHARMACY)
        .preferOneOf(Quantity.MASS, List.of(lood, ons, Amsterdam.pond, last), UnitContext.TRADE)
        .prefer(Quantity.DISTANCE, roede, UnitContext.LAND)
        .preferOneOf(Quantity.LENGTH, List.of(palm, el), UnitContext.CLOTH)
        .build();
}

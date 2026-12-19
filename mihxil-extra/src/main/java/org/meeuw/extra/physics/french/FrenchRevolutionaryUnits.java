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
package org.meeuw.extra.physics.french;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * The first metric system, as decreed during the French Revolution in 1793: with the provisional metre, the <em>grave</em> (the later
 * kilogram), and decimal time. The day was divided in 10 hours of 100 minutes of 100 seconds, and the calendar had weeks of ten days.
 * <p>
 * On 7 April 1795 the names that are still in use were introduced, and the use of decimal time was suspended. The definitive sizes followed in 1799.
 * <p>
 * The symbols are the names of the units. They are in French, so the decimal <em>seconde</em> is another unit than the second. The other dimensions are SI.
 *
 * <h2>Sources</h2>
 * The names of the units of length, area, volume and mass and their ratios are from Haüy's instruction of 1794, the ones for time, and the
 * sizes in lignes and grains, are from Wikipedia. <strong>Calculated by us</strong> are the sizes of the
 * {@link Revolutionary#mètre mètre} and the {@link Revolutionary#grave grave} in SI, as the ratio of the provisional and the definitive
 * definitions, and the average length of the {@link #an year}. They are treated as exact, though measurements were not that precise then.
 *
 * @see <a href="https://archive.org/details/instructionabreg00hauy">Haüy: Instruction abrégée sur les mesures déduites de la grandeur de la Terre</a>
 * @see <a href="https://en.wikipedia.org/wiki/French_units_of_measurement">Wikipedia: French units of measurement</a>
 * @see <a href="https://en.wikipedia.org/wiki/Grave_(unit)">Wikipedia: Grave (unit)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Decimal_time">Wikipedia: Decimal time</a>
 * @see <a href="https://en.wikipedia.org/wiki/French_Republican_calendar">Wikipedia: French Republican calendar</a>
 * @since 1.1
 */
public final class FrenchRevolutionaryUnits implements SystemOfMeasurements<SIDimension> {

    public static final FrenchRevolutionaryUnits INSTANCE = new FrenchRevolutionaryUnits();

    private static final Description DESCRIPTION = Description.of(
        "The first metric system, used in France from 1793 to 1795, with decimal time: a day has 10 hours of 100 minutes of 100 seconds. The metre was slightly larger than now, and the kilogram was called a grave.",
        new Link("Haüy: Instruction abrégée sur les mesures déduites de la grandeur de la Terre", "https://archive.org/details/instructionabreg00hauy"),
        new Link("Wikipedia: French units of measurement", "https://en.wikipedia.org/wiki/French_units_of_measurement"),
        new Link("Wikipedia: Grave (unit)", "https://en.wikipedia.org/wiki/Grave_(unit)"),
        new Link("Wikipedia: Decimal time", "https://en.wikipedia.org/wiki/Decimal_time"),
        new Link("Wikipedia: French Republican calendar", "https://en.wikipedia.org/wiki/French_Republican_calendar")
    );

    private FrenchRevolutionaryUnits() {
    }

    @Override
    public String getName() {
        return "French Revolutionary";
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
            case L -> Revolutionary.mètre;
            case M -> Revolutionary.grave;
            case T -> Revolutionary.seconde;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Revolutionary> getBaseUnits() {
        return Arrays.asList(Revolutionary.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Revolutionary implements BaseUnit<SIDimension> {
        /**
         * The provisional metre of 443.44 <em>lignes</em>. The definitive one, of 1799, is 443.296 lignes
         * (<a href="https://en.wikipedia.org/wiki/French_units_of_measurement">Wikipedia</a>).
         */
        mètre(SIDimension.L, "mètre", "provisional metre, 1.0003 m", exactly(443.44 / 443.296)),
        /**
         * The mass of a cubic decimetre of water, determined as 18841 <em>grains</em>
         * (<a href="https://en.wikipedia.org/wiki/Grave_(unit)">Wikipedia</a>). The definitive kilogram, of 1799, is 18827.15 grains
         * (<a href="https://en.wikipedia.org/wiki/French_units_of_measurement">Wikipedia</a>).
         */
        grave(SIDimension.M, "grave", "the later kilogram, 1.0007 kg", exactly(18_841 / 18_827.15)),
        /** 1/100 000 day */
        seconde(SIDimension.T, "seconde", "decimal second, 0.864 s", exactly(0.864));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return FrenchRevolutionaryUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    /** The later kilometre. */
    public static final DerivedUnit<SIDimension> millaire =
        new DerivedUnit<SIDimension>("millaire", "1000 mètres", exactly(1000d), Revolutionary.mètre)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> décimètre =
        new DerivedUnit<SIDimension>("décimètre", "1/10 mètre", exactly(0.1), Revolutionary.mètre)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> centimètre =
        new DerivedUnit<SIDimension>("centimètre", "1/100 mètre", exactly(0.01), Revolutionary.mètre)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> millimètre =
        new DerivedUnit<SIDimension>("millimètre", "1/1000 mètre", exactly(0.001), Revolutionary.mètre)
            .withQuantity(Quantity.LENGTH);

    /** In 1793 this was 10 000 square metres, so what is a hectare now. Since 1795 it is 100 square metres. */
    public static final DerivedUnit<SIDimension> are =
        new DerivedUnit<SIDimension>("are", "a square with sides of 100 mètres", exactly(10_000d), Revolutionary.mètre.pow(2))
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> déciare =
        new DerivedUnit<SIDimension>("déciare", "1/10 are", exactly(0.1), are)
            .withQuantity(Quantity.AREA);

    /** 100 square metres, the later are. Since 1795 a centiare is one square metre. */
    public static final DerivedUnit<SIDimension> centiare =
        new DerivedUnit<SIDimension>("centiare", "1/100 are", exactly(0.01), are)
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> cade =
        new DerivedUnit<SIDimension>("cade", "a cubic mètre", exactly(1d), Revolutionary.mètre.pow(3))
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> décicade =
        new DerivedUnit<SIDimension>("décicade", "1/10 cade", exactly(0.1), cade)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> centicade =
        new DerivedUnit<SIDimension>("centicade", "1/100 cade", exactly(0.01), cade)
            .withQuantity(Quantity.VOLUME);

    /** The later litre. In the decree of 1 August 1793 it was still called a <em>pinte</em>. */
    public static final DerivedUnit<SIDimension> cadil =
        new DerivedUnit<SIDimension>("cadil", "1/1000 cade, a cubic décimètre", exactly(0.001), cade)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> décicadil =
        new DerivedUnit<SIDimension>("décicadil", "1/10 cadil", exactly(0.1), cadil)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> centicadil =
        new DerivedUnit<SIDimension>("centicadil", "1/100 cadil", exactly(0.01), cadil)
            .withQuantity(Quantity.VOLUME);

    /** Also called <em>bar</em>, but that is a unit of pressure now. */
    public static final DerivedUnit<SIDimension> millier =
        new DerivedUnit<SIDimension>("millier", "1000 graves", exactly(1000d), Revolutionary.grave)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> décigrave =
        new DerivedUnit<SIDimension>("décigrave", "1/10 grave", exactly(0.1), Revolutionary.grave)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> centigrave =
        new DerivedUnit<SIDimension>("centigrave", "1/100 grave", exactly(0.01), Revolutionary.grave)
            .withQuantity(Quantity.MASS);

    /** The later gram. */
    public static final DerivedUnit<SIDimension> gravet =
        new DerivedUnit<SIDimension>("gravet", "1/1000 grave", exactly(0.001), Revolutionary.grave)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> décigravet =
        new DerivedUnit<SIDimension>("décigravet", "1/10 gravet", exactly(0.1), gravet)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> centigravet =
        new DerivedUnit<SIDimension>("centigravet", "1/100 gravet", exactly(0.01), gravet)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> milligravet =
        new DerivedUnit<SIDimension>("milligravet", "1/1000 gravet", exactly(0.001), gravet)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> minute =
        new DerivedUnit<SIDimension>("minute", "decimal minute, 100 secondes, 1/1000 day", exactly(100d), Revolutionary.seconde)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> heure =
        new DerivedUnit<SIDimension>("heure", "decimal hour, 100 minutes, 1/10 day", exactly(100d), minute)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> jour =
        new DerivedUnit<SIDimension>("jour", "day, 10 heures", exactly(10d), heure)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> décade =
        new DerivedUnit<SIDimension>("décade", "week of 10 days", exactly(10d), jour)
            .withQuantity(Quantity.TIME);

    /** A year had 12 of these, and five or six extra days. */
    public static final DerivedUnit<SIDimension> mois =
        new DerivedUnit<SIDimension>("mois", "month of 30 days", exactly(30d), jour)
            .withQuantity(Quantity.TIME);

    /** Calculated by us, from a leap day once in four years. The calendar did not strictly follow that rule. */
    public static final DerivedUnit<SIDimension> an =
        new DerivedUnit<SIDimension>("an", "year, 365.25 days on average", exactly(365.25), jour)
            .withQuantity(Quantity.TIME);

    /**
     * Lengths, areas, volumes, masses and times are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(millimètre, centimètre, Revolutionary.mètre, millaire))
        .preferOneOf(Quantity.DISTANCE, List.of(millimètre, centimètre, Revolutionary.mètre, millaire))
        .preferOneOf(Quantity.AREA, List.of(Revolutionary.mètre.pow(2), centiare, are))
        .preferOneOf(Quantity.VOLUME, List.of(centicadil, cadil, cade))
        .preferOneOf(Quantity.MASS, List.of(milligravet, gravet, Revolutionary.grave, millier))
        .preferOneOf(Quantity.TIME, List.of(Revolutionary.seconde, minute, heure, jour, décade, mois, an))
        .build();
}

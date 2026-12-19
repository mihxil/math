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
package org.meeuw.extra.physics.roman;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.RomanNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of ancient Rome. The foot (<em>pes</em>) and the pound (<em>libra</em>) are the base units for length and mass, and
 * the day (<em>dies</em>) the one for time.
 * <p>
 * The ratios between the units are exact, but the sizes of the foot and the pound are only known from surviving objects and
 * buildings, so they are uncertain. This is about the normal foot (<em>pes monetalis</em>), in some provinces a longer one was
 * used.
 * <p>
 * The other dimensions are SI.
 *
 * <h2>Symbols</h2>
 * The symbols are the Latin names, written the way the Romans did: in capitals, and with {@code V} for both <em>u</em> and
 * <em>v</em> (e.g. {@code VNCIA}, not <em>uncia</em>). Lower case letters only developed at the end of antiquity. The modern
 * lower case spellings (like {@code uncia} and {@code mille passus}) are {@link #getAliases() aliases}, so they can be parsed
 * too.
 * <p>
 * The Romans themselves often abbreviated units, e.g. {@code P} or {@code PED} for <em>pedes</em>, {@code M P} for <em>milia
 * passuum</em> (on milestones) and {@code LIB} for <em>libra</em>. Fractions of the pound had their own signs, like a dot or
 * dash for the <em>uncia</em> (𐆑, U+10191). These are not used as symbols here: few are attested, {@code P} is both the foot
 * and the pace, {@code L} is also the numeral 50, and the signs are missing in most fonts.
 *
 * <h2>Sources</h2>
 * The ratios and the sizes are from Wikipedia. <strong>Estimated by us</strong>, and not from a source, are the uncertainty of
 * the {@link Roman#pes foot}, and the value that is used for the {@link Roman#libra pound}. The sizes of the other units of
 * length, area, volume and mass follow from these two.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_Roman_units_of_measurement">Wikipedia: Ancient Roman units of measurement</a>
 * @see <a href="https://romaninscriptionsofbritain.org/epindex/miscellaneous-measures">The Roman Inscriptions of Britain: Measures</a>
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_Roman_symbols_of_monetary_and_weight_units">Wikipedia: Ancient Roman symbols of monetary and weight units</a>
 * @see <a href="https://www.unicode.org/charts/PDF/U10190.pdf">Unicode: Ancient Symbols</a>
 * @since 1.1
 */
public final class RomanUnits implements SystemOfMeasurements<SIDimension> {

    public static final RomanUnits INSTANCE = new RomanUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of ancient Rome, based on the foot (pes), the pound (libra) and the day (dies). The sizes of the first two are only known approximately.",
        new Link("Wikipedia: Ancient Roman units of measurement", "https://en.wikipedia.org/wiki/Ancient_Roman_units_of_measurement"),
        new Link("The Roman Inscriptions of Britain: Measures", "https://romaninscriptionsofbritain.org/epindex/miscellaneous-measures"),
        new Link("Wikipedia: Ancient Roman symbols of monetary and weight units", "https://en.wikipedia.org/wiki/Ancient_Roman_symbols_of_monetary_and_weight_units"),
        new Link("Unicode: Ancient Symbols", "https://www.unicode.org/charts/PDF/U10190.pdf")
    );

    private RomanUnits() {
    }

    @Override
    public String getName() {
        return "Ancient Roman";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    @Override
    public Optional<UnitPreferences> getPreferences() {
        return Optional.of(PREFERENCES);
    }

    /**
     * The names of the units in modern lower case spelling, which are easier to type than their symbols. Except for
     * <em>hora</em>, which is already the Greek hour.
     */
    @Override
    public Map<String, Units> getAliases() {
        return ALIASES;
    }

    @Override
    public Optional<Numerals> getNumerals() {
        return Optional.of(RomanNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Roman.pes;
            case M -> Roman.libra;
            case T -> Roman.dies;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Roman> getBaseUnits() {
        return Arrays.asList(Roman.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Roman implements BaseUnit<SIDimension> {
        /**
         * 296 mm is an accepted modern value according to
         * <a href="https://en.wikipedia.org/wiki/Ancient_Roman_units_of_measurement#Length">Wikipedia</a>.
         * <p>
         * Estimated by us: the uncertainty of 0.5 mm.
         */
        pes(SIDimension.L, "PES", "foot", uncertain(0.296, 0.0005)),
        /**
         * According to <a href="https://en.wikipedia.org/wiki/Ancient_Roman_units_of_measurement#Weight">Wikipedia</a> modern
         * estimates range from 322 to 329 g, and 328.9 g is an accepted figure.
         * <p>
         * Estimated by us: we use the middle of that range, with an uncertainty that covers it entirely.
         */
        libra(SIDimension.M, "LIBRA", "pound", uncertain(0.3255, 0.0035)),
        dies(SIDimension.T, "DIES", "day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return RomanUnits.INSTANCE;
        }
    }

    public static final DerivedUnit<SIDimension> digitus =
        new DerivedUnit<SIDimension>("DIGITVS", "finger, 1/16 foot", exactly(1d / 16), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    /** The inch. It was also called 'uncia' (a twelfth), but here that is only the weight. */
    public static final DerivedUnit<SIDimension> pollex =
        new DerivedUnit<SIDimension>("POLLEX", "thumb, 1/12 foot", exactly(1d / 12), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> palmus =
        new DerivedUnit<SIDimension>("PALMVS", "palm, 1/4 foot", exactly(0.25), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> cubitum =
        new DerivedUnit<SIDimension>("CVBITVM", "cubit, 1 1/2 feet", exactly(1.5), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> passus =
        new DerivedUnit<SIDimension>("PASSVS", "(double) pace, 5 feet", exactly(5d), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> actus =
        new DerivedUnit<SIDimension>("ACTVS", "length of a furrow, 120 feet", exactly(120d), Roman.pes)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> stadium =
        new DerivedUnit<SIDimension>("STADIVM", "stadium, 625 feet", exactly(625d), Roman.pes)
            .withQuantity(Quantity.DISTANCE);

    /**
     * The mile, a thousand paces. The <em>milliarium</em> was the milestone, which said how many of these it was to somewhere,
     * e.g. {@code M P XIIII}.
     *
     * @see <a href="https://romaninscriptionsofbritain.org/epindex/miscellaneous-measures">RIB: milestones with m(ilia) p(assuum)</a>
     */
    public static final DerivedUnit<SIDimension> millePassus =
        new DerivedUnit<SIDimension>("MILLE PASSVS", "mile, 1000 paces", exactly(1000d), passus)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> iugerum =
        new DerivedUnit<SIDimension>("IVGERVM", "what a yoke of oxen ploughs in a day, 28800 square feet", exactly(28_800d), Roman.pes.pow(2))
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> centuria =
        new DerivedUnit<SIDimension>("CENTVRIA", "200 iugera", exactly(200d), iugerum)
            .withQuantity(Quantity.AREA);

    /** The 'amphora quadrantal' */
    public static final DerivedUnit<SIDimension> amphora =
        new DerivedUnit<SIDimension>("AMPHORA", "jar, a cubic foot", exactly(1d), Roman.pes.pow(3))
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> culleus =
        new DerivedUnit<SIDimension>("CVLLEVS", "hide, 20 amphorae", exactly(20d), amphora)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> congius =
        new DerivedUnit<SIDimension>("CONGIVS", "1/8 amphora", exactly(1d / 8), amphora)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> sextarius =
        new DerivedUnit<SIDimension>("SEXTARIVS", "pint, 1/6 congius", exactly(1d / 48), amphora)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> cyathus =
        new DerivedUnit<SIDimension>("CYATHVS", "ladle, 1/12 sextarius", exactly(1d / 12), sextarius)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> modius =
        new DerivedUnit<SIDimension>("MODIVS", "peck, 1/3 amphora, for dry goods", exactly(1d / 3), amphora)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> uncia =
        new DerivedUnit<SIDimension>("VNCIA", "ounce, 1/12 pound", exactly(1d / 12), Roman.libra)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> scrupulum =
        new DerivedUnit<SIDimension>("SCRVPVLVM", "scruple, 1/24 ounce", exactly(1d / 24), uncia)
            .withQuantity(Quantity.MASS);

    /** The equal hour of the astrologers. In daily life there were 12 hours between sunrise and sunset, so their length varied. */
    public static final DerivedUnit<SIDimension> hora =
        new DerivedUnit<SIDimension>("HORA", "hour, 1/24 day", exactly(1d / 24), Roman.dies)
            .withQuantity(Quantity.TIME);

    /** Used by astrologers. Not a modern minute, but 24 of them */
    public static final DerivedUnit<SIDimension> minuta =
        new DerivedUnit<SIDimension>("MINVTA", "1/60 day", exactly(1d / 60), Roman.dies)
            .withQuantity(Quantity.TIME);

    /** Used by astrologers. 24 modern seconds */
    public static final DerivedUnit<SIDimension> secunda =
        new DerivedUnit<SIDimension>("SECVNDA", "1/60 minuta", exactly(1d / 60), minuta)
            .withQuantity(Quantity.TIME);

    /** The cycle of market days */
    public static final DerivedUnit<SIDimension> nundinae =
        new DerivedUnit<SIDimension>("NVNDINAE", "market week of 8 days", exactly(8d), Roman.dies)
            .withQuantity(Quantity.TIME);

    /** The average year of the Julian calendar */
    public static final DerivedUnit<SIDimension> annus =
        new DerivedUnit<SIDimension>("ANNVS", "year of 365.25 days", exactly(365.25), Roman.dies)
            .withQuantity(Quantity.TIME);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("pes", Roman.pes),
        Map.entry("libra", Roman.libra),
        Map.entry("dies", Roman.dies),
        Map.entry("digitus", digitus),
        Map.entry("pollex", pollex),
        Map.entry("palmus", palmus),
        Map.entry("cubitum", cubitum),
        Map.entry("passus", passus),
        Map.entry("actus", actus),
        Map.entry("stadium", stadium),
        Map.entry("mille passus", millePassus),
        Map.entry("iugerum", iugerum),
        Map.entry("centuria", centuria),
        Map.entry("amphora", amphora),
        Map.entry("culleus", culleus),
        Map.entry("congius", congius),
        Map.entry("sextarius", sextarius),
        Map.entry("cyathus", cyathus),
        Map.entry("modius", modius),
        Map.entry("uncia", uncia),
        Map.entry("scrupulum", scrupulum),
        Map.entry("minuta", minuta),
        Map.entry("secunda", secunda),
        Map.entry("nundinae", nundinae),
        Map.entry("annus", annus)
    );

    /**
     * Lengths, areas, volumes, masses and times are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(digitus, Roman.pes, passus, millePassus))
        .preferOneOf(Quantity.DISTANCE, List.of(digitus, Roman.pes, passus, millePassus))
        .preferOneOf(Quantity.AREA, List.of(Roman.pes.pow(2), iugerum, centuria))
        .preferOneOf(Quantity.VOLUME, List.of(cyathus, sextarius, congius, amphora, culleus))
        .preferOneOf(Quantity.MASS, List.of(scrupulum, uncia, Roman.libra))
        .preferOneOf(Quantity.TIME, List.of(secunda, minuta, hora, Roman.dies, nundinae, annus))
        .build();
}

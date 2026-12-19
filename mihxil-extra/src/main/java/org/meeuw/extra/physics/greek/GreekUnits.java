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
package org.meeuw.extra.physics.greek;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.GreekNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of ancient Greece, as used in Athens (Attica). The foot (<em>pous</em>) and the <em>drachma</em> are the base units for length and
 * mass, and the day (<em>hemera</em>) the one for time.
 * <p>
 * The ratios between the units are exact, but their sizes are only known approximately, and they differed from city to city. The other
 * dimensions are SI.
 * <p>
 * The symbols are the Greek names, written in capitals and without accents or breathing marks, as in the inscriptions of the time:
 * the lowercase letters, accents and breathing marks were only introduced in the Hellenistic and Byzantine periods. The transliterated
 * names can be parsed too.
 *
 * <h2>Sources</h2>
 * The ratios, the Greek names and the sizes are from Wikipedia. <strong>Estimated by us</strong>, and not from a source, are the value that
 * is used for the {@link Greek#pous foot}, and the uncertainties of the foot, the {@link Greek#drachma drachma} and the
 * {@link #kotyle kotyle}. The sizes of the other units follow from these.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement">Wikipedia: Ancient Greek units of measurement</a>
 * @see <a href="https://en.wikipedia.org/wiki/Stadion_(unit)">Wikipedia: Stadion (unit)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_drachma">Wikipedia: Ancient drachma</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hour">Wikipedia: Hour</a>
 * @see <a href="https://en.wikipedia.org/wiki/Callippic_cycle">Wikipedia: Callippic cycle</a>
 * @see <a href="https://en.wikipedia.org/wiki/Olympiad">Wikipedia: Olympiad</a>
 * @since 1.1
 */
public final class GreekUnits implements SystemOfMeasurements<SIDimension> {

    public static final GreekUnits INSTANCE = new GreekUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of ancient Greece, as used in Athens, based on the foot (pous), the drachma and the day (hemera). The sizes of the first two are only known approximately.",
        new Link("Wikipedia: Ancient Greek units of measurement", "https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement"),
        new Link("Wikipedia: Stadion (unit)", "https://en.wikipedia.org/wiki/Stadion_(unit)"),
        new Link("Wikipedia: Ancient drachma", "https://en.wikipedia.org/wiki/Ancient_drachma"),
        new Link("Wikipedia: Hour", "https://en.wikipedia.org/wiki/Hour"),
        new Link("Wikipedia: Callippic cycle", "https://en.wikipedia.org/wiki/Callippic_cycle"),
        new Link("Wikipedia: Olympiad", "https://en.wikipedia.org/wiki/Olympiad")
    );

    private GreekUnits() {
    }

    @Override
    public String getName() {
        return "Ancient Greek";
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
    public Optional<Numerals> getNumerals() {
        return Optional.of(GreekNumerals.INSTANCE);
    }

    /**
     * The symbols are in Greek, but the names can be typed more easily in Latin script.
     */
    @Override
    public Map<String, Units> getAliases() {
        return ALIASES;
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Greek.pous;
            case M -> Greek.drachma;
            case T -> Greek.hemera;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Greek> getBaseUnits() {
        return Arrays.asList(Greek.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Greek implements BaseUnit<SIDimension> {
        /**
         * <a href="https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement#Length">Wikipedia</a> gives about 296 mm for Athens, but also
         * 308.2 mm, which fits an Attic stadion of 185 m.
         * <p>
         * Estimated by us: we use the middle of these, with an uncertainty that covers both.
         */
        pous(SIDimension.L, "ΠΟΥΣ", "pous, foot", uncertain(0.302, 0.006)),
        /**
         * 4.31 g in the Attic standard, according to
         * <a href="https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement#Mass">Wikipedia</a>. It was a coin too.
         * <p>
         * Estimated by us: the uncertainty of 0.05 g. Weights that were found vary more than that.
         */
        drachma(SIDimension.M, "ΔΡΑΧΜΗ", "drachma, a weight of about 4.3 gram", uncertain(0.00431, 0.00005)),
        hemera(SIDimension.T, "ΗΜΕΡΑ", "hemera, day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return GreekUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> daktylos =
        new DerivedUnit<SIDimension>("ΔΑΚΤΥΛΟΣ", "daktylos, finger, 1/16 foot", exactly(1d / 16), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> palaiste =
        new DerivedUnit<SIDimension>("ΠΑΛΑΙΣΤΗ", "palaiste, palm, 1/4 foot", exactly(0.25), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> spithame =
        new DerivedUnit<SIDimension>("ΣΠΙΘΑΜΗ", "spithame, span, 3/4 foot", exactly(0.75), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> pechys =
        new DerivedUnit<SIDimension>("ΠΗΧΥΣ", "pechys, cubit, 1 1/2 feet", exactly(1.5), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> bema =
        new DerivedUnit<SIDimension>("ΒΗΜΑ", "bema, (double) pace, 5 feet", exactly(5d), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> orgyia =
        new DerivedUnit<SIDimension>("ΟΡΓΥΙΑ", "orgyia, fathom, 6 feet", exactly(6d), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    /** The same word was used for the area of a square with this side. Here that is {@code ΠΛΕΘΡΟΝ²}. */
    public static final DerivedUnit<SIDimension> plethron =
        new DerivedUnit<SIDimension>("ΠΛΕΘΡΟΝ", "plethron, 100 feet", exactly(100d), Greek.pous)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> stadion =
        new DerivedUnit<SIDimension>("ΣΤΑΔΙΟΝ", "stadion, the length of a running track, 600 feet", exactly(600d), Greek.pous)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> parasanges =
        new DerivedUnit<SIDimension>("ΠΑΡΑΣΑΓΓΗΣ", "parasanges, 30 stadia, adopted from Persia", exactly(30d), stadion)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> aroura =
        new DerivedUnit<SIDimension>("ΑΡΟΥΡΑ", "aroura, field, 2500 square feet", exactly(2500d), Greek.pous.pow(2))
            .withQuantity(Quantity.AREA);

    /**
     * According to <a href="https://en.wikipedia.org/wiki/Ancient_Greek_units_of_measurement#Volume">Wikipedia</a> this is 272.8 ml in
     * Attica, but it varied from 210 to 330 ml elsewhere.
     * <p>
     * Estimated by us: the uncertainty of 5 ml.
     */
    public static final DerivedUnit<SIDimension> kotyle =
        new DerivedUnit<SIDimension>("ΚΟΤΥΛΗ", "kotyle, cup, about 0.27 litre", uncertain(0.2728, 0.005), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> kyathos =
        new DerivedUnit<SIDimension>("ΚΥΑΘΟΣ", "kyathos, ladle, 1/6 kotyle", exactly(1d / 6), kotyle)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> xestes =
        new DerivedUnit<SIDimension>("ΞΕΣΤΗΣ", "xestes, pint, 2 kotylai", exactly(2d), kotyle)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> chous =
        new DerivedUnit<SIDimension>("ΧΟΥΣ", "chous, jug, 12 kotylai, for liquids", exactly(12d), kotyle)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> metretes =
        new DerivedUnit<SIDimension>("ΜΕΤΡΗΤΗΣ", "metretes, amphora, 12 choes, for liquids", exactly(12d), chous)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> choinix =
        new DerivedUnit<SIDimension>("ΧΟΙΝΙΞ", "choinix, 4 kotylai, for dry goods. The daily grain ration of a man", exactly(4d), kotyle)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> medimnos =
        new DerivedUnit<SIDimension>("ΜΕΔΙΜΝΟΣ", "medimnos, 48 choinikes, for dry goods", exactly(48d), choinix)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> obolos =
        new DerivedUnit<SIDimension>("ΟΒΟΛΟΣ", "obolos, 1/6 drachma", exactly(1d / 6), Greek.drachma)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> mna =
        new DerivedUnit<SIDimension>("ΜΝΑ", "mna, mina, 100 drachmai", exactly(100d), Greek.drachma)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> talanton =
        new DerivedUnit<SIDimension>("ΤΑΛΑΝΤΟΝ", "talanton, talent, 60 minas", exactly(60d), mna)
            .withQuantity(Quantity.MASS);

    /** The equal hour, probably introduced by Hipparchus (2nd century BC). In daily life there were 12 hours between sunrise and sunset, so their length varied. */
    public static final DerivedUnit<SIDimension> hora =
        new DerivedUnit<SIDimension>("ΩΡΑ", "hora, (equal) hour, 1/24 day", exactly(1d / 24), Greek.hemera)
            .withQuantity(Quantity.TIME);

    /** The average month according to Callippus (4th century BC): 940 months are 27 759 days. In practice months had 29 or 30 days. */
    public static final DerivedUnit<SIDimension> men =
        new DerivedUnit<SIDimension>("ΜΗΝ", "men, month of about 29.53 days", exactly(27_759d / 940), Greek.hemera)
            .withQuantity(Quantity.TIME);

    /** The average year according to Callippus: 76 years are 27 759 days. In practice years had 12 or 13 months. */
    public static final DerivedUnit<SIDimension> etos =
        new DerivedUnit<SIDimension>("ΕΤΟΣ", "etos, year of 365.25 days", exactly(365.25), Greek.hemera)
            .withQuantity(Quantity.TIME);

    /** The period between two Olympic Games. */
    public static final DerivedUnit<SIDimension> olympias =
        new DerivedUnit<SIDimension>("ΟΛΥΜΠΙΑΣ", "olympias, olympiad, 4 years", exactly(4d), etos)
            .withQuantity(Quantity.TIME);

    /**
     * Lengths, areas, volumes, masses and times are shown in the unit that fits. For volumes those are the units for liquids.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(daktylos, Greek.pous, orgyia, plethron, stadion))
        .preferOneOf(Quantity.DISTANCE, List.of(daktylos, Greek.pous, orgyia, plethron, stadion))
        .preferOneOf(Quantity.AREA, List.of(Greek.pous.pow(2), aroura, plethron.pow(2)))
        .preferOneOf(Quantity.VOLUME, List.of(kyathos, kotyle, chous, metretes))
        .preferOneOf(Quantity.MASS, List.of(obolos, Greek.drachma, mna, talanton))
        .preferOneOf(Quantity.TIME, List.of(hora, Greek.hemera, men, etos, olympias))
        .build();

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("pous", Greek.pous),
        Map.entry("drachma", Greek.drachma),
        Map.entry("hemera", Greek.hemera),
        Map.entry("daktylos", daktylos),
        Map.entry("palaiste", palaiste),
        Map.entry("spithame", spithame),
        Map.entry("pechys", pechys),
        Map.entry("bema", bema),
        Map.entry("orgyia", orgyia),
        Map.entry("plethron", plethron),
        Map.entry("stadion", stadion),
        Map.entry("parasanges", parasanges),
        Map.entry("aroura", aroura),
        Map.entry("kotyle", kotyle),
        Map.entry("kyathos", kyathos),
        Map.entry("xestes", xestes),
        Map.entry("chous", chous),
        Map.entry("metretes", metretes),
        Map.entry("choinix", choinix),
        Map.entry("medimnos", medimnos),
        Map.entry("obolos", obolos),
        Map.entry("mna", mna),
        Map.entry("talanton", talanton),
        Map.entry("hora", hora),
        Map.entry("men", men),
        Map.entry("etos", etos),
        Map.entry("olympias", olympias)
    );
}

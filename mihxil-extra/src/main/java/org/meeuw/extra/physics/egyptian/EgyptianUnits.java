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
package org.meeuw.extra.physics.egyptian;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.EgyptianNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of ancient Egypt, as in use in the New Kingdom (about 1550-1069 BC). The royal cubit (<em>meh nisut</em>) and the
 * <em>deben</em> are the base units for length and mass.
 * <p>
 * The ratios between the units are exact, but their sizes are only known from surviving cubit rods and weights, so the base
 * units are uncertain. The size of some units changed over time: in the Old and Middle Kingdom the deben was only about 13.6 g,
 * and the khar was 20 hekat.
 * <p>
 * The base unit of time is the day. Hours originally varied in length, equal ones are only known since 127 BC, and minutes
 * since Ptolemy (2nd century AD). They are provided nevertheless, because without them short times can hardly be expressed.
 * Seconds are not used. The year is the one of the civil calendar, which had no leap days. The other dimensions are SI.
 * <p>
 * The symbols are in hieroglyphs, with the signs one after the other, rather than grouped in blocks. The names can be parsed
 * too.
 *
 * <h2>Sources</h2>
 * The ratios, the hieroglyphs, the size of the cubit and the units of time are from Wikipedia, the size of the New Kingdom
 * deben is from UCL. <strong>Estimated by us</strong>, and not from a source, are the uncertainties of the
 * {@link Egyptian#meh cubit} and the {@link Egyptian#deben deben}. The sizes of the other units of length, area, volume and
 * mass follow from these two. The spelling of the names is ours too, where the source only gives a transliteration without
 * vowels (like <em>hrw</em>, <em>wnwt</em> and <em>ꜣbd</em>).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_Egyptian_units_of_measurement">Wikipedia: Ancient Egyptian units of measurement</a>
 * @see <a href="https://en.wikipedia.org/wiki/Deben_(unit)">Wikipedia: Deben (unit)</a>
 * @see <a href="https://en.wikipedia.org/wiki/Hekat">Wikipedia: Hekat</a>
 * @see <a href="https://www.ucl.ac.uk/museums-static/digitalegypt//weights/weight.html">UCL, Digital Egypt: Weights in ancient Egypt</a>
 * @since 1.1
 */
public final class EgyptianUnits implements SystemOfMeasurements<SIDimension> {

    public static final EgyptianUnits INSTANCE = new EgyptianUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of the New Kingdom (about 1550-1069 BC), based on the royal cubit, the deben and the day. The sizes of the first two are only known approximately. Equal hours and minutes are from later times.",
        new Link("Wikipedia: Ancient Egyptian units of measurement", "https://en.wikipedia.org/wiki/Ancient_Egyptian_units_of_measurement"),
        new Link("Wikipedia: Deben (unit)", "https://en.wikipedia.org/wiki/Deben_(unit)"),
        new Link("Wikipedia: Hekat", "https://en.wikipedia.org/wiki/Hekat"),
        new Link("UCL, Digital Egypt: Weights in ancient Egypt", "https://www.ucl.ac.uk/museums-static/digitalegypt//weights/weight.html")
    );

    private EgyptianUnits() {
    }

    @Override
    public String getName() {
        return "Ancient Egyptian";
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
     * The names of the units, which are easier to type than their symbols.
     */
    @Override
    public Map<String, Units> getAliases() {
        return ALIASES;
    }

    @Override
    public Optional<Numerals> getNumerals() {
        return Optional.of(EgyptianNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Egyptian.meh;
            case M -> Egyptian.deben;
            case T -> Egyptian.heru;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Egyptian> getBaseUnits() {
        return Arrays.asList(Egyptian.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Egyptian implements BaseUnit<SIDimension> {
        /**
         * <a href="https://en.wikipedia.org/wiki/Ancient_Egyptian_units_of_measurement#Length">Wikipedia</a> gives both 52.3
         * and 52.5 cm.
         * <p>
         * Estimated by us: we use the middle of these, with an uncertainty that covers both.
         */
        meh(SIDimension.L, "𓂣", "meh, royal cubit", uncertain(0.524, 0.001)),
        /**
         * 91 g according to <a href="https://www.ucl.ac.uk/museums-static/digitalegypt//weights/weight.html">UCL</a>.
         * <p>
         * Estimated by us: the uncertainty of 1 g. <a href="https://en.wikipedia.org/wiki/Deben_(unit)">Wikipedia</a> gives 90
         * to 95 g, so it may be larger.
         */
        deben(SIDimension.M, "𓂧𓃀𓈖𓄲", "deben, a weight of about 91 gram", uncertain(0.091, 0.001)),
        heru(SIDimension.T, "𓇳", "heru, day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return EgyptianUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> djeba =
        new DerivedUnit<SIDimension>("𓂭", "djeba, digit, 1/28 cubit", exactly(1d / 28), Egyptian.meh)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> shesep =
        new DerivedUnit<SIDimension>("𓂪", "shesep, palm, 1/7 cubit", exactly(1d / 7), Egyptian.meh)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> khet =
        new DerivedUnit<SIDimension>("𓏌𓅱𓎛", "khet, rod of cord, 100 cubits", exactly(100d), Egyptian.meh)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> iteru =
        new DerivedUnit<SIDimension>("𓇋𓏏𓂋𓅱𓈘", "iteru, river measure, 20000 cubits", exactly(20_000d), Egyptian.meh)
            .withQuantity(Quantity.LENGTH);

    /** Also known by its Greek name 'aroura' */
    public static final DerivedUnit<SIDimension> setat =
        new DerivedUnit<SIDimension>("𓋴𓏏𓄝𓏏𓏭", "setat, square khet", exactly(10_000d), Egyptian.meh.pow(2))
            .withQuantity(Quantity.AREA);

    /** The basic measure for grain, bread and beer. There are 30 of them in a cubic cubit. */
    public static final DerivedUnit<SIDimension> hekat =
        new DerivedUnit<SIDimension>("𓌽", "hekat, barrel, 1/30 cubic cubit", exactly(1d / 30), Egyptian.meh.pow(3))
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> hin =
        new DerivedUnit<SIDimension>("𓉔𓈖𓏌𓍢𓏊", "hin, jar, 1/10 hekat", exactly(0.1), hekat)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> ro =
        new DerivedUnit<SIDimension>("𓂋", "ro, mouthful, 1/320 hekat", exactly(1d / 320), hekat)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> khar =
        new DerivedUnit<SIDimension>("𓐍𓂋", "khar, sack, 16 hekat", exactly(16d), hekat)
            .withQuantity(Quantity.VOLUME);

    /** The 'qedet'. The last hieroglyph (Gardiner S106) is missing in its symbol, it is not in the basic Unicode block. */
    public static final DerivedUnit<SIDimension> kite =
        new DerivedUnit<SIDimension>("𓐪𓏏", "kite, qedet, 1/10 deben", exactly(0.1), Egyptian.deben)
            .withQuantity(Quantity.MASS);

    /** An hour of fixed length, as used since 127 BC. Before that, their length varied. */
    public static final DerivedUnit<SIDimension> wenut =
        new DerivedUnit<SIDimension>("𓃹𓈖𓏌𓏏𓇼𓇳", "wenut, hour, 1/24 day", exactly(1d / 24), Egyptian.heru)
            .withQuantity(Quantity.TIME);

    /** The Egyptian week, named after the 36 groups of stars that rise one after the other during the year */
    public static final DerivedUnit<SIDimension> decan =
        new DerivedUnit<SIDimension>("𓋴𓋴𓋴𓏲𓇳𓎆", "decan, week, 10 days", exactly(10d), Egyptian.heru)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> abed =
        new DerivedUnit<SIDimension>("𓇹", "abed, month, 30 days", exactly(30d), Egyptian.heru)
            .withQuantity(Quantity.TIME);

    /** The year of the civil calendar: 12 months, and 5 extra days */
    public static final DerivedUnit<SIDimension> renpet =
        new DerivedUnit<SIDimension>("𓆳𓏏𓏤", "renpet, year, 365 days", exactly(365d), Egyptian.heru)
            .withQuantity(Quantity.TIME);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("meh", Egyptian.meh),
        Map.entry("deben", Egyptian.deben),
        Map.entry("heru", Egyptian.heru),
        Map.entry("djeba", djeba),
        Map.entry("shesep", shesep),
        Map.entry("khet", khet),
        Map.entry("iteru", iteru),
        Map.entry("setat", setat),
        Map.entry("hekat", hekat),
        Map.entry("hin", hin),
        Map.entry("ro", ro),
        Map.entry("khar", khar),
        Map.entry("kite", kite),
        Map.entry("wenut", wenut),
        Map.entry("decan", decan),
        Map.entry("abed", abed),
        Map.entry("renpet", renpet)
    );

    /**
     * Lengths, areas, volumes, masses and times are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(djeba, shesep, Egyptian.meh, khet, iteru))
        .preferOneOf(Quantity.DISTANCE, List.of(djeba, shesep, Egyptian.meh, khet, iteru))
        .preferOneOf(Quantity.AREA, List.of(Egyptian.meh.pow(2), setat))
        .preferOneOf(Quantity.VOLUME, List.of(ro, hin, hekat, khar))
        .preferOneOf(Quantity.MASS, List.of(kite, Egyptian.deben))
        .preferOneOf(Quantity.TIME, List.of(SI.min, wenut, Egyptian.heru, decan, abed, renpet))
        .build();
}

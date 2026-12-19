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
package org.meeuw.extra.physics.japanese;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.JapaneseNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * The traditional Japanese units (<em>shakkanhō</em>, 尺貫法), as defined by the law of 1891 in terms of the metre and the
 * kilogram. They were in official use until 1958. The symbols are in kanji.
 * <p>
 * The <em>shaku</em> and the <em>kan</em> are the base units for length and mass. The other dimensions are SI.
 *
 * <h2>Sources</h2>
 * All definitions, ratios and kanji are from Wikipedia. Nothing is estimated: the law defines the units exactly. Only the
 * spelling of the names is simplified by us (like <em>sho</em> for <em>shō</em>).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Japanese_units_of_measurement">Wikipedia: Japanese units of measurement</a>
 * @since 1.1
 */
public final class JapaneseUnits implements SystemOfMeasurements<SIDimension> {

    public static final JapaneseUnits INSTANCE = new JapaneseUnits();

    private static final Description DESCRIPTION = Description.of(
        "The traditional shakkanhō (尺貫法), based on the shaku and the kan, as defined in 1891 and officially used until 1958.",
        new Link("Wikipedia: Japanese units of measurement", "https://en.wikipedia.org/wiki/Japanese_units_of_measurement")
    );

    private JapaneseUnits() {
    }

    @Override
    public String getName() {
        return "Japanese";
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
        return Optional.of(JapaneseNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Japanese.shaku;
            case M -> Japanese.kan;
            case T -> SIUnit.s;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Japanese> getBaseUnits() {
        return Arrays.asList(Japanese.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Japanese implements BaseUnit<SIDimension> {
        /**
         * Exactly 10/33 m, by the <a href="https://en.wikipedia.org/wiki/Japanese_units_of_measurement#History">law of
         * 1891</a>.
         */
        shaku(SIDimension.L, "尺", "shaku, foot", exactly(10d / 33)),
        /**
         * Exactly 15/4 kg, by the <a href="https://en.wikipedia.org/wiki/Japanese_units_of_measurement#History">law of
         * 1891</a>.
         */
        kan(SIDimension.M, "貫", "kan, 3.75 kilogram", exactly(3.75));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return JapaneseUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> bu =
        new DerivedUnit<SIDimension>("分", "bu, 1/100 shaku", exactly(0.01), Japanese.shaku)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> sun =
        new DerivedUnit<SIDimension>("寸", "sun, inch, 1/10 shaku", exactly(0.1), Japanese.shaku)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> ken =
        new DerivedUnit<SIDimension>("間", "ken, fathom, 6 shaku", exactly(6d), Japanese.shaku)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> jo =
        new DerivedUnit<SIDimension>("丈", "jo, 10 shaku", exactly(10d), Japanese.shaku)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> cho =
        new DerivedUnit<SIDimension>("町", "cho, 60 ken", exactly(60d), ken)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> ri =
        new DerivedUnit<SIDimension>("里", "ri, mile, 36 cho", exactly(36d), cho)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> tsubo =
        new DerivedUnit<SIDimension>("坪", "tsubo, a square ken", exactly(36d), Japanese.shaku.pow(2))
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> tatami =
        new DerivedUnit<SIDimension>("畳", "tatami, mat, 1/2 tsubo", exactly(0.5), tsubo)
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> se =
        new DerivedUnit<SIDimension>("畝", "se, 30 tsubo", exactly(30d), tsubo)
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> tan =
        new DerivedUnit<SIDimension>("反", "tan, 300 tsubo", exactly(300d), tsubo)
            .withQuantity(Quantity.AREA);

    /** Nearly a hectare */
    public static final DerivedUnit<SIDimension> chobu =
        new DerivedUnit<SIDimension>("町歩", "chobu, 3000 tsubo", exactly(3000d), tsubo)
            .withQuantity(Quantity.AREA);

    /** Sake is still sold in bottles of this size */
    public static final DerivedUnit<SIDimension> sho =
        new DerivedUnit<SIDimension>("升", "sho, about 1.8 litre", exactly(2401d / 1331), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> go =
        new DerivedUnit<SIDimension>("合", "go, cup, 1/10 sho", exactly(0.1), sho)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> to =
        new DerivedUnit<SIDimension>("斗", "to, 10 sho", exactly(10d), sho)
            .withQuantity(Quantity.VOLUME);

    /** The rice for one person for a year */
    public static final DerivedUnit<SIDimension> koku =
        new DerivedUnit<SIDimension>("石", "koku, 100 sho", exactly(100d), sho)
            .withQuantity(Quantity.VOLUME);

    /** Still used for pearls */
    public static final DerivedUnit<SIDimension> momme =
        new DerivedUnit<SIDimension>("匁", "momme, 3.75 gram, 1/1000 kan", exactly(0.001), Japanese.kan)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> kin =
        new DerivedUnit<SIDimension>("斤", "kin, catty, 160 momme", exactly(160d), momme)
            .withQuantity(Quantity.MASS);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("shaku", Japanese.shaku),
        Map.entry("kan", Japanese.kan),
        Map.entry("bu", bu),
        Map.entry("sun", sun),
        Map.entry("ken", ken),
        Map.entry("jo", jo),
        Map.entry("cho", cho),
        Map.entry("ri", ri),
        Map.entry("tsubo", tsubo),
        Map.entry("tatami", tatami),
        Map.entry("se", se),
        Map.entry("tan", tan),
        Map.entry("chobu", chobu),
        Map.entry("sho", sho),
        Map.entry("go", go),
        Map.entry("to", to),
        Map.entry("koku", koku),
        Map.entry("momme", momme),
        Map.entry("kin", kin)
    );

    /**
     * The quantities are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(bu, sun, Japanese.shaku, ken, cho, ri))
        .preferOneOf(Quantity.DISTANCE, List.of(bu, sun, Japanese.shaku, ken, cho, ri))
        .preferOneOf(Quantity.AREA, List.of(Japanese.shaku.pow(2), tsubo, tan, chobu))
        .preferOneOf(Quantity.VOLUME, List.of(go, sho, to, koku))
        .preferOneOf(Quantity.MASS, List.of(momme, kin, Japanese.kan))
        .build();
}

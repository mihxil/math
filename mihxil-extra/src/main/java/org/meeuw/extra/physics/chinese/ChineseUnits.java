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
package org.meeuw.extra.physics.chinese;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.ChineseNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of ancient China, with the sizes they had in the Han dynasty (about 200 BC to 200 AD), so after the first emperor
 * had standardized them. The symbols are the (traditional) Chinese characters.
 * <p>
 * The ratios between the units are exact, but the sizes of the base units are only known approximately. The other dimensions
 * are SI.
 * <p>
 * Japan took over many of these units, with the same signs, but the sizes changed. So, e.g. {@code 尺} is ambiguous. It is only
 * read as a <em>chi</em> if this is the {@link UnitsConfiguration#getPreferredSystem() preferred system}, and otherwise as a Japanese
 * <em>shaku</em>. The name <em>chi</em> is not ambiguous.
 *
 * <h2>Sources</h2>
 * The sizes and ratios are from Wikipedia. <strong>Estimated by us</strong>, and not from a source, are the uncertainties of the
 * {@link Chinese#chi}, the {@link Chinese#jin} and the {@link #sheng}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Chinese_units_of_measurement">Wikipedia: Chinese units of measurement</a>
 * @see <a href="https://en.wikipedia.org/wiki/Li_(unit)">Wikipedia: Li</a>
 * @see <a href="https://en.wikipedia.org/wiki/Mu_(land)">Wikipedia: Mu</a>
 * @see <a href="https://en.wikipedia.org/wiki/Sheng_(volume)">Wikipedia: Sheng</a>
 * @see <a href="https://en.wikipedia.org/wiki/Traditional_Chinese_timekeeping">Wikipedia: Traditional Chinese timekeeping</a>
 * @see <a href="https://en.wikipedia.org/wiki/Chinese_calendar">Wikipedia: Chinese calendar</a>
 * @since 1.1
 */
public final class ChineseUnits implements SystemOfMeasurements<SIDimension> {

    public static final ChineseUnits INSTANCE = new ChineseUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of the Han dynasty (about 200 BC - 200 AD), based on the foot (chi), the catty (jin) and the day (ri). The sizes are only known approximately.",
        new Link("Wikipedia: Chinese units of measurement", "https://en.wikipedia.org/wiki/Chinese_units_of_measurement"),
        new Link("Wikipedia: Li", "https://en.wikipedia.org/wiki/Li_(unit)"),
        new Link("Wikipedia: Mu", "https://en.wikipedia.org/wiki/Mu_(land)"),
        new Link("Wikipedia: Sheng", "https://en.wikipedia.org/wiki/Sheng_(volume)"),
        new Link("Wikipedia: Traditional Chinese timekeeping", "https://en.wikipedia.org/wiki/Traditional_Chinese_timekeeping"),
        new Link("Wikipedia: Chinese calendar", "https://en.wikipedia.org/wiki/Chinese_calendar")
    );

    private ChineseUnits() {
    }

    @Override
    public String getName() {
        return "Ancient Chinese";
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
     * The names of the units, which are easier to type than their symbols. They are in pinyin, but without the tones, except for
     * <em>bù</em>, <em>mǔ</em> and <em>rì</em>, because there are Japanese and Babylonian units that are called <em>bu</em>, <em>mu</em> and <em>ri</em>.
     */
    @Override
    public Map<String, Units> getAliases() {
        return ALIASES;
    }

    @Override
    public Optional<Numerals> getNumerals() {
        return Optional.of(ChineseNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Chinese.chi;
            case M -> Chinese.jin;
            case T -> Chinese.ri;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Chinese> getBaseUnits() {
        return Arrays.asList(Chinese.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Chinese implements BaseUnit<SIDimension> {
        /**
         * 23.1 cm, the length of a surviving bronze ruler of the Western Han, according to
         * <a href="https://en.wikipedia.org/wiki/Chinese_units_of_measurement#Length">Wikipedia</a>. This also gives the 415.8 m of the {@link ChineseUnits#li}.
         * <p>
         * Estimated by us: the uncertainty of 2 mm.
         */
        chi(SIDimension.L, "尺", "chi, foot", uncertain(0.231, 0.002)),
        /**
         * 248 g in the Western Han, according to <a href="https://en.wikipedia.org/wiki/Chinese_units_of_measurement#Mass">Wikipedia</a>. Later, in the Eastern Han, it was 220 g.
         * <p>
         * Estimated by us: the uncertainty of 2%.
         */
        jin(SIDimension.M, "斤", "jin, catty", uncertain(0.248, 0.005)),
        ri(SIDimension.T, "日", "ri, day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return ChineseUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> cun =
        new DerivedUnit<SIDimension>("寸", "cun, inch, 1/10 foot", exactly(0.1), Chinese.chi)
            .withQuantity(Quantity.LENGTH);

    /**
     * A double pace. It was 6 feet in the Han dynasty, and 5 feet later.
     */
    public static final DerivedUnit<SIDimension> bu =
        new DerivedUnit<SIDimension>("步", "bu, pace, 6 feet", exactly(6d), Chinese.chi)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> zhang =
        new DerivedUnit<SIDimension>("丈", "zhang, 10 feet", exactly(10d), Chinese.chi)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> li =
        new DerivedUnit<SIDimension>("里", "li, mile, 300 paces", exactly(300d), bu)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> mu =
        new DerivedUnit<SIDimension>("畝", "mu, 240 square paces", exactly(240d), bu.pow(2))
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> qing =
        new DerivedUnit<SIDimension>("頃", "qing, 100 mu", exactly(100d), mu)
            .withQuantity(Quantity.AREA);

    /**
     * 200 ml in the Han dynasty, according to <a href="https://en.wikipedia.org/wiki/Sheng_(volume)">Wikipedia</a>.
     * <p>
     * Estimated by us: the uncertainty of 2.5%.
     */
    public static final DerivedUnit<SIDimension> sheng =
        new DerivedUnit<SIDimension>("升", "sheng, pint, about 0.2 litre", uncertain(0.2, 0.005), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> ge =
        new DerivedUnit<SIDimension>("合", "ge, 1/10 sheng", exactly(0.1), sheng)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> dou =
        new DerivedUnit<SIDimension>("斗", "dou, ladle, 10 sheng", exactly(10d), sheng)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> hu =
        new DerivedUnit<SIDimension>("斛", "hu, 10 dou", exactly(10d), dou)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> liang =
        new DerivedUnit<SIDimension>("兩", "liang, tael, 1/16 catty", exactly(1d / 16), Chinese.jin)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> zhu =
        new DerivedUnit<SIDimension>("銖", "zhu, 1/24 tael", exactly(1d / 24), liang)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> jun =
        new DerivedUnit<SIDimension>("鈞", "jun, 30 catties", exactly(30d), Chinese.jin)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> dan =
        new DerivedUnit<SIDimension>("石", "dan, stone, 120 catties", exactly(120d), Chinese.jin)
            .withQuantity(Quantity.MASS);

    /**
     * A mark on the water clock. Nowadays it is a quarter of an hour.
     */
    public static final DerivedUnit<SIDimension> ke =
        new DerivedUnit<SIDimension>("刻", "ke, 1/100 day", exactly(0.01), Chinese.ri)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> shi =
        new DerivedUnit<SIDimension>("時", "shi, double hour, 1/12 day", exactly(1d / 12), Chinese.ri)
            .withQuantity(Quantity.TIME);

    /**
     * The solar year of 365 385/1539 days of the Taichu calendar, introduced by emperor Wu of Han in 104 BC, according to
     * <a href="https://en.wikipedia.org/wiki/Chinese_calendar">Wikipedia</a>.
     */
    public static final DerivedUnit<SIDimension> sui =
        new DerivedUnit<SIDimension>("歲", "sui, solar year", exactly(365 + 385d / 1539), Chinese.ri)
            .withQuantity(Quantity.TIME);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("chi", Chinese.chi),
        Map.entry("jin", Chinese.jin),
        Map.entry("rì", Chinese.ri),
        Map.entry("cun", cun),
        Map.entry("bù", bu),
        Map.entry("zhang", zhang),
        Map.entry("li", li),
        Map.entry("mǔ", mu),
        Map.entry("qing", qing),
        Map.entry("sheng", sheng),
        Map.entry("ge", ge),
        Map.entry("dou", dou),
        Map.entry("hu", hu),
        Map.entry("liang", liang),
        Map.entry("zhu", zhu),
        Map.entry("jun", jun),
        Map.entry("dan", dan),
        Map.entry("ke", ke),
        Map.entry("shi", shi),
        Map.entry("sui", sui)
    );

    /**
     * The quantities are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(cun, Chinese.chi, bu, li))
        .preferOneOf(Quantity.DISTANCE, List.of(cun, Chinese.chi, bu, li))
        .preferOneOf(Quantity.AREA, List.of(Chinese.chi.pow(2), bu.pow(2), mu, qing))
        .preferOneOf(Quantity.VOLUME, List.of(ge, sheng, dou, hu))
        .preferOneOf(Quantity.MASS, List.of(zhu, liang, Chinese.jin, jun, dan))
        .preferOneOf(Quantity.TIME, List.of(ke, shi, Chinese.ri, sui))
        .build();
}

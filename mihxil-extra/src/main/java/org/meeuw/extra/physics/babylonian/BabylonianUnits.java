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
package org.meeuw.extra.physics.babylonian;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.BabylonianNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of Babylon, which it took over from the Sumerians. The names are the Sumerian ones, and the symbols are in
 * cuneiform. Many ratios are sexagesimal: there are 60 shekels (<em>gin</em>) in a mina (<em>mana</em>), and 60 of those in a
 * talent (<em>gun</em>).
 * <p>
 * The ratios between the units are exact, but the sizes of the base units are only known approximately. The other dimensions
 * are SI.
 * <p>
 * Several signs were used for more than one quantity. Here every sign has one meaning: e.g. the <em>gin</em> is the weight
 * only.
 *
 * <h2>Sources</h2>
 * The ratios, the cuneiform signs and the size of the mina are from Wikipedia. <strong>Estimated by us</strong>, and not from a
 * source, are the exact value and the uncertainty of the {@link Babylonian#kush cubit}, and the uncertainty of the
 * {@link #sila}. The sizes of the other units of length, area and volume follow from these two. The spelling of the names is
 * simplified by us (like <em>kush</em> for <em>kuš₃</em>).
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ancient_Mesopotamian_units_of_measurement">Wikipedia: Ancient Mesopotamian units of measurement</a>
 * @since 1.1
 */
public final class BabylonianUnits implements SystemOfMeasurements<SIDimension> {

    public static final BabylonianUnits INSTANCE = new BabylonianUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of Babylon and Sumer, based on the cubit (kush), the mina (mana) and the day (ud), many of them in steps of 60. The sizes are only known approximately.",
        new Link("Wikipedia: Ancient Mesopotamian units of measurement", "https://en.wikipedia.org/wiki/Ancient_Mesopotamian_units_of_measurement")
    );

    private BabylonianUnits() {
    }

    @Override
    public String getName() {
        return "Babylonian";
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
        return Optional.of(BabylonianNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Babylonian.kush;
            case M -> Babylonian.mana;
            case T -> Babylonian.ud;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Babylonian> getBaseUnits() {
        return Arrays.asList(Babylonian.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Babylonian implements BaseUnit<SIDimension> {
        /**
         * Estimated by us: 50 ± 0.5 cm.
         * <a href="https://en.wikipedia.org/wiki/Ancient_Mesopotamian_units_of_measurement">Wikipedia</a> has no size for the
         * cubit itself, but it follows from its approximate sizes of the {@link BabylonianUnits#ush cable} (357.8 m, so 49.7
         * cm) and the {@link BabylonianUnits#sar garden} (36 m², so 50 cm).
         */
        kush(SIDimension.L, "𒌑", "kush, cubit", uncertain(0.5, 0.005)),
        /**
         * The average of surviving weights from Ur and Nippur, with their standard deviation, according to
         * <a href="https://en.wikipedia.org/wiki/Ancient_Mesopotamian_units_of_measurement#Mass_or_weight">Wikipedia</a>.
         */
        mana(SIDimension.M, "𒈠𒈾", "mana, mina", uncertain(0.504, 0.020)),
        ud(SIDimension.T, "𒌓", "ud, day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return BabylonianUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> shusi =
        new DerivedUnit<SIDimension>("𒋗𒋛", "shusi, finger, 1/30 cubit", exactly(1d / 30), Babylonian.kush)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> gi =
        new DerivedUnit<SIDimension>("𒄀", "gi, reed, 6 cubits", exactly(6d), Babylonian.kush)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> nindan =
        new DerivedUnit<SIDimension>("𒃻", "nindan, rod, 12 cubits", exactly(12d), Babylonian.kush)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> eshe =
        new DerivedUnit<SIDimension>("𒂠", "eshe, cord, 10 rods", exactly(10d), nindan)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> ush =
        new DerivedUnit<SIDimension>("𒍑", "ush, cable, 60 rods", exactly(60d), nindan)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> danna =
        new DerivedUnit<SIDimension>("𒁕𒈾", "danna, league, 30 cables", exactly(30d), ush)
            .withQuantity(Quantity.DISTANCE);

    public static final DerivedUnit<SIDimension> sar =
        new DerivedUnit<SIDimension>("𒊬", "sar, garden, a square rod", exactly(144d), Babylonian.kush.pow(2))
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> iku =
        new DerivedUnit<SIDimension>("𒃷", "iku, field, 100 gardens", exactly(100d), sar)
            .withQuantity(Quantity.AREA);

    public static final DerivedUnit<SIDimension> bur =
        new DerivedUnit<SIDimension>("𒁓", "bur, estate, 18 fields", exactly(18d), iku)
            .withQuantity(Quantity.AREA);

    /**
     * About 1 litre according to
     * <a href="https://en.wikipedia.org/wiki/Ancient_Mesopotamian_units_of_measurement#Capacity_or_volume">Wikipedia</a>.
     * <p>
     * Estimated by us: the uncertainty of 5%.
     */
    public static final DerivedUnit<SIDimension> sila =
        new DerivedUnit<SIDimension>("𒋡", "sila, bowl, about a litre", uncertain(1, 0.05), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> barig =
        new DerivedUnit<SIDimension>("𒁀𒌷𒂵", "barig, bushel, 60 bowls", exactly(60d), sila)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> gur =
        new DerivedUnit<SIDimension>("𒄥", "gur, gur-cube, 300 bowls", exactly(300d), sila)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> gin =
        new DerivedUnit<SIDimension>("𒂆", "gin, shekel, 1/60 mina", exactly(1d / 60), Babylonian.mana)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> she =
        new DerivedUnit<SIDimension>("𒊺", "she, grain, 1/180 shekel", exactly(1d / 180), gin)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> gun =
        new DerivedUnit<SIDimension>("𒄘", "gun, talent, 60 minas", exactly(60d), Babylonian.mana)
            .withQuantity(Quantity.MASS);

    /** Four minutes, in which the sky turns one degree */
    public static final DerivedUnit<SIDimension> gesh =
        new DerivedUnit<SIDimension>("𒈬𒍑", "gesh, 1/360 day", exactly(1d / 360), Babylonian.ud)
            .withQuantity(Quantity.TIME);

    /**
     * Called <em>bēru</em> in Akkadian. Its Sumerian name is the same as that of the {@link #danna league}, and the sign that
     * the source gives is the one of {@link #gin}, so we use the name as symbol.
     */
    public static final DerivedUnit<SIDimension> beru =
        new DerivedUnit<SIDimension>("beru", "beru, double hour, 1/12 day", exactly(1d / 12), Babylonian.ud)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> itud =
        new DerivedUnit<SIDimension>("𒌗", "itud, month of 30 days", exactly(30d), Babylonian.ud)
            .withQuantity(Quantity.TIME);

    /** The year used for calculations. The calendar itself was lunisolar */
    public static final DerivedUnit<SIDimension> mu =
        new DerivedUnit<SIDimension>("𒈬", "mu, year of 360 days", exactly(360d), Babylonian.ud)
            .withQuantity(Quantity.TIME);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("kush", Babylonian.kush),
        Map.entry("mana", Babylonian.mana),
        Map.entry("ud", Babylonian.ud),
        Map.entry("shusi", shusi),
        Map.entry("gi", gi),
        Map.entry("nindan", nindan),
        Map.entry("eshe", eshe),
        Map.entry("ush", ush),
        Map.entry("danna", danna),
        Map.entry("sar", sar),
        Map.entry("iku", iku),
        Map.entry("bur", bur),
        Map.entry("sila", sila),
        Map.entry("barig", barig),
        Map.entry("gur", gur),
        Map.entry("gin", gin),
        Map.entry("she", she),
        Map.entry("gun", gun),
        Map.entry("gesh", gesh),
        Map.entry("beru", beru),
        Map.entry("itud", itud),
        Map.entry("mu", mu)
    );

    /**
     * The quantities are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(shusi, Babylonian.kush, nindan, ush, danna))
        .preferOneOf(Quantity.DISTANCE, List.of(shusi, Babylonian.kush, nindan, ush, danna))
        .preferOneOf(Quantity.AREA, List.of(Babylonian.kush.pow(2), sar, iku, bur))
        .preferOneOf(Quantity.VOLUME, List.of(sila, barig, gur))
        .preferOneOf(Quantity.MASS, List.of(she, gin, Babylonian.mana, gun))
        .preferOneOf(Quantity.TIME, List.of(gesh, beru, Babylonian.ud, itud, mu))
        .build();
}

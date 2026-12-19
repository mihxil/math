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
package org.meeuw.extra.physics.maya;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.extra.numerals.MayaNumerals;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.uncertain;

/**
 * The units of the Maya. They are best known for their calendar: the <em>Long Count</em> counts days, in steps of (mostly) 20.
 * <p>
 * We found no source for units of mass, so the kilogram is used. The other dimensions are SI too. The Maya script is not in Unicode (except
 * for its {@link MayaNumerals numerals}), so the symbols are just the names.
 *
 * <h2>Sources</h2>
 * The calendar is from Wikipedia. The units of length are from O'Brien and Christiansen, who derived them from measurements of
 * buildings of the Late Classic period. They call their results tentative. The size of the {@link Maya#zapal} and its uncertainty are theirs, so nothing is
 * estimated by us.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Mesoamerican_Long_Count_calendar">Wikipedia: Mesoamerican Long Count calendar</a>
 * @see <a href="https://en.wikipedia.org/wiki/Haab%CA%BC">Wikipedia: Haabʼ</a>
 * @see <a href="https://en.wikipedia.org/wiki/Tzolk%CA%BCin">Wikipedia: Tzolkʼin</a>
 * @see <a href="https://doi.org/10.2307/280400">Patricia J. O'Brien and Hanne D. Christiansen, An Ancient Maya Measurement System, American Antiquity 51 (1986)</a>
 * @since 1.1
 */
public final class MayaUnits implements SystemOfMeasurements<SIDimension> {

    public static final MayaUnits INSTANCE = new MayaUnits();

    private static final Description DESCRIPTION = Description.of(
        "The units of the Maya: the calendar of the Long Count, based on the day (kʼin), and lengths based on the zapal. The Maya are not known to have had units of weight, so that is in kilogram.",
        new Link("Wikipedia: Mesoamerican Long Count calendar", "https://en.wikipedia.org/wiki/Mesoamerican_Long_Count_calendar"),
        new Link("Wikipedia: Haab\u02BC", "https://en.wikipedia.org/wiki/Haab%CA%BC"),
        new Link("Wikipedia: Tzolk\u02BCin", "https://en.wikipedia.org/wiki/Tzolk%CA%BCin"),
        new Link("Patricia J. O'Brien and Hanne D. Christiansen, An Ancient Maya Measurement System, American Antiquity 51 (1986)", "https://doi.org/10.2307/280400")
    );

    private MayaUnits() {
    }

    @Override
    public String getName() {
        return "Maya";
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
     * The names without the glottal stops ({@code ʼ}), which are easier to type. The day is <em>kiin</em>, which is how it is spelled in
     * modern Yucatec (as <em>kʼiin</em>), because <em>kin</em> is a Japanese unit of mass.
     */
    @Override
    public Map<String, Units> getAliases() {
        return ALIASES;
    }

    @Override
    public Optional<Numerals> getNumerals() {
        return Optional.of(MayaNumerals.INSTANCE);
    }

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    @Override
    public @NonNull Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> Maya.zapal;
            case M -> SIUnit.kg;
            case T -> Maya.kin;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Maya> getBaseUnits() {
        return Arrays.asList(Maya.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Maya implements BaseUnit<SIDimension> {
        /**
         * 147 ± 5 cm, according to <a href="https://doi.org/10.2307/280400">O'Brien and Christiansen</a>.
         */
        zapal(SIDimension.L, "zapal", "zapal, about 147 cm", uncertain(1.47, 0.05)),
        kin(SIDimension.T, "kʼin", "kʼin, day", exactly(24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return MayaUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    public static final DerivedUnit<SIDimension> kab =
        new DerivedUnit<SIDimension>("kab", "kab, 1/16 zapal", exactly(1d / 16), Maya.zapal)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> oc =
        new DerivedUnit<SIDimension>("oc", "oc, 1/9 zapal", exactly(1d / 9), Maya.zapal)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> xoot =
        new DerivedUnit<SIDimension>("xóotʼ", "xóotʼ, 1/144 zapal", exactly(1d / 144), Maya.zapal)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> winal =
        new DerivedUnit<SIDimension>("winal", "winal, 20 days", exactly(20d), Maya.kin)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> tun =
        new DerivedUnit<SIDimension>("tun", "tun, 18 winal, 360 days", exactly(18d), winal)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> katun =
        new DerivedUnit<SIDimension>("kʼatun", "kʼatun, 20 tun", exactly(20d), tun)
            .withQuantity(Quantity.TIME);

    /**
     * Modern scholars invented this name. The unit itself is ancient.
     */
    public static final DerivedUnit<SIDimension> baktun =
        new DerivedUnit<SIDimension>("bʼakʼtun", "bʼakʼtun, 20 kʼatun", exactly(20d), katun)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> tzolkin =
        new DerivedUnit<SIDimension>("tzolkʼin", "tzolkʼin, ritual calendar of 260 days", exactly(260d), Maya.kin)
            .withQuantity(Quantity.TIME);

    public static final DerivedUnit<SIDimension> haab =
        new DerivedUnit<SIDimension>("haabʼ", "haabʼ, year of 365 days", exactly(365d), Maya.kin)
            .withQuantity(Quantity.TIME);

    private static final Map<String, Units> ALIASES = Map.ofEntries(
        Map.entry("kiin", Maya.kin),
        Map.entry("xoot", xoot),
        Map.entry("katun", katun),
        Map.entry("baktun", baktun),
        Map.entry("tzolkin", tzolkin),
        Map.entry("haab", haab)
    );

    /**
     * The quantities are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(xoot, kab, Maya.zapal))
        .preferOneOf(Quantity.DISTANCE, List.of(xoot, kab, Maya.zapal))
        .preferOneOf(Quantity.TIME, List.of(Maya.kin, winal, tun, katun, baktun))
        .build();
}

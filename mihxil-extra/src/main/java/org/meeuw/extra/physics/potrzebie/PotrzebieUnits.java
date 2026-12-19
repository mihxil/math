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
package org.meeuw.extra.physics.potrzebie;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

/**
 * The Potrzebie System of Weights and Measures, which Donald Knuth made up when he was 19, and which was published in issue 33 of MAD
 * Magazine (June 1957). It is based on the thickness of issue 26, and on a pie of halavah. There are prefixes for a million
 * (<em>furshlugginer</em>) and a millionth (<em>farshimmelt</em>).
 * <p>
 * The definitions are from a transcription of the published table, of which we checked that the values in it agree with each other. Where
 * they don't, that is stated at the unit.
 * <p>
 * <strong>Our own choices and deductions</strong>, and not from a source, are:
 * <ul>
 *     <li>The size of a degree Smurdley, see {@link Potrzebie#S}.</li>
 *     <li>To use SI for the remaining dimensions, and to show values in the unit that fits.</li>
 *     <li>To use large vreebles for the energy of food.</li>
 *     <li>To leave out the units for counting (48 things are 1 MAD), angles and radioactivity, and the calendar.</li>
 * </ul>
 * Some symbols normally mean something else (like {@code cl} and {@code mi}). To parse those as units of this system, it must be the
 * {@link UnitsConfiguration#getPreferredSystem() preferred one}. The complete names can always be parsed.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Potrzebie">Wikipedia: Potrzebie</a>
 * @see <a href="https://groups.google.com/g/rec.humor/c/Emh_2wOsDtA">rec.humor: transcription of the table</a>
 * @since 1.1
 */
public final class PotrzebieUnits implements SystemOfMeasurements<SIDimension> {

    public static final PotrzebieUnits INSTANCE = new PotrzebieUnits();

    /** As published. According to the definition (1 ngogn with a specific gravity of 3.1416) it would be 36.42547 g. */
    private static final double BLINTZ_IN_GRAMS = 36.42538631;

    private static final double KELVIN_PER_SMURDLEY = 3;

    private static final Description DESCRIPTION = Description.of(
        "The Potrzebie System of Weights and Measures, a joke by the young Donald Knuth in MAD Magazine (1957). The potrzebie is the thickness of issue 26, and the blintz is a mass of halavah.",
        new Link("Wikipedia: Potrzebie", "https://en.wikipedia.org/wiki/Potrzebie"),
        new Link("rec.humor: transcription of the table", "https://groups.google.com/g/rec.humor/c/Emh_2wOsDtA")
    );

    private PotrzebieUnits() {
    }

    @Override
    public String getName() {
        return "Potrzebie";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    /**
     * The complete names.
     */
    @Override
    public Map<String, Units> getAliases() {
        return Map.ofEntries(
            Map.entry("potrzebie", Potrzebie.p),
            Map.entry("kilopotrzebie", Kp),
            Map.entry("ngogn", n),
            Map.entry("blintz", Potrzebie.b),
            Map.entry("kiloblintz", Kb),
            Map.entry("wolverton", wl),
            Map.entry("kovac", Potrzebie.kv),
            Map.entry("martin", mn),
            Map.entry("wood", wd),
            Map.entry("clarke", cl),
            Map.entry("mingo", mi),
            Map.entry("cowznofski", cow),
            Map.entry("blintzal", bal),
            Map.entry("hah", hh),
            Map.entry("whatmeworry", WMW),
            Map.entry("kilowhatmeworry", KWMW),
            Map.entry("aeolipower", AP),
            Map.entry("vreeble", v),
            Map.entry("smurdley", Potrzebie.S)
        );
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
            case L -> Potrzebie.p;
            case M -> Potrzebie.b;
            case T -> Potrzebie.kv;
            case I -> SIUnit.A;
            case Θ -> Potrzebie.S;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Potrzebie> getBaseUnits() {
        return Arrays.asList(Potrzebie.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum Potrzebie implements BaseUnit<SIDimension> {
        /**
         * The thickness of MAD 26. This is the value that Knuth intended, in MAD itself a digit was dropped
         * (<a href="https://en.wikipedia.org/wiki/Potrzebie">Wikipedia</a>).
         */
        p(SIDimension.L, "p", "potrzebie", exactly(2.2633484517438173216473e-3)),
        /** The mass of a {@link PotrzebieUnits#n ngogn} of halavah, about 36.4 g. */
        b(SIDimension.M, "b", "blintz", exactly(BLINTZ_IN_GRAMS / 1000)),
        /** 1/100 000 day. The same as the decimal second of the French Revolution. */
        kv(SIDimension.T, "kv", "kovac", exactly(0.864)),
        /**
         * The degree Smurdley. The table only says that 100 °S is the optimum temperature for eating halavah, 27 °C. <strong>We deduced</strong>
         * that a degree is 3 K and that the scale starts at absolute zero: that agrees with it (27 °C is about 300 K), and gives
         * exactly the 34.330 calories that the table states for a {@link PotrzebieUnits#v vreeble}.
         */
        S(SIDimension.Θ, "°S", "degree Smurdley", exactly(KELVIN_PER_SMURDLEY));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return PotrzebieUnits.INSTANCE;
        }

        @Override
        public String toString() {
            return symbol;
        }
    }

    /** About 2.3 nm. */
    public static final Unit<SIDimension> fp = Potrzebie.p.withPrefix(PotrzebiePrefix.farshimmelt).withQuantity(Quantity.LENGTH, Quantity.DISTANCE);

    /** About 2.3 μm. */
    public static final Unit<SIDimension> mp = Potrzebie.p.withPrefix(SI.DecimalPrefix.m).withQuantity(Quantity.LENGTH, Quantity.DISTANCE);

    /** About 2.26 m. */
    public static final Unit<SIDimension> Kp = Potrzebie.p.withPrefix(PotrzebiePrefix.kilo).withQuantity(Quantity.LENGTH, Quantity.DISTANCE);

    /** About 2.26 km. */
    public static final Unit<SIDimension> Fp = Potrzebie.p.withPrefix(PotrzebiePrefix.furshlugginer).withQuantity(Quantity.LENGTH, Quantity.DISTANCE);

    /** A cubic dekapotrzebie, about 11.6 cm³. */
    public static final DerivedUnit<SIDimension> n =
        new DerivedUnit<SIDimension>("n", "ngogn", exactly(1000d), Potrzebie.p.pow(3))
            .withQuantity(Quantity.VOLUME);

    /** About 0.01 mm³. */
    public static final Unit<SIDimension> fn = n.withPrefix(PotrzebiePrefix.farshimmelt).withQuantity(Quantity.VOLUME);

    /** About 11.6 litres. */
    public static final Unit<SIDimension> Kn = n.withPrefix(PotrzebiePrefix.kilo).withQuantity(Quantity.VOLUME);

    /** About 11.6 m³. */
    public static final Unit<SIDimension> Fn = n.withPrefix(PotrzebiePrefix.furshlugginer).withQuantity(Quantity.VOLUME);

    /** About 36 μg. */
    public static final Unit<SIDimension> fb = Potrzebie.b.withPrefix(PotrzebiePrefix.farshimmelt).withQuantity(Quantity.MASS);

    /** About 36 mg. */
    public static final Unit<SIDimension> mb = Potrzebie.b.withPrefix(SI.DecimalPrefix.m).withQuantity(Quantity.MASS);

    /** About 36 kg. */
    public static final Unit<SIDimension> Kb = Potrzebie.b.withPrefix(PotrzebiePrefix.kilo).withQuantity(Quantity.MASS);

    /** About 36 metric tons. */
    public static final Unit<SIDimension> Fb = Potrzebie.b.withPrefix(PotrzebiePrefix.furshlugginer).withQuantity(Quantity.MASS);

    /** 1/1000 kovac, so 10⁻⁸ clarke. The copies of the table say .00001 clarke, which contradicts that, and must be a misprint. */
    public static final DerivedUnit<SIDimension> wl =
        new DerivedUnit<SIDimension>("wl", "wolverton", exactly(0.001), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** 86.4 seconds. In the table, this is the symbol of the millingogn too, which therefore is not available here. */
    public static final DerivedUnit<SIDimension> mn =
        new DerivedUnit<SIDimension>("mn", "martin", exactly(100d), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** 144 minutes. */
    public static final DerivedUnit<SIDimension> wd =
        new DerivedUnit<SIDimension>("wd", "wood", exactly(10_000d), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** An average rotation of the earth, with which a day is meant. */
    public static final DerivedUnit<SIDimension> cl =
        new DerivedUnit<SIDimension>("cl", "clarke", exactly(100_000d), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** 10 clarkes, the month of this system. */
    public static final DerivedUnit<SIDimension> mi =
        new DerivedUnit<SIDimension>("mi", "mingo", exactly(1_000_000d), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** 100 clarkes, the year of this system. */
    public static final DerivedUnit<SIDimension> cow =
        new DerivedUnit<SIDimension>("cow", "cowznofski", exactly(10_000_000d), Potrzebie.kv)
            .withQuantity(Quantity.TIME);

    /** The force that gives a blintz a speed of 1 potrzebie per kovac in 1 kovac. The symbol in the table is <em>b-al</em>, but a unit with a hyphen cannot be parsed. */
    public static final DerivedUnit<SIDimension> bal =
        new DerivedUnit<SIDimension>("bal", "blintzal", exactly(1d), Potrzebie.b.times(Potrzebie.p).times(Potrzebie.kv.pow(-2)))
            .withQuantity(Quantity.FORCE);

    /** About 110 N. */
    public static final Unit<SIDimension> Fbal = bal.withPrefix(PotrzebiePrefix.furshlugginer).withQuantity(Quantity.FORCE);

    /** About 0.25 μJ. The symbol in the table is <em>h</em>, but that would be confused with the hour. */
    public static final DerivedUnit<SIDimension> h =
        new DerivedUnit<SIDimension>("hoo", "blintzal-potrzebie", exactly(1d), bal.times(Potrzebie.p))
            .withQuantity(Quantity.ENERGY);

    /** 1 000 000 hoo, about 0.25 J. */
    public static final DerivedUnit<SIDimension> hh =
        new DerivedUnit<SIDimension>("hh", "hah", exactly(1_000_000d), h)
            .withQuantity(Quantity.ENERGY);

    /** A hah per kovac, about 0.29 W. The table also states that 1 watt is 3.499651 whatmeworries, but it follows from the definitions that it is 3.4565, which also agrees with what it says about the horsepower. */
    public static final DerivedUnit<SIDimension> WMW =
        new DerivedUnit<SIDimension>("WMW", "whatmeworry", exactly(1d), hh.times(Potrzebie.kv.pow(-1)))
            .withQuantity(Quantity.POWER);

    /** About 289 W. */
    public static final Unit<SIDimension> KWMW = WMW.withPrefix(PotrzebiePrefix.kilo).withQuantity(Quantity.POWER);

    /** 100 kilowhatmeworries, about 38.8 horsepower. The symbol in the table is <em>A.P</em>. */
    public static final DerivedUnit<SIDimension> AP =
        new DerivedUnit<SIDimension>("AP", "aeolipower", exactly(100_000d), WMW)
            .withQuantity(Quantity.POWER);

    /**
     * The heat needed to warm a blintz of halavah, with a specific heat of 0.31416 cal/(g·K), by 1 {@link Potrzebie#S °S}. That is about
     * 34.33 calories, or 575 {@link #hh hahs}.
     */
    public static final DerivedUnit<SIDimension> v =
        new DerivedUnit<SIDimension>("v", "vreeble", exactly(0.31416 * BLINTZ_IN_GRAMS * KELVIN_PER_SMURDLEY), SI.cal)
            .withQuantity(Quantity.ENERGY);

    /** 1000 vreebles, like the large calorie. About 34 kcal. The symbol in the table is <em>V</em>, but that would be confused with the volt. */
    public static final DerivedUnit<SIDimension> V =
        new DerivedUnit<SIDimension>("Vreeble", "large vreeble", exactly(1000d), v)
            .withQuantity(Quantity.ENERGY);

    /**
     * Values are shown in the unit that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(fp, mp, Potrzebie.p, Kp, Fp))
        .preferOneOf(Quantity.DISTANCE, List.of(fp, mp, Potrzebie.p, Kp, Fp))
        .preferOneOf(Quantity.VOLUME, List.of(fn, n, Kn, Fn))
        .preferOneOf(Quantity.MASS, List.of(fb, mb, Potrzebie.b, Kb, Fb))
        .preferOneOf(Quantity.TIME, List.of(wl, Potrzebie.kv, mn, wd, cl, mi, cow))
        .preferOneOf(Quantity.FORCE, List.of(bal, Fbal))
        .preferOneOf(Quantity.ENERGY, List.of(h, hh))
        .preferOneOf(Quantity.ENERGY, List.of(v, V), UnitContext.NUTRITION)
        .preferOneOf(Quantity.POWER, List.of(WMW, KWMW, AP))
        .build();
}

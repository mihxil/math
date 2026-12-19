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
package org.meeuw.extra.physics.fff;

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
 * The furlong–firkin–fortnight system, a joke which is used as an example in discussions about systems of units. With degrees
 * Fahrenheit for the temperature, it is sometimes called the 'FFFF' system.
 * <p>
 * The {@link #microfortnight}, a bit more than a second, really was used in the VMS operating system.
 * <p>
 * <strong>Our own choices</strong>, and not from a source, are to use SI for the remaining dimensions, and to show times in the
 * prefixed fortnight that fits.
 *
 * @see <a href="https://en.wikipedia.org/wiki/FFF_system">Wikipedia: FFF system</a>
 * @see <a href="http://catb.org/jargon/html/M/microfortnight.html">The Jargon File: microfortnight</a>
 * @since 1.1
 */
public final class FFFUnits implements SystemOfMeasurements<SIDimension> {

    public static final FFFUnits INSTANCE = new FFFUnits();

    private static final Description DESCRIPTION = Description.of(
        "The furlong–firkin–fortnight system, a joke. The firkin is the mass of a small cask of water, and the temperature is in degrees Fahrenheit.",
        new Link("Wikipedia: FFF system", "https://en.wikipedia.org/wiki/FFF_system"),
        new Link("The Jargon File: microfortnight", "http://catb.org/jargon/html/M/microfortnight.html")
    );

    private FFFUnits() {
    }

    @Override
    public String getName() {
        return "FFF";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(DESCRIPTION);
    }

    /**
     * The complete names, and the micro sign (in stead of the Greek letter).
     */
    @Override
    public Map<String, Units> getAliases() {
        return Map.of(
            "furlong", FFF.fur,
            "firkin", FFF.fir,
            "fortnight", FFF.ftn,
            "millifortnight", millifortnight,
            "microfortnight", microfortnight,
            "µftn", microfortnight,
            "nanofortnight", nanofortnight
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
            case L -> FFF.fur;
            case M -> FFF.fir;
            case T -> FFF.ftn;
            case I -> SIUnit.A;
            case Θ -> SI.degF;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<FFF> getBaseUnits() {
        return Arrays.asList(FFF.values());
    }

    /**
     * @since 1.1
     */
    @RequiredArgsConstructor
    @Getter
    public enum FFF implements BaseUnit<SIDimension> {
        /** 220 yards. */
        fur(SIDimension.L, "fur", "furlong", exactly(201.168)),
        /** The mass of a firkin (9 imperial gallons) of water, which is 90 pounds. */
        fir(SIDimension.M, "fir", "firkin", exactly(40.8233133)),
        /** 14 days. */
        ftn(SIDimension.T, "ftn", "fortnight", exactly(14 * 24 * 60 * 60));

        private final SIDimension dimension;

        private final String symbol;

        private final String description;

        private final RealNumber SIFactor;

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return FFFUnits.INSTANCE;
        }
    }

    /** About 20 minutes. */
    public static final Unit<SIDimension> millifortnight = FFF.ftn.withPrefix(SI.DecimalPrefix.m).withQuantity(Quantity.TIME);

    /** 1.2096 seconds. */
    public static final Unit<SIDimension> microfortnight = FFF.ftn.withPrefix(SI.DecimalPrefix.μ).withQuantity(Quantity.TIME);

    /** About 1.2 milliseconds. */
    public static final Unit<SIDimension> nanofortnight = FFF.ftn.withPrefix(SI.DecimalPrefix.n).withQuantity(Quantity.TIME);

    /**
     * Times are shown with a prefix that fits.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.TIME, List.of(nanofortnight, microfortnight, millifortnight, FFF.ftn))
        .build();
}

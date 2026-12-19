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
package org.meeuw.extra.physics.dutchmetric;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.Link;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.*;
import org.meeuw.physics.si.*;

/**
 * The 'Dutch metric system' (<em>Nederlands metriek stelsel</em>), in use in the Netherlands from 1816 until 1869. It is the
 * metric system, but with the names of the old units: the <em>el</em> is a metre, the <em>pond</em> a kilogram, the <em>kop</em> a litre, etc.
 * <p>
 * The el and the pond are the base units for length and mass. The other dimensions are SI.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Dutch_units_of_measurement#Dutch_metric_system">Dutch units of measurement</a>
 * @since 1.0
 */
public class DutchMetricUnits implements SystemOfMeasurements<SIDimension> {

    public static final DutchMetricUnits INSTANCE = new DutchMetricUnits();

    private static final Description DESCRIPTION = Description.of(
        "The metric system with the old names, used in the Netherlands from 1816 to 1869: the el is a metre, the pond a kilogram.",
        new Link("Dutch units of measurement", "https://en.wikipedia.org/wiki/Dutch_units_of_measurement#Dutch_metric_system")
    );

    private DutchMetricUnits() {
    }

    @Override
    public String getName() {
        return "Dutch metric 1816";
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
            case L -> Dutch.el;
            case M -> Dutch.pond;
            case T -> SIUnit.s;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            case J -> SIUnit.cd;
        };
    }

    @Override
    public List<Dutch> getBaseUnits() {
        return Arrays.asList(Dutch.values());
    }

    public enum Dutch implements BaseUnit<SIDimension> {
        el(SIDimension.L, "el", "ell, a metre", exactly(1)),
        pond(SIDimension.M, "pond", "pound, a kilogram", exactly(1));

        Dutch(SIDimension dimension, String symbol, String description, RealNumber siFactor) {
            this.dimension = dimension;
            this.symbol = symbol;
            this.description = description;
            this.SIFactor = siFactor;
        }

        @Getter
        private final SIDimension dimension;

        @Getter
        private final String symbol;

        @Getter
        private final String description;

        @Getter
        private final RealNumber SIFactor;

        @Override
        public Units reciprocal() {
            return DerivedUnit.<SIDimension>builder()
                .name("/" + this)
                .exponents(getDimensions().reciprocal().getExponents())
                .siFactor(SIFactor.reciprocal())
                .build();
        }

        @Override
        public Units times(Units multiplier) {
            return DerivedUnit.<SIDimension>builder()
                .name(this + multiplier.toString())
                .exponents(getDimensions().times(multiplier.getPhysicalDimensions()).getExponents())
                .siFactor(SIFactor.times(multiplier.getSIFactor()))
                .build();
        }

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return DutchMetricUnits.INSTANCE;
        }
    }

    public static final DerivedUnit<SIDimension> mijl =
        new DerivedUnit<SIDimension>("mijl", "mile, a kilometre", exactly(1000d), Dutch.el)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> roede =
        new DerivedUnit<SIDimension>("roede", "rod, ten metres", exactly(10d), Dutch.el)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> palm =
        new DerivedUnit<SIDimension>("palm", "hand, a decimetre", exactly(0.1), Dutch.el)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> duim =
        new DerivedUnit<SIDimension>("duim", "inch, a centimetre", exactly(0.01), Dutch.el)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> streep =
        new DerivedUnit<SIDimension>("streep", "line, a millimetre", exactly(0.001), Dutch.el)
            .withQuantity(Quantity.LENGTH);

    public static final DerivedUnit<SIDimension> ons =
        new DerivedUnit<SIDimension>("ons", "ounce, 100 grams", exactly(0.1), Dutch.pond)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> lood =
        new DerivedUnit<SIDimension>("lood", "lead, 10 grams", exactly(0.01), Dutch.pond)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> wigtje =
        new DerivedUnit<SIDimension>("wigtje", "small weight, a gram", exactly(0.001), Dutch.pond)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> korrel =
        new DerivedUnit<SIDimension>("korrel", "grain, 0.1 gram", exactly(0.0001), Dutch.pond)
            .withQuantity(Quantity.MASS);

    public static final DerivedUnit<SIDimension> wisse =
        new DerivedUnit<SIDimension>("wisse", "a cubic metre (also called teerling el)", exactly(1000d), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> mud =
        new DerivedUnit<SIDimension>("mud", "bushel, 100 litres", exactly(100d), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> kop =
        new DerivedUnit<SIDimension>("kop", "cup, a litre", exactly(1d), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> maatje =
        new DerivedUnit<SIDimension>("maatje", "small measure, 100 millilitres", exactly(0.1), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> vingerhoed =
        new DerivedUnit<SIDimension>("vingerhoed", "thimble, 10 millilitres", exactly(0.01), SI.litre)
            .withQuantity(Quantity.VOLUME);

    public static final DerivedUnit<SIDimension> bunder =
        new DerivedUnit<SIDimension>("bunder", "a hectare", exactly(10_000d), SIUnit.m.pow(2))
            .withQuantity(Quantity.AREA);

    /** The 'vierkante roede' (square rod), an are. */
    public static final DerivedUnit<SIDimension> vroede =
        new DerivedUnit<SIDimension>("vroede", "square rod, an are", exactly(100d), SIUnit.m.pow(2))
            .withQuantity(Quantity.AREA);

    /**
     * Lengths are shown as strepen, duimen, palmen, ellen, roeden or mijlen, whichever fits. Masses as korrel, wigtje, lood, ons or pond, and
     * volumes as vingerhoed, maatje, kop, mud or wisse.
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .preferOneOf(Quantity.LENGTH, List.of(streep, duim, palm, Dutch.el, roede, mijl))
        .preferOneOf(Quantity.DISTANCE, List.of(streep, duim, palm, Dutch.el, roede, mijl))
        .preferOneOf(Quantity.MASS, List.of(korrel, wigtje, lood, ons, Dutch.pond))
        .preferOneOf(Quantity.VOLUME, List.of(vingerhoed, maatje, kop, mud, wisse))
        .preferOneOf(Quantity.AREA, List.of(vroede, bunder))
        .build();
}

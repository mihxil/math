/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.physics.cgs;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import org.meeuw.physics.*;
import static org.meeuw.physics.cgs.CGS.CGSUnit.*;
import static org.meeuw.physics.si.SIUnit.s;
import static org.meeuw.physics.Quantity.*;
import static org.meeuw.physics.UnitExponent.of;

import org.meeuw.physics.si.SIDimension;
import org.meeuw.physics.si.SIUnit;

/**
 * @author Michiel Meeuwissen
 * @since 0.6
 */
public class CGS implements SystemOfMeasurements<SIDimension> {

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    public static final CGS INSTANCE = new CGS();

    @Override
    public String getName() {
        return "CGS";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of("The centimeter-gram-second system, the metric system before SI. Mechanics only differs from SI by scale."));
    }

    @Override
    @NonNull
    public Unit<SIDimension> forDimension(SIDimension dimension) {
        return switch (dimension) {
            case L -> cm;
            case M -> g;
            case T -> SIUnit.s;
            case I -> SIUnit.A;
            case Θ -> SIUnit.K;
            case N -> SIUnit.mol;
            default -> {
                assert dimension == SIDimension.J;
                yield SIUnit.cd;
            }
        };
    }

    @Override
    public List<BaseUnit<SIDimension>> getBaseUnits() {
        return Arrays.asList(cm, g, SIUnit.s);
    }

    /**
     * Not an enum: equality is value based (like all other {@link Units}), so e.g. {@link CGSUnit#g} equals {@link org.meeuw.physics.si.SI#g}.
     */
    public static final class CGSUnit implements BaseUnit<SIDimension> {
        public static final CGSUnit cm = new CGSUnit("cm", "centimeter", SIDimension.L, exactly(0.01));
        public static final CGSUnit g = new CGSUnit("g", "gram", SIDimension.M, exactly(0.001));

        private final String name;

        @Getter
        private final String descriptionText;

        @Getter
        private final SIDimension dimension;

        @Getter
        private final RealNumber SIFactor;

        private CGSUnit(String name, String description, SIDimension dimension, RealNumber siFactor) {
            this.name = name;
            this.descriptionText = description;
            this.dimension = dimension;
            SIFactor = siFactor;
        }

        public String name() {
            return name;
        }

        @Override
        public String getSymbol() {
            return name;
        }

        @Override
        public SystemOfMeasurements<SIDimension> getSystem() {
            return CGS.INSTANCE;
        }

        @Override
        public boolean equals(Object o) {
            return Units.equals(this, o);
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final Units cmPerS = cm.per(s);

    // acceleration
    public static final DerivedUnit<SIDimension> Gal =
        new DerivedUnit<SIDimension>("Gal", "gal", of(cm, 1), of(s, -2))
            .withQuantity(ACCELERATION);

    // force
    public static final DerivedUnit<SIDimension> dyne =  new DerivedUnit<SIDimension>("dyn", "dyne", of(g, 1), of(cm, 1), of(s, -2))
        .withQuantity(FORCE);

    // energy
    public static final DerivedUnit<SIDimension> erg =  new DerivedUnit<SIDimension>("erg", "erg", of(g, 1), of(cm, 2), of(s, -2))
        .withQuantity(ENERGY);

}

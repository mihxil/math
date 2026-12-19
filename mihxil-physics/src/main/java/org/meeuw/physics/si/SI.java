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
package org.meeuw.physics.si;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.text.TextUtils;
import org.meeuw.physics.*;

import static org.meeuw.math.BigDecimalUtils.pow10;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.Quantity.*;
import static org.meeuw.physics.UnitExponent.of;
import static org.meeuw.physics.si.SIUnit.*;

/**
 * The International System of Units
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class SI implements SystemOfMeasurements<SIDimension> {

    @Override
    public Class<SIDimension> getDimensionType() {
        return SIDimension.class;
    }

    public static final SI INSTANCE = new SI();

    @Override
    public String getName() {
        return "SI";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of("The International System of Units, based on the meter, kilogram, second, ampere, kelvin, mole and candela."));
    }

    private SI() {

    }

    @Override
    @NonNull
    public SIUnit forDimension(SIDimension dimension) {
        return SIUnit.valueOf(dimension);
    }

    @Override
    public Optional<UnitPreferences> getPreferences() {
        return Optional.of(PREFERENCES);
    }

    @Override
    public  List<SIUnit> getBaseUnits() {
        return Arrays.asList(SIUnit.values());
    }

    public enum BinaryPrefix implements Prefix {

        none(BigInteger.ONE, "", "none"),
        Ki(BigInteger.valueOf(1024), "kibi"),
        Mi(Ki.factor.multiply(Ki.factor), "mebi"),
        Gi(Ki.factor.multiply(Mi.factor), "gibi"),
        Ti(Ki.factor.multiply(Gi.factor), "tebi"),
        Pi(Ki.factor.multiply(Ti.factor), "pebi"),
        Ei(Ki.factor.multiply(Pi.factor), "exbi"),
        Zi(Ki.factor.multiply(Ei.factor), "zebi"),
        Yi(Ki.factor.multiply(Zi.factor), "yobi")
        ;

        private final BigInteger factor;
        private final String string;

        @Getter
        private final String prefixName;

        BinaryPrefix(BigInteger factor, String prefixName) {
            this.factor = factor;
            this.string = name();
            this.prefixName = prefixName;
        }
        BinaryPrefix(BigInteger factor, String string, String prefixName) {
            this.factor = factor;
            this.string = string;
            this.prefixName = prefixName;
        }

        @Override
        public BigDecimal get() {
            return new BigDecimal(factor);
        }

        @Override
        public Optional<BinaryPrefix> times(Prefix prefix) {
            if (prefix instanceof BinaryPrefix) {
                return forFactor(factor.multiply(((BinaryPrefix) prefix).factor));
            }
            return Optional.empty();
        }

        @Override
        public Optional<BinaryPrefix> dividedBy(Prefix prefix) {
            if (prefix instanceof BinaryPrefix) {
                return forFactor(factor.divide(((BinaryPrefix) prefix).factor));
            }
            return Optional.empty();
        }

        @Override
        public Optional<BinaryPrefix> reciprocal() {
            return Optional.empty();
        }

        @Override
        public Optional<? extends Prefix> inc() {
            return forFactor(factor.multiply(Ki.factor));
        }

        @Override
        public Optional<? extends Prefix> dec() {
            return forFactor(factor.multiply(Ki.factor));
        }

        @Override
        public String toString() {
            return string;
        }
        public static Optional<BinaryPrefix> forFactor(BigInteger factor) {
              for (BinaryPrefix p : BinaryPrefix.values()) {
                  if (p.factor.equals(factor)) {
                      return Optional.of(p);
                  }
              }
              return Optional.empty();
        }
    }

    public enum DecimalPrefix implements Prefix {
        q(-30, "quecto"),
        r(-27, "ronto"),
        y(-24, "yocto"),
        z(-21, "zepto"),
        a(-18, "atto"),
        f(-15, "femto"),
        p(-12, "pico"),
        n(-9, "nano"),
        μ(-6, "micro"),
        m(-3, "milli"),
        c(-2, "centi"),
        d(-1, "deci"),
        none(0, "", "none"),
        da(1, "deca"),
        h(2, "hecto"),
        k(3, "kilo"),
        M(6, "mega"),
        G(9, "giga"),
        T(12, "tera"),
        P(15, "peta"),
        E(18, "exa"),
        Z(21, "zetta"),
        Y(24, "yotta"),
        R(27, "ronna"),
        Q(30, "quetta")
        ;
        //        public static final BigInteger Z = BigInteger.valueOf(E).multiply(BigInteger.valueOf(1000));
        //public static final BigInteger Y = Z.multiply(BigInteger.valueOf(1000));

        final BigDecimal decimalValue;

        @Getter
        final int pow;

        final String string;

        @Getter
        final String prefixName;

        DecimalPrefix(int pow, String string, String prefixName) {
            this.pow = pow;
            this.decimalValue = pow10(pow);
            this.string = string;
            this.prefixName = prefixName;
        }

        DecimalPrefix(int pow, String prefixName) {
            this.pow = pow;
            this.decimalValue = pow10(pow);
            this.string = name();
            this.prefixName = prefixName;
        }

        @Override
        public BigDecimal get() {
            return decimalValue;
        }

        @Override
        public Optional<DecimalPrefix> times(Prefix prefix) {
            if (prefix instanceof DecimalPrefix) {
                return forPow(pow + ((DecimalPrefix) prefix).pow);
            }
            return Optional.empty();
        }

        @Override
        public Optional<DecimalPrefix> dividedBy(Prefix prefix) {
            if (prefix instanceof DecimalPrefix) {
                return forPow(pow - ((DecimalPrefix) prefix).pow);
            }
            return Optional.empty();
        }

        @Override
        public Optional<DecimalPrefix> reciprocal() {
            return forPow(-1 * pow);
        }

        @Override
        public Optional<? extends Prefix> inc() {
            return forPow(pow + 3);
        }

        @Override
        public Optional<? extends Prefix> dec() {
            return forPow(pow - 3);
        }

        @Override
        public String toString() {
            return string;
        }

        public static Optional<DecimalPrefix> forPow(int pow) {
              for (DecimalPrefix p : values()) {
                  if (p.pow == pow) {
                      return Optional.of(p);
                  }
              }
              return Optional.empty();
        }
    }

    public static final Units mPerS = m.per(s).withQuantity(VELOCITY, SPEED);

    public static final Units km = m.withPrefix(DecimalPrefix.k).withQuantity(DISTANCE);


    /**
     * A cubic decimetre. Defined as 0.001 m³, because (0.1 m)³ isn't exactly that in floating point arithmetic.
     */
    public static final DerivedUnit<SIDimension> litre = new DerivedUnit<SIDimension>(
        "l", "litre", exactly(0.001), m.pow(3)).withQuantity(VOLUME);

    public static final DerivedUnit<SIDimension> N =
        new DerivedUnit<SIDimension>("N", "Newton", of(kg, 1), of(m, 1), of(s, -2))
            .withQuantity(FORCE);

    public static final DerivedUnit<SIDimension> Hz =
        new DerivedUnit<SIDimension>("Hz", "Hertz", of(s, -1)).withQuantity(Quantity.FREQUENCY);
    public static final DerivedUnit<SIDimension> Pa =
        new DerivedUnit<SIDimension>("Pa", "Pascal", of(kg, 1), of(m, -1), of(s, -2))
            .withQuantity(PRESSURE);

    /**
     * The SI unit of energy 'Joule'
     */
    public static final DerivedUnit<SIDimension> J =
        new DerivedUnit<SIDimension>("J", "joule", of(kg, 1), of(m, 2), of(s, -2))
            .withQuantity(ENERGY);

    /**
     * The SI unit of electric charge 'Coulomb'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> C =
        new DerivedUnit<SIDimension>("C", "coulomb", of(A, 1), of(s, 1));

    /**
     * The SI unit of power 'Watt'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> W =
        new DerivedUnit<SIDimension>("W", "watt", of(kg, 1), of(m, 2), of(s, -3))
            .withQuantity(POWER);

    /**
     * The SI unit of electric potential 'Volt'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> V =
        new DerivedUnit<SIDimension>("V", "volt", of(kg, 1), of(m, 2), of(s, -3), of(A, -1));

    /**
     * The SI unit of electrical resistance 'Ohm'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> Ω =
        new DerivedUnit<SIDimension>("Ω", "ohm", of(kg, 1), of(m, 2), of(s, -3), of(A, -2));

    /**
     * The SI unit of electrical conductance 'Siemens'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> S =
        new DerivedUnit<SIDimension>("S", "siemens", of(kg, -1), of(m, -2), of(s, 3), of(A, 2));

    /**
     * The SI unit of electrical capacitance 'Farad'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> F =
        new DerivedUnit<SIDimension>("F", "farad", of(kg, -1), of(m, -2), of(s, 4), of(A, 2));

    /**
     * The SI unit of magnetic flux 'Weber'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> Wb =
        new DerivedUnit<SIDimension>("Wb", "weber", of(kg, 1), of(m, 2), of(s, -2), of(A, -1));

    /**
     * The SI unit of magnetic flux density 'Tesla'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> T =
        new DerivedUnit<SIDimension>("T", "tesla", of(kg, 1), of(s, -2), of(A, -1));

    /**
     * The SI unit of electrical inductance 'Henry'
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> H =
        new DerivedUnit<SIDimension>("H", "henry", of(kg, 1), of(m, 2), of(s, -2), of(A, -2));

    public static final DerivedUnit<SIDimension> eV =
        new DerivedUnit<SIDimension>("eV", "electron-volt", exactly(1.602176634E-19), J)
            .withQuantity(ENERGY);

    /**
     * The (thermochemical) calorie, as used for the energy content of food (usually as kilocalories, {@code cal.withPrefix(k)}).
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> cal =
        new DerivedUnit<SIDimension>("cal", "calorie", exactly(4.184), J)
            .withQuantity(ENERGY);

    /**
     * Common for atmospheric pressure and tires.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> bar =
        new DerivedUnit<SIDimension>("bar", "bar", exactly(1e5), Pa)
            .withQuantity(PRESSURE);

    /**
     * Hectare, 10 000 m². Not a hecto-year.
     *
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> ha =
        new DerivedUnit<SIDimension>("ha", "hectare", exactly(10_000d), m.pow(2))
            .withQuantity(AREA);

    /**
     * Used in sea and air navigation.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> nmi =
        new DerivedUnit<SIDimension>("nmi", "nautical mile", exactly(1852d), m)
            .withQuantity(DISTANCE);



    /**
     * Degree Celsius. An affine unit: {@code 0 °C} is {@code 273.15 K}.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> degC =
        new DerivedUnit<SIDimension>("°C", "degree Celsius", exactly(1d), exactly(273.15), K)
            .withQuantity(Quantity.TEMPERATURE);

    /**
     * Degree Fahrenheit. An affine unit: {@code 0 °F} is {@code 255.372… K}.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> degF =
        new DerivedUnit<SIDimension>("°F", "degree Fahrenheit", exactly(5 / 9d), exactly(459.67 * 5 / 9), K)
            .withQuantity(TEMPERATURE);

    /**
     * Degree Rankine, the absolute temperature scale with Fahrenheit-sized degrees.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> degR =
        new DerivedUnit<SIDimension>("°R", "degree Rankine", exactly(5 / 9d), K)
            .withQuantity(TEMPERATURE);

    public static final DerivedUnit<SIDimension> min =
        new DerivedUnit<SIDimension>(exactly(60), "min", "minute", of(s, 1))
            .withQuantity(TIME);
    public static final DerivedUnit<SIDimension> hour =
        new DerivedUnit<SIDimension>(exactly(60 * 60), "h", "hour", of(s, 1))
            .withQuantity(TIME);
    /**
     * One nautical mile per hour.
     *
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> kn =
        new DerivedUnit<SIDimension>("kn", "knot", exactly(1), nmi.dividedBy(hour))
            .withQuantity(SPEED);

    /**
     * @since 1.0
     */
    public static final DerivedUnit<SIDimension> day =
        new DerivedUnit<SIDimension>("d", "day", exactly(24 * 60 * 60), s)
            .withQuantity(TIME);

    public static final DerivedUnit<SIDimension> a =
        new DerivedUnit<SIDimension>(exactly(31_557_600L), "a", "(julian) year",
            of(s, 1))
            .withQuantity(TIME);

    /**
     * The mean month, one twelfth of a {@link #a julian year}: 30.4375 days. Calendar months differ, so this is mainly useful for ages.
     *
     * @see <a href="https://ucum.org/ucum">UCUM: mean Julian month</a>
     * @since 1.1
     */
    public static final DerivedUnit<SIDimension> month =
        new DerivedUnit<SIDimension>("mo", "month (mean)", exactly(1 / 12d), a)
            .withQuantity(TIME);

    public static final DerivedUnit<SIDimension> AU = new DerivedUnit<SIDimension>("AU", "Astronomical Unit", exactly(149597870700d), m)
        .withQuantity(DISTANCE);
    public static final DerivedUnit<SIDimension> pc = new DerivedUnit<SIDimension>("pc", "parsec", exactly(648000 / Math.PI), AU)
        .withQuantity(DISTANCE);
    public static final DerivedUnit<SIDimension> ly = new DerivedUnit<SIDimension>("ly", "light-year", exactly(9460730472580800d), m)
        .withQuantity(DISTANCE);



    public static final DerivedUnit<SIDimension> g =
        new DerivedUnit<SIDimension>(exactly(0.001), "g", "gram", of(kg, 1))
            .withQuantity(MASS);
    /**
     * The dalton, according to the 2022 CODATA adjustment.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?u">NIST: atomic mass constant</a>
     */
    public static final DerivedUnit<SIDimension> Da = new DerivedUnit<SIDimension>("Da", "dalton",
        DoubleElement.of(
            1.66053906892e-27,
            0.00000000052e-27), kg)
        .withQuantity(MASS);
    public static final DerivedUnit<SIDimension> M0 = new DerivedUnit<SIDimension>("M" + TextUtils.subscript("☉"), "Solar mass",
        DoubleElement.of(
            1.98847e30,
            0.00007e30), kg)
        .withQuantity(MASS);


    public static final DerivedUnit<SIDimension> bit = new DerivedUnit<SIDimension>("bit", "binary digit").withQuantity(INFORMATION);

    /**
     * 8 bits. Often also simply called 'byte' (but that traditionally was architecture dependent).
     */
    public static final DerivedUnit<SIDimension> octet =
        bit.times(8)
            .withName("Byte")
            .withDescription("8 bit octet");

    /**
     * Units that are customary in some contexts where SI is used. Which ones these are is our own choice. Most are not SI units in the strict
     * sense, like kilometres per hour on the {@link UnitContext#ROAD}. Everything else is just converted to SI.
     *
     * @since 1.1
     */
    public static final UnitPreferences PREFERENCES = UnitPreferences.on(INSTANCE)
        .onlyRules()
        .prefer(SPEED, km.per(hour), UnitContext.ROAD)
        .prefer(DISTANCE, km, UnitContext.ROAD)
        .prefer(SPEED, kn, UnitContext.SEA, UnitContext.AIR)
        .prefer(DISTANCE, nmi, UnitContext.SEA, UnitContext.AIR)
        .prefer(ENERGY, J.withPrefix(DecimalPrefix.k), UnitContext.NUTRITION)
        .preferOneOf(VOLUME, List.of(litre.withPrefix(DecimalPrefix.m), litre), UnitContext.COOKING, UnitContext.PUB)
        .prefer(VOLUME, litre, UnitContext.FUEL)
        .prefer(TEMPERATURE, degC, UnitContext.COOKING, UnitContext.WEATHER, UnitContext.PERSON)
        .prefer(PRESSURE, bar, UnitContext.TIRES)
        .prefer(PRESSURE, Pa.withPrefix(DecimalPrefix.h), UnitContext.WEATHER)
        .prefer(LENGTH, m.withPrefix(DecimalPrefix.c), UnitContext.SHOES, UnitContext.PERSON)
        .preferOneOf(TIME, List.of(day, month, a), UnitContext.PERSON)
        .preferOneOf(AREA, List.of(m.pow(2), ha), UnitContext.FARMING)
        .preferOneOf(DISTANCE, List.of(km, AU, ly), UnitContext.ASTRONOMY)
        .preferOneOf(MASS, List.of(kg, M0), UnitContext.ASTRONOMY)
        .build();
}

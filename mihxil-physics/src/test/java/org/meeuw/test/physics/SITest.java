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
package org.meeuw.test.physics;

import lombok.extern.java.Log;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.jupiter.WithUncertaintyConfiguration;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.physics.*;
import org.meeuw.physics.planck.PlanckSystem;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SI.DecimalPrefix;
import org.meeuw.physics.uscustomary.UnitedStatesCustomaryUnits;

import static org.assertj.core.api.Assertions.assertThat;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.physics.Quantity.ENERGY;
import static org.meeuw.physics.Quantity.LUMINOUS_INTENSITY;
import static org.meeuw.physics.si.SI.BinaryPrefix.Ki;
import static org.meeuw.physics.si.SI.DecimalPrefix.*;
import static org.meeuw.physics.si.SI.INSTANCE;
import static org.meeuw.physics.si.SI.J;
import static org.meeuw.physics.si.SIDimension.L;
import static org.meeuw.physics.si.SIDimension.T;
import static org.meeuw.physics.si.SIUnit.*;
import static org.meeuw.physics.si.SIUnit.m;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Log
@WithUncertaintyConfiguration(notation = UncertaintyConfiguration.Notation.PLUS_MINUS, stripZeros = true)
class SITest implements SystemOfMeasurementsTheory {

    @Override
    public SystemOfMeasurements<?> system() {
        return INSTANCE;
    }

    @Test
    void ly() {
        assertThat(SI.ly.toString()).isEqualTo("ly");
        assertThat(SI.ly.asSIConstant().toString()).isEqualTo("9.4607304725808·10¹⁵ m");
        assertThat( SI.ly.asSIConstant().toUnits(UnitedStatesCustomaryUnits.mi).toString()).isEqualTo("5878625373183.6 mi");
        assertThat( SI.ly.asSIConstant().toUnits(PlanckSystem.INSTANCE).toString()).isEqualTo("5.8534886695583·10⁵⁰ c⁻³⁄₂·G¹⁄₂·ħ¹⁄₂");
    }

    @Test
    void litre() {
        assertThat(SI.litre.toString()).isEqualTo("l");
        assertThat(SI.litre.asSIConstant().toString()).isEqualTo("0.001 m³");

        Units dm3 = m.withPrefix(d).pow(3);
        Measurement alsoOneLitre = new Measurement(exactly(1), dm3);
        assertThat(alsoOneLitre.eq(SI.litre.asSIConstant())).isTrue();
        assertThat( SI.litre.asSIConstant().toUnits(PlanckSystem.INSTANCE).toString()).isEqualTo("2.36848335006864·10¹⁰¹ c⁻⁹⁄₂·G³⁄₂·ħ³⁄₂");
    }

    @Test
    void prefixes() {
        prefixes(DecimalPrefix.none);
    }

    @Test
    void binaryPrefixes() {
         prefixes(SI.BinaryPrefix.none);
    }

    void prefixes(Prefix startPoint) {
        Optional<? extends Prefix> prefix = startPoint.inc();
        while (prefix.isPresent()) {
            Prefix p = prefix.get();
            log.info("%s: %s (%s)".formatted(p, p.getAsDouble(), p.getPrefixName()));
            log.info("%s . %s = %s".formatted(p,k ,  p.times(k)));
            log.info("%s / %s = %s".formatted( p, k, p.dividedBy(k)));
            log.info(p + " " + TextUtils.superscript(-1) + " = " + p.reciprocal());
            prefix = prefix.get().inc();
        }
        prefix = startPoint.dec();
        while (prefix.isPresent()) {
            Prefix p = prefix.get();
            log.info("%s: %s (%s)".formatted(p, p.getAsDouble(), p.getPrefixName()));
            log.info("%s . %s = %s".formatted(p, k, p.times(k)));
            log.info("%s / %s = %s".formatted( p, k, p.dividedBy(k)));
            log.info(p + " " + TextUtils.superscript(-1) + " = " + p.reciprocal());
          prefix = prefix.get().dec();
        }
    }

    @Test
    void forDimension() {
        assertThat((Object) INSTANCE.forDimension(T)).isEqualTo(s);
    }

    @Test
    void forDimensions() {
        assertThat(INSTANCE.forDimensions(L, T.with(-1)).toString()).isEqualTo("m·s⁻¹");
        assertThat(INSTANCE.forQuantity(Quantity.FORCE).toString()).isEqualTo("N");
    }

    @SuppressWarnings("OptionalGetWithoutIsPresent")
    @Test
    void prefix() {
        Units kmPerS = m.withPrefix(k).per(s);
        assertThat(kmPerS.toString()).isEqualTo("km·s⁻¹");
        assertThat(kmPerS.getSIFactor().doubleValue()).isEqualTo(1000d);
        assertThat(SI.km.getSIFactor().doubleValue()).isEqualTo(1000d);

        Units MPerS = m.withPrefix(k.times(k).get()).per(s);
        assertThat(MPerS.getSIFactor().doubleValue()).isEqualTo(1_000_000d);

        Units mPerS = m.withPrefix(k.dividedBy(k).get()).per(s);
        assertThat(mPerS.getSIFactor().doubleValue()).isEqualTo(1d);


        assertThat(k.times(Q)).isEmpty();
        assertThat(k.reciprocal().get()).isEqualTo(DecimalPrefix.m);
    }

    @Test
    void getBaseUnits() {
        assertThat(INSTANCE.getBaseUnits().toString()).isEqualTo("[m, kg, s, A, K, mol, cd]");
    }

    @Test
    void getUnits() {
        assertThat(INSTANCE.getUnits().stream().map(u -> u.toString() + "\t" + u.getDescription() + "\t" + u.getClass().getSimpleName() )).containsExactly(
            "m	meter	SIUnit",
            "kg	kilogram	SIUnit",
            "s	second	SIUnit",
            "A	ampere	SIUnit",
            "K	kelvin	SIUnit",
            "mol	mole	SIUnit",
            "cd	candela	SIUnit",
            "m·s⁻¹	null	CompositeUnits",
            "km	kilometer	PrefixedUnit",
            "l	litre	DerivedUnit",
            "N	Newton	DerivedUnit",
            "Hz	Hertz	DerivedUnit",
            "Pa	Pascal	DerivedUnit",
            "J	joule	DerivedUnit",
            "C	coulomb	DerivedUnit",
            "W	watt	DerivedUnit",
            "V	volt	DerivedUnit",
            "Ω	ohm	DerivedUnit",
            "S	siemens	DerivedUnit",
            "F	farad	DerivedUnit",
            "Wb	weber	DerivedUnit",
            "T	tesla	DerivedUnit",
            "H	henry	DerivedUnit",
            "eV	electron-volt	DerivedUnit",
            "cal	calorie	DerivedUnit",
            "bar	bar	DerivedUnit",
            "ha	hectare	DerivedUnit",
            "nmi	nautical mile	DerivedUnit",
            "°C	degree Celsius	DerivedUnit",
            "°F	degree Fahrenheit	DerivedUnit",
            "°R	degree Rankine	DerivedUnit",
            "min	minute	DerivedUnit",
            "h	hour	DerivedUnit",
            "kn	knot	DerivedUnit",
            "d	day	DerivedUnit",
            "a	(julian) year	DerivedUnit",
            "mo	month (mean)	DerivedUnit",
            "AU	Astronomical Unit	DerivedUnit",
            "pc	parsec	DerivedUnit",
            "ly	light-year	DerivedUnit",
            "g	gram	DerivedUnit",
            "Da	dalton	DerivedUnit",
            "M☉	Solar mass	DerivedUnit",
            "bit	binary digit	DerivedUnit",
            "Byte	8 bit octet	DerivedUnit"
        );
    }

    @Test
    void getForQuantity() {
        assertThat(INSTANCE.forQuantity(LUMINOUS_INTENSITY)).isEqualTo(cd);
        assertThat(INSTANCE.forQuantity(ENERGY)).isEqualTo(J);
    }

    /** The electrical units relate to each other as they should, e.g. Ohm's law. */
    @Test
    void electricalUnits() {
        assertThat(SI.C).isEqualTo(A.times(s));
        assertThat(SI.W).isEqualTo(J.per(s));
        assertThat(SI.V).isEqualTo(SI.W.per(A));
        assertThat(SI.Ω).isEqualTo(SI.V.per(A));
        assertThat(SI.S).isEqualTo(SI.Ω.reciprocal());
        assertThat(SI.F).isEqualTo(SI.C.per(SI.V));
        assertThat(SI.Wb).isEqualTo(SI.V.times(s));
        assertThat(SI.T).isEqualTo(SI.Wb.per(m.pow(2)));
        assertThat(SI.H).isEqualTo(SI.Wb.per(A));
        assertThat(INSTANCE.forQuantity(Quantity.POWER).toString()).isEqualTo("W");
    }

    @Test
    void unitsOf() {
        INSTANCE.getUnits().forEach(i -> {
            String s = i.toString();
            log.info("" + INSTANCE.unitsOf(s));
        });
    }

    @Test
    void factorsExact(){
        Unit<?> kB = SI.bit.withPrefix(Ki);
        assertThat(kB.getSIFactor().isExact()).isTrue();
        assertThat(kB.getSIFactor().doubleValue()).isEqualTo(1024d);
    }

    @Test
    void julianYear() {
        assertThat(new Measurement(exactly(1), SI.a).toUnits(SI.day).doubleValue()).isEqualTo(365.25);
    }

    @Test
    void hectare() {
        PhysicalNumber hectare = PhysicalNumbers.INSTANCE.fromString("1 ha");
        assertThat(hectare.toUnits(m.pow(2)).doubleValue()).isEqualTo(10_000d);
    }

    @Test
    void preferences() {
        assertThat(inContext("25 m/s", UnitContext.ROAD)).isEqualTo("90 km·h⁻¹");
        assertThat(inContext("90 km/h", UnitContext.ROAD)).isEqualTo("90 km·h⁻¹");
        // Nothing special in other contexts, or for other quantities. Not in knots, litres or hectares
        assertThat(inContext("90 km/h", UnitContext.NONE)).isEqualTo("25 m·s⁻¹");
        assertThat(inContext("90 km/h", UnitContext.PUB)).isEqualTo("25 m·s⁻¹");
        assertThat(inContext("3 m^3", UnitContext.ROAD)).isEqualTo("3 m³");
        assertThat(inContext("1 ha", UnitContext.ROAD)).isEqualTo("10000 m²");
        assertThat(SI.PREFERENCES.unitFor(Quantity.SPEED).toString()).isEqualTo("m·s⁻¹");
    }

    @ParameterizedTest
    @CsvSource({
        "180 cm,        PERSON,    180 cm",
        "1.8 m,         PERSON,    180 cm",
        "15 d,          PERSON,    15 d",
        "182.625 d,     PERSON,    6 mo",
        "14610 d,       PERSON,    40 a",
        "310.15 K,      PERSON,    37 °C",
        "98.6 °F,       PERSON,    37 °C",
        "70000 g,       PERSON,    70 kg",
        "30000 m^2,     FARMING,   3 ha",
        "300 m^2,       FARMING,   300 m²",
        "384400000 m,   ASTRONOMY, 384400 km",
        "10 ly,         ASTRONOMY, 10 ly",
        "101300 Pa,     WEATHER,   1013 hPa",
        "0.25 l,        COOKING,   250 ml",
        "2 l,           COOKING,   2 l",
        "1852 m,        SEA,       1 nmi"
    })
    void customaryUnits(String value, UnitContext context, String expected) {
        assertThat(inContext(value, context)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "1 l,   0.001 m³",
        "3 l,   0.003 m³",
        "1 hl,  0.1 m³",
        "33 cl, 0.00033 m³",
        "16.5 cl, 0.000165 m³",
        "5 cl,  0.00005 m³",
        "1 cl,  1·10⁻⁵ m³",
        "1 ml,  1·10⁻⁶ m³",
        "1 μl,  1·10⁻⁹ m³"
    })
    void litresWithoutRoundingErrors(String value, String expected) {
        assertThat(PhysicalNumbers.INSTANCE.fromString(value).toUnits(INSTANCE).toString()).isEqualTo(expected);
    }

    private static String inContext(String value, UnitContext context) {
        return PhysicalNumbers.INSTANCE.fromString(value).toUnits(INSTANCE, context).toString();
    }
}

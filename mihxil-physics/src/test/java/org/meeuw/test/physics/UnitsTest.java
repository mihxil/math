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

import java.util.ArrayList;
import java.util.Collection;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.FormatService;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.physics.*;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.theories.abstractalgebra.MultiplicativeAbelianGroupTheory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assertions.withinPercentage;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.meeuw.physics.si.SI.DecimalPrefix.k;
import static org.meeuw.physics.si.SI.INSTANCE;
import static org.meeuw.physics.si.SI.km;
import static org.meeuw.physics.si.SIUnit.m;
import static org.meeuw.physics.si.SIUnit.s;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Log
class UnitsTest implements MultiplicativeAbelianGroupTheory<Units> {

    final Units DISTANCE = INSTANCE.forQuantity(Quantity.DISTANCE);
    final Units TIME = INSTANCE.forQuantity(Quantity.TIME);


    @Test
    void N() {
        assertThat(SI.N.toString()).isEqualTo("N");
        assertThat(SI.N.getDescription()).hasToString("Newton");
        assertThat(SI.N.getDimensions().toString()).isEqualTo("LMT⁻²");
    }

    @Test
    void eV() {
        assertThat(SI.eV.toString()).isEqualTo("eV");
        assertThat(SI.eV.getDescription()).hasToString("electron-volt");
        assertThat(SI.eV.getDimensions().toString()).isEqualTo("L²MT⁻²");
        assertThat(SI.eV.getSIFactor().doubleValue()).isEqualTo(1.602176634E-19);
    }

    @Test
    void kmph() {
        Units km =   SIUnit.m.withPrefix(k);
        assertThat(km.toString()).isEqualTo("km");
        assertThat(km.getSIFactor().doubleValue()).isEqualTo(1000);
        assertThat(SI.hour.getSIFactor().doubleValue()).isEqualTo(3600);
        Units kmph = km.dividedBy(SI.hour).withName("km/h");
        assertThat(kmph.toString()).isEqualTo("km/h");
        assertThat(kmph.getDimensions()).isEqualTo(Quantity.SPEED.getDimensionalAnalysis());
        assertThat(kmph.getSIFactor().doubleValue()).isEqualTo(0.2777777777777778d);


        PhysicalNumber n = new Measurement(10d, 1d, kmph);

        PhysicalNumber mps = n.toUnits(SI.INSTANCE);

        log.info(n + " -> " + mps);
        assertThat(mps.toString()).isEqualTo("2.8 ± 0.3 m·s⁻¹");

        assertThat(mps).isEqualTo(n.toUnits(SI.INSTANCE));

        assertThat(n.toUnits(Planck.INSTANCE).toString()).isEqualTo("(9.3 ± 0.9)·10⁻⁹ ℓₚ·tₚ⁻¹");
    }

    @Override
    public Arbitrary<Units> elements() {
        Collection<Units> units = new ArrayList<>();
        units.addAll(INSTANCE.getUnits());
        units.addAll(CGS.INSTANCE.getUnits());
        units.addAll(Planck.INSTANCE.getUnits());
        return Arbitraries.of(units);
    }

    @Test
    void distanceAndTime() {
        assertThat(DISTANCE).isEqualTo(SIUnit.m);
        assertThat(TIME).isEqualTo(SIUnit.s);
    }


    @Test
    void reciprocal() {
        Units perKm = UnitsGroup.INSTANCE.one().dividedBy(m.withPrefix(k));
        assertThat(perKm.reciprocal()).isEqualTo(km);
        assertThat(km.pow(-1)).isEqualTo(perKm);
        assertThat(km.reciprocal()).isEqualTo(perKm);

    }

    /**
     * {@code S·Ω} is exactly one, so multiplying {@code °F} by it, in any order, must keep the offset of {@code °F}.
     */
    @Test
    void affineUnitTimesOneIsAssociative() {
        Units left = SI.degF.times(SI.S).times(SI.Ω);
        Units right = SI.degF.times(SI.S.times(SI.Ω));

        assertThat(left.getSIOffset().doubleValue()).isEqualTo(SI.degF.getSIOffset().doubleValue());
        assertThat(left).isEqualTo(right);
        assertThat(left).isEqualTo(SI.degF);
    }

    /** Two affine units in one product: the offset has no meaning there. */
    @Test
    void twoAffineUnitsHaveNoOffset() {
        Units product = SI.degF.times(SI.S).times(SI.degF);
        assertThat(product.getSIOffset().isZero()).isTrue();
    }

    @Test
    void forDivision() {
        assertThat(Units.forDivision(DISTANCE, TIME).toString()).isEqualTo("m·s⁻¹");
        assertThat(Units.forDivision(null, TIME)).isNull();
        assertThat(Units.forDivision(DISTANCE, null)).isNull();
    }

    @Test
    void forMultiplication() {
        assertThat(Units.forMultiplication(DISTANCE, TIME)).isEqualTo(Units.of(m, s));
        assertThat(Units.forMultiplication(null, TIME)).isNull();
        assertThat(Units.forMultiplication(DISTANCE, null)).isNull();
    }

    @Test
    void forAddition() {
        assertThatThrownBy(() -> Units.forAddition(DISTANCE, TIME)).isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Cannot add [L] to [T]");
        assertThatThrownBy(() -> Units.forAddition(null, TIME)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Units.forAddition(DISTANCE, null)).isInstanceOf(IllegalArgumentException.class);
    }


    @Test
    void forExponentiation() {
        assertThat(Units.forExponentiation(DISTANCE, 2)).isEqualTo(Units.of(m, m));
        assertThat(Units.forExponentiation(null, 2)).isNull();
    }

    @Test
    void forInversion() {
        assertThat(Units.forInversion(DISTANCE).toString()).isEqualTo("m⁻¹");
        assertThat(Units.forInversion(null)).isNull();
    }

    @Test
    void parse() {
        assertThat(FormatService.fromString("/s", Units.class)).isEqualTo(Units.of(SIUnit.s).reciprocal());
        assertThat(FormatService.fromString("", Units.class)).isEqualTo(Units.DIMENSIONLESS);
    }

    @Test
    void parseExpressions() {
        assertThat(UnitsParser.parse("m/s")).isEqualTo(SIUnit.m.per(SIUnit.s));
        assertThat(UnitsParser.parse("kg·m^2/s²").getDimensions())
            .isEqualTo(SI.J.getDimensions());
        assertThat(UnitsParser.parse("J/(kg K)").getDimensions())
            .isEqualTo(SI.J.dividedBy(SIUnit.kg.times(SIUnit.K)).getDimensions());
        assertThat(UnitsParser.parse("km/h").getSIFactor().doubleValue()).isCloseTo(1000d / 3600d, within(1e-12));
        assertThat(UnitsParser.parse("µm").getSIFactor().doubleValue()).isCloseTo(1e-6, within(1e-18));
        assertThatThrownBy(() -> UnitsParser.parse("foo")).isInstanceOf(NotParsable.class);
        assertThatThrownBy(() -> UnitsParser.parse("m/(s")).isInstanceOf(NotParsable.class);
    }

    @Test
    void parsePhysicalNumbers() {
        assertThat(PhysicalNumbers.INSTANCE.fromString("3 ± 0.1 m/s").toString()).isEqualTo("3.00 ± 0.10 m·s⁻¹");
        assertThat(PhysicalNumbers.INSTANCE.fromString("1.5·10⁻³ s").doubleValue()).isEqualTo(1.5e-3);
        for (PhysicalConstant constant : PhysicalConstant.all()) {
            PhysicalNumber parsed = PhysicalNumbers.INSTANCE.fromString(constant.toString());
            assertThat(parsed.getUnits().getDimensions()).isEqualTo(constant.getUnits().getDimensions());
            // what is shown, is rounded according to the uncertainty
            double uncertainty = 100 * constant.doubleUncertainty() / constant.doubleValue();
            assertThat(parsed.doubleValue()).isCloseTo(constant.doubleValue(), withinPercentage(Math.max(1e-6, uncertainty)));
        }
    }

    @Test
    void divisionNotation() {
        Units gasConstant = PhysicalConstant.R.getUnits();
        Units perSecond = SIUnit.s.reciprocal();
        assertThat(gasConstant.toString()).isEqualTo("J·mol⁻¹·K⁻¹");
        ConfigurationService.withAspect(UnitsConfiguration.class, c -> c.withNotation(UnitsConfiguration.Notation.DIVISION), () -> {
            assertThat(SI.mPerS.toString()).isEqualTo("m/s");
            assertThat(gasConstant.toString()).isEqualTo("J/(mol·K)");
            assertThat(PhysicalConstant.G.getUnits().toString()).isEqualTo("m³/(kg·s²)");
            assertThat(SIUnit.m.pow(2).toString()).isEqualTo("m²");
            assertThat(perSecond.toString()).isEqualTo("/s");
            // negative powers are put last
            assertThat(SIUnit.s.pow(-2).times(SIUnit.kg).toString()).isEqualTo("kg/s²");
            assertThat(PhysicalNumbers.INSTANCE.fromString("3 ± 0.1 m/s").toString()).isEqualTo("3.00 ± 0.10 m/s");
            assertThat(Units.DIMENSIONLESS.toString()).isEmpty();
        });
        assertThat(UnitsParser.parse("/s")).isEqualTo(perSecond);
        assertThat(UnitsParser.parse("J/(mol·K)")).isEqualTo(gasConstant);
        assertThat(SI.mPerS.toString()).isEqualTo("m·s⁻¹");
    }
}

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
import java.util.List;
import java.util.Collection;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.FormatService;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.physics.*;
import org.meeuw.physics.cgs.CGS;
import org.meeuw.physics.natural.NaturalUnits;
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
        assertThat(SI.N.getDescription()).isEqualTo("Newton");
        assertThat(SI.N.getDimensions().toString()).isEqualTo("LMT⁻²");
    }

    @Test
    void eV() {
        assertThat(SI.eV.toString()).isEqualTo("eV");
        assertThat(SI.eV.getDescription()).isEqualTo("electron-volt");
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
            assertThat(parsed.doubleValue()).isCloseTo(constant.doubleValue(), withinPercentage(1e-6));
        }
    }

    @Test
    void parseOutputOfAllSystems() {
        List<String> failures = new ArrayList<>();
        SystemsOfMeasurements.INSTANCE.stream().forEach(system -> {
            for (PhysicalConstant constant : PhysicalConstant.all()) {
                PhysicalNumber converted;
                try {
                    converted = constant.toUnits(system);
                } catch (DimensionsMismatchException | org.meeuw.math.exceptions.IllegalPowerException e) {
                    // not expressible in this system
                    continue;
                }
                try {
                    // symbols that are ambiguous between systems are read as in the system of the output
                    PhysicalNumber parsed = ConfigurationService.withAspect(UnitsConfiguration.class,
                        c -> c.withPreferredSystem(system), () -> PhysicalNumbers.INSTANCE.fromString(converted.toString()));
                    // reduced systems lost information (e.g. the current), so the value cannot be recovered
                    boolean lossless = !ReducedDimension.class.isAssignableFrom(system.getDimensionType())
                        && !(system instanceof NaturalUnits);
                    if (lossless) {
                        assertThat(parsed.toUnits(SI.INSTANCE).doubleValue())
                            .isCloseTo(constant.doubleValue(), withinPercentage(1e-2));
                    }
                } catch (RuntimeException | AssertionError e) {
                    failures.add(system.getClass().getSimpleName() + " " + constant.getSymbol() + ": '" + converted + "' " + e.getMessage());
                }
            }
        });
        assertThat(failures).isEmpty();
    }
}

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

import org.junit.jupiter.api.Test;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.physics.PhysicalConstant;
import org.meeuw.physics.PhysicalNumber;
import org.meeuw.physics.Units;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation.PARENTHESES;
import static org.meeuw.physics.PhysicalConstant.*;

/**
 * @author Michiel Meeuwissen
 */
@Log
class PhysicalConstantTest {

    @Test
    void NA() {
        assertThat(NA.toString()).isEqualTo("6.02214076000000000·10²³ mol⁻¹");
        assertThat(NA.getSymbol()).isEqualTo("Nₐ");
        assertThat(NA.getName()).isEqualTo("Avogadro constant");
        log.info("%s=%s".formatted(NA.getSymbol(), NA.toString()));
    }

    @Test
    void c() {
        assertThat(c.toString()).isEqualTo("2.99792458000000000·10⁸ m·s⁻¹");
    }

    @Test
    void h() {
        assertThat(h.toString()).isEqualTo("6.62607015000000000·10⁻³⁴ J·s");
        assertThat(hbar.toString()).isEqualTo("1.05457181764615650·10⁻³⁴ J·s");
        log.info(hbar.getSymbol() + "=" + hbar);
    }

    @Test
    void G() {
        assertThat(G.toString()).isEqualTo("(6.67430 ± 0.00015)·10⁻¹¹ m³·kg⁻¹·s⁻²");
        log.info(G.getSymbol() + "+" + G);

        ConfigurationService.withAspect(UncertaintyConfiguration.class, (ub) -> ub.withNotation(PARENTHESES),
            () -> assertThat(G.toString()).isEqualTo("6.67430(15)·10⁻¹¹ m³·kg⁻¹·s⁻²")
        );
    }

    @Test
    void kB() {
        assertThat(kB.getSymbol()).isEqualTo("k");
        assertThat(kB.toString()).isEqualTo("1.38064900000000000·10⁻²³ J·K⁻¹");
    }

    /** The elementary charge is expressed in coulomb, which is the same thing as ampere second. */
    @Test
    void elementaryChargeIsInCoulomb() {
        assertThat(e.getUnits().toString()).isEqualTo("C");
        assertThat(e.toUnits(SI.INSTANCE).getUnits().toString()).isEqualTo("C");
        assertThat(e.getUnits()).isEqualTo(Units.of(SIUnit.A, SIUnit.s));
    }

    /** {@link PhysicalConstant#all()} is a separate list, so it must not be forgotten when a constant is added. */
    @Test
    void allIsComplete() {
        assertThat(all()).containsExactlyInAnyOrderElementsOf(SystemOfMeasurementsTheory.physicalConstants().toList());
        assertThat(all()).extracting(PhysicalConstant::getSymbol).doesNotHaveDuplicates();
    }

    @Test
    void measuredValues() {
        assertThat(me.doubleValue()).isEqualTo(9.1093837139e-31);
        assertThat(me.toString()).isEqualTo("(9.109383714 ± 0.000000003)·10⁻³¹ kg");
        assertThat(alpha.getUnits().getDimensions()).isEqualTo(Units.DIMENSIONLESS.getDimensions());
        assertThat(SI.Da.getSIFactor().doubleValue()).isEqualTo(mU.doubleValue());
    }

    /** The constants are not independent, so typos in values and units don't go unnoticed. */
    @Test
    void relations() {
        double relative = 1e-13;
        assertSame(R, NA.times(kB), relative);
        assertSame(F, NA.times(e), relative);
        assertSame(hbar, h.dividedBy(2 * Math.PI), relative);
        assertSame(Phi0, h.dividedBy(e).dividedBy(2), relative);
        assertSame(G0, e.pow(2).dividedBy(h).times(2), relative);
        assertSame(KJ, Phi0.reciprocal(), relative);
        assertSame(RK, h.dividedBy(e.pow(2)), relative);
        assertSame(sigma, kB.pow(4).dividedBy(h.pow(3).times(c.pow(2))).times(2 * Math.pow(Math.PI, 5) / 15), relative);
        assertSame(b, h.times(c).dividedBy(kB).dividedBy(4.965114231744276), relative);

        relative = 1e-8;
        assertSame(epsilon0, mu0.times(c.pow(2)).reciprocal(), relative);
        assertSame(Z0, mu0.times(c), relative);
        assertSame(alpha, e.pow(2).dividedBy(epsilon0.times(hbar).times(c)).dividedBy(4 * Math.PI), relative);
        assertSame(a0, hbar.dividedBy(me.times(c).times(alpha)), relative);
        assertSame(Rinf, alpha.pow(2).times(me).times(c).dividedBy(h).dividedBy(2), relative);
        assertSame(Eh, alpha.pow(2).times(me).times(c.pow(2)), relative);
        assertSame(re, alpha.pow(2).times(a0), relative);
        assertSame(lambdaC, h.dividedBy(me.times(c)), relative);
        assertSame(muB, e.times(hbar).dividedBy(me).dividedBy(2), relative);
        assertSame(muN, e.times(hbar).dividedBy(mp).dividedBy(2), relative);
    }

    private static void assertSame(PhysicalConstant constant, PhysicalNumber calculated, double relative) {
        assertThat(calculated.getUnits().getDimensions()).as(constant.getName()).isEqualTo(constant.getUnits().getDimensions());
        assertThat(calculated.toUnits(constant.getUnits()).doubleValue()).as(constant.getName())
            .isCloseTo(constant.doubleValue(), withPercentage(100 * relative));
    }
}

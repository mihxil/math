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
package org.meeuw.test.math.abstractalgebra.complex;

import lombok.extern.java.Log;

import java.math.MathContext;

import net.jqwik.api.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.math.abstractalgebra.MultiplicativeSemiGroupElement;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.IllegalLogarithmException;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.theories.FormulaTheory;
import org.meeuw.theories.abstractalgebra.*;

import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Assumptions.assumeThat;
import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatThrownBy;
import static org.meeuw.configuration.ConfigurationService.setConfiguration;
import static org.meeuw.math.abstractalgebra.complex.ComplexNumber.imaginary;
import static org.meeuw.math.abstractalgebra.reals.RealNumber.real;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Log
@WithNumberConfiguration(maxPrecision = 100)
class ComplexNumberTest implements
    CompleteFieldTheory<ComplexNumber>,
    FormulaTheory<ComplexNumber>,
    MetricSpaceTheory<ComplexNumber, RealNumber>,
    WithScalarTheory<ComplexNumber, RealNumber> {

    static final ComplexNumbers structure = ComplexNumbers.INSTANCE;

    @Test
    void isMultiplicativeSemiGroupElement() {
        ComplexNumber cn = ComplexNumber.of(real(1), real(1));
        assertThat(cn).isInstanceOf(MultiplicativeSemiGroupElement.class);
    }

    @Test
    void parseReal() {
        assertThat(structure.fromString("1")).hasToString("1");
    }

    @Override
    public Arbitrary<ComplexNumber> elements() {
        return Arbitraries.randomValue(
            (random) ->
                ComplexNumber.of(
                    real(200 * random.nextDouble() - 100),
                    real(200 * random.nextDouble() - 100)))
            .injectDuplicates(0.1)
            .dontShrink()
            .edgeCases(config -> {
                config.add(structure.i());
                config.add(structure.one());
                config.add(structure.zero());
            });
    }

    @Override
    public Arbitrary<RealNumber> scalars() {
        return Arbitraries.of(
            RealNumber.of(0), RealNumber.of(1), RealNumber.of(2), RealNumber.of(-1)
        );
    }

    @Test
    void sqrt() {
        assertThat(ComplexNumber.real(real(-1)).sqrt()).isEqTo(imaginary(real(1)));

        assertThat(ComplexNumber.of(real(0), real(-1)).sqrt()
            .toString()).isEqualTo("0.70710678118655 - 0.70710678118655i");
    }

    @Test
    void veryLarge() {
        ComplexNumber base1 = ComplexNumber.of(-705.6, -13);
        ComplexNumber exponent1 = ComplexNumber.of(198.8,-100);

        ComplexNumber result1 = base1.pow(exponent1);

        ComplexNumber base2 = ComplexNumber.of(-705.6, -13);
        ComplexNumber exponent2 = ComplexNumber.of(198.8,-100);

        ComplexNumber result2 = base2.pow(exponent2);

        assertThat(result1.eq(result2)).isTrue();

        log.info("" +  result1);
    }

    @Test
    void powOfZero() {
        ComplexNumber zero = ComplexNumbers.INSTANCE.zero();
        assertThat(zero.pow(ComplexNumber.real(2))).isEqTo(zero);
        assertThat(zero.pow(ComplexNumber.of(2, 3))).isEqTo(zero);
        assertThat(zero.pow(zero)).isEqTo(ComplexNumbers.INSTANCE.one());
        assertThatThrownBy(() -> zero.pow(ComplexNumber.real(-1))).isInstanceOf(IllegalPowerException.class);
        assertThatThrownBy(() -> zero.pow(ComplexNumbers.INSTANCE.i())).isInstanceOf(IllegalPowerException.class);
    }

    /**
     * The principal value, with an imaginary part {@code π}, not {@code -π}, also of a negated positive number, of which
     * the imaginary part would be a negative zero.
     */
    @Test
    void lnOfNegative() {
        assertThat(ComplexNumber.real(-5).ln().getImaginary().doubleValue()).isEqualTo(Math.PI);
        assertThat(ComplexNumber.real(5).negation().ln().getImaginary().doubleValue()).isEqualTo(Math.PI);
        assertThat(ComplexNumber.real(5).negation().toString()).isEqualTo("-5");
    }

    @Test
    void euler() {
        assertThat(
            ComplexNumber.real(RealField.INSTANCE.e())
                .pow(
                    ComplexNumbers.INSTANCE.i().times(RealField.INSTANCE.pi()))
        ).isEqTo(ComplexNumber.real(-1));
    }

    @Test
    void i8() {
        var i8 = ComplexNumber.of(0, 8);
        var minusi8 = i8.negation();
        log.info("" +  i8.sqrt().plus(minusi8.sqrt()));
        log.info("" + ComplexNumbers.INSTANCE.i().sqrt());
    }

    @Test
    void cosOfBig() {
        var e = ComplexNumber.of(-65.7229978396012, 14.10973179331796);

        ComplexNumber cos = e.cos();
        assertThat(cos.asin().sin()).isEqTo(cos);
        ComplexNumber   cosAcos = cos.acos();
        ComplexNumber cos2 = cosAcos.cos();
        assertThat(cos2).withFailMessage(
            String.format("cos(acos(cos(%s))) = cos(acos(%s)) = cos(%s) = %s !=  cos(%s) = %s", e, cos, cosAcos, cos2, e, cos)

        ).isEqTo(cos);

    }

    /**
     * The real part of the principal value of the arccosine is in {@code [0, π]}, also on and below the branch cuts, so
     * that {@code asin(z) + acos(z) = π / 2}. {@code ArcCos[2.]} of Mathematica is {@code 1.31696 I}, and
     * {@code ArcCos[-2.]} is {@code 3.14159 - 1.31696 I}.
     */
    @ParameterizedTest
    @CsvSource({
        "2,     0,      0,                  1.3169578969248166",
        "-2,    0,      3.141592653589793,  -1.3169578969248166",
        "2,     -0.001, 0.0005773501730,    1.31695808937485",
        "0,     2,      1.5707963267948966, -1.4436354751788103",
        "0.5,   0,      1.0471975511965979, 0",
    })
    void principalAcos(double re, double im, double expectedRe, double expectedIm) {
        ComplexNumber z = ComplexNumber.of(re, im);
        ComplexNumber acos = z.acos();
        assertThat(acos.getReal().doubleValue()).isCloseTo(expectedRe, within(1e-9));
        assertThat(acos.getImaginary().doubleValue()).isCloseTo(expectedIm, within(1e-9));
        ComplexNumber sum = z.asin().plus(acos);
        assertThat(sum.getReal().doubleValue()).isCloseTo(Math.PI / 2, within(1e-9));
        assertThat(sum.getImaginary().doubleValue()).isCloseTo(0, within(1e-9));
    }

    @Test
    void sinOfBig() {
        var e = ComplexNumber.of(-15.70774780923645,  - 75.6674698917352);

        var sin = e.sin();
        var sinAsin = sin.asin();
        var sin2 = sinAsin.sin();
        assertThat(sin2).withFailMessage(
            String.format("sin(asin(sin(%s))) = sin(asin(%s)) = sin(%s) = %s !=  sin(%s) = %s",
                e, sin, sinAsin, sin2, e, sin)
        ).isEqTo(sin);
    }

    @Property
    void eml(@ForAll(ELEMENTS) ComplexNumber x) {
        ComplexNumbers s = x.getStructure();
        try (ConfigurationService.Reset res = setConfiguration(builder ->
            builder.configure(MathContextConfiguration.class,
                (mathContextConfiguration) -> mathContextConfiguration.withContext(new MathContext(4))))) {
            assertThat(x.eml(s.one())).isEqTo(x.exp());

            //ln(x)=eml(1,eml(eml(1,x),1)),
            assertThat(s.one().eml(s.one().eml(x).eml(s.one()))).isEqTo(x.ln());
            log.info("eml " + x);
        } catch (IllegalLogarithmException illegalLogarithmException) {
            assumeThat(illegalLogarithmException.getReason()).isEqualTo(IllegalLogarithmException.Reason.ZERO);
        } finally {
            ConfigurationService.resetToDefaults();

        }
    }

    @Test
    void mult() {
        var a = ComplexNumbers.INSTANCE.fromString("2 + 3i");
        assertThat(a.times(ComplexNumbers.INSTANCE.i()).toString()).isEqualTo("-3 + 2i");
    }

}

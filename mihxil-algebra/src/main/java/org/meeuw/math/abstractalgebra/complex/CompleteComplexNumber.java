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
package org.meeuw.math.abstractalgebra.complex;

import java.io.Serial;
import java.io.Serializable;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Formula;
import org.meeuw.math.NonAlgebraic;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.*;
import org.meeuw.math.text.configuration.NumberConfiguration;

import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.LN;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.SQRT;

/**
 * Implementation of the {@link CompleteFieldElement} methods for rational numbers.
 * @author Michiel Meeuwissen
 * @since 0.8
 * @param <S> self-reference
 * @param <E> type of real and imaginary parts
 */
public abstract class CompleteComplexNumber<
    S extends CompleteComplexNumber<S, E, ES>,
    E extends CompleteScalarFieldElement<E>,
    ES extends CompleteScalarField<E>>
    extends AbstractComplexNumber<S, E, ES, E>
    implements
    CompleteFieldElement<S>,
    MetricSpaceElement<S, E>,
    Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    public CompleteComplexNumber(E real, E imaginary) {
        super(real, imaginary);
    }

    @Override
    public abstract @NonNull CompleteComplexNumbers<S, E, ES> getStructure();


    /**
     * The principal square root. Its real part has a formula in {@code x} and {@code y}; its imaginary part has the
     * sign of {@code y}, for which the formulas have no function.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Square_root#Algebraic_formula">Wikipedia: Square root, algebraic formula</a>
     */
    @Override
    @Formula(value = "sqrt((sqrt(x^2 + y^2) + x) / 2)", property = "real")
    public S sqrt() {
        if (imaginary.isZero()) {
            E z = getStructure().getElementStructure().zero();
            if (real.isPositive() || real.isZero()) {
                return _of(real.sqrt(), z);
            } else {
                return _of(z, real.abs().sqrt());
            }
        }
        E abs = abs();
        return _of(
            (abs.plus(real).dividedBy(2)).sqrt(),
            (abs.minus(real).dividedBy(2)).sqrt().times(imaginary.signum())
        );
    }

    @Override
    public S root(int i) {
        return pow(getStructure().one().dividedBy(i));
    }

    /**
     * The principal value of the power, {@code exp(w ln(z))}, and of zero, of which there is no logarithm, {@code 0} if
     * the real part of the exponent is positive, and {@code 1} if the exponent is zero.
     *
     * @throws IllegalPowerException if this is zero, and the real part of the exponent is not positive, but the
     *         exponent is not zero either
     * @see <a href="https://en.wikipedia.org/wiki/Exponentiation#Complex_exponents_with_a_positive_real_base">Wikipedia: Exponentiation, complex exponents</a>
     * @see <a href="https://en.wikipedia.org/wiki/Zero_to_the_power_of_zero">Wikipedia: Zero to the power of zero</a>
     * @since 1.1
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value = "Can't be taken of 0 for exponents of which the real part is not positive")
    public S pow(S exponent) throws IllegalPowerException, OverflowException {
        if (isZero()) {
            if (exponent.isZero()) {
                return getStructure().one();
            }
            if (exponent.getReal().isPositive()) {
                return getStructure().zero();
            }
            throw new IllegalPowerException("Zero to a power with a real part that is not positive", this + "^" + exponent);
        }
        try {
            return ln().times(exponent).exp();
        } catch (IllegalLogarithmException illegalLogarithmException) {
            throw new IllegalPowerException(illegalLogarithmException, String.format("(ln().times(%s)).exp()", exponent));
        }
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Sine_and_cosine#Complex_exponential_function_definitions">Wikipedia: Sine and cosine, complex exponential function definitions</a>
     */
    @Override
    @Formula(value = "sin(x) * cosh(y)", property = "real")
    @Formula(value = "cos(x) * sinh(y)", property = "imaginary")
    public S sin() {
        return _of(
            real.sin().times(imaginary.cosh()),
            real.cos().times(imaginary.sinh())
        );
    }

    @Override
    public S asin() {
        var i = getStructure().i();
        var one = getStructure().one();
        S squareRoot = SQRT(one.minus(this.sqr()));
        S iz = this.times(i);
        S plus = iz.plus(squareRoot);
        S minus = iz.minus(squareRoot);
        if (plus.abs().doubleValue() < minus.abs().doubleValue()) {
            // (iz + sqrt(1 - z²))(iz - sqrt(1 - z²)) = -1
            S logarithm = LN(minus).times(i);
            S positive = getStructure().pi().plus(logarithm);
            S negative = getStructure().pi().negation().plus(logarithm);
            return Math.abs(positive.real.doubleValue()) < Math.abs(negative.real.doubleValue())
                ? positive
                : negative;
        }
        return LN(plus).times(i.negation());
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Sine_and_cosine#Complex_exponential_function_definitions">Wikipedia: Sine and cosine, complex exponential function definitions</a>
     */
    @Override
    @Formula(value = "cos(x) * cosh(y)", property = "real")
    @Formula(value = "-sin(x) * sinh(y)", property = "imaginary")
    public S cos() {
        return _of(
            real.cos().times(imaginary.cosh()),
            real.sin().times(imaginary.sinh().negation())
        );
    }

    /**
     * {@code atan(z) = (i/2) (ln(1 - i z) - ln(1 + i z))}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Logarithmic_forms">Wikipedia: Inverse
     * trigonometric functions, logarithmic forms</a>
     * @since 1.1
     */
    @Override
    @NonAlgebraic("Not defined in i and -i")
    public S atan() {
        var i = getStructure().i();
        var one = getStructure().one();
        S iz = this.times(i);
        return LN(one.minus(iz)).minus(LN(one.plus(iz))).times(i).dividedBy(2);
    }

    /**
     * The principal value of the arccosine, {@code acos(z) = π / 2 - asin(z)}, of which the real part is in
     * {@code [0, π]}, so that {@code asin(z) + acos(z) = π / 2} for every {@code z}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Inverse_trigonometric_functions#Relationships_among_the_inverse_trigonometric_functions">Wikipedia: Inverse trigonometric functions, Relationships</a>
     */
    @Override
    public S acos() {
        return getStructure().pi().dividedBy(2).minus(asin());
    }

    /**
     * @see <a href="https://en.wikipedia.org/wiki/Exponential_function#Relationship_with_trigonometry">Wikipedia: Exponential function, relationship with trigonometry</a>
     */
    @Override
    @Formula(value = "exp(x) * cos(y)", property = "real")
    @Formula(value = "exp(x) * sin(y)", property = "imaginary")
    public S exp() throws OverflowException {
        if (real.intValue() > ConfigurationService.getConfigurationAspect(NumberConfiguration.class).getMaximalScale()) {
            throw new OverflowException(this.toString(), "too big for exp()");
        }
        E pref = real.exp();
        return _of(
            pref.times(imaginary.cos()),
            pref.times(imaginary.sin())
        );
    }

    /**
     * Principal value logarithm. Its imaginary part is the argument, {@code atan2(y, x)}, for which the formulas have
     * no function, in {@code (-π, π]}: of a negative real number it is {@code π}, also if its imaginary part is a
     * negative zero, like that of {@code -(5 + 0 i)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_logarithm#Definition">Wikipedia: Complex logarithm, definition</a>
     */
    @Override
    @Formula(value = "ln(sqrt(x^2 + y^2))", property = "real")
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value="Cannot take logarithm of zero")
    public S ln() throws IllegalLogarithmException {
        E abs = abs();
        return _of(
            LN(abs),
            imaginary.isZero() && real.isNegative() ? getStructure().getElementStructure().pi() : getStructure().atan2(imaginary, real)
        );
    }

    /**
     * See <a href="https://arxiv.org/abs/2603.21852">All elementary functions from a single binary operator</a>
     * @param y
     * @since 0.20
     */
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS, value="Cannot take logarithm of zero")
    public S eml(S y) throws OverflowException {
        return exp().minus(y.ln());
    }


    /**
     * The absolute value, or modulus: the distance to zero.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Absolute_value#Complex_numbers">Wikipedia: Absolute value of complex numbers</a>
     * @since 1.1
     */
    @Override
    @NonAlgebraic
    @Formula("sqrt(x^2 + y^2)")
    public E abs() {
        return MetricSpaceElement.super.abs();
    }

    @Override
    public E distanceTo(S otherElement) {
        E norm = (
            (real.minus(otherElement.real)).sqr()
                .plus(
                    (imaginary.minus(otherElement.imaginary)).sqr()));
        return norm.sqrt();
    }

}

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
package org.meeuw.math.numbers;

import java.math.BigDecimal;
import java.util.function.Supplier;

import org.meeuw.math.Formula;
import org.meeuw.math.exceptions.OperationException;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.math.Symbol;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

/**
 * Operations on numbers, and how uncertainties propagate through them. The {@link Formula formulas} of that are written
 * with {@code a} and {@code b} for what is operated on, {@code c} for the result, {@code Δa} for the uncertainty in
 * {@code a}, and {@code δa} for its fractional uncertainty. They leave out what is done to not divide by zero or to not
 * get less than the rounding uncertainty: the formulas hold if {@code a} and the uncertainties are positive and not
 * too small.
 *
 * @author Michiel Meeuwissen
 * @see <a href="https://en.wikipedia.org/wiki/Propagation_of_uncertainty#Example_formulae">Propagation of uncertainty, example formulae</a>
 * @since 0.4
 */
public interface UncertaintyNumberOperations<N extends Number> extends NumberOperations<N> {


    @SuppressWarnings("unchecked")
    static <N extends Number> UncertaintyNumberOperations<N> of(N n) {
        if (n instanceof BigDecimal) {
            return (UncertaintyNumberOperations<N>) BigDecimalOperations.INSTANCE;
        } else if (n instanceof Double) {
            return (UncertaintyNumberOperations<N>) DoubleOperations.INSTANCE;
        } else {
            throw new UnsupportedOperationException();
        }
    }


    /**
     * The uncertainty propagation for multiplication (and division).
     *
     * @param newValue the product (or quotient)
     * @param fractionUncertainty1 the {@link #getFractionalUncertainty(Number, Number) fractional uncertainty} of the
     *                             first operand
     * @param fractionalUncertainty2 the fractional uncertainty of the second operand
     */
    @Formula("abs(c) * sqrt(δa^2 + δb^2)")
    default N multiplicationUncertainty(
        @Symbol("c") N newValue,
        @Symbol("δa") N fractionUncertainty1,
        @Symbol("δb") N fractionalUncertainty2) {
        return withUncertaintyContext(
            () -> multiply(
                abs(newValue),
                sqrt(
                    add(
                        sqr(fractionUncertainty1),
                        sqr(fractionalUncertainty2)
                    )
                ).getValue()
            )
        );
    }

    /**
     * The uncertainty propagation for addition (and subtraction)
     */
    @Formula("sqrt(Δa^2 + Δb^2)")
    default N additionUncertainty(@Symbol("Δa") N uncertainty1, @Symbol("Δb") N uncertainty2) {
        return withUncertaintyContext(
            () -> sqrt(
                add(sqr(uncertainty1), sqr(uncertainty2))
            ).getValue()
        );
    }

    N roundingUncertainty(N n);


    /**
     * The uncertainty propagation for exponentiation, {@code c = a^b}.
     */
    @Formula("abs(c) * sqrt((b * Δa / a)^2 + (ln(a) * Δb)^2)")
    default N powerUncertainty(
        @Symbol("a") final N base,
        @Symbol("Δa") final N baseUncertainty,
        @Symbol("b") final N exponent,
        @Symbol("Δb") final N exponentUncertainty,
        @Symbol("c") final N result){
        //
        if (isZero(base) && isZero(baseUncertainty)) {
            return base;
        }
        final N fbase = max(base, roundingUncertainty(base));
        return withUncertaintyContext(
            () -> multiply(
                abs(result),
                sqrt(
                    add(
                        sqr(divide(multiply(exponent, baseUncertainty), fbase).getValue()),
                        sqr(multiply(ln(fbase).getValue(), exponentUncertainty))
                    )
                ).getValue()
            )
        );
    }

    /**
     * The uncertainty propagation for the natural logarithm.
     */
    @Formula("Δa / abs(a)")
    default N lnUncertainty(
        @Symbol("a") final N argument,
        @Symbol("Δa") final N argumentUncertainty
    ) {
        return withUncertaintyContext(() -> divide(argumentUncertainty, abs(max(argument, roundingUncertainty(argument)))).getValue());
    }

    /**
     * The uncertainty propagation for the exponential function, {@code c = exp(a)}.
     */
    @Formula("abs(c) * Δa")
    default N expUncertainty(
        @Symbol("a") final N argument,
        @Symbol("Δa") final N argumentUncertainty,
        @Symbol("c") final N result
    ) {
        return withUncertaintyContext(() ->
            max(roundingUncertainty(result),
                multiply(abs(result),argumentUncertainty)
            )
        );
    }

    UncertainNumber<N> sin(N n, N dN);

    UncertainNumber<N> asin(N n, N dn);

    UncertainNumber<N> cos(N n, N dn);

    UncertainNumber<N> acos(N n, N dn);

    UncertainNumber<N> tan(N n, N dn);

    UncertainNumber<N> atan2(N y, N dy, N x, N dx);

    /**
     * Checks that the argument of the arcsine or the arccosine is from -1 to 1.
     *
     * @throws OperationException if it is not
     * @since 1.1
     */
    default void inDomain(N argument, BasicAlgebraicUnaryOperator operator) {
        if (isNaN(argument) || gt(abs(argument), fromString("1"))) {
            throw new OperationException("Not from -1 to 1", operator.stringify(String.valueOf(argument)));
        }
    }

    /**
     * Runs some code in a context for calculating uncertainties.
     * <p>
     * This currently makes only sense when using {@link BigDecimal}. Uncertainties themselves need not be very precise. Naturally the mentioned context is a {@link java.math.MathContext}
     */
    default <X> X withUncertaintyContext(Supplier<X> supplier) {
        return supplier.get();
    }

}

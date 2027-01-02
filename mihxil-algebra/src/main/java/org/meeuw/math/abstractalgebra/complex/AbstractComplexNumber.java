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

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;

import org.meeuw.math.Symbol;
import org.meeuw.math.WithDoubleOperations;
import org.meeuw.math.WithScalarOperations;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.numbers.SizeableScalar;
import org.meeuw.math.uncertainnumbers.Uncertain;
import org.meeuw.math.validation.NotZero;

/**
 * An abstract implementation of a complex number. I.e. a pair of 2 {@link ScalarFieldElement numbers}, a {@link #getReal() real} and an {@link #getImaginary() imaginary} part

 * @author Michiel Meeuwissen
 * @since 0.4
 * @param <S> Self reference
 * @param <E> type of real and imaginary part
 * @see AbstractComplexNumbers
 */
@Getter
public abstract class AbstractComplexNumber<
    S extends AbstractComplexNumber<S, E, ES, C>,
    E extends ScalarFieldElement<E, C>,
    ES extends ScalarField<E, C>,
    C extends CompleteScalarFieldElement<C>
    >
    implements
    FieldElement<S>,
    WithScalarOperations<S, E>,
    WithDoubleOperations<S>,
    Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    @Symbol("x")
    final E real;

    @Symbol("y")
    final E imaginary;


    public AbstractComplexNumber(E real, E imaginary) {
        this.real = real;
        this.imaginary = imaginary;
    }

    abstract S _of(E real, E imaginary);

    /**
     * The complex conjugate: {@code x - y i}, of {@code x + y i}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Complex_conjugate">Wikipedia: Complex conjugate</a>
     * @since 1.1
     */
    public S conjugate() {
        return _of(real, imaginary.negation());
    }

    @Override
    public S times(S multiplier) {
        return _of(
            this.real.times(multiplier.real)
                .minus(
                    this.imaginary.times(multiplier.imaginary)
                ),
            this.real.times(multiplier.imaginary).plus(this.imaginary.times(multiplier.real)));
    }

    @Override
    public S times(E multiplier) {
        return _of(this.real.times(multiplier), this.imaginary.times(multiplier));
    }

    @Override
    public S dividedBy(E divisor) {
        return _of(
            this.real.dividedBy(divisor),
            this.imaginary.dividedBy(divisor)
        );
    }

    @Override
    public S reciprocal() {
        E denominator = this.real.sqr().plus(this.imaginary.sqr());
        if (denominator.isExactlyZero()) {
            throw new DivisionByZeroException("Denominator was 0", "reciprocal(" + this + ")");
        }
        return _of(
            this.real.dividedBy(denominator),
            this.imaginary.negation().dividedBy(denominator)
        );
    }

    @Override
    public S plus(S summand) {
        return _of(
            this.real.plus(summand.real),
            this.imaginary.plus(summand.imaginary)
        );
    }

    @Override
    public S negation() {
        return _of(
            this.real.negation(),
            this.imaginary.negation()
        );
    }

    @Override
    public S dividedBy(@NotZero BigInteger divisor) {
        return _of(real.dividedBy(divisor), imaginary.dividedBy(divisor));
    }

    @Override
    public S dividedBy(@NotZero long divisor) {
        return _of(real.dividedBy(divisor), imaginary.dividedBy(divisor));
    }



    @Override
    public S times(long multiplier) {
        return _of(real.times(multiplier), imaginary.times(multiplier));
    }

    @Override
    public S times(BigInteger multiplier) {
        return _of(real.times(multiplier), imaginary.times(multiplier));
    }

    @Override
    public S times(double multiplier) {
        return _of(real.times(multiplier), imaginary.times(multiplier));
    }




    @SuppressWarnings("rawtypes")
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        AbstractComplexNumber<?, ?, ?, ?> that = (AbstractComplexNumber) o;
        return real.equals(that.real) && imaginary.equals(that.imaginary);
    }

    @Override
    public boolean eq(S o) {
        return real.eq(o.real) && imaginary.eq(o.imaginary);
    }

    @Override
    public int hashCode() {
        int result = real.hashCode();
        result = 31 * result + imaginary.hashCode();
        return result;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        String realString = part(real);
        boolean hasReal = ! "0".equals(realString);
        if (hasReal) {
            result.append(realString);
        }
        final E imAbs = imaginary.abs();
        String imString = part(imAbs);
        boolean hasImaginary =  ! "0".equals(imString);
        if (hasImaginary) {
            if (hasReal) {
                result.append(' ');
            }
            if (imaginary.isNegative()) {
                result.append('-');
            } else {
                if (hasReal) {
                    result.append('+');
                }
            }
            if (hasReal) {
                result.append(' ');
            }

            if (! imAbs.isOne()) {
                // a sum, like 1 + √2, in brackets, and something written with a minus sign, though positive, too
                if (imString.contains(" + ") || imString.contains(" - ") || imString.startsWith("-")) {
                    result.append('(').append(imString).append(')');
                } else {
                    result.append(imString);
                }
            }
            result.append("i");
        }
        if (result.isEmpty()) {
            result.append("0");
        }
        return result.toString();
    }

    /**
     * A part as a string: if it is an integer exactly, as one, like {@code 6000001}, not in scientific notation, like
     * {@code 6.000001·10⁶}, which would suggest that it is not exact. Only if it is written in scientific notation, as
     * its value as a decimal, which is calculated for that, can take long, like that of an algebraic number of a high
     * degree.
     */
    private static String part(Object part) {
        String string = part.toString();
        if (!string.contains("·10")) {
            return string;
        }
        if (part instanceof SizeableScalar<?, ?> scalar && !(part instanceof Uncertain uncertain && !uncertain.isExact())) {
            try {
                BigDecimal value = scalar.bigDecimalValue();
                if (value.signum() == 0 || value.stripTrailingZeros().scale() <= 0) {
                    return value.toBigInteger().toString();
                }
            } catch (ArithmeticException | NumberFormatException e) {
                // not a finite number
            }
        }
        return string;
    }

}

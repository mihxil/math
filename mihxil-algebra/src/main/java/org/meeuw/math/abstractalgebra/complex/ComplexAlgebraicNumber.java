/*
 *  Copyright 2026 Michiel Meeuwissen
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

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.ExactRootElement;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.exceptions.IllegalSqrtException;

/**
 * An algebraic number {@code a + b i}, an element of {@link ComplexAlgebraicNumbers ℚ̄}, with
 * {@link AlgebraicNumber real algebraic numbers} {@code a} and {@code b}.
 *
 * @since 1.1
 */
public class ComplexAlgebraicNumber extends AbstractComplexNumber<ComplexAlgebraicNumber, AlgebraicNumber, RealAlgebraicNumbers, BigDecimalElement>
    implements ExactRootElement<ComplexAlgebraicNumber> {

    public static ComplexAlgebraicNumber of(AlgebraicNumber real, AlgebraicNumber imaginary) {
        return new ComplexAlgebraicNumber(real, imaginary);
    }

    public static ComplexAlgebraicNumber of(RationalNumber real) {
        return new ComplexAlgebraicNumber(RealAlgebraicNumbers.INSTANCE.of(real), RealAlgebraicNumbers.INSTANCE.zero());
    }

    public ComplexAlgebraicNumber(AlgebraicNumber real, AlgebraicNumber imaginary) {
        super(real, imaginary);
    }

    @Override
    public @NonNull ComplexAlgebraicNumbers getStructure() {
        return ComplexAlgebraicNumbers.INSTANCE;
    }

    @Override
    ComplexAlgebraicNumber _of(AlgebraicNumber real, AlgebraicNumber imaginary) {
        return new ComplexAlgebraicNumber(real, imaginary);
    }

    /**
     * Whether it is a rational number.
     */
    public boolean isRational() {
        return imaginary.isZero() && real.isRational();
    }

    /**
     * The {@link #exactSqrt() principal square root}.
     */
    public ComplexAlgebraicNumber sqrt() {
        return exactSqrt();
    }

    /**
     * The principal square root, exactly: the one with a positive real part, or, if that is zero, a non-negative
     * imaginary part. Of {@code a + b i} it is {@code p + q i}, with {@code p = √((r + a) / 2)}, and
     * {@code q = ±√((r - a) / 2)}, with the sign of {@code b}, for {@code r = √(a² + b²)}, its absolute value.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Square_root#Algebraic_formula">Wikipedia: Square root, Algebraic
     * formula</a>
     */
    @Override
    public ComplexAlgebraicNumber exactSqrt() {
        if (imaginary.isZero()) {
            return real.signum() >= 0 ? _of(real.squareRoot(), imaginary) : _of(RealAlgebraicNumbers.INSTANCE.zero(), real.negation().squareRoot());
        }
        AlgebraicNumber r = real.times(real).plus(imaginary.times(imaginary)).squareRoot();
        AlgebraicNumber p = r.plus(real).dividedBy(2).squareRoot();
        AlgebraicNumber q = r.minus(real).dividedBy(2).squareRoot();
        return _of(p, imaginary.signum() < 0 ? q.negation() : q);
    }

    /**
     * The principal {@code n}-th root, exactly: the {@link #exactSqrt() square root}, and other roots of non-negative
     * real numbers, which are their {@link AlgebraicNumber#realRoot(int) real root}, like {@code ∛2}.
     *
     * @throws IllegalSqrtException for other roots of negative, or not real, numbers: their principal roots, like
     *         {@code ∛-8 = 1 + √3 i}, are not calculated (yet)
     * @since 1.1
     */
    @Override
    public ComplexAlgebraicNumber exactRoot(int n) {
        if (n == 2) {
            return exactSqrt();
        }
        if (imaginary.isZero() && real.signum() >= 0) {
            return _of(real.realRoot(n), imaginary);
        }
        throw new IllegalSqrtException("The principal root " + n + " of a negative or complex number is not supported", this.toString());
    }
}

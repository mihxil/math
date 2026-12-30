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

import java.util.NavigableSet;
import java.util.Optional;
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.Example;
import org.meeuw.math.Singleton;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.streams.StreamUtils;
import org.meeuw.math.text.JavadocLinks;

import static org.meeuw.math.CollectionUtils.navigableSet;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.SQRT;

/**
 * The field {@code ℚ̄} of the algebraic numbers: the complex numbers {@code a + b i} of which {@code a} and {@code b}
 * are {@link RealAlgebraicNumbers real algebraic numbers}, which are the roots of polynomials with rational
 * coefficients. Calculations are exact, also of {@link ComplexAlgebraicNumber#exactSqrt() square roots}, which are in
 * it too, so {@code sqrt(-4)} is {@code 2 i}, and {@code √2 √8} is {@code 4}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Algebraic_number">Wikipedia: Algebraic number</a>
 * @see <a href="https://en.wikipedia.org/wiki/Algebraic_closure">Wikipedia: Algebraic closure</a>
 * @since 1.1
 */
@Example(Field.class)
@Singleton
public class ComplexAlgebraicNumbers extends AbstractComplexNumbers<ComplexAlgebraicNumber, AlgebraicNumber, RealAlgebraicNumbers, BigDecimalElement>
    implements Field<ComplexAlgebraicNumber>, Streamable<ComplexAlgebraicNumber> {

    public static final ComplexAlgebraicNumbers INSTANCE = new ComplexAlgebraicNumbers();

    static final NavigableSet<AlgebraicUnaryOperator> UNARY_OPERATORS = navigableSet(Field.UNARY_OPERATORS, SQRT);

    private ComplexAlgebraicNumbers() {
        super(ComplexAlgebraicNumber.class, RealAlgebraicNumbers.INSTANCE);
    }

    /**
     * All of them: the pairs of {@link RealAlgebraicNumbers#stream() real algebraic numbers}, diagonally.
     */
    @Override
    public Stream<ComplexAlgebraicNumber> stream() {
        return StreamUtils.diagonalStream(
            RealAlgebraicNumbers.INSTANCE::stream,
            RealAlgebraicNumbers.INSTANCE::stream,
            this::of
        );
    }

    @Override
    ComplexAlgebraicNumber of(AlgebraicNumber real, AlgebraicNumber imaginary) {
        return new ComplexAlgebraicNumber(real, imaginary);
    }

    /**
     * Besides those of every field, the {@link ComplexAlgebraicNumber#exactSqrt() square root}.
     */
    @Override
    public NavigableSet<AlgebraicUnaryOperator> getSupportedUnaryOperators() {
        return UNARY_OPERATORS;
    }

    @Override
    public String toString() {
        return "ℚ̄";
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The field of the algebraic numbers: the complex numbers a + bi, with real algebraic numbers for a and b, the roots of polynomials with rational coefficients. Calculations are exact, also of square roots.",
            JavadocLinks.of(ComplexAlgebraicNumbers.class)));
    }

    @Override
    public @NonNull Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }
}

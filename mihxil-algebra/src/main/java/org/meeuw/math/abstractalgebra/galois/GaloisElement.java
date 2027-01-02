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
package org.meeuw.math.abstractalgebra.galois;

import java.io.Serial;
import java.math.BigInteger;
import java.util.Arrays;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.FieldElement;
import org.meeuw.math.exceptions.DivisionByZeroException;
import org.meeuw.math.exceptions.NotCombinableException;

/**
 * An element of a {@link GaloisField}: a polynomial in α of degree less than {@code n}, with coefficients modulo
 * {@code p}.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 */
public class GaloisElement
    implements
    FieldElement<GaloisElement> {

    @Serial
    private static final long serialVersionUID = 0L;

    private final GaloisField structure;

    /**
     * The coefficients, the constant term first, all in [0, p).
     */
    private final int[] coefficients;

    GaloisElement(GaloisField structure, int[] coefficients) {
        this.structure = structure;
        this.coefficients = coefficients;
    }

    @Override
    public @NonNull GaloisField getStructure() {
        return structure;
    }

    /**
     * The coefficients of this element as a polynomial in α.
     *
     * @return the coefficients, the constant term first
     * @since 1.1
     */
    public int[] getCoefficients() {
        return coefficients.clone();
    }

    /**
     * The number of this element: its coefficients as the digits of a number in base {@code p}.
     *
     * @return a number from 0 to {@code q - 1}
     * @see GaloisField#element(long)
     * @since 1.1
     */
    public long getIndex() {
        long result = 0;
        for (int i = coefficients.length - 1; i >= 0; i--) {
            result = result * structure.p + coefficients[i];
        }
        return result;
    }

    @Override
    public GaloisElement plus(GaloisElement summand) {
        check(summand);
        int[] result = new int[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = (coefficients[i] + summand.coefficients[i]) % structure.p;
        }
        return new GaloisElement(structure, result);
    }

    @Override
    public GaloisElement negation() {
        int[] result = new int[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = (structure.p - coefficients[i]) % structure.p;
        }
        return new GaloisElement(structure, result);
    }

    @Override
    public GaloisElement times(GaloisElement multiplier) {
        check(multiplier);
        return new GaloisElement(structure, structure.multiply(coefficients, multiplier.coefficients));
    }

    /**
     * The reciprocal: the inverse of the polynomial in α modulo the modulus, by the extended Euclidean algorithm.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Extended_Euclidean_algorithm#Simple_algebraic_field_extensions">Wikipedia:
     * Extended Euclidean algorithm, Simple algebraic field extensions</a>
     */
    @Override
    public GaloisElement reciprocal() {
        if (isZero()) {
            throw new DivisionByZeroException("reciprocal of 0", "reciprocal(0)");
        }
        return new GaloisElement(structure, structure.inverse(coefficients));
    }

    /**
     * Multiplies by the multiplier as an element of the field, i.e. modulo {@code p}.
     */
    @Override
    public GaloisElement times(BigInteger multiplier) {
        return scaled(multiplier.mod(BigInteger.valueOf(structure.p)).intValue());
    }

    @Override
    public GaloisElement times(long multiplier) {
        return scaled((int) Math.floorMod(multiplier, (long) structure.p));
    }

    /**
     * Divides by the divisor as an element of the field, i.e. modulo {@code p}.
     *
     * @throws DivisionByZeroException if {@code p} divides the divisor
     */
    @Override
    public GaloisElement dividedBy(BigInteger divisor) {
        return dividedByScalar(divisor.mod(BigInteger.valueOf(structure.p)).intValue());
    }

    @Override
    public GaloisElement dividedBy(long divisor) {
        return dividedByScalar((int) Math.floorMod(divisor, (long) structure.p));
    }

    private GaloisElement dividedByScalar(int divisor) {
        if (divisor == 0) {
            throw new DivisionByZeroException(this + " / 0 (mod " + structure.p + ")", "dividedBy(0)");
        }
        return scaled((int) IntegerUtils.modPow(divisor, structure.p - 2, structure.p));
    }

    private GaloisElement scaled(int factor) {
        int[] result = new int[coefficients.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = (int) ((long) coefficients[i] * factor % structure.p);
        }
        return new GaloisElement(structure, result);
    }

    private void check(GaloisElement other) {
        if (other.structure != structure) {
            throw new NotCombinableException(structure + " and " + other.structure + " are different fields");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GaloisElement other)) {
            return false;
        }
        return structure == other.structure && Arrays.equals(coefficients, other.coefficients);
    }

    @Override
    public int hashCode() {
        return 31 * structure.hashCode() + Arrays.hashCode(coefficients);
    }

    /**
     * As a polynomial in α, the highest power first, like {@code α² + 2α + 1}.
     */
    @Override
    public String toString() {
        return GaloisField.polynomial(coefficients, GaloisField.ALPHA);
    }
}

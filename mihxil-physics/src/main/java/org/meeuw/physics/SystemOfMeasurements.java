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
package org.meeuw.physics;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ReflectionUtils;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIDimension;

/**
 * There are different 'systems of measurements' in use. E.g. {@link SI}  and {@link Planck}.
 * <p>
 *
 * @author Michiel Meeuwissen
 * @since 0.6
 */
public interface SystemOfMeasurements<D extends Dimension> {

    @NonNull
    Unit<D> forDimension(D dimension);

    Class<D> getDimensionType();

    /**
     * Returns in this system of measurements the preferred units for the given dimensional analysis. This may not
     * always be unique.
     */
    @NonNull
    default Units forDimensions(DimensionalAnalysis<D> dimensionalAnalysis) {
        if (dimensionalAnalysis.getDimensionType() != null &&
            !getDimensionType().equals(dimensionalAnalysis.getDimensionType())) {
            throw new DimensionsMismatchException(
                "Cannot convert " + dimensionalAnalysis.getDimensionType().getSimpleName() +
                    " dimensions to " + getDimensionType().getSimpleName() + " units");
        }
        List<? extends BaseUnit<D>> baseUnits = getBaseUnits();
        if (baseUnits.size() == SIDimension.values().length &&
            !baseUnits.isEmpty() &&
            !(baseUnits.get(0).getDimension() instanceof SIDimension)) {
            return forPhysicalDimensions(dimensionalAnalysis.getPhysicalDimensions());
        }
        UnitExponent<?>[] unitExponents = dimensionalAnalysis.stream()
            .filter(dimensionExponent -> dimensionExponent.getExponent() != 0)
            .map(dimensionExponent -> dimensionExponent.toUnitExponent(this))
            .toArray(UnitExponent<?>[]::new);
        final RealNumber siFactor = Arrays.stream(unitExponents)
            .map(UnitExponent::getSIFactor)
            .reduce(RealField.INSTANCE.one(), RealNumber::times);
        return new CompositeUnits(siFactor, unitExponents);
    }

    /**
     * Converts canonical physical dimensions to this system's units. A system
     * with seven base units may choose any invertible basis of the physical
     * dimension space.
     */
    @SuppressWarnings("unchecked")
    default Units forPhysicalDimensions(DimensionalAnalysis<SIDimension> dimensionalAnalysis) {
        List<? extends BaseUnit<D>> baseUnits = getBaseUnits();
        if (baseUnits.size() != SIDimension.values().length) {
            if (getDimensionType() != SIDimension.class) {
                throw new DimensionsMismatchException(
                    "Cannot represent physical dimensions in " + getClass().getSimpleName());
            }
            return forDimensions((DimensionalAnalysis<D>) dimensionalAnalysis);
        }

        int[][] basis = new int[SIDimension.values().length][baseUnits.size()];
        for (int column = 0; column < baseUnits.size(); column++) {
            int[] vector = baseUnits.get(column).getPhysicalDimensions().getExponents();
            for (int row = 0; row < basis.length; row++) {
                basis[row][column] = vector[row];
            }
        }
        int[] exponents = solveBasis(basis, dimensionalAnalysis.getPhysicalDimensions().getExponents());
        List<UnitExponent<?>> nonZero = new ArrayList<>();
        for (int i = 0; i < baseUnits.size(); i++) {
            if (exponents[i] != 0) {
                nonZero.add(UnitExponent.of(baseUnits.get(i), exponents[i]));
            }
        }
        UnitExponent<?>[] unitExponents = nonZero.toArray(new UnitExponent<?>[0]);
        RealNumber siFactor = Arrays.stream(unitExponents)
            .map(UnitExponent::getSIFactor)
            .reduce(RealField.INSTANCE.one(), RealNumber::times);
        return new CompositeUnits(siFactor, unitExponents);
    }

    private static int[] solveBasis(int[][] basis, int[] target) {
        int n = target.length;
        Fraction[][] matrix = new Fraction[n][n + 1];
        for (int row = 0; row < n; row++) {
            for (int column = 0; column < n; column++) {
                matrix[row][column] = new Fraction(basis[row][column], 1);
            }
            matrix[row][n] = new Fraction(target[row], 1);
        }
        for (int column = 0; column < n; column++) {
            int pivot = column;
            while (pivot < n && matrix[pivot][column].isZero()) {
                pivot++;
            }
            if (pivot == n) {
                throw new DimensionsMismatchException("Measurement-system basis is not independent");
            }
            Fraction[] row = matrix[column];
            matrix[column] = matrix[pivot];
            matrix[pivot] = row;
            Fraction divisor = matrix[column][column];
            for (int j = column; j <= n; j++) {
                matrix[column][j] = matrix[column][j].dividedBy(divisor);
            }
            for (int i = 0; i < n; i++) {
                if (i == column) {
                    continue;
                }
                Fraction factor = matrix[i][column];
                for (int j = column; j <= n; j++) {
                    matrix[i][j] = matrix[i][j].minus(factor.times(matrix[column][j]));
                }
            }
        }
        int[] result = new int[n];
        for (int i = 0; i < n; i++) {
            result[i] = matrix[i][n].intValueExact();
        }
        return result;
    }

    final class Fraction {
        private final long numerator;
        private final long denominator;

        Fraction(long numerator, long denominator) {
            if (denominator == 0) {
                throw new ArithmeticException("zero denominator");
            }
            long gcd = gcd(Math.abs(numerator), Math.abs(denominator));
            if (denominator < 0) {
                gcd = -gcd;
            }
            this.numerator = numerator / gcd;
            this.denominator = denominator / gcd;
        }

        boolean isZero() {
            return numerator == 0;
        }

        Fraction times(Fraction other) {
            return new Fraction(numerator * other.numerator, denominator * other.denominator);
        }

        Fraction dividedBy(Fraction other) {
            return new Fraction(numerator * other.denominator, denominator * other.numerator);
        }

        Fraction minus(Fraction other) {
            return new Fraction(
                numerator * other.denominator - other.numerator * denominator,
                denominator * other.denominator
            );
        }

        int intValueExact() {
            if (denominator != 1 || numerator < Integer.MIN_VALUE || numerator > Integer.MAX_VALUE) {
                throw new DimensionsMismatchException("Dimensions are not representable by integral base-unit exponents");
            }
            return (int) numerator;
        }

        private static long gcd(long a, long b) {
            while (b != 0) {
                long remainder = a % b;
                a = b;
                b = remainder;
            }
            return a == 0 ? 1 : a;
        }
    }

    default Units forQuantity(Quantity quantity) {
        for (Units unit : getUnits()) {
            if (unit.getQuantities().contains(quantity)) {
                return unit;
            }
        }
        return forPhysicalDimensions(quantity.getDimensionalAnalysis());
    }


    default List<? extends BaseUnit<D>> getBaseUnits() {
        List<BaseUnit<D>> result = new ArrayList<>();
        ReflectionUtils.forConstants(this.getClass(), BaseUnit.class, result::add);
        return Collections.unmodifiableList(result);
    }

    default List<Units> getUnits()  {
        final List<Units> result = new ArrayList<>(getBaseUnits());
        ReflectionUtils.forConstants(this.getClass(), Units.class, result::add);
        return Collections.unmodifiableList(result);
    }

    default Units forDimensions(DimensionExponent<D>... dimensions) {
        return forDimensions(DimensionalAnalysis.of(dimensions));
    }

    default Units unitsOf(String s) {
        for (Units u : getUnits()) {
            if (s.equals(u.toString())) {
                return u;
            }
        }
        throw new IllegalArgumentException(String.format("No units %s found in %s", s, getClass()));
    }
}

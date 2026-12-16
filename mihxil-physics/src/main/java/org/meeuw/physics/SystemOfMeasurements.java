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
import java.util.stream.Collectors;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.configuration.ReflectionUtils;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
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

    /**
     * A short, human readable name of this system. Defaults to the simple name of the class.
     * @since 1.0
     */
    default String getName() {
        return getClass().getSimpleName();
    }

    /**
     * A one or two sentence description of this system, or {@code null} if there is none.
     * @since 1.0
     */
    default String getDescription() {
        return null;
    }

    /**
     * The numerals that were used together with the units of this system, if those are not the usual ones.
     *
     * @since 1.1
     */
    default Optional<Numerals> getNumerals() {
        return Optional.empty();
    }

    /**
     * Writes a value in the {@link #getNumerals() numerals} of this system, followed by its units (as they are, so this doesn't
     * convert). The exponents of the units are written as usual.
     *
     * @return empty if this system has no numerals of its own
     * @since 1.1
     */
    default Optional<String> formatInNumerals(PhysicalNumber number) {
        return getNumerals().map(numerals -> (numerals.format(number) + " " + number.getUnits()).trim());
    }

    /**
     * Other names with which units of this system can be parsed, besides their symbols. E.g. because a symbol is hard to type.
     *
     * @since 1.1
     */
    default Map<String, Units> getAliases() {
        return Map.of();
    }

    /**
     * The (context sensitive) unit preferences of this system, if it has any. See {@link PhysicalNumber#toPreferredUnits()}.
     * @since 1.0
     */
    default Optional<UnitPreferences> getPreferences() {
        return Optional.empty();
    }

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
            .filter(dimensionExponent -> !dimensionExponent.getExponent().isZero())
            .map(dimensionExponent -> dimensionExponent.toUnitExponent(this))
            .toArray(UnitExponent<?>[]::new);
        return new CompositeUnits(siFactor(unitExponents), unitExponents);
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
                throw new DimensionRankException(
                    getClass().getSimpleName() + " has " + baseUnits.size() + " base units, which cannot span all " +
                        SIDimension.values().length + " physical dimensions");
            }
            return forDimensions((DimensionalAnalysis<D>) dimensionalAnalysis);
        }

        Fraction[][] basis = new Fraction[SIDimension.values().length][baseUnits.size()];
        for (int column = 0; column < baseUnits.size(); column++) {
            Fraction[] vector = baseUnits.get(column).getPhysicalDimensions().getExponents();
            for (int row = 0; row < basis.length; row++) {
                basis[row][column] = vector[row];
            }
        }
        Fraction[] exponents = solveBasis(basis, dimensionalAnalysis.getPhysicalDimensions().getExponents());
        List<UnitExponent<?>> nonZero = new ArrayList<>();
        for (int i = 0; i < baseUnits.size(); i++) {
            if (!exponents[i].isZero()) {
                nonZero.add(UnitExponent.of(baseUnits.get(i), exponents[i]));
            }
        }
        UnitExponent<?>[] unitExponents = nonZero.toArray(new UnitExponent<?>[0]);
        return new CompositeUnits(siFactor(unitExponents), unitExponents);
    }

    /**
     * The product of the SI factors. In systems based on constants these can be extremely large and small, so large and small
     * ones are alternated, to avoid that an intermediate result overflows (or underflows) while the product itself would not.
     */
    private static RealNumber siFactor(UnitExponent<?>[] unitExponents) {
        Deque<RealNumber> factors = Arrays.stream(unitExponents)
            .map(UnitExponent::getSIFactor)
            .sorted(Comparator.comparingDouble(RealNumber::doubleValue))
            .collect(Collectors.toCollection(ArrayDeque::new));
        RealNumber result = RealField.INSTANCE.one();
        while (!factors.isEmpty()) {
            result = result.times(result.doubleValue() > 1 ? factors.pollFirst() : factors.pollLast());
        }
        return result;
    }

    private static Fraction[] solveBasis(Fraction[][] basis, Fraction[] target) {
        int n = target.length;
        Fraction[][] matrix = new Fraction[n][n + 1];
        for (int row = 0; row < n; row++) {
            System.arraycopy(basis[row], 0, matrix[row], 0, n);
            matrix[row][n] = target[row];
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
        Fraction[] result = new Fraction[n];
        for (int i = 0; i < n; i++) {
            result[i] = matrix[i][n];
        }
        return result;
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

    @SuppressWarnings("unchecked")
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

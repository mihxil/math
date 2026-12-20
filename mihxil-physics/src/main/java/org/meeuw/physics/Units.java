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

import java.util.List;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.abstractalgebra.MultiplicativeGroupElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;

import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;

import org.meeuw.physics.si.SIDimension;

/**
 * The representation of the physical units of a value.
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public interface Units extends
    Iterable<UnitExponent<?>>,
    MultiplicativeGroupElement<Units> {

    Units DIMENSIONLESS = of(exactly(1));


    default String name() {
        return null;
    }

    /**
     * The physical units form a {@link org.meeuw.math.abstractalgebra.MultiplicativeGroup}, implemented by {@link UnitsGroup}.
     */
    @Override
    default @NonNull UnitsGroup getStructure() {
        return UnitsGroup.INSTANCE;
    }

    static CompositeUnits of(RealNumber siFactor, Unit<?>... units) {
        return new CompositeUnits(siFactor, units);
    }

    static CompositeUnits of(Unit<?>... units) {
        RealNumber factor = RealField.INSTANCE.one();
        for (Unit<?> u : units) {
            factor = factor.times(u.getSIFactor());
        }
        return new CompositeUnits(factor, units);
    }

    DimensionalAnalysis<?> getDimensions();

    default DimensionalAnalysis<SIDimension> getPhysicalDimensions() {
        return getDimensions().getPhysicalDimensions();
    }


    /**
     * A description for this {@link Units}
     *
     * @return A description (with {@link Description#links() links} to more information, if known) or {@code null} (which would be common for composite units)
     */
    default @Nullable Description getDescription() {
        return null;
    }
    /**
     * Returns a constant representing a 0 with this units.
     */
    default PhysicalConstant zero() {
        return new PhysicalConstant("0", 0, this, "zero " + this);
    }

    default Units per(Units units) {
        return dividedBy(units);
    }

    @Override
    Units times(Units multiplier);

    @Override
    default Units dividedBy(Units divisor) {
        return times(divisor.reciprocal());
    }

    @Override
    Units reciprocal();

    RealNumber getSIFactor();

    /**
     * The offset of these units with respect to the SI units, for affine units like degrees Celsius or Fahrenheit.
     * A value {@code v} in these units corresponds to {@code v * getSIFactor() + getSIOffset()} in SI.
     * <p>
     * Only a single unit (not a product or power) can have a non-zero offset.
     *
     * @since 1.0
     */
    default RealNumber getSIOffset() {
        return RealField.INSTANCE.zero();
    }

    /**
     * Converts a value expressed in these units to a value expressed in the given target units, taking
     * {@link #getSIOffset() offsets} into account.
     *
     * @since 1.0
     */
    default RealNumber convert(RealNumber value, Units target, ReducedDimension.Convention reducedTarget) {
        RealNumber result = value.times(conversionFactor(target, reducedTarget));
        RealNumber offsetDifference = getSIOffset().minus(target.getSIOffset());
        if (! offsetDifference.isZero()) {
            result = result.plus(offsetDifference.dividedBy(target.getSIFactor()));
        }
        return result;
    }

    default Units withQuantity(Quantity... quantity) {
        return new CompositeUnits(
            this.getSIFactor(),
            this.getCanonicalExponents()).withQuantity(quantity);
    }

    UnitExponent<?>[] getCanonicalExponents();

    /**
     * Returns a list of known {@link Quantity quantities} associated with these {@code Units}.
     */
    List<Quantity> getQuantities();

    default Units withName(String name) {
        return new DerivedUnit<SIDimension>(this, name, null);
    }

    /**
     * Whether these units are expressed in a {@link ReducedDimension} system (like Gaussian CGS).
     */
    default boolean isReduced() {
        return getReduction() != null;
    }

    /**
     * The convention of the {@link ReducedDimension reduced} system these units are expressed in, or {@code null}
     * if they are not.
     */
    default ReducedDimension.Convention getReduction() {
        return ReducedDimension.conventionOf(getDimensions().getDimensionType());
    }

    default RealNumber conversionFactor(Units units) {
        return conversionFactor(units, null);
    }

    /**
     * @param reducedTarget the convention to use if the target is a {@link ReducedDimension reduced} system, even if it cannot tell itself (e.g. because it is dimensionless). May be {@code null}
     */
    default RealNumber conversionFactor(Units units, ReducedDimension.Convention reducedTarget) {
        RealNumber ratio = getSIFactor().dividedBy(units.getSIFactor());
        if (Units.dimensionEquals(this, units)) {
            return ratio;
        }
        RealNumber factor = ReducedDimension.reductionFactor(this, units, reducedTarget);
        if (factor == null) {
            throw new DimensionsMismatchException(this + " cannot be converted to " + units);
        }
        return ratio.times(factor);
    }

    static boolean dimensionEquals(Units u1, Units u2) {
        if (u1 == null || u2 == null) {
            return u2 == null && u1 == null;
        }
        return u1.getPhysicalDimensions().equals(u2.getPhysicalDimensions());
    }

    /**
     * Factors are the result of floating point calculations (e.g. inverting twice), so they are compared with a relative tolerance.
     */
    private static boolean approximatelyEqual(RealNumber a, RealNumber b) {
        double d1 = a.doubleValue();
        double d2 = b.doubleValue();
        if (Double.isInfinite(d1) || Double.isInfinite(d2)) {
            // the tolerance would be infinite too
            return d1 == d2;
        }
        return Math.abs(d1 - d2) <= 1e-12 * Math.max(Math.abs(d1), Math.abs(d2));
    }

    static boolean equals(Units u1, Units u2) {
        return dimensionEquals(u1, u2) &&
            approximatelyEqual(u1.getSIFactor(), u2.getSIFactor()) &&
            approximatelyEqual(u1.getSIOffset(), u2.getSIOffset());
    }

    static boolean equals(Units u1, Object o) {
        return o instanceof Units && equals(u1, (Units) o);
    }

    /**
     * Returns a new Units object suitable for the result of adding the two quantities with given units.
     *
     * @return the first parameter if it is compatible with the second parameter
     * @throws DimensionsMismatchException if the two dimensions are not {@link #dimensionEquals(Units, Units)}
     */
    static Units forAddition(Units u1, Units u2) {
        if (! dimensionEquals(u1, u2)) {
            throw new DimensionsMismatchException("Cannot add [" + (u1 == null ? "null" : u1.getDimensions()) + "] to [" + (u2 == null ? "null" : u2.getDimensions()) + "]");
        }
        return u1;
    }

    static Units forMultiplication(Units u1, Units u2) {
        Units newUnits = null;
        if (u1 != null && u2 != null) {
            newUnits = u1.times(u2);
        }
        return newUnits;
    }

    static Units forDivision(Units u1, Units u2) {
        Units newUnits = null;
        if (u1 != null && u2 != null) {
            newUnits = u1.dividedBy(u2);
        }
        return newUnits;
    }

    static Units forExponentiation(Units u, int e) {
        Units newUnits = null;
        if (u != null) {
            newUnits = u.pow(e);
        }
        return newUnits;
    }

    static Units forInversion(Units u) {
        Units newUnits = null;
        if (u != null) {
            newUnits = u.reciprocal();
        }
        return newUnits;
    }


}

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

import lombok.Getter;
import lombok.NonNull;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Supplier;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.NonAlgebraic;
import org.meeuw.math.WithUnits;
import org.meeuw.math.abstractalgebra.MultiplicativeGroupElement;
import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.exceptions.ReciprocalException;
import org.meeuw.math.numbers.Scalar;
import org.meeuw.math.numbers.SignedNumber;
import org.meeuw.math.text.FormatService;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.uncertainnumbers.*;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

/**
 * <p>
 * An uncertain number but also with {@link Units}
 *</p>
 * <p>
 * This makes it not a {@link org.meeuw.math.abstractalgebra.FieldElement}, but merely a {@link MultiplicativeGroupElement}, since you cannot add any physical number to another.
 * </p>
 * <p>
 * There are two basic implementations
 * </p>
 * <ul>
 *  <li>{@link Measurement}</li>
 *  <li>{@link PhysicalConstant}</li>
 * </ul>

 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public abstract class PhysicalNumber
    extends Number
    implements MultiplicativeGroupElement<PhysicalNumber>,
    UncertainDouble<PhysicalNumber>,
    Scalar<PhysicalNumber>,
    Comparable<PhysicalNumber>,
    SignedNumber<PhysicalNumber>,
    WithUnits,
    Supplier<RealNumber> {

    protected final Supplier<RealNumber> wrapped;

    @Getter
    protected final Units units;

    PhysicalNumber(@NonNull RealNumber wrapped, @NonNull Units units) {
        this(() -> wrapped, units);
    }

    PhysicalNumber(@NonNull Supplier<RealNumber> wrapped, @NonNull Units units) {
        this.units = units;
        this.wrapped = wrapped;
    }


    @Override
    public long longValue() {
        return get().longValue();
    }
    @Override
    public int intValue() {
        return get().intValue();
    }

    @Override
    public float floatValue() {
        return get().floatValue();
    }

    @Override
    public double doubleValue() {
        return get().doubleValue();
    }

    @Override
    public BigDecimal bigDecimalValue() {
        return get().bigDecimalValue();
    }

    @Override
    public double doubleUncertainty() {
        return get().doubleUncertainty();
    }

    @Override
    public PhysicalNumber weightedAverage(UncertainDouble<?> combinand) {
        if (combinand instanceof PhysicalNumber) {
            combinand = ((PhysicalNumber) combinand).toUnits(this.getUnits());
        }
        return copy(get().weightedAverage(combinand), units);
    }

    @Override
    public PhysicalNumber times(double multiplier) {
        return copy(get().times(multiplier), units);
    }



    @Override
    public PhysicalNumber times(PhysicalNumber multiplier) {
        return copy(
            get().times(multiplier.get()),
            Units.forMultiplication(units, multiplier.getUnits())
        );
    }

    public PhysicalNumber times(RealNumber multiplier) {
        return copy(get().times(multiplier), units);
    }

    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.NON_ALL_ELEMENTS)
    public PhysicalNumber dividedBy(PhysicalNumber  divisor) throws ReciprocalException {
        return times(divisor.reciprocal());
    }

    @Override
    public PhysicalNumber pow(int exponent) {
        return copy(
            get().pow(exponent),
            Units.forExponentiation(units, exponent));
    }

    /**
     * Units will implicitly be converted, and the resulting value will have the units of this.
     *
     * @throws DimensionsMismatchException If the summand has dimensions incompatible with the dimensions of this. (e.g. you cannot add meters to seconds).
     * @param summand the physical number to add to this one
     * @return  a new physical number which is the sum of this one and another one.
     */
    @Override
    @NonAlgebraic(reason = NonAlgebraic.Reason.MANY_ELEMENTS, value="dimensions must match")
    public PhysicalNumber plus(PhysicalNumber summand) throws DimensionsMismatchException {
        Units.forAddition(units, summand.getUnits());
        // the summand is a difference, so offsets must not be applied
        RealNumber converted = summand.get().times(summand.getUnits().conversionFactor(units));
        return copy(get().plus(converted), units);
    }

    @Override
    public PhysicalNumber reciprocal() throws ReciprocalException {
        try {
            return pow(-1);
        } catch (IllegalPowerException illegalPowerException) {
            throw new ReciprocalException(this + TextUtils.superscript(-1), illegalPowerException);
        }
    }

    /**
     * Converts this to a new physical number but represented in the given units.
     *
     * @throws DimensionsMismatchException if the target units are not compatible (have different dimensions)
     * @param target the new units
     * @return a new physical number representing the same value as this one, only in different units
     */
    public PhysicalNumber toUnits(Units target) throws DimensionsMismatchException {
        if (getUnits().equals(target)) {
            if (getUnits().toString().equals(target.toString())) {
                return this;
            }
            // equally large, but still a different unit (e.g. km and the Dutch mijl)
            if (getUnits().getSIFactor().isExact() && target.getSIFactor().isExact()) {
                return copy(get(), target);
            }
            // only equal within the uncertainty (e.g. the litre and the Babylonian sila), which then must be taken into account
        }
        return copy(getUnits().convert(get(), target, null), target);
    }

    public PhysicalNumber toUnits(Unit<?>... units) throws DimensionsMismatchException {
        return toUnits(Units.of(units));
    }

    /**
     * Converts this to the units preferred by the given {@link UnitPreferences} for the {@link Quantity quantities} of the current units.
     *
     * @param contexts the most important one first
     * @since 1.0
     */
    public PhysicalNumber toUnits(UnitPreferences preferences, UnitContext... contexts) {
        double siValue = get().doubleValue() * units.getSIFactor().doubleValue() + units.getSIOffset().doubleValue();
        Collection<Quantity> quantities = relevantQuantities();
        if (preferences.isOnlyRules()) {
            return preferences.ruleUnitFor(quantities, siValue, contexts)
                .map(this::toUnits)
                .orElseGet(() -> toUnits(preferences.getFallback()));
        }
        return toUnits(preferences.unitFor(quantities, siValue, contexts));
    }

    /**
     * Converts to the {@link UnitsConfiguration#getPreferredSystem() configured preferred system}, or returns this if there is none.
     * If that system has {@link SystemOfMeasurements#getPreferences() preferences}, these are applied for the configured
     * {@link UnitsConfiguration#getContexts() contexts}.
     *
     * @since 1.0
     */
    public PhysicalNumber toPreferredUnits() {
        UnitsConfiguration configuration = ConfigurationService.getConfigurationAspect(UnitsConfiguration.class);
        return configuration.getPreferredSystem()
            .map(system -> toUnits(system, configuration.getContexts().toArray(UnitContext[]::new)))
            .orElse(this);
    }

    /**
     * Converts to the units of the given system that fit this value best in the given contexts, according to its
     * {@link SystemOfMeasurements#getPreferences() preferences}. For dimensions without preference (or without known quantity) the
     * units of the system are used, see {@link #toUnits(SystemOfMeasurements)}.
     * Contexts for which the system has no preferences are ignored.
     *
     * @param contexts the most important one first. Use {@link UnitContext#NONE} for the preferences that don't depend on it. (Without any
     *                 argument {@link #toUnits(SystemOfMeasurements)} is called, which doesn't use preferences at all).
     * @since 1.0
     */
    public PhysicalNumber toUnits(SystemOfMeasurements<?> system, UnitContext... contexts) {
        return system.getPreferences()
            .map(preferences -> {
                try {
                    return toUnits(preferences, contexts);
                } catch (IllegalArgumentException e) {
                    return toUnits(system);
                }
            })
            .orElseGet(() -> toUnits(system));
    }

    private Collection<Quantity> relevantQuantities() {
        List<Quantity> quantities = units.getQuantities();
        if (quantities.isEmpty()) {
            quantities = Quantity.getQuantities().stream()
                .filter(q -> q.getDimensionalAnalysis().getPhysicalDimensions().equals(units.getPhysicalDimensions()))
                .toList();
        }
        if (quantities.isEmpty()) {
            throw new IllegalArgumentException("No known quantity for " + units);
        }
        return quantities;
    }


    /**
     * Converts the current physical number to a different {@link SystemOfMeasurements}.
     */
    public PhysicalNumber toUnits(SystemOfMeasurements<?> systemOfMeasurements) {
        Units target = systemOfMeasurements.forPhysicalDimensions(units.getPhysicalDimensions());
        // Units of different systems can be equal (e.g. A·s and C), but then they still must be represented in the target system
        if (getUnits().equals(target) && belongsTo(systemOfMeasurements, target)) {
            return this;
        }
        return copy(getUnits().convert(get(), target, ReducedDimension.conventionOf(systemOfMeasurements.getDimensionType())), target);
    }

    /**
     * Whether the units of this are all known in the given system, i.e. are defined by it (like the joule in SI), or occur in
     * the given target units (which may contain units that the system just borrows, like the second). Units are recognized by
     * their symbol, since units of different systems may be equal (the Dutch 'el' is a metre).
     */
    private boolean belongsTo(SystemOfMeasurements<?> system, Units target) {
        Set<String> known = new HashSet<>();
        for (Units u : system.getUnits()) {
            u.forEach(e -> known.add(e.unit.getSymbol()));
        }
        target.forEach(e -> known.add(e.unit.getSymbol()));
        for (UnitExponent<?> e : getUnits()) {
            if (!known.contains(e.unit.getSymbol())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Just adds {@link #plus(PhysicalNumber)}{@link #negation()}.
     * @see #plus(PhysicalNumber)
     * @param subtrahend to physical number to subtract from this one
     * @return the current number minus the subtrahend
     */
    @NonAlgebraic(reason = NonAlgebraic.Reason.MANY_ELEMENTS, value="dimensions must match")
    public PhysicalNumber minus(PhysicalNumber subtrahend) throws DimensionsMismatchException {
        return plus(subtrahend.negation());
    }

    @Override
    public PhysicalNumber plus(double summand) {
        return copy(get().plus(summand), units);
    }

    /**
     * Rounds the value to the given number of significant digits, unless the uncertainty already leaves fewer. The
     * result is then an exact {@link Measurement}, so that its digits are shown as they are.
     *
     * @param digits the number of significant digits. If not positive, this number is returned unchanged.
     * @return this number if it is already less precise than that (or zero, or not finite), otherwise a rounded exact measurement.
     * @since 1.1
     */
    public PhysicalNumber round(int digits) {
        double value = doubleValue();
        if (digits <= 0 || value == 0 || !Double.isFinite(value)) {
            return this;
        }
        if (doubleUncertainty() >= Math.abs(value) * Math.pow(10, 1 - digits)) {
            return this;
        }
        double rounded = new BigDecimal(value).round(new MathContext(digits, RoundingMode.HALF_EVEN)).doubleValue();
        return new Measurement(DoubleElement.exactly(rounded), units);
    }

    protected abstract PhysicalNumber copy(RealNumber wrapped, Units units);

    @Override
    public @org.checkerframework.checker.nullness.qual.NonNull PhysicalNumbers getStructure() {
        return PhysicalNumbers.INSTANCE;
    }

    @Override
    @NonAlgebraic
    public PhysicalNumber negation() {
        return times(-1);
    }

    @Override
    public int signum() {
        return get().signum();
    }

    @Override
    @NonAlgebraic
    public PhysicalNumber abs() {
        if (isPositive()) {
            return this;
        } else {
            return new Measurement(get().abs(), getUnits());
        }
    }

    @Override
    public PhysicalNumber immutableInstanceOfPrimitives(double value, double uncertainty) {
        return new Measurement(value, uncertainty, units);
    }

    @Override
    public boolean eq(PhysicalNumber of) {
        if (! Units.dimensionEquals(units, of.units) && ReducedDimension.reductionFactor(of.units, units) == null) {
            return  false;
        }
        PhysicalNumber sameUnits = of.toUnits(units);
        return get().eq(sameUnits.get(), ConfigurationService.getConfigurationAspect(UncertaintyConfiguration.class).getWidthOfConfidenceInterval());
    }

    @Override
    public boolean strictlyEquals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PhysicalNumber)) return false;
        PhysicalNumber of = (PhysicalNumber) o;
        if (! units.getPhysicalDimensions().equals(of.units.getPhysicalDimensions())) {
            return  false;
        }
        return Objects.equals(getValue(), of.getValue());
    }

    @Override
    public boolean equals(Object o) {
        if ( ConfigurationService.getConfigurationAspect(CompareConfiguration.class).isEqualsIsStrict()) {
            return strictlyEquals(o);
        } else {
            return eq((PhysicalNumber) o);
        }
    }

    @Override
    public RealNumber get() {
        return wrapped.get();
    }

    @Override
    public int hashCode() {
        return  (units != null ? units.hashCode() : 0);
    }

    @Override
    public int compareTo(@org.checkerframework.checker.nullness.qual.NonNull PhysicalNumber f) {
        if (equals(f)) {
            return 0;
        }

        return Double.compare(this.doubleValue(), f.toUnits(getUnits()).doubleValue());
    }

    /**
     * Represents the mean value in a scientific notation (using unicode characters).
     * The value of the standard deviation is used to determine how many digits can sensibly be shown.
     */
    @Override
    public String toString() {
        return FormatService.toString(this);
    }

    /**
     * Writes the value in the given numerals, followed by the units. The exponents of the units are written as usual.
     *
     * @since 1.1
     */
    public String toString(Numerals numerals) {
        return (numerals.format(this) + " " + getUnits()).trim();
    }

    @Override
    public String getUnitsAsString() {
        return FormatService.toString(units);
    }

    @Override
    public String toDebugString() {
        return toString();
    }

}


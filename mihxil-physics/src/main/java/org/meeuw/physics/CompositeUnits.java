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

import java.util.*;
import java.util.stream.Collectors;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.AbstractUncertainDouble;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.FormatService;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIDimension;

/**
 * Represents the units of a {@link AbstractUncertainDouble}.
 * <p>
 * Basically keeps track of an integer power for each of the basic {@link UnitExponent} units, plus one SI factor.
 *
 * @author Michiel Meeuwissen
 */
public class CompositeUnits implements Units  {

    @Getter
    private final RealNumber SIFactor;

    @Getter
    private final UnitExponent<?>[] exponents;

    private final List<Quantity> quantities;

    public CompositeUnits(RealNumber siFactor, Unit<?>... units) {
        this(siFactor, Unit.toArray(units));
    }

    public CompositeUnits(RealNumber siFactor, UnitExponent<?>... units) {
        this(siFactor, units, null);
    }

    private CompositeUnits(RealNumber siFactor, UnitExponent<?>[] units, List<Quantity> quantities) {
        this.exponents = units;
        this.SIFactor = siFactor;
        this.quantities = quantities == null ? Collections.emptyList() : quantities;
    }

    /**
     * The product of the SI factors. In systems based on constants these can be extremely large and small, so large and small
     * ones are alternated, to avoid that an intermediate result overflows (or underflows) while the product itself would not.
     */
    static RealNumber siFactor(UnitExponent<?>[] unitExponents) {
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

    /**
     * SI Units for given analysis
     */
    public static CompositeUnits si(RealNumber siFactor, DimensionalAnalysis<SIDimension> units) {
        return new CompositeUnits(siFactor, units.stream()
            .filter(e -> !e.getExponent().isZero())
            .map(de -> de.toUnitExponent(SI.INSTANCE))
            .toArray(UnitExponent[]::new));
    }


    /**
     * The offset of the one affine unit (like {@code °F}) in this product, if the other parts together are exactly one
     * (like {@code S·Ω} in {@code °F·S·Ω}). Otherwise, there is no offset. This makes {@code (°F·S)·Ω} equal to
     * {@code °F·(S·Ω)}, which is just {@code °F}.
     */
    @Override
    public RealNumber getSIOffset() {
        if (exponents.length == 1 && exponents[0].exponent.equals(Fraction.ONE)) {
            return exponents[0].unit.getSIOffset();
        }
        UnitExponent<?> affine = null;
        for (UnitExponent<?> unitExponent : exponents) {
            if (!unitExponent.unit.getSIOffset().isZero()) {
                if (affine != null) {
                    // more than one affine unit, the offset has no meaning
                    return Units.super.getSIOffset();
                }
                affine = unitExponent;
            }
        }
        if (affine != null
            && affine.exponent.equals(Fraction.ONE)
            && getPhysicalDimensions().equals(affine.unit.getPhysicalDimensions())
            && approximatelyEqual(getSIFactor().doubleValue(), affine.unit.getSIFactor().doubleValue())) {
            return affine.unit.getSIOffset();
        }
        return Units.super.getSIOffset();
    }

    private static boolean approximatelyEqual(double d1, double d2) {
        return Math.abs(d1 - d2) <= 1e-12 * Math.max(Math.abs(d1), Math.abs(d2));
    }

    @Override
    public @NonNull UnitsGroup getStructure() {
        return UnitsGroup.INSTANCE;
    }

    @Override
    public Units reciprocal() {
        return pow(-1);
    }

    @Override
    public Units times(Units multiplier) {
        final List<UnitExponent<?>> base = new ArrayList<>(Arrays.asList(exponents));
        OUTER:
        for (UnitExponent<?> u : multiplier) {
            for (int i = 0 ; i < base.size(); i++) {
                UnitExponent<?> n = base.get(i);
                if (n.unit.equals(u.unit)) {
                    base.set(i, n.times(u));
                    if (base.get(i).exponent.isZero()) {
                        base.remove(i);
                    }
                    continue OUTER;
                }
            }
            if (!u.exponent.isZero()) {
                base.add(u);
            }
        }
        if (base.size() == 0) {
            return Units.DIMENSIONLESS;
        }
        return new CompositeUnits(SIFactor.times(multiplier.getSIFactor()), base.toArray(new UnitExponent<?>[0]));
    }

    @Override
    public Units pow(int exponent) {
        List<UnitExponent<?>> base = new ArrayList<>(Arrays.asList(exponents));
        for (int i = 0 ; i < base.size(); i++) {
            UnitExponent<?> n = base.get(i);
            base.set(i, n.pow(exponent));
            if (base.get(i).exponent.isZero()) {
                base.remove(i--);
            }
        }
        return new CompositeUnits(
            SIFactor.pow(exponent),
            base.toArray(new UnitExponent<?>[0])
        );
    }

    @Override
    public DimensionalAnalysis<?> getDimensions() {
        DimensionalAnalysis<?> result = new DimensionalAnalysis<>(new int[0]);
        for (UnitExponent<?> u : exponents) {
            DimensionalAnalysis<?> dimensions = u.getDimensions();
            if (result.getExponents().length == 0) {
                result = dimensions;
            } else if (dimensions.getExponents().length != 0) {
                if (result.getDimensionType() != dimensions.getDimensionType()) {
                    // different dimension systems can only be combined in physical dimensions
                    return getPhysicalDimensions();
                }
                result = combine(result, dimensions);
            }
        }
        return result.getExponents().length == 0
            ? new DimensionalAnalysis<>(new int[SIDimension.values().length], SIDimension.class)
            : result;
    }

    @Override
    public ReducedDimension.Convention getReduction() {
        return Arrays.stream(exponents)
            .map(e -> e.unit.getReduction())
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
    }

    @Override
    public DimensionalAnalysis<SIDimension> getPhysicalDimensions() {
        Fraction[] result = DimensionalAnalysis.zeros(SIDimension.values().length);
        for (UnitExponent<?> exponent : exponents) {
            Fraction[] dimensions = exponent.unit.getPhysicalDimensions().getExponents();
            for (int i = 0; i < result.length; i++) {
                result[i] = result[i].plus(exponent.exponent.times(dimensions[i]));
            }
        }
        return new DimensionalAnalysis<>(result, SIDimension.class);
    }

    @SuppressWarnings("unchecked")
    private static <D extends Dimension> DimensionalAnalysis<?> combine(
        DimensionalAnalysis<?> first,
        DimensionalAnalysis<?> second) {
        if (first.getDimensionType() != second.getDimensionType()) {
            return first.getPhysicalDimensions().times(second.getPhysicalDimensions());
        }
        return ((DimensionalAnalysis<D>) first).times((DimensionalAnalysis<D>) second);
    }

    @Override
    public List<Quantity> getQuantities() {
        return Collections.unmodifiableList(quantities);
    }

    @Override
    public Units withQuantity(Quantity... quantity) {
        List<Quantity> quantities = new ArrayList<>(getQuantities());
        quantities.addAll(Arrays.asList(quantity));
        return new CompositeUnits(
            this.getSIFactor(),
            this.getCanonicalExponents(),
            quantities
        );
    }

    @Override
    public Iterator<UnitExponent<?>> iterator() {
        return Arrays.stream(exponents).iterator();
    }

    @Override
    public UnitExponent<?>[] getCanonicalExponents() {
        UnitExponent<?>[] copy = Arrays.copyOf(exponents, exponents.length);
        Arrays.sort(copy);
        return copy;
    }

    @SuppressWarnings({"com.haulmont.jpb.EqualsDoesntCheckParameterClass"})
    @Override
    public boolean equals(Object o) {
        return Units.equals(this, o);
    }

    @Override
    public int hashCode() {
        // a composite of just one unit is equal to that unit, e.g. the result of inverting an offset unit twice
        if (exponents.length == 1 && exponents[0].exponent.equals(Fraction.ONE)) {
            return exponents[0].unit.hashCode();
        }
        return Arrays.hashCode(exponents);
    }

    @Override
    public String toString() {
        return FormatService.toString(this);
    }

}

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
import lombok.With;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.TextUtils;
import org.meeuw.physics.si.*;

/**
 * A 'derived' unit is a singular {@link Unit} which is not a {@link BaseUnit}. It has one symbol, and
 * may itself be wrapped in a {@link DimensionExponent}.
 * <p>
 * Its {@link DimensionalAnalysis} may be complex though. E.g. a {@link SI#J} is a derived unit.
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class DerivedUnit<D extends Dimension> implements Unit<D> {

    @Getter
    @NonNull
    final RealNumber SIFactor;

    final Fraction[] exponents;

    @Getter
    @With
    final String name;

    @With
    final String description;

    @With
    final List<Quantity> quantities;

    /** The convention of the {@link ReducedDimension} system this unit was composed of, if any. */
    final ReducedDimension.Convention reduction;

    @Getter
    @With
    @NonNull
    final RealNumber SIOffset;

    public DerivedUnit(
        @NonNull RealNumber SIFactor,
        String name,
        String description,
        UnitExponent<?>... siExponents) {
        this(SIFactor, null, name, description, Arrays.asList(siExponents), null, null, RealField.INSTANCE.zero());
    }


    /**
     * Used by {@link With}ers. Not unused as reported by Intellij.
     */
    private DerivedUnit(
        RealNumber SIFactor,
        Fraction[] exponents,
        String name,
        String description,
        List<Quantity> quantities,
        ReducedDimension.Convention reduction,
        RealNumber SIOffset) {
        this(SIFactor, exponents, name, description, null, quantities, reduction, SIOffset);
    }


    private DerivedUnit(
        @NonNull RealNumber siFactor,
        final Fraction[] exponents,
        final String name,
        final String description,
        final List<UnitExponent<?>> unitExponents,
        final @Nullable List<Quantity> quantities,
        final ReducedDimension.Convention reduction,
        final RealNumber siOffset
        ) {
        ReducedDimension.Convention reducedUnits = reduction;
        this.exponents = DimensionalAnalysis.zeros(SIUnit.values().length);
        if (exponents != null) {
            System.arraycopy(exponents, 0, this.exponents, 0, this.exponents.length);
        }
        if (unitExponents != null) {
            for (UnitExponent<?> f : unitExponents) {
                siFactor = siFactor.times(f.getSIFactor());
                if (reducedUnits == null) {
                    reducedUnits = f.unit.getReduction();
                }
                Fraction[] dimensions = f.getDimensions().getPhysicalDimensions().getExponents();
                for (int d = 0; d < dimensions.length; d++) {
                    this.exponents[d] = this.exponents[d].plus(dimensions[d]);
                }
            }
        }
        this.name = name;
        this.description = description;
        this.SIFactor = siFactor;
        this.quantities = quantities == null ? Collections.emptyList() : quantities;
        this.reduction = reducedUnits;
        this.SIOffset = siOffset;
    }

    @Override
    public ReducedDimension.Convention getReduction() {
        return reduction;
    }

    public DerivedUnit(Units units, String name, String description) {
        this.exponents = DimensionalAnalysis.zeros(SIUnit.values().length);
        System.arraycopy(units.getPhysicalDimensions().getExponents(), 0, this.exponents, 0, this.exponents.length);
        this.name = name;
        this.description = description;
        this.SIFactor = units.getSIFactor();
        this.quantities = Collections.emptyList();
        this.reduction = units.getReduction();
        this.SIOffset = units.getSIOffset();
    }


    public DerivedUnit(String name, String description, RealNumber siFactor, Units derivedUnit) {
        this.exponents = DimensionalAnalysis.zeros(SIUnit.values().length);
        System.arraycopy(derivedUnit.getPhysicalDimensions().getExponents(), 0, this.exponents, 0, this.exponents.length);
        this.name = name;
        this.description = description;
        this.SIFactor = derivedUnit.getSIFactor().times(siFactor);
        this.quantities = Collections.emptyList();
        this.reduction = derivedUnit.getReduction();
        this.SIOffset = RealField.INSTANCE.zero();
    }

    public DerivedUnit(String name, String description, @NonNull RealNumber siFactor, SIUnit siUnit) {
        this.exponents = DimensionalAnalysis.zeros(SIUnit.values().length);
        this.exponents[siUnit.ordinal()] = Fraction.ONE;
        this.name = name;
        this.description = description;
        this.SIFactor = siFactor;
        this.quantities = Collections.emptyList();
        this.reduction = null;
        this.SIOffset = RealField.INSTANCE.zero();
    }

    /**
     * An affine unit, like degrees Celsius: {@code value * siFactor + siOffset} in terms of the given SI unit.
     *
     * @since 1.0
     */
    public DerivedUnit(String name, String description, @NonNull RealNumber siFactor, @NonNull RealNumber siOffset, SIUnit siUnit) {
        this.exponents = DimensionalAnalysis.zeros(SIUnit.values().length);
        this.exponents[siUnit.ordinal()] = Fraction.ONE;
        this.name = name;
        this.description = description;
        this.SIFactor = siFactor;
        this.quantities = Collections.emptyList();
        this.reduction = null;
        this.SIOffset = siOffset;
    }

    public DerivedUnit(String name, String description, UnitExponent<?>... siExponents) {
        this(RealField.INSTANCE.one(), name, description,  siExponents);
    }

    @Override
    @SuppressWarnings("unchecked")
    public DimensionalAnalysis<D> getDimensions() {
        return (DimensionalAnalysis<D>) new DimensionalAnalysis<>(this.exponents, SIDimension.class);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String getDescriptionText() {
        return description;
    }

    public PhysicalConstant asSIConstant() {
        return new PhysicalConstant(
            name,
            SIFactor,
            SIUnit.toUnits(exponents),
            description
        );
    }

    @Override
    public List<Quantity> getQuantities() {
        return Collections.unmodifiableList(quantities);
    }

    @Override
    public String toString() {
        return name();
    }

    private boolean hasOffset() {
        return ! SIOffset.isZero();
    }

    @Override
    public Units times(Units multiplier) {
        if (multiplier.isOne()){
            return this;
        }
        if (isOne() && ! multiplier.getSIOffset().isZero()) {
            return multiplier;
        }
        if (hasOffset() || (reduction == null && multiplier.getReduction() == null)) {
            // keeps track of the parts. That's not possible for reduced units.
            return new CompositeUnits(SIFactor, new UnitExponent<>(this, 1)).times(multiplier);
        }
        Fraction[] exponents = getPhysicalDimensions().times(multiplier.getPhysicalDimensions()).getExponents();

        RealNumber factor = SIFactor.times(multiplier.getSIFactor());

        if (Arrays.stream(exponents).allMatch(Fraction::isZero) && factor.isOne()) {
            return DerivedUnit.DIMENSIONLESS;
        }

        return DerivedUnit.<D>builder()
            .siFactor(factor)
            .name(name + TextUtils.TIMES + multiplier)
            .exponents(exponents)
            .reduction(reduction != null ? reduction : multiplier.getReduction())
            .build();
    }

    public DerivedUnit<D> times(int multiplier) {
        if (multiplier == 1){
            return this;
        }
        Fraction[] exponents = getDimensions().getExponents();

        RealNumber factor = SIFactor.times(multiplier);

        return DerivedUnit.<D>builder()
            .siFactor(factor)
            .name(name + TextUtils.TIMES + multiplier)
            .exponents(exponents)
            .reduction(reduction)
            .build();
    }

    @Override
    public Units reciprocal() {
        if (hasOffset() || reduction == null) {
            return new CompositeUnits(SIFactor, new UnitExponent<>(this, 1)).reciprocal();
        }
        Fraction[] exponents = new Fraction[this.exponents.length];
        for (int i = 0; i < this.exponents.length; i++) {
            exponents[i] = this.exponents[i].negation();
        }
        RealNumber reciprocalFactor = SIFactor.reciprocal();
        if (Arrays.stream(exponents).allMatch(Fraction::isZero) && reciprocalFactor.isOne()) {
            return DerivedUnit.DIMENSIONLESS;
        }
        return DerivedUnit.<D>builder()
            .siFactor(reciprocalFactor)
            .name((name.matches("[a-zA-Z]+") ? name : "(" + name + ")") + TextUtils.superscript(-1))
            .exponents(exponents)
            .reduction(reduction)
            .build();
    }

    @Override
    public DerivedUnit<D> withQuantity(Quantity... quantity) {
        List<Quantity> result = new ArrayList<>(quantities);
        result.addAll(Arrays.asList(quantity));
        return withQuantities(result);
    }


    @SuppressWarnings({"EqualsDoesntCheckParameterClass", "com.haulmont.jpb.EqualsDoesntCheckParameterClass"})
    @Override
    public boolean equals(Object o) {
        return Units.equals(this, o);
    }

    @Override
    public int hashCode() {
        return 0;
    }

    public static class Builder<D extends Dimension> {
        private RealNumber siFactor = RealField.INSTANCE.one();
        private Fraction[] exponents;
        private String name;
        private String description;
        private List<UnitExponent<?>> unitExponents;
        private List<Quantity> quantities;
        private ReducedDimension.Convention reduction;
        private RealNumber siOffset = RealField.INSTANCE.zero();

        /**
         * @since 1.0
         */
        public Builder<D> siOffset(RealNumber siOffset) {
            this.siOffset = siOffset;
            return this;
        }

        public Builder<D> reduction(ReducedDimension.Convention reduction) {
            this.reduction = reduction;
            return this;
        }

        public Builder<D> siFactor(RealNumber siFactor) {
            this.siFactor = siFactor;
            return this;
        }

        public Builder<D> exponents(Fraction[] exponents) {
            this.exponents = exponents;
            return this;
        }

        public Builder<D> exponents(int[] exponents) {
            return exponents(Dimension.fractions(exponents));
        }

        public Builder<D> name(String name) {
            this.name = name;
            return this;
        }

        public Builder<D> description(String description) {
            this.description = description;
            return this;
        }

        public Builder<D> unitExponent(UnitExponent<?>... unitExponents) {
            return unitExponents(Arrays.asList(unitExponents));
        }

        public Builder<D> unitExponents(List<UnitExponent<?>> unitExponents) {
            this.unitExponents = unitExponents;
            return this;
        }

        public Builder<D> quantities(List<Quantity> quantities) {
            this.quantities = quantities;
            return this;
        }

        public DerivedUnit<D> build() {
            return new DerivedUnit<>(siFactor, exponents, name, description, unitExponents, quantities, reduction, siOffset);
        }
    }

    public static <D extends Dimension> Builder<D> builder() {
        return new Builder<>();
    }
}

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

import lombok.*;

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.reals.RealField;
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

    final int[] exponents;

    @Getter
    @With
    final String name;

    @Getter
    @With
    final String description;

    @With
    final List<Quantity> quantities;

    public DerivedUnit(
        @NonNull RealNumber SIFactor,
        String name,
        String description,
        UnitExponent<?>... siExponents) {
        this(SIFactor, null, name, description, Arrays.asList(siExponents), null);
    }


    /**
     * Used by {@link With}ers. Not unused as reported by Intellij.
     */
    private DerivedUnit(
        RealNumber SIFactor,
        int[] exponents,
        String name,
        String description,
        List<Quantity> quantities) {
        this(SIFactor, exponents, name, description, null, quantities);
    }


    private DerivedUnit(
        @NonNull RealNumber siFactor,
        final int[] exponents,
        final String name,
        final String description,
        final List<UnitExponent<?>> unitExponents,
        final @Nullable List<Quantity> quantities
        ) {
        this.exponents =  new int[SIUnit.values().length];
        if (exponents != null) {
            System.arraycopy(exponents, 0, this.exponents, 0, this.exponents.length);
        }
        if (unitExponents != null) {
            for (UnitExponent<?> f : unitExponents) {
                siFactor = siFactor.times(f.getSIFactor());
                int[] dimensions = f.getDimensions().getPhysicalDimensions().getExponents();
                for (int d = 0; d < dimensions.length; d++) {
                    this.exponents[d] += dimensions[d];
                }
            }
        }
        this.name = name;
        this.description = description;
        this.SIFactor = siFactor;
        this.quantities = quantities == null ? Collections.emptyList() : quantities;
    }

    public DerivedUnit(Units units, String name, String description) {
        this.exponents = new int[SIUnit.values().length];
        System.arraycopy(units.getPhysicalDimensions().getExponents(), 0, this.exponents, 0, this.exponents.length);
        this.name = name;
        this.description = description;
        this.SIFactor = units.getSIFactor();
        this.quantities = Collections.emptyList();
    }


    public DerivedUnit(String name, String description, RealNumber siFactor, Units derivedUnit) {
        this.exponents = new int[SIUnit.values().length];
        System.arraycopy(derivedUnit.getPhysicalDimensions().getExponents(), 0, this.exponents, 0, this.exponents.length);
        this.name = name;
        this.description = description;
        this.SIFactor = derivedUnit.getSIFactor().times(siFactor);
        this.quantities = Collections.emptyList();
    }

    public DerivedUnit(String name, String description, @NonNull RealNumber siFactor, SIUnit siUnit) {
        this.exponents = new int[SIUnit.values().length];
        this.exponents[siUnit.ordinal()] = 1;
        this.name = name;
        this.description = description;
        this.SIFactor = siFactor;
        this.quantities = Collections.emptyList();
    }

    public DerivedUnit(String name, String description, UnitExponent<?>... siExponents) {
        this(RealField.INSTANCE.one(), name, description,  siExponents);
    }

    @Override
    public DimensionalAnalysis getDimensions() {
        return new DimensionalAnalysis<>(this.exponents, SIDimension.class);
    }

    @Override
    public String name() {
        return name;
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

    @Override
    public Units times(Units multiplier) {
        if (multiplier.isOne()){
            return this;
        }
        int[] exponents = getDimensions().times(multiplier.getPhysicalDimensions()).getExponents();

        RealNumber factor = SIFactor.times(multiplier.getSIFactor());

        if (Arrays.stream(exponents).allMatch(i -> i == 0) && factor.isOne()) {
            return DerivedUnit.DIMENSIONLESS;
        }

        return DerivedUnit.builder()
            .siFactor(factor)
            .name(name + TextUtils.TIMES + multiplier)
            .exponents(exponents)
            .build();
    }

    public DerivedUnit times(int multiplier) {
        if (multiplier == 1){
            return this;
        }
        int[] exponents = getDimensions().getExponents();

        RealNumber factor = SIFactor.times(multiplier);

        return DerivedUnit.builder()
            .siFactor(factor)
            .name(name + TextUtils.TIMES + multiplier)
            .exponents(exponents)
            .build();
    }

    @Override
    public Units reciprocal() {
        int[] exponents = new int[this.exponents.length];
        for (int i = 0; i < this.exponents.length; i++) {
            exponents[i] = -1 * this.exponents[i];
        }
        RealNumber reciprocalFactor = SIFactor.reciprocal();
        if (Arrays.stream(exponents).allMatch(i -> i == 0) && reciprocalFactor.isOne()) {
            return DerivedUnit.DIMENSIONLESS;
        }
        return DerivedUnit.builder()
            .siFactor(reciprocalFactor)
            .name((name.matches("[a-zA-Z]+") ? name : "(" + name + ")") + TextUtils.superscript(-1))
            .exponents(exponents)
            .build();
    }

    @Override
    public DerivedUnit withQuantity(Quantity... quantity) {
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

    public static class Builder {
        private RealNumber siFactor = RealField.INSTANCE.one();
        private int[] exponents;
        private String name;
        private String description;
        private List<UnitExponent<?>> unitExponents;
        private List<Quantity> quantities;

        public Builder siFactor(RealNumber siFactor) {
            this.siFactor = siFactor;
            return this;
        }

        public Builder exponents(int[] exponents) {
            this.exponents = exponents;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder unitExponent(UnitExponent<?>... unitExponents) {
            return unitExponents(Arrays.asList(unitExponents));
        }

        public Builder unitExponents(List<UnitExponent<?>> unitExponents) {
            this.unitExponents = unitExponents;
            return this;
        }

        public Builder quantities(List<Quantity> quantities) {
            this.quantities = quantities;
            return this;
        }

        public DerivedUnit build() {
            return new DerivedUnit(siFactor, exponents, name, description, unitExponents, quantities);
        }
    }

    public static Builder builder() {
        return new Builder();
    }
}

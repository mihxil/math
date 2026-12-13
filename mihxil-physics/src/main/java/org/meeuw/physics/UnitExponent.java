package org.meeuw.physics;

import lombok.Getter;

import org.meeuw.math.text.TextUtils;
import org.meeuw.math.abstractalgebra.reals.RealNumber;

/**
 * Packs a unit with an exponent.
 */
public class UnitExponent<D extends Dimension> implements Comparable<UnitExponent<D>> {

    @Getter
    final int exponent;

    @Getter
    final Unit<D> unit;

    public UnitExponent(Unit<D> unit, int exponent) {
        this.exponent = exponent;
        this.unit = unit;
    }

    public static <D extends Dimension> UnitExponent<D> of(Unit<D> unit, int exponent) {
        return new UnitExponent<>(unit, exponent);
    }

    public DimensionalAnalysis<D> getDimensions() {
        return unit.getDimensions().pow(exponent);
    }

    public UnitExponent<D> pow(int d) {
        return of(unit, d * exponent);
    }

    public UnitExponent<D> times(UnitExponent<?> other) {
        if (!unit.equals(other.unit)) {
            throw new IllegalArgumentException();
        }
        return of(unit, exponent + other.exponent);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UnitExponent<?> that)) return false;
        return exponent == that.exponent && unit.equals(that.unit);
    }

    @Override
    public int hashCode() {
        return 31 * exponent + unit.hashCode();
    }

    @Override
    public int compareTo(UnitExponent<D> other) {
        return unit.name().compareTo(other.unit.name());
    }

    @Override
    public String toString() {
        return unit.getSymbol() + (exponent != 1 ? TextUtils.superscript(exponent) : "");
    }

    RealNumber getSIFactor() {
        return unit.getSIFactor().pow(exponent);
    }
}

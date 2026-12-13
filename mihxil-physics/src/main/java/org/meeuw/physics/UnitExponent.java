package org.meeuw.physics;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import lombok.Getter;

import org.meeuw.math.abstractalgebra.reals.RealNumber;

/**
 * Packs a unit with an exponent.
 */
public class UnitExponent<D extends Dimension> implements Comparable<UnitExponent<D>> {

    @Getter
    final Fraction exponent;

    @Getter
    final Unit<D> unit;

    public UnitExponent(Unit<D> unit, Fraction exponent) {
        this.exponent = exponent;
        this.unit = unit;
    }

    public UnitExponent(Unit<D> unit, int exponent) {
        this(unit, Fraction.of(exponent));
    }

    public static <D extends Dimension> UnitExponent<D> of(Unit<D> unit, int exponent) {
        return new UnitExponent<>(unit, exponent);
    }

    public static <D extends Dimension> UnitExponent<D> of(Unit<D> unit, Fraction exponent) {
        return new UnitExponent<>(unit, exponent);
    }

    public DimensionalAnalysis<D> getDimensions() {
        return unit.getDimensions().pow(exponent);
    }

    public UnitExponent<D> pow(int d) {
        return pow(Fraction.of(d));
    }

    public UnitExponent<D> pow(Fraction d) {
        return of(unit, exponent.times(d));
    }

    public UnitExponent<D> times(UnitExponent<?> other) {
        if (!unit.equals(other.unit)) {
            throw new IllegalArgumentException();
        }
        return of(unit, exponent.plus(other.exponent));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UnitExponent<?> that)) return false;
        return exponent.equals(that.exponent) && unit.equals(that.unit);
    }

    @Override
    public int hashCode() {
        return 31 * exponent.hashCode() + unit.hashCode();
    }

    @Override
    public int compareTo(UnitExponent<D> other) {
        return unit.name().compareTo(other.unit.name());
    }

    @Override
    public String toString() {
        return unit.getSymbol() + (exponent.isOne() ? "" : exponent.toSuperscript());
    }

    RealNumber getSIFactor() {
        return exponent.powerOf(unit.getSIFactor());
    }
}

package org.meeuw.physics;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

/**
 * Bundles a dimension with an exponent.
 */
public interface DimensionExponent<D extends Dimension> {

    D getDimension();

    Fraction getExponent();

    static <D extends Dimension> DimensionExponent<D> of(D dimension, int exponent) {
        return of(dimension, Fraction.of(exponent));
    }

    static <D extends Dimension> DimensionExponent<D> of(D dimension, Fraction exponent) {
        if (exponent.isOne() && dimension instanceof DimensionExponent<?> result) {
            @SuppressWarnings("unchecked")
            DimensionExponent<D> same = (DimensionExponent<D>) result;
            return same;
        }
        return new Impl<>(dimension, exponent);
    }

    default DimensionExponent<D> with(int exponent) {
        return of(getDimension(), exponent);
    }

    default DimensionExponent<D> with(Fraction exponent) {
        return of(getDimension(), exponent);
    }

    default DimensionExponent<D> reciprocal() {
        return with(getExponent().negation());
    }

    default UnitExponent<D> toUnitExponent(SystemOfMeasurements<D> systemOfMeasurements) {
        return UnitExponent.of(systemOfMeasurements.forDimension(getDimension()), getExponent());
    }

    final class Impl<D extends Dimension> implements DimensionExponent<D> {
        private final D dimension;
        private final Fraction exponent;

        private Impl(D dimension, Fraction exponent) {
            this.dimension = dimension;
            this.exponent = exponent;
        }

        @Override
        public D getDimension() {
            return dimension;
        }

        @Override
        public Fraction getExponent() {
            return exponent;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof DimensionExponent<?> that &&
                dimension.equals(that.getDimension()) && exponent.equals(that.getExponent());
        }

        @Override
        public int hashCode() {
            return 31 * dimension.hashCode() + exponent.hashCode();
        }

        @Override
        public String toString() {
            return dimension + (exponent.isOne() ? "" : exponent.toSuperscript());
        }
    }
}

package org.meeuw.physics;

import org.meeuw.math.text.TextUtils;

/**
 * Bundles a dimension with an exponent.
 */
public interface DimensionExponent<D extends Dimension> {

    D getDimension();

    int getExponent();

    static <D extends Dimension> DimensionExponent<D> of(D dimension, int exponent) {
        if (exponent == 1 && dimension instanceof DimensionExponent<?> result) {
            @SuppressWarnings("unchecked")
            DimensionExponent<D> same = (DimensionExponent<D>) result;
            return same;
        }
        return new Impl<>(dimension, exponent);
    }

    default DimensionExponent<D> with(int exponent) {
        return of(getDimension(), exponent);
    }

    default DimensionExponent<D> reciprocal() {
        return with(-getExponent());
    }

    default UnitExponent<D> toUnitExponent(SystemOfMeasurements<D> systemOfMeasurements) {
        return UnitExponent.of(systemOfMeasurements.forDimension(getDimension()), getExponent());
    }

    final class Impl<D extends Dimension> implements DimensionExponent<D> {
        private final D dimension;
        private final int exponent;

        private Impl(D dimension, int exponent) {
            this.dimension = dimension;
            this.exponent = exponent;
        }

        @Override
        public D getDimension() {
            return dimension;
        }

        @Override
        public int getExponent() {
            return exponent;
        }

        @Override
        public String toString() {
            return dimension + (exponent == 1 ? "" : TextUtils.superscript(exponent));
        }
    }
}

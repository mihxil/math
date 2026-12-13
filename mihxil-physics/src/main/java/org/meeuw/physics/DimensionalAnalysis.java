package org.meeuw.physics;

import org.meeuw.math.abstractalgebra.fractions.Fraction;

import lombok.Getter;

import java.util.Arrays;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.abstractalgebra.MultiplicativeGroupElement;
import org.meeuw.math.abstractalgebra.Streamable;
import org.meeuw.math.text.FormatService;
import org.meeuw.physics.si.SIDimension;

/**
 * A vector of (rational) exponents for one concrete dimension system.
 *
 * @param <D> the dimension type used by this analysis
 */
public class DimensionalAnalysis<D extends Dimension>
    implements MultiplicativeGroupElement<DimensionalAnalysis<D>>,
    Streamable<DimensionExponent<D>> {

    @Getter
    final Fraction[] exponents;
    private final Class<D> dimensionType;

    public Class<D> getDimensionType() {
        return dimensionType;
    }

    @SafeVarargs
    public DimensionalAnalysis(DimensionExponent<D>... dimensions) {
        this.dimensionType = dimensions.length == 0 ? null : typeOf(dimensions[0].getDimension());
        this.exponents = zeros(dimensions.length == 0 ? 0 : dimensionType.getEnumConstants().length);
        for (DimensionExponent<D> dimension : dimensions) {
            int i = dimension.getDimension().ordinal();
            exponents[i] = exponents[i].plus(dimension.getExponent());
        }
    }

    public DimensionalAnalysis(int[] exponents) {
        this(exponents, null);
    }

    public DimensionalAnalysis(int[] exponents, Class<D> dimensionType) {
        this(Dimension.fractions(exponents), dimensionType);
    }

    public DimensionalAnalysis(Fraction[] exponents) {
        this(exponents, null);
    }

    @SuppressWarnings("unchecked")
    public DimensionalAnalysis(Fraction[] exponents, Class<D> dimensionType) {
        // legacy: an untyped, full-length vector is interpreted as SI
        this.dimensionType = dimensionType != null || exponents.length != SIDimension.values().length ?
            dimensionType : (Class<D>) SIDimension.class;
        this.exponents = Arrays.copyOf(exponents, exponents.length);
    }

    public static Fraction[] zeros(int length) {
        Fraction[] result = new Fraction[length];
        Arrays.fill(result, Fraction.ZERO);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static <D extends Dimension> Class<D> typeOf(D dimension) {
        return dimension instanceof Enum<?> e ?
            (Class<D>) e.getDeclaringClass() : (Class<D>) dimension.getClass();
    }

    @SafeVarargs
    public static <D extends Dimension> DimensionalAnalysis<D> of(DimensionExponent<D>... dimensions) {
        return new DimensionalAnalysis<>(dimensions);
    }

    @Override
    @NonNull
    public DimensionsGroup<D> getStructure() {
        return DimensionsGroup.of(dimensionType);
    }

    @Override
    public DimensionalAnalysis<D> reciprocal() {
        return pow(-1);
    }

    @Override
    public DimensionalAnalysis<D> times(DimensionalAnalysis<D> multiplier) {
        if (exponents.length == 0) {
            return multiplier.copy();
        }
        if (multiplier.exponents.length == 0) {
            return copy();
        }
        if (dimensionType != multiplier.dimensionType ||
            exponents.length != multiplier.exponents.length) {
            throw new IllegalArgumentException("Cannot combine different dimension systems");
        }
        DimensionalAnalysis<D> copy = copy();
        for (int i = 0; i < exponents.length; i++) {
            copy.exponents[i] = copy.exponents[i].plus(multiplier.exponents[i]);
        }
        return copy;
    }

    @Override
    public DimensionalAnalysis<D> pow(int exponent) {
        return pow(Fraction.of(exponent));
    }

    public DimensionalAnalysis<D> pow(Fraction exponent) {
        DimensionalAnalysis<D> copy = copy();
        for (int i = 0; i < exponents.length; i++) {
            copy.exponents[i] = copy.exponents[i].times(exponent);
        }
        return copy;
    }

    public DimensionalAnalysis<D> copy() {
        return new DimensionalAnalysis<>(exponents, dimensionType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DimensionalAnalysis<?> that)) return false;
        return (isDimensionless() && that.isDimensionless()) ||
            (dimensionType == that.dimensionType && Arrays.equals(exponents, that.exponents));
    }

    @Override
    public int hashCode() {
        return isDimensionless() ? 0 :
            31 * (dimensionType == null ? 0 : dimensionType.hashCode()) + Arrays.hashCode(exponents);
    }

    private boolean isDimensionless() {
        return Arrays.stream(exponents).allMatch(Fraction::isZero);
    }

    @Override
    public String toString() {
        return FormatService.toString(this);
    }

    @Override
    @NonNull
    public Stream<DimensionExponent<D>> stream() {
        if (dimensionType == null) {
            return Stream.empty();
        }
        D[] dimensions = dimensionType.getEnumConstants();
        return IntStream.range(0, dimensions.length)
            .mapToObj(i -> DimensionExponent.of(dimensions[i], exponents[i]));
    }

    public DimensionalAnalysis<D> dividedBy(Quantity quantity) {
        @SuppressWarnings("unchecked")
        DimensionalAnalysis<D> other = (DimensionalAnalysis<D>) quantity.getDimensionalAnalysis();
        return dividedBy(other);
    }

    public DimensionalAnalysis<D> dividedBy(DimensionalAnalysis<D> divisor) {
        return times(divisor.reciprocal());
    }

    /**
     * Returns this analysis expressed in the canonical physical dimensions.
     */
    public DimensionalAnalysis<SIDimension> getPhysicalDimensions() {
        Fraction[] result = zeros(SIDimension.values().length);
        if (dimensionType != null) {
            D[] dimensions = dimensionType.getEnumConstants();
            for (int i = 0; i < exponents.length; i++) {
                Fraction[] physical = dimensions[i].getPhysicalExponents();
                for (int j = 0; j < result.length; j++) {
                    result[j] = result[j].plus(exponents[i].times(physical[j]));
                }
            }
        }
        return new DimensionalAnalysis<>(result, SIDimension.class);
    }
}

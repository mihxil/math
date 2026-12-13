package org.meeuw.physics;

import java.util.stream.Stream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.meeuw.math.Example;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.streams.StreamUtils;

@Example(MultiplicativeAbelianGroup.class)
public class DimensionsGroup<D extends Dimension>
    extends AbstractAlgebraicStructure<DimensionalAnalysis<D>>
    implements MultiplicativeAbelianGroup<DimensionalAnalysis<D>>, Streamable<DimensionalAnalysis<D>> {

    private final DimensionalAnalysis<D> one;
    private final Class<D> dimensionType;
    private static final ConcurrentMap<Class<?>, DimensionsGroup<?>> GROUPS = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    private DimensionsGroup(Class<D> dimensionType) {
        super((Class) DimensionalAnalysis.class);
        this.dimensionType = dimensionType;
        one = new DimensionalAnalysis<>(
            new int[dimensionType == null ? 0 : dimensionType.getEnumConstants().length],
            dimensionType
        );
    }

    @SuppressWarnings("unchecked")
    static <D extends Dimension> DimensionsGroup<D> of(Class<D> dimensionType) {
        return (DimensionsGroup<D>) GROUPS.computeIfAbsent(
            dimensionType == null ? DimensionsGroup.class : dimensionType,
            ignored -> new DimensionsGroup<>(dimensionType)
        );
    }

    @Override
    public DimensionalAnalysis<D> one() {
        return one;
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_0;
    }

    @Override
    public Stream<DimensionalAnalysis<D>> stream() {
        return StreamUtils.allIntArrayStream(one.getExponents().length)
            .map(exponents -> new DimensionalAnalysis<>(exponents, dimensionType));
    }
}

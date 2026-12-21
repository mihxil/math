/*
 *  Copyright 2026 Michiel Meeuwissen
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
package org.meeuw.math.abstractalgebra.dim2;

import lombok.Getter;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import org.meeuw.math.Equivalence;
import org.meeuw.math.Example;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.exceptions.NotStreamable;
import org.meeuw.math.streams.StreamUtils;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.TextUtils;

/**
 * The ring of 2x2 matrices over a {@link Ring}. This is a ring too, but not a commutative one, and not a group under
 * multiplication: only matrices with a determinant that is a unit in the ring of entries are invertible.
 * See {@link org.meeuw.math.abstractalgebra.linear.GeneralLinearGroup} for the invertible ones.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 * @param <E> the type of the entries
 * @see org.meeuw.math.abstractalgebra.linear.GeneralLinearGroup
 * @see <a href="https://en.wikipedia.org/wiki/Matrix_ring">Wikipedia: Matrix ring</a>
 */
public class RingMatrix2Group<E extends RingElement<E>> extends AbstractAlgebraicStructure<RingMatrix2<E>>
    implements Ring<RingMatrix2<E>>, Streamable<RingMatrix2<E>>, CompoundStructure<Ring<E>> {

    private static final Map<Ring<?>, RingMatrix2Group<?>> INSTANCES = new ConcurrentHashMap<>();

    /**
     * The 2x2 matrices of real numbers
     */
    @Example(value = Ring.class)
    public static final RingMatrix2Group<RealNumber> REAL = of(RealField.INSTANCE);

    @Getter
    private final Ring<E> elementStructure;

    private final RingMatrix2<E> zero;
    private final RingMatrix2<E> one;

    @SuppressWarnings("unchecked")
    public static <E extends RingElement<E>> RingMatrix2Group<E> of(Ring<E> elementStructure) {
        return (RingMatrix2Group<E>) INSTANCES.computeIfAbsent(elementStructure, e -> new RingMatrix2Group<>((Ring<E>) e));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private RingMatrix2Group(Ring<E> elementStructure) {
        super((Class) RingMatrix2.class);
        this.elementStructure = elementStructure;
        E eZero = elementStructure.zero();
        E eOne = elementStructure.one();
        this.zero = RingMatrix2.of(this, eZero, eZero, eZero, eZero);
        this.one = RingMatrix2.of(this, eOne, eZero, eZero, eOne);
    }

    @Override
    public RingMatrix2<E> zero() {
        return zero;
    }

    @Override
    public RingMatrix2<E> one() {
        return one;
    }

    @Override
    public RingMatrix2<E> nextRandom(Random r) {
        return RingMatrix2.of(
            elementStructure.nextRandom(r), elementStructure.nextRandom(r),
            elementStructure.nextRandom(r), elementStructure.nextRandom(r)
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public Stream<RingMatrix2<E>> stream() {
        if (!(elementStructure instanceof Streamable<?>)) {
            throw new NotStreamable("Element structure " + elementStructure + " of " + this + " is not streamable");
        }
        return StreamUtils.nCartesianStream(4, () -> ((Streamable<E>) elementStructure).stream())
            .map(e -> RingMatrix2.of(this, e[0], e[1], e[2], e[3]));
    }

    @Override
    public Cardinality getCardinality() {
        return elementStructure.getCardinality();
    }

    @Override
    public Equivalence<RingMatrix2<E>> getEquivalence() {
        final Equivalence<E> equivalence = elementStructure.getEquivalence();
        return (m1, m2) -> {
            for (int i = 0; i < 2; i++) {
                for (int j = 0; j < 2; j++) {
                    if (!equivalence.test(m1.values[i][j], m2.values[i][j])) {
                        return false;
                    }
                }
            }
            return true;
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return elementStructure.equals(((RingMatrix2Group<?>) o).elementStructure);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(elementStructure);
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The ring of 2x2 matrices over %s, with the usual matrix addition and multiplication.".formatted(elementStructure),
            JavadocLinks.of(RingMatrix2Group.class)));
    }

    @Override
    public String toString() {
        return "M" + TextUtils.subscript(2) + "(" + elementStructure + ")";
    }
}

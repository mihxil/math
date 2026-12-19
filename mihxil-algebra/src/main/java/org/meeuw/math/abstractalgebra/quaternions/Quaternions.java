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
package org.meeuw.math.abstractalgebra.quaternions;

import java.util.Optional;

import lombok.Getter;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.meeuw.math.Example;
import org.meeuw.math.Synonym;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.exceptions.NotStreamable;
import org.meeuw.math.streams.StreamUtils;
import org.meeuw.math.text.JavadocLinks;

import static java.lang.System.Logger.Level.DEBUG;

/**
 * The division ring of quaternions ℍ.
 * @author Michiel Meeuwissen
 * @since 0.4
 * @see org.meeuw.math.abstractalgebra.quaternions
 * @see Quaternion
 * @see <a href="https://en.wikipedia.org/wiki/Quaternion">Wikipedia: Quaternion</a>
 */
public class Quaternions<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>>
    extends AbstractAlgebraicStructure<Quaternion<E, C>>
    implements DivisionRing<Quaternion<E, C>>, Streamable<Quaternion<E, C>>, CompoundStructure<ScalarField<E, C>> {

    private static final System.Logger log = System.getLogger(Quaternions.class.getName());
    private static final Map<ScalarField<?, ?>, Quaternions<?, ?>> INSTANCES = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> Quaternions<E, C> of(ScalarField<E, C> numberFieldElement) {
        return (Quaternions<E, C>) INSTANCES.computeIfAbsent(numberFieldElement, k -> {
            Quaternions<E, C> result = new Quaternions<>(numberFieldElement);
            log.log(DEBUG, () -> "Created new Quaternions instance (for %s): %s".formatted(numberFieldElement, result));
            return result;
            }
        );
    }

    /**
     * Quaternions over {@link RationalNumbers#INSTANCE rational numbers}
     */
    @Example(value = DivisionRing.class, prefix = "Quaternions ")
    public static final Quaternions<RationalNumber, BigDecimalElement> H_Q = of(RationalNumbers.INSTANCE);

    @Getter
    private final ScalarField<E, C> elementStructure;

    private final Quaternion<E, C> zero;
    private final Quaternion<E, C> one;
    private final Quaternion<E, C> i;
    private final Quaternion<E, C> j;
    private final Quaternion<E, C> k;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Quaternions(ScalarField<E, C> elementStructure) {
        super((Class) Quaternion.class);
        this.elementStructure = elementStructure;
        E z = this.elementStructure.zero();
        E u = this.elementStructure.one();
        this.zero = new Quaternion<>(z, z, z, z);
        this.one  = new Quaternion<>(u, z, z, z);
        this.i    = new Quaternion<>(z, u, z, z);
        this.j    = new Quaternion<>(z, z, u, z);
        this.k    = new Quaternion<>(z, z, z, u);
    }

    @Override
    public Cardinality getCardinality() {
        return elementStructure.getCardinality().pow(4);
    }

    @Override
    public Quaternion<E, C> zero() {
        return zero;
    }

    @Override
    @Synonym("1")
    public Quaternion<E, C> one() {
        return one;
    }

    public Quaternion<E, C> i() {
        return i;
    }

    public Quaternion<E, C> j() {
        return j;
    }

    public Quaternion<E, C> k() {
        return k;
    }

    /**
     * {@inheritDoc}
     * <p>
     * For Quaternions, it is ℍ(&lt;Field&gt;)
     */
    @Override
    public String toString() {
        return "ℍ(" + elementStructure + ")";
    }

    @Override
    public Stream<Quaternion<E, C>> stream() {
        if (! (elementStructure instanceof Streamable<?>)) {
            throw new NotStreamable("Element structure " + elementStructure + " of " + this + " is not streamable");
        }
        //noinspection unchecked
        return StreamUtils.nCartesianStream(4, () -> ((Streamable<E>) getElementStructure())
            .stream()
        ).map(earray -> new Quaternion<>(earray[0], earray[1], earray[2], earray[3]));
    }

    @Override
    public Quaternion<E, C> nextRandom(Random random) {
        return of(
            elementStructure.nextRandom(random),
            elementStructure.nextRandom(random),
            elementStructure.nextRandom(random),
            elementStructure.nextRandom(random)
        );
    }

      static Pattern SPLIT_PATTERN = Pattern.compile("([+-]?)\\s*([^+-]+)");

    @Override
    public Quaternion<E,C> fromString(String s) {
        Matcher matcher = SPLIT_PATTERN.matcher(s.trim());

        E real = elementStructure.zero();
        E i = elementStructure.zero();
        E j = elementStructure.zero();
        E k = elementStructure.zero();
        E one = elementStructure.one();

        while (matcher.find()) {
            String sign = matcher.group(1);
            String term = matcher.group(2).trim();
            int factor = sign.equals("+") || sign.isEmpty() ? 1 : -1;

            if (term.endsWith("i")) {
                String coeff = term.substring(0, term.length() - 1).trim();
                i = i.plus(parseCoefficient(coeff, factor));
            } else if (term.endsWith("j")) {
                String coeff = term.substring(0, term.length() - 1).trim();
                j = j.plus(parseCoefficient(coeff, factor));
            } else if (term.endsWith("k")) {
                String coeff = term.substring(0, term.length() - 1).trim();
                k = k.plus(parseCoefficient(coeff, factor));
            } else {
                real = real.plus(parseCoefficient(term.trim(), factor));
            }
        }
        return of(real, i, j, k);
    }
    public Quaternion<E, C> of(E real, E i, E j, E k) {
        return new Quaternion<>(real, i, j, k);
    }
    public Quaternion<E, C> fromStrings(String real, String i, String j, String k) {
        return of(
            elementStructure.fromString(real),
            elementStructure.fromString(i),
            elementStructure.fromString(j),
            elementStructure.fromString(k)
        );
    }

    private E parseCoefficient(String coeff, int factor) {
        if (coeff.isEmpty()) {
            return elementStructure.one().times(factor);
        } else {
            return elementStructure.fromString(coeff).times(factor);
        }
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The quaternions over %s: numbers a + bi + cj + dk, where i² = j² = k² = ijk = -1. Multiplication is not commutative (ij = k, but ji = -k), so this is a division ring, not a field.".formatted(elementStructure),
            JavadocLinks.of(Quaternions.class)));
    }
}

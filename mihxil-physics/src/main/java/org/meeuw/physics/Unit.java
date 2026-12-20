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

import lombok.NonNull;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.Link;

/**
 * The representation of a singular 'unit'. This can be {@link BaseUnit} or a {@link DerivedUnit}
 *
 * It has one symbol {@link #getSymbol()} which for enums may simply be the same as {@link Enum#name()}.
 * <p>
 * A singular unit can also be {@link #withPrefix(Prefix)} prefixed.
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public interface Unit<D extends Dimension> extends Units {

    /**
     * @return the dimensional analysis for this unit
     */
    @Override
    DimensionalAnalysis<D> getDimensions();

    /**
     * The plain text of the {@link #getDescription() description}.
     *
     * @since 1.1
     */
    @Nullable String getDescriptionText();

    /**
     * The {@link #getDescriptionText() text} of this unit, together with the {@code @see} links of the Javadoc of the enum constant
     * defining it (see {@link JavadocLinks}), if it is one.
     */
    @Override
    default @Nullable Description getDescription() {
        String text = getDescriptionText();
        if (text == null) {
            return null;
        }
        List<Link> links = this instanceof Enum<?> constant ? JavadocLinks.of(constant) : List.of();
        return Description.of(text, links);
    }


    @Override
    List<Quantity> getQuantities();

    default String getSymbol() {
        return name();
    }

    default Unit<D> withPrefix(Prefix prefix) {
        return new PrefixedUnit<>(this, prefix);
    }

    @Override
    Unit<D> withQuantity(Quantity... quantity);


    @Override
    default UnitExponent<?>[] getCanonicalExponents() {
        return new UnitExponent<?>[] {new UnitExponent<>(this, 1)};
    }

    @Override
    @NonNull
    default Iterator<UnitExponent<?>> iterator() {
        return Arrays.stream(getCanonicalExponents()).iterator();
    }

    static UnitExponent<?>[] toArray(Unit<?>... units) {
        Map<Unit<?>, AtomicInteger> map = new LinkedHashMap<>();
        for (Unit<?> unit : units) {
            map.computeIfAbsent(unit, (u) -> new AtomicInteger(0)).incrementAndGet();
        }
        return map.entrySet()
            .stream()
            .map(e -> new UnitExponent<>(e.getKey(), e.getValue().intValue()))
            .toArray(UnitExponent<?>[]::new);
    }

}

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
package org.meeuw.extra.physics.potrzebie;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.*;

import org.meeuw.physics.Prefix;

/**
 * The prefixes of the {@link PotrzebieUnits} that are not used in SI. The kilo is the same, but is written with a capital.
 *
 * @see <a href="https://groups.google.com/g/rec.humor/c/Emh_2wOsDtA">rec.humor: transcription of the table</a>
 * @since 1.1
 */
@RequiredArgsConstructor
public enum PotrzebiePrefix implements Prefix {
    /** A millionth. */
    farshimmelt("f", "farshimmelt ", -6),
    kilo("K", "kilo", 3),
    /** A million. */
    furshlugginer("F", "furshlugginer ", 6);

    private final String symbol;

    @Getter
    private final String prefixName;

    private final int pow;

    @Override
    public BigDecimal get() {
        return BigDecimal.ONE.scaleByPowerOfTen(pow);
    }

    @Override
    public Optional<PotrzebiePrefix> times(Prefix prefix) {
        return forValue(get().multiply(prefix.get()));
    }

    @Override
    public Optional<PotrzebiePrefix> dividedBy(Prefix prefix) {
        return prefix.reciprocal().flatMap(this::times);
    }

    @Override
    public Optional<PotrzebiePrefix> reciprocal() {
        return forValue(BigDecimal.ONE.scaleByPowerOfTen(-pow));
    }

    @Override
    public Optional<PotrzebiePrefix> inc() {
        return ordinal() + 1 < values().length ? Optional.of(values()[ordinal() + 1]) : Optional.empty();
    }

    @Override
    public Optional<PotrzebiePrefix> dec() {
        return ordinal() > 0 ? Optional.of(values()[ordinal() - 1]) : Optional.empty();
    }

    private static Optional<PotrzebiePrefix> forValue(BigDecimal value) {
        return Arrays.stream(values()).filter(p -> p.get().compareTo(value) == 0).findFirst();
    }

    @Override
    public String toString() {
        return symbol;
    }
}

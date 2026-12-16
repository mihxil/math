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
package org.meeuw.math.text.numerals;

import java.util.*;
import java.util.stream.Stream;

/**
 * The collection of all known {@link Numerals}: the most common {@link RadixNumerals}, and those of all {@link NumeralsProvider}s.
 * They are collected only once, the result is cached.
 *
 * @since 1.1
 */
public final class NumeralsService {

    private static volatile Map<String, Numerals> numerals;

    private NumeralsService() {
    }

    /**
     * All known numerals, the ones from this module first.
     */
    public static Stream<Numerals> stream() {
        return byName().values().stream();
    }

    /**
     * The numerals with the given {@link Numerals#getName() name}, if known.
     */
    public static Optional<Numerals> get(String name) {
        return Optional.ofNullable(byName().get(name));
    }

    private static Map<String, Numerals> byName() {
        Map<String, Numerals> result = numerals;
        if (result == null) {
            result = load();
            numerals = result;
        }
        return result;
    }

    private static Map<String, Numerals> load() {
        Map<String, Numerals> result = new LinkedHashMap<>();
        Stream.of(RadixNumerals.BINARY, RadixNumerals.OCTAL, RadixNumerals.DUODECIMAL, RadixNumerals.HEXADECIMAL)
            .forEach(n -> result.put(n.getName(), n));
        for (NumeralsProvider provider : ServiceLoader.load(NumeralsProvider.class)) {
            provider.numerals().forEach(n -> result.putIfAbsent(n.getName(), n));
        }
        return Collections.unmodifiableMap(result);
    }
}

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
package org.meeuw.physics;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.Streamable;

/**
 * The collection of all known {@link SystemOfMeasurements systems of measurements}.
 * <p>
 * These do not form an algebraic structure of their own: conversions between them are invertible linear maps on the
 * space of physical dimensions (so, for the systems with seven independent base units, a groupoid), and there is no
 * operation combining two systems into a third. This class is therefore not an
 * {@link org.meeuw.math.abstractalgebra.AlgebraicStructure}, but it is {@link Streamable}, which is what generic
 * tests need to run against every system.
 * <p>
 * The systems are collected from all {@link SystemsOfMeasurementsProvider}s, so systems defined outside this module
 * are covered too. This happens only once, the result is cached.
 *
 * @since 1.0
 */
public final class SystemsOfMeasurements implements Streamable<SystemOfMeasurements<?>> {

    public static final SystemsOfMeasurements INSTANCE = new SystemsOfMeasurements();

    private volatile List<SystemOfMeasurements<?>> systems;

    private SystemsOfMeasurements() {
    }

    @Override
    public Stream<SystemOfMeasurements<?>> stream() {
        List<SystemOfMeasurements<?>> result = systems;
        if (result == null) {
            result = load();
            systems = result;
        }
        return result.stream();
    }

    private static List<SystemOfMeasurements<?>> load() {
        Set<SystemOfMeasurements<?>> result = new LinkedHashSet<>();
        // The order matters for ambiguous symbols, and the one of the service loader depends on the classpath. So, these explicitly are first.
        new BuiltInSystemsProvider().systems().forEach(result::add);
        for (SystemsOfMeasurementsProvider provider : ServiceLoader.load(SystemsOfMeasurementsProvider.class)) {
            provider.systems().forEach(result::add);
        }
        return List.copyOf(result);
    }
}

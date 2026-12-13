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

import java.util.stream.Stream;

/**
 * Service provider interface for contributing {@link SystemOfMeasurements systems of measurements} to
 * {@link SystemsOfMeasurements}. Implementations need a public no-arg constructor, and must be registered
 * with {@code provides} in {@code module-info.java} and/or in {@code META-INF/services}.
 *
 * @since 1.0
 */
public interface SystemsOfMeasurementsProvider {

    Stream<SystemOfMeasurements<?>> systems();
}

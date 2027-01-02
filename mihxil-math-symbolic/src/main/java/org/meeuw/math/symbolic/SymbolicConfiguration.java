/*
 *  Copyright 2027 Michiel Meeuwissen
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
package org.meeuw.math.symbolic;

import lombok.*;

import java.util.List;

import org.meeuw.configuration.ConfigurationAspect;

/**
 * The settings of the symbolic calculations.
 *
 * @since 1.1
 */
@Getter
@EqualsAndHashCode
@ToString
public class SymbolicConfiguration implements ConfigurationAspect {

    /**
     * How many of the exact roots of algebraic numbers that were calculated last are kept, see
     * {@link AlgebraicNumbers#exactRoot}. Our choice: {@code 64}.
     */
    @With
    private final int cachedRoots;

    public SymbolicConfiguration() {
        this(64);
    }

    @lombok.Builder
    private SymbolicConfiguration(int cachedRoots) {
        if (cachedRoots < 0) {
            throw new IllegalArgumentException("The number of cached roots can't be negative: " + cachedRoots);
        }
        this.cachedRoots = cachedRoots;
    }

    @Override
    public List<Class<?>> associatedWith() {
        return List.of(AlgebraicNumbers.class);
    }
}

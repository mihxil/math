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
package org.meeuw.math.arithmetic.ast;

import lombok.*;

import java.util.List;

import org.meeuw.configuration.ConfigurationAspect;

/**
 * The settings of evaluating {@link Expression expressions}.
 *
 * @since 1.1
 */
@Getter
@EqualsAndHashCode
@ToString
public class EvaluationConfiguration implements ConfigurationAspect {

    /**
     * The largest denominator of a fraction that is an {@link IntPowerOperation exponent}, like the {@code 3} of
     * {@code 8^(1/3)}, which is then calculated as an exact root. Our choice: {@code 100}.
     */
    @With
    private final int maxRootIndex;

    public EvaluationConfiguration() {
        this(100);
    }

    @lombok.Builder
    private EvaluationConfiguration(int maxRootIndex) {
        if (maxRootIndex < 1) {
            throw new IllegalArgumentException("The largest root index must be at least 1: " + maxRootIndex);
        }
        this.maxRootIndex = maxRootIndex;
    }

    @Override
    public List<Class<?>> associatedWith() {
        return List.of(IntPowerOperation.class);
    }
}

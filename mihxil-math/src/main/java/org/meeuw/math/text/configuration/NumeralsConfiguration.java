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
package org.meeuw.math.text.configuration;

import lombok.*;

import java.util.List;

import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.text.numerals.RadixNumerals;

/**
 * How precisely {@link Numerals} write a number: how much what they write may differ from it, see
 * {@link RadixNumerals#tolerance}. The defaults are our choice. Set it like any other {@link ConfigurationAspect}, e.g.
 * <pre>{@code
 * ConfigurationService.withAspect(NumeralsConfiguration.class, c -> c.withRelativePrecision(1e-3), () -> ...)
 * }</pre>
 *
 * @since 1.1
 */
@lombok.Builder
@ToString
@EqualsAndHashCode
public class NumeralsConfiguration implements ConfigurationAspect {

    /**
     * Of a value that is not an integer, how much (relative to it) what is written may differ from it at least, as
     * further digits often are just rounding errors. By default {@code 5·10⁻⁷}, so about six digits.
     */
    @lombok.Builder.Default
    @With
    @Getter
    private final double relativePrecision = 5e-7;

    /**
     * How much (relative to the value) what is written may differ from it at most, as however uncertain a value is,
     * something must be written. By default {@code 0.05}.
     */
    @lombok.Builder.Default
    @With
    @Getter
    private final double maximalTolerance = 0.05;

    public NumeralsConfiguration(double relativePrecision, double maximalTolerance) {
        this.relativePrecision = relativePrecision;
        this.maximalTolerance = maximalTolerance;
    }

    public NumeralsConfiguration() {
        this(5e-7, 0.05);
    }

    public static NumeralsConfiguration get() {
        return ConfigurationService.getConfigurationAspect(NumeralsConfiguration.class);
    }

    @Override
    public List<Class<?>> associatedWith() {
        return List.of(Numerals.class);
    }
}

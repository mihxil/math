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
package org.meeuw.jupiter;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

import org.meeuw.math.text.configuration.AngleConfiguration;

/**
 * Configures {@link org.meeuw.math.text.configuration.NumberConfiguration} and optionally
 * also {@link org.meeuw.math.text.configuration.AngleConfiguration},
 * {@code org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration}
 * @since 0.19
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface WithNumberConfiguration {

    int maxPrecision() default 50;

    int maxScale() default 10_000;


    AngleConfiguration.Unit angles() default AngleConfiguration.Unit.DEGREES;

    /**
     * See org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration
     * @return
     */
    String rationals() default "INTEGER_AND_FRACTION";

}

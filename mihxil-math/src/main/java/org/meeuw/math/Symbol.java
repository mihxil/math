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
package org.meeuw.math;

import java.lang.annotation.*;

/**
 * The symbol of a field of an object in its {@link Formula formulas}: e.g. {@code r} for a radius. The public method with
 * the same name as the field gives its value. It can also be on a public method without parameters, of which the value
 * is not a field, like an angle in radians.
 * <p>
 * Or it is on a parameter of a method with a formula: then the formula is in the symbols of its parameters (and of the
 * object, if it has any), like {@code sqrt(Δa^2 + Δb^2)} for a method with the parameters {@code @Symbol("Δa")} and
 * {@code @Symbol("Δb")}.
 *
 * @since 1.1
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
public @interface Symbol {

    /**
     * The symbol, as it is written in the formulas, like {@code r}, {@code r1} or {@code Δa}.
     */
    String value();
}

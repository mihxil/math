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
package org.meeuw.math.abstractalgebra;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The methods without parameters of the classes of structures, by name, as {@link AlgebraicStructure#getConstant(String)}
 * looks them up: looking them up again, by reflection, and failing with an exception for names that are not of such a
 * method, like those of variables, took most of the time of symbolic calculations.
 *
 * @since 1.1
 */
final class ConstantMethods {

    private static final ClassValue<Map<String, Optional<Method>>> METHODS = new ClassValue<>() {
        @Override
        protected Map<String, Optional<Method>> computeValue(Class<?> type) {
            return new ConcurrentHashMap<>();
        }
    };

    private ConstantMethods() {
        // no instances
    }

    static Optional<Method> of(Class<?> type, String name) {
        return METHODS.get(type).computeIfAbsent(name, n -> {
            try {
                return Optional.of(type.getMethod(n));
            } catch (NoSuchMethodException e) {
                return Optional.empty();
            }
        });
    }
}

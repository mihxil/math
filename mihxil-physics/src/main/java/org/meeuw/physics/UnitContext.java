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

import java.util.Set;

/**
 * Describes what is being measured, as a set of free-form tags (e.g. {@code "shoes"}, {@code "nutrition"}).
 * Used by {@link UnitPreferences} to choose the most suitable unit.
 *
 * @since 1.0
 */
public record UnitContext(Set<String> tags) {

    /** The context without any information. */
    public static final UnitContext NONE = new UnitContext(Set.of());

    public UnitContext {
        tags = Set.copyOf(tags);
    }

    public static UnitContext of(String... tags) {
        return new UnitContext(Set.of(tags));
    }
}

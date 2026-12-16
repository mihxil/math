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

import lombok.*;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.meeuw.configuration.ConfigurationAspect;

/**
 * Configuration of the user's preferred {@link SystemOfMeasurements}, and of how {@link Units} are {@link Notation written}.
 * <p>
 * It is used by {@link UnitsParser} to resolve symbols that are ambiguous between systems (like {@code gal}, which
 * is a different volume in the US and in Britain), and by {@link PhysicalNumber#toPreferredUnits()}, which also takes the configured
 * {@link #getContext() context} into account.
 * <p>
 * The system is held by name, so that the aspect stays serializable.
 *
 * @since 1.0
 */
@ToString
@EqualsAndHashCode
public class UnitsConfiguration implements ConfigurationAspect {

    /**
     * The {@link SystemOfMeasurements#getName() name} of the preferred system, or empty if there is no preference.
     */
    @Getter
    @With
    private final String preferredSystemName;

    /**
     * The tags of the context in which units are preferred, see {@link UnitContext} and {@link SystemOfMeasurements#getPreferences()}.
     */
    @Getter
    @With
    private final Set<String> contextTags;

    /**
     * How units with negative exponents are written.
     * @since 1.1
     */
    @Getter
    @With
    private final Notation notation;

    public UnitsConfiguration() {
        this("", Set.of(), Notation.NEGATIVE_POWERS);
    }

    @lombok.Builder
    private UnitsConfiguration(String preferredSystemName, Set<String> contextTags, Notation notation) {
        this.preferredSystemName = preferredSystemName == null ? "" : preferredSystemName;
        this.contextTags = contextTags == null ? Set.of() : Set.copyOf(contextTags);
        this.notation = notation == null ? Notation.NEGATIVE_POWERS : notation;
    }

    public UnitsConfiguration withContext(UnitContext context) {
        return withContextTags(context.tags());
    }

    public UnitContext getContext() {
        return new UnitContext(contextTags);
    }

    public UnitsConfiguration withPreferredSystem(SystemOfMeasurements<?> system) {
        return withPreferredSystemName(system == null ? "" : system.getName());
    }

    /**
     * The preferred system, if configured and known.
     */
    public Optional<SystemOfMeasurements<?>> getPreferredSystem() {
        if (preferredSystemName.isEmpty()) {
            return Optional.empty();
        }
        return SystemsOfMeasurements.INSTANCE.stream()
            .filter(s -> s.getName().equals(preferredSystemName))
            .findFirst();
    }

    @Override
    public List<Class<?>> associatedWith() {
        return List.of(SystemOfMeasurements.class, UnitsParser.class);
    }

    /**
     * How units with negative exponents are written. All notations can be parsed by {@link UnitsParser}.
     *
     * @since 1.1
     */
    public enum Notation {

        /**
         * As negative powers, in the order in which the units are defined. E.g. {@code m·s⁻¹} or {@code J·mol⁻¹·K⁻¹}.
         */
        NEGATIVE_POWERS,

        /**
         * After a division sign, as positive powers. E.g. {@code m/s} or {@code J/(mol·K)}. If there are no units with a positive exponent,
         * it starts with the division sign: {@code /s}.
         */
        DIVISION
    }
}

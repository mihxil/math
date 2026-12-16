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

import lombok.Getter;

import java.util.Locale;

/**
 * What is being measured, or for which purpose. Used by {@link UnitPreferences} to choose the most suitable unit.
 * <p>
 * These are not specific for a {@link SystemOfMeasurements}. A system that has no special units for a context just ignores it.
 * <p>
 * Several contexts can be used at the same time. Often they are about different {@link Quantity quantities}, like {@link #NUTRITION}
 * and {@link #ROAD}, and then don't influence each other. If they are about the same one, like {@link #ROAD} and {@link #SEA}, the first
 * one wins.
 * <p>
 * This is an enum since 1.1. Before that, it was a set of free-form tags.
 *
 * @since 1.0
 */
@Getter
public enum UnitContext {

    /**
     * No specific context. The preferences for this one always apply, if there are none for the actual context.
     */
    NONE("no specific context"),

    NUTRITION("energy of food"),
    COOKING("volumes and temperatures in recipes"),
    FUEL("volumes of fuel"),
    SHOES("lengths of shoes and feet"),
    CLOTH("lengths of cloth"),
    LAND("distances on land that is measured"),
    FARMING("areas of fields"),
    ROAD("distances and speeds on the road"),
    SEA("distances and speeds at sea"),
    AIR("distances and speeds in aviation"),
    TIRES("pressure of tires"),
    WEATHER("temperature, air pressure and wind"),
    ASTRONOMY("distances and masses in space"),
    PERSON("height, mass, age and temperature of people"),
    PUB("volumes of drinks"),
    PHARMACY("masses of medicines"),
    TRADE("masses of goods");

    /**
     * A few words about the quantities for which this context makes a difference.
     * @since 1.1
     */
    private final String description;

    UnitContext(String description) {
        this.description = description;
    }

    /**
     * The name in lower case, to present to users.
     * @since 1.1
     */
    public String getName() {
        return name().toLowerCase(Locale.ROOT);
    }
}

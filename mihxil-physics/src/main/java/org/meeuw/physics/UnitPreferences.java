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

import java.util.*;

import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * Chooses the preferred {@link Units} for a {@link Quantity} in a {@link UnitContext}.
 * <p>
 * A number of {@link Rule rules} are consulted; the most specific matching rule (the one requiring most tags) wins, and for equally
 * specific rules the one declared last. If no rule matches, the {@link #getFallback() fallback system of measurements} decides.
 *
 * @since 1.0
 */
public class UnitPreferences {

    @Getter
    private final SystemOfMeasurements<?> fallback;
    private final List<Rule> rules;

    private UnitPreferences(SystemOfMeasurements<?> fallback, List<Rule> rules) {
        this.fallback = fallback;
        this.rules = List.copyOf(rules);
    }

    /**
     * Starts building preferences that fall back on the given system of measurements.
     */
    public static Builder on(SystemOfMeasurements<?> fallback) {
        return new Builder(fallback);
    }

    /**
     * All tags occurring in the rules, i.e. the contexts that make a difference.
     */
    public SortedSet<String> getTags() {
        SortedSet<String> result = new TreeSet<>();
        rules.forEach(r -> result.addAll(r.requiredTags()));
        return Collections.unmodifiableSortedSet(result);
    }

    /**
     * The preferred units for one quantity in the given context.
     */
    public @NonNull Units unitFor(Quantity quantity, UnitContext context) {
        return unitFor(List.of(quantity), context);
    }

    /**
     * The preferred units given a number of quantities that might apply (e.g. 'length' and 'distance' for meters). The most specific
     * rule for any of them wins. If none matches, the fallback system is asked for the first quantity.
     * <p>
     * If the winning rule offers more than one unit, the first one is used. See {@link #unitFor(Collection, UnitContext, double)}
     *
     * @throws IllegalArgumentException if no quantities are given
     */
    public @NonNull Units unitFor(Collection<Quantity> quantities, UnitContext context) {
        return unitFor(quantities, context, Double.NaN);
    }

    /**
     * Like {@link #unitFor(Collection, UnitContext)}, but if the winning rule {@link Builder#preferOneOf offers several units}, the
     * one that fits the magnitude of the value best is chosen: the largest unit in which the value is at least 1, or the
     * smallest unit if there is none.
     *
     * @param siValue the value to present, in SI units. {@code NaN} if not known.
     */
    public @NonNull Units unitFor(Collection<Quantity> quantities, UnitContext context, double siValue) {
        if (quantities.isEmpty()) {
            throw new IllegalArgumentException("No quantities given");
        }
        Rule best = null;
        for (Rule rule : rules) {
            if (quantities.contains(rule.quantity()) && context.tags().containsAll(rule.requiredTags())
                && (best == null || rule.requiredTags().size() >= best.requiredTags().size())) {
                best = rule;
            }
        }
        return best != null ? best.choose(siValue) : fallback.forQuantity(quantities.iterator().next());
    }

    /**
     * One preference: for this quantity, and if the context has all of these tags, use one of these units. The units are
     * ordered from small to large, except that the first of the original list is used if the value is unknown.
     */
    public record Rule(Quantity quantity, Set<String> requiredTags, List<Units> units) {

        Units choose(double siValue) {
            if (units.size() == 1 || Double.isNaN(siValue)) {
                return units.get(0);
            }
            List<Units> bySize = units.stream()
                .sorted(Comparator.comparingDouble(u -> u.getSIFactor().doubleValue()))
                .toList();
            for (int i = bySize.size() - 1; i > 0; i--) {
                Units candidate = bySize.get(i);
                double value = (siValue - candidate.getSIOffset().doubleValue()) / candidate.getSIFactor().doubleValue();
                if (Math.abs(value) >= 1) {
                    return candidate;
                }
            }
            return bySize.get(0);
        }
    }

    public static class Builder {
        private final SystemOfMeasurements<?> fallback;
        private final List<Rule> rules = new ArrayList<>();

        private Builder(SystemOfMeasurements<?> fallback) {
            this.fallback = fallback;
        }

        /**
         * @param requiredTags the tags the context must have for this rule to apply. If none, the rule always applies.
         * @throws DimensionsMismatchException if the units don't match the dimensions of the quantity
         */
        public Builder prefer(Quantity quantity, Units units, String... requiredTags) {
            return preferOneOf(quantity, List.of(units), requiredTags);
        }

        /**
         * Prefers one of the given units, depending on the magnitude of the value, see {@link UnitPreferences#unitFor(Collection, UnitContext, double)}.
         *
         * @throws DimensionsMismatchException if any of the units doesn't match the dimensions of the quantity
         */
        public Builder preferOneOf(Quantity quantity, List<? extends Units> candidates, String... requiredTags) {
            if (candidates.isEmpty()) {
                throw new IllegalArgumentException("No units given");
            }
            for (Units units : candidates) {
                if (! units.getPhysicalDimensions().equals(quantity.getDimensionalAnalysis().getPhysicalDimensions())) {
                    throw new DimensionsMismatchException(units + " is not a unit of " + quantity.getName());
                }
            }
            rules.add(new Rule(quantity, Set.of(requiredTags), List.copyOf(candidates)));
            return this;
        }

        public UnitPreferences build() {
            return new UnitPreferences(fallback, rules);
        }
    }
}

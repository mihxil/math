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
import java.util.stream.Stream;

import org.checkerframework.checker.nullness.qual.NonNull;

/**
 * Chooses the preferred {@link Units} for a {@link Quantity} in a {@link UnitContext}.
 * <p>
 * A number of {@link Rule rules} are consulted. If there are several contexts, they are tried in the given order, and after that the rules
 * without a context. The first one with a rule for the quantity wins, so contexts without rules for it are ignored. If there are several
 * rules for the same context, the one declared last is used. If no rule matches at all, the
 * {@link #getFallback() fallback system of measurements} decides.
 *
 * @since 1.0
 */
public class UnitPreferences {

    @Getter
    private final SystemOfMeasurements<?> fallback;
    /**
     * Whether only the rules are preferences, see {@link Builder#onlyRules()}.
     * @since 1.1
     */
    @Getter
    private final boolean onlyRules;
    private final List<Rule> rules;

    private UnitPreferences(SystemOfMeasurements<?> fallback, boolean onlyRules, List<Rule> rules) {
        this.fallback = fallback;
        this.onlyRules = onlyRules;
        this.rules = List.copyOf(rules);
    }

    /**
     * Starts building preferences that fall back on the given system of measurements.
     */
    public static Builder on(SystemOfMeasurements<?> fallback) {
        return new Builder(fallback);
    }

    /**
     * The contexts that make a difference, i.e. the ones that occur in the rules.
     *
     * @since 1.1
     */
    public Set<UnitContext> getContexts() {
        Set<UnitContext> result = EnumSet.noneOf(UnitContext.class);
        rules.forEach(r -> result.addAll(r.contexts()));
        result.remove(UnitContext.NONE);
        return Collections.unmodifiableSet(result);
    }

    /**
     * The preferred units for one quantity in the given contexts.
     */
    public @NonNull Units unitFor(Quantity quantity, UnitContext... contexts) {
        return unitFor(List.of(quantity), contexts);
    }

    /**
     * The preferred units given a number of quantities that might apply (e.g. 'length' and 'distance' for meters). A rule for any of
     * them is used. If none matches, the fallback system is asked for the first quantity.
     * <p>
     * If the winning rule offers more than one unit, the first one is used. See {@link #unitFor(Collection, double, UnitContext...)}
     *
     * @param contexts the most important one first
     * @throws IllegalArgumentException if no quantities are given
     */
    public @NonNull Units unitFor(Collection<Quantity> quantities, UnitContext... contexts) {
        return unitFor(quantities, Double.NaN, contexts);
    }

    /**
     * Like {@link #unitFor(Collection, UnitContext...)}, but if the winning rule {@link Builder#preferOneOf offers several units}, the
     * one that fits the magnitude of the value best is chosen: the largest unit in which the value is at least 1, or the
     * smallest unit if there is none.
     *
     * @param siValue  the value to present, in SI units. {@code NaN} if not known.
     * @param contexts the most important one first
     */
    public @NonNull Units unitFor(Collection<Quantity> quantities, double siValue, UnitContext... contexts) {
        if (quantities.isEmpty()) {
            throw new IllegalArgumentException("No quantities given");
        }
        return ruleUnitFor(quantities, siValue, contexts)
            .orElseGet(() -> fallback(quantities.iterator().next()));
    }

    private Units fallback(Quantity quantity) {
        return onlyRules ? fallback.forPhysicalDimensions(quantity.getDimensionalAnalysis()) : fallback.forQuantity(quantity);
    }

    /**
     * Like {@link #unitFor(Collection, double, UnitContext...)}, but empty if there is no rule, so the fallback system would decide.
     *
     * @since 1.1
     */
    public Optional<Units> ruleUnitFor(Collection<Quantity> quantities, double siValue, UnitContext... contexts) {
        return Stream.concat(Arrays.stream(contexts), Stream.of(UnitContext.NONE))
            .flatMap(context -> rule(quantities, context).stream())
            .findFirst()
            .map(rule -> rule.choose(siValue));
    }

    private Optional<Rule> rule(Collection<Quantity> quantities, UnitContext context) {
        return rules.stream()
            .filter(rule -> rule.contexts().contains(context) && quantities.contains(rule.quantity()))
            .reduce((first, second) -> second);
    }

    /**
     * One preference: for this quantity, in any of these contexts, use one of these units. The units are
     * ordered from small to large, except that the first of the original list is used if the value is unknown.
     */
    public record Rule(Quantity quantity, Set<UnitContext> contexts, List<Units> units) {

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
        private boolean onlyRules = false;

        private Builder(SystemOfMeasurements<?> fallback) {
            this.fallback = fallback;
        }

        /**
         * @param contexts the contexts in which this applies. If none, it always applies (unless there is a preference for the actual context).
         * @throws DimensionsMismatchException if the units don't match the dimensions of the quantity
         */
        public Builder prefer(Quantity quantity, Units units, UnitContext... contexts) {
            return preferOneOf(quantity, List.of(units), contexts);
        }

        /**
         * Prefers one of the given units, depending on the magnitude of the value, see {@link UnitPreferences#unitFor(Collection, double, UnitContext...)}.
         *
         * @throws DimensionsMismatchException if any of the units doesn't match the dimensions of the quantity
         */
        public Builder preferOneOf(Quantity quantity, List<? extends Units> candidates, UnitContext... contexts) {
            if (candidates.isEmpty()) {
                throw new IllegalArgumentException("No units given");
            }
            for (Units units : candidates) {
                if (! units.getPhysicalDimensions().equals(quantity.getDimensionalAnalysis().getPhysicalDimensions())) {
                    throw new DimensionsMismatchException(units + " is not a unit of " + quantity.getName());
                }
            }
            rules.add(new Rule(quantity, contexts.length == 0 ? Set.of(UnitContext.NONE) : Set.copyOf(Arrays.asList(contexts)), List.copyOf(candidates)));
            return this;
        }

        /**
         * Normally, if there is no rule, the {@link SystemOfMeasurements#forQuantity(Quantity) first unit that the system has for the
         * quantity} is used. With this, values are then just converted to the system, as if there are no preferences. This is useful for
         * a system like SI, which also has units that are only used in specific situations, like the knot.
         *
         * @since 1.1
         */
        public Builder onlyRules() {
            this.onlyRules = true;
            return this;
        }

        public UnitPreferences build() {
            return new UnitPreferences(fallback, onlyRules, rules);
        }
    }
}

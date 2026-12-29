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
package org.meeuw.test.physics;

import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.meeuw.math.FormulaEvaluator;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.physics.*;
import org.meeuw.physics.atomic.AtomicUnits;
import org.meeuw.physics.natural.NaturalUnits;
import org.meeuw.physics.planck.Planck;
import org.meeuw.physics.planck.PlanckSystem;
import org.meeuw.physics.si.SIUnit;
import org.meeuw.physics.stoney.StoneyUnits;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The units of the systems of measurements that have a {@link org.meeuw.math.Formula formula}, in the
 * {@link PhysicalConstant physical constants}, agree with it, within the uncertainties.
 */
class UnitFormulasTest {

    private static final FormulaEvaluator EVALUATOR = FormulaEvaluator.get().orElseThrow();
    private static final Map<String, Object> CONSTANTS = Formulas.constants(PhysicalConstant.class);

    private static RealNumber evaluate(String formula) {
        return EVALUATOR.evaluate(formula, RealField.INSTANCE,
            name -> Optional.ofNullable(CONSTANTS.get(name)).map(value -> ((PhysicalConstant) value).get())
        );
    }

    /**
     * The base units, whose {@code getSIFactor()} has a formula.
     */
    @ParameterizedTest
    @CsvSource({
        "Planck,       5",
        "PlanckSystem, 1",
        "StoneyUnits,  1",
        "AtomicUnits,  1",
    })
    void baseUnits(String name, int expected) {
        SystemOfMeasurements<?> system = switch (name) {
            case "Planck" -> Planck.INSTANCE;
            case "PlanckSystem" -> PlanckSystem.INSTANCE;
            case "StoneyUnits" -> StoneyUnits.INSTANCE;
            case "AtomicUnits" -> AtomicUnits.INSTANCE;
            default -> throw new IllegalArgumentException(name);
        };
        int checked = 0;
        for (Unit<?> unit : system.getBaseUnits()) {
            if (!(unit instanceof Enum<?> constant)) {
                continue;
            }
            Optional<Formulas.Known> formula = Formulas.of(constant, "getSIFactor");
            if (formula.isEmpty()) {
                continue;
            }
            RealNumber evaluated = evaluate(formula.get().formula());
            assertThat(evaluated.eq(unit.getSIFactor()))
                .as(unit + ": " + formula.get().formula() + " = " + evaluated + " ≠ " + unit.getSIFactor())
                .isTrue();
            checked++;
        }
        assertThat(checked).isEqualTo(expected);
    }

    /**
     * The SI value of one eV to the power of the SI base unit with the dimension, in {@link NaturalUnits}.
     */
    @ParameterizedTest
    @CsvSource({
        "LENGTH,      m",
        "MASS,        kg",
        "TIME,        s",
        "CURRENT,     A",
        "TEMPERATURE, K",
    })
    void naturalUnits(String field, String siUnit) throws NoSuchFieldException {
        String formula = Formulas.of(NaturalUnits.class.getDeclaredField(field)).orElseThrow().formula();
        RealNumber evaluated = evaluate(formula);
        RealNumber siFactor = NaturalUnits.INSTANCE.forPhysicalDimensions(SIUnit.valueOf(siUnit).getDimensions()).getSIFactor();
        assertThat(evaluated.eq(siFactor))
            .as(field + ": " + formula + " = " + evaluated + " ≠ " + siFactor)
            .isTrue();
    }
}

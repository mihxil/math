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

import lombok.extern.java.Log;

import java.util.*;

import org.junit.jupiter.api.Test;

import org.meeuw.math.FormulaEvaluator;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.physics.PhysicalConstant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@link org.meeuw.math.Formula formulas} of the physical constants that follow from others agree with their
 * values, within the uncertainties.
 */
@Log
class PhysicalConstantFormulasTest {

    @Test
    void formulas() {
        FormulaEvaluator evaluator = FormulaEvaluator.get().orElseThrow();
        Map<String, Object> constants = Formulas.constants(PhysicalConstant.class);
        int checked = 0;
        for (PhysicalConstant constant : PhysicalConstant.all()) {
            Optional<Formulas.Known> formula = constant.formula();
            if (formula.isEmpty()) {
                continue;
            }
            RealNumber evaluated = evaluator.evaluate(formula.get().formula(), RealField.INSTANCE,
                name -> Optional.ofNullable(constants.get(name)).map(value -> ((PhysicalConstant) value).get())
            );
            String description = constant.getName() + ": " + constant.getSymbol() + " = "
                + ExpressionFormatter.unicode(AST.formula(formula.get().formula(), RealField.INSTANCE)) + " = " + evaluated;
            log.info(description);
            assertThat(evaluated.eq(constant.get())).as(description + " ≠ " + constant.get()).isTrue();
            assertThat(formula.get().sources()).as(description).isNotEmpty();
            checked++;
        }
        assertThat(checked).isEqualTo(19);
    }

    @Test
    void formula() {
        assertThat(PhysicalConstant.h.formula()).isEmpty();
        assertThat(PhysicalConstant.hbar.formula().orElseThrow().formula()).isEqualTo("h / (2 * pi)");
    }

    /**
     * Its numbers are written as they are in the formula, whatever the configuration says how many digits to show.
     */
    @Test
    void written() {
        String sigma = PhysicalConstant.sigma.formula().orElseThrow().formula();
        assertThat(ExpressionFormatter.unicode(AST.formula(sigma, RealField.INSTANCE))).isEqualTo("2 π⁵ kB⁴ / (15 h³ c²)");
        String alpha = PhysicalConstant.alpha.formula().orElseThrow().formula();
        assertThat(ExpressionFormatter.latex(AST.formula(alpha, RealField.INSTANCE))).isEqualTo("\\frac{e^{2}}{4 \\pi \\epsilon_{0} \\hbar c}");
    }
}

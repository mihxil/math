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
package org.meeuw.theories;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;

import org.meeuw.math.Formula;
import org.meeuw.math.FormulaEvaluator;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.numbers.Scalar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;

/**
 * Every {@link Formula formula} of an object gives what its method calculates: it is evaluated with the values of the
 * object's {@link org.meeuw.math.Symbol symbols}, in the structure of what the method returns. Also if it is an
 * {@link Formula#approximation() approximation}: then the method calculates that too.
 * <p>
 * Evaluating needs a {@link FormulaEvaluator}: add {@code mihxil-math-parser} as a test dependency.
 *
 * @param <E> the type of the objects
 * @since 1.1
 */
public interface FormulaTheory<E> extends BasicObjectTheory<E> {

    @Property
    default void formulas(@ForAll(DATAPOINTS) E object) throws ReflectiveOperationException {
        FormulaEvaluator evaluator = FormulaEvaluator.get()
            .orElseThrow(() -> new AssertionError("No " + FormulaEvaluator.class.getName() + " found, add mihxil-math-parser as a test dependency"));
        Map<String, Object> symbols = Formulas.symbols(object);
        Set<String> checked = new HashSet<>();
        for (Method method : object.getClass().getMethods()) {
            if (method.getParameterCount() != 0 || Modifier.isStatic(method.getModifiers()) || !checked.add(method.getName())) {
                continue;
            }
            Optional<String> formula = formula(object, method.getName());
            if (formula.isPresent()) {
                check(evaluator, object, formula.get(), method.invoke(object), symbols);
            }
        }
    }

    /**
     * The formula of the method of the object. By default as it is annotated on the method itself; override for
     * objects that have it elsewhere.
     */
    default Optional<String> formula(E object, String method) {
        return Formulas.of(object.getClass(), method).map(Formulas.Known::formula);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void check(FormulaEvaluator evaluator, E object, String formula, Object calculated, Map<String, Object> symbols) {
        assertThat(calculated).as(formula + " is about an algebraic element").isInstanceOf(AlgebraicElement.class);
        Object evaluated = evaluate(evaluator, formula, ((AlgebraicElement) calculated).getStructure(), symbols);
        String description = object + ": " + formula + " with " + symbols;
        if (calculated instanceof Scalar<?> scalar && evaluated instanceof Scalar<?> evaluatedScalar) {
            // calculated in another order, so only about the same
            assertThat(evaluatedScalar.doubleValue()).as(description).isCloseTo(scalar.doubleValue(), withinPercentage(1e-9));
        } else {
            assertThat(((AlgebraicElement) evaluated).eq((AlgebraicElement) calculated)).as(description + " = " + evaluated + " ≠ " + calculated).isTrue();
        }
    }

    private static <A extends AlgebraicElement<A>> A evaluate(FormulaEvaluator evaluator, String formula, AlgebraicStructure<A> structure, Map<String, Object> symbols) {
        return evaluator.evaluate(formula, structure,
            name -> Optional.ofNullable(symbols.get(name)).map(value -> in(structure, value))
        );
    }

    /**
     * The value of a symbol as an element of the structure: as it is, {@link ScalarFieldElement#complete()
     * completed}, or, if it is a number like an {@code int}, as the parser makes numbers: with
     * {@link AlgebraicStructure#fromString(String)}.
     */
    private static <A extends AlgebraicElement<A>> A in(AlgebraicStructure<A> structure, Object value) {
        Class<A> elementClass = structure.getElementClass();
        if (elementClass.isInstance(value)) {
            return elementClass.cast(value);
        }
        if (value instanceof ScalarFieldElement<?, ?> scalar && elementClass.isInstance(scalar.complete())) {
            return elementClass.cast(scalar.complete());
        }
        if (value instanceof Number number) {
            return structure.fromString(number.toString());
        }
        throw new AssertionError(value + " is not in " + structure);
    }
}

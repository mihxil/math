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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;

import org.meeuw.math.Formula;
import org.meeuw.math.FormulaEvaluator;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.MathException;
import org.meeuw.math.numbers.Scalar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;

/**
 * Every {@link Formula formula} of an object gives what its method calculates: it is evaluated with the values of the
 * object's {@link org.meeuw.math.Symbol symbols}, in the structure of what the method returns. Also if it is an
 * {@link Formula#approximation() approximation}: then the method calculates that too.
 * <p>
 * If the formula is of a {@link Formula#property() property} of what the method calculates, that is compared. A method
 * can have several, like one for each part of a complex number. Where the method is not defined, and throws a
 * {@link MathException}, like the logarithm of zero, there is nothing to check.
 * <p>
 * A method with parameters is called with the values that {@link #formulaArguments(Object, Method)} gives for the
 * symbols of its parameters, and its formula is evaluated with them too.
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
            if (Modifier.isStatic(method.getModifiers()) || method.isBridge()) {
                continue;
            }
            if (method.getParameterCount() == 0) {
                if (!checked.add(method.getName())) {
                    continue;
                }
                List<Formulas.Known> formulas = formulas(object, method.getName());
                if (!formulas.isEmpty()) {
                    Object calculated;
                    try {
                        calculated = method.invoke(object);
                    } catch (InvocationTargetException e) {
                        if (e.getCause() instanceof MathException) {
                            // not defined for this object, like the logarithm of zero: so neither is the formula
                            continue;
                        }
                        throw e;
                    }
                    for (Formulas.Known formula : formulas) {
                        check(evaluator, object, method, formula, formula.of(calculated), symbols);
                    }
                }
            } else {
                for (Formulas.Known formula : Formulas.all(method, method.getName())) {
                    checkWithArguments(evaluator, object, method, formula, symbols);
                }
            }
        }
    }

    /**
     * The formulas of the method of the object, like one for each {@link Formula#property() property} of what it
     * calculates. By default as they are annotated on the method itself; override for objects that have them
     * elsewhere.
     */
    default List<Formulas.Known> formulas(E object, String method) {
        return Formulas.all(object.getClass(), method);
    }

    /**
     * The values to call a method with parameters with, to check its formula: each by the
     * {@link org.meeuw.math.Symbol symbol} of its parameter. None by default, which fails the check of such a method:
     * override for objects that have them.
     */
    default Stream<Map<String, ?>> formulaArguments(E object, Method method) {
        return Stream.empty();
    }

    /**
     * The structure to evaluate the formula of the method in. By default that of what it calculates, which must be an
     * algebraic element then: override for methods that calculate something else, like a {@code double}.
     */
    default AlgebraicStructure<?> formulaStructure(E object, Method method, Object calculated) {
        assertThat(calculated).as(method + " calculates an algebraic element").isInstanceOf(AlgebraicElement.class);
        return ((AlgebraicElement<?>) calculated).getStructure();
    }

    /**
     * How much, in percents, the value of a formula may differ from what the method calculates, when that is a number.
     * They are calculated in another order, so by default only a little.
     */
    default double formulaTolerance() {
        return 1e-9;
    }

    private void checkWithArguments(FormulaEvaluator evaluator, E object, Method method, Formulas.Known formula, Map<String, Object> symbols) throws ReflectiveOperationException {
        List<String> parameters = Formulas.parameters(method);
        List<Map<String, ?>> arguments = formulaArguments(object, method).toList();
        assertThat(arguments).as("values to check " + formula.formula() + " of " + method + " with").isNotEmpty();
        for (Map<String, ?> values : arguments) {
            assertThat(values).as("values for " + method).containsKeys(parameters.toArray(String[]::new));
            Map<String, Object> all = new LinkedHashMap<>(symbols);
            all.putAll(values);
            Object calculated = method.invoke(object, parameters.stream().map(values::get).toArray());
            check(evaluator, object, method, formula, formula.of(calculated), all);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void check(FormulaEvaluator evaluator, E object, Method method, Formulas.Known formula, Object calculated, Map<String, Object> symbols) {
        AlgebraicStructure structure = formulaStructure(object, method, calculated);
        Object evaluated = evaluate(evaluator, formula, structure, symbols);
        String description = object + "." + method.getName() + ": " + formula.formula()
            + (formula.where().isEmpty() ? "" : " where " + String.join(", ", formula.where())) + " with " + symbols;
        if (evaluated instanceof Scalar<?> evaluatedScalar && (calculated instanceof Scalar<?> || calculated instanceof Number)) {
            // calculated in another order, so only about the same
            double value = calculated instanceof Scalar<?> scalar ? scalar.doubleValue() : ((Number) calculated).doubleValue();
            assertThat(evaluatedScalar.doubleValue()).as(description).isCloseTo(value, withinPercentage(formulaTolerance()));
        } else {
            assertThat(((AlgebraicElement) evaluated).eq((AlgebraicElement) calculated)).as(description + " = " + evaluated + " ≠ " + calculated).isTrue();
        }
    }
    private static <A extends AlgebraicElement<A>> A evaluate(FormulaEvaluator evaluator, Formulas.Known formula, AlgebraicStructure<A> structure, Map<String, Object> symbols) {
        return evaluator.evaluate(formula, structure,
            name -> Optional.ofNullable(symbols.get(name)).map(value -> in(structure, value))
        );
    }

    /**
     * The value of a symbol as an element of the structure: as it is, {@link ScalarFieldElement#complete()
     * completed}, or, if it is a number like an {@code int}, as the parser makes numbers: with
     * {@link AlgebraicStructure#fromString(String)}, written without an exponent.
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
            // without an exponent, like 1.0E-5, which the parser doesn't read
            return structure.fromString(new BigDecimal(number.toString()).toPlainString());
        }
        throw new AssertionError(value + " is not in " + structure);
    }
}

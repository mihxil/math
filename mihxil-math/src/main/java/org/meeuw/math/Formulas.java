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
package org.meeuw.math;

import java.lang.reflect.*;
import java.util.*;

import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.Link;

/**
 * Finds the {@link Formula formulas}, and the values of the {@link Symbol symbols} of objects and the symbols of the
 * parameters of methods, by reflection.
 *
 * @since 1.1
 */
public final class Formulas {

    private Formulas() {
    }

    /**
     * A formula as it is {@link Formula annotated}, with its sources.
     *
     * @param formula the formula, see {@link Formula#value()}
     * @param approximation see {@link Formula#approximation()}
     * @param sources the {@code @see} links of the Javadoc of where it is annotated, or, if there are none, of its class
     * @param property see {@link Formula#property()}
     * @param where see {@link Formula#where()}
     * @param operation see {@link Formula#operation()}
     */
    public record Known(String formula, boolean approximation, List<Link> sources, String property, List<String> where, List<String> operation) {

        public Known {
            where = List.copyOf(where);
            operation = List.copyOf(operation);
            definitions(where);
        }

        /**
         * The {@link #where() definitions}, by the names they define, in their order.
         *
         * @throws IllegalArgumentException if one is not a name, {@code =}, and an expression
         */
        public Map<String, String> definitions() {
            return definitions(where);
        }

        private static Map<String, String> definitions(List<String> where) {
            Map<String, String> result = new LinkedHashMap<>();
            for (String definition : where) {
                int is = definition.indexOf('=');
                String name = is < 0 ? "" : definition.substring(0, is).strip();
                if (name.isEmpty() || !name.chars().allMatch(Character::isLetterOrDigit) || !Character.isLetter(name.charAt(0))) {
                    throw new IllegalArgumentException("Not a definition like 'x = 1 + y': '" + definition + "'");
                }
                result.put(name, definition.substring(is + 1).strip());
            }
            return result;
        }

        /**
         * What the formula is of, of what the method calculated: that itself, or its {@link Formula#property()}.
         *
         * @throws IllegalStateException if it has no such property
         */
        public Object of(Object calculated) {
            if (property.isEmpty()) {
                return calculated;
            }
            try {
                return getter(calculated.getClass(), property).invoke(calculated);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("No public method " + property + "() or its getter in " + calculated.getClass(), e);
            }
        }
    }

    /**
     * The formula of the method, if it has one, on the element: on the method itself, or with {@link Formula#of()} its
     * name.
     *
     * @param element a method, or e.g. an enum constant
     * @param method the name of the method
     */
    public static Optional<Known> of(AnnotatedElement element, String method) {
        return all(element, method).stream().findFirst();
    }

    /**
     * All formulas of the method on the element, like one for each {@link Formula#property() property} of what it
     * calculates: the real and the imaginary part of a complex number.
     *
     * @param element a method, or e.g. an enum constant
     * @param method the name of the method
     * @see #of(AnnotatedElement, String)
     * @since 1.1
     */
    public static List<Known> all(AnnotatedElement element, String method) {
        String own = element instanceof Method m ? m.getName() : "";
        return Arrays.stream(element.getAnnotationsByType(Formula.class))
            .filter(f -> (f.of().isEmpty() ? own : f.of()).equals(method))
            .map(f -> new Known(f.value(), f.approximation(), sources(element), f.property(), List.of(f.where()), List.of(f.operation())))
            .toList();
    }

    /**
     * All formulas on the public method of the class without parameters.
     *
     * @param method the name of the method, like {@code exp}
     * @see #of(Class, String)
     * @since 1.1
     */
    public static List<Known> all(Class<?> clazz, String method) {
        try {
            return all(clazz.getMethod(method), method);
        } catch (NoSuchMethodException e) {
            return List.of();
        }
    }

    private static List<Link> sources(AnnotatedElement element) {
        List<Link> own = element instanceof Method m ? JavadocLinks.of(m)
            : element instanceof Field f ? JavadocLinks.of(f)
            : List.of();
        if (!own.isEmpty()) {
            return own;
        }
        return element instanceof Member member ? JavadocLinks.of(member.getDeclaringClass()) : List.of();
    }

    /**
     * The formula on the method itself, if it has one.
     */
    public static Optional<Known> of(Method method) {
        return of(method, method.getName());
    }

    /**
     * The {@link Symbol symbols} of the parameters of the method, in their order.
     *
     * @throws IllegalArgumentException if a parameter has none
     */
    public static List<String> parameters(Method method) {
        return Arrays.stream(method.getParameters())
            .map(parameter -> Optional.ofNullable(parameter.getAnnotation(Symbol.class))
                .map(Symbol::value)
                .orElseThrow(() -> new IllegalArgumentException("The parameter " + parameter + " of " + method + " has no symbol")))
            .toList();
    }

    /**
     * The formula on the public method of the class without parameters, if it has one.
     *
     * @param method the name of the method, like {@code volume}
     */
    public static Optional<Known> of(Class<?> clazz, String method) {
        try {
            return of(clazz.getMethod(method), method);
        } catch (NoSuchMethodException e) {
            return Optional.empty();
        }
    }

    /**
     * The formula of the method of the enum constant, if it has one.
     */
    public static Optional<Known> of(Enum<?> constant, String method) {
        try {
            return of(constant.getDeclaringClass().getField(constant.name()), method);
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * The formula of the value of a constant, a static field, if it has one: annotated on it without {@link Formula#of()}.
     * Its names are those of the other constants of its class, see {@link #constants(Class)}.
     */
    public static Optional<Known> of(Field constant) {
        return of(constant, "");
    }

    /**
     * The values of the public constants (static final fields) of the class, by their names: the names a
     * {@link #of(Field) formula of a constant} is in.
     */
    public static Map<String, Object> constants(Class<?> clazz) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Field field : clazz.getFields()) {
            int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) && Modifier.isFinal(modifiers)) {
                try {
                    result.put(field.getName(), field.get(null));
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return result;
    }

    /**
     * The values of the {@link Symbol symbols} of the object: of its fields (and those of its super classes) that are
     * annotated with one, given by the public methods with the same names, or else by their getters (like
     * {@code getReal()} for a field {@code real}). Then those of its public methods that are annotated with one.
     *
     * @return the values by symbol, in the order of the fields
     */
    public static Map<String, Object> symbols(Object object) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Class<?> c = object.getClass(); c != null; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                Symbol symbol = field.getAnnotation(Symbol.class);
                if (symbol != null) {
                    try {
                        result.put(symbol.value(), getter(object.getClass(), field.getName()).invoke(object));
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException("No public method " + field.getName() + "() or its getter for the symbol " + symbol.value() + " of " + object.getClass(), e);
                    }
                }
            }
        }
        for (Method method : object.getClass().getMethods()) {
            Symbol symbol = method.getAnnotation(Symbol.class);
            if (symbol != null && method.getParameterCount() == 0) {
                try {
                    result.put(symbol.value(), method.invoke(object));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Could not get the symbol " + symbol.value() + " of " + object + " from " + method, e);
                }
            }
        }
        return result;
    }

    private static Method getter(Class<?> clazz, String name) throws NoSuchMethodException {
        try {
            return clazz.getMethod(name);
        } catch (NoSuchMethodException e) {
            return clazz.getMethod("get" + Character.toUpperCase(name.charAt(0)) + name.substring(1));
        }
    }
}

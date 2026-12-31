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

import java.lang.annotation.*;

/**
 * The formula for what a method calculates, in the {@link Symbol symbols} of the object: e.g. {@code pi * r^2 * h} for
 * the volume of a cylinder, with radius {@code r} and height {@code h}.
 * <p>
 * It is written as the infix parser of {@code mihxil-math-parser} reads it: numbers, names, {@code +}, {@code -},
 * {@code *}, {@code /}, {@code ^}, functions like {@code sqrt(...)}, constants like {@code pi}, and parentheses. Names
 * ending in digits, like {@code r1}, are written with a subscript, {@code r₁}. That parser can also format it more
 * nicely, e.g. as {@code π r² h}, or in LaTeX, and evaluate it, so that a test can check that it gives what the method
 * calculates.
 * <p>
 * On the method itself, or, if a class has several kinds of objects, on the constant of the kind, with {@link #of()}
 * the name of the method. See {@link Formulas}. A method with parameters can have a formula too, if all its parameters
 * have a {@link Symbol}.
 * <p>
 * On a constant, a static field, without {@link #of()}, it is the formula of its value, in the names of the other
 * constants of its class: like {@code h / (2 * pi)} for the reduced Planck constant. See {@link Formulas#of(java.lang.reflect.Field)}.
 * <p>
 * Its sources are the {@code @see <a href="...">} links in the Javadoc of where it is: of the method or the constant, or,
 * if that has none, of its class.
 *
 * @since 1.1
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.FIELD})
@Repeatable(Formula.List.class)
public @interface Formula {

    /**
     * The formula.
     */
    String value();

    /**
     * The name of the method it is the formula of. Empty, the default, for the method it is on.
     */
    String of() default "";

    /**
     * Whether the formula is an approximation of what the method is about, like Ramanujan's of the perimeter of an
     * ellipse. Then the method calculates that approximation too.
     */
    boolean approximation() default false;

    /**
     * The property of what the method calculates that the formula is of, like {@code uncertainty} for the uncertainty
     * of an {@link org.meeuw.math.uncertainnumbers.UncertainNumber}: the value of its public method with that name, or
     * else of its getter. Empty, the default, for what the method calculates itself.
     */
    String property() default "";

    /**
     * Definitions of symbols that the formula uses, like {@code x = (1 + sqrt(5)) / 2}: for a part that would else
     * be repeated, or would make the formula too long to read. Each is a name, {@code =}, and an expression. They are
     * evaluated in their order, before the formula, so a definition may use the ones before it, and the symbols of the
     * object.
     */
    String[] where() default {};

    /**
     * The calculations that the formula is about, if it is not of what they calculate themselves, but of something
     * about it, like the uncertainty in {@code a + b} (and {@code a - b}), with which the formula
     * {@code sqrt(Δa^2 + Δb^2)} is to be read. Written like the formula, in the names of its symbols. Empty by default.
     */
    String[] operation() default {};

    /**
     * Several formulas, of several methods.
     */
    @Documented
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD, ElementType.FIELD})
    @interface List {
        Formula[] value();
    }
}

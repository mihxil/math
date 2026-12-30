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
package org.meeuw.math.demo;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.symbolic.Differentiator;
import org.meeuw.math.symbolic.Integrator;
import org.meeuw.math.symbolic.Simplifier;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;

/**
 * A notebook for the expression demo, a bit like that of Mathematica: what is entered is simplified, see
 * {@link Simplifier}, and it knows a few functions, written in the same way:
 * <ul>
 *     <li>{@code D[expression, x]}, the derivative to {@code x}, see {@link Differentiator},</li>
 *     <li>{@code Simplify[expression]}, which is what happens anyway,</li>
 *     <li>{@code Expand[expression]}, multiplied out, see {@link Simplifier#expand},</li>
 *     <li>{@code Factor[expression]}, as a product of factors, see {@link Simplifier#factor},</li>
 *     <li>{@code Together[expression]}, as one fraction, see {@link Simplifier#together},</li>
 *     <li>{@code N[expression]}, its value, if it has no variables.</li>
 * </ul>
 * They can be nested, like {@code D[D[x^3, x], x]}. The expressions are of {@link RealField real numbers}, and may
 * have any name as a variable, except those of constants, like {@code pi} and {@code e}.
 * <p>
 * Like {@link DateParser}, it runs in the browser, or is a REST service of the demo server.
 *
 * @since 1.1
 */
@Path("notebook")
public class Notebook {

    static final RealField FIELD = RealField.INSTANCE;

    private static final Pattern FUNCTION = Pattern.compile("(\\p{Alpha}+)\\s*\\[(.*)]", Pattern.DOTALL);

    /**
     * Only for JAX-RS, which makes an instance to call the {@link #evaluate service} on, though it is static.
     */
    public Notebook() {
    }

    /**
     * @param input what is entered, like {@code D[x^2 * sin(x), x]}
     * @return a JSON object with the result as MathML ({@code mathml}), in unicode ({@code text}), and as a formula that can be
     * entered again ({@code formula}), see {@link ExpressionFormatter}
     * @throws IllegalArgumentException if it can't be evaluated, with the reason
     */
    @GET
    @Path("evaluate")
    @Produces(MediaType.APPLICATION_JSON)
    public static String evaluate(@QueryParam("input") @DefaultValue("") String input) {
        Expression<RealNumber> result = expression(input);
        return Json.of(Json.fields(
            "mathml", ExpressionFormatter.mathml(result),
            "text", ExpressionFormatter.unicode(result),
            "formula", ExpressionFormatter.formula(result)
        ));
    }

    // tag::evaluate[]
    static Expression<RealNumber> expression(String input) {
        String trimmed = input.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Nothing entered");
        }
        Matcher function = FUNCTION.matcher(trimmed);
        if (!function.matches() || closing(trimmed, function.start(2) - 1) != trimmed.length() - 1) {
            return Simplifier.simplify(parse(trimmed), FIELD);
        }
        String name = function.group(1);
        if (name.equalsIgnoreCase("RootSum")) {
            // a sum over roots, which the parser reads
            return Simplifier.simplify(parse(trimmed), FIELD);
        }
        List<String> arguments = arguments(function.group(2));
        return switch (name) {
            case "Simplify" -> {
                arity(name, arguments, 1);
                yield expression(arguments.get(0));
            }
            case "D" -> {
                arity(name, arguments, 2);
                yield Differentiator.derivative(expression(arguments.get(0)), variable(arguments.get(1)), FIELD);
            }
            case "Integrate" -> {
                arity(name, arguments, 2);
                yield Integrator.integral(expression(arguments.get(0)), variable(arguments.get(1)), FIELD);
            }
            case "Expand" -> {
                arity(name, arguments, 1);
                yield Simplifier.expand(expression(arguments.get(0)), FIELD);
            }
            case "Factor" -> {
                arity(name, arguments, 1);
                yield Simplifier.factor(expression(arguments.get(0)), FIELD);
            }
            case "Together" -> {
                arity(name, arguments, 1);
                yield Simplifier.together(expression(arguments.get(0)), FIELD);
            }
            case "N" -> {
                arity(name, arguments, 1);
                yield new Value<>(value(expression(arguments.get(0))));
            }
            default -> throw new IllegalArgumentException("Unknown function " + name + ". Known are D, Expand, Factor, Integrate, N, Simplify and Together");
        };
    }
    // end::evaluate[]

    /**
     * The formula parsed, with its numbers exact, whatever the {@link UncertaintyConfiguration#getNotation() notation of
     * uncertainties} is ({@link UncertaintyConfiguration.Notation#ROUND_VALUE} would read {@code 2} as {@code 2 ± 0.5}).
     */
    private static Expression<RealNumber> parse(String formula) {
        try {
            return ConfigurationService.withAspect(UncertaintyConfiguration.class,
                c -> c.withNotation(UncertaintyConfiguration.Notation.PLUS_MINUS),
                () -> AST.formula(formula, FIELD)
            );
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Can't parse " + formula + ": " + e.getMessage(), e);
        }
    }

    private static RealNumber value(Expression<RealNumber> expression) {
        try {
            return expression.eval();
        } catch (RuntimeException e) {
            // like 'No value for x in x'
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    private static String variable(String argument) {
        String variable = argument.strip();
        if (!variable.matches("\\p{Alpha}\\w*")) {
            throw new IllegalArgumentException("Not a variable: " + variable);
        }
        return variable;
    }

    private static void arity(String name, List<String> arguments, int arity) {
        if (arguments.size() != arity) {
            throw new IllegalArgumentException(name + " needs " + arity + " argument" + (arity == 1 ? "" : "s") + ", not " + arguments.size());
        }
    }

    /**
     * Where the bracket that opens at {@code open} closes, or {@code -1}.
     */
    private static int closing(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[') {
                depth++;
            } else if (c == ']' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The arguments, separated by commas, but not those in brackets, like in {@code D[f[x, y], x]}.
     */
    static List<String> arguments(String text) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '(') {
                depth++;
            } else if (c == ']' || c == ')') {
                depth--;
            } else if (c == ',' && depth == 0) {
                result.add(text.substring(start, i));
                start = i + 1;
            }
        }
        result.add(text.substring(start));
        return result;
    }
}

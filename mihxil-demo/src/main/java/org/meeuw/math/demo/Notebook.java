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

import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.AlgebraicStructure;
import org.meeuw.math.abstractalgebra.algebraicnumbers.AlgebraicNumber;
import org.meeuw.math.abstractalgebra.algebraicnumbers.RealAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.AbstractComplexNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexAlgebraicNumbers;
import org.meeuw.math.abstractalgebra.complex.ComplexNumber;
import org.meeuw.math.abstractalgebra.complex.ComplexNumbers;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.BasicAlgebraicBinaryOperator;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;
import org.meeuw.math.symbolic.*;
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
 *     <li>{@code TrigExpand[expression]}, with sines and cosines of sums and multiples expanded, see
 *     {@link Simplifier#trigExpand},</li>
 *     <li>{@code TrigReduce[expression]}, with products and powers of sines and cosines as multiple angles, see
 *     {@link Simplifier#trigReduce},</li>
 *     <li>{@code Integrate[expression, x]}, the integral to {@code x}, see {@link Integrator},</li>
 *     <li>{@code N[expression]}, its value, if it has no variables,</li>
 *     <li>{@code Plot[expression, {x, a, b}]}, a plot of it, see {@link #plot(String, AlgebraicStructure)},</li>
 *     <li>{@code Solve[equation, x]}, the solutions of an equation, like {@code Solve[x^2 = 5]}, see {@link org.meeuw.math.symbolic.Solver}.</li>
 * </ul>
 * An equation, like {@code x^2 + 2 * x = 5}, can be entered too: both sides are evaluated.
 * They can be nested, like {@code D[D[x^3, x], x]}. The expressions are of {@link RealField real numbers}, and may
 * have any name as a variable, except those of constants, like {@code pi} and {@code e}. Or of the
 * {@link ComplexAlgebraicNumbers algebraic numbers}, if that is the {@code field}: then {@code i} is the imaginary unit,
 * numbers, also square roots, are exact, so {@code sqrt(2) * sqrt(8)} is {@code 4} and {@code sqrt(-4)} is
 * {@code 2 i}, and they are written with square roots and {@code i}. There are no functions like {@code sin} then, and
 * {@code N}, on its own, gives the value as a complex number of doubles, see {@link Simplifier#approximation}, also
 * of cube roots of complex numbers, that are not calculated exactly, like {@code ∛(-1 / 2 + √3 i / 2)} (in another
 * expression, it gives the exact value).
 * <p>
 * Like {@link DateParser}, it runs in the browser, or is a REST service of the demo server.
 *
 * @since 1.1
 */
@Path("notebook")
public class Notebook {

    static final RealField FIELD = RealField.INSTANCE;

    /**
     * The fields that expressions can be of, by the {@code field} that {@link #evaluate(String, String)} gets.
     */
    public static final Map<String, AlgebraicStructure<?>> FIELDS = Map.of(
        "real", RealField.INSTANCE,
        "complex", ComplexNumbers.INSTANCE,
        "real-algebraic", RealAlgebraicNumbers.INSTANCE,
        "algebraic", ComplexAlgebraicNumbers.INSTANCE
    );

    /**
     * A tip for the user. Its text has code between backticks, and examples that can be tried between dollars, like
     * {@code $D[x^2, x]$}: that are entered when clicked on the page. An example about another field than the real
     * numbers starts with its name and a bar, like {@code $algebraic|sqrt(2) * sqrt(8)$}.
     *
     * @param text     the text, with that markup, see {@link #plain(String)}
     * @param pageOnly whether it is only of use in the page, not on the command line
     * @since 1.1
     */
    public record Tip(String text, boolean pageOnly) {
    }

    /**
     * An example input, to be chosen from a list.
     *
     * @param input       what is entered
     * @param description what it shows, possibly empty
     * @param field       {@code null} if it is for any field. {@code real} if it needs functions like {@code sin}, so
     *                    that it is not for the algebraic numbers. Otherwise, the name of the only field it is
     *                    about, see {@link #FIELDS}
     * @since 1.1
     */
    public record Example(String input, String description, String field) {

        /**
         * Whether it makes sense when the numbers are of the given field.
         */
        public boolean applies(String to) {
            if ("real".equals(field)) {
                return !to.contains("algebraic");
            }
            return field == null || field.equals(to);
        }
    }

    /**
     * The tips about what can be entered. They are shown in the page, and by the command line, see {@link #tips()}.
     */
    public static final List<Tip> TIPS = List.of(
        tip("$D[x^2 * sin(x), x]$ is the derivative to `x`, and they can be nested: $D[D[x^3, x], x]$"),
        tip("$Integrate[x * exp(x), x]$ is an integral to `x` (without a constant), of quotients of polynomials, like $Integrate[1 / (x^2 + 1), x]$, of elementary functions, also times polynomials, of products of sines, cosines and exponentials, like $Integrate[exp(x) * sin(x), x]$, and of square roots of quadratics, like $Integrate[1 / sqrt(1 - x^2), x]$"),
        tip("`Expand[...]` multiplies it out, like $Expand[(x + 1)^3]$, and `Factor[...]` makes a product of factors of it, like $Factor[x^3 - x]$"),
        tip("`Together[...]` makes one fraction of it, like $Together[1 / x + 1 / (x + 1)]$"),
        tip("`TrigExpand[...]` expands sines and cosines of sums and multiples, like $TrigExpand[sin(3 * x)]$, and `TrigReduce[...]` makes products and powers of them into multiple angles, like $TrigReduce[sin(x)^2]$"),
        tip("`Solve[...]` gives the solutions of an equation, like $Solve[x^2 = 5]$: of real numbers the real ones, in ℚ̄ also the complex ones, like those of $Solve[x^3 = 2]$. With more variables, say for which: $Solve[a x^2 + b x + c = 0, x]$, and with functions, like $Solve[sin(x) = 1/2]$, of which there are infinitely many solutions. Systems of polynomial equations are solved too, in braces, like $Solve[{x^2 + y^2 = 1, x = y}]$, or with the variables to solve it for, like $Solve[{x + y = a, x - y = b}, {x, y}]$"),
        tip("`N[...]` gives the value, if there are no variables, like $N[sin(pi / 4)]$"),
        tip("`Plot[...]` draws it, like $Plot[sin(x)]$ (from -5 to 5), or more at once, in a range: $Plot[{sin(x), cos(x)}, {x, 0, 2 * pi}]$. On the command line it is written to a file"),
        tip("Factors can be multiplied without `*`, like in $2 x (x + 1)$, but `2 -x` is a subtraction."),
        tip("`%` is the last output, `%%` the one before, and `%3` is `Out[3]`."),
        new Tip("Clicking an output also enters it, and so does clicking an underlined example here.", true),
        new Tip("The arrow keys bring back what was entered before.", true),
        tip("The numbers are real, or, if you choose ℚ̄ (`algebraic`), algebraic: then `i` is the imaginary unit, numbers and their square roots are exact, like $algebraic|sqrt(2) * sqrt(8)$, which is `4`, and $algebraic|sqrt(-4)$, which is `2 i`, and they are written with square roots and `i`, and other roots, like $algebraic|2^(1 / 3)$, which is `∛2`. `Factor` then also splits into factors of degree 1, like $algebraic|Factor[x^2 + 1]$, `Solve` gives the roots of cubics also with cube roots of complex numbers, like those of $algebraic|Solve[x^3 - 3 x + 1 = 0]$, and `N` gives their values, like $algebraic|N[(-1/2 + sqrt(3) i/2)^(1/3) + (-1/2 - sqrt(3) i/2)^(1/3)]$. There are no functions like `sin` then."),
        tip("If you choose 𝔸ᵣ (`real-algebraic`), the numbers are the real algebraic numbers: exact too, but without `i`, so $real-algebraic|Solve[x^2 + 1 = 0]$ has no solutions, and $real-algebraic|Solve[x^5 = x + 1]$ has only one, which `N` calculates: $real-algebraic|N[Root[α^5 - α - 1, 1]]$."),
        tip("If you choose ℂ (`complex`), the numbers are complex, with `i`, like $complex|(1 + 2 i)^2$, but not exact, as in ℝ, and there are functions like `sin` and `exp`. `Solve` then gives all roots, like those of $complex|Solve[x^3 = 2]$.")
    );

    /**
     * Examples of what can be entered, to choose from.
     */
    public static final List<Example> EXAMPLES = List.of(
        example("2 x (x + 1) - x^2", "multiplied out and collected"),
        example("x / 3 + x / 6", ""),
        example("x * x^2 / x", ""),
        real("x * sin(x)^2 + x * cos(x)^2", "sin² + cos² = 1"),
        example("(x^3 - x) / (x^2 + x)", "common factors cancelled"),
        example("D[x^3 - 2 * x, x]", "a derivative"),
        real("D[x * sin(x), x]", "the product rule"),
        example("D[x / (x + 1), x]", "the quotient rule"),
        real("D[exp(-x^2 / 2), x]", "the chain rule"),
        example("D[x^x, x]", ""),
        real("D[D[sin(x) * cos(x), x], x]", "a second derivative"),
        example("D[a x^2 + b x + c, a]", "to another variable"),
        real("Integrate[x^2 * sin(x), x]", "an integral"),
        example("Integrate[1 / (x^2 - 1), x]", "an integral by partial fractions"),
        real("Integrate[x exp(x^2), x]", "an integral by substitution"),
        example("Integrate[x / (x^4 - 2), x]", "an integral with algebraic numbers"),
        example("Integrate[1 / (x^3 + x + 1), x]", "an integral as a sum over roots"),
        example("Expand[(x + 1)^3]", "multiplied out"),
        example("Factor[x^4 - 1]", "factors"),
        example("Factor[x^4 + 4]", "irreducible factors"),
        example("Factor[x^3 - x * y^2]", "factors of more variables"),
        example("Together[1 / x + 1 / (x + 1)]", "one fraction"),
        example("Solve[x^2 - x = 1]", "solutions of an equation"),
        example("Solve[a x^2 + b x + c = 0, x]", "the quadratic formula"),
        real("Solve[sqrt(x + 1) = x - 1]", "an equation with a square root"),
        real("Solve[sin(2 x) = 1]", "a trigonometric equation"),
        real("Solve[x^3 - 3 x + 1 = 0]", "a cubic with three real roots"),
        real("Solve[exp(2 x) - 3 exp(x) + 2 = 0]", "an equation in exp(x)"),
        example("Solve[{x^2 + y^2 = 4, x^2 - y = 2}]", "a system of equations"),
        new Example("Solve[x^4 = 16]", "in ℚ̄: complex solutions", "algebraic"),
        new Example("Solve[x^3 = 1]", "in ℂ: the roots of unity", "complex"),
        new Example("Solve[x^6 = 2]", "in 𝔸ᵣ: only real solutions", "real-algebraic"),
        real("N[sqrt(2) * pi]", "a value"),
        example("sqrt(8 * x^2) / (sqrt(2) - 1)", "square roots taken out"),
        example("16^(1 / 3) * 4^(1 / 3) + 2^(-1 / 3)", "cube roots"),
        real("exp(2 * ln(x) + y)", "e to the power of a logarithm"),
        real("sin(pi - x) + cos(5 * pi / 12)", "exact trigonometric values"),
        real("exp(x)^2 * exp(-x) * x^y / x", "powers together"),
        real("sin(x) / cos(x) + 2 * sin(x) * cos(x) + asin(1 / 2)", "trigonometric identities"),
        real("Plot[{sin(x), x - x^3 / 6}, {x, -pi, pi}]", "a plot"),
        real("Plot[tan(x)]", "a plot with asymptotes"),
        new Example("(1 + 2 * i)^2", "in ℚ̄: complex numbers", "algebraic"),
        new Example("Factor[x^4 + 1]", "in ℚ̄: factored into linear factors", "algebraic"),
        new Example("Factor[x^3 + x + 1]", "in ℚ̄: the roots of a cubic, by Cardano's formula", "algebraic"),
        new Example("sqrt(-4) + sqrt(2) * sqrt(8)", "in ℚ̄: exact square roots", "algebraic"),
        new Example("1 / (sqrt(2) + sqrt(3))", "in ℚ̄: a denominator without roots", "algebraic"),
        new Example("1 / (1 + 2^(1 / 3))", "in ℚ̄: a denominator without cube roots", "algebraic"),
        new Example("sqrt(3 + 4 * i)", "in ℚ̄: the square root of a complex number", "algebraic")
    );

    private static final Pattern TRY = Pattern.compile("\\$(?:(" + String.join("|", new TreeSet<>(FIELDS.keySet())) + ")\\|)?([^$]+)\\$");

    private static Tip tip(String text) {
        return new Tip(text, false);
    }

    private static Example example(String input, String description) {
        return new Example(input, description, null);
    }

    private static Example real(String input, String description) {
        return new Example(input, description, "real");
    }

    /**
     * The tips, as an array of texts with markup, see {@link Tip}, of which {@link #plain(String)} removes the markup.
     *
     * @return JSON
     */
    @GET
    @Path("tips")
    @Produces(MediaType.APPLICATION_JSON)
    public static String tips() {
        List<String> texts = new ArrayList<>();
        for (Tip tip : TIPS) {
            texts.add(tip.text());
        }
        return Json.of(texts);
    }

    /**
     * The {@link #EXAMPLES}, as an array of objects with {@code input}, {@code description}, and {@code field}, which
     * is {@code null}, {@code real} or the name of a field.
     *
     * @return JSON
     */
    @GET
    @Path("examples")
    @Produces(MediaType.APPLICATION_JSON)
    public static String examples() {
        List<Object> objects = new ArrayList<>();
        for (Example example : EXAMPLES) {
            objects.add(Json.fields("input", example.input(), "description", example.description(), "field", example.field()));
        }
        return Json.of(objects);
    }

    /**
     * The text of a tip, without its markup: the code and the examples are just text.
     */
    public static String plain(String tip) {
        return TRY.matcher(tip).replaceAll(match -> Matcher.quoteReplacement(match.group(2))).replace("`", "");
    }

    private static final Pattern FUNCTION = Pattern.compile("(\\p{Alpha}+)\\s*\\[(.*)]", Pattern.DOTALL);

    /**
     * Only for JAX-RS, which makes an instance to call the {@link #evaluate service} on, though it is static.
     */
    public Notebook() {
    }

    /**
     * @param input what is entered, like {@code D[x^2 * sin(x), x]}
     * @param field the field of the expressions: {@code real} (the default), {@code complex}, {@code real-algebraic},
     *              or {@code algebraic}, see {@link #FIELDS}
     * @return a JSON object with the result as MathML ({@code mathml}), in unicode ({@code text}), and as a formula that can be
     * entered again ({@code formula}), see {@link ExpressionFormatter}; or, of {@code Plot[...]}, with the plot as SVG
     * ({@code svg}), and what it is of ({@code text}), see {@link #plot(String, AlgebraicStructure)}
     * @throws IllegalArgumentException if it can't be evaluated, with the reason
     */
    @GET
    @Path("evaluate")
    @Produces(MediaType.APPLICATION_JSON)
    public static String evaluate(@QueryParam("input") @DefaultValue("") String input, @QueryParam("field") @DefaultValue("real") String field) {
        return Json.of(fields(result(input, field)));
    }

    private static Map<String, Object> fields(Result result) {
        if (result.svg() != null) {
            return Json.fields(
                "svg", result.svg(),
                "text", result.text()
            );
        }
        return Json.fields(
            "mathml", result.mathml(),
            "text", result.text(),
            "formula", result.formula()
        );
    }

    /**
     * An input of a notebook, with the field it was evaluated in, and what came out of it, see {@link #read(String)}
     * and {@link #write(List)}.
     *
     * @param input  as it was entered, possibly with {@code %}, see {@link #substituted(String, List)}
     * @param field  the field it was evaluated in, see {@link #FIELDS}
     * @param result what came out of it
     * @since 1.1
     */
    public record Cell(String input, String field, Result result) {
    }

    private static final Pattern PERCENT = Pattern.compile("%(\\d+|%*)");

    private static final Pattern FIELD_COMMAND = Pattern.compile(":\\s*field\\s+(\\S+)");

    /**
     * As in Mathematica, {@code %} is the last output, {@code %%} the one before, and {@code %n} {@code Out[n]}: they
     * are replaced by that output, in parentheses.
     *
     * @param text     what was entered
     * @param formulas the outputs before, as formulas, see {@link Result#formula()}, {@code null} for a plot
     * @throws IllegalArgumentException if there is no such output, or it is a plot
     * @since 1.1
     */
    public static String substituted(String text, List<String> formulas) {
        Matcher matcher = PERCENT.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String after = matcher.group(1);
            int n = after.matches("\\d+") ? Integer.parseInt(after) : formulas.size() - after.length();
            if (n < 1 || n > formulas.size()) {
                throw new IllegalArgumentException("There is no Out[" + n + "]");
            }
            String formula = formulas.get(n - 1);
            if (formula == null) {
                throw new IllegalArgumentException("Out[" + n + "] is a plot, not an expression");
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement("(" + formula + ")"));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * A notebook as text, that {@link #read(String)} reads again: each input on a line, as it was entered, after
     * {@code :field ...} if it is of another field than the one before, and followed by what came out of it, in
     * unicode, in a comment, like {@code # Out[1]= x² + 2 x}. Lines that start with {@code #} are comments. The command
     * line of the demo server reads the same: the text can be given to it as input, too.
     *
     * @since 1.1
     */
    public static String write(List<Cell> cells) {
        StringBuilder builder = new StringBuilder("# mihxil-math notebook\n");
        String field = null;
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            if (!cell.field().equals(field)) {
                field = cell.field();
                builder.append(":field ").append(field).append('\n');
            }
            builder.append(oneLine(cell.input())).append('\n');
            builder.append("# Out[").append(i + 1).append("]= ").append(oneLine(cell.result().text())).append('\n');
        }
        return builder.toString();
    }

    private static String oneLine(String text) {
        return text.replaceAll("\\s*\\R\\s*", " ");
    }

    /**
     * Reads a notebook that {@link #write(List)} wrote, and evaluates its inputs again, in the fields it says, starting
     * with the real numbers. What came out is not read: it is evaluated again.
     *
     * @throws IllegalArgumentException if an input can't be evaluated, or there is a command other than
     *                                  {@code :field}, with the number of the line
     * @since 1.1
     */
    public static List<Cell> read(String text) {
        List<Cell> cells = new ArrayList<>();
        List<String> formulas = new ArrayList<>();
        String field = "real";
        List<String> lines = text.lines().toList();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                if (line.startsWith(":")) {
                    Matcher command = FIELD_COMMAND.matcher(line);
                    if (!command.matches()) {
                        throw new IllegalArgumentException("Only :field can be in a notebook, not " + line);
                    }
                    if (!FIELDS.containsKey(command.group(1))) {
                        throw new IllegalArgumentException("Unknown field " + command.group(1) + ", known are " + new TreeSet<>(FIELDS.keySet()));
                    }
                    field = command.group(1);
                    continue;
                }
                Result result = result(substituted(line, formulas), field);
                cells.add(new Cell(line, field, result));
                formulas.add(result.formula());
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
            }
        }
        return cells;
    }

    /**
     * Reads a notebook, see {@link #read(String)}.
     *
     * @param text the notebook, as {@link #save(String)} gives it
     * @return a JSON array of its cells, each an object with the {@code input}, its {@code field}, and what came out, as
     * {@link #evaluate(String, String)} gives it
     * @throws IllegalArgumentException if it can't be read, with the reason
     * @since 1.1
     */
    @POST
    @Path("load")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.APPLICATION_JSON)
    public static String load(@FormParam("text") @DefaultValue("") String text) {
        List<Object> cells = new ArrayList<>();
        for (Cell cell : read(text)) {
            Map<String, Object> fields = Json.fields("input", cell.input(), "field", cell.field());
            fields.putAll(fields(cell.result()));
            cells.add(fields);
        }
        return Json.of(cells);
    }

    /**
     * A notebook as text, see {@link #write(List)}, that {@link #load(String)} reads again.
     *
     * @param cells a line for each cell: its field, its input, and what came out of it, in unicode, separated by tabs
     * @since 1.1
     */
    @POST
    @Path("save")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_PLAIN)
    public static String save(@FormParam("cells") @DefaultValue("") String cells) {
        List<Cell> list = new ArrayList<>();
        for (String line : cells.lines().toList()) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", 3);
            if (parts.length < 3) {
                throw new IllegalArgumentException("Not a field, an input and an output, separated by tabs: " + line);
            }
            list.add(new Cell(parts[1], parts[0], new Result(parts[2], null, null, null, null)));
        }
        return write(list);
    }

    /**
     * What comes out of an input: in unicode, as a formula that can be entered again, in LaTeX, and as MathML, see
     * {@link ExpressionFormatter}; or of a plot, the SVG, and, as its {@code text}, what it is of, and no formula.
     *
     * @param text    in unicode, like {@code x² sin(x)}
     * @param formula as it can be entered again, or {@code null} for a plot
     * @param latex   in LaTeX, or {@code null} for a plot
     * @param mathml  as MathML, or {@code null} for a plot
     * @param svg     the plot as SVG, or {@code null} if it is not one
     * @since 1.1
     */
    public record Result(String text, String formula, String latex, String mathml, String svg) {
    }

    /**
     * Evaluates an input, see {@link #evaluate(String, String)}. The command line of the demo server uses this too.
     *
     * @throws IllegalArgumentException if it can't be evaluated, with the reason
     * @since 1.1
     */
    public static Result result(String input, String field) {
        AlgebraicStructure<?> structure = FIELDS.get(field);
        if (structure == null) {
            throw new IllegalArgumentException("Unknown field " + field + ", known are " + new TreeSet<>(FIELDS.keySet()));
        }
        Optional<String[]> plot = plot(input, structure);
        if (plot.isPresent()) {
            return new Result(plot.get()[1], null, null, null, plot.get()[0]);
        }
        Optional<Expression<ComplexNumber>> numeric = numeric(input, structure);
        if (numeric.isPresent()) {
            return new Result(
                ExpressionFormatter.unicode(numeric.get()),
                ExpressionFormatter.formula(numeric.get()),
                ExpressionFormatter.latex(numeric.get()),
                ExpressionFormatter.mathml(numeric.get()),
                null);
        }
        Optional<Systems> system = system(input, structure);
        if (system.isPresent()) {
            List<List<Equation<?>>> solutions = system.get().solutions();
            List<String> integers = system.get().integers();
            return new Result(
                ExpressionFormatter.formatSolutions(solutions, integers, ExpressionFormatter.Style.UNICODE),
                ExpressionFormatter.formatSolutions(solutions, integers, ExpressionFormatter.Style.FORMULA),
                ExpressionFormatter.formatSolutions(solutions, integers, ExpressionFormatter.Style.LATEX),
                ExpressionFormatter.formatSolutions(solutions, integers, ExpressionFormatter.Style.MATHML),
                null);
        }
        Optional<Equations> equations = equations(input, structure);
        if (equations.isPresent()) {
            List<? extends Equation<?>> result = equations.get().equations();
            List<String> integers = equations.get().integers();
            if (result.size() == 1 && !solve(input)) {
                Equation<?> equation = result.get(0);
                return new Result(
                    ExpressionFormatter.format(equation, ExpressionFormatter.Style.UNICODE),
                    ExpressionFormatter.format(equation, ExpressionFormatter.Style.FORMULA),
                    ExpressionFormatter.format(equation, ExpressionFormatter.Style.LATEX),
                    ExpressionFormatter.format(equation, ExpressionFormatter.Style.MATHML),
                    null);
            }
            return new Result(
                ExpressionFormatter.format(result, integers, ExpressionFormatter.Style.UNICODE),
                ExpressionFormatter.format(result, integers, ExpressionFormatter.Style.FORMULA),
                ExpressionFormatter.format(result, integers, ExpressionFormatter.Style.LATEX),
                ExpressionFormatter.format(result, integers, ExpressionFormatter.Style.MATHML),
                null);
        }
        Expression<?> result = written(expression(input, structure), structure);
        return new Result(
            ExpressionFormatter.unicode(result),
            ExpressionFormatter.formula(result),
            ExpressionFormatter.latex(result),
            ExpressionFormatter.mathml(result),
            null);
    }

    /**
     * Of other numbers than the real ones, if {@code N[expression]} is entered on its own: the value of the expression
     * as a complex number of doubles, see {@link Simplifier#approximation}, as it can't be an algebraic number, and may
     * be a root of a polynomial, like {@code Root[α⁵ - α - 1, 2]}.
     *
     * @throws IllegalArgumentException if it has no such value, like if it has a variable
     */
    static Optional<Expression<ComplexNumber>> numeric(String input, AlgebraicStructure<?> field) {
        Matcher function = FUNCTION.matcher(input.strip());
        if (field == RealField.INSTANCE || !function.matches() || !function.group(1).equals("N")) {
            return Optional.empty();
        }
        List<String> arguments = arguments(function.group(2));
        arity("N", arguments, 1);
        Expression<?> expression = expression(arguments.get(0), field);
        ComplexNumber value = Simplifier.approximation(expression)
            .orElseThrow(() -> new IllegalArgumentException("No numerical value of " + ExpressionFormatter.unicode(written(expression, field))));
        return Optional.of(new Value<>(ComplexNumber.of(part(value.getReal()), part(value.getImaginary()))));
    }

    /**
     * The real or imaginary part of an approximation: {@code 0} if it is not larger than its uncertainty (that of the
     * rounding errors), like the imaginary part of the sum of two conjugate complex numbers, and exactly an integer if
     * it is one as a double, so that {@code 1 i} is written as {@code i}, and else the double.
     */
    private static RealNumber part(RealNumber part) {
        double value = Math.abs(part.getValue()) <= part.getUncertainty() ? 0 : part.getValue();
        return value == Math.rint(value) ? DoubleElement.exactly(value) : DoubleElement.of(value);
    }

    private static boolean solve(String input) {
        Matcher function = FUNCTION.matcher(input.strip());
        return function.matches() && function.group(1).equals("Solve");
    }

    /**
     * The solutions of a system of equations, if that is what is entered: {@code Solve[{x + y = 3, x - y = 1}]}, or
     * {@code Solve[{x + y = 3, x - y = 1}, {x, y}]}, with the variables to solve it for, see
     * {@link org.meeuw.math.symbolic.Solver#solve(List, List, AlgebraicStructure)}, written like the expressions.
     */
    @SuppressWarnings("unchecked")
    static <E extends AlgebraicElement<E>> Optional<Systems> system(String input, AlgebraicStructure<E> field) {
        String trimmed = input.strip();
        if (!solve(trimmed)) {
            return Optional.empty();
        }
        Matcher function = FUNCTION.matcher(trimmed);
        function.matches();
        List<String> arguments = arguments(function.group(2));
        Optional<List<String>> list = list(arguments.get(0));
        if (list.isEmpty()) {
            return Optional.empty();
        }
        if (arguments.size() > 2) {
            throw new IllegalArgumentException("Solve needs equations, and maybe the variables, like Solve[{x + y = 3, x - y = 1}, {x, y}], not " + arguments.size() + " arguments");
        }
        List<Equation<E>> equations = new ArrayList<>();
        for (String argument : list.get()) {
            equations.add(equation(argument, field)
                .orElseThrow(() -> new IllegalArgumentException("Not an equation: " + argument.strip() + ". Like Solve[{x + y = 3, x - y = 1}]")));
        }
        try {
            org.meeuw.math.symbolic.Solver.SystemSolutions<E> solutions;
            if (arguments.size() == 2) {
                List<String> variables = list(arguments.get(1)).orElse(List.of(arguments.get(1))).stream()
                    .map(Notebook::variable)
                    .toList();
                solutions = org.meeuw.math.symbolic.Solver.solve(equations, variables, field);
            } else {
                solutions = org.meeuw.math.symbolic.Solver.solve(equations, field);
            }
            List<List<Equation<?>>> result = new ArrayList<>();
            for (List<Equation<E>> solution : solutions.solutions()) {
                List<Equation<?>> written = new ArrayList<>();
                for (Equation<E> e : solution) {
                    written.add(new Equation<>((Expression<E>) written(e.left(), field), (Expression<E>) written(e.right(), field)));
                }
                result.add(written);
            }
            return Optional.of(new Systems(result, solutions.integers()));
        } catch (UnsupportedOperationException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /**
     * The elements of a list in braces, like {@code {x, y}}, if it is one.
     */
    private static Optional<List<String>> list(String text) {
        String stripped = text.strip();
        if (stripped.startsWith("{") && closing(stripped, 0, '{', '}') == stripped.length() - 1) {
            return Optional.of(arguments(stripped.substring(1, stripped.length() - 1)));
        }
        return Optional.empty();
    }

    /**
     * Equations, if that is what is entered: an equation, with both sides evaluated, like {@code x^2 = 5}, or its
     * solutions, {@code Solve[x^2 = 5]}, or {@code Solve[x^2 = 5, x]}, see {@link org.meeuw.math.symbolic.Solver}, written like the expressions.
     */
    /**
     * The solutions of a system, with the names of the variables in them that are any integer, like the {@code n} of
     * {@code {{x = 2 + i π n / ln(2), y = 1 + i π n / ln(2)}}}.
     */
    record Systems(List<List<Equation<?>>> solutions, List<String> integers) {
    }

    /**
     * Equations, with the names of the variables in them that are any integer, like the {@code n} of
     * {@code x = 2 π n}.
     */
    record Equations(List<? extends Equation<?>> equations, List<String> integers) {
    }

    @SuppressWarnings("unchecked")
    static <E extends AlgebraicElement<E>> Optional<Equations> equations(String input, AlgebraicStructure<E> field) {
        String trimmed = input.strip();
        List<Equation<E>> result;
        List<String> integers = List.of();
        if (solve(trimmed)) {
            Matcher function = FUNCTION.matcher(trimmed);
            function.matches();
            List<String> arguments = arguments(function.group(2));
            if (arguments.isEmpty() || arguments.size() > 2) {
                throw new IllegalArgumentException("Solve needs an equation, and maybe the variable, like Solve[x^2 = 5, x], not " + arguments.size() + " arguments");
            }
            Equation<E> equation = equation(arguments.get(0), field)
                .orElseThrow(() -> new IllegalArgumentException("Not an equation: " + arguments.get(0).strip() + ". Like Solve[x^2 = 5]"));
            try {
                org.meeuw.math.symbolic.Solver.Solutions<E> solutions = arguments.size() == 2
                    ? org.meeuw.math.symbolic.Solver.solve(equation, variable(arguments.get(1)), field)
                    : org.meeuw.math.symbolic.Solver.solve(equation, field);
                result = solutions.equations();
                integers = solutions.integers();
            } catch (UnsupportedOperationException e) {
                throw new IllegalArgumentException(e.getMessage(), e);
            }
        } else {
            Optional<Equation<E>> equation = equation(trimmed, field);
            if (equation.isEmpty()) {
                return Optional.empty();
            }
            result = List.of(equation.get());
        }
        return Optional.of(new Equations(
            result.stream().map(e -> new Equation<>((Expression<E>) written(e.left(), field), (Expression<E>) written(e.right(), field))).toList(),
            integers));
    }

    /**
     * The text as an equation, if it has one {@code =}, not in brackets, of both sides {@link #expression evaluated}. Also
     * if it is all in parentheses, like {@code %} is when the last output was an equation: {@code (x^2 = 5)}.
     */
    private static <E extends AlgebraicElement<E>> Optional<Equation<E>> equation(String text, AlgebraicStructure<E> field) {
        String stripped = text.strip();
        if (stripped.startsWith("(") && closing(stripped, 0, '(', ')') == stripped.length() - 1) {
            Optional<Equation<E>> inside = equation(stripped.substring(1, stripped.length() - 1), field);
            if (inside.isPresent()) {
                return inside;
            }
        }
        int depth = 0;
        int equals = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '(' || c == '{') {
                depth++;
            } else if (c == ']' || c == ')' || c == '}') {
                depth--;
            } else if (c == '=' && depth == 0) {
                if (equals >= 0) {
                    throw new IllegalArgumentException("More than one = in " + text.strip());
                }
                equals = i;
            }
        }
        if (equals < 0) {
            return Optional.empty();
        }
        return Optional.of(new Equation<>(side(text.substring(0, equals), field), side(text.substring(equals + 1), field)));
    }

    /**
     * A side of an equation: as it is parsed, not simplified, so that the solver knows where it has no value, like
     * {@code x / x} for {@code x = 0}, or, if it is a command, like {@code D[x^2, x]}, what that gives.
     */
    private static <E extends AlgebraicElement<E>> Expression<E> side(String text, AlgebraicStructure<E> field) {
        String trimmed = text.strip();
        Matcher function = FUNCTION.matcher(trimmed);
        if (!trimmed.isEmpty() && (!function.matches() || closing(trimmed, function.start(2) - 1) != trimmed.length() - 1 || parsed(function.group(1)))) {
            return parse(trimmed, field);
        }
        return expression(text, field);
    }

    /**
     * Whether {@code name[...]} is read by the parser: a sum over the roots of a polynomial, or one of its roots.
     */
    private static boolean parsed(String name) {
        return name.equalsIgnoreCase("RootSum") || name.equalsIgnoreCase("Root");
    }

    static Expression<RealNumber> expression(String input) {
        return expression(input, FIELD);
    }

    /**
     * Algebraic numbers as they are usually written, with square roots and {@code i}, see {@link AlgebraicNumbers}.
     */
    @SuppressWarnings("unchecked")
    static Expression<?> written(Expression<?> expression, AlgebraicStructure<?> field) {
        if (field == ComplexAlgebraicNumbers.INSTANCE) {
            return AlgebraicNumbers.written((Expression<ComplexAlgebraicNumber>) expression);
        }
        if (field == RealAlgebraicNumbers.INSTANCE) {
            // with roots, like 2 √2, and not as decimals
            return valuesWritten(expression, number -> AlgebraicNumbers.written((AlgebraicNumber) number));
        }
        if (field == ComplexNumbers.INSTANCE) {
            return valuesWritten(expression, number -> complexWritten((ComplexNumber) number));
        }
        return expression;
    }

    /**
     * The expression, with every number in it written as the expression that {@code written} makes of it. Only to be
     * formatted, as the numbers of those expressions can be of another structure.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Expression<?> valuesWritten(Expression<?> expression, Function<Object, Expression<?>> written) {
        if (expression instanceof Value<?> value) {
            return written.apply(value.getValue());
        }
        if (expression instanceof IntPowerOperation power) {
            return new IntPowerOperation(valuesWritten(power.getLeft(), written), power.getRight(), power.getMaxExponent());
        }
        if (expression instanceof BinaryOperation binary) {
            return new BinaryOperation(binary.getOperator(), valuesWritten(binary.getLeft(), written), valuesWritten(binary.getRight(), written));
        }
        if (expression instanceof UnaryOperation unary) {
            return new UnaryOperation(unary.getOperator(), valuesWritten(unary.getOperand(), written));
        }
        if (expression instanceof FunctionApplication application) {
            return new FunctionApplication(application.getFunction(), valuesWritten(application.getArgument(), written));
        }
        if (expression instanceof ProductLog productLog) {
            return new ProductLog(valuesWritten(productLog.getBranch(), written), valuesWritten(productLog.getArgument(), written));
        }
        return expression;
    }

    /**
     * A complex number as it is usually written: {@code a + b i}, with {@code a} and {@code b} as fractions, if they
     * are simple ones, like {@code i / 2}, not {@code 0.5i}, and without a zero part, or a {@code -0}.
     */
    static Expression<ComplexNumber> complexWritten(ComplexNumber number) {
        double re = number.getReal().doubleValue();
        double im = number.getImaginary().doubleValue();
        Expression<ComplexNumber> real = realWritten(re);
        if (im == 0) {
            return real;
        }
        Expression<ComplexNumber> i = new Value<>(ComplexNumbers.INSTANCE.i());
        Expression<ComplexNumber> imaginary;
        if (Math.abs(im) == 1) {
            imaginary = i;
        } else {
            Expression<ComplexNumber> factor = realWritten(Math.abs(im));
            imaginary = factor instanceof BinaryOperation<ComplexNumber> fraction && fraction.getOperator() == BasicAlgebraicBinaryOperator.DIVISION
                // i / 2, not 1 / 2 i
                ? new BinaryOperation<>(BasicAlgebraicBinaryOperator.DIVISION,
                    isOne(fraction.getLeft()) ? i : new BinaryOperation<>(BasicAlgebraicBinaryOperator.MULTIPLICATION, fraction.getLeft(), i), fraction.getRight())
                : new BinaryOperation<>(BasicAlgebraicBinaryOperator.MULTIPLICATION, factor, i);
        }
        if (re == 0) {
            return im < 0 ? new UnaryOperation<>(BasicAlgebraicUnaryOperator.NEGATION, imaginary) : imaginary;
        }
        return new BinaryOperation<>(im < 0 ? BasicAlgebraicBinaryOperator.SUBTRACTION : BasicAlgebraicBinaryOperator.ADDITION, real, imaginary);
    }

    private static boolean isOne(Expression<ComplexNumber> expression) {
        return expression instanceof Value<ComplexNumber> value && value.getValue().isOne();
    }

    /**
     * A real number, as a fraction if it is one with a denominator up to {@link #MAX_WRITTEN_DENOMINATOR}, like
     * {@code 1 / 2}, and else as the double. Our choice, so that results like {@code cos(π / 3)} look exact.
     */
    private static Expression<ComplexNumber> realWritten(double value) {
        if (value == 0) {
            return new Value<>(ComplexNumbers.INSTANCE.zero());
        }
        for (long denominator = 1; denominator <= MAX_WRITTEN_DENOMINATOR; denominator++) {
            double numerator = value * denominator;
            if (numerator == Math.rint(numerator) && Math.abs(numerator) < 1e15) {
                Expression<ComplexNumber> n = new Value<>(ComplexNumber.of(DoubleElement.exactly(Math.abs(numerator)), DoubleElement.ZERO));
                Expression<ComplexNumber> written = denominator == 1 ? n
                    : new BinaryOperation<>(BasicAlgebraicBinaryOperator.DIVISION, n, new Value<>(ComplexNumber.of(DoubleElement.exactly(denominator), DoubleElement.ZERO)));
                return value < 0 ? new UnaryOperation<>(BasicAlgebraicUnaryOperator.NEGATION, written) : written;
            }
        }
        return new Value<>(ComplexNumber.of(DoubleElement.of(value), DoubleElement.ZERO));
    }

    private static final int MAX_WRITTEN_DENOMINATOR = 12;

    /**
     * A plot, if that is what is asked, like in Mathematica: {@code Plot[f, {x, a, b}]}, of {@code f} for {@code x} from
     * {@code a} to {@code b}, or of more functions at once, {@code Plot[{f, g}, {x, a, b}]}. Unlike in Mathematica, the
     * range may be left out, if the functions have one variable: then it is from {@link Plot#DEFAULT_FROM} to
     * {@link Plot#DEFAULT_TO}. The functions are evaluated first, like anything entered, so {@code Plot[D[sin(x), x]]}
     * plots {@code cos(x)}. Always of real numbers, also if the {@code field} is another one, like that of the algebraic
     * numbers: what is plotted are values, which are real anyway.
     *
     * @return the plot as SVG, and what it is of, like {@code Plot[sin(x), {x, -5, 5}]}; or empty if it is not a plot
     * @throws IllegalArgumentException if it can't be plotted
     */
    static Optional<String[]> plot(String input, AlgebraicStructure<?> field) {
        String trimmed = input.strip();
        Matcher function = FUNCTION.matcher(trimmed);
        if (!function.matches() || !function.group(1).equals("Plot") || closing(trimmed, function.start(2) - 1) != trimmed.length() - 1) {
            return Optional.empty();
        }
        List<String> arguments = arguments(function.group(2));
        if (arguments.size() > 2) {
            throw new IllegalArgumentException("Plot needs a function, or {functions}, and maybe the range, like {x, 0, 2 pi}, not " + arguments.size() + " arguments");
        }
        String plotted = arguments.get(0).strip();
        List<Expression<RealNumber>> functions = (braced(plotted) ? arguments(plotted.substring(1, plotted.length() - 1)) : List.of(plotted))
            .stream()
            .map(Notebook::expression)
            .toList();
        Plot.Range range;
        if (arguments.size() == 2) {
            String given = arguments.get(1).strip();
            List<String> parts = braced(given) ? arguments(given.substring(1, given.length() - 1)) : List.of();
            if (parts.size() != 3) {
                throw new IllegalArgumentException("The range should be like {x, 0, 2 pi}, not " + given);
            }
            range = new Plot.Range(variable(parts.get(0)), number(parts.get(1)), number(parts.get(2)));
        } else {
            SortedSet<String> variables = new TreeSet<>();
            functions.forEach(f -> variables.addAll(Plot.variables(f)));
            if (variables.size() > 1) {
                throw new IllegalArgumentException("Which variable? There are " + variables + ": give the range, like Plot[f, {x, -5, 5}]");
            }
            range = new Plot.Range(variables.isEmpty() ? "x" : variables.first(), Plot.DEFAULT_FROM, Plot.DEFAULT_TO);
        }
        return Optional.of(new String[]{Plot.svg(functions, range), Plot.title(functions, range)});
    }

    private static boolean braced(String text) {
        return text.startsWith("{") && text.endsWith("}");
    }

    private static double number(String text) {
        return value(expression(text), FIELD).doubleValue();
    }

    // tag::evaluate[]
    static <E extends AlgebraicElement<E>> Expression<E> expression(String input, AlgebraicStructure<E> field) {
        String trimmed = input.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Nothing entered");
        }
        Matcher function = FUNCTION.matcher(trimmed);
        if (!function.matches() || closing(trimmed, function.start(2) - 1) != trimmed.length() - 1) {
            return Simplifier.simplify(parse(trimmed, field), field);
        }
        String name = function.group(1);
        if (parsed(name)) {
            // a sum over roots, or a root, which the parser reads
            return Simplifier.simplify(parse(trimmed, field), field);
        }
        List<String> arguments = arguments(function.group(2));
        return switch (name) {
            case "Simplify" -> {
                arity(name, arguments, 1);
                yield expression(arguments.get(0), field);
            }
            case "D" -> {
                arity(name, arguments, 2);
                yield Differentiator.derivative(expression(arguments.get(0), field), variable(arguments.get(1)), field);
            }
            case "Integrate" -> {
                arity(name, arguments, 2);
                yield Integrator.integral(expression(arguments.get(0), field), variable(arguments.get(1)), field);
            }
            case "Expand" -> {
                arity(name, arguments, 1);
                yield Simplifier.expand(expression(arguments.get(0), field), field);
            }
            case "Factor" -> {
                arity(name, arguments, 1);
                yield Simplifier.factor(expression(arguments.get(0), field), field);
            }
            case "Together" -> {
                arity(name, arguments, 1);
                yield Simplifier.together(expression(arguments.get(0), field), field);
            }
            case "TrigExpand" -> {
                arity(name, arguments, 1);
                yield Simplifier.trigExpand(expression(arguments.get(0), field), field);
            }
            case "TrigReduce" -> {
                arity(name, arguments, 1);
                yield Simplifier.trigReduce(expression(arguments.get(0), field), field);
            }
            case "N" -> {
                arity(name, arguments, 1);
                yield new Value<>(value(expression(arguments.get(0), field), field));
            }
            case "Plot" -> throw new IllegalArgumentException("Plot can only be on its own, not in another expression");
            case "Solve" -> throw new IllegalArgumentException("Solve can only be on its own, not in another expression");
            default -> throw new IllegalArgumentException("Unknown function " + name + ". Known are D, Expand, Factor, Integrate, N, Plot, Simplify, Solve, Together, TrigExpand and TrigReduce");
        };
    }
    // end::evaluate[]

    /**
     * The formula parsed, with its numbers exact, whatever the {@link UncertaintyConfiguration#getNotation() notation of
     * uncertainties} is ({@link UncertaintyConfiguration.Notation#ROUND_VALUE} would read {@code 2} as {@code 2 ± 0.5}).
     */
    @SuppressWarnings("unchecked")
    private static <E extends AlgebraicElement<E>> Expression<E> parse(String formula, AlgebraicStructure<E> field) {
        try {
            Expression<E> parsed = ConfigurationService.withAspect(UncertaintyConfiguration.class,
                c -> c.withNotation(UncertaintyConfiguration.Notation.PLUS_MINUS),
                () -> AST.formula(formula, field)
            );
            if (field instanceof AbstractComplexNumbers<?, ?, ?, ?> complex) {
                // i is the imaginary unit, not a variable
                parsed = Simplifier.substitute(parsed, "i", new Value<>((E) complex.i()));
            }
            return parsed;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Can't parse " + formula + ": " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <E extends AlgebraicElement<E>> E value(Expression<E> expression, AlgebraicStructure<E> field) {
        try {
            return expression.eval();
        } catch (UnsupportedOperationException e) {
            // like a root of a polynomial, of which the approximation is a real number
            Optional<ComplexNumber> approximation = Simplifier.approximation(expression);
            if (field == RealField.INSTANCE && approximation.isPresent()
                && Math.abs(approximation.get().getImaginary().doubleValue()) <= 1e-9 * Math.max(1, Math.abs(approximation.get().getReal().doubleValue()))) {
                return (E) DoubleElement.of(approximation.get().getReal().doubleValue());
            }
            throw new IllegalArgumentException(e.getMessage(), e);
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
     * Where the parenthesis (or other bracket) that opens at {@code open} closes, or {@code -1}.
     */
    private static int closing(String text, int open, char opening, char closing) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == opening) {
                depth++;
            } else if (c == closing && --depth == 0) {
                return i;
            }
        }
        return -1;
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
     * The arguments, separated by commas, but not those in brackets or braces, like in {@code D[f[x, y], x]}.
     */
    static List<String> arguments(String text) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '(' || c == '{') {
                depth++;
            } else if (c == ']' || c == ')' || c == '}') {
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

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
package org.meeuw.math.arithmetic.ast;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.numbers.Quotient;
import org.meeuw.math.numbers.SizeableScalar;
import org.meeuw.math.operators.*;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.uncertainnumbers.Uncertain;

/**
 * Writes an {@link Expression} as it is usual in mathematics, e.g. a {@link org.meeuw.math.Formula formula}: with as
 * few parentheses as its structure allows, multiplications by writing next to each other, and variables by name.
 * <ul>
 *     <li>{@link Style#UNICODE}: {@code π r² h}, {@code (15 + 7 √5) a³ / 4}, for plain text.</li>
 *     <li>{@link Style#LATEX}: {@code \pi r^{2} h}, {@code \frac{(15 + 7 \sqrt{5}) a^{3}}{4}}, for a page that renders
 *     LaTeX.</li>
 *     <li>{@link Style#MATHML}: presentation MathML, for HTML (and SVG, in a {@code foreignObject}), as browsers render
 *     it.</li>
 *     <li>{@link Style#JAVA}: {@code field.pi().times(r.sqr()).times(h)}, a Java expression on the elements of a
 *     field, that compiles, with the names as variables of their type, and {@code field} as one of the field.</li>
 *     <li>{@link Style#JAVA_DOUBLE}: {@code Math.PI * Math.pow(r, 2) * h}, a Java expression that compiles, with the
 *     names as variables of type {@code double}.</li>
 * </ul>
 * In LaTeX and MathML, {@code exp(x)} is written as the power of {@code e} that it is: {@code e^{x}}.
 * <p>
 * Names ending in digits are written with a subscript ({@code r1} as {@code r₁}), and the names of Greek letters as
 * the letters ({@code pi} as {@code π}), and {@code hbar} as {@code ħ}.
 *
 * @since 1.1
 */
public final class ExpressionFormatter {

    /**
     * How to write it.
     */
    public enum Style {
        UNICODE,
        LATEX,
        /**
         * @see <a href="https://www.w3.org/TR/mathml-core/">MathML Core</a>
         * @since 1.1
         */
        MATHML,
        /**
         * A Java expression, in {@code double}s: with the functions of {@link Math}, and {@code Math.PI} for
         * {@code pi}. The other names are written as they are, as variables (Java allows Greek letters in them, as in
         * {@code Δa}). An integer numerator is written as a {@code double}, so it is not divided as an integer.
         *
         * @since 1.1
         */
        JAVA_DOUBLE,
        /**
         * A Java expression on the elements of a {@link org.meeuw.math.abstractalgebra.CompleteField complete field}:
         * with their methods ({@code a.plus(b)}, {@code a.sqrt()}, ...), the names as variables of the type of the
         * elements, and {@value #FIELD} as a variable of the field, for {@code field.pi()} and for the numbers (an
         * integer as {@code field.one().times(15)}, or as the argument of {@code times} and {@code dividedBy}: so
         * {@code r.times(2)}).
         *
         * @since 1.1
         */
        JAVA,
        /**
         * Text that {@link AST#formula(String, org.meeuw.math.abstractalgebra.AlgebraicStructure) AST.formula} parses back
         * into the same expression, like {@code 2 * x^2 + sin(x)}: with explicit operators, and parentheses where they are
         * needed. A multiplication is written as {@code ⋅}, which the parser takes for it, and {@code *}, the operation of a
         * group, as {@code *}. A number is written by its decimal value, without its uncertainty, and an element that is not a number
         * is quoted.
         *
         * @since 1.1
         */
        FORMULA
    }

    /**
     * The name of the variable for the field in {@link Style#JAVA}.
     */
    public static final String FIELD = "field";

    /**
     * The namespace of MathML.
     */
    public static final String MATHML_NAMESPACE = "http://www.w3.org/1998/Math/MathML";

    private static final int SUM = 1;
    private static final int PRODUCT = 2;
    private static final int POWER = 3;
    private static final int ATOM = 4;

    private static final Map<String, String> GREEK = Map.ofEntries(
        Map.entry("alpha", "α"), Map.entry("beta", "β"), Map.entry("gamma", "γ"), Map.entry("delta", "δ"),
        Map.entry("epsilon", "ε"), Map.entry("zeta", "ζ"), Map.entry("eta", "η"), Map.entry("theta", "θ"),
        Map.entry("iota", "ι"), Map.entry("kappa", "κ"), Map.entry("lambda", "λ"), Map.entry("mu", "μ"),
        Map.entry("nu", "ν"), Map.entry("xi", "ξ"), Map.entry("pi", "π"), Map.entry("rho", "ρ"),
        Map.entry("sigma", "σ"), Map.entry("tau", "τ"), Map.entry("upsilon", "υ"), Map.entry("phi", "φ"),
        Map.entry("chi", "χ"), Map.entry("psi", "ψ"), Map.entry("omega", "ω"),
        // not greek, but written like them, and \hbar in LaTeX too
        Map.entry("hbar", "ħ")
    );

    private static final Pattern INDEXED = Pattern.compile("(\\p{L}+)(\\d+)");

    private ExpressionFormatter() {
    }

    public static String unicode(Expression<?> expression) {
        return format(expression, Style.UNICODE);
    }

    public static String latex(Expression<?> expression) {
        return format(expression, Style.LATEX);
    }

    /**
     * As a MathML {@code <math>} element.
     */
    public static String mathml(Expression<?> expression) {
        return format(expression, Style.MATHML);
    }

    /**
     * The equation of an expression and its value, as a MathML {@code <math>} element: like
     * {@code ((8/7) − 4) · 7 · 7 = −140}.
     *
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> String mathml(Expression<E> expression, E value) {
        Writer writer = new Writer(Style.MATHML);
        return "<math xmlns=\"" + MATHML_NAMESPACE + "\">"
            + Writer.row(writer.write(expression).text() + Writer.mo("=") + writer.write(new Value<>(value)).text())
            + "</math>";
    }

    /**
     * As a Java expression on the elements of a field, see {@link Style#JAVA}.
     *
     * @since 1.1
     */
    /**
     * @see Style#FORMULA
     * @since 1.1
     */
    public static String formula(Expression<?> expression) {
        return format(expression, Style.FORMULA);
    }

    public static String java(Expression<?> expression) {
        return format(expression, Style.JAVA);
    }

    /**
     * As a Java expression on {@code double}s, see {@link Style#JAVA_DOUBLE}.
     *
     * @throws IllegalArgumentException if it contains something Java has no expression for
     * @since 1.1
     */
    public static String javaDouble(Expression<?> expression) {
        return format(expression, Style.JAVA_DOUBLE);
    }

    public static String format(Expression<?> expression, Style style) {
        String text = new Writer(style).write(expression).text();
        return style == Style.MATHML ? "<math xmlns=\"" + MATHML_NAMESPACE + "\">" + text + "</math>" : text;
    }

    /**
     * An equation, as its two sides with {@code =} between them, like {@code x² = 5}: as a MathML {@code <math>}
     * element, in that style.
     *
     * @throws IllegalArgumentException in the Java styles, which have no equations
     * @since 1.1
     */
    public static String format(Equation<?> equation, Style style) {
        return math(equation(new Writer(style), equation), style);
    }

    /**
     * Equations, like the solutions of one, as a set: {@code {x = -√5, x = √5}}, or {@code {}} if there are none.
     *
     * @throws IllegalArgumentException in the Java styles, which have no equations
     * @since 1.1
     */
    public static String format(List<? extends Equation<?>> equations, Style style) {
        return format(equations, List.of(), style);
    }

    /**
     * Equations, like the solutions of one, as a set, with the variables in them that are any integer, like
     * {@code {x = 2 π n, x = π + 2 π n}, n ∈ ℤ}.
     *
     * @param integers the names of the variables that are any integer
     * @throws IllegalArgumentException in the Java styles, which have no equations
     * @since 1.1
     */
    public static String format(List<? extends Equation<?>> equations, List<String> integers, Style style) {
        Writer writer = new Writer(style);
        String set = set(writer, equations.stream().map(e -> equation(writer, e)).toList());
        return math(withIntegers(writer, set, integers), style);
    }

    /**
     * The set, followed by the integers, if there are any: {@code , n ∈ ℤ}.
     */
    private static String withIntegers(Writer writer, String set, List<String> integers) {
        if (integers.isEmpty()) {
            return set;
        }
        List<String> names = integers.stream().map(writer::name).toList();
        String result = set + switch (writer.style) {
            case MATHML -> Writer.mo(",") + String.join(Writer.mo(","), names) + Writer.mo("∈") + "<mi mathvariant=\"double-struck\">Z</mi>";
            case LATEX -> ", " + String.join(", ", names) + " \\in \\mathbb{Z}";
            default -> ", " + String.join(", ", names) + " ∈ ℤ";
        };
        return writer.style == Style.MATHML ? Writer.row(result) : result;
    }

    /**
     * The solutions of a system of equations, each a set of equations of the variables and their values, as a set of
     * them, like {@code {{x = 2, y = 1}, {x = 1, y = 2}}}.
     *
     * @since 1.1
     */
    public static String formatSolutions(List<? extends List<? extends Equation<?>>> solutions, Style style) {
        return formatSolutions(solutions, List.of(), style);
    }

    /**
     * The solutions of a system of equations, with the variables in them that are any integer, like
     * {@code {{x = 2 + i π n / ln(2), y = 1 + i π n / ln(2)}}, n ∈ ℤ}.
     *
     * @param integers the names of the variables that are any integer
     * @since 1.1
     */
    public static String formatSolutions(List<? extends List<? extends Equation<?>>> solutions, List<String> integers, Style style) {
        Writer writer = new Writer(style);
        List<String> sets = solutions.stream()
            .map(solution -> set(writer, solution.stream().map(e -> equation(writer, e)).toList()))
            .toList();
        return math(withIntegers(writer, set(writer, sets), integers), style);
    }

    private static String set(Writer writer, List<String> elements) {
        String text = String.join(writer.style == Style.MATHML ? Writer.mo(",") : ", ", elements);
        return switch (writer.style) {
            case MATHML -> Writer.row(Writer.mo("{") + text + Writer.mo("}"));
            case LATEX -> "\\{" + text + "\\}";
            default -> "{" + text + "}";
        };
    }

    private static String equation(Writer writer, Equation<?> equation) {
        if (writer.style == Style.JAVA || writer.style == Style.JAVA_DOUBLE) {
            throw new IllegalArgumentException("No equations in " + writer.style);
        }
        String left = writer.write(equation.left()).text();
        String right = writer.write(equation.right()).text();
        return writer.style == Style.MATHML ? Writer.row(left + Writer.mo("=") + right) : left + " = " + right;
    }

    private static String math(String text, Style style) {
        return style == Style.MATHML ? "<math xmlns=\"" + MATHML_NAMESPACE + "\">" + text + "</math>" : text;
    }

    /**
     * A name, as it is written in an expression: e.g. {@code r1} as {@code r₁}, {@code pi} as {@code π}.
     */
    public static String name(String name, Style style) {
        return new Writer(style).name(name);
    }

    /**
     * What is written, and how tightly it binds: whether it must be put in parentheses as part of something else.
     *
     * @param division  whether it is a division written with a slash, which can't be multiplied without parentheses
     * @param numeral   whether it starts with a digit, so that it can't be multiplied by writing it next to something
     */
    private record Written(String text, int precedence, boolean division, boolean numeral) {

        static Written of(String text, int precedence) {
            return new Written(text, precedence, false, !text.isEmpty() && (Character.isDigit(text.charAt(0)) || text.startsWith("<mn>")));
        }
    }

    /**
     * Escapes text for XML.
     */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static boolean isGreek(char c) {
        return Character.UnicodeBlock.of(c) == Character.UnicodeBlock.GREEK && Character.isLetter(c);
    }

    /**
     * The greek letter in LaTeX, like {@code \Delta} for Δ.
     */
    private static String latex(char letter) {
        String lower = String.valueOf(Character.toLowerCase(letter));
        return GREEK.entrySet().stream()
            .filter(e -> e.getValue().equals(lower))
            .findFirst()
            .map(e -> "\\" + (Character.isUpperCase(letter) ? Character.toUpperCase(e.getKey().charAt(0)) + e.getKey().substring(1) : e.getKey()))
            .orElse(String.valueOf(letter));
    }

    /**
     * A number as it is written in a formula: an exact one by its decimal value ({@code 2}, {@code 0.5}), whatever the
     * configuration says how many digits to show of a number.
     */
    /**
     * How tightly a number binds, as it is written by itself: like a sum if it is one, like a complex or an algebraic
     * number can be, as in {@code (1 + 2i) x}, like a product if it is negative, and else as an atom.
     */
    private static int precedence(String number) {
        int depth = 0;
        for (int i = 0; i < number.length(); i++) {
            char c = number.charAt(i);
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                depth--;
            } else if (depth == 0 && i > 0 && (c == '+' || c == '-' || c == '−')
                && Character.toLowerCase(number.charAt(i - 1)) != 'e') {
                // not the sign of an exponent, like in 1.0E-5
                return SUM;
            }
        }
        return number.startsWith("-") || number.startsWith("−") ? PRODUCT : ATOM;
    }

    private static String number(Object value) {
        if (value instanceof SizeableScalar<?, ?> scalar && !(value instanceof Uncertain uncertain && !uncertain.isExact())) {
            return scalar.bigDecimalValue().stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }

    private record Writer(Style style) {

        Written write(Expression<?> expression) {
            if (expression instanceof Variable<?> variable) {
                return Written.of(name(variable.getName()), ATOM);
            }
            if (expression instanceof Value<?> value) {
                if (value.getValue() instanceof Quotient quotient
                    && !quotient.quotientDenominator().equals(BigInteger.ONE)
                    && (style == Style.MATHML || style == Style.LATEX)) {
                    return quotient(quotient);
                }
                if (value.getValue() instanceof Quotient quotient && !terminates(quotient.quotientDenominator())
                    && (style == Style.UNICODE || style == Style.FORMULA)) {
                    // its decimals would not be exact: 1/3, not 0.3333333333333333
                    String separator = style == Style.FORMULA ? " / " : "/";
                    return Written.of(quotient.quotientNumerator() + separator + quotient.quotientDenominator(), PRODUCT);
                }
                if (style == Style.FORMULA) {
                    String written = String.valueOf(value.getValue());
                    // a number that is written as one, like a complex number that is an integer, needs no quotes
                    String text = value.getValue() instanceof SizeableScalar<?, ?> scalar ?
                        scalar.bigDecimalValue().stripTrailingZeros().toPlainString() :
                        written.matches("-?\\d+(\\.\\d+)?") ? written : "\"" + written + "\"";
                    // quoted, it is one, whatever is between the quotes
                    return Written.of(text, text.startsWith("\"") ? ATOM : precedence(text));
                }
                String text = number(value.getValue());
                if (style == Style.JAVA) {
                    // an integer is kept, to multiply or divide by it as a long
                    return new Written(text, ATOM, false, text.matches("-?\\d+"));
                }
                if (style == Style.JAVA_DOUBLE && !text.matches("-?\\d+(\\.\\d+)?")) {
                    throw new IllegalArgumentException("Can't write " + text + " in Java");
                }
                if (style == Style.MATHML) {
                    boolean negative = text.startsWith("-");
                    String number = negative ? text.substring(1) : text;
                    String written = (number.matches("[\\d.]+") ? "<mn>" : "<mi>") + escape(number) + (number.matches("[\\d.]+") ? "</mn>" : "</mi>");
                    return negative ? Written.of(row(mo("−") + written), Math.min(PRODUCT, precedence(text))) : Written.of(written, precedence(text));
                }
                return Written.of(text, precedence(text));
            }
            if (expression instanceof BinaryOperation<?> operation) {
                Optional<Integer> root = operation.getOperator() == BasicAlgebraicBinaryOperator.POWER ? rootIndex(operation.getRight()) : Optional.empty();
                if (root.isPresent() && (style == Style.UNICODE || style == Style.LATEX || style == Style.MATHML)) {
                    return root(root.get(), write(operation.getLeft()));
                }
                return binary(operation.getOperator(), write(operation.getLeft()), write(operation.getRight()));
            }
            if (expression instanceof UnaryOperation<?> operation) {
                return unary(operation.getOperator(), write(operation.getOperand()));
            }
            if (expression instanceof FunctionApplication<?> application) {
                return function(application.getFunction(), write(application.getArgument()));
            }
            if (expression instanceof RootSum<?> sum) {
                return rootSum(write(sum.getPolynomial()), write(sum.getSummand()));
            }
            if (expression instanceof Root<?> root) {
                return root(write(root.getPolynomial()), root.getIndex());
            }
            if (expression instanceof ProductLog<?> productLog) {
                return productLog(write(productLog.getBranch()), write(productLog.getArgument()));
            }
            return Written.of(String.valueOf(expression), ATOM);
        }

        /**
         * A quotient of integers that isn't an integer, as a fraction: {@code 40/3} rather than {@code 13.333…}.
         */
        /**
         * Whether a fraction with this denominator has finitely many decimals: if it has no prime factors other than
         * {@code 2} and {@code 5}.
         */
        private static boolean terminates(BigInteger denominator) {
            BigInteger d = denominator.abs();
            for (BigInteger factor : List.of(BigInteger.TWO, BigInteger.valueOf(5))) {
                while (d.signum() != 0 && d.mod(factor).signum() == 0) {
                    d = d.divide(factor);
                }
            }
            return d.equals(BigInteger.ONE);
        }

        private Written quotient(Quotient quotient) {
            BigInteger numerator = quotient.quotientNumerator();
            String n = numerator.abs().toString();
            String d = quotient.quotientDenominator().toString();
            boolean negative = numerator.signum() < 0;
            if (style == Style.MATHML) {
                String fraction = "<mfrac><mn>" + n + "</mn><mn>" + d + "</mn></mfrac>";
                return Written.of(negative ? row(mo("−") + fraction) : fraction, PRODUCT);
            }
            return Written.of((negative ? "-" : "") + "\\frac{" + n + "}{" + d + "}", PRODUCT);
        }

        /**
         * If the exponent is {@code 1 / n}, for an integer {@code n} of at least {@code 3}, that {@code n}: the power is
         * then written as an {@code n}-th root, like {@code ∛2} (a power {@code 1 / 2} is written as it is).
         */
        private static Optional<Integer> rootIndex(Expression<?> exponent) {
            if (exponent instanceof BinaryOperation<?> division && division.getOperator() == BasicAlgebraicBinaryOperator.DIVISION
                && division.getLeft() instanceof Value<?> numerator && "1".equals(number(numerator.getValue()))
                && division.getRight() instanceof Value<?> denominator && number(denominator.getValue()).matches("\\d{1,3}")) {
                int n = Integer.parseInt(number(denominator.getValue()));
                return n >= 3 ? Optional.of(n) : Optional.empty();
            }
            return Optional.empty();
        }

        /**
         * The {@code n}-th root: {@code ∛x}, {@code ∜x}, {@code ⁵√x}, in LaTeX {@code \sqrt[n]{x}}, in MathML an
         * {@code mroot}.
         */
        private Written root(int n, Written radicand) {
            return switch (style) {
                case LATEX -> Written.of("\\sqrt[" + n + "]{" + radicand.text() + "}", ATOM);
                case MATHML -> Written.of("<mroot>" + row(radicand.text()) + "<mn>" + n + "</mn></mroot>", ATOM);
                default -> Written.of(switch (n) {
                    case 3 -> "∛";
                    case 4 -> "∜";
                    default -> TextUtils.superscript(n) + "√";
                } + bracketed(radicand, ATOM), POWER);
            };
        }

        private Written binary(AlgebraicBinaryOperator operator, Written left, Written right) {
            if (style == Style.MATHML) {
                return mathml(operator, left, right);
            }
            if (style == Style.JAVA_DOUBLE) {
                return javaDouble(operator, left, right);
            }
            if (style == Style.JAVA) {
                return java(operator, left, right);
            }
            if (style == Style.FORMULA) {
                return formula(operator, left, right);
            }
            if (operator == BasicAlgebraicBinaryOperator.ADDITION) {
                return Written.of(left.text() + " + " + right.text(), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.SUBTRACTION) {
                return Written.of(left.text() + " - " + bracketed(right, PRODUCT), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.MULTIPLICATION || operator == BasicAlgebraicBinaryOperator.OPERATION) {
                String l = left.division() ? brackets(left.text()) : bracketed(left, PRODUCT);
                String r = right.division() ? brackets(right.text()) : bracketed(right, PRODUCT);
                // a number can't be written right after something else
                String times = right.numeral() && !r.startsWith("(") ? (style == Style.LATEX ? " \\cdot " : " · ") : " ";
                return new Written(l + times + r, PRODUCT, false, left.numeral());
            }
            if (operator == BasicAlgebraicBinaryOperator.DIVISION) {
                if (style == Style.LATEX) {
                    // binds as a product: a power of it needs parentheses
                    return Written.of("\\frac{" + left.text() + "}{" + right.text() + "}", PRODUCT);
                }
                return new Written(bracketed(left, PRODUCT) + " / " + bracketed(right, POWER), PRODUCT, true, left.numeral());
            }
            if (operator == BasicAlgebraicBinaryOperator.POWER) {
                String base = bracketed(left, ATOM);
                if (style == Style.LATEX) {
                    return Written.of(base + "^{" + right.text() + "}", POWER);
                }
                if (right.text().matches("\\d+")) {
                    return Written.of(base + TextUtils.superscript(Long.parseLong(right.text())), POWER);
                }
                return Written.of(base + "^" + bracketed(right, ATOM), POWER);
            }
            return Written.of(operator.stringify(bracketed(left, ATOM), bracketed(right, ATOM)), PRODUCT);
        }

        private Written formula(AlgebraicBinaryOperator operator, Written left, Written right) {
            if (operator == BasicAlgebraicBinaryOperator.ADDITION) {
                return Written.of(left.text() + " + " + right.text(), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.SUBTRACTION) {
                return Written.of(left.text() + " - " + bracketed(right, PRODUCT), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.DIVISION) {
                return Written.of(bracketed(left, PRODUCT) + " / " + bracketed(right, POWER), PRODUCT);
            }
            if (operator == BasicAlgebraicBinaryOperator.POWER) {
                return Written.of(bracketed(left, ATOM) + "^" + bracketed(right, ATOM), POWER);
            }
            if (operator == BasicAlgebraicBinaryOperator.MULTIPLICATION || operator == BasicAlgebraicBinaryOperator.OPERATION) {
                // * is the operation of the group, ⋅ the multiplication: in a ring they are the same, but not as expressions
                return Written.of(bracketed(left, PRODUCT) + " " + operator.getSymbol() + " " + bracketed(right, POWER), PRODUCT);
            }
            return Written.of(bracketed(left, ATOM) + " " + operator.getSymbol() + " " + bracketed(right, ATOM), PRODUCT);
        }

        private Written mathml(AlgebraicBinaryOperator operator, Written left, Written right) {
            // something negative after an operator, or a number, is put in parentheses: 2 · (−3), not 2 −3
            boolean negative = right.text().startsWith("<mrow>" + mo("−"));
            if (operator == BasicAlgebraicBinaryOperator.ADDITION) {
                return Written.of(row(left.text() + mo("+") + (negative ? brackets(right.text()) : right.text())), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.SUBTRACTION) {
                return Written.of(row(left.text() + mo("−") + (negative ? brackets(right.text()) : bracketed(right, PRODUCT))), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.MULTIPLICATION || operator == BasicAlgebraicBinaryOperator.OPERATION) {
                String r = negative ? brackets(right.text()) : bracketed(right, PRODUCT);
                // a number can't be written right after something else; otherwise the invisible times
                String times = right.numeral() && !r.startsWith("<mrow><mo>(</mo>") ? mo("·") : mo("\u2062");
                return new Written(row(bracketed(left, PRODUCT) + times + r), PRODUCT, false, left.numeral());
            }
            if (operator == BasicAlgebraicBinaryOperator.DIVISION) {
                return Written.of("<mfrac>" + row(left.text()) + row(right.text()) + "</mfrac>", PRODUCT);
            }
            if (operator == BasicAlgebraicBinaryOperator.POWER) {
                return Written.of("<msup>" + row(bracketed(left, ATOM)) + row(right.text()) + "</msup>", POWER);
            }
            return Written.of(row(bracketed(left, ATOM) + mo(operator.getSymbol()) + bracketed(right, ATOM)), PRODUCT);
        }

        /**
         * The binary operation as a method of the left element. An integer is multiplied and divided by as a
         * {@code long}, and multiplied by from the other side too: {@code 2 * r} as {@code r.times(2)}.
         */
        private Written java(AlgebraicBinaryOperator operator, Written left, Written right) {
            boolean multiplication = operator == BasicAlgebraicBinaryOperator.MULTIPLICATION || operator == BasicAlgebraicBinaryOperator.OPERATION;
            if ((multiplication || operator == BasicAlgebraicBinaryOperator.DIVISION) && right.numeral()) {
                return Written.of(element(left) + "." + (multiplication ? "times" : "dividedBy") + "(" + right.text() + ")", ATOM);
            }
            if (multiplication && left.numeral()) {
                return Written.of(element(right) + ".times(" + left.text() + ")", ATOM);
            }
            if (operator == BasicAlgebraicBinaryOperator.DIVISION && left.numeral()) {
                return Written.of(element(right) + ".reciprocal().times(" + left.text() + ")", ATOM);
            }
            if (operator == BasicAlgebraicBinaryOperator.POWER && right.numeral()) {
                return Written.of(element(left) + ("2".equals(right.text()) ? ".sqr()" : ".pow(" + right.text() + ")"), ATOM);
            }
            String method = multiplication ? "times" : operator.getMethod().getName();
            return Written.of(element(left) + "." + method + "(" + element(right) + ")", ATOM);
        }

        /**
         * An element: a number as one of the field.
         */
        private String element(Written written) {
            if (!written.numeral()) {
                String text = written.text();
                return text.matches("-?\\d+(\\.\\d+)?") ? FIELD + ".fromString(\"" + text + "\")" : text;
            }
            return switch (written.text()) {
                case "0" -> FIELD + ".zero()";
                case "1" -> FIELD + ".one()";
                default -> FIELD + ".one().times(" + written.text() + ")";
            };
        }

        private Written javaDouble(AlgebraicBinaryOperator operator, Written left, Written right) {
            if (operator == BasicAlgebraicBinaryOperator.ADDITION) {
                return Written.of(left.text() + " + " + right.text(), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.SUBTRACTION) {
                return Written.of(left.text() + " - " + bracketed(right, PRODUCT), SUM);
            }
            if (operator == BasicAlgebraicBinaryOperator.MULTIPLICATION || operator == BasicAlgebraicBinaryOperator.OPERATION) {
                String r = right.division() ? brackets(right.text()) : bracketed(right, PRODUCT);
                return Written.of(bracketed(left, PRODUCT) + " * " + r, PRODUCT);
            }
            if (operator == BasicAlgebraicBinaryOperator.DIVISION) {
                String l = bracketed(left, PRODUCT);
                // 1 / 3 would be an integer division
                if (left.text().matches("[-\\d\\s+*/()]+")) {
                    l = left.text().matches("-?\\d+") ? left.text() + ".0" : "(double) " + brackets(left.text());
                }
                return new Written(l + " / " + bracketed(right, POWER), PRODUCT, true, false);
            }
            if (operator == BasicAlgebraicBinaryOperator.POWER) {
                return Written.of("Math.pow(" + left.text() + ", " + right.text() + ")", ATOM);
            }
            throw new IllegalArgumentException("Can't write " + operator + " in Java");
        }

        private Written javaDouble(AlgebraicUnaryOperator operator, Written operand) {
            if (operator == BasicAlgebraicUnaryOperator.NEGATION) {
                // --x would be a decrement
                String negated = operand.text().startsWith("-") ? brackets(operand.text()) : bracketed(operand, PRODUCT);
                return Written.of("-" + negated, PRODUCT);
            }
            if (operator == BasicAlgebraicUnaryOperator.SQR) {
                return Written.of("Math.pow(" + operand.text() + ", 2)", ATOM);
            }
            if (operator == BasicAlgebraicUnaryOperator.COT) {
                return new Written("1.0 / Math.tan(" + operand.text() + ")", PRODUCT, true, false);
            }
            if (operator instanceof BasicAlgebraicUnaryOperator basic) {
                String method = switch (basic) {
                    case SQRT, SIN, COS, TAN, ASIN, ACOS, ATAN, EXP, SINH, COSH -> basic.name().toLowerCase();
                    case LN -> "log";
                    default -> null;
                };
                if (method != null) {
                    return Written.of("Math." + method + "(" + operand.text() + ")", ATOM);
                }
            }
            throw new IllegalArgumentException("Can't write " + operator + " in Java");
        }

        private Written mathml(AlgebraicUnaryOperator operator, Written operand) {
            if (operator == BasicAlgebraicUnaryOperator.NEGATION) {
                return Written.of(row(mo("−") + bracketed(operand, PRODUCT)), PRODUCT);
            }
            if (operator == BasicAlgebraicUnaryOperator.SQRT) {
                return Written.of("<msqrt>" + operand.text() + "</msqrt>", ATOM);
            }
            if (operator == BasicAlgebraicUnaryOperator.SQR) {
                return Written.of("<msup>" + row(bracketed(operand, ATOM)) + "<mn>2</mn></msup>", POWER);
            }
            if (operator == BasicAlgebraicUnaryOperator.EXP) {
                // as a power of e, which can be written above it
                return Written.of("<msup><mi>e</mi>" + row(operand.text()) + "</msup>", POWER);
            }
            // a function: its name, the invisible function application, and its argument in parentheses
            return Written.of(row("<mi>" + escape(operator.getSymbol()) + "</mi>" + mo("\u2061") + brackets(operand.text())), ATOM);
        }

        private Written unary(AlgebraicUnaryOperator operator, Written operand) {
            if (style == Style.MATHML) {
                return mathml(operator, operand);
            }
            if (style == Style.JAVA_DOUBLE) {
                return javaDouble(operator, operand);
            }
            if (style == Style.JAVA) {
                return Written.of(element(operand) + "." + operator.getMethod().getName() + "()", ATOM);
            }
            if (style == Style.FORMULA) {
                if (operator == BasicAlgebraicUnaryOperator.IDENTIFY) {
                    return operand;
                }
                if (operator == BasicAlgebraicUnaryOperator.NEGATION) {
                    // in parentheses after anything else: 2 * (-x), a - (-x)
                    return Written.of("-" + bracketed(operand, POWER), SUM);
                }
                return Written.of(operator.getSymbol() + "(" + operand.text() + ")", ATOM);
            }
            if (operator == BasicAlgebraicUnaryOperator.NEGATION) {
                return Written.of("-" + bracketed(operand, PRODUCT), PRODUCT);
            }
            if (operator == BasicAlgebraicUnaryOperator.SQRT) {
                if (style == Style.LATEX) {
                    return Written.of("\\sqrt{" + operand.text() + "}", ATOM);
                }
                // binds as a power: √3 a² is (√3) a²
                return Written.of("√" + bracketed(operand, ATOM), POWER);
            }
            if (operator == BasicAlgebraicUnaryOperator.SQR) {
                return Written.of(bracketed(operand, ATOM) + (style == Style.LATEX ? "^{2}" : "²"), POWER);
            }
            if (style == Style.LATEX && operator == BasicAlgebraicUnaryOperator.EXP) {
                // as a power of e, which can be written above it
                return Written.of("e^{" + operand.text() + "}", POWER);
            }
            if (style == Style.LATEX && operator instanceof BasicAlgebraicUnaryOperator basic) {
                String name = switch (basic) {
                    case SIN, COS, TAN, COT, LN, SINH, COSH -> "\\" + basic.name().toLowerCase();
                    case ASIN -> "\\arcsin";
                    case ACOS -> "\\arccos";
                    case ATAN -> "\\arctan";
                    default -> null;
                };
                if (name != null) {
                    return Written.of(name + "\\left(" + operand.text() + "\\right)", ATOM);
                }
            }
            return Written.of(operator.stringify(operand.text()), ATOM);
        }

        private Written function(GenericFunction function, Written argument) {
            if (style == Style.JAVA) {
                return Written.of(element(argument) + "." + function.getMethod().getName() + "()", ATOM);
            }
            if (style == Style.JAVA_DOUBLE) {
                if (function != BasicFunction.ABS) {
                    throw new IllegalArgumentException("Can't write " + function + " in Java");
                }
                return Written.of("Math.abs(" + argument.text() + ")", ATOM);
            }
            if (function == BasicFunction.ABS && style != Style.FORMULA) {
                return Written.of(switch (style) {
                    case LATEX -> "\\left|" + argument.text() + "\\right|";
                    case MATHML -> row(mo("|") + argument.text() + mo("|"));
                    default -> "|" + argument.text() + "|";
                }, ATOM);
            }
            if (function instanceof SpecialFunction && (style == Style.LATEX || style == Style.MATHML)) {
                // W(x), and W₋₁(x) with its branch as a subscript
                boolean principal = function == SpecialFunction.LAMBERTW;
                if (style == Style.LATEX) {
                    return Written.of((principal ? "W" : "W_{-1}") + brackets(argument.text()), ATOM);
                }
                return Written.of(row((principal ? "<mi>W</mi>" : "<msub><mi>W</mi>" + row(mo("-") + "<mn>1</mn>") + "</msub>") + mo("\u2061") + brackets(argument.text())), ATOM);
            }
            if (style == Style.MATHML) {
                return Written.of(row("<mi>" + escape(function.name().toLowerCase()) + "</mi>" + mo("\u2061") + brackets(argument.text())), ATOM);
            }
            if (style == Style.FORMULA) {
                return Written.of(function.name().toLowerCase() + "(" + argument.text() + ")", ATOM);
            }
            return Written.of(function.stringify(argument.text()), ATOM);
        }

        /**
         * Like {@code RootSum[α³ + α + 1, ln(x - α) / (3 α² + 1)]}, as in Mathematica, but with the variable of the root
         * in it, and in LaTeX and MathML as a sum, of which the polynomial being zero is under the sum sign.
         */
        private Written rootSum(Written polynomial, Written summand) {
            return switch (style) {
                case JAVA, JAVA_DOUBLE -> throw new IllegalArgumentException("Can't write a sum over roots in Java");
                case LATEX -> Written.of("\\sum_{" + polynomial.text() + " = 0} " + brackets(summand.text()), PRODUCT);
                case MATHML -> Written.of(row("<munder>" + mo("∑") + row(polynomial.text() + mo("=") + "<mn>0</mn>") + "</munder>" + brackets(summand.text())), PRODUCT);
                default -> Written.of("RootSum[" + polynomial.text() + ", " + summand.text() + "]", ATOM);
            };
        }

        /**
         * Like {@code Root[α⁵ - α - 1, 1]}, as in Mathematica, but with the variable of the root in it.
         */
        private Written root(Written polynomial, int index) {
            return switch (style) {
                case JAVA, JAVA_DOUBLE -> throw new IllegalArgumentException("Can't write a root of a polynomial in Java");
                case LATEX -> Written.of("\\operatorname{Root}\\left[" + polynomial.text() + ", " + index + "\\right]", ATOM);
                case MATHML -> Written.of(row("<mi>Root</mi>" + mo("[") + polynomial.text() + mo(",") + "<mn>" + index + "</mn>" + mo("]")), ATOM);
                default -> Written.of("Root[" + polynomial.text() + ", " + index + "]", ATOM);
            };
        }

        /**
         * Like {@code Wₙ(z)}, with the branch as a subscript, like {@code W₋₁(x)} of {@link SpecialFunction#LAMBERTWM1},
         * and, if it can't be written as one, like {@code ProductLog[k, z]}, as in Mathematica.
         */
        private Written productLog(Written branch, Written argument) {
            return switch (style) {
                case JAVA, JAVA_DOUBLE -> throw new IllegalArgumentException("Can't write a branch of the Lambert W function in Java");
                case LATEX -> Written.of("W_{" + branch.text() + "}" + brackets(argument.text()), ATOM);
                case MATHML -> Written.of(row("<msub><mi>W</mi>" + row(branch.text()) + "</msub>" + mo("\u2061") + brackets(argument.text())), ATOM);
                case FORMULA -> Written.of("productlog(" + branch.text() + ", " + argument.text() + ")", ATOM);
                default -> Written.of(subscript(branch.text())
                    .map(subscript -> "W" + subscript + brackets(argument.text()))
                    .orElseGet(() -> "ProductLog[" + branch.text() + ", " + argument.text() + "]"), ATOM);
            };
        }

        /**
         * The text as a subscript, without spaces, if there are subscripts of all its characters.
         */
        private static Optional<String> subscript(String text) {
            StringBuilder result = new StringBuilder();
            for (char c : text.replace(" ", "").toCharArray()) {
                int letter = SUBSCRIPT_LETTERS.indexOf(c);
                if (c >= '0' && c <= '9') {
                    result.append(TextUtils.subscript(c - '0'));
                } else if (c == '-') {
                    result.append('₋');
                } else if (c == '+') {
                    result.append('₊');
                } else if (letter >= 0) {
                    result.append(SUBSCRIPTS.charAt(letter));
                } else {
                    return Optional.empty();
                }
            }
            return Optional.of(result.toString());
        }

        private static final String SUBSCRIPT_LETTERS = "aehijklmnoprstuvx";
        private static final String SUBSCRIPTS = "ₐₑₕᵢⱼₖₗₘₙₒₚᵣₛₜᵤᵥₓ";

        private String bracketed(Written written, int precedence) {
            return written.precedence() < precedence ? brackets(written.text()) : written.text();
        }

        private String brackets(String text) {
            return switch (style) {
                case LATEX -> "\\left(" + text + "\\right)";
                case MATHML -> row(mo("(") + text + mo(")"));
                default -> "(" + text + ")";
            };
        }

        private static String row(String content) {
            return "<mrow>" + content + "</mrow>";
        }

        private static String mo(String operator) {
            return "<mo>" + escape(operator) + "</mo>";
        }

        private String name(String name) {
            Matcher indexed = INDEXED.matcher(name);
            String base = indexed.matches() ? indexed.group(1) : name;
            String index = indexed.matches() ? indexed.group(2) : null;
            String greek = GREEK.get(base.toLowerCase());
            // a greek letter before a name, like Δa for the uncertainty in a
            String letter = greek == null && base.length() > 1 && isGreek(base.charAt(0)) ? base.substring(0, 1) : null;
            if (style == Style.FORMULA) {
                return name;
            }
            if (style == Style.JAVA) {
                return switch (name) {
                    case "pi", "π", "𝜋" -> FIELD + ".pi()";
                    case "phi", "φ", "ϕ", "𝜑" -> FIELD + ".getConstant(\"phi\").orElseThrow()";
                    default -> name;
                };
            }
            if (style == Style.JAVA_DOUBLE) {
                return switch (name) {
                    case "pi", "π", "𝜋" -> "Math.PI";
                    case "phi", "φ", "ϕ", "𝜑" -> "((1 + Math.sqrt(5)) / 2)";
                    default -> name;
                };
            }
            if (style == Style.MATHML) {
                String written = letter == null ? "<mi>" + escape(greek != null ? greek : base) + "</mi>"
                    : row("<mi>" + letter + "</mi><mi>" + escape(base.substring(1)) + "</mi>");
                return index == null ? written : "<msub>" + written + "<mn>" + index + "</mn></msub>";
            }
            if (style == Style.LATEX) {
                String written = greek != null ? "\\" + base.toLowerCase() + " "
                    : letter != null ? latex(letter.charAt(0)) + " " + base.substring(1)
                    : base;
                return index == null ? written.strip() : written.strip() + "_{" + index + "}";
            }
            String written = greek != null ? greek : base;
            return index == null ? written : written + TextUtils.subscript(Long.parseLong(index));
        }
    }
}

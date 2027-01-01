package org.meeuw.math.arithmetic.ast;

import java.math.BigInteger;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.arithmetic.ast.infix.InfixParser;
import org.meeuw.math.arithmetic.ast.infix.ParseException;
import org.meeuw.math.arithmetic.ast.infix.TokenMgrException;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.operators.BasicAlgebraicBinaryOperator;
import org.meeuw.math.text.TextUtils;

/**
 * Utilities related to Abstract Syntax trees of {@link AlgebraicElement}s and (at least for now) {@link AlgebraicBinaryOperator}s
 *
 * @since 0.19
 */
public class AST {

    private AST() {

    }


    public static BigInteger streamSize(int numberOfLeaves, int numberOfOperators) {

        return IntegerUtils.catalan(numberOfLeaves - 1).multiply(BigInteger.valueOf(numberOfLeaves).pow(numberOfLeaves - 1));

    }
    /**
     * Return a stream of all possible AST expression with given leaves and operators
     * @param leaves
     * @param operators
     */
    public static <E extends AlgebraicElement<E>> Stream<Expression<E>> stream(
        List<E> leaves, Collection<AlgebraicBinaryOperator> operators) {
        return stream(leaves, operators, BinaryOperation::new);
    }

    /**
     * Like {@link #stream(List, Collection)}, but the operations are made by {@code operation}, e.g. to make an
     * {@link IntPowerOperation} for {@link org.meeuw.math.operators.BasicAlgebraicBinaryOperator#POWER}.
     *
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Stream<Expression<E>> stream(
        List<E> leaves, Collection<AlgebraicBinaryOperator> operators, Operation<E> operation) {
        if (leaves.size() == 1) {
            return Stream.of(new Value<>(leaves.get(0)));
        }
        return IntStream.range(1, leaves.size())
            .boxed()
            .flatMap(i -> {
                List<E> leftLeaves = leaves.subList(0, i);
                List<E> rightLeaves = leaves.subList(i, leaves.size());
                return stream(leftLeaves, operators, operation)
                    .flatMap(left -> stream(rightLeaves, operators, operation)
                        .flatMap(right -> operators.stream()
                            .map(op -> operation.of(op, left, right)))
                    );
            });
    }

    /**
     * Makes a {@link BinaryOperation} of an operator and its operands.
     *
     * @since 1.1
     */
    @FunctionalInterface
    public interface Operation<E extends AlgebraicElement<E>> {
        BinaryOperation<E> of(AlgebraicBinaryOperator operator, Expression<E> left, Expression<E> right);
    }


    /**
     * Given an AST Expression, convert it to infix notation (using brackets)
     */
    public static String toInfix(Expression<?> expr) {
        return toInfix(expr, 0);
    }

    private static String toInfix(Expression<?> expr, int level) {
        if (expr instanceof Value<?> value) {
            return value.getValue().toString();
        } else if (expr instanceof Variable<?> variable) {
            return variable.getValue().get().toString();
        } else if (expr instanceof BinaryOperation<?> binOp) {
            String left = toInfix(binOp.getLeft(), level + 1);
            if (binOp.getOperator() == BasicAlgebraicBinaryOperator.POWER && left.startsWith("-")) {
                // -2 ^ 2 would be -(2 ^ 2)
                left = "(" + left + ")";
            }
            String right = toInfix(binOp.getRight(), level + 1);
            String stringify = binOp.getOperator().stringify(left, right);
            if (level ==0 ) {
                return stringify;
            } else {
                return "(" + stringify + ")";
            }
        } else if (expr instanceof UnaryOperation<?> unOp) {
            String operand = toInfix(unOp.getOperand(), level + 1);
            String stringify = unOp.getOperator().stringify(operand);
            if (level == 0) {
                return stringify;
            } else {
                return "(" + stringify + ")";
            }
        } else if (expr instanceof FunctionApplication<?> application) {
            return application.getFunction().stringify(toInfix(application.getArgument(), level + 1));
        }
        throw new IllegalArgumentException("Unknown Expression type");
    }


    public static <E extends AlgebraicElement<E>>  Expression<E> parse(String parse, AlgebraicStructure<E> field)  {
        return parse(parse, field, (sign, name) ->
            field.getConstant(name).map(c -> withSign(sign, c, field))
        );
    }

    /**
     * Applies a (unary) sign to an element. For additive groups, a {@code -} means negation, for (multiplicative) groups it means the inverse.
     * @param sign {@code null}, {@code "+"} or {@code "-"}
     */
    @SuppressWarnings("unchecked")
    public static <E extends AlgebraicElement<E>> E withSign(String sign, E c, AlgebraicStructure<E> field) {
        if (c instanceof AdditiveGroupElement<?> groupElement) {
            if ("-".equals(sign)) {
                return (E) groupElement.negation();
            } else {
                return c;
            }
        } else if (c instanceof GroupElement<?> groupElement) {
            if ("-".equals(sign)) {
                return (E) groupElement.inverse();
            } else {
                return c;
            }
        } else {
            if (sign != null) {
                // it may be parseable?
                return field.fromString(sign + c);
            }
            return c;
        }
    }

    /**
     * A 'mixed number' like {@code 1³⁄₅} (as e.g. produced by rational numbers in 'INTEGER_AND_FRACTION' mode). If {@link TextUtils#undo(CharSequence)} would be applied to this directly, it would become {@code 13/5}, which is something else entirely.
     */
    static final Pattern MIXED_NUMBER = Pattern.compile("(\\d+)([⁰¹²³⁴⁵⁶⁷⁸⁹]+)\u2044([₀₁₂₃₄₅₆₇₈₉]+)");

    /**
     * A number in scientific notation, like {@code 1.5·10⁻¹⁶} (optionally followed by an imaginary unit), as e.g. produced by real and complex numbers.
     */
    static final Pattern SCIENTIFIC_NOTATION = Pattern.compile("\\d+(?:\\.\\d+)?\u00B710[⁻⁺]?[⁰¹²³⁴⁵⁶⁷⁸⁹]+[ijk]?");

    /**
     * Prepares a string for the {@link InfixParser}. Mixed numbers, scientific notation and numbers with overlined digits are made quoted literals, and {@link TextUtils#undo(CharSequence)} is applied. All this not to (already) quoted literals, which are passed as is to {@link AlgebraicStructure#fromString(String)}.
     * @since 0.23
     */
    static String prepare(String parse) {
        StringBuilder result = new StringBuilder();
        String[] parts = parse.split("\"", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                result.append('"');
            }
            if (i % 2 == 0) {
                // mixed numbers are handed as one literal to the structure, so that they are not confused with a division
                String part = MIXED_NUMBER.matcher(parts[i]).replaceAll("\"$1 $2\u2044$3\"");
                // so is scientific notation, which would otherwise be confused with a multiplication and a subtraction
                part = SCIENTIFIC_NOTATION.matcher(part).replaceAll("\"$0\"");
                // and numbers with overlined (repeating) digits, which the parser would not recognize as one number otherwise
                part = OVERLINED_NUMBER.matcher(part).replaceAll("\"$0\"");
                result.append(undoOutsideQuotes(part));
            } else {
                result.append(parts[i]);
            }
        }
        return result.toString();
    }

    /**
     * Applies {@link TextUtils#undo(CharSequence)}, but not to quoted literals.
     */
    static String undoOutsideQuotes(String parse) {
        StringBuilder result = new StringBuilder();
        String[] parts = parse.split("\"", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                result.append('"');
            }
            result.append(i % 2 == 0 ? TextUtils.undo(parts[i]) : parts[i]);
        }
        return result.toString();
    }

    /**
     * A number with repeating digits indicated by an overline (see {@link TextUtils#overLine(CharSequence)}), like {@code 0.16̅} (rational numbers) or
     * {@code 1̅3̅2₅} (p-adic numbers, digits above 9 are letters). The {@link TextUtils#undo(CharSequence) subscript of the base} must stay too.
     */
    static final Pattern OVERLINED_NUMBER = Pattern.compile("(?<![\\p{L}\\d.])(?:[0-9a-z.]|[0-9a-z]\u0305)*[0-9a-z]\u0305(?:[0-9a-z.]|[0-9a-z]\u0305)*[₀₁₂₃₄₅₆₇₈₉]*");

    static final Pattern SIMPLE_OPERAND = Pattern.compile("-?\\d+(?:\\.\\d+)?|[\\p{L}𝜋𝜑][\\p{L}\\p{N}]*");

    /**
     * Makes the string representation of an element (e.g. the result of an evaluation) usable as an operand in a new expression. E.g. the complex number {@code -3 + i} must become {@code "-3 + i"}, otherwise {@code -3 + i ⋅ i} would mean something else than intended.
     * <p>
     * Simple numbers and names are left alone, everything else is quoted, so it will be parsed as a whole by {@link AlgebraicStructure#fromString(String)}.
     * @since 0.23
     */
    public static String asOperand(String element) {
        String stripped = element.strip();
        if (SIMPLE_OPERAND.matcher(stripped).matches() || stripped.contains("\"")) {
            return stripped;
        }
        return "\"" + stripped + "\"";
    }

    public static <E extends AlgebraicElement<E>>  Expression<E> parse(String parse, AlgebraicStructure<E> field, BiFunction<String, String, Optional<E>> getConstant)  {
        return parse(parse, field, getConstant, s -> Optional.empty());
    }

    /**
     * As {@link #parse(String, AlgebraicStructure)}, but literals (numbers, and the contents of quoted strings) are first offered to {@code literals}.
     * This can e.g. be used to recognize a (rounded) representation of a previous result, and use the actual (more precise) value of it.
     * @since 0.24
     */
    public static <E extends AlgebraicElement<E>>  Expression<E> parse(String parse, AlgebraicStructure<E> field, Function<String, Optional<E>> literals)  {
        return parse(parse, field, (sign, name) ->
            field.getConstant(name).map(c -> withSign(sign, c, field)),
            literals
        );
    }

    public static <E extends AlgebraicElement<E>>  Expression<E> parse(String parse, AlgebraicStructure<E> field, BiFunction<String, String, Optional<E>> getConstant, Function<String, Optional<E>> literals)  {
        try {
            InfixParser<E> parser = new InfixParser<>(prepare(parse), field, getConstant).withLiterals(literals);
            return parser.parse();
        } catch (ParseException | TokenMgrException e) {
            // Perhaps the complete string is just one element, in the structure's own notation (e.g. a polynomial like 7\u00b7x + x\u00b2)
            return asLiteral(parse, field, literals).orElseThrow(() -> new IllegalArgumentException(e.getMessage(), e));
        }
    }

    /**
     * Parses a {@link org.meeuw.math.Formula formula}, keeping its names: each is a {@link Variable}, with the value
     * {@code values} gives it, or, if it gives none, the {@link AlgebraicStructure#getConstant(String) constant} of the
     * field with that name (like {@code pi}). So it can
     * be both evaluated and {@link ExpressionFormatter written}.
     *
     * @param values the values of the names
     * @throws IllegalArgumentException if it can't be parsed, or a name is unknown
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> formula(String formula, AlgebraicStructure<E> field, Function<String, Optional<E>> values) {
        return parseFormula(formula, field, name -> values.apply(name)
            .or(() -> field.getConstant(name))
            .map(value -> () -> value));
    }

    /**
     * Parses a {@link org.meeuw.math.Formula formula} only to {@link ExpressionFormatter write} it: its names are
     * {@link Variable}s, but have no values, unless they are the constants of the field.
     *
     * @throws IllegalArgumentException if it can't be parsed
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Expression<E> formula(String formula, AlgebraicStructure<E> field) {
        return parseFormula(formula, field, name -> Optional.of(field.getConstant(name)
            .<Supplier<E>>map(value -> () -> value)
            .orElse(() -> {
                throw new IllegalStateException("No value for " + name + " in " + formula);
            })));
    }

    /**
     * Parses an {@link Equation} of two {@link #formula(String, AlgebraicStructure) formulas}, like {@code x^2 = 5}.
     *
     * @throws IllegalArgumentException if it can't be parsed, or is not an equation
     * @since 1.1
     */
    public static <E extends AlgebraicElement<E>> Equation<E> equation(String equation, AlgebraicStructure<E> field) {
        try {
            return new InfixParser<>(equation, field, (sign, name) -> Optional.<E>empty())
                .withVariables(name -> Optional.of(field.getConstant(name)
                    .<Supplier<E>>map(value -> () -> value)
                    .orElse(() -> {
                        throw new IllegalStateException("No value for " + name + " in " + equation);
                    })))
                .equation();
        } catch (ParseException | TokenMgrException e) {
            throw new IllegalArgumentException(equation + ": " + e.getMessage(), e);
        }
    }

    private static <E extends AlgebraicElement<E>> Expression<E> parseFormula(String formula, AlgebraicStructure<E> field, Function<String, Optional<Supplier<E>>> variables) {
        try {
            return new InfixParser<>(formula, field, (sign, name) -> Optional.<E>empty())
                .withVariables(variables)
                .parse();
        } catch (ParseException | TokenMgrException e) {
            throw new IllegalArgumentException(formula + ": " + e.getMessage(), e);
        }
    }

    private static <E extends AlgebraicElement<E>> Optional<Expression<E>> asLiteral(String parse, AlgebraicStructure<E> field, Function<String, Optional<E>> literals) {
        try {
            String stripped = parse.strip();
            return Optional.of(new Value<>(literals.apply(stripped).orElseGet(() -> field.fromString(stripped))));
        } catch (RuntimeException notParsable) {
            return Optional.empty();
        }
    }




}

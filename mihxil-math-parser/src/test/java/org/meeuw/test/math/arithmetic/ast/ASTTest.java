package org.meeuw.test.math.arithmetic.ast;

import lombok.extern.java.Log;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.BasicAlgebraicUnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.RealField.INSTANCE;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;

@Log
class ASTTest {

    @Test
    void test() {
        BinaryOperation<RealNumber> op = new Value<>(exactly(2d)).times(
            new UnaryOperation<>(BasicAlgebraicUnaryOperator.SQR,
                new BinaryOperation<>(ADDITION,
                    new Value<>(exactly(3d)), new Value<>(exactly(8d))
                )
            )
        );
        assertThat(op.eval().getValue()).isEqualTo(2 * Math.pow(3 + 8, 2));
    }

    @Test
    void canonize() {
        assertThat(
            new Value<>(exactly(3d))
                .plus(new Value<>(exactly(2d))
            ).canonize(INSTANCE).toString()).isEqualTo("(binary:(value:2) + (value:3))");


        var sub=
            new Value<>(exactly(3d)).minus(new Value<>(exactly(8d)));

        var prod1 = sub.times( new Value<>(exactly(3)));
        var prod2 = prod1.reverse();

        log.info(AST.toInfix(prod2.canonize(INSTANCE)));
        log.info(AST.toInfix(prod2));
        log.info(AST.toInfix(prod2.reverse()));
        log.info(AST.toInfix(prod2.reverse().canonize(INSTANCE)));

        assertThat(
            prod2.canonize(INSTANCE))
            .isEqualTo(prod1.canonize(INSTANCE));

    }



    @Test
    void equivalence() {
        assertThat(new Value<>(exactly(2d)).canonize(INSTANCE)).isEqualTo(new Value<>(exactly(2d)));

        assertThat(new BinaryOperation<>(MULTIPLICATION,
            new Value<>(exactly(2d)),
            new Value<>(exactly(3d))
            ).canonize(INSTANCE)).isEqualTo(
            new BinaryOperation<>(MULTIPLICATION,
                new Value<>(exactly(3d)),
                new Value<>(exactly(2d))
            ).canonize(INSTANCE));
        assertThat(
            new BinaryOperation<>(DIVISION,
                new Value<>(exactly(2d)), new Value<>(exactly(3d))
            ).canonize(INSTANCE)).isNotEqualTo(
            new BinaryOperation<>(DIVISION,
                new Value<>(exactly(3d)), new Value<>(exactly(2d))
            ).canonize(INSTANCE));
    }

    /**
     * Products and sums that only differ in how they are grouped, are not essentially different either. Built like the
     * expression finder of the demo builds them: {@code *} is parsed as the group operation, not as multiplication.
     */
    @Test
    void associativity() {
        Value<RealNumber> one = new Value<>(exactly(1d));
        Value<RealNumber> two = new Value<>(exactly(2d));
        Value<RealNumber> three = new Value<>(exactly(3d));
        Value<RealNumber> four = new Value<>(exactly(4d));
        Value<RealNumber> seven = new Value<>(exactly(7d));
        Value<RealNumber> eight = new Value<>(exactly(8d));

        String expected = AST.toInfix(four.times(seven).times(seven));
        assertThat(AST.toInfix(seven.times(seven).times(four).canonize(INSTANCE))).isEqualTo(expected);
        assertThat(AST.toInfix(seven.times(seven.times(four)).canonize(INSTANCE))).isEqualTo(expected);
        assertThat(AST.toInfix(four.times(seven).times(seven).canonize(INSTANCE))).isEqualTo(expected);

        var difference = eight.dividedBy(seven).minus(four);
        assertThat(difference.times(seven.times(seven)).canonize(INSTANCE))
            .isEqualTo(difference.times(seven).times(seven).canonize(INSTANCE));
        assertThat(one.plus(two).plus(three).canonize(INSTANCE))
            .isEqualTo(one.plus(three.plus(two)).canonize(INSTANCE));

        // but not when the operator differs within the chain
        assertThat(one.plus(two).times(three).canonize(INSTANCE))
            .isNotEqualTo(one.plus(two.times(three)).canonize(INSTANCE));
        assertThat(eight.minus(three).minus(two).canonize(INSTANCE))
            .isNotEqualTo(eight.minus(three.minus(two)).canonize(INSTANCE));
    }

    @Test
    void parseInfix() {
        Expression<RealNumber> exp = AST.parse("(3 * (8 - 3)) + 8", INSTANCE);
        log.info(AST.toInfix(exp.canonize(INSTANCE)));
        Expression<RealNumber> exp2 = AST.parse("((8 - 3) * 3) + 8", INSTANCE);
        log.info(AST.toInfix(exp2.canonize(INSTANCE)));
    }

    @Test
    void parseInfix1(){
        String s = "(1 + 2) + 200";
        Expression<?> parse = AST.parse(s, INSTANCE);
        assertThat(parse).isInstanceOf(BinaryOperation.class);
    }

    @Test
    void signBeforePower() {
        assertThat(AST.parse("-2^2", INSTANCE).eval().doubleValue()).isEqualTo(-4d);
        assertThat(AST.parse("(-2)^2", INSTANCE).eval().doubleValue()).isEqualTo(4d);
        assertThat(AST.parse("3 - 2^2", INSTANCE).eval().doubleValue()).isEqualTo(-1d);
        assertThat(AST.parse("3 * -2^2", INSTANCE).eval().doubleValue()).isEqualTo(-12d);
        assertThat(AST.parse("+2^2", INSTANCE).eval().doubleValue()).isEqualTo(4d);
        assertThat(AST.parse("2^-1", INSTANCE).eval().doubleValue()).isEqualTo(0.5d);
        assertThat(AST.parse("-2^-1", INSTANCE).eval().doubleValue()).isEqualTo(-0.5d);
        assertThat(AST.parse("-2", INSTANCE).eval().doubleValue()).isEqualTo(-2d);
        assertThat(AST.formula("-x^2", INSTANCE, n -> Optional.of(exactly(3))).eval().doubleValue()).isEqualTo(-9d);
        assertThat(AST.formula("-sin(x)^2", INSTANCE, n -> Optional.of(exactly(0))).eval().doubleValue()).isEqualTo(-0d);
    }

    /**
     * Factors without an operator between them are multiplied, like in Mathematica, as tightly as {@code *}: but a sign
     * makes a sum, and a word that is an operator stays one.
     */
    @Test
    void implicitMultiplication() {
        assertThat(AST.parse("2 3", INSTANCE).eval().doubleValue()).isEqualTo(6d);
        assertThat(AST.parse("2 (3 + 1)", INSTANCE).eval().doubleValue()).isEqualTo(8d);
        assertThat(AST.parse("(1 + 1)(3 + 1)", INSTANCE).eval().doubleValue()).isEqualTo(8d);
        assertThat(AST.parse("2 3^2", INSTANCE).eval().doubleValue()).isEqualTo(18d);
        assertThat(AST.parse("1 / 2 4", INSTANCE).eval().doubleValue()).isEqualTo(2d);
        assertThat(AST.parse("2 -3", INSTANCE).eval().doubleValue()).isEqualTo(-1d);
        assertThat(AST.parse("2 + 3 4", INSTANCE).eval().doubleValue()).isEqualTo(14d);
        assertThat(AST.parse("2 sqrt(4)", INSTANCE).eval().doubleValue()).isEqualTo(4d);
        assertThat(AST.parse("2 pi", INSTANCE).eval().doubleValue()).isCloseTo(2 * Math.PI, within(1e-12));
        assertThat(AST.formula("x (x + 1)", INSTANCE, n -> Optional.of(exactly(3))).eval().doubleValue()).isEqualTo(12d);
        assertThat(AST.parse("pi (1 + 1)", INSTANCE).eval().doubleValue()).isCloseTo(2 * Math.PI, within(1e-12));
        assertThatThrownBy(() -> AST.parse("foo(1)", INSTANCE)).isInstanceOf(IllegalArgumentException.class);
        assertThat(AST.formula("2 x y", INSTANCE, n -> Optional.of(exactly(n.equals("x") ? 3 : 5))).eval().doubleValue()).isEqualTo(30d);
        // as the unicode of the formatter writes it, so that can be entered again
        Expression<RealNumber> written = AST.formula("2 * x * sin(x)^2", INSTANCE);
        assertThat(ExpressionFormatter.unicode(written)).isEqualTo("2 x sin(x)²");
        assertThat(AST.formula("2 x sin(x)^2", INSTANCE)).isEqualTo(written);
    }

    /**
     * A name of more than one letter directly followed by a parenthesis, that is not that of a function, is not taken as
     * a product, but as a function that is not known.
     */
    @Test
    void unknownFunction() {
        assertThatThrownBy(() -> AST.formula("sech(x)", INSTANCE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unknown function sech")
            .hasMessageContaining("sinh");
        assertThatThrownBy(() -> AST.formula("2 - csch(x)", INSTANCE)).hasMessageContaining("Unknown function csch");
        assertThat(AST.formula("x(x + 1)", INSTANCE, n -> Optional.of(exactly(3))).eval().doubleValue()).isEqualTo(12d);
        assertThat(AST.formula("ab (x + 1)", INSTANCE, n -> Optional.of(exactly(3))).eval().doubleValue()).isEqualTo(12d);
        assertThat(AST.formula("ab * (x + 1)", INSTANCE, n -> Optional.of(exactly(3))).eval().doubleValue()).isEqualTo(12d);
        assertThat(AST.parse("pi(1 + 1)", INSTANCE).eval().doubleValue()).isCloseTo(2 * Math.PI, within(1e-12));
    }

    /**
     * The hyperbolic functions that are no operators of their own are written with those that are.
     */
    @Test
    void hyperbolic() {
        assertThat(AST.formula("tanh(x)", INSTANCE, n -> Optional.of(exactly(0.5))).eval().doubleValue()).isCloseTo(Math.tanh(0.5), within(1e-12));
        assertThat(AST.formula("coth(x)", INSTANCE, n -> Optional.of(exactly(0.5))).eval().doubleValue()).isCloseTo(1 / Math.tanh(0.5), within(1e-12));
        assertThat(AST.formula("asinh(x)", INSTANCE, n -> Optional.of(exactly(0.5))).eval().doubleValue()).isCloseTo(Math.log(0.5 + Math.sqrt(1.25)), within(1e-12));
        assertThat(AST.formula("acosh(x)", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isCloseTo(Math.log(2 + Math.sqrt(3)), within(1e-12));
        assertThat(AST.formula("atanh(x)", INSTANCE, n -> Optional.of(exactly(0.5))).eval().doubleValue()).isCloseTo(Math.log(3) / 2, within(1e-12));
        assertThat(ExpressionFormatter.unicode(AST.formula("tanh(x)", INSTANCE))).isEqualTo("sinh(x) / cosh(x)");
    }

    /**
     * A power after a name and a parenthesis is that of what is between the parentheses only, like after a number.
     */
    @Test
    void powerAfterImplicitProduct() {
        assertThat(AST.formula("x (x + 1)^2", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isEqualTo(18d);
        assertThat(AST.formula("x(x + 1)^2", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isEqualTo(18d);
        assertThat(AST.formula("2 (x + 1)^2", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isEqualTo(18d);
        assertThat(AST.formula("x (x + 1)^2 (x + 2)", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isEqualTo(72d);
        assertThat(AST.formula("x (x + 1)", INSTANCE, n -> Optional.of(exactly(2))).eval().doubleValue()).isEqualTo(6d);
    }

    @Test
    void negativeBaseToInfix() {
        Expression<RealNumber> power = new BinaryOperation<>(POWER, new Value<>(exactly(-2)), new Value<>(exactly(2)));
        assertThat(AST.parse(AST.toInfix(power), INSTANCE).eval().doubleValue()).isEqualTo(4d);
    }

    @Test
    void parseInfix2(){
        String s = "1 + -1";
        Expression<RealNumber> parse = AST.parse(s, INSTANCE);
        assertThat(parse).isInstanceOf(BinaryOperation.class);
    }

    @Test
    void stream() {
        assertThat(AST.stream(
            List.of(INSTANCE.element(1),
                INSTANCE.element(2)),
            List.of(
                ADDITION,MULTIPLICATION)
        ).toList().toString()).isEqualTo("[(binary:(value:1) + (value:2)), (binary:(value:1) ⋅ (value:2))]");
    }

    @Test
    void streamSize() {
        assertThat(AST.stream(
            List.of(INSTANCE.element(1),
                INSTANCE.element(2)),
            List.of(
                ADDITION,MULTIPLICATION)
        ).toList()).hasSize(AST.streamSize(2, 2).intValue());
    }

    @Test
    public void asOperand() {
        assertThat(AST.asOperand("12")).isEqualTo("12");
        assertThat(AST.asOperand("-1.5")).isEqualTo("-1.5");
        assertThat(AST.asOperand("k")).isEqualTo("k");
        assertThat(AST.asOperand("r1")).isEqualTo("r1");
        assertThat(AST.asOperand("-3 + i")).isEqualTo("\"-3 + i\"");
        assertThat(AST.asOperand("³⁄₂")).isEqualTo("\"³⁄₂\"");
        assertThat(AST.asOperand("1·10⁻¹⁶")).isEqualTo("\"1·10⁻¹⁶\"");
    }

    @Test
    public void quotedLiteralsAreLeftAlone() {
        // a quoted literal must not be rewritten, also if it contains a mixed number or scientific notation
        assertThat(AST.parse("\"1.5·10³\" + 1", INSTANCE).eval().doubleValue()).isEqualTo(1501.0);
        assertThat(AST.parse("1.5·10³ + 1", INSTANCE).eval().doubleValue()).isEqualTo(1501.0);
    }

    @Test
    void unaryOperationToInfix() {
        Expression<RealNumber> negated = AST.parse("-(1 + 2)", INSTANCE);
        assertThat(negated).isInstanceOf(UnaryOperation.class);
        assertThat(AST.toInfix(negated)).isEqualTo("-(1 + 2)");
        assertThat(negated.eval().doubleValue()).isEqualTo(-3d);

        Expression<RealNumber> nested = AST.parse("2 * -(1 + 2)", INSTANCE);
        assertThat(AST.toInfix(nested)).isEqualTo("2 * (-(1 + 2))");
        assertThat(nested.eval().doubleValue()).isEqualTo(-6d);
        Expression<RealNumber> function = AST.parse("-sqrt(4) + 1", INSTANCE);
        assertThat(AST.toInfix(function)).isEqualTo("(-(√4)) + 1");
        assertThat(function.eval().doubleValue()).isEqualTo(-1d);
    }

    /**
     * {@code ⋅} is multiplication, {@code *} the (group) operation.
     */
    @Test
    void operatorSymbols() {
        assertThat(AST.toInfix(AST.parse("2 ⋅ 3", INSTANCE))).isEqualTo("2 ⋅ 3");
        assertThat(AST.toInfix(AST.parse("2 * 3", INSTANCE))).isEqualTo("2 * 3");
    }

    @Test
    void constants() {
        assertThat(AST.parse("2 * pi", INSTANCE).eval().doubleValue()).isCloseTo(2 * Math.PI, within(1e-12));
        assertThat(AST.parse("-pi", INSTANCE).eval().doubleValue()).isCloseTo(-Math.PI, within(1e-12));
        assertThat(AST.parse("+e", INSTANCE).eval().doubleValue()).isCloseTo(Math.E, within(1e-12));
    }

    @Test
    void parseWithLiterals() {
        Expression<RealNumber> parsed = AST.parse("2 + 1", INSTANCE,
            literal -> "2".equals(literal) ? Optional.of(exactly(5)) : Optional.empty());
        assertThat(parsed.eval().doubleValue()).isEqualTo(6d);
    }

    @Test
    void parseAsOneLiteral() {
        // the parser doesn't understand ±, but the structure itself does
        Expression<RealNumber> parsed = AST.parse("1.5 ± 0.1", INSTANCE);
        assertThat(parsed).isInstanceOf(Value.class);
        assertThat(parsed.eval().doubleValue()).isEqualTo(1.5);
    }

    @Test
    void parseUnparsable() {
        assertThatThrownBy(() -> AST.parse("1 + + )", INSTANCE))
            .isInstanceOf(IllegalArgumentException.class);
    }
}

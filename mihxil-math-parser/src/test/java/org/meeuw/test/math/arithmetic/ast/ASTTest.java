package org.meeuw.test.math.arithmetic.ast;

import lombok.extern.java.Log;

import java.math.BigInteger;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.integers.NaturalNumber;
import org.meeuw.math.abstractalgebra.integers.NaturalNumbers;
import org.meeuw.math.abstractalgebra.permutations.Permutation;
import org.meeuw.math.abstractalgebra.permutations.PermutationGroup;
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
    void withSignInMultiplicativeGroup() {
        PermutationGroup group = PermutationGroup.ofDegree(3);
        Permutation cycle = group.stream().filter(p -> !p.inverse().equals(p)).findFirst().orElseThrow();

        assertThat(AST.withSign("-", cycle, group)).isEqualTo(cycle.inverse());
        assertThat(AST.withSign("+", cycle, group)).isSameAs(cycle);
        assertThat(AST.withSign(null, cycle, group)).isSameAs(cycle);
    }

    @Test
    void withSignWithoutNegationOrInverse() {
        NaturalNumber three = NaturalNumbers.INSTANCE.newElement(BigInteger.valueOf(3));

        assertThat(AST.withSign(null, three, NaturalNumbers.INSTANCE)).isSameAs(three);
        assertThat(AST.withSign("+", three, NaturalNumbers.INSTANCE)).isEqualTo(three);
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

package org.meeuw.math.arithmetic.ast;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.operators.AlgebraicBinaryOperator;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.ADDITION;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.MULTIPLICATION;

@Getter
@EqualsAndHashCode(callSuper = true)
public class BinaryOperation<E extends AlgebraicElement<E>> extends AbstractExpression<E>  {
    private final AlgebraicBinaryOperator operator;
    private final Expression<E> left;
    private final Expression<E> right;

    public BinaryOperation(
        AlgebraicBinaryOperator operator,
        Expression<E> left,
        Expression<E> right) {
        this.operator = operator;
        this.left = left;
        this.right = right;
    }

    public BinaryOperation<E> reverse() {
        return new BinaryOperation<>(operator, right, left);
    }

    /**
     * Canonize this BinaryOperation. i.e., if the operator is commutative, put the smallest value on the left size.
     * If it is associative too, like the addition and multiplication of numbers, all operands of a chain of it are
     * sorted, and combined from the left: {@code (4 ⋅ 7) ⋅ 7}, {@code (7 ⋅ 7) ⋅ 4} and {@code 7 ⋅ (4 ⋅ 7)} all become
     * {@code (4 ⋅ 7) ⋅ 7}, since they are not essentially different.
     *
     * @return A new BinaryOperator unless this BinaryOperator is already canonical (then it simply returns {@code this})
     */
    @Override
    public BinaryOperation<E> canonize(AlgebraicStructure<E> structure) {
        if (structure.isCommutative(operator) && isAssociative(structure)) {
            List<Expression<E>> operands = new ArrayList<>();
            collectOperands(structure, this, operands);
            operands.sort(Expression::compareTo);
            BinaryOperation<E> result = new BinaryOperation<>(operator, operands.get(0), operands.get(1));
            for (int i = 2; i < operands.size(); i++) {
                result = new BinaryOperation<>(operator, result, operands.get(i));
            }
            return result.equals(this) ? this : result;
        }
        Expression<E> cleft = left.canonize(structure);
        Expression<E> cright = right.canonize(structure);
        if (structure.isCommutative(operator) && cleft.compareTo(  cright) > 0)  {
            return new BinaryOperation<>(operator, cright, cleft);
        } else {
            if (cleft == left && cright == right) {
                return this;
            } else {
                return new BinaryOperation<>(operator, cleft, cright);
            }
        }
    }

    /**
     * The operands of a chain of this operator, each canonized.
     */
    private void collectOperands(AlgebraicStructure<E> structure, Expression<E> expression, List<Expression<E>> operands) {
        if (expression instanceof BinaryOperation<E> binary && binary.operator.equals(operator)) {
            collectOperands(structure, binary.left, operands);
            collectOperands(structure, binary.right, operands);
        } else {
            operands.add(expression.canonize(structure));
        }
    }

    /**
     * Whether the operator is associative in the structure: addition in an {@link AdditiveSemiGroup}, and
     * multiplication in a {@link MultiplicativeSemiGroup}, which are associative by definition.
     */
    private boolean isAssociative(AlgebraicStructure<E> structure) {
        return (operator == ADDITION && structure instanceof AdditiveSemiGroup<?>)
            || (operator == MULTIPLICATION && structure instanceof MultiplicativeSemiGroup<?>);
    }

    @Override
    public E eval() {
        return operator.apply(left.eval(), right.eval());
    }

    @Override
    public String toString() {
        return "(binary:" + operator.stringify(
            left.toString(),
            right.toString() + ")"
        );
    }


    @Override
    public int compareTo(Expression<E> o) {
        return toString().compareTo(o.toString());
    }
}

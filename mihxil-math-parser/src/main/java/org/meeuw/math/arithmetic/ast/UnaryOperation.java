package org.meeuw.math.arithmetic.ast;


import lombok.EqualsAndHashCode;
import lombok.Getter;

import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.operators.AlgebraicUnaryOperator;

@Getter
@EqualsAndHashCode(callSuper = true)
public class UnaryOperation<E extends AlgebraicElement<E>> extends AbstractExpression<E> {
    private final AlgebraicUnaryOperator operator;
    private final Expression<E> operand;

    public UnaryOperation(AlgebraicUnaryOperator operator, Expression<E> operand) {
        this.operator = operator;
        this.operand = operand;
    }

    @Override
    public E eval() {
        return operator.apply(operand.eval());
    }

    @Override
    public int compareTo(Expression<E> o) {
        return toString().compareTo(o.toString());
    }

    @Override
    public String toString() {
        return "(unary:" + operator.stringify(operand.toString()) + ")";
    }
}

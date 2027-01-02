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
package org.meeuw.math.symbolic;

import java.util.Optional;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.operators.*;

import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;
import static org.meeuw.math.operators.BasicAlgebraicUnaryOperator.*;

/**
 * Differentiates {@link Expression expressions}, see {@link #derivative(Expression, String, AlgebraicStructure)}.
 * <p>
 * By the rules of differentiation: the derivative of a sum is the sum of the derivatives, the product rule, the quotient
 * rule, the power rule (also for exponents that depend on the variable), and the chain rule with the derivatives of the
 * elementary functions, like {@code sin' = cos} and {@code ln'(x) = 1 / x}. The result is {@link Simplifier simplified}.
 *
 * @param <E> the type of the elements
 * @see <a href="https://en.wikipedia.org/wiki/Differentiation_rules">Wikipedia: Differentiation rules</a>
 * @see <a href="https://en.wikipedia.org/wiki/Derivative#Rules_of_computation">Wikipedia: Derivative, Rules of computation</a>
 * @since 1.1
 */
public final class Differentiator<E extends AlgebraicElement<E>> {

    private final String variable;
    private final AlgebraicStructure<E> structure;
    private final Expression<E> zero;
    private final Expression<E> one;
    private final Expression<E> two;

    @SuppressWarnings("unchecked")
    private Differentiator(String variable, AlgebraicStructure<E> structure) {
        if (!(structure instanceof AdditiveMonoid<?> additive) || !(structure instanceof MultiplicativeMonoid<?> multiplicative)) {
            throw new IllegalArgumentException("Can't differentiate in " + structure + ", which has no 0 and 1");
        }
        this.variable = variable;
        this.structure = structure;
        E unit = (E) multiplicative.one();
        this.zero = new Value<>((E) additive.zero());
        this.one = new Value<>(unit);
        this.two = new Value<>(ADDITION.apply(unit, unit));
    }

    /**
     * The derivative of the expression to the variable: of which the value is how fast that of the expression changes
     * with it. Other variables are constant.
     *
     * @param variable  the name of the variable, like {@code x}
     * @param structure the structure of its elements, which must be a ring, with {@code 0} and {@code 1}
     * @return the derivative, simplified
     * @throws IllegalArgumentException if the expression has an operator or function of which the derivative isn't known
     */
    public static <E extends AlgebraicElement<E>> Expression<E> derivative(Expression<E> expression, String variable, AlgebraicStructure<E> structure) {
        return Simplifier.simplify(new Differentiator<E>(variable, structure).derivative(expression), structure);
    }

    private boolean depends(Expression<E> expression) {
        return Simplifier.contains(expression, v -> v.getName().equals(variable));
    }

    private Expression<E> derivative(Expression<E> expression) {
        if (!depends(expression)) {
            return zero;
        }
        if (expression instanceof LogarithmicSum<E> sum) {
            // by the chain rule, if it is of an expression g
            return times(sum.getDerivative(), derivative(sum.getArgument()));
        }
        if (expression instanceof RootSum<E> sum) {
            Optional<Expression<E>> logarithmic = Integrator.logarithmicSum(sum, structure);
            if (logarithmic.isPresent() && logarithmic.get() instanceof LogarithmicSum<E> known) {
                return times(known.getDerivative(), derivative(known.getArgument()));
            }
            // the root does not depend on the variable
            return new RootSum<>(sum.getRoot(), sum.getPolynomial(), derivative(sum.getSummand()));
        }
        if (expression instanceof Variable<E>) {
            return one;
        }
        if (expression instanceof BinaryOperation<E> binary) {
            return binary(binary);
        }
        if (expression instanceof UnaryOperation<E> unary) {
            Expression<E> u = unary.getOperand();
            return times(unary(unary.getOperator(), u), derivative(u));
        }
        if (expression instanceof FunctionApplication<E> application && application.getFunction() == BasicFunction.ABS) {
            // |u|' = u / |u| u', where u isn't 0
            Expression<E> u = application.getArgument();
            return times(divide(u, application), derivative(u));
        }
        if (expression instanceof FunctionApplication<E> application && application.getFunction() instanceof SpecialFunction) {
            // W(u)' = W(u) / (u (1 + W(u))) u', where u isn't 0 or -1/e, for both branches
            Expression<E> u = application.getArgument();
            return times(divide(application, times(u, plus(one, application))), derivative(u));
        }
        if (expression instanceof ProductLog<E> productLog && !depends(productLog.getBranch())) {
            // the same of every branch
            Expression<E> u = productLog.getArgument();
            return times(divide(productLog, times(u, plus(one, productLog))), derivative(u));
        }
        throw new IllegalArgumentException("Can't differentiate " + ExpressionFormatter.unicode(expression));
    }

    private Expression<E> binary(BinaryOperation<E> binary) {
        Expression<E> u = binary.getLeft();
        Expression<E> v = binary.getRight();
        AlgebraicBinaryOperator operator = binary.getOperator();
        if (operator == ADDITION || operator == SUBTRACTION) {
            return new BinaryOperation<>(operator, derivative(u), derivative(v));
        }
        if (Simplifier.isMultiplication(operator, structure)) {
            // (u v)' = u' v + u v'
            return plus(times(derivative(u), v), times(u, derivative(v)));
        }
        if (operator == DIVISION) {
            // (u / v)' = (u' v - u v') / v²
            return divide(minus(times(derivative(u), v), times(u, derivative(v))), power(binary, v, two));
        }
        if (operator == POWER) {
            if (!depends(v)) {
                // (u^n)' = n u^(n - 1) u'
                return times(times(v, power(binary, u, minus(v, one))), derivative(u));
            }
            // (u^v)' = u^v (v' ln(u) + v u' / u)
            Expression<E> logarithm = new UnaryOperation<>(LN, u);
            if (!depends(u)) {
                return times(times(binary, logarithm), derivative(v));
            }
            return times(binary, plus(times(derivative(v), logarithm), divide(times(v, derivative(u)), u)));
        }
        throw new IllegalArgumentException("Can't differentiate " + ExpressionFormatter.unicode(binary));
    }

    /**
     * The derivative of the operator, at {@code u}: the chain rule multiplies it by {@code u'}.
     */
    private Expression<E> unary(AlgebraicUnaryOperator operator, Expression<E> u) {
        if (operator instanceof BasicAlgebraicUnaryOperator basic) {
            switch (basic) {
                case IDENTIFY:
                    return one;
                case NEGATION:
                    return new UnaryOperation<>(NEGATION, one);
                case RECIPROCAL:
                    // (1 / u)' = -1 / u²
                    return new UnaryOperation<>(NEGATION, divide(one, new UnaryOperation<>(SQR, u)));
                case SQR:
                    return times(two, u);
                case SQRT:
                    return divide(one, times(two, new UnaryOperation<>(SQRT, u)));
                case SIN:
                    return new UnaryOperation<>(COS, u);
                case COS:
                    return new UnaryOperation<>(NEGATION, new UnaryOperation<>(SIN, u));
                case EXP:
                    return new UnaryOperation<>(EXP, u);
                case LN:
                    return divide(one, u);
                case SINH:
                    return new UnaryOperation<>(COSH, u);
                case COSH:
                    return new UnaryOperation<>(SINH, u);
                case TAN:
                    // tan' = 1 / cos²
                    return divide(one, new UnaryOperation<>(SQR, new UnaryOperation<>(COS, u)));
                case COT:
                    // cot' = -1 / sin²
                    return new UnaryOperation<>(NEGATION, divide(one, new UnaryOperation<>(SQR, new UnaryOperation<>(SIN, u))));
                case ASIN:
                    // asin'(u) = 1 / √(1 - u²)
                    return divide(one, new UnaryOperation<>(SQRT, minus(one, new UnaryOperation<>(SQR, u))));
                case ATAN:
                    // atan'(u) = 1 / (1 + u²)
                    return divide(one, plus(one, new UnaryOperation<>(SQR, u)));
                case ACOS:
                    return new UnaryOperation<>(NEGATION, divide(one, new UnaryOperation<>(SQRT, minus(one, new UnaryOperation<>(SQR, u)))));
                default:
                    break;
            }
        }
        throw new IllegalArgumentException("Can't differentiate " + operator.stringify(ExpressionFormatter.unicode(u)));
    }

    /**
     * A power like the given one: of two elements, or an integer power.
     */
    private static <E extends AlgebraicElement<E>> Expression<E> power(BinaryOperation<E> like, Expression<E> base, Expression<E> exponent) {
        if (like instanceof IntPowerOperation<E> power) {
            return new IntPowerOperation<>(base, exponent, power.getMaxExponent());
        }
        if (like.getOperator() == POWER) {
            return new BinaryOperation<>(POWER, base, exponent);
        }
        return new UnaryOperation<>(SQR, base);
    }

    private Expression<E> plus(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(ADDITION, a, b);
    }

    private Expression<E> minus(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(SUBTRACTION, a, b);
    }

    private Expression<E> times(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(MULTIPLICATION, a, b);
    }

    private Expression<E> divide(Expression<E> a, Expression<E> b) {
        return new BinaryOperation<>(DIVISION, a, b);
    }
}

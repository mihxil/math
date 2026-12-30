package org.meeuw.math.arithmetic.ast;

import org.meeuw.math.abstractalgebra.*;

public interface Expression<E extends AlgebraicElement<E>>  extends Comparable<Expression<E>> {

    E eval();


    default Expression<E> canonize(AlgebraicStructure<E> structure) {
        return this;
    };

    /**
     * This expression, simplified, see {@link Simplifier}.
     *
     * @since 1.1
     */
    default Expression<E> simplify(AlgebraicStructure<E> structure) {
        return Simplifier.simplify(this, structure);
    }

    /**
     * This expression as one fraction, see {@link Simplifier#together}.
     *
     * @since 1.1
     */
    default Expression<E> together(AlgebraicStructure<E> structure) {
        return Simplifier.together(this, structure);
    }

    /**
     * The derivative of this expression to the variable, simplified, see {@link Differentiator}.
     *
     * @since 1.1
     */
    default Expression<E> derivative(String variable, AlgebraicStructure<E> structure) {
        return Differentiator.derivative(this, variable, structure);
    }


}

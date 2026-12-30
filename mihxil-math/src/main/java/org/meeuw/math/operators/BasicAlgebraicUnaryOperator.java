/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.math.operators;

import lombok.Getter;
import lombok.SneakyThrows;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.exceptions.IllegalSqrtException;
import org.meeuw.math.exceptions.NoSuchOperatorException;
import org.meeuw.math.numbers.TranscendentalFunctionsNumber;

import static org.meeuw.configuration.ReflectionUtils.getDeclaredMethod;
import static org.meeuw.math.text.TextUtils.superscript;

/**
 * The predefined  basic 'unary operators' of algebra's.
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public enum BasicAlgebraicUnaryOperator implements AlgebraicUnaryOperator {

    /**
     * @see AlgebraicElement#self()
     */
    IDENTIFY(
        getDeclaredMethod(AlgebraicElement.class, "self"),
        (s) -> !s.isEmpty() && s.charAt(0) == '+' ? s : "+" + s,
        "+"
    ),

    /**
     * @see AdditiveGroupElement#negation()
     */
    NEGATION(
        getDeclaredMethod(AdditiveGroupElement.class, "negation"),
        (s) -> !s.isEmpty() && s.charAt(0) == '-' ? "+" + s.subSequence(1, s.length()) : "-" + s,
        "-"
        ),

    /**
     * @see MultiplicativeGroupElement#reciprocal()
     */
    RECIPROCAL(
        getDeclaredMethod(MultiplicativeGroupElement.class, "reciprocal"),
        (s) -> s + superscript(-1),
        "reciprocal"
    ),

    /**
     * @see GroupElement#inverse()
     */
    INVERSION(
        getDeclaredMethod(GroupElement.class, "inverse"),
        (s) -> "inverse(" + s  + ")",
        "inverse"
    ),

    /**
     * @see MultiplicativeSemiGroupElement#sqr()
     */
    SQR(
        getDeclaredMethod(MultiplicativeSemiGroupElement.class, "sqr"),
        (s) -> (s.toString().contains(" ") ? "(" + s  + ")" : s ) + superscript(2),
        "sqr"
    ),


    /**
     * @see TranscendentalFunctionsNumber#sqrt()
     */
    SQRT(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "sqrt"),
        (s) -> "√" + (s.length() > 1 ?"(" + s + ")" : s),
        "sqrt"
    ),

    /**
     * @see TranscendentalFunctionsNumber#sin()
     */
    SIN(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "sin"),
        (s) -> "sin(" + s + ")",
        "sin"
    ),

    /**
     * @see TranscendentalFunctionsNumber#cos()
     */
    COS(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "cos"),
        (s) -> "cos(" + s + ")",
        "cos"
    ),

    /**
     * @see TranscendentalFunctionsNumber#exp()
     */
    EXP(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "exp"),
        (s) -> "exp(" + s + ")",
        "exp"
    ),

    /**
     * @see TranscendentalFunctionsNumber#ln()
     */
    LN(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "ln"),
        (s) -> "ln(" + s + ")",
        "ln"
    ),

    /**
     * @see TranscendentalFunctionsNumber#sinh()
     */
    SINH(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "sinh"),
        (s) -> "sinh(" + s + ")",
        "sinh"
    ),

     /**
     * @see TranscendentalFunctionsNumber#cosh()
     */
    COSH(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "cosh"),
        (s) -> "cosh(" + s + ")",
         "cosh"
     ),

    /**
     * @see TranscendentalFunctionsNumber#tan()
     * @since 1.1
     */
    TAN(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "tan"),
        (s) -> "tan(" + s + ")",
        "tan"
    ),

    /**
     * @see TranscendentalFunctionsNumber#cot()
     * @since 1.1
     */
    COT(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "cot"),
        (s) -> "cot(" + s + ")",
        "cot"
    ),

    /**
     * The arcsine: only defined from -1 to 1.
     * @see TranscendentalFunctionsNumber#asin()
     * @since 1.1
     */
    ASIN(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "asin"),
        (s) -> "asin(" + s + ")",
        "asin"
    ),

    /**
     * The arccosine: only defined from -1 to 1.
     * @see TranscendentalFunctionsNumber#acos()
     * @since 1.1
     */
    ACOS(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "acos"),
        (s) -> "acos(" + s + ")",
        "acos"
    ),

    /**
     * The arctangent.
     * @see TranscendentalFunctionsNumber#atan()
     * @since 1.1
     */
    ATAN(
        getDeclaredMethod(TranscendentalFunctionsNumber.class, "atan"),
        (s) -> "atan(" + s + ")",
        "atan"
    )

    ;

    @Getter
    final Method method;

    final java.util.function.UnaryOperator<CharSequence> stringify;

    @Getter
    final String symbol;

    BasicAlgebraicUnaryOperator(Method method, java.util.function.UnaryOperator<CharSequence> stringify, String symbol) {
        this.method = method;
        this.stringify = stringify;
        this.symbol = symbol;
    }

    @SuppressWarnings("unchecked")
    @Override
    @SneakyThrows
    public <E extends AlgebraicElement<E>> E apply(E e) {
        if (this == SQRT && e instanceof ExactSquareRootElement<?> exact) {
            if (e.getStructure().getSupportedUnaryOperators().contains(SQRT)) {
                // an operator of the structure, so only if the square root is in it
                return (E) exact.exactSqrt();
            }
            // in its own structure, if it is there
            try {
                return (E) exact.exactSqrt();
            } catch (IllegalSqrtException ise) {
                // not there, so in the completion, as sqrt() does
            }
        }
        try {
            return (E) method.invoke(e);
        } catch (IllegalArgumentException iae) {
            try {
                // It is possible that the operation is defined, but the class does not extend the correct class
                // e.g. an odd integer implements negation, but it is not an additive group (negation is possible inside the algebra, but addition itself isn't).
                return (E) e.getClass().getMethod(method.getName()).invoke(e);
            } catch (java.lang.NoSuchMethodException noSuchMethodError) {
                throw new NoSuchOperatorException("No operation " + this + " found on " + e, noSuchMethodError);
            }
        } catch (InvocationTargetException ex) {
            throw ex.getCause();
        }
    }

    @Override
    public String stringify(String element1) {
        return stringify.apply(element1).toString();
    }

    public static <E extends MultiplicativeGroupElement<E>> E SQR(E e) {
        return e.sqr();
    }

    public static <E extends TranscendentalFunctionsNumber<E, C>, C extends CompleteFieldElement<C>> C SQRT(E e) {
        return e.sqrt();
    }

    public static <E extends TranscendentalFunctionsNumber<E, C>, C extends CompleteFieldElement<C>> C SIN(E e) {
        return e.sin();
    }

    public static <E extends TranscendentalFunctionsNumber<E, C>, C extends CompleteFieldElement<C>> C COS(E e) {
        return e.cos();
    }

    public static <E extends TranscendentalFunctionsNumber<E, C>, C extends CompleteFieldElement<C>> C LN(E e) {
        return e.ln();
    }
}

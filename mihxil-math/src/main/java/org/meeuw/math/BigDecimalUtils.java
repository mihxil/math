package org.meeuw.math;

import ch.obermuhlner.math.big.BigDecimalMath;

import java.math.*;

import org.meeuw.math.exceptions.IllegalPowerException;
import org.meeuw.math.text.TextUtils;

import static java.math.BigDecimal.*;

/**
 *
 * @since 0.9
 */
public final class BigDecimalUtils {

    public static final BigDecimal ONE_HALF = new BigDecimal("0.5");

    private BigDecimalUtils() {
        // no instances
    }

    public static BigDecimal uncertaintyForBigDecimal(BigDecimal bigDecimal, MathContext context) {
        int scale = bigDecimal.scale();
        if (scale <= 0) { // whole number
            return ZERO;
        }
        // an integer is divisible by 2^scale, which is cheap to rule out, unlike the remainder of a huge number
        if (bigDecimal.signum() == 0 || bigDecimal.unscaledValue().getLowestSetBit() >= scale && bigDecimal.remainder(ONE).signum() == 0) {
            // an integer too
            return ZERO;
        }

        return ONE.scaleByPowerOfTen(-1 * context.getPrecision()).stripTrailingZeros();
    }

    /**
     * The square root, like {@link BigDecimalMath#sqrt(BigDecimal, MathContext)}, but also of numbers too small or too
     * large for a {@code double}, like {@code 10⁻⁴⁰⁰}, of which that gives zero. See {@link #root(BigDecimal, int, MathContext)}.
     * It is calculated with {@link BigDecimal#sqrt(MathContext)}, so it doesn't need big-math, which is an optional
     * dependency.
     *
     * @throws ArithmeticException if the radicand is negative
     * @since 1.1
     */
    public static BigDecimal sqrt(BigDecimal radicand, MathContext context) {
        return root(radicand, 2, context);
    }

    /**
     * The {@code n}th root, like {@link BigDecimalMath#root(BigDecimal, BigDecimal, MathContext)}, but also of positive
     * numbers too small or too large for a {@code double}, like {@code 10⁻⁴⁰⁰}, of which that gives zero, or fails with
     * a division by zero. It is taken of the number shifted by a multiple of {@code n} powers of ten, so it falls within
     * the range of a {@code double}, and then shifted back by that multiple. A radicand with more than {@code n} times
     * the precision of the context (plus two) is rounded to that first.
     *
     * @throws ArithmeticException if the radicand is negative
     * @since 1.1
     */
    public static BigDecimal root(BigDecimal radicand, int n, MathContext context) {
        if (radicand.signum() == 0) {
            return ZERO;
        }
        if (radicand.signum() < 0) {
            throw new ArithmeticException("The root of a negative number " + radicand);
        }
        // the power of ten of the radicand, made a multiple of n
        long magnitude = (long) radicand.precision() - radicand.scale() - 1;
        long shift = magnitude - Math.floorMod(magnitude, n);
        BigDecimal shifted = radicand.scaleByPowerOfTen((int) -shift);
        long digits = (long) n * context.getPrecision() + 2;
        if (context.getPrecision() > 0 && shifted.precision() > digits) {
            // more digits than the root needs: before java 25, BigDecimal#sqrt strips the trailing zeros one at a time,
            // dividing the whole number by ten, which takes minutes for one with many digits. The n-th power of a root of
            // that precision has at most n times its digits, so a root that is exact stays so
            shifted = shifted.round(new MathContext((int) Math.min(digits, Integer.MAX_VALUE), RoundingMode.HALF_EVEN));
        }
        BigDecimal root = n == 2
            ? shifted.sqrt(context)
            : BigDecimalMath.root(shifted, BigDecimal.valueOf(n), context);
        return root.scaleByPowerOfTen((int) (shift / n));
    }

    /**
     * @return A {@link BigDecimal} representing 10<sup>e</sup>
     * @param e The (integer) exponent
     */
    public static BigDecimal pow10(int e) {
        return pow(TEN, e, MathContext.UNLIMITED);
    }

    /**
     * @return A {@link BigDecimal} representing base<sup>e</sup>
     * @param base The base of the power to take
     * @param e The (integer) exponent
     */
    public static BigDecimal pow(BigDecimal base, long e, MathContext context) {
        BigDecimal result = ONE;
        if (base.equals(ZERO)) {
            if (e <= 0) {
                throw new IllegalPowerException("Cannot raise to negative power", base + TextUtils.superscript(e));
            }
            return result;
        }
        // branching will make this slow
        while (e > 0) {
            result = result.multiply(base, context);
            e--;
        }
        while (e < 0) {
            result = result.divide(base, context);
            e++;
        }
        assert e == 0;
        return result;
    }

}

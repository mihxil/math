package org.meeuw.math;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * @since 0.9
 */
public final class DoubleUtils {

    private DoubleUtils() {
        // no instances
    }

    /**
     * Returns 10 to the power of some integer {@code e}, a utility in java.lang.Math for that lacks.
     * @param e the exponent
     * @return 10<sup>e</sup>
     */
    public static double pow10(int e) {
        return pow(10, e);
    }

    /**
     * Returns 2 to the power of some integer {@code e}, a utility in java.lang.Math for that lacks.
     * @param e the exponent
     * @return 2<sup>e</sup>
     */
    public static double pow2(int e) {
        // exactly what multiplying or dividing by 2 e times gives, also of overflow and subnormal numbers, but in one step:
        // this is calculated for the uncertainty of every operation on doubles, with e up to -1074
        return Math.scalb(1.0, e);
    }

    /**
     * Returns {@code base} to the power {@code e}, using integer operations only.
     *
     * @param base the base
     * @param e the exponent
     * @return base<sup>e</sup>
     */
    public static double pow(int base, int e) {
        double result = 1;
        while (e > 0) {
            result *= base;
            e--;
        }
        while (e < 0) {
            result /= base;
            e++;
        }
        assert e == 0;
        return result;
    }

    /**
     * Returns base to the power of an integer, a utility in java.lang.Math for that lacks.
     * @param base the base
     * @param e the exponent
     * @return base<sup>e</sup>
     */
    public static double pow(double base, int e) {
        double result = 1;
        if (base == 0) {
            return result;
        }
        // branching will make this slow

        // Math.pow(base, i); will probably perform better?
        while (e > 0) {
            result *= base;
            e--;
        }
        while (e < 0) {
            result /= base;
            e++;
        }
        assert e == 0;
        return result;
    }

    /**
     * A crude order of magnitude implementation
     * <p>
     * This is like {@code Math.log10(Mat.abs(d))}
     * @param d a double
     * @return <sup>10</sup>log(d)
     */
    public static int log10(double d) {
        return (int) Math.floor(Math.log10(Math.abs(d)));
    }

    /**
     * pow(2, &lt;this value&gt;) is an estimate of the 'uncertainty' in this double. More precision it simply cannot represent.
     * @param doubleValue a double value
     * @return the bit the power of 2 exponent that the least significant bit in the IEEE 754 representation of the double represents.
     */
    public static int leastSignificantBit(double doubleValue) {
        long exponent = (int) ((((Double.doubleToLongBits(doubleValue) & 0x7ff0000000000000L) >> 52) - 1023) - 51);
        return (int) exponent;
    }

    public static double uncertaintyForDouble(double doubleValue) {
        return pow2(leastSignificantBit(doubleValue));
    }

    /**
     * If uncertain double is not presented with an error, you may guess that is in the order of the number of shown digits.
     */
    public static double implicitUncertaintyForDouble(double doubleValue, String string) {
        if (doubleValue < 1) {
            while (string.startsWith("0")) {
                string = string.substring(1);
            }
        }
        string = string.replace(".", "");

        int order = log10(doubleValue);
        return 5 * Math.pow(10, order  - string.length());
    }

    public static double max(double... values) {
        double max = Double.NEGATIVE_INFINITY;
        for (double tmp : values) {
            max = Math.max(max, tmp);
        }
        return max;
    }

    /**
     * The sum of two vectors, given as arrays of their coordinates.
     * <p>
     * This and the other vector methods here work on plain {@code double[]}s, for calculations where speed matters more
     * than exactness, like drawing. They suppose that the arrays have the same length.
     *
     * @param a a vector
     * @param b a vector of the same dimension
     * @return a + b
     * @since 1.1
     */
    public static double[] plus(double[] a, double[] b) {
        double[] result = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] + b[i];
        }
        return result;
    }

    /**
     * The difference of two vectors.
     *
     * @param a a vector
     * @param b a vector of the same dimension
     * @return a - b
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double[] minus(double[] a, double[] b) {
        double[] result = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] - b[i];
        }
        return result;
    }

    /**
     * A vector times a scalar.
     *
     * @param a a vector
     * @param factor the factor to multiply every coordinate with
     * @return factor · a
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double[] times(double[] a, double factor) {
        double[] result = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] * factor;
        }
        return result;
    }

    /**
     * The point halfway two points.
     *
     * @param a a point
     * @param b a point of the same dimension
     * @return (a + b) / 2
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double[] midpoint(double[] a, double[] b) {
        double[] result = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = (a[i] + b[i]) / 2;
        }
        return result;
    }

    /**
     * The dot product (inner product) of two vectors.
     *
     * @param a a vector
     * @param b a vector of the same dimension
     * @return a · b
     * @see #plus(double[], double[])
     * @see <a href="https://en.wikipedia.org/wiki/Dot_product">Dot product</a>
     * @since 1.1
     */
    public static double dot(double[] a, double[] b) {
        // not starting from 0, since 0 + -0.0 would lose the sign of a zero product
        double result = a[0] * b[0];
        for (int i = 1; i < a.length; i++) {
            result += a[i] * b[i];
        }
        return result;
    }

    /**
     * The cross product of two vectors in three dimensions.
     *
     * @param a a vector of three coordinates
     * @param b a vector of three coordinates
     * @return a × b
     * @see #plus(double[], double[])
     * @see <a href="https://en.wikipedia.org/wiki/Cross_product">Cross product</a>
     * @since 1.1
     */
    public static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    /**
     * The (euclidean) length of a vector.
     *
     * @param a a vector
     * @return |a|
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double length(double[] a) {
        return Math.sqrt(dot(a, a));
    }

    /**
     * The (euclidean) distance between two points.
     *
     * @param a a point
     * @param b a point of the same dimension
     * @return |a - b|
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double distance(double[] a, double[] b) {
        return length(minus(a, b));
    }

    /**
     * The vector with the same direction, and length 1.
     *
     * @param a a vector, not zero
     * @return a / |a|
     * @see #plus(double[], double[])
     * @since 1.1
     */
    public static double[] normalize(double[] a) {
        double length = length(a);
        double[] result = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            result[i] = a[i] / length;
        }
        return result;
    }

    /**
     * @see Math#round(double)
     * @throws IllegalArgumentException if {@code value} is {@code NaN}
     */
    public static long round(double value) {
        if (Double.isNaN(value)) {
            throw new IllegalArgumentException("Cannot round " + value + " to a long");
        }
        return Math.round(value);
    }

    /**
     * The decimal number a double stands for: the shortest that is rounded to it, as {@link Double#toString(double)}
     * writes it, like {@code 0.1}, and not the binary fraction it is, which is a bit more.
     */
    private static BigDecimal decimal(double value) {
        return new BigDecimal(Double.toString(value));
    }

    /**
     * Whether {@code a + b} is exactly the sum of the decimal numbers {@code a} and {@code b} stand for, like
     * {@code 1 + 1}, but not {@code 0.1 + 0.2}, which gives {@code 0.30000000000000004}. If the sum of the doubles
     * themselves needed rounding, which the TwoSum algorithm of Knuth calculates fast, it isn't.
     *
     * @see <a href="https://en.wikipedia.org/wiki/2Sum">Wikipedia: 2Sum</a>
     * @since 1.1
     */
    public static boolean isExactSum(double a, double b) {
        double sum = a + b;
        if (!Double.isFinite(sum) || !Double.isFinite(a) || !Double.isFinite(b)) {
            return false;
        }
        double bVirtual = sum - a;
        double aVirtual = sum - bVirtual;
        if ((a - aVirtual) + (b - bVirtual) != 0) {
            return false;
        }
        return decimal(a).add(decimal(b)).compareTo(decimal(sum)) == 0;
    }

    /**
     * The largest absolute exponent for which {@link #isExactPower(double, int, double)} calculates whether a power is
     * exact. Our choice, to keep that cheap: larger powers of numbers other than {@code 0}, {@code 1}, {@code -1} and
     * powers of two are hardly ever exact anyway.
     */
    static final int MAX_EXACT_POWER = 64;

    /**
     * Whether {@code result}, as {@link Math#pow(double, double)} calculated it, is exactly the decimal number
     * {@code value} stands for to the power {@code exponent}, like {@code 2⁻¹ = 0.5} and {@code 0.1² = 0.01}, but not
     * {@code 3⁻¹}, which can't be written exactly, or {@code 1.1²}, which gives {@code 1.2100000000000002}.
     *
     * @return {@code false} too if it is not known, because the exponent is larger than {@value #MAX_EXACT_POWER}
     * @since 1.1
     */
    public static boolean isExactPower(double value, int exponent, double result) {
        if (Double.isNaN(result) || Double.isInfinite(result) || Double.isNaN(value) || Double.isInfinite(value)) {
            return false;
        }
        if (exponent == 0 || exponent == 1 || value == 1) {
            return true;
        }
        if (value == 0) {
            return exponent > 0 && result == 0;
        }
        if (Math.abs(exponent) > MAX_EXACT_POWER) {
            return false;
        }
        BigDecimal power = decimal(value).pow(Math.abs(exponent));
        if (exponent > 0) {
            return power.compareTo(decimal(result)) == 0;
        }
        return power.multiply(decimal(result)).compareTo(BigDecimal.ONE) == 0;
    }

    /**
     * Fast bit-level check whether the mathematical product of two (finite) doubles is exactly representable as a double.
     * This works by decomposing each double into an integer significand and a binary exponent (so the value = significand * 2^exponent),
     * computing the exact integer product of the significands and combined exponent, and comparing that exact value with the
     * actual double product's decomposition. Uses purely integer operations (BigInteger) and avoids BigDecimal.
     *
     * Note: returns false for NaN or infinite products; returns true for exact zero products.
     */
    public static boolean isExactProduct(double a, double b) {
        if (Double.isNaN(a) || Double.isNaN(b)) return false;
        if (Double.isInfinite(a) || Double.isInfinite(b)) return false;
        // zero product is exactly representable
        if (a == 0.0 || b == 0.0) return true;

        double prod = a * b;
        if (Double.isInfinite(prod) || Double.isNaN(prod)) return false;

        // sign check
        boolean signAB = ((Double.doubleToLongBits(a) ^ Double.doubleToLongBits(b)) & 0x8000000000000000L) != 0;
        boolean signProd = (Double.doubleToLongBits(prod) & 0x8000000000000000L) != 0;
        if (signAB != signProd) {
            return false;
        }

        // decompose a
        long bitsA = Double.doubleToLongBits(a);
        int expA = (int) ((bitsA & 0x7ff0000000000000L) >> 52);
        long manA = bitsA & 0x000fffffffffffffL;
        BigInteger mA;
        int eA;
        if (expA == 0) {
            // subnormal
            mA = BigInteger.valueOf(manA);
            eA = 1 - 1023 - 52; // -1074
        } else {
            mA = BigInteger.valueOf((1L << 52) | manA);
            eA = expA - 1023 - 52;
        }

        // decompose b
        long bitsB = Double.doubleToLongBits(b);
        int expB = (int) ((bitsB & 0x7ff0000000000000L) >> 52);
        long manB = bitsB & 0x000fffffffffffffL;
        BigInteger mB;
        int eB;
        if (expB == 0) {
            mB = BigInteger.valueOf(manB);
            eB = 1 - 1023 - 52;
        } else {
            mB = BigInteger.valueOf((1L << 52) | manB);
            eB = expB - 1023 - 52;
        }

        BigInteger mP = mA.multiply(mB);
        int eP = eA + eB;

        // decompose actual product
        long bitsP = Double.doubleToLongBits(prod);
        int expP = (int) ((bitsP & 0x7ff0000000000000L) >> 52);
        long manP = bitsP & 0x000fffffffffffffL;
        BigInteger mProd;
        int eProd;
        if (expP == 0) {
            mProd = BigInteger.valueOf(manP);
            eProd = 1 - 1023 - 52;
        } else {
            mProd = BigInteger.valueOf((1L << 52) | manP);
            eProd = expP - 1023 - 52;
        }

        int delta = eP - eProd;
        if (delta >= 0) {
            return mP.shiftLeft(delta).equals(mProd);
        } else {
            return mP.equals(mProd.shiftLeft(-delta));
        }
    }

    /**
     * Variant to check whether a double times a (possibly large) integer {@link BigInteger} is exactly representable as a double.
     */
    public static boolean isExactProduct(double a, BigInteger multiplier) {
        if (Double.isNaN(a) || multiplier == null) return false;
        if (Double.isInfinite(a)) return false;
        if (a == 0.0 || multiplier.signum() == 0) return true;

        double dMultiplier = multiplier.doubleValue();
        double prod = a * dMultiplier;
        if (Double.isInfinite(prod) || Double.isNaN(prod)) return false;

        // sign check
        boolean signAB = ((Double.doubleToLongBits(a) & 0x8000000000000000L) != 0) ^ (multiplier.signum() < 0);
        boolean signProd = (Double.doubleToLongBits(prod) & 0x8000000000000000L) != 0;
        if (signAB != signProd) {
            return false;
        }

        // decompose a
        long bitsA = Double.doubleToLongBits(a);
        int expA = (int) ((bitsA & 0x7ff0000000000000L) >> 52);
        long manA = bitsA & 0x000fffffffffffffL;
        BigInteger mA;
        int eA;
        if (expA == 0) {
            mA = BigInteger.valueOf(manA);
            eA = 1 - 1023 - 52; // -1074
        } else {
            mA = BigInteger.valueOf((1L << 52) | manA);
            eA = expA - 1023 - 52;
        }

        BigInteger mP = mA.multiply(multiplier.abs());
        int eP = eA;

        // decompose actual product
        long bitsP = Double.doubleToLongBits(prod);
        int expP = (int) ((bitsP & 0x7ff0000000000000L) >> 52);
        long manP = bitsP & 0x000fffffffffffffL;
        BigInteger mProd;
        int eProd;
        if (expP == 0) {
            mProd = BigInteger.valueOf(manP);
            eProd = 1 - 1023 - 52;
        } else {
            mProd = BigInteger.valueOf((1L << 52) | manP);
            eProd = expP - 1023 - 52;
        }

        int delta = eP - eProd;
        if (delta >= 0) {
            return mP.shiftLeft(delta).equals(mProd);
        } else {
            return mP.equals(mProd.shiftLeft(-delta));
        }
    }

    private static final double[] POWERS = {1, 10, 100, 1_000, 10_000, 100_000, 1_000_000};

    /**
     * Formats a number with the given number of decimals, rounded half up: the same as
     * {@code String.format(Locale.ROOT, "%.<decimals>f", value)}, or, if {@code strip}, as
     * {@code BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()},
     * but much faster: by arithmetic. That matters where there are very many numbers, like in drawings, which are also
     * made in the browser, by CheerpJ, where those are slower still. Both round the shortest decimal representation of
     * the number half up, which the nearest rounding of the number itself is too, unless it is (nearly) at a half: then
     * they are used, to give the very same.
     *
     * @param strip whether to leave out trailing zeros, and the sign of zero, like {@link BigDecimal#stripTrailingZeros()}
     *              does; else the sign of a negative number that rounds to zero is kept, like {@code String.format} does
     * @since 1.1
     */
    public static String format(double value, int decimals, boolean strip) {
        String fixed = fixed(value, decimals, strip);
        if (fixed != null) {
            return fixed;
        }
        return strip ?
            BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() :
            String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    /**
     * See {@link #format(double, int, boolean)}: by arithmetic, or {@code null} if that might not give the same.
     */
    private static String fixed(double value, int decimals, boolean strip) {
        if (decimals < 0 || decimals >= POWERS.length) {
            return null;
        }
        double scaled = Math.abs(value) * POWERS[decimals];
        if (!(scaled < 1e15) || Math.abs(scaled - Math.floor(scaled) - 0.5) < 1e-6) {
            return null;
        }
        long rounded = Math.round(scaled);
        long power = (long) POWERS[decimals];
        long fraction = rounded % power;
        boolean negative = value < 0 || (value == 0 && 1 / value < 0);
        StringBuilder result = new StringBuilder(24);
        int digits = decimals;
        if (strip) {
            if (rounded == 0) {
                return "0";
            }
            while (digits > 0 && fraction % 10 == 0) {
                fraction /= 10;
                digits--;
            }
        }
        if (negative) {
            result.append('-');
        }
        result.append(rounded / power);
        if (digits > 0) {
            result.append('.');
            String text = Long.toString(fraction);
            result.append("0".repeat(digits - text.length()));
            result.append(text);
        }
        return result.toString();
    }
}

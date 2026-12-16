package org.meeuw.math.text;

import java.math.MathContext;
import java.math.RoundingMode;
import java.text.FieldPosition;
import java.text.NumberFormat;
import java.util.function.*;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.numbers.NumberOperations;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation;

import static org.meeuw.math.text.AbstractUncertainFormat.VALUE_FIELD;

/**
 *  Utilities to deal with 'scientific notation', and {@link org.meeuw.math.uncertainnumbers.UncertainNumber uncertaintity}
 *  <p>
 *  For scientific notation {@link #TIMES_10} is used (rather than the 'e' notation).
 *  <p>
 *  This is in instantiatable class, which contains a few settings.
 * @since 0.19
 */
public class ScientificNotation<N extends Number> {
    public static MathContext UC_MATHCONTEXT = new MathContext(3, RoundingMode.CEILING);

    public static final String TIMES_10 = TextUtils.TIMES + "10";  /* "·10' */

    protected final IntSupplier minimumExponentSupplier;

    protected final IntSupplier maximalPrecisionSupplier;

    protected final Supplier<Notation> uncertaintyNotationSupplier;

    protected final Supplier<NumberFormat> numberFormatSupplier;

    protected final BiPredicate<Notation, Object> stripTrailingZerosSupplier;

    protected final NumberOperations<N> operations;


    public ScientificNotation(AbstractUncertainFormat<?, ?, N> formatter, NumberOperations<N> operations, BiPredicate<Notation, Object> stripTrailingZerosSupplier) {
         this(
             formatter::getMinimumExponent,
             formatter::getMaximalPrecision,
             formatter::getUncertaintyNotation,
             stripTrailingZerosSupplier,
             () -> (NumberFormat) formatter.getNumberFormat().clone(),
             operations
         );
    }

    public ScientificNotation(
        IntSupplier minimumExponent,
        IntSupplier maximalPrecision,
        Supplier<Notation> uncertaintyNotation,
        BiPredicate<Notation, Object> stripTrailingZeros,
        Supplier<NumberFormat> numberFormat,
        NumberOperations<N> operations
        ) {
        this.minimumExponentSupplier = minimumExponent;
        this.maximalPrecisionSupplier = maximalPrecision;
        this.uncertaintyNotationSupplier = uncertaintyNotation;
        this.numberFormatSupplier = numberFormat;
        this.stripTrailingZerosSupplier = stripTrailingZeros;
        this.operations = operations;
    }


    private void formatInfinity(StringBuffer buffer, FieldPosition position, N value) {
        buffer.append(operations.signum(value) == 1 ? "+"  : "-");
        buffer.append(TextUtils.INFINITY);
        position.setEndIndex(buffer.length());
    }

    /**
     * Represents the mean value in a scientific notation (using Unicode characters), if sensible.
     * The value of the standard deviation is used to determine how many digits can sensibly be shown.
     * <p>
     * If the string will not be less concise without using scientific notation, it may do that. E.g. if the value is very precise, you can just as wel just state all known digits, and the string-notation will not be less consise or suggesting more precision than it has.
     *
     * @since 0.19
     * @param mean The value to represent
     * @param uncertaintity The uncertaintity in that value
     * @param buffer The buffer to append the result to.
     * @param position this is used in {@link java.text.Format} implementations
     */
    public void formatWithUncertainty(
        N mean,
        N uncertaintity,
        StringBuffer buffer,
        FieldPosition position) {
        Notation not = uncertaintyNotationSupplier.get();
        formatWithUncertainty(mean, uncertaintity, buffer, position, not, true);
    }

    private void formatWithUncertainty(
        final @NonNull N mean,
        final @NonNull N uncertainty,
        StringBuffer buffer,
        FieldPosition position,
        UncertaintyConfiguration.Notation uncertaintyNotation,
        boolean errorIndication
        ) {
        if (! operations.isFinite(mean)) {
            formatInfinity(buffer, position, mean);
        } else {
            int minimumExponent  = minimumExponentSupplier.getAsInt();
            int maximalPrecision = maximalPrecisionSupplier.getAsInt();

            SplitNumber<N> splitMean = operations.split( mean).orElse(new SplitNumber<>(operations, mean, 1));

            assert operations.isNaN(splitMean.coefficient) || splitMean.isZero() || operations.lt(operations.abs(splitMean.coefficient), 10) : mean + ": unexpected coefficient  (should be >=1, < 10): " + splitMean;

            SplitNumber<N> splitStd = operations.split( uncertainty)
                .map(uc -> uc.round( UC_MATHCONTEXT)).orElse(null);
            if (!errorIndication && splitStd != null) {
                // the error itself will not be shown, so overstate it a bit, so the digit with the error in it, will be rounded away.
                // If the error is more than half of the last remaining digit, that could be wrong too.
                 splitStd.exponent += operations.lt(splitStd.coefficient, 5) ? 1 : 2;
            }

            errorIndication &= splitStd != null;

            boolean largeError = errorIndication &&
                operations.gt(
                    uncertainty,
                    operations.abs(mean)
                );

            NumberFormat format = numberFormatSupplier.get();
            final boolean useE;
            if (splitStd != null) {

                arrangeError(
                    splitMean,
                    splitStd,
                    format,
                    minimumExponent,
                    maximalPrecision,
                    errorIndication
                );
                // a value that is rounded to zero needs no power of ten, unless the uncertainty is shown too (like (0 ± 3)·10⁻¹⁵)
                useE = splitMean.exponent != 0 &&
                    !(uncertaintyNotation == UncertaintyConfiguration.Notation.ROUND_VALUE && operations.isZero(splitMean.coefficient));
            } else {
                boolean stripTrailingZeros = stripTrailingZerosSupplier.test(uncertaintyNotation, mean);
                arrangeErrorForExact(
                    splitMean,
                    format,
                    minimumExponent,
                    Math.min(operations.precision(splitMean.coefficient), maximalPrecision),
                    stripTrailingZeros
                );
                useE = Math.abs(splitMean.exponent) > minimumExponent;
            }



            final boolean useBrackets =
                useE && uncertaintyNotation.useBrackets() && errorIndication;
            if (useBrackets) {
                buffer.append('(');
            }
            UncertainFormatUtils.valueAndError(
                buffer,
                format,
                position,
                splitMean.coefficient,
                errorIndication ? splitStd.coefficient : null,
                uncertaintyNotation

            );

            if (useBrackets) {
                buffer.append(')');
            }
            if (useE) {
                buffer.append(TIMES_10);
                TextUtils.superscript(buffer, splitMean.exponent);
            }
        }
    }

    /**
     * This method has side effector on it's input arguments
     * - The both split numbers will be scaled
     * - the number format will be configured to a fixed number of fraction digits
     *
     */
    void arrangeError(
        SplitNumber<N> splitMean,
        SplitNumber<N> splitStd,
        NumberFormat format,
        int minimumExponent,
        int maximalPrecision,
        boolean errorIndication) {
        // use difference of order of magnitude of std to determine how mean digits of the mean are
        // relevant
        int magnitudeDifference = splitMean.exponent - splitStd.exponent;
        //System.out.println("Md: " + mean + " " + std + magnitudeDifference);

        int meanDigits =  magnitudeDifference; // at least one digit

        // for std starting with '1' we allow an extra digit. Not if it isn't shown, then that digit would just be noise.
        if (errorIndication && operations.lt(splitStd.coefficient, 2) &&
            operations.signum(splitStd.coefficient) > 0) {
            //System.out.println("Extra digit");
            meanDigits++;
        }
        final boolean rescaled = meanDigits < 0;
        if (rescaled) {
            // The uncertainty is of a larger order of magnitude than the mean itself (e.g. 1.2·10⁻¹⁶ ± 2.7·10⁻¹⁵).
            // A negative number of fraction digits would just show the coefficient rounded to an integer (1·10⁻¹⁶),
            // so express the mean in the same power of ten as the uncertainty (0.12·10⁻¹⁵), so that it gets rounded correctly.
            splitMean.coefficient = operations.scaleByPowerOfTen(splitMean.coefficient, meanDigits);
            splitMean.exponent -= meanDigits;
            magnitudeDifference -= meanDigits;
            meanDigits = 0;
        }

        //System.out.println("number of relevant digits " + meanDigits + " (" + std + ")");


        // The exponent of the mean is leading, so we simply justify the 'coefficient' of std to
        // match the exponent of mean.
        splitStd.coefficient = operations.scaleByPowerOfTen(
            splitStd.coefficient,
            -1 * magnitudeDifference
        );
        splitStd.exponent += magnitudeDifference;

        // For numbers close to 1, we don't use scientific notation.
        if (splitMean.exponent != 0 // no useE anyways
            && (
            Math.abs(splitMean.exponent) < minimumExponent ||
                // neither do we do that if the precision is so high, that we'd show the complete
                // number anyway
                (meanDigits >= Math.abs(splitMean.exponent))
        )
        ) {

            meanDigits -= splitMean.exponent;

            splitMean.coefficient = operations.scaleByPowerOfTen(splitMean.coefficient, splitMean.exponent);
            splitStd.coefficient = operations.scaleByPowerOfTen(splitStd.coefficient, splitMean.exponent);
            splitMean.exponent = 0;

        }
        if (rescaled && splitMean.exponent != 0 &&
            operations.lt(operations.multiply(operations.abs(splitMean.coefficient), 2), 1)) {
            // it would be rounded to zero anyway. Avoid '-0'
            splitMean.coefficient = operations.zero();
        }


        meanDigits = Math.min(meanDigits, maximalPrecision);

        // just pin the number of shown digits
        format.setMaximumFractionDigits(meanDigits);
        format.setMinimumFractionDigits(meanDigits);
    }

     void arrangeErrorForExact(
         SplitNumber<N> splitMean,
         NumberFormat format,
         int minExponent,
         int maximalPrecision,
         boolean stripTrailingZeros
     ) {

        if (Math.abs(splitMean.exponent) <= minExponent) {
            splitMean.coefficient = operations.scaleByPowerOfTen(splitMean.coefficient, splitMean.exponent);
            splitMean.exponent = 0;
        }
         // consider exact.
         // just pin the number of shown digits
         if (stripTrailingZeros) {
             format.setMinimumFractionDigits(0);
         } else {
             format.setMinimumFractionDigits(maximalPrecision);
         }
         format.setMaximumFractionDigits(maximalPrecision);

    }

    /**
     * Format the number without any error indication.
     *
     * @param uncertainty For correct rounding, the uncertainty is still important to know
     *
     * @since 0.19
     */
    protected void formatWithoutError(
        @NonNull N mean,
        @NonNull N uncertainty,
        StringBuffer buffer,
        FieldPosition position) {
        formatWithUncertainty(
            mean,
            uncertainty,
            buffer,
            position,
            uncertaintyNotationSupplier.get(),
            false
        );

    }


    /**
     * Wrapper for {@link #formatWithUncertainty(Number, Number, StringBuffer, FieldPosition, Notation, boolean)}
     */
    public String formatWithUncertainty(
        N mean,
        N uncertainty) {
        StringBuffer result = new StringBuffer();
        formatWithUncertainty(
            mean,
            uncertainty,
            result,
            new FieldPosition(VALUE_FIELD),
            uncertaintyNotationSupplier.get(),
            true
        );
        return result.toString();
    }



    /**
     * Format the number without any error indication.
     * Wrapper for {@link #formatWithoutError(Number, Number, StringBuffer, FieldPosition)}
     */
    public String format(N mean, N uncertainity) {
        StringBuffer  result = new StringBuffer();
        formatWithoutError(
            mean,
            uncertainity,
            result,
            new FieldPosition(VALUE_FIELD)
        );
        return result.toString();
    }

    public N fromString(String number) {
        number = number.replaceFirst(TIMES_10, "E");
        int e = number.indexOf("E");
        if (e >= 0) {
            number = TextUtils.unsuperscript(number, e);
        }
        return operations.fromString(number);
    }
}

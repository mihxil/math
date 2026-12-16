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
package org.meeuw.math.text.configuration;

import lombok.*;

import java.util.Collections;
import java.util.List;
import java.util.function.BiPredicate;

import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.functional.Predicates;
import org.meeuw.math.DoubleUtils;
import org.meeuw.math.text.spi.UncertainDoubleFormatProvider;
import org.meeuw.math.uncertainnumbers.UncertainDouble;
import org.meeuw.math.uncertainnumbers.UncertainNumber;

/**
 * This configuration aspect defines some setting related to how uncertain values.
 * Like
 * <ol>
 *     <li>How they must be formatted</li>
 *     <li>The (default) width of the confidence interval to be used in {@link UncertainNumber#eq(UncertainNumber)}</li>
 * </ol>
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@ToString
@EqualsAndHashCode
//@Log Look out with logging in stuff that is likely to be used _in logging_.
public class UncertaintyConfiguration implements ConfigurationAspect {

    /**
     * By default, trailing zeros are stripped if they have no meaning: if the value is exact (and the notation is {@link Notation#ROUND_VALUE}), or if
     * its uncertainty consists of rounding errors only. Otherwise, they indicate the precision.
     */
    public static BiPredicate<Notation, Object> DEFAULT_STRIP_ZEROS =  new BiPredicate<Notation, Object>() {
        @Override
        public boolean test(Notation notation, Object object) {
            if (object instanceof UncertainNumber<?> number) {
                boolean strip = notation == Notation.ROUND_VALUE && number.isExact() || roundingErrorsOnly(number);
                //log.fine(() -> number.getValue() + " -> " + strip);
                return strip;
            } else if (object instanceof Number number) { // no error indication, presumed exact
                return true;
            } else { // not a number, nothing to do.
                return false;
            }
        }
        @Override
        public String toString() {
            return "if " + Notation.ROUND_VALUE + " and exact, or rounding errors only";
        }

        private static boolean roundingErrorsOnly(UncertainNumber<?> number) {
            return number instanceof UncertainDouble<?> d
                && ! d.isExact()
                && d.doubleUncertainty() < DoubleUtils.uncertaintyForDouble(d.doubleValue())
                * ConfigurationService.getConfigurationAspect(UncertaintyConfiguration.class).getConsiderRoundingErrorFactor();
        }
    };

    /**
     * Uncertainties can be formatted in several ways, each labeled with the appropriate {@link Notation} enum value.
     */
    @Getter
    @With
    private final Notation notation;

    @Getter
    @With
    private final double considerRoundingErrorFactor;

    @Getter
    @With
    private final BiPredicate<Notation, Object> stripZeros;

    @With
    @Getter
    private final float widthOfConfidenceInterval;


    public UncertaintyConfiguration withExplicitStripZeros(boolean stripZeros) {
        return withStripZeros(Predicates.biAlways(stripZeros));
    }


    @lombok.Builder
    private UncertaintyConfiguration(
        Notation notation,
        double considerRoundingErrorFactor,
        BiPredicate<Notation, Object> stripZeros,
        float widthOfConfidenceInterval
        ) {
        this.notation = notation;
        this.considerRoundingErrorFactor = considerRoundingErrorFactor;
        this.stripZeros = stripZeros == null ? DEFAULT_STRIP_ZEROS : stripZeros;
        this.widthOfConfidenceInterval = widthOfConfidenceInterval;
    }

    public UncertaintyConfiguration() {
        this(Notation.PLUS_MINUS, 1000d, null, 2f);
    }

    @Override
    public List<Class<?>> associatedWith() {
        return Collections.singletonList(UncertainDoubleFormatProvider.class);
    }

    public <U> boolean isSkipZeros(U value) {
        return this.stripZeros.test(this.notation, value);
    }

    public enum Notation {
        /**
         * Use a ± symbol between value and uncertainty
         */
        PLUS_MINUS(true),


        /**
         * User parentheses to indicate the uncertainty in the last displayed decimals.
         */
        PARENTHESES(false),

        /**
         * Just round the value, indicating like that the uncertainty
         *
         * @since 0.19
         * @see UncertaintyConfiguration#withStripZeros(BiPredicate)()
         */
        ROUND_VALUE(false);


        private final boolean useBrackets;

        Notation(boolean useBrackets) {
            this.useBrackets = useBrackets;
        }

        public boolean useBrackets() {
            return useBrackets;
        }
    }
}

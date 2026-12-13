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
package org.meeuw.math.abstractalgebra.padic.text;

import org.meeuw.configuration.Configuration;
import org.meeuw.math.abstractalgebra.AlgebraicElement;
import org.meeuw.math.abstractalgebra.padic.PAdicNumber;
import org.meeuw.math.text.spi.AlgebraicElementFormatProvider;

/**
 * @since 0.24
 */
public class PAdicNumberFormatProvider extends AlgebraicElementFormatProvider<PAdicNumberFormat> {

    @Override
    public PAdicNumberFormat getInstance(Configuration configuration) {
        PAdicConfiguration conf = configuration.getAspect(PAdicConfiguration.class);
        return new PAdicNumberFormat(conf.getNotation(), conf.getMaximalNumberOfDigits());
    }

    @Override
    public int weight(Class<? extends AlgebraicElement<?>> element) {
        return PAdicNumber.class.isAssignableFrom(element) ? 1 : -1;
    }
}

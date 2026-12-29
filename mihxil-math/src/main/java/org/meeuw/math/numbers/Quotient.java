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
package org.meeuw.math.numbers;

import java.math.BigInteger;

/**
 * A number that is exactly the quotient of two integers, like a fraction: so that it can be written as one, as
 * {@code 40/3} rather than as {@code 13.333…}.
 *
 * @since 1.1
 */
public interface Quotient {

    /**
     * The numerator, which has the sign of the number.
     */
    BigInteger quotientNumerator();

    /**
     * The denominator, which is positive.
     */
    BigInteger quotientDenominator();
}

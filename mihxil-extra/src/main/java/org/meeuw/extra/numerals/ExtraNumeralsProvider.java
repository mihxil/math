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
package org.meeuw.extra.numerals;

import java.util.stream.Stream;

import org.meeuw.math.text.numerals.Numerals;
import org.meeuw.math.text.numerals.NumeralsProvider;

/**
 * Provides the numerals defined in this module.
 *
 * @since 1.1
 */
public class ExtraNumeralsProvider implements NumeralsProvider {

    @Override
    public Stream<Numerals> numerals() {
        return Stream.of(
            BalancedTernaryNumerals.INSTANCE,
            KaktovikNumerals.INSTANCE,
            EgyptianNumerals.INSTANCE,
            GreekNumerals.INSTANCE,
            RomanNumerals.INSTANCE,
            BabylonianNumerals.INSTANCE,
            JapaneseNumerals.INSTANCE,
            ChineseNumerals.INSTANCE,
            MayaNumerals.INSTANCE
        );
    }
}

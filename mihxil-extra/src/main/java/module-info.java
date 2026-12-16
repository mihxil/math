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
import org.meeuw.extra.numerals.ExtraNumeralsProvider;
import org.meeuw.extra.physics.ExtraSystemsProvider;
import org.meeuw.math.text.numerals.NumeralsProvider;
import org.meeuw.physics.SystemsOfMeasurementsProvider;

/**
 * Extra systems of measurements: historical and local ones, and jokes. And extra numerals, like Roman ones. Amusing, but not very
 * useful.
 *
 * @since 1.1
 */
module org.meeuw.extra {
    requires static lombok;
    requires static org.checkerframework.checker.qual;

    requires transitive org.meeuw.physics;
    requires transitive org.meeuw.math;

    exports org.meeuw.extra.numerals;
    exports org.meeuw.extra.physics;
    exports org.meeuw.extra.physics.amsterdam;
    exports org.meeuw.extra.physics.babylonian;
    exports org.meeuw.extra.physics.chinese;
    exports org.meeuw.extra.physics.dutchmetric;
    exports org.meeuw.extra.physics.egyptian;
    exports org.meeuw.extra.physics.fff;
    exports org.meeuw.extra.physics.french;
    exports org.meeuw.extra.physics.greek;
    exports org.meeuw.extra.physics.japanese;
    exports org.meeuw.extra.physics.maya;
    exports org.meeuw.extra.physics.potrzebie;
    exports org.meeuw.extra.physics.roman;
    exports org.meeuw.extra.physics.sevenc;

    provides SystemsOfMeasurementsProvider with
        ExtraSystemsProvider;
    provides NumeralsProvider with
        ExtraNumeralsProvider;
}

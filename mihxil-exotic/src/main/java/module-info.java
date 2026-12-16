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
import org.meeuw.physics.SystemsOfMeasurementsProvider;
import org.meeuw.physics.exotic.ExoticSystemsProvider;

/**
 * Exotic systems of measurements: historical and local ones, jokes, and the numerals that were used with some of them. Amusing, but
 * not very useful.
 *
 * @since 1.1
 */
module org.meeuw.physics.exotic {
    requires static lombok;
    requires static org.checkerframework.checker.qual;

    requires transitive org.meeuw.physics;
    requires transitive org.meeuw.math;

    exports org.meeuw.physics.exotic;
    exports org.meeuw.physics.exotic.numerals;
    exports org.meeuw.physics.amsterdam;
    exports org.meeuw.physics.babylonian;
    exports org.meeuw.physics.chinese;
    exports org.meeuw.physics.dutchmetric;
    exports org.meeuw.physics.egyptian;
    exports org.meeuw.physics.fff;
    exports org.meeuw.physics.japanese;
    exports org.meeuw.physics.maya;
    exports org.meeuw.physics.roman;
    exports org.meeuw.physics.sevenc;

    provides SystemsOfMeasurementsProvider with
        ExoticSystemsProvider;
}

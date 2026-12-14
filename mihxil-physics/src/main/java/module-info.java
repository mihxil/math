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
import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.math.text.spi.AlgebraicElementFormatProvider;
import org.meeuw.physics.text.spi.*;

/**
 * @author Michiel Meeuwissen
 * @since 0.4
 */
module org.meeuw.physics {
    requires static lombok;
    requires static org.checkerframework.checker.qual;
    requires static jakarta.validation;

    requires  org.meeuw.math;
    requires org.meeuw.configuration;
    requires java.logging;


    exports org.meeuw.physics;
    exports org.meeuw.physics.si;
    exports org.meeuw.physics.cgs;
    exports org.meeuw.physics.sevenc;
    exports org.meeuw.physics.emu;
    exports org.meeuw.physics.gaussian;
    exports org.meeuw.physics.imperial;
    exports org.meeuw.physics.atomic;
    exports org.meeuw.physics.geometrized;
    exports org.meeuw.physics.natural;
    exports org.meeuw.physics.stoney;
    exports org.meeuw.physics.technical;
    exports org.meeuw.physics.uscustomary;
    exports org.meeuw.physics.amsterdam;
    exports org.meeuw.physics.dutchmetric;
    exports org.meeuw.physics.british;
    exports org.meeuw.physics.planck;


    uses AlgebraicElementFormatProvider;
    uses ConfigurationAspect;
    uses org.meeuw.physics.SystemsOfMeasurementsProvider;

    provides org.meeuw.physics.SystemsOfMeasurementsProvider with
        org.meeuw.physics.BuiltInSystemsProvider;

    provides ConfigurationAspect with
        org.meeuw.physics.UnitsConfiguration;

    provides AlgebraicElementFormatProvider with
        DimensionsFormatProvider,
        PhysicalNumberFormatProvider,
        UnitsFormatProvider
        ;

}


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
import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.math.symbolic.SymbolicConfiguration;

/**
 * Simplifying, differentiating, expanding and factoring expressions, as parsed by {@code org.meeuw.math.parser}.
 *
 * @author Michiel Meeuwissen
 * @since 1.1
 */
module org.meeuw.math.symbolic {

    requires static lombok;
    requires static org.checkerframework.checker.qual;

    requires transitive org.meeuw.math;
    requires transitive org.meeuw.math.parser;
    requires transitive org.meeuw.math.algebras;
    requires org.meeuw.configuration;

    exports org.meeuw.math.symbolic;

    provides ConfigurationAspect with SymbolicConfiguration;
}

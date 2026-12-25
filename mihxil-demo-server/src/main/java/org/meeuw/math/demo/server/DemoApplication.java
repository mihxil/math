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
package org.meeuw.math.demo.server;

import jakarta.ws.rs.core.Application;

import java.util.Set;

import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.demo.Shapes;
import org.meeuw.math.demo.Solver;
import org.meeuw.math.demo.UnitConverter;

/**
 * The services of the demo: the classes of {@code mihxil-demo} with JAX-RS annotations, like {@link Shapes}, {@link UnitConverter} and {@link Solver}. {@link DemoServer} deploys them under {@value #PATH}, in a context of its own, next to the
 * files of the page.
 *
 * @since 1.1
 */
public class DemoApplication extends Application {

    /**
     * Where the services are. The frontend gets it from the {@code backend.js} that {@link DemoServer} serves.
     */
    public static final String PATH = "/api";

    @Override
    public Set<Class<?>> getClasses() {
        return Set.of(Shapes.class, UnitConverter.class, IllegalArgumentMapper.class);
    }

    /**
     * The {@link Solver}: its services are static, but JAX-RS wants an instance, which it can't make itself.
     */
    @Override
    public Set<Object> getSingletons() {
        return Set.of(new Solver<>(RationalNumbers.INSTANCE));
    }
}

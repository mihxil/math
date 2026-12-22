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
package org.meeuw.math.numbers;

import org.meeuw.math.abstractalgebra.MetricSpaceElement;

/**
 * Sizeable objects have {@link #abs()}
 * <p>
 * The extension {@link org.meeuw.math.abstractalgebra.MetricSpaceElement} adds more structure and also {@link org.meeuw.math.abstractalgebra.MetricSpaceElement#distanceTo(MetricSpaceElement)}.
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 *
 */
public interface Sizeable<E extends Scalar<E>> {

    /**
     * Returns the absolute value of this element, so the size of this element.
     * for {@link Scalar}s itself this just drops the minus sign, for more complex things like some {@link org.meeuw.math.abstractalgebra.Vector},
     * it returns the length of the vector.
     *
     */
    E abs();
}

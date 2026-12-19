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
package org.meeuw.math.abstractalgebra.integers;

import org.meeuw.math.abstractalgebra.Description;

import java.util.Optional;

import java.util.Map;
import java.util.NavigableSet;
import java.util.concurrent.ConcurrentHashMap;

import org.meeuw.math.Example;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.Field;
import org.meeuw.math.exceptions.InvalidElementCreationException;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.validation.Prime;

import static org.meeuw.math.CollectionUtils.navigableSet;

/**
 * The Galois field ℤ/pℤ.
 * @author Michiel Meeuwissen
 * @since 0.4
 * @see <a href="https://en.wikipedia.org/wiki/Finite_field">Wikipedia: Finite field</a>
 */
@Example(value = Field.class, string = "ℤ/pℤ")
public class ModuloField extends ModuloStructure<ModuloFieldElement, ModuloField>
    implements Field<ModuloFieldElement> {


    private static final Map<Long, ModuloField> INSTANCES = new ConcurrentHashMap<>();

    public static ModuloField of(@Prime long divisor) throws InvalidElementCreationException {
        return INSTANCES.computeIfAbsent(divisor, ModuloField::new);
    }

    @Example(Field.class)
    public static final ModuloField Z3Z = of(3);

    private ModuloField(long divisor) throws InvalidElementCreationException {
        super(ModuloFieldElement.class, divisor);
        if (! IntegerUtils.isPrime(divisor)) {
            throw new InvalidElementCreationException(divisor + " is not a prime");
        }
    }

    private static final NavigableSet<AlgebraicBinaryOperator> OPERATORS = navigableSet(
        Field.OPERATORS,
        MODULO_POWER
    );


    @Override
    public NavigableSet<AlgebraicBinaryOperator> getSupportedOperators() {
        return OPERATORS;
    }

    @Override
    public ModuloFieldElement element(long v) {
        return new ModuloFieldElement(v, this);
    }

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "The integers modulo %d: the remainders 0 to %d after division by %d. Addition and multiplication wrap around, e.g. %d + 1 = 0. Since %d is prime, every element but 0 has a reciprocal, so this is a field.".formatted(divisor, divisor - 1, divisor, divisor - 1, divisor),
            JavadocLinks.of(ModuloField.class)));
    }
}

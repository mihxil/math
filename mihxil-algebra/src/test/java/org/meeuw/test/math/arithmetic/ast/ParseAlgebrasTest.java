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
package org.meeuw.test.math.arithmetic.ast;

import lombok.extern.java.Log;

import java.math.BigInteger;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.integers.*;
import org.meeuw.math.abstractalgebra.permutations.Permutation;
import org.meeuw.math.abstractalgebra.permutations.PermutationGroup;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.Expression;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Parsing in algebras of {@code mihxil-algebra}. Here, and not in {@code mihxil-math-parser}, so that that one doesn't
 * depend on this module, not even in its tests, and this module's tests can use the parser.
 */
@Log
class ParseAlgebrasTest {

    final Random random = new Random();

    @Test
    void withSignInMultiplicativeGroup() {
        PermutationGroup group = PermutationGroup.ofDegree(3);
        Permutation cycle = group.stream().filter(p -> !p.inverse().equals(p)).findFirst().orElseThrow();

        assertThat(AST.withSign("-", cycle, group)).isEqualTo(cycle.inverse());
        assertThat(AST.withSign("+", cycle, group)).isSameAs(cycle);
        assertThat(AST.withSign(null, cycle, group)).isSameAs(cycle);
    }

    @Test
    void withSignWithoutNegationOrInverse() {
        NaturalNumber three = NaturalNumbers.INSTANCE.newElement(BigInteger.valueOf(3));

        assertThat(AST.withSign(null, three, NaturalNumbers.INSTANCE)).isSameAs(three);
        assertThat(AST.withSign("+", three, NaturalNumbers.INSTANCE)).isEqualTo(three);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "-1",
        "1 * (2 - 3)",
        "2 ⋅ 3",
        "r4 + r5",
        "2 + 3!"
    })
    void parseInteger(String string) {
        Expression<IntegerElement> expression = AST.parse(string, Integers.INSTANCE, this::getIntConstant);
        log.info("parsed: " + expression + " -> " + expression.eval());
    }

    Optional<IntegerElement> getIntConstant(String sign, String name) {
        IntegerElement v = Integers.INSTANCE.getConstant(name)
            .orElse(Integers.INSTANCE.nextRandom(random));
        if ("-".equals(sign)) {
            v = v.negation();
        }
        return Optional.of(v);
    }
}

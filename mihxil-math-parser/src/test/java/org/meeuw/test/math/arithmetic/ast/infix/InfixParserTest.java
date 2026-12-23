package org.meeuw.test.math.arithmetic.ast.infix;


import lombok.extern.java.Log;

import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.Expression;
import org.meeuw.math.arithmetic.ast.infix.InfixParser;
import org.meeuw.math.arithmetic.ast.infix.ParseException;

@Log
public class InfixParserTest {
    final Random random = new Random();

    Optional<RealNumber> getConstant(String sign, String name) {
        RealNumber v = RealField.INSTANCE.getConstant(name)
                .orElse(RealField.INSTANCE.nextRandom(random));
        if ("-".equals(sign)) {
            v = v.negation();
        }
        return Optional.of(v);

    }

}

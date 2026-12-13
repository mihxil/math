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
package org.meeuw.physics;

import java.util.NavigableSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.meeuw.math.Singleton;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.operators.AlgebraicComparisonOperator;
import org.meeuw.math.operators.BasicComparisonOperator;
import org.meeuw.math.text.TextUtils;

import static org.meeuw.math.CollectionUtils.navigableSet;

/**
 * 'Physical' numbers are numbers of a {@link org.meeuw.math.abstractalgebra.Field} but with {@link Units}.
 * This means that such numbers cannot always be added to each other (because their dimensions must match).
 * <p>
 * Physical numbers do, however, form a multiplicative group, because you <em>can</em> always multiply two.
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
@Singleton
public class PhysicalNumbers extends AbstractAlgebraicStructure<PhysicalNumber>
    implements MultiplicativeAbelianGroup<PhysicalNumber> {

    public static final PhysicalConstant ONE = new PhysicalConstant("1", 1, Units.DIMENSIONLESS, "one");

    private static final String NUMBER = "[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?";

    // [(]value [± uncertainty][)] [·10^n] units
    private static final Pattern PATTERN = Pattern.compile(
        "\\s*(\\()?\\s*(" + NUMBER + ")" +
            "(?:\\s*[±]\\s*(" + NUMBER + "))?" +
            "\\s*(\\))?" +
            "(?:\\s*[·x×*]\\s*10(\\^?[+-]?\\d+|[⁻⁺" + TextUtils.superscript("0123456789") + "]+))?" +
            "(.*)", Pattern.DOTALL);

    public static final PhysicalNumbers INSTANCE = new PhysicalNumbers();

    private PhysicalNumbers() {
        super(PhysicalNumber.class);
    }

    @Override
    public PhysicalNumber one() {
        return ONE;
    }

    @Override
    public NavigableSet<AlgebraicComparisonOperator> getSupportedComparisonOperators() {
        return navigableSet(BasicComparisonOperator.values());
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.ALEPH_1;
    }

    @Override
    public boolean multiplicationIsCommutative() {
        return true;
    }

    @Override
    public PhysicalNumber fromString(String s) {
        Matcher matcher = PATTERN.matcher(s);
        if (!matcher.matches() || (matcher.group(1) == null) != (matcher.group(4) == null)) {
            throw new NotParsable("Not a physical number (expected e.g. '3.0 ± 0.1 m/s')", s);
        }
        double value = Double.parseDouble(matcher.group(2));
        if (matcher.group(5) != null) {
            value *= Math.pow(10, parseExponent(matcher.group(5)));
        }
        Units units = UnitsParser.parse(matcher.group(6));
        if (matcher.group(3) == null) {
            return new Measurement(DoubleElement.exactly(value), units);
        }
        double uncertainty = Double.parseDouble(matcher.group(3));
        if (matcher.group(5) != null) {
            uncertainty *= Math.pow(10, parseExponent(matcher.group(5)));
        }
        return new Measurement(value, uncertainty, units);
    }

    private static int parseExponent(String exponent) {
        return Integer.parseInt(TextUtils.undo(exponent).replace("^", "").replace("+", ""));
    }

}

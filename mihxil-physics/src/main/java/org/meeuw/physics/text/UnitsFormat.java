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
package org.meeuw.physics.text;

import java.text.*;
import java.util.ArrayList;
import java.util.List;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.math.text.TextUtils;
import org.meeuw.physics.*;
import org.meeuw.physics.si.SIUnit;

/**
 * @author Michiel Meeuwissen
 * @since 0.6
 */
public class UnitsFormat extends Format {

    public static final UnitsFormat INSTANCE = new UnitsFormat(UnitsConfiguration.Notation.NEGATIVE_POWERS);

    private final UnitsConfiguration.Notation notation;

    /**
     * @since 1.1
     */
    public UnitsFormat(UnitsConfiguration.Notation notation) {
        this.notation = notation;
    }

    @Override
    public StringBuffer format(
        @NonNull Object object,
        @NonNull StringBuffer toAppendTo,
        @NonNull FieldPosition pos) {
        StringBuffer builder = new StringBuffer();
        if (!(object instanceof CompositeUnits)) {
            return builder.append(object instanceof Unit ? ((Unit<?>) object).getSymbol() : object);
        }
        CompositeUnits units = (CompositeUnits) object;
        if (notation == UnitsConfiguration.Notation.DIVISION) {
            List<UnitExponent<?>> denominator = new ArrayList<>();
            for (UnitExponent<?> e : units.getExponents()) {
                if (e.getExponent().signum() < 0) {
                    denominator.add(e.pow(-1));
                } else {
                    append(builder, e);
                }
            }
            if (!denominator.isEmpty()) {
                StringBuffer divisor = new StringBuffer();
                denominator.forEach(e -> append(divisor, e));
                builder.append('/').append(denominator.size() > 1 ? "(" + divisor + ")" : divisor);
            }
        } else {
            for (UnitExponent<?> e : units.getExponents()) {
                append(builder, e);
            }
        }
        return builder;
    }

    private static void append(StringBuffer builder, UnitExponent<?> e) {
        if (!e.getExponent().isZero()) {
            if (!builder.isEmpty()) {
                builder.append(TextUtils.TIMES);
            }
            builder.append(e);
        }
    }

    @Override
    public Object parseObject(String source, ParsePosition pos) {
        // TODO, this just implements some cases we happen to need.
        // A real solution will be based on javacc or so.
        if ("/s".equals(source.substring(pos.getIndex()).trim())) {
            pos.setIndex(pos.getIndex() + 2);
            return Units.of(SIUnit.s).reciprocal();
        }
        if (source.substring(pos.getIndex()).trim().isEmpty()) {
            pos.setIndex(pos.getIndex());
            return Units.DIMENSIONLESS;
        }
        return null;
        //throw new UnsupportedOperationException();
    }

}

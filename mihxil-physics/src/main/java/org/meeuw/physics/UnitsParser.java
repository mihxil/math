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
package org.meeuw.physics;

import java.util.*;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.physics.si.SI;

/**
 * Parses textual {@link Units}, like {@code km/h}, {@code kg·m^2/s^2} or {@code J/(kg K)}.
 * <p>
 * Symbols are looked up in all {@link SystemsOfMeasurements known systems} (SI first), and SI units may have a
 * decimal prefix. Factors are separated by {@code ·}, {@code *}, or whitespace, and {@code /} divides by the factor
 * following it. Exponents are written as {@code ^2}, {@code ²}, {@code ^1/2} or {@code ¹⁄₂}. As usual, {@code a/b c} means {@code (a/b)·c}.
 *
 * @since 1.0
 */
public final class UnitsParser {


    private static volatile Map<String, Units> symbols;

    private final String source;
    private int pos = 0;

    /** Whether an intermediate factor was too large or too small for a double, so that the factor of the result isn't reliable. */
    private boolean outOfRange = false;

    private UnitsParser(String source) {
        this.source = source;
    }

    /**
     * @throws NotParsable if the string is not valid
     */
    public static Units parse(String source) {
        UnitsParser parser = new UnitsParser(source);
        Units result = parser.expression();
        parser.skipSpaces();
        if (parser.pos < source.length()) {
            throw parser.error("Unexpected '" + source.charAt(parser.pos) + "'");
        }
        if (parser.outOfRange) {
            UnitExponent<?>[] exponents = result.getCanonicalExponents();
            return new CompositeUnits(CompositeUnits.siFactor(exponents), exponents);
        }
        return result;
    }

    private Units expression() {
        skipSpaces();
        if (pos >= source.length()) {
            return Units.DIMENSIONLESS;
        }
        Units result = factor();
        while (true) {
            skipSpaces();
            if (pos >= source.length() || source.charAt(pos) == ')') {
                return result;
            }
            char c = source.charAt(pos);
            if (c == '/') {
                pos++;
                result = result.dividedBy(factor());
            } else {
                if (c == '·' || c == '*') {
                    pos++;
                }
                result = result.times(factor());
            }
            double siFactor = result.getSIFactor().doubleValue();
            outOfRange |= Double.isInfinite(siFactor) || siFactor < Double.MIN_NORMAL;
        }
    }

    private Units factor() {
        skipSpaces();
        Units atom;
        if (pos < source.length() && source.charAt(pos) == '(') {
            pos++;
            atom = expression();
            skipSpaces();
            if (pos >= source.length() || source.charAt(pos) != ')') {
                throw error("Missing ')'");
            }
            pos++;
        } else {
            int start = pos;
            // e.g. 4πε₀
            while (pos < source.length() && Character.isDigit(source.charAt(pos))) {
                pos++;
            }
            // some symbols (e.g. hieroglyphs) are outside the basic multilingual plane, and take two chars
            while (pos < source.length() && isSymbolChar(source.codePointAt(pos))) {
                pos += Character.charCount(source.codePointAt(pos));
            }
            if (start == pos || Character.isDigit(source.charAt(pos - 1))) {
                throw error(pos < source.length() ? "Unexpected '" + source.charAt(pos) + "'" : "Unit expected");
            }
            atom = lookup(source.substring(start, pos));
        }
        return pow(atom, exponent());
    }

    private static Units pow(Units units, Fraction exponent) {
        if (exponent.isInteger()) {
            return units.pow(exponent.intValueExact());
        }
        List<UnitExponent<?>> exponents = new ArrayList<>();
        RealNumber factor = RealField.INSTANCE.one();
        for (UnitExponent<?> e : units) {
            UnitExponent<?> powered = e.pow(exponent);
            exponents.add(powered);
            factor = factor.times(powered.getSIFactor());
        }
        return new CompositeUnits(factor, exponents.toArray(new UnitExponent<?>[0]));
    }

    private Fraction exponent() {
        if (pos < source.length() && source.charAt(pos) == '^') {
            pos++;
            int numerator = integer();
            if (pos + 1 < source.length() && source.charAt(pos) == '/' && Character.isDigit(source.charAt(pos + 1))) {
                pos++;
                return Fraction.of(numerator, integer());
            }
            return Fraction.of(numerator);
        }
        // superscript notation, optionally a fraction like ¹⁄₂
        int start = pos;
        while (pos < source.length() && isScript(source.charAt(pos))) {
            pos++;
        }
        if (start == pos || TextUtils.undo(source.substring(start, start + 1)).charAt(0) == '/') {
            pos = start;
            return Fraction.ONE;
        }
        String[] parts = TextUtils.undo(source.substring(start, pos)).split("/");
        try {
            return Fraction.of(Integer.parseInt(parts[0]), parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
        } catch (NumberFormatException e) {
            throw error("Invalid exponent");
        }
    }

    private static boolean isScript(char c) {
        return TextUtils.undo(String.valueOf(c)).charAt(0) != c;
    }

    private int integer() {
        int start = pos;
        if (pos < source.length() && (source.charAt(pos) == '-' || source.charAt(pos) == '+')) {
            pos++;
        }
        while (pos < source.length() && Character.isDigit(source.charAt(pos))) {
            pos++;
        }
        try {
            return Integer.parseInt(source.substring(start, pos));
        } catch (NumberFormatException e) {
            throw error("Exponent expected");
        }
    }

    private static boolean isSymbolChar(int c) {
        return Character.isLetter(c) || TextUtils.unsubscript(Character.toString(c)).codePointAt(0) != c || c == '°' || c == '☉' || c == 'µ' || c == '%';
    }

    private void skipSpaces() {
        while (pos < source.length() && Character.isWhitespace(source.charAt(pos))) {
            pos++;
        }
    }

    private NotParsable error(String message) {
        return new NotParsable(message + " at position " + pos + " of '" + source + "'", source);
    }

    private Units lookup(String symbol) {
        Units preferred = ConfigurationService.getConfigurationAspect(UnitsConfiguration.class).getPreferredSystem()
            .map(system -> symbolsOf(system).get(symbol))
            .orElse(null);
        if (preferred != null) {
            return preferred;
        }
        Units units = symbols().get(symbol);
        if (units != null && SI.INSTANCE.getUnits().contains(units)) {
            return units;
        }
        String normalized = symbol.replace('µ', 'μ');
        for (SI.DecimalPrefix prefix : SI.DecimalPrefix.values()) {
            String prefixSymbol = prefix.toString();
            if (prefix != SI.DecimalPrefix.none && normalized.startsWith(prefixSymbol)) {
                Units base = symbols().get(normalized.substring(prefixSymbol.length()));
                if (base instanceof Unit && SI.INSTANCE.getUnits().contains(base) && isPrefixable(base)) {
                    return ((Unit<?>) base).withPrefix(prefix);
                }
            }
        }
        if (units != null) {
            // only another system's symbol; SI (prefixed) units take precedence
            return units;
        }
        throw error("Unknown unit '" + symbol + "'");
    }

    /**
     * Units of time that are not decimal multiples of the second are never prefixed ('yd' is a yard, not a yoctoday). Neither is
     * the hectare, which already has a prefix.
     */
    private static boolean isPrefixable(Units units) {
        return units != SI.min && units != SI.hour && units != SI.day && units != SI.ha;
    }

    private static Map<String, Units> symbols() {
        Map<String, Units> result = symbols;
        if (result == null) {
            result = new HashMap<>();
            // first one wins, so SI is preferred over other systems for ambiguous symbols
            List<SystemOfMeasurements<?>> systems = new ArrayList<>();
            systems.add(SI.INSTANCE);
            SystemsOfMeasurements.INSTANCE.stream().forEach(systems::add);
            for (SystemOfMeasurements<?> system : systems) {
                symbolsOf(system).forEach(result::putIfAbsent);
            }
            symbols = result;
        }
        return result;
    }

    private static Map<String, Units> symbolsOf(SystemOfMeasurements<?> system) {
        Map<String, Units> result = new HashMap<>();
        List<Units> units = new ArrayList<>(system.getUnits());
        units.addAll(system.getBaseUnits());
        // units defined as constants of enums nested in the system (e.g. kgf, statC)
        for (Class<?> nested : system.getClass().getDeclaredClasses()) {
            if (nested.isEnum() && Units.class.isAssignableFrom(nested)) {
                for (Object constant : nested.getEnumConstants()) {
                    units.add((Units) constant);
                }
            }
        }
        for (Units u : units) {
            if (u instanceof Unit<?> unit) {
                result.putIfAbsent(unit.getSymbol(), u);
            }
        }
        system.getAliases().forEach(result::putIfAbsent);
        return result;
    }
}

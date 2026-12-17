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
import java.util.concurrent.ConcurrentHashMap;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.fractions.Fraction;
import org.meeuw.math.exceptions.IllegalPowerException;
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
 * The first factor can be omitted before a {@code /}, so {@code /s} is the same as {@code s^-1}.
 *
 * @since 1.0
 */
public final class UnitsParser {


    private static volatile Map<String, Units> symbols;

    /** Determining the symbols of a system involves reflection, which is too slow to do for every lookup. */
    private static final Map<SystemOfMeasurements<?>, Map<String, Units>> SYMBOLS_BY_SYSTEM = new ConcurrentHashMap<>();

    private final String source;

    /** Whether to ignore the sizes of the units, and just determine the exponents. */
    private final boolean exponentsOnly;
    private int pos = 0;

    /** Whether an intermediate factor was too large or too small for a double, so that the factor of the result isn't reliable. */
    private boolean outOfRange = false;

    private UnitsParser(String source, boolean exponentsOnly) {
        this.source = source;
        this.exponentsOnly = exponentsOnly;
    }

    /**
     * @throws NotParsable if the string is not valid
     */
    public static Units parse(String source) {
        UnitsParser parser = new UnitsParser(source, false);
        try {
            Units result = parser.parse();
            if (!parser.outOfRange) {
                return result;
            }
        } catch (IllegalPowerException e) {
            // an intermediate factor became infinite
        }
        UnitExponent<?>[] exponents = new UnitsParser(source, true).parse().getCanonicalExponents();
        return new CompositeUnits(CompositeUnits.siFactor(exponents), exponents);
    }

    private Units parse() {
        Units result = expression();
        skipSpaces();
        if (pos < source.length()) {
            throw error("Unexpected '" + source.charAt(pos) + "'");
        }
        return result;
    }

    private Units expression() {
        skipSpaces();
        if (pos >= source.length()) {
            return Units.DIMENSIONLESS;
        }
        // e.g. /s
        Units result = source.charAt(pos) == '/' ? Units.DIMENSIONLESS : factor();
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
            atom = lookup(multiWordSymbol(source.substring(start, pos)));
            if (exponentsOnly) {
                atom = new CompositeUnits(RealField.INSTANCE.one(), atom.getCanonicalExponents());
            }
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

    /**
     * Some symbols consist of several words, like the Roman {@code MILLE PASSVS}. If the given word, followed by a space and the
     * next word(s), is such a symbol, then consume those words too. Otherwise, the space means multiplication, as usual.
     */
    private String multiWordSymbol(String word) {
        String result = word;
        while (true) {
            int afterSpaces = pos;
            while (afterSpaces < source.length() && source.charAt(afterSpaces) == ' ') {
                afterSpaces++;
            }
            if (afterSpaces == pos) {
                return result;
            }
            int end = afterSpaces;
            while (end < source.length() && isSymbolChar(source.codePointAt(end))) {
                end += Character.charCount(source.codePointAt(end));
            }
            if (end == afterSpaces) {
                return result;
            }
            String candidate = result + " " + source.substring(afterSpaces, end);
            if (!isKnownSymbol(candidate)) {
                return result;
            }
            result = candidate;
            pos = end;
        }
    }

    private static boolean isKnownSymbol(String symbol) {
        return symbols().containsKey(symbol) || ConfigurationService.getConfigurationAspect(UnitsConfiguration.class).getPreferredSystem()
            .map(system -> symbolsOf(system).containsKey(symbol))
            .orElse(false);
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
        Map<String, Units> siSymbols = symbolsOf(SI.INSTANCE);
        Units si = siSymbols.get(symbol);
        if (si != null) {
            return si;
        }
        Units units = symbols().get(symbol);
        String normalized = symbol.replace('µ', 'μ');
        for (SI.DecimalPrefix prefix : SI.DecimalPrefix.values()) {
            String prefixSymbol = prefix.toString();
            if (prefix != SI.DecimalPrefix.none && normalized.startsWith(prefixSymbol)) {
                Units base = siSymbols.get(normalized.substring(prefixSymbol.length()));
                if (base instanceof Unit && isPrefixable(base)) {
                    if (isOtherNameForSI(units)) {
                        // just another name for an SI unit, e.g. 'dag' is Dutch for day, and not a decagram
                        return units;
                    }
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
     * Whether it is just another name for an SI unit, so a unit of the same size that also has the same description. A unit that just happens
     * to have the same size (like the clarke, which is a day too) is something else.
     */
    private static boolean isOtherNameForSI(Units units) {
        return units instanceof Unit<?> unit && SI.INSTANCE.getUnits().stream()
            .anyMatch(si -> si.equals(unit) && Objects.equals(si.getDescription(), unit.getDescription()));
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

    /**
     * All symbols and {@link SystemOfMeasurements#getAliases() aliases} of the units of the given system that can be parsed, the symbols
     * first. A symbol can have another meaning in another system, see {@link UnitsConfiguration#getPreferredSystem()}.
     * Prefixed units (like {@code km}) are only included if the system explicitly defines them.
     *
     * @since 1.1
     */
    public static Map<String, Units> symbolsOf(SystemOfMeasurements<?> system) {
        return SYMBOLS_BY_SYSTEM.computeIfAbsent(system, UnitsParser::determineSymbolsOf);
    }

    private static Map<String, Units> determineSymbolsOf(SystemOfMeasurements<?> system) {
        Map<String, Units> result = new LinkedHashMap<>();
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
        return Collections.unmodifiableMap(result);
    }
}

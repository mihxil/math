package org.meeuw.math.demo;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import lombok.*;
import lombok.extern.java.Log;

import java.math.MathContext;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;

import org.jspecify.annotations.Nullable;
import org.meeuw.configuration.Configuration;
import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Utils;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.complex.*;
import org.meeuw.math.abstractalgebra.dihedral.DihedralGroup;
import org.meeuw.math.abstractalgebra.integers.*;
import org.meeuw.math.abstractalgebra.klein.KleinGroup;
import org.meeuw.math.abstractalgebra.padic.PAdicNumbers;
import org.meeuw.math.abstractalgebra.padic.text.PAdicConfiguration;
import org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration;
import org.meeuw.math.abstractalgebra.polynomial.PolynomialRing;
import org.meeuw.math.abstractalgebra.quaternions.Quaternions;
import org.meeuw.math.abstractalgebra.quaternions.q8.QuaternionGroup;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.exceptions.NotStreamable;
import org.meeuw.math.numbers.MathContextConfiguration;
import org.meeuw.math.operators.AlgebraicBinaryOperator;
import org.meeuw.math.operators.AlgebraicUnaryOperator;
import org.meeuw.math.text.Link;
import org.meeuw.math.text.TextUtils;
import org.meeuw.math.text.configuration.NumberConfiguration;
import org.meeuw.math.text.configuration.UncertaintyConfiguration;
import org.meeuw.time.TimeUtils;

import static org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation.PLUS_MINUS;
import static org.meeuw.math.text.configuration.UncertaintyConfiguration.Notation.ROUND_VALUE;

/**
 * Backend of the calculator demo: parses and evaluates expressions, in one of the {@link FieldInformation structures}.
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And it is a REST service of a server ({@code mihxil-demo-server}), by its JAX-RS annotations, with
 * {@link #fieldsJson}, {@link #keysJson} and {@link #calculateJson}, which keeps a calculator for every page, so that
 * it remembers its previous results. cheerpj has no JAX-RS, so it ignores the annotations, which are only needed while
 * compiling.
 */
@SuppressWarnings("unchecked")
@Log
@ToString
@Path("calculator")
public class Calculator<E extends MagmaElement<E>, F extends Magma<E>> {

    /**
     * Calculations taking longer than this are stopped (see {@link #withMaximalDuration(Duration)})
     */
    public static final Duration DEFAULT_MAXIMAL_DURATION = Duration.ofSeconds(10);

    public Calculator(FieldInformation fi) {
        this((F) fi.field(), null, DEFAULT_MAXIMAL_DURATION);
    }

    /**
     * A calculator of {@link FieldInformation#rational rational numbers}. For JAX-RS, which makes an instance to call the
     * {@link #calculateJson services} on, though they are static.
     *
     * @since 1.1
     */
    public Calculator() {
        this(FieldInformation.rational);
    }

    public Calculator(F field) {
        this(field, null, DEFAULT_MAXIMAL_DURATION);
    }

    @lombok.Builder
    private Calculator(F field, @Nullable Configuration configuration, @Nullable Duration maximalDuration) {
        this.field = field;
        this.maximalDuration = maximalDuration;
        this.configuration = configuration == null ? ConfigurationService.getConfiguration()
            .toBuilder()
            .configure(MathContextConfiguration.class,
                (mc) -> mc.withContext(new MathContext(Utils.PI.length())))
            .build()
            :
            configuration;
    }

    /**
     * The configuration used to evaluate. Numbers typed in a calculator are exact. In {@link UncertaintyConfiguration.Notation#ROUND_VALUE ROUND_VALUE}
     * notation a literal like {@code 1} would be parsed as {@code 1 ± 5} (its implicit precision), so that {@code 1/3} would result {@code 0}.
     */
    private Configuration evalConfiguration() {
        return configuration.with(UncertaintyConfiguration.class,
            (ub) -> ub.getNotation() == ROUND_VALUE ? ub.withNotation(PLUS_MINUS) : ub);
    }

    /**
     * The configuration used to present results. The calculator never shows uncertainties: just round the value (e.g. sin(𝜋/2) = 1, not 1 ± 0.000…1).
     * By default zeros are only stripped from exact values, but e.g. the imaginary part of sin(𝜋/2) is 0 ± 1e-13, which would show as 0.00000000000000.
     */
    private Configuration formatConfiguration() {
        return configuration.with(UncertaintyConfiguration.class,
            (ub) -> ub.withNotation(ROUND_VALUE).withExplicitStripZeros(true));
    }

    /**
     * @param maximalPrecision the maximal number of fraction digits to show (the calculation itself is not affected)
     * @return a new calculator, showing results with at most this number of fraction digits
     */
    public Calculator<E, F> withMaximalPrecision(int maximalPrecision) {
        if (maximalPrecision < 0) {
            throw new IllegalArgumentException("Maximal precision cannot be negative: " + maximalPrecision);
        }
        Calculator<E, F> result = withConfiguration(configuration.with(NumberConfiguration.class,
            (nc) -> nc.withMaximalPrecision(maximalPrecision)));
        // previous results can still be used
        result.results.putAll(results);
        return result;
    }

    /**
     * @param maximalDuration calculations taking longer than this are stopped, and result an error. {@code null} for no limit.
     * @return a new calculator, with the given maximal duration for calculations
     */
    public Calculator<E, F> withMaximalDuration(@Nullable Duration maximalDuration) {
        if (maximalDuration != null && (maximalDuration.isNegative() || maximalDuration.isZero())) {
            throw new IllegalArgumentException("Maximal duration must be positive: " + maximalDuration);
        }
        Calculator<E, F> result = new Calculator<>(field, configuration, maximalDuration);
        result.results.putAll(results);
        return result;
    }

    /**
     * As {@link #withMaximalDuration(Duration)}, but the duration as a string, like {@code 10s}, {@code 0.5s}, {@code 1m} or {@code PT10S} (see {@link #parseMaximalDuration(String)}).
     * Convenient for javascript.
     */
    public Calculator<E, F> withMaximalDurationText(String duration) {
        return withMaximalDuration(parseMaximalDuration(duration));
    }

    /**
     * Parses a maximal duration, using {@link TimeUtils#parseDuration(CharSequence)}. So e.g. {@code 10s}, {@code 0.5s}, {@code 1m} or {@code PT10S}. Note that
     * a plain number is a number of milliseconds.
     * @throws IllegalArgumentException if it can't be parsed, or is not positive
     */
    public static Duration parseMaximalDuration(String duration) {
        final Optional<Duration> parsed;
        try {
            parsed = TimeUtils.parseDuration(duration);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Not a duration: " + duration, e);
        }
        Duration result = parsed.orElseThrow(() -> new IllegalArgumentException("Not a duration: " + duration));
        if (result.isNegative() || result.isZero()) {
            throw new IllegalArgumentException("Maximal duration must be positive: " + duration);
        }
        return result;
    }

    /**
     * @return whether {@link #parseMaximalDuration(String)} accepts the given string
     */
    @GET
    @Path("validMaximalDuration")
    @Produces(MediaType.TEXT_PLAIN)
    public static boolean isValidMaximalDuration(@QueryParam("duration") @DefaultValue("") String duration) {
        try {
            parseMaximalDuration(duration);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * As {@link #withMaximalDuration(Duration)}, with {@link #DEFAULT_MAXIMAL_DURATION}
     */
    public Calculator<E, F> withDefaultMaximalDuration() {
        return withMaximalDuration(DEFAULT_MAXIMAL_DURATION);
    }

    /**
     * @param notation the name of a {@link PAdicConfiguration.Notation}, how p-adic numbers are shown
     * @return a new calculator, showing p-adic numbers in the given notation
     */
    public Calculator<E, F> withPAdicNotation(String notation) {
        PAdicConfiguration.Notation n = PAdicConfiguration.Notation.valueOf(notation);
        return withAspect(PAdicConfiguration.class, c -> c.withNotation(n));
    }

    /**
     * As {@link #withPAdicNotation(String)}, with the default notation
     */
    public Calculator<E, F> withDefaultPAdicNotation() {
        return withPAdicNotation(new PAdicConfiguration().getNotation().name());
    }

    /**
     * @param mode the name of a {@link RationalNumberConfiguration.Mode}, how rational numbers are shown
     * @return a new calculator, showing rational numbers (also as parts of e.g. complex numbers) in the given mode
     */
    public Calculator<E, F> withRationalNotation(String mode) {
        RationalNumberConfiguration.Mode m = RationalNumberConfiguration.Mode.valueOf(mode);
        return withAspect(RationalNumberConfiguration.class, c -> c.withMode(m));
    }

    /**
     * As {@link #withRationalNotation(String)}, with the default mode
     */
    public Calculator<E, F> withDefaultRationalNotation() {
        return withRationalNotation(new RationalNumberConfiguration().getMode().name());
    }

    private <A extends ConfigurationAspect> Calculator<E, F> withAspect(Class<A> aspect, java.util.function.UnaryOperator<A> change) {
        Calculator<E, F> result = withConfiguration(configuration.with(aspect, change));
        // previous results can still be used
        result.results.putAll(results);
        return result;
    }

    /**
     * As {@link #withMaximalPrecision(int)}, with the default maximal precision (of {@link NumberConfiguration})
     */
    public Calculator<E, F> withDefaultMaximalPrecision() {
        return withMaximalPrecision(new NumberConfiguration().getMaximalPrecision());
    }

    // tag::eval[]

    @Getter
    public enum FieldInformation {
        rational(RationalNumbers.INSTANCE,
            "1 + 2",
            "1 + 3/5"
        ),
        real(RealField.INSTANCE,
            "1 + 2",
            "1 + 3/5",
            "sin(𝜋/2)",
            "sqr(𝜑) - 𝜑"
        ),
        bigdecimal(BigDecimalField.INSTANCE,
            "1 + 2",
            "1 + 3/5",
            "sin(𝜋/2)"
        ),
        gaussian(GaussianRationals.INSTANCE,
            "1 + 2",
            "1 + 3/5",
            "\"1 + 2i\" ⋅ 8i"
        ),
        complex(ComplexNumbers.INSTANCE,
            "1 + 2",
            "1 + 3/5",
            "sin(𝜋/2)",
            "exp(-i ⋅ 𝜋)",
            "\"2 + 3i\" ⋅ i"
        ),
        bigcomplex(BigComplexNumbers.INSTANCE,
            "1 + 2",
            "1 + 3/5",
            "\"1 + 2i\" ⋅ 8i"
        ),
        quaternions(Quaternions.of(RationalNumbers.INSTANCE),
            "1 + 2",
            "1 + 3/5",
            "\"1 + 2i + 3j + 4k\" ⋅ 8i"
        ),
        quaternions_bigdecimal(Quaternions.of(BigDecimalField.INSTANCE),
            "1 + 2",
            "1 + 3/5",
            "\"1 + 2i + 3j + 4k\" ⋅ 8i"
        ),
        integers(Integers.INSTANCE,
            "4 ⋅ 7",
            "9 - 3",
            "69!"
        ),
        modulo10(ModuloRing.of(10),
            "4 ⋅ 7",
            "9 - 3"
        ),
        modulo13(ModuloField.of(13),
            "10 ⋅ 7",
            "10 - 3",
            "12 ⋅ 6 / 4"
        ),
        natural(NaturalNumbers.INSTANCE,
            "10 ⋅ 7",
            "10 + 3",
            "12 ⋅ 6 + 0"
        ),
        even(EvenIntegers.INSTANCE,
            "10 ⋅ 8",
            "10 - 4"
        ),
        odd(OddIntegers.INSTANCE,
            "1 ⋅ 9",
            "13 ⋅ 5"
        ),
        squares(Squares.INSTANCE,
            "4 ⋅ 9"
        ),
        klein(KleinGroup.INSTANCE,
            "a * b * c * e",
            "a * b"
        ),
        quaterniongroup(QuaternionGroup.INSTANCE,
            "i * j",
            "j * i",
            "e * k * i"
        ),
        dihedral3(DihedralGroup.D3,
            "r1 * r2",
            "s0 * r1 * s0"
        ),
        dihedral4(DihedralGroup.of(4),
            "r1 * r2",
            "s0 * r1 * s0 * s3"
        ),
        padic5(PAdicNumbers.of(5),
            "1 / 3",
            "\"...4 \" + 1",
            "\"...0 12\" ⋅ 5",
            "1 / 50"
        ),
        padic13(PAdicNumbers.of(13),
            "1 / 3",
            "\"...c \" + 1",
            "\"...0 1a\" ⋅ 13",
            "1 / 26"
        ),
        polynomials(PolynomialRing.of(GaussianRationals.INSTANCE),
            "\"7·x + 15·x² + 2·x³ + 7·x⁵ + x⁶\" ⋅ \"15·x² + 2·x³\"",
            "\"x + 2x^2 + x^5\" + \"5 + 3/4x^2 - x^5\""
        );

        private final Magma<?> field;
        private final String[] examples;

        private final String[] binaryOperators;
        private final String[] unaryOperators;

        private final boolean finite;

        FieldInformation(Magma<?> field, String... examples) {
            this.field = field;
            this.finite = field.isFinite();
            this.examples = examples;

            this.binaryOperators = field.getSupportedOperators()
                .stream()
                .map(AlgebraicBinaryOperator::getSymbol)
                .toArray(String[]::new);

            this.unaryOperators = field.getSupportedUnaryOperators()
                .stream()
                .map(AlgebraicUnaryOperator::getSymbol)
                .toArray(String[]::new);

            log.fine(() -> "Created %s, operators: %s, unary: %s examples: %s, elements: %s".formatted(field,
                List.of(binaryOperators),
                List.of(unaryOperators),
                List.of(examples), List.of(elements())));
        }

        public String[] elements() {
            return elements(this.field);
        }

        public static String[] elements(Magma<?> field) {
            Set<String> elements = new LinkedHashSet<>(field.getConstants().keySet());
            if (field.getCardinality().isCountable() && field instanceof Streamable<?> streamable) {
                try {
                    streamable.stream().limit(100).map(Object::toString).forEach(elements::add);
                } catch (NotStreamable ignored) {
                }
            }
            return elements.toArray(new String[0]);
        }

        /**
         * The keys of an on-screen keypad for this structure.
         * <ul>
         *   <li>{@code element}: for finite structures all elements, otherwise digits, constants, imaginary units, the variable of polynomials,
         *   as far as the structure accepts them</li>
         *   <li>{@code overline}: if the structure accepts numbers with repeating digits, to overline the selected digits</li>
         *   <li>{@code binary}: the binary operators</li>
         *   <li>{@code unary}: the unary operators. {@link Key#insert()} is then a template, where {@link #SLOT} is to be replaced with the operand</li>
         * </ul>
         */
        public Key[] keys() {
            if (keys == null) {
                List<Key> result = new ArrayList<>();
                elementKeys(result);
                boolean hasMultiplication = field.getSupportedOperators().stream().anyMatch(op -> op.getSymbol().equals("⋅"));
                for (AlgebraicBinaryOperator op : field.getSupportedOperators()) {
                    if (hasMultiplication && op.getSymbol().equals("*")) {
                        // '*' is the generic group operation, which here is the same as '⋅'
                        continue;
                    }
                    result.add(new Key(op.getSymbol(), op.getSymbol(), "binary", title(op.name())));
                }
                for (AlgebraicUnaryOperator op : field.getSupportedUnaryOperators()) {
                    String template = inputTemplate(op);
                    if (template != null) {
                        result.add(new Key(op.stringify(SLOT), template, "unary", title(op.name())));
                    }
                }
                keys = result.toArray(new Key[0]);
            }
            return keys;
        }
        private Key[] keys;

        private void elementKeys(List<Key> result) {
            if (finite && field instanceof Streamable<?> streamable) {
                streamable.stream().limit(100).map(Object::toString).forEach(e ->
                    result.add(new Key(e, AST.asOperand(e), "element", null))
                );
                return;
            }
            for (int i = 0; i <= 9; i++) {
                result.add(new Key(String.valueOf(i), String.valueOf(i), "element", null));
            }
            if (accepts("1.5")) {
                result.add(new Key(".", ".", "element", "decimal point"));
            }
            if (accepts("0.3\u0305") || accepts("3\u0305")) {
                // repeating digits, like 0.3̅ (rational numbers) or 1̅3̅2 (p-adic numbers)
                result.add(new Key(TextUtils.overLine("x"), "\u0305", "overline", "overline: marks the selected digits as repeating (again to remove it)"));
            }
            Set<String> candidates = new LinkedHashSet<>();
            for (String constant : field.getConstants().keySet()) {
                // names like 'unity', 'zero', 'pi' are aliases, and not useful as keys
                if (!constant.matches("[a-z]{2,}")) {
                    candidates.add(constant);
                }
            }
            candidates.addAll(List.of("i", "j", "k"));
            for (String candidate : candidates) {
                if (accepts(candidate)) {
                    result.add(new Key(candidate, candidate, "element", null));
                }
            }
            if (field instanceof PolynomialRing<?> polynomialRing) {
                result.add(new Key(polynomialRing.getVariable(), "\"" + polynomialRing.getVariable() + "\"", "element", "the variable"));
            }
        }

        /**
         * Whether the given input is a valid expression for this structure (without logging, failure is normal here)
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        private boolean accepts(String input) {
            try {
                AST.parse(input, (AlgebraicStructure) field).eval();
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        private static String title(String name) {
            return name.toLowerCase().replace('_', ' ');
        }

        /**
         * The names of the settings that are relevant for this field (see calculator.js), e.g. {@code maximalPrecision}
         * only makes sense if the elements contain decimal numbers.
         */
        public String[] settings() {
            List<String> settings = new ArrayList<>();
            if (mayBeExpensive(field)) {
                settings.add("maximalDuration");
            }
            if (hasDecimals(field)) {
                settings.add("maximalPrecision");
            }
            if (field instanceof PAdicNumbers) {
                settings.add("padicNotation");
            }
            if (hasRationals(field)) {
                settings.add("rationalNotation");
            }
            return settings.toArray(new String[0]);
        }

        /**
         * Whether calculations in the given structure may take long. That is the case if its elements can become arbitrarily big (e.g. integers, rational numbers,
         * polynomials), but not if the structure is finite, or its elements are (built from) doubles.
         */
        static boolean mayBeExpensive(AlgebraicStructure<?> structure) {
            if (structure.isFinite() || structure instanceof RealField) {
                return false;
            }
            if (structure instanceof CompoundStructure<?> compound && compound.isFiniteDimensional()) {
                return mayBeExpensive(compound.getElementStructure());
            }
            return true;
        }

        /**
         * Where the repeating (overlined) digits are in numbers of this structure, so where they can be extended while typing:
         * <ul>
         *     <li>{@code trailing}: at the end, like in {@code 0.16̅} (rational numbers, and structures built from them)</li>
         *     <li>{@code leading}: at the start, like in {@code 1̅3̅2₅} (p-adic numbers)</li>
         * </ul>
         * @return {@code trailing}, {@code leading} or {@code null} if there are no repeating digits
         */
        public String repeatingDigits() {
            if (field instanceof PAdicNumbers) {
                return "leading";
            }
            if (hasRationals((AlgebraicStructure<?>) field)) {
                return "trailing";
            }
            return null;
        }

        /**
         * Whether elements of the given structure are (or are built from) rational numbers
         */
        static boolean hasRationals(AlgebraicStructure<?> structure) {
            if (structure instanceof RationalNumbers) {
                return true;
            }
            if (structure instanceof CompoundStructure<?> compound) {
                return hasRationals(compound.getElementStructure());
            }
            return false;
        }

        /**
         * Whether elements of the given structure are (or are built from) decimal numbers (which may be shown rounded)
         */
        static boolean hasDecimals(AlgebraicStructure<?> structure) {
            if (structure instanceof CompleteScalarField<?>) {
                return true;
            }
            if (structure instanceof CompoundStructure<?> compound) {
                return hasDecimals(compound.getElementStructure());
            }
            return false;
        }

        public String description() {
            return field.getClass().getSimpleName() + " " + field;
        }

        /**
         * @return the text of the {@link AlgebraicStructure#getDescription() description} of the structure, or {@code null}
         */
        public String help() {
            return field.getDescription().map(Description::text).orElse(null);
        }

        /**
         * @return where to read more about the structure (e.g. a wikipedia page), see {@link Description#links()}, as JSON
         */
        public String linksJson() {
            return Json.of(links());
        }

        List<Link> links() {
            return field.getDescription().map(Description::links).orElse(List.of());
        }
    }

    /**
     * In templates for unary operators, the place where the operand goes.
     */
    public static final String SLOT = "□";

    /**
     * A key on the on-screen keypad.
     * @param label  what is shown on the key
     * @param insert what is inserted in the expression (for unary operators a template containing {@link #SLOT})
     * @param type   'element', 'binary' or 'unary'
     * @param title  a description, or {@code null}
     */
    public record Key(String label, String insert, String type, String title) {
    }

    /**
     * How a unary operator can be entered in the infix notation, with {@link #SLOT} for the operand. Or {@code null} if it can't (or there is no point, like for the identity '+').
     */
    static String inputTemplate(AlgebraicUnaryOperator op) {
        String symbol = op.getSymbol();
        String x = TextUtils.PLACEHOLDER;
        if (symbol.matches("[a-z][a-z0-9]*")) {
            // function notation, like sqr(x), sin(x), inverse(x)
            return symbol + "(" + SLOT + ")";
        }
        if (symbol.equals("-")) {
            return "-(" + SLOT + ")";
        }
        if (symbol.equals("'")) {
            return SLOT + "'";
        }
        if (symbol.length() > 1 && symbol.startsWith(x)) {
            // postfix, like x!
            return SLOT + symbol.substring(x.length());
        }
        if (symbol.length() > 1 && symbol.endsWith(x)) {
            // prefix, like !x
            return symbol.substring(0, symbol.length() - x.length()) + SLOT;
        }
        return null;
    }

    @With
    private final F field;

    @With
    private final Configuration configuration;

    private final @Nullable Duration maximalDuration;

    /**
     * @return the maximal duration of a calculation, or {@code null} if there is no limit
     */
    public @Nullable Duration getMaximalDuration() {
        return maximalDuration;
    }

    /**
     * The maximal number of previous results that are remembered (see {@link #results})
     */
    static final int REMEMBERED_RESULTS = 100;

    /**
     * Results are shown rounded (see {@link #withMaximalPrecision(int)}). When such a shown result is used in a next
     * calculation, the actual value is used. This maps the shown strings of the most recent results to their values.
     */
    private final Map<String, E> results = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, E> eldest) {
            return size() > REMEMBERED_RESULTS;
        }
    });


    public E eval(String input) {
        return withTimeout(() -> doEval(input));
    }

    private E doEval(String input) {
        final String expression = input.strip();
        return ConfigurationService.withConfiguration(evalConfiguration(), () -> {
            try {
                log.fine(() -> "Evaluating expression in %s: %s. Binary: %s, Unary: %s".formatted(field, expression, field.getSupportedOperators(), field.getSupportedUnaryOperators()));
                if (field.getSupportedOperators().isEmpty()) {
                    log.log(Level.SEVERE, "Supported operators is empty for " + field);
                }
                // a literal that is exactly a previous result (as it was shown) is that result, with its full precision
                var parsedExpression = AST.parse(expression, field, (literal) -> Optional.ofNullable(results.get(literal.strip())));
                log.fine(() -> "Parsed expression: %s".formatted(parsedExpression));
                return parsedExpression.eval();
            } catch (Throwable ex) {
                log.log(Level.SEVERE, ex.getClass() + " " + ex.getMessage(), ex);
                throw ex;
            } finally {
                log.finer("Ready evaluation");
            }
        });
    }

    public String evalToString(String input) {
        // presenting the result is limited in time too, since that may be expensive as well (e.g. a huge integer)
        var evaluated = withTimeout(() -> {
            E result = doEval(input);
            return Map.entry(ConfigurationService.withConfiguration(formatConfiguration(), result::toString), result);
        });
        final String resultAsString = evaluated.getKey();
        results.put(resultAsString, evaluated.getValue());
        log.fine(() -> "Result: %s = %s".formatted(input.strip(), resultAsString));
        return resultAsString;
    }

    /**
     * Runs the calculation, and stops it if it takes longer than {@link #maximalDuration} (see {@link Utils#withMaximalDuration(Duration, java.util.function.Supplier)}).
     * The calculation is performed in the current thread, since in cheerpj threads are not preemptive.
     *
     * @throws CancellationException if it took too long
     */
    <T> T withTimeout(java.util.function.Supplier<T> calculation) {
        if (maximalDuration == null) {
            return calculation.get();
        }
        try {
            return Utils.withMaximalDuration(maximalDuration, calculation);
        } catch (CancellationException e) {
            throw new CancellationException("Calculation took longer than " + format(maximalDuration));
        }
    }

    /**
     * Formats a duration in seconds, in the same way as it can be given (see {@link #parseMaximalDuration(String)}), e.g. {@code 10s} or {@code 0.5s}
     */
    static String format(Duration duration) {
        return java.math.BigDecimal.valueOf(duration.toMillis(), 3).stripTrailingZeros().toPlainString() + "s";
    }

    /**
     * Evaluates, but never throws. Meant for the web app.
     * @param result  the result as a string, or {@code null} if evaluation failed
     * @param operand the result in a form that can be used as an operand in a next expression (see {@link AST#asOperand(String)}), or {@code null}
     * @param error   a message describing why evaluation failed, or {@code null}
     */
    public record Result(String input, String result, String operand, String error) {
    }

    public Result calculate(String input) {
        try {
            String result = evalToString(input);
            return new Result(input, result, AST.asOperand(result), null);
        } catch (RuntimeException e) {
            String message = e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage().strip();
            return new Result(input, null, null, message);
        }
    }
    //end::eval[]

    /**
     * How many calculators {@link #calculateJson} remembers, each with its previous results. Our choice: plenty for a
     * demo, while it can't fill the memory of the server.
     */
    static final int CALCULATORS = 1000;

    /**
     * The calculators of {@link #calculateJson}, by the session of the page, the structure and the settings: the least
     * recently used is forgotten first.
     */
    private static final Map<String, Calculator<?, ?>> calculators = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Calculator<?, ?>> eldest) {
            return size() > CALCULATORS;
        }
    });

    /**
     * All {@link FieldInformation structures} the calculator supports, with what the page shows of them, as JSON. Their
     * keys are left out, see {@link #keysJson}.
     *
     * @since 1.1
     */
    @GET
    @Path("fields")
    @Produces(MediaType.APPLICATION_JSON)
    public static String fieldsJson() {
        List<Map<String, Object>> fields = new ArrayList<>();
        for (FieldInformation fi : FieldInformation.values()) {
            fields.add(Json.fields(
                "name", fi.name(),
                "examples", List.of(fi.examples()),
                "elements", List.of(fi.elements()),
                "binaryOperators", List.of(fi.binaryOperators()),
                "finite", fi.finite(),
                "description", fi.description(),
                "help", fi.help(),
                "links", fi.links(),
                "settings", List.of(fi.settings()),
                "repeatingDigits", fi.repeatingDigits()
            ));
        }
        return Json.of(fields);
    }

    /**
     * The {@link FieldInformation#keys() keys} of the keypad of a structure, as JSON.
     *
     * @param field the name of one of the {@link FieldInformation}
     * @since 1.1
     */
    @GET
    @Path("keys")
    @Produces(MediaType.APPLICATION_JSON)
    public static String keysJson(@QueryParam("field") @DefaultValue("rational") String field) {
        List<Map<String, Object>> keys = new ArrayList<>();
        for (Key key : FieldInformation.valueOf(field).keys()) {
            keys.add(Json.fields("label", key.label(), "insert", key.insert(), "type", key.type(), "title", key.title()));
        }
        return Json.of(keys);
    }

    /**
     * {@link #calculate(String) Calculates}, and gives the {@link Result} as JSON. The calculator it uses is remembered
     * (see {@link #CALCULATORS}), so that a previous result is used with its full precision, like in the browser.
     *
     * @param session          something that is the same for all calculations of a page, and different for other pages, so that
     *                         they don't share previous results
     * @param field            the name of one of the {@link FieldInformation}
     * @param maximalPrecision see {@link #withMaximalPrecision(int)}, or empty for the default
     * @param maximalDuration  see {@link #withMaximalDurationText(String)}, or empty for the default
     * @param rationalNotation see {@link #withRationalNotation(String)}, or empty for the default
     * @param padicNotation    see {@link #withPAdicNotation(String)}, or empty for the default
     * @since 1.1
     */
    @GET
    @Path("calculate")
    @Produces(MediaType.APPLICATION_JSON)
    public static String calculateJson(
        @QueryParam("session") @DefaultValue("") String session,
        @QueryParam("field") @DefaultValue("rational") String field,
        @QueryParam("maximalPrecision") @DefaultValue("") String maximalPrecision,
        @QueryParam("maximalDuration") @DefaultValue("") String maximalDuration,
        @QueryParam("rationalNotation") @DefaultValue("") String rationalNotation,
        @QueryParam("padicNotation") @DefaultValue("") String padicNotation,
        @QueryParam("input") @DefaultValue("") String input) {
        String key = String.join("\n", session, field, maximalPrecision, maximalDuration, rationalNotation, padicNotation);
        Calculator<?, ?> calculator = calculators.get(key);
        if (calculator == null) {
            // not in computeIfAbsent: if a setting is wrong, it throws
            calculator = configured(FieldInformation.valueOf(field), maximalPrecision, maximalDuration, rationalNotation, padicNotation);
            calculators.put(key, calculator);
        }
        Result result;
        // it remembers its results
        synchronized (calculator) {
            result = calculator.calculate(input);
        }
        return Json.of(Json.fields("input", result.input(), "result", result.result(), "operand", result.operand(), "error", result.error()));
    }

    private static Calculator<?, ?> configured(FieldInformation field, String maximalPrecision, String maximalDuration, String rationalNotation, String padicNotation) {
        Calculator<?, ?> calculator = new Calculator<>(field);
        if (!maximalPrecision.isBlank()) {
            try {
                calculator = calculator.withMaximalPrecision(Integer.parseInt(maximalPrecision.strip()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Not a maximal precision: " + maximalPrecision);
            }
        }
        if (!maximalDuration.isBlank()) {
            calculator = calculator.withMaximalDurationText(maximalDuration);
        }
        if (!rationalNotation.isBlank()) {
            calculator = calculator.withRationalNotation(rationalNotation);
        }
        if (!padicNotation.isBlank()) {
            calculator = calculator.withPAdicNotation(padicNotation);
        }
        return calculator;
    }

    public static void main(String[] argv) {
        String arg = argv[0];
        String f = argv.length > 1 ? argv[1] : "rational";
        var calculator = new Calculator<>(FieldInformation.valueOf(f))
            .withConfiguration(ConfigurationService.getConfiguration());
        System.out.println(arg + " = " + calculator.eval(arg));
    }
}

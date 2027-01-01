package org.meeuw.math.demo;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.*;
import lombok.Getter;
import lombok.extern.java.Log;

import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.NonNull;
import org.meeuw.math.IntegerUtils;
import org.meeuw.math.abstractalgebra.Ring;
import org.meeuw.math.abstractalgebra.RingElement;
import org.meeuw.math.abstractalgebra.complex.GaussianRationals;
import org.meeuw.math.abstractalgebra.permutations.PermutationGroup;
import org.meeuw.math.abstractalgebra.quaternions.Quaternions;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumbers;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.exceptions.MathException;
import org.meeuw.math.exceptions.NotParsable;
import org.meeuw.math.operators.AlgebraicBinaryOperator;

import static org.meeuw.math.CollectionUtils.navigableSet;
import static org.meeuw.math.operators.BasicAlgebraicBinaryOperator.*;

/**
 * A tool to evaluate all possible expressions (of a certain number of rational numbers) (and check if it equals a certain value)
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And it is a REST service of a server ({@code mihxil-demo-server}), by its JAX-RS annotations, where
 * {@link #events} sends what it finds, and how far it is, while finding, as server-sent events. cheerpj has no JAX-RS,
 * so it ignores the annotations, which are only needed while compiling.
 */
@Log
@Path("expressionfinder")
public  class ExpressionFinder<E extends RingElement<E>> {

    /**
     * How often {@link #events} tells how far it is, at most. Our choice: often enough to see it going, without sending
     * many thousands of events.
     */
    static final Duration PROGRESS_INTERVAL = Duration.ofMillis(100);
    /**
     * Addition, subtraction, multiplication, division, and the power with an integer exponent.
     */
    private static final NavigableSet<AlgebraicBinaryOperator> OPERATORS = navigableSet(
        ADDITION,
        SUBTRACTION,
        MULTIPLICATION,
        DIVISION,
        POWER
    );

    /**
     * The largest exponent of a {@link #OPERATORS power}, so that something like {@code 9^(9^9)} is not calculated.
     * Our choice: large enough for anything that could be meant, while the results stay small enough to calculate
     * quickly.
     */
    static final int MAX_EXPONENT = 100;

    private final AtomicLong tries = new AtomicLong();
    private final AtomicLong considered = new AtomicLong();

    @Getter
    private final Ring<E> structure;

    public ExpressionFinder(Ring<E> structure) {
        this.structure = structure;
    }

    /**
     * A finder in the {@link RationalNumbers}, the structure {@link #algebraicStructureFor} chooses if nothing asks for
     * another. For JAX-RS, which makes an instance to call the {@link #events services} on, though they are static.
     *
     * @since 1.1
     */
    @SuppressWarnings("unchecked")
    public ExpressionFinder() {
        this((Ring<E>) RationalNumbers.INSTANCE);
    }

    native void callBack(long considered, long tried, long total, Expression<E> expression);

    native boolean cancelled();

    @SafeVarargs
    public final Stream<Expression<E>> stream(E... set) {
        PermutationGroup permutations = PermutationGroup.ofDegree(set.length);
        long streamSize = permutations.getCardinality().getValue().longValue() * AST.streamSize(set.length, OPERATORS.size()).longValue();

        long divisor = Arrays.stream(set)
            .collect(Collectors.groupingBy(
                Function.identity(),
                Collectors.counting()
            )).values().stream()
             .map(count -> IntegerUtils.factorial(count.intValue()))
            .reduce(1L, (a, b) -> a * b);
        long total = streamSize / divisor;

        return permutations.stream()
            .map(permutation -> permutation.permute(set))
            .map(List::of)
            .distinct()
            .flatMap(permuted ->
                AST.stream(
                    permuted,
                    OPERATORS,
                    ExpressionFinder::operation
                )
            )
            .peek((p) -> {
                if (cancelled()) {
                    throw new CancellationException("cancelled");
                }
            })
            .map( e -> e.canonize(structure))
            .peek(e -> {
                considered.incrementAndGet();
            })
            .distinct()
            .peek(e ->
                callBack(considered.get(), tries.incrementAndGet(), total, e)
            );
    }



    /**
     * The power is that with an integer exponent: the structures the finder calculates in have no other.
     */
    private static <E extends RingElement<E>> BinaryOperation<E> operation(AlgebraicBinaryOperator operator, Expression<E> left, Expression<E> right) {
        if (operator == POWER) {
            return new IntPowerOperation<>(left, right, MAX_EXPONENT);
        }
        return new BinaryOperation<>(operator, left, right);
    }

    @SafeVarargs
    public final Stream<EvaluatedExpression<E>> evaledStream(E... set) {
        log.fine(() -> "evaling" + List.of(set));
        return stream(set)
            .map(e -> {
                try {
                    log.fine(() -> "Evaling " +  e);
                    E evaled = e.eval();
                    return new EvaluatedExpression<>(e, evaled);
                } catch (MathException ex) {
                    return null;
                }
            })
            .filter(Objects::nonNull);
    }

    /**
     *
     */
    public Result find(String outcomeString, String inputStrings) {

        ParseResult<E> outcome = parseOutcome(outcomeString);
        ParseResult<E[]> input = parseInput(inputStrings);
        if (outcome.success() && input.success()) {
            Result result = find(outcome.result(), input.result());
            log.fine(() -> "found: " + result);
            return result;
        } else {
            throw new NotParsable(outcome.error() + "/" + input.error());
        }
    }


    public Result find(E outcome, E[] input) {
        AtomicLong matches = new AtomicLong();
        log.fine(() -> "Finding expressions of " + List.of(input) + " for " + outcome + " ( in field " + structure + ")");

        return new Result(
            evaledStream(input)
            .filter(e ->
                e.result().eq(outcome)
            ).peek(e -> matches.getAndIncrement())
                .map(e -> new Match(e.toString(), ExpressionFormatter.mathml(e.expression()))),
            tries, matches, structure
        );
    }


    public static <F extends RingElement<F>> ParseResult<F> parseOutcome(Ring<F> structure, String outcomeString) {
        log.fine(() -> "Parsing output " + outcomeString + " in field " + structure);

        String resultError = null;
        F result;
        try {
            result = structure.fromString(outcomeString);
        } catch (NotParsable pe) {
            result = null;
            resultError = pe.getMessage();
        }
        return new ParseResult<>(outcomeString, result, resultError);
    }
    public ParseResult<E> parseOutcome(String outcomeString) {
        return parseOutcome(this.structure, outcomeString);
    }

    public static <F extends RingElement<F>> ParseResult<F[]> parseInput(Ring<F> structure, String inputStrings) {
        log.fine(() -> "Parsing input " + inputStrings + " in field " + structure);

        String inputError = null;

        String[] input = inputStrings.split("\\s+");
        F[] set = structure.newArray(input.length);
        try {
            for (int i = 0; i < set.length; i++) {
                set[i] = structure.fromString(input[i]);
            }
        } catch (NotParsable pe) {
            inputError = pe.getMessage();
        }
        return new ParseResult<>(inputStrings, set, inputError);
    }
    public ParseResult<E[]> parseInput(String inputStrings) {
        return parseInput(this.structure, inputStrings);
    }


    public static Ring<?> algebraicStructureFor(String outcomeString, String input) {
        log.info(() -> "Determining algebraic structure for outcome " + outcomeString + " and input " + input);
        if (outcomeString.matches(".*[jk].*") || input.matches(".*[jk].*")) {
            return Quaternions.of(RationalNumbers.INSTANCE);
        } else if (outcomeString.contains("i") || input.contains("i")) {
            return GaussianRationals.INSTANCE;
        } else {
            return RationalNumbers.INSTANCE;
        }
    }

    /**
     * What happens while {@link #findWith finding}.
     *
     * @since 1.1
     */
    public interface Listener {

        /**
         * The algebraic structure that is calculated in, before starting.
         */
        default void field(String field) {
        }

        /**
         * After each expression that is evaluated: how many were considered, and evaluated (the others are the same
         * as one before), of how many.
         */
        default void progress(long considered, long tried, long total) {
        }

        /**
         * An expression that has the desired outcome.
         */
        void match(Match match);

        /**
         * Whether to stop. Then {@link #findWith} throws a {@link CancellationException}.
         */
        default boolean cancelled() {
            return false;
        }
    }

    /**
     * What {@link #findWith} found, in the end.
     *
     * @param field   the algebraic structure that was calculated in
     * @param matches how many expressions have the desired outcome
     * @param tries   how many expressions were evaluated
     * @since 1.1
     */
    public record Summary(String field, long matches, long tries) {
    }

    /**
     * Finds all expressions of the input with the given outcome, in the algebraic structure that {@link #algebraicStructureFor} chooses,
     * telling the listener about it on the way.
     *
     * @throws NotParsable           if the outcome or the input cannot be parsed
     * @throws CancellationException if the listener {@link Listener#cancelled() cancelled}
     * @since 1.1
     */
    public static Summary findWith(String outcome, String input, Listener listener) {
        return findWith(algebraicStructureFor(outcome, input), outcome, input, listener);
    }

    private static <F extends RingElement<F>> Summary findWith(Ring<F> field, String outcome, String input, Listener listener) {
        ExpressionFinder<F> finder = new ExpressionFinder<>(field) {
            @Override
            void callBack(long considered, long tried, long total, Expression<F> expression) {
                listener.progress(considered, tried, total);
            }

            @Override
            boolean cancelled() {
                return listener.cancelled();
            }
        };
        listener.field(field.toString());
        Result result = finder.find(outcome, input);
        result.stream().forEach(listener::match);
        return new Summary(field.toString(), result.matches().get(), result.tries().get());
    }

    /**
     * Why the outcome cannot be parsed, or empty if it can.
     *
     * @param input the input numbers too, as they matter for the algebraic structure to parse in
     * @since 1.1
     */
    @GET
    @Path("outcomeError")
    @Produces(MediaType.TEXT_PLAIN)
    public static String outcomeError(@QueryParam("outcome") @DefaultValue("") String outcome, @QueryParam("input") @DefaultValue("") String input) {
        return Objects.requireNonNullElse(parseOutcome(algebraicStructureFor(outcome, input), outcome).error(), "");
    }

    /**
     * Why the input numbers cannot be parsed, or empty if they can.
     *
     * @param outcome the outcome too, as it matters for the algebraic structure to parse in
     * @since 1.1
     */
    @GET
    @Path("inputError")
    @Produces(MediaType.TEXT_PLAIN)
    public static String inputError(@QueryParam("outcome") @DefaultValue("") String outcome, @QueryParam("input") @DefaultValue("") String input) {
        return Objects.requireNonNullElse(parseInput(algebraicStructureFor(outcome, input), input).error(), "");
    }

    /**
     * {@link #findWith Finds}, sending server-sent events while doing so: {@code field}, with the algebraic structure,
     * {@code progress} (at most every {@link #PROGRESS_INTERVAL}), with {@code considered/total (tried)}, {@code match}, with
     * each expression that has the outcome, and finally {@code done}, with the {@link Summary} as JSON, or {@code failure},
     * with why it could not. When the client closes the connection, finding stops.
     *
     * @since 1.1
     */
    @GET
    @Path("find")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public static void events(
        @QueryParam("outcome") @DefaultValue("") String outcome,
        @QueryParam("input") @DefaultValue("") String input,
        @Context SseEventSink sink,
        @Context Sse sse) {
        // not on the thread of the request, which would then be blocked until done
        Thread thread = new Thread(() -> sendEvents(outcome, input, sink, sse), "finder");
        thread.setDaemon(true);
        thread.start();
    }

    private static void sendEvents(String outcome, String input, SseEventSink sink, Sse sse) {
        AtomicBoolean gone = new AtomicBoolean();
        try (sink) {
            var listener = new Listener() {
                long next = 0;

                void send(String name, String data) {
                    sink.send(sse.newEvent(name, data)).whenComplete((r, t) -> {
                        if (t != null) {
                            gone.set(true);
                        }
                    });
                }

                @Override
                public void field(String field) {
                    send("field", field);
                }

                @Override
                public void progress(long considered, long tried, long total) {
                    long now = System.nanoTime();
                    if (now >= next) {
                        next = now + PROGRESS_INTERVAL.toNanos();
                        send("progress", considered + "/" + total + " (" + tried + ")");
                    }
                }

                @Override
                public void match(Match match) {
                    send("match", match.text());
                    send("mathml", match.mathml());
                }

                @Override
                public boolean cancelled() {
                    return gone.get() || sink.isClosed();
                }
            };
            try {
                Summary summary = findWith(outcome, input, listener);
                listener.send("done", Json.of(Json.fields("field", summary.field(), "matches", summary.matches(), "tries", summary.tries())));
            } catch (CancellationException ce) {
                log.fine(() -> "Cancelled finding " + outcome + " from " + input);
            } catch (IllegalArgumentException | MathException e) {
                listener.send("failure", e.getMessage());
            }
        } catch (IOException e) {
            log.fine(() -> "Could not close " + e.getMessage());
        }
    }

    /**
     * An expression with the desired outcome.
     *
     * @param text   as text, like {@code 8 / (3 - (8 / 3)) = 24}
     * @param mathml the expression, without the outcome, which is the same for all of them, as a MathML
     *               {@code <math>} element
     * @since 1.1
     */
    public record Match(String text, String mathml) {
        @Override
        public @NonNull String toString() {
            return text;
        }
    }

    public record Result(Stream<Match> stream, AtomicLong tries, AtomicLong matches, Ring<?> field) {
        /**
         * Calling stream().iterator() in cheerpj doesn't seem to work. I don't get it either.
         */
        public Iterator<Match> iterator() {
            return stream().iterator();
        }

        public List<Match> list() {
            return stream().toList();
        }
    }

    /**
     * The natives are meant to implement by CheerpJ
     * This is a dummy implementation for use in main.
     * @param <E>
     */
    static class Impl<E extends RingElement<E>> extends ExpressionFinder<E> {

        private final Level level;
        public Impl(Ring<E> structure, Level level) {
            super(structure);
            this.level = level;
        }

        @Override
        void callBack(long considered, long tried, long total, Expression<E> expression) {
            if (considered % 10000 == 0 || (considered < 10000 && considered % 100 == 0)) {
                log.log(level,"Considered %d / %d , tried %d : %s".formatted(considered, total, tried, expression));
            }
        }

        @Override
        boolean cancelled() {
            return false;
        }
    }

    public static void main(String[] integers) {
        if (integers.length < 3) {
            System.out.println();
            System.exit(1);
        }
        String resultString = integers[0];
        String inputStrings = String.join(" ", Arrays.copyOfRange(integers, 1, integers.length));

        Ring<?> field = algebraicStructureFor(resultString, inputStrings);

        long start = System.nanoTime();
        ExpressionFinder<?> finder = new Impl<>(field, Level.FINE);
        Result result = finder.find(resultString, inputStrings);
        result.stream().forEach(System.out::println);
        System.out.println("ready, found " + result.matches().get() + ", tried " + result.tries.get() + ", field " + result.field().toString() + ", took " + Duration.ofNanos(System.nanoTime() - start));
    }
}

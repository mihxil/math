package org.meeuw.math.abstractalgebra.bool;

import java.util.NavigableSet;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;

import org.meeuw.math.*;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.operators.*;
import org.meeuw.math.text.JavadocLinks;

import static org.meeuw.configuration.ReflectionUtils.getDeclaredBinaryMethod;
import static org.meeuw.configuration.ReflectionUtils.getDeclaredMethod;

/**
 * The booleans form a Boolean ring.
 * @since 0.20
 * @see <a href="https://en.wikipedia.org/wiki/Boolean_ring">Wikipedia: Boolean ring</a>
 */
@Singleton
@Example(AbelianRing.class)
public class BooleanRing implements AbelianRing<BooleanElement>, Streamable<BooleanElement> {


    public static final BooleanRing INSTANCE = new BooleanRing();

    @Override
    public Optional<Description> getDescription() {
        return Optional.of(Description.of(
            "A Boolean ring is a ring in which every element is idempotent (x·x = x), such as the truth values with ∧ as multiplication and ⊕ as addition",
            JavadocLinks.of(BooleanRing.class)));
    }

    SimpleAlgebraicBinaryOperator AND = new SimpleAlgebraicBinaryOperator(
        getDeclaredBinaryMethod(BooleanElement.class, "and"),
        "∧",
        2,
        "conjunction"
    );

    SimpleAlgebraicBinaryOperator XOR = new SimpleAlgebraicBinaryOperator(
        getDeclaredBinaryMethod(BooleanElement.class, "xor"),
        "⊕",
        2,
        "exclusive disjunction"
    );

    SimpleAlgebraicBinaryOperator OR = new SimpleAlgebraicBinaryOperator(
        getDeclaredBinaryMethod(BooleanElement.class, "or"),
        "∨",
        2,
        "disjunction"
    );

    AlgebraicUnaryOperator NOT = new SimpleAlgebraicUnaryOperator(
        getDeclaredMethod(BooleanElement.class, "not"),
        "¬",
        "negation"
    );


    private BooleanRing()  {
    }

    @Override
    public NavigableSet<AlgebraicBinaryOperator> getSupportedOperators() {
        return CollectionUtils.navigableSet(AbelianRing.super.getSupportedOperators(), AND, OR, XOR);
    }

    @Override
    public Cardinality getCardinality() {
        return Cardinality.of(BooleanElement.values().length);
    }

    @Override
    public Class<BooleanElement> getElementClass() {
        return BooleanElement.class;
    }
    /**
     * {@inheritDoc}
     * <p>
     * For booleans: A AND true == A hence multiplicative identify = true
     */
    @Override
    public BooleanElement one() {
        return BooleanElement.TRUE;
    }
    /**
     * {@inheritDoc}
     * <p>
     * A ^ false == A => additive identify = false
     */
    @Override
    public BooleanElement zero() {
        return BooleanElement.FALSE;
    }

    @Override
    public Stream<BooleanElement> stream() {
        return Stream.of(BooleanElement.values());
    }

    @Override
    public BooleanElement nextRandom(Random random) {
        return random.nextBoolean() ? BooleanElement.TRUE : BooleanElement.FALSE;
    }

    public BooleanElement conjunction(BooleanElement a, BooleanElement b) {
        return a.and(b);
    }

    public BooleanElement exclusiveDisjunction(BooleanElement a, BooleanElement b) {
        return a.xor(b);
    }

    @Override
    public String toString() {
        return "R";
    }
}

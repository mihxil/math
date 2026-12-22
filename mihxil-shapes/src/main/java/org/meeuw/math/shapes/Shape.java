package org.meeuw.math.shapes;

import java.util.stream.Stream;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.uncertainnumbers.CompareConfiguration;
import org.meeuw.math.uncertainnumbers.Uncertain;
import org.meeuw.math.validation.NotZero;

/**
 * A shape. Like elements, shapes implement {@link Object#equals(Object)} with {@link #strictlyEquals(Object)} if
 * {@link CompareConfiguration#isEqualsIsStrict()}, and with {@link #eq(Shape)} otherwise. See
 * {@link #equals(Shape, Object)}.
 *
 * @param <E> Type of the coordinates
 * @param <C> Completion of that type
 * @param <SELF> Type of the shape itself
 * @param <CSELF> Type of the completed shape itself
 */
public interface Shape<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    SELF extends Shape<E, C, SELF, CSELF>,
    CSELF extends Shape<C, C, CSELF, CSELF>>  extends Uncertain {

    /**
     * A completion of the shape itself.
     */
    CSELF complete();

    ScalarField<E, C> field();

    boolean eq(SELF other);

    /**
     * The implementation of {@link Object#equals(Object)} for shapes: like for elements, it is
     * {@link #strictlyEquals(Object)} if {@link CompareConfiguration#isEqualsIsStrict()}, and {@link #eq(Shape)}
     * otherwise. Shapes of different classes, or on different fields, are never equal.
     *
     * @param shape the shape to compare
     * @param other the object to compare it with
     * @return whether they are equal
     * @since 1.1
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean equals(Shape<?, ?, ?, ?> shape, Object other) {
        if (shape == other) {
            return true;
        }
        if (other == null || shape.getClass() != other.getClass()) {
            return false;
        }
        if (ConfigurationService.getConfigurationAspect(CompareConfiguration.class).isEqualsIsStrict()) {
            return shape.strictlyEquals(other);
        }
        Shape otherShape = (Shape) other;
        if (!shape.field().equals(otherShape.field())) {
            return false;
        }
        return ((Shape) shape).eq(otherShape);
    }

    SELF times(E multiplier);

    default SELF dividedBy(@NotZero E divisor) {
        return times(divisor.inverse());
    }

    SELF dividedBy(@NotZero long divisor);


    default CSELF timesc(C multiplier) {
        return complete().times(multiplier);
    }


    SELF times(long multiplier);

    SELF times(double multiplier);

    @Override
    default boolean isExact() {
        return ! field().elementsAreUncertain();
    }

    default Stream<Info> info() {
        return Stream.empty();
    }

    String parametersString();

}

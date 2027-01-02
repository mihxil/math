package org.meeuw.math.shapes;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Formula;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.text.JavadocLinks;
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

    /**
     * What kind of shape this is: its name, and links to more about it. The links are those of the Javadoc of its
     * class (see {@link JavadocLinks}).
     *
     * @since 1.1
     */
    default Description getDescription() {
        return Description.of(name(getClass().getSimpleName()), JavadocLinks.of(getClass()));
    }

    /**
     * The words of a name in camel case ({@code RegularPolygon}) or in capitals ({@code REGULAR_POLYGON}), as a name
     * in a sentence: {@code Regular polygon}.
     *
     * @since 1.1
     */
    static String name(String name) {
        String words = name.contains("_") || name.equals(name.toUpperCase(Locale.ROOT)) ?
            name.replace('_', ' ') :
            name.replaceAll("(?<=[a-z])(?=[A-Z])", " ");
        String lower = words.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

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

    /**
     * The {@link Formula formula} of a method of the shape, like {@code volume}: by default as it is annotated on the
     * method itself.
     *
     * @param method the name of the method
     * @since 1.1
     */
    default Optional<Formulas.Known> formula(String method) {
        return Formulas.of(getClass(), method);
    }

    String parametersString();

    /**
     * Whether {@code a} is less than {@code b}, or may be, if they are uncertain and equal within their uncertainty. To
     * reject only shapes that certainly cannot exist, e.g. a torus of which the minor radius is not smaller than the
     * major one.
     *
     * @since 1.1
     */
    static <E extends ScalarFieldElement<E, ?>> boolean mayBeLess(E a, E b) {
        int compare = a.compareTo(b);
        return compare < 0 || (compare == 0 && !(exact(a) && exact(b)));
    }

    private static boolean exact(Object value) {
        return !(value instanceof Uncertain uncertain) || uncertain.isExact();
    }

}

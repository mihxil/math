package org.meeuw.math.text.configuration;

import lombok.*;

import java.util.List;

import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.numbers.Scalar;

/**
 * In which unit angles are written: like {@link #string(ScalarFieldElement)} does, and the {@code toString()} of the
 * angles of {@code mihxil-shapes}, and so of the shapes that are turned by one (e.g. {@code Ellipse{..., angle: 30°}}).
 * By default in {@link Unit#RADIANS radians}. Set it like any other {@link ConfigurationAspect}, e.g. for a piece of
 * code:
 * <pre>{@code
 * try (var reset = ConfigurationService.setConfiguration(b -> b
 *     .configure(AngleConfiguration.class, c -> c.withUnit(AngleConfiguration.Unit.DEGREES)))) {
 *     ...
 * }
 * }</pre>
 * In tests {@code @WithNumberConfiguration} sets it, to degrees by default.
 */
@lombok.Builder
@ToString
@EqualsAndHashCode
public class AngleConfiguration implements ConfigurationAspect {

    /**
     * The unit angles are written in.
     */
    @lombok.Builder.Default
    @With
    @Getter
    public final Unit unit = Unit.RADIANS;


    public AngleConfiguration(Unit unit) {
        this.unit = unit;
    }

    public AngleConfiguration() {
        this( Unit.RADIANS);
    }

    @Override
    public List<Class<?>> associatedWith() {
        return List.of(Scalar.class);
    }

    /**
     * Angles are written in degrees here, like they are chosen: e.g. how far a figure is turned, in its info.
     */
    public static ConfigurationService.Reset inDegrees() {
        return ConfigurationService.setConfiguration(b -> b.configure(AngleConfiguration.class, c -> c.withUnit(AngleConfiguration.Unit.DEGREES)));
    }


    /**
     * The units angles can be written in.
     */
    public enum Unit {
        /**
         * As a bare number: the length of the arc of a circle with radius 1. A whole turn is {@code 2π}.
         */
        RADIANS,
        /**
         * With {@code °}. A whole turn is 360°.
         */
        DEGREES,
        /**
         * As parts of a whole turn, with {@code turns}.
         */
        TURNS,
        /**
         * In gradians, with their international standard symbol {@code gon}. A whole turn is 400 gon, a right angle
         * 100 gon.
         *
         * @see <a href="https://en.wikipedia.org/wiki/Gradian">Wikipedia: Gradian</a>
         * @since 1.1
         */
        GRADIANS
    }

    /**
     * Writes an angle in the {@link #getUnit() unit} of the current configuration.
     *
     * @param radians the angle, in radians
     * @return the angle as a string, e.g. {@code 30°}, {@code 0.0833 turns} or {@code 33.3 gon}
     */
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> String string(ScalarFieldElement<E, C> radians){
        return switch (ConfigurationService.getConfigurationAspect(AngleConfiguration.class).getUnit()) {
            case RADIANS -> "" + radians;
            case TURNS -> radians.complete().dividedBy(radians.getStructure().pi()).dividedBy(2) + " turns";
            case DEGREES -> radians.times(180L).complete().dividedBy(radians.getStructure().pi()) + "°";
            case GRADIANS -> radians.times(200L).complete().dividedBy(radians.getStructure().pi()) + " gon";
        };
    }


}

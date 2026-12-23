package org.meeuw.math.shapes;

import java.util.Optional;
import java.util.function.Supplier;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.exceptions.FieldIncompleteException;

public record Info(Key key, Supplier<Object> description) {

    public String descriptionString() {
        try {
            return String.valueOf(description.get());
        } catch (FieldIncompleteException e) {
            return e.getMessage();
        }
    }

    public enum Key {
        AREA("area", "area"),
        PERIMETER("perimeter", "perimeter"),
        CIRCUMSCRIBED_RECTANGLE("⬚"),
        CIRCUMSCRIBED_CIRCLE("◌"),
        RADIUS("radius"),
        RADIUSX("radiusx"),
        RADIUSY("radiusy"),
        DIAMETER("diameter", "diameter"),
        EDGES("# edges"),
        VERTICES("# vertices"),
        FACES("# faces"),
        ANGLE("angle"),
        LINEAR_ECCENTRICITY("linear eccentricity", "linearEccentricity"),
        ECCENTRICITY("eccentricity", "eccentricity"),
        /**
         * @since 1.1
         */
        VOLUME("volume", "volume"),
        /**
         * @since 1.1
         */
        SURFACE_AREA("surface area", "surfaceArea"),
        ;

        private final String name;
        private final @Nullable String method;

        Key(String name) {
            this(name, null);
        }

        Key(String name, @Nullable String method) {
            this.name = name;
            this.method = method;
        }

        /**
         * The name of the method of the shape that calculates this, which may have a {@link org.meeuw.math.Formula
         * formula}.
         *
         * @since 1.1
         */
        public Optional<String> method() {
            return Optional.ofNullable(method);
        }

        @Override
        public String toString() {
            return name;
        }
    }

}

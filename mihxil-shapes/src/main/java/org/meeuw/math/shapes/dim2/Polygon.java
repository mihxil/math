package org.meeuw.math.shapes.dim2;

import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim2.Rotation2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Info;

/**
 *
 * @param <E> The type to define this polygon.
 * @param <C> The completion of the field of <E>
 */
public interface Polygon<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends Figure<E, C> {

    int numberOfEdges();

    default int numberOfVertices() {
        return numberOfEdges();
    }

    @Override
    default Stream<Info> info() {
        return Stream.concat(
            Figure.super.info(),
            Stream.of(
                new Info(Info.Key.EDGES, this::numberOfEdges),
                new Info(Info.Key.VERTICES, this::numberOfVertices)
            )
        );
    }


    Stream<FieldVector2<C, C>> vertices();

    /**
     * {@inheritDoc}
     * <p>
     * By default, the smallest circle around its {@link #vertices()}, see {@link Circle#around(Stream)}. It goes through
     * two or three of them, but not necessarily through all of them, like a circumscribed circle in the narrow sense,
     * which only some polygons have.
     */
    @Override
    default LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return Circle.around(vertices());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The default implementation of a polygon is based on {@link #vertices()}, turned, and just finding the minimum and
     * maximum x and y coordinates of those.
     */
    @Override
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {
        if (angle.isZero()) {
            return Rectangle.around(vertices());
        }
        Rotation2<C> rotation = angle.rotation(field().completedField());
        return Rectangle.around(vertices().map(rotation));
    }

}

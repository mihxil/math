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
     * By default, the circle around the center of its {@link #circumscribedRectangle()}, through the vertex furthest
     * from it: not necessarily the smallest circle around it.
     */
    @Override
    default LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        FieldVector2<C, C> center = circumscribedRectangle().location();
        C radius = vertices()
            .map(v -> v.minus(center).abs())
            .reduce((a, b) -> a.compareTo(b) >= 0 ? a : b)
            .orElseThrow();
        return new LocatedFigure<>(new Circle<>(radius), center);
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

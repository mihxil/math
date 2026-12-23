package org.meeuw.math.shapes.dim2;

import java.util.Iterator;
import java.util.stream.Stream;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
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
     * The default implementation of a polygon is based on {@link #vertices()}, and just finding the minimum and maximum x and y coordinates of those.
     */
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle() {
        ScalarField<E, C> field = field();
        Iterator<FieldVector2<C, C>> vertices = vertices().iterator();
        FieldVector2<C, C> first = vertices.next();
        C minX  = first.getX();
        C maxX  = first.getX();
        C minY  = first.getY();
        C maxY  = first.getY();
        while(vertices.hasNext()) {
            FieldVector2<C, C> v = vertices.next();
            C x = v.getX();
            C y = v.getY();
            if (x.compareTo(minX) < 0) {
                minX = x;
            } else if (x.compareTo(maxX) > 0) {
                maxX = x;
            }
            if (y.compareTo(minY) < 0) {
                minY = y;
            } else if (y.compareTo(maxY) > 0) {
                maxY = y;
            }
        }
        C centerX = minX.plus(maxX).dividedBy(2);
        C centerY = minY.plus(maxY).dividedBy(2);
        FieldVector2<C, C> center = FieldVector2.of(centerX, centerY);
        return new LocatedFigure<>(new Rectangle<>(
            maxX.minus(minX),
            maxY.minus(minY)),
            center
        );
    }

}

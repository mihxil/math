package org.meeuw.math.shapes.dim2;

import java.util.List;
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
     * From the {@link #vertices()}: {@code Cx = Σ (xᵢ + xᵢ₊₁)(xᵢ yᵢ₊₁ − xᵢ₊₁ yᵢ) / 6A}, and likewise for {@code y}, with
     * {@code A} the signed area. That is not the average of the vertices, unless it is a triangle. For a polygon that
     * doesn't cross itself. If it has no area, like one of 2 vertices, the average of the vertices.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Centroid#Of_a_polygon">Wikipedia: Centroid, Of a polygon</a>
     * @since 1.1
     */
    @Override
    default FieldVector2<C, C> centroid() {
        List<FieldVector2<C, C>> v = vertices().toList();
        C crosses = null;
        C x = null;
        C y = null;
        for (int i = 0; i < v.size(); i++) {
            FieldVector2<C, C> p = v.get(i);
            FieldVector2<C, C> q = v.get((i + 1) % v.size());
            C cross = p.getX().times(q.getY()).minus(q.getX().times(p.getY()));
            C dx = p.getX().plus(q.getX()).times(cross);
            C dy = p.getY().plus(q.getY()).times(cross);
            crosses = crosses == null ? cross : crosses.plus(cross);
            x = x == null ? dx : x.plus(dx);
            y = y == null ? dy : y.plus(dy);
        }
        if (crosses.isZero()) {
            C n = crosses.getStructure().one().times(v.size());
            FieldVector2<C, C> sum = v.stream().reduce(FieldVector2::plus).orElseThrow();
            return FieldVector2.of(sum.getX().dividedBy(n), sum.getY().dividedBy(n));
        }
        // 6A is 3 times the sum of the crosses
        C sixA = crosses.times(3);
        return FieldVector2.of(x.dividedBy(sixA), y.dividedBy(sixA));
    }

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
     * The vertices on it.
     */
    @Override
    default Stream<FieldVector2<C, C>> circumscribedCircleTouches() {
        return Touching.onCircle(circumscribedCircle(), vertices());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Its outermost vertices, turned.
     */
    @Override
    default List<FieldVector2<C, C>> circumscribedRectangleTouches(Angle angle) {
        if (angle.isZero()) {
            return Touching.onSides(vertices());
        }
        Rotation2<C> rotation = angle.rotation(field().completedField());
        return Touching.onSides(vertices().map(rotation));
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

package org.meeuw.math.shapes.dim2;

import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.shapes.*;

/**
 * A 2 dimensional {@link Shape}
 * @param <E> type of the {@link ScalarFieldElement} used for the coordinates
 * @param <C> completion of that type (needed for trigonometry)
 */
public interface Figure<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends Shape<E, C, Figure<E, C>, Figure<C, C>> {

    C perimeter();

    C area();

    @Override
    default Stream<Info> info() {
        return Stream.of(
            new Info(Info.Key.AREA, Suppliers.wrap(this::area)),
            new Info(Info.Key.PERIMETER, Suppliers.wrap(this::perimeter)),
            new Info(Info.Key.CIRCUMSCRIBED_RECTANGLE, Suppliers.wrap(() -> circumscribedRectangle().shape().parametersString())),
            new Info(Info.Key.CIRCUMSCRIBED_CIRCLE, Suppliers.wrap(() -> circumscribedCircle().shape().parametersString()))
        );
    }

    /**
     * Returns a {@link LocatedFigure located} rectangle, with its sides parallel to the axes, that precisely contains
     * this figure, located relative to the figure's own origin.
     *
     * @see #circumscribedRectangle(Angle)
     */
    default LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle() {
        return circumscribedRectangle(Angle.ZERO);
    }

    /**
     * Returns a {@link LocatedFigure located} rectangle, with its sides parallel to the axes, that precisely contains
     * this figure when it is turned by the given angle around its own origin. The figure itself has no orientation:
     * that is part of where it is placed, see {@link LocatedFigure#circumscribedRectangle()}.
     *
     * @param angle how far the figure is turned
     * @since 1.1
     */
    LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle);

    /**
     * Returns the smallest {@link LocatedFigure located} circle that contains this shape, located relative to the
     * figure's own origin. It touches the shape, in at least two points. That is not necessarily the circumscribed
     * circle in the narrow sense, through all vertices, which only some polygons have, and which is larger for e.g. an
     * obtuse triangle.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Smallest-circle_problem">Wikipedia: Smallest-circle problem</a>
     */
    LocatedFigure<C, C, Circle<C, C>> circumscribedCircle();

    /**
     * This figure, at the origin, turned by the given angle. A figure has no orientation itself any more: how it is turned
     * is part of where it is placed.
     *
     * @param angle how far the figure is turned
     * @deprecated For the rectangle around a turned figure, use {@link #circumscribedRectangle(Angle)}; to place a
     * turned figure, use {@link LocatedFigure#atOrigin(Figure, Angle)}.
     */
    @Deprecated(since = "1.1")
    default LocatedFigure<E, C, Figure<E, C>> rotate(Angle angle) {
        return LocatedFigure.atOrigin(this, angle);
    }



    /**
     * TODO?
     * @return
     */
    @Override
    default String toStringWithUncertainty() {
        return toString();
    }


}

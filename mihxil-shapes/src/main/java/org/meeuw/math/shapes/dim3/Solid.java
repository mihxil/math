package org.meeuw.math.shapes.dim3;

import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Shape;

/**
 * A 3 dimensional {@link Shape}
 * @param <F> Type of the coordinates
 * @param <C> Completion of that type

 */
public interface Solid<
    F extends ScalarFieldElement<F, C>,
    C extends CompleteScalarFieldElement<C>>  extends Shape<F, C, Solid<F, C>, Solid<C, C>> {

    /**
     * @return volume of the solid. If calculation doesn't involve things like pi, there may also be a method {@code F exactVolume()}
     */
    C volume();

    /**
     * @return surface area of the solid. If calculation doesn't involve things like pi, there may also be a method {@code F exactSurfaceArea()}
     */
    C surfaceArea();

    /**
     * The {@link #volume()} and the {@link #surfaceArea()}.
     * @since 1.1
     */
    @Override
    default Stream<Info> info() {
        return Stream.of(
            new Info(Info.Key.VOLUME, Suppliers.wrap(this::volume)),
            new Info(Info.Key.SURFACE_AREA, Suppliers.wrap(this::surfaceArea)),
            new Info(Info.Key.CIRCUMSCRIBED_CUBOID, Suppliers.wrap(() -> circumscribedCuboid().shape().parametersString())),
            new Info(Info.Key.CIRCUMSCRIBED_SPHERE, Suppliers.wrap(() -> circumscribedSphere().shape().parametersString()))
        );
    }

    /**
     * Returns the number of holes in this solid. For example, a torus has 1 hole, a sphere has 0 holes.
     */
    default int holes() {
        return 0;
    }


    @Override
    boolean eq(Solid<F, C> other);

    /**
     * The smallest sphere that contains the solid, located relative to the solid's own origin. For a polyhedron of
     * which all vertices lie on a sphere around its center, it goes through all of them. For some solids (see
     * {@link ConvexPolyhedron#circumscribedSphere()}) it is a sphere that contains it, but not necessarily the smallest.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Circumscribed_sphere">Wikipedia: Circumscribed sphere</a>
     * @since 1.1
     */
    LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere();

    /**
     * The smallest rectangular cuboid with its faces parallel to the axes that contains the solid, located relative to
     * the solid's own origin. Like {@link org.meeuw.math.shapes.dim2.Figure#circumscribedRectangle()} in the plane.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Minimum_bounding_box">Wikipedia: Minimum bounding box</a>
     * @see #circumscribedCuboid(Rotation)
     * @since 1.1
     */
    default LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid() {
        return circumscribedCuboid(RotationGroup.of(field().completedField()).one());
    }

    /**
     * The smallest rectangular cuboid with its faces parallel to the axes that contains the solid when it is turned by
     * the given rotation around its own origin, located relative to that origin. The solid itself has no orientation:
     * that is part of where it is placed, see {@link LocatedSolid#circumscribedCuboid()}.
     *
     * @param orientation how the solid is turned
     * @since 1.1
     */
    LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation);
}

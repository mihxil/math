package org.meeuw.math.shapes.dim3;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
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
     * The smallest sphere that contains the solid, located relative to the solid's own origin. It touches the solid,
     * in at least two points. For a polyhedron of which all vertices lie on a sphere around its center, it goes through
     * all of them, like a circumscribed sphere in the narrow sense.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Bounding_sphere">Wikipedia: Bounding sphere</a>
     * @since 1.1
     */
    LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere();

    /**
     * The centroid, or center of gravity, of the solid: the average of its points, relative to its own origin. A solid
     * of uniform density balances on it, and turns around it when it is free.
     * <p>
     * By default the origin, which is right for solids that are symmetric around it, like a sphere or a cylinder.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Centroid">Wikipedia: Centroid</a>
     * @since 1.1
     */
    default FieldVector3<C, C> centroid() {
        return FieldVector3.origin(field().completedField());
    }

    /**
     * Where it touches its {@link #circumscribedSphere() circumscribed sphere}, relative to its own origin. Where it
     * touches it along a circle, like a cylinder, see {@link #circumscribedSphereTouchingCircles()}. None if it touches
     * it all over, like a sphere, or if that is not known.
     *
     * @since 1.1
     */
    default Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        return Stream.empty();
    }

    /**
     * The circles along which it touches its {@link #circumscribedSphere() circumscribed sphere}, relative to its own
     * origin, like the rims of a {@link Cylinder}. Besides the points of {@link #circumscribedSphereTouches()}. None if
     * it touches it in points only, or all over, like a sphere, or if that is not known.
     *
     * @since 1.1
     */
    default Stream<CircleInSpace<C>> circumscribedSphereTouchingCircles() {
        return Stream.empty();
    }

    /**
     * Where it touches its {@link #circumscribedCuboid(Rotation) circumscribed cuboid}, turned by the given rotation: a
     * point on each face of it, those of the smallest and largest {@code x}, {@code y} and {@code z}, relative to its own
     * origin. Where it touches a face along an edge or a face, the middle of that. None if that is not known.
     *
     * @since 1.1
     */
    default List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        return List.of();
    }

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

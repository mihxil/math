package org.meeuw.math.shapes.dim3;

import jakarta.validation.constraints.Min;
import lombok.Getter;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * Represents a cuboid  defined by its width and height and depth, both of which must be non-negative scalars.
 * This class provides methods to perform various geometric calculations such as rotation, area, perimeter,
 * diagonal length, and aspect ratio.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Rectangular_cuboid">Wikipedia: Rectangular cuboid</a>
 * @since 0.15
 */
@Getter
public class RectangularCuboid<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> implements Polyhedron<F, C> {

    @Symbol("w")
    private final F width;
    @Symbol("h")
    private final F height;
    @Symbol("d")
    private final F depth;

    /**
     *  @param width  the width of the rectangle, must be non-negative
     *  @param height the height of the rectangle, must be non-negative
     */
    public RectangularCuboid(@Min(0) F width, @Min(0) F height, @Min(0) F depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    public static RectangularCuboid<RationalNumber, BigDecimalElement> of(int i, int i1, int i2) {
        return new RectangularCuboid<>(RationalNumber.of(i), RationalNumber.of(i1), RationalNumber.of(i2));
    }

    public F width() {
        return width;
    }

    public F height() {
        return height;
    }

    public F depth() {
        return depth;
    }

    public FieldVector3<F, C> asVector() {
        return new FieldVector3<>(width, height, depth);
    }

    @Formula("w * h * d")
    @Override
    public C volume() {
        return exactVolume().complete();
    }

    @Formula("w * h * d")
    public F exactVolume() {
        return  width.times(height).times(depth);
    }

    @Formula("2 * (w * h + w * d + h * d)")
    @Override
    public C surfaceArea() {
        return exactSurfaceArea().complete();
    }

    @Formula("2 * (w * h + w * d + h * d)")
    public F exactSurfaceArea() {
        return width.times(height).times(2)
            .plus(width.times(depth).times(2))
            .plus(height.times(depth).times(2))
            ;
    }

    /**
     * The vertices, with the cuboid centered at the origin. Vertex {@code i} has a positive x if bit 0 of {@code i} is
     * set, a positive y if bit 1 is, and a positive z if bit 2 is.
     * @since 1.1
     */
    public Stream<FieldVector3<F, C>> exactVertices() {
        F halfWidth = width.dividedBy(2);
        F halfHeight = height.dividedBy(2);
        F halfDepth = depth.dividedBy(2);
        return IntStream.range(0, 8).mapToObj(i -> FieldVector3.of(
            (i & 1) == 0 ? halfWidth.negation() : halfWidth,
            (i & 2) == 0 ? halfHeight.negation() : halfHeight,
            (i & 4) == 0 ? halfDepth.negation() : halfDepth
        ));
    }

    /**
     * The edges between the {@link #exactVertices()}: those that differ in one coordinate only.
     * @since 1.1
     */
    public Stream<Edge<F, C>> exactEdges() {
        List<FieldVector3<F, C>> vertices = exactVertices().toList();
        return IntStream.range(0, 8).boxed()
            .flatMap(i -> IntStream.of(1, 2, 4)
                .filter(bit -> (i & bit) == 0)
                .mapToObj(bit -> new Edge<>(vertices.get(i), vertices.get(i | bit))));
    }

    @Override
    public Stream<FieldVector3<C, C>> vertices() {
        return exactVertices().map(FieldVector3::complete);
    }

    @Override
    public Stream<Edge<C, C>> edges() {
        return exactEdges().map(Edge::complete);
    }

    @Override
    public int numberOfVertices() {
        return 8;
    }

    @Override
    public int numberOfEdges() {
        return 12;
    }

    @Override
    public int numberOfFaces() {
        return 6;
    }


    @Override
    public  RectangularCuboid<C, C> complete() {
        return new RectangularCuboid<>(width.complete(), height.complete(), depth.complete());
    }

    @Override
    public ScalarField<F, C> field() {
        return width.getStructure();
    }

    @Override
    public boolean eq(Solid<F, C> other) {
        if (!(other instanceof RectangularCuboid)) {
            return false;
        }
        RectangularCuboid<F, C> o = (RectangularCuboid<F, C>) other;
        return width.eq(o.width) && height.eq(o.height) && depth.eq(o.depth);
    }

    /**
     * See {@link Shape#equals(Shape, Object)}.
     */
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return width.hashCode() + 31 * height.hashCode() + 13 * depth.hashCode();
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, RectangularCuboid::width, RectangularCuboid::height, RectangularCuboid::depth);
    }

    @Override
    public RectangularCuboid<F, C> times(F multiplier) {
        return new RectangularCuboid<>(width.times(multiplier), height.times(multiplier), depth.times(multiplier));
    }

    @Override
    public RectangularCuboid<F, C> dividedBy(@NotZero long divisor) {
        return new RectangularCuboid<>(width.dividedBy(divisor), height.dividedBy(divisor), depth.dividedBy(divisor));
    }


    @Override
    public RectangularCuboid<F, C> times(long multiplier) {
        return new RectangularCuboid<>(width.times(multiplier), height.times(multiplier), depth.times(multiplier));
    }

    @Override
    public RectangularCuboid<F, C> times(double multiplier) {
        return new RectangularCuboid<>(width.times(multiplier), height.times(multiplier), depth.times(multiplier));
    }


    @Override
    public String toString() {
        return "RectangularCuboid{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return width() + "x" +  height() + "x" + depth();
    }

}

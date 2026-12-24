package org.meeuw.math.svg.dim3;

import java.util.ArrayList;
import java.util.List;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.dim3.RectangularCuboid;
import org.w3c.dom.Element;

/**
 * A grid on three sides of the {@link SVGSolidsDocument#size() size} of the document (centered at the origin): the
 * back, the floor and the left side. Since these are projected too, they show the depth.
 */
@lombok.AllArgsConstructor
@lombok.Builder
public class SVGCuboidGrid<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> implements SVG3DGroup<E, C> {

    /**
     * The distance between the grid lines, in the three directions.
     */
    private final RectangularCuboid<E, C> spacing;

    /**
     * The space the grid is drawn on, around the origin, or {@code null} for the {@link SVGSolidsDocument#size() size}
     * of the document. A cube makes about as many lines in the three directions, as one would expect around a solid
     * that is about as large in each of them.
     *
     * @since 1.1
     */
    private final RectangularCuboid<E, C> size;

    @Override
    public void fill(SVGSolidsDocument<E, C> svg, Element g) {
        g.setAttribute("id", "grid");
        g.appendChild(g.getOwnerDocument().createComment("Grid"));
        RectangularCuboid<E, C> size = this.size == null ? svg.size() : this.size;
        List<C> xs = steps(size.width(), spacing.width());
        List<C> ys = steps(size.height(), spacing.height());
        List<C> zs = steps(size.depth(), spacing.depth());
        C left = xs.get(0);
        C right = xs.get(xs.size() - 1);
        C top = ys.get(0);
        C bottom = ys.get(ys.size() - 1); // y is down
        C back = zs.get(0);
        C front = zs.get(zs.size() - 1);

        // the back
        xs.forEach(x -> line(svg, g, FieldVector3.of(x, top, back), FieldVector3.of(x, bottom, back)));
        ys.forEach(y -> line(svg, g, FieldVector3.of(left, y, back), FieldVector3.of(right, y, back)));
        // the floor
        xs.forEach(x -> line(svg, g, FieldVector3.of(x, bottom, back), FieldVector3.of(x, bottom, front)));
        zs.forEach(z -> line(svg, g, FieldVector3.of(left, bottom, z), FieldVector3.of(right, bottom, z)));
        // the left side
        ys.forEach(y -> line(svg, g, FieldVector3.of(left, y, back), FieldVector3.of(left, y, front)));
        zs.forEach(z -> line(svg, g, FieldVector3.of(left, top, z), FieldVector3.of(left, bottom, z)));
    }

    /**
     * From {@code -length/2} to {@code length/2}, every {@code spacing}, and the end itself.
     */
    private List<C> steps(E length, E spacing) {
        if (spacing.signum() <= 0) {
            throw new IllegalArgumentException("The spacing of a grid must be positive, but is " + spacing);
        }
        E half = length.dividedBy(2);
        List<C> result = new ArrayList<>();
        for (E value = half.negation(); value.compareTo(half) < 0; value = value.plus(spacing)) {
            result.add(value.complete());
        }
        result.add(half.complete());
        return result;
    }

    private void line(SVGSolidsDocument<E, C> svg, Element g, FieldVector3<C, C> from, FieldVector3<C, C> to) {
        Element line = SVG3DGroup.line(svg, g, from, to);
        line.setAttribute("stroke", "#00ff00");
        line.setAttribute("stroke-width", "0.2");
        line.setAttribute("stroke-dasharray", "1,1");
        // its dashes measured along it in space, so that they get shorter into the distance, like the line
        Drawing.pathLength(line, List.of(Drawing.doubles(from), Drawing.doubles(to)));
    }
}

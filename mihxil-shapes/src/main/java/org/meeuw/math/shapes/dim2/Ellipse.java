package org.meeuw.math.shapes.dim2;

import jakarta.validation.constraints.Min;
import lombok.Getter;

import java.util.List;
import java.util.stream.Stream;

import org.meeuw.functional.Suppliers;
import org.meeuw.math.ComparableUtils;
import org.meeuw.math.Formula;
import org.meeuw.math.NonExact;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.dim2.Rotation2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.Uncertain;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.shapes.Info.Key.*;
import static org.meeuw.math.shapes.dim2.LocatedFigure.atOrigin;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.areExact;
import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 *  An ellipse in a two-dimensional shape, defined by 2 radii: along the x-axis and along the y-axis, as long as it
 *  is not turned.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ellipse">Wikipedia: Ellipse</a>
 */
@Getter
public class Ellipse <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> implements Figure<E, C>, Uncertain {

    @Symbol("a")
    private final E radiusx;
    @Symbol("b")
    private final E radiusy;
    private final ScalarField<E, C> field;

    public Ellipse(@Min(0) E radiusx, @Min(0) E radiusy) {
        this.radiusx = radiusx;
        this.radiusy = radiusy;
        this.field = radiusx.getStructure();
        assert ! this.radiusx.isNegative();
        assert ! this.radiusy.isNegative();
    }

    @Override
    public Stream<Info> info() {
        return Stream.concat(
            Figure.super.info(),
            Stream.of(
                new Info(RADIUSX, Suppliers.wrap(this::radiusx)),
                new Info(RADIUSY, Suppliers.wrap(this::radiusy)),
                new Info(LINEAR_ECCENTRICITY, Suppliers.wrap(this::linearEccentricity)),
                new Info(ECCENTRICITY, Suppliers.wrap(this::eccentricity))
            )
        );
    }

    @Override
    public Ellipse<E, C> times(E multiplier) {
        return new Ellipse<>(radiusx.times(multiplier), radiusy.times(multiplier));
    }

    @Override
    public Figure<E, C> dividedBy(@NotZero long divisor) {
        return new Ellipse<>(radiusx.dividedBy(divisor), radiusy.dividedBy(divisor));
    }

    @Override
    public Ellipse<E, C> times(long multiplier) {
        return new Ellipse<>(radiusx.times(multiplier), radiusy.times(multiplier));
    }

    @Override
    public Ellipse<E, C> times(double multiplier) {
        return new Ellipse<>(radiusx.times(multiplier), radiusy.times(multiplier));
    }

    /**
     * The distance from the center to a focus. The source has it for {@code a ≥ b}; we take the absolute value, so it
     * holds for either.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ellipse#Linear_eccentricity">Wikipedia: Ellipse, Linear eccentricity</a>
     */
    @Formula("sqrt(abs(a^2 - b^2))")
    public C linearEccentricity() {
        E maxRadius = ComparableUtils.max(radiusx, radiusy);
        E minRadius = maxRadius == radiusx ? radiusy : radiusx;
        return  maxRadius.sqr().minus(minRadius.sqr()).sqrt();
    }

    /**
     * The {@link #linearEccentricity()} divided by the larger radius. The source has it for {@code a ≥ b}; we write
     * the larger radius as {@code (a + b + |a - b|) / 2}, so it holds for either.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ellipse#Eccentricity">Wikipedia: Ellipse, Eccentricity</a>
     */
    @Formula("2 * sqrt(abs(a^2 - b^2)) / (a + b + abs(a - b))")
    public C eccentricity() {
        E maxRadius = ComparableUtils.max(radiusx, radiusy);
        E minRadius = maxRadius == radiusx ? radiusy : radiusx;
        return  minRadius.dividedBy(maxRadius).sqr().negation().plus(field.one()).sqrt();
    }

    @Override
    @NonExact("Area can only be computed well for complete scalar fields")
    @Formula("pi * a * b")
    public C area() {
        return field.pi().times(radiusx.complete()).times(radiusy.complete());
    }

    /**
     * {@inheritDoc}
     * <p>
     * Turned by {@code t}, it is {@code 2 sqrt(a² cos² t + b² sin² t)} wide and {@code 2 sqrt(a² sin² t + b² cos² t)}
     * high. Calculated by us: the extremes of {@code x = a cos s cos t - b sin s sin t} (and of {@code y}) over the
     * parameter {@code s}, of the turned ellipse in its parametric form.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ellipse#General_ellipse">Wikipedia: Ellipse, general ellipse</a>
     */
    @Override
    public LocatedFigure<C, C, Rectangle<C, C>> circumscribedRectangle(Angle angle) {

        if (angle.isZero()) {
            return atOrigin(
                new Rectangle<>(radiusx.complete().times(2), radiusy.complete().times(2))
            );
        } else {
            C a = angle.radians(field().completedField());
            C sin2 = a.sin().sqr();
            C cos2 = a.cos().sqr();
            C height = radiusx.complete().sqr().times(sin2).plus(radiusy.sqr().complete().times(cos2)).sqrt().times(2);
            C width = radiusx.complete().sqr().times(cos2).plus(radiusy.sqr().complete().times(sin2)).sqrt().times(2);

            return atOrigin(
                new Rectangle<>(
                    width,
                    height
                )
            );
        }
    }

    /**
     * {@inheritDoc}
     * <p>
     * The ends of its major axis, or none for a circle.
     */
    @Override
    public Stream<FieldVector2<C, C>> circumscribedCircleTouches() {
        C a = radiusx.complete();
        C b = radiusy.complete();
        C zero = a.getStructure().zero();
        int compared = Double.compare(a.doubleValue(), b.doubleValue());
        if (compared == 0) {
            return Stream.empty();
        }
        return compared > 0 ?
            Stream.of(FieldVector2.of(a.negation(), zero), FieldVector2.of(a, zero)) :
            Stream.of(FieldVector2.of(zero, b.negation()), FieldVector2.of(zero, b));
    }

    /**
     * {@inheritDoc}
     * <p>
     * Where the normal of the ellipse points along an axis, turned. Calculated by us: on the ellipse
     * {@code x²/a² + y²/b² = 1} the normal at {@code (x, y)} is along {@code (x/a², y/b²)}, so the point with normal
     * {@code n} is {@code (a² n_x, b² n_y) / sqrt(a² n_x² + b² n_y²)}; for the side of the largest {@code x} of the turned
     * ellipse, {@code n} is {@code (1, 0)} turned back.
     */
    @Override
    public List<FieldVector2<C, C>> circumscribedRectangleTouches(Angle angle) {
        CompleteScalarField<C> completed = field().completedField();
        Rotation2<C> rotation = angle.rotation(completed);
        FieldVector2<C, C> turnedX = rotation.apply(FieldVector2.of(completed.one(), completed.zero()));
        // the rotation turned back: its transpose
        FieldVector2<C, C> right = rotation.apply(towards(turnedX.getX(), turnedX.getY().negation()));
        FieldVector2<C, C> bottom = rotation.apply(towards(turnedX.getY(), turnedX.getX()));
        return List.of(right.negation(), right, bottom.negation(), bottom);
    }

    /**
     * The point of the ellipse where its normal is along {@code (nx, ny)}.
     */
    private FieldVector2<C, C> towards(C nx, C ny) {
        C a2 = radiusx.complete().sqr();
        C b2 = radiusy.complete().sqr();
        C length = a2.times(nx.sqr()).plus(b2.times(ny.sqr())).sqrt();
        return FieldVector2.of(a2.times(nx).dividedBy(length), b2.times(ny).dividedBy(length));
    }

    @Override
    public LocatedFigure<C, C, Circle<C, C>> circumscribedCircle() {
        return atOrigin(
            new Circle<>(ComparableUtils.max(radiusx, radiusy).complete())
        );
    }

    @Override
    public ScalarField<E, C> field() {
        return field;
    }

    /**
     * The perimeter, with Ramanujan's second approximation: see {@link #perimeterRamanujan(ScalarFieldElement, ScalarFieldElement)}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ellipse#Circumference">Wikipedia: Ellipse, circumference</a>
     */
    @Override
    @NonExact("Integration needs to be done, currently only Ramanujan's approximation is implemented")
    @Formula(approximation = true, value = "pi * (a + b) * (1 + 3 * (a - b)^2 / (a + b)^2 / (10 + sqrt(4 - 3 * (a - b)^2 / (a + b)^2)))")
    public C perimeter() {
        return perimeterRamanujan(radiusx, radiusy);
    }

    @Override
    public Ellipse<C, C> complete() {
        return new Ellipse<>(radiusx.complete(), radiusy.complete());
    }

    @Override
    public String toString() {
        return "Ellipse{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
            return radiusx + "," + radiusy;
    }

    @Override
    public boolean isExact() {
        return Figure.super.isExact() || areExact(radiusx, radiusy);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Ellipse::radiusx, Ellipse::radiusy);
    }

    @Override
    public boolean eq(Figure<E, C> other) {
        if (!(other instanceof Ellipse<E, C> ellipse)) {
            return false;
        }
        return  this.radiusx.eq(ellipse.radiusx) && this.radiusy.eq(ellipse.radiusy);
    }

    @SuppressWarnings({"unchecked"})
    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        return radiusx.hashCode() + 13 * radiusy.hashCode();
    }

    /**
     * Computes the perimeter of an ellipse using Ramanujan's second approximation.
     *
     * @param radiusx the semi-major axis
     * @param radiusy the semi-minor axis
     * @return the approximate perimeter of the ellipse
     */

    @NonExact
    public static <E extends  ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> C perimeterRamanujan(E radiusx, E radiusy) {
        E sum = radiusx.plus(radiusy);
        C h = radiusx.minus(radiusy).sqr().dividedBy(sum.sqr()).complete();
        C pi = radiusx.getStructure().pi();
        C one = radiusx.getStructure().one().complete();
        C ten = radiusx.getStructure().element(10).complete();
        C four = radiusx.getStructure().element(4).complete();
        // Ramanujan's (second) approximation:

        return pi.times(sum.complete()).times(
            one.plus(
                h.times(3).dividedBy(
                    ten.plus(
                        (four.minus(h.times(3))).sqrt()
                    )
                )
            )
        );


    }
}

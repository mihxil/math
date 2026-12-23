/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
package org.meeuw.math.shapes.dim2;

import java.util.*;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.uncertainnumbers.Uncertain;

/**
 * A figure in the plane that is determined by {@link #parameters() parameters}, of which the lengths scale with it,
 * and that can be turned by an {@link #angle() angle}.
 *
 * @param <S> the type of the figure itself
 * @since 1.1
 */
public abstract class AbstractFigure<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>,
    S extends AbstractFigure<E, C, S>>
    implements Figure<E, C> {

    protected final ScalarField<E, C> field;
    protected final Angle angle;

    protected AbstractFigure(ScalarField<E, C> field, Angle angle) {
        this.field = field;
        this.angle = angle == null ? Angle.ZERO : angle;
    }

    /**
     * The same figure, with each of its lengths changed, and turned by the given angle.
     */
    protected abstract S with(UnaryOperator<E> scale, Angle angle);

    /**
     * What determines the figure, by name: its lengths, and other things, like numbers of sides.
     */
    protected abstract Map<String, Object> parameters();

    public Angle angle() {
        return angle;
    }

    @Override
    public ScalarField<E, C> field() {
        return field;
    }

    @Override
    public S times(E multiplier) {
        return with(l -> l.times(multiplier), angle);
    }

    @Override
    public S times(long multiplier) {
        return with(l -> l.times(multiplier), angle);
    }

    @Override
    public S times(double multiplier) {
        return with(l -> l.times(multiplier), angle);
    }

    @Override
    public S dividedBy(long divisor) {
        return with(l -> l.dividedBy(divisor), angle);
    }

    @Override
    public S rotate(Angle rotation) {
        return with(l -> l, angle.plus(rotation));
    }

    /**
     * A point of the figure as it is not turned, turned by its {@link #angle()} around the origin.
     */
    protected FieldVector2<C, C> turned(C x, C y) {
        if (angle.isZero()) {
            return FieldVector2.of(x, y);
        }
        C radians = angle.radians(field.completedField());
        C cos = radians.cos();
        C sin = radians.sin();
        return FieldVector2.of(x.times(cos).minus(y.times(sin)), x.times(sin).plus(y.times(cos)));
    }

    /**
     * The points, moved so that the center of the rectangle around them is the origin, and {@link #turned(CompleteScalarFieldElement, CompleteScalarFieldElement) turned}.
     */
    protected List<FieldVector2<C, C>> centered(List<FieldVector2<C, C>> points) {
        C minX = points.get(0).getX();
        C maxX = minX;
        C minY = points.get(0).getY();
        C maxY = minY;
        for (FieldVector2<C, C> p : points) {
            minX = min(minX, p.getX());
            maxX = max(maxX, p.getX());
            minY = min(minY, p.getY());
            maxY = max(maxY, p.getY());
        }
        C cx = minX.plus(maxX).dividedBy(2);
        C cy = minY.plus(maxY).dividedBy(2);
        return points.stream().map(p -> turned(p.getX().minus(cx), p.getY().minus(cy))).toList();
    }

    /**
     * Whether {@code a} is less than {@code b}, or may be, if they are uncertain and equal within their uncertainty. To
     * reject only figures that certainly cannot exist.
     */
    protected static <E extends ScalarFieldElement<E, ?>> boolean mayBeLess(E a, E b) {
        int compare = a.compareTo(b);
        return compare < 0 || (compare == 0 && !(isExact(a) && isExact(b)));
    }

    private static boolean isExact(Object value) {
        return !(value instanceof Uncertain uncertain) || uncertain.isExact();
    }

    protected static <C extends CompleteScalarFieldElement<C>> C min(C a, C b) {
        return a.compareTo(b) <= 0 ? a : b;
    }

    protected static <C extends CompleteScalarFieldElement<C>> C max(C a, C b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    @Override
    public boolean eq(Figure<E, C> other) {
        if (other == null || other.getClass() != getClass()) {
            return false;
        }
        AbstractFigure<?, ?, ?> figure = (AbstractFigure<?, ?, ?>) other;
        if (!angle.equals(figure.angle)) {
            return false;
        }
        Iterator<Object> others = figure.parameters().values().iterator();
        for (Object value : parameters().values()) {
            Object otherValue = others.next();
            if (value instanceof AlgebraicElement<?> element) {
                if (!eq(element, otherValue)) {
                    return false;
                }
            } else if (!Objects.equals(value, otherValue)) {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean eq(AlgebraicElement element, Object other) {
        return other instanceof AlgebraicElement<?> o && element.getStructure().equals(o.getStructure()) && element.eq(o);
    }

    @Override
    public boolean strictlyEquals(Object other) {
        if (other == null || other.getClass() != getClass()) {
            return false;
        }
        AbstractFigure<?, ?, ?> figure = (AbstractFigure<?, ?, ?>) other;
        if (!angle.equals(figure.angle)) {
            return false;
        }
        Iterator<Object> others = figure.parameters().values().iterator();
        for (Object value : parameters().values()) {
            Object otherValue = others.next();
            if (value instanceof Uncertain uncertain ? !uncertain.strictlyEquals(otherValue) : !Objects.equals(value, otherValue)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        return Shape.equals(this, o);
    }

    @Override
    public int hashCode() {
        // only what has a hash code consistent with eq
        return Objects.hash(getClass(), field, parameters().values().stream().filter(v -> !(v instanceof Uncertain)).toList());
    }

    @Override
    public boolean isExact() {
        return Figure.super.isExact() || parameters().values().stream().allMatch(v -> !(v instanceof Uncertain u) || u.isExact());
    }

    @Override
    public String parametersString() {
        return parameters().entrySet().stream()
            .map(e -> e.getKey() + ": " + e.getValue())
            .collect(Collectors.joining(", "))
            + (angle.isZero() ? "" : ", angle: " + angle);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" + parametersString() + "}";
    }
}

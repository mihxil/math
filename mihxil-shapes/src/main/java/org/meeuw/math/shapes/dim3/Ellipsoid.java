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
package org.meeuw.math.shapes.dim3;

import lombok.Getter;

import java.util.*;
import java.util.stream.Stream;

import org.meeuw.math.Formula;
import org.meeuw.math.Symbol;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.Rotation;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.validation.NotZero;

import static org.meeuw.math.uncertainnumbers.UncertainUtils.strictlyEqual;

/**
 * An ellipsoid, centered at the origin, with its semi-axes {@code a}, {@code b} and {@code c} along the x-, y- and
 * z-axis: the points with {@code x²/a² + y²/b² + z²/c² = 1}. With two of them equal it is a spheroid, with all three a
 * {@link Sphere}.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Ellipsoid">Wikipedia: Ellipsoid</a>
 * @since 1.1
 */
@Getter
public class Ellipsoid<F extends ScalarFieldElement<F, C>, C extends CompleteScalarFieldElement<C>> implements Solid<F, C> {

    @Symbol("a")
    private final F radiusx;
    @Symbol("b")
    private final F radiusy;
    @Symbol("c")
    private final F radiusz;
    private final ScalarField<F, C> field;

    /**
     * @param radiusx the semi-axis along the x-axis
     * @param radiusy the semi-axis along the y-axis
     * @param radiusz the semi-axis along the z-axis
     */
    public Ellipsoid(F radiusx, F radiusy, F radiusz) {
        this.radiusx = radiusx;
        this.radiusy = radiusy;
        this.radiusz = radiusz;
        this.field = radiusx.getStructure();
    }

    /**
     * {@code 4/3 π a b c}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Ellipsoid#Volume">Wikipedia: Ellipsoid, Volume</a>
     */
    @Formula("4 * pi * a * b * c / 3")
    @Override
    public C volume() {
        return radiusx.times(radiusy).times(radiusz).complete().times(field.pi().times(4)).dividedBy(3);
    }

    /**
     * The surface area, exactly: {@code 3 V R_G(a⁻², b⁻², c⁻²)}, with the volume {@code V} and Carlson's symmetric
     * elliptic integral {@code R_G}. That has no closed form, so neither has the surface area, unless two of the
     * semi-axes are equal.
     *
     * @see <a href="https://dlmf.nist.gov/19.33#E1">DLMF 19.33.1</a>
     * @see #carlsonRG(CompleteScalarFieldElement, CompleteScalarFieldElement, CompleteScalarFieldElement)
     */
    @Override
    public C surfaceArea() {
        C a = radiusx.complete();
        C b = radiusy.complete();
        C c = radiusz.complete();
        return volume().times(3).times(carlsonRG(a.sqr().reciprocal(), b.sqr().reciprocal(), c.sqr().reciprocal()));
    }

    /**
     * Carlson's symmetric elliptic integral of the second kind, {@code R_G(x, y, z)}, of non-negative {@code x},
     * {@code y} and {@code z}, at least one of them positive: {@code (z R_F - (x - z)(y - z) R_D / 3 + √(xy/z)) / 2},
     * with {@code z} the middle one of the three, which may be taken as it is symmetric, so that the terms do not
     * cancel.
     *
     * @see <a href="https://dlmf.nist.gov/19.21#E10">DLMF 19.21.10</a>
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> C carlsonRG(C x, C y, C z) {
        List<C> sorted = Stream.of(x, y, z).sorted(Comparator.comparingDouble(C::doubleValue)).toList();
        C low = sorted.get(0);
        C middle = sorted.get(1);
        C high = sorted.get(2);
        return middle.times(carlsonRF(low, high, middle))
            .minus(low.minus(middle).times(high.minus(middle)).times(carlsonRD(low, high, middle)).dividedBy(3))
            .plus(low.times(high).dividedBy(middle).sqrt())
            .dividedBy(2);
    }

    /**
     * Carlson's symmetric elliptic integral of the first kind, {@code R_F(x, y, z)}, of non-negative {@code x},
     * {@code y} and {@code z}, at most one of them zero: with the duplication method, until the differences are so small
     * that the polynomial of degree 7 gives it.
     *
     * @see <a href="https://dlmf.nist.gov/19.36#i">DLMF 19.36(i), Duplication method</a>
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> C carlsonRF(C x, C y, C z) {
        while (true) {
            C a = x.plus(y).plus(z).dividedBy(3);
            C dx = a.getStructure().one().minus(x.dividedBy(a));
            C dy = a.getStructure().one().minus(y.dividedBy(a));
            C dz = dx.plus(dy).negation();
            if (small(dx, dy, dz)) {
                C e2 = dx.times(dy).minus(dz.sqr());
                C e3 = dx.times(dy).times(dz);
                // 1 - E2/10 + E3/14 + E2²/24 - 3 E2 E3/44 - 5 E2³/208 + 3 E3²/104 + E2² E3/16
                C polynomial = a.getStructure().one()
                    .minus(e2.dividedBy(10))
                    .plus(e3.dividedBy(14))
                    .plus(e2.sqr().dividedBy(24))
                    .minus(e2.times(e3).times(3).dividedBy(44))
                    .minus(e2.pow(3).times(5).dividedBy(208))
                    .plus(e3.sqr().times(3).dividedBy(104))
                    .plus(e2.sqr().times(e3).dividedBy(16));
                return polynomial.dividedBy(a.sqrt());
            }
            C lambda = lambda(x, y, z);
            x = x.plus(lambda).dividedBy(4);
            y = y.plus(lambda).dividedBy(4);
            z = z.plus(lambda).dividedBy(4);
        }
    }

    /**
     * Carlson's symmetric elliptic integral of the second kind, {@code R_D(x, y, z)}, of non-negative {@code x} and
     * {@code y}, at most one of them zero, and positive {@code z}: with the duplication method, which adds
     * {@code 3 / (4ᵐ √z (z + λ))} at every step {@code m}, until the differences are so small that the polynomial of
     * degree 7 gives the rest. Its symmetric functions are of {@code X}, {@code Y}, and three times {@code Z}, so with
     * {@code X + Y + 3Z = 0} they are {@code E₂ = XY - 6Z²}, {@code E₃ = (3XY - 8Z²) Z}, {@code E₄ = 3 (XY - Z²) Z²} and
     * {@code E₅ = XY Z³} (calculated by us).
     *
     * @see <a href="https://dlmf.nist.gov/19.36#i">DLMF 19.36(i), Duplication method</a>
     * @see <a href="https://dlmf.nist.gov/19.19#E4">DLMF 19.19.4, the symmetric functions</a>
     * @since 1.1
     */
    public static <C extends CompleteScalarFieldElement<C>> C carlsonRD(C x, C y, C z) {
        C sum = x.getStructure().zero();
        C factor = x.getStructure().one();
        while (true) {
            C a = x.plus(y).plus(z.times(3)).dividedBy(5);
            C dx = a.getStructure().one().minus(x.dividedBy(a));
            C dy = a.getStructure().one().minus(y.dividedBy(a));
            C dz = dx.plus(dy).dividedBy(3).negation();
            if (small(dx, dy, dz)) {
                C xy = dx.times(dy);
                C z2 = dz.sqr();
                C e2 = xy.minus(z2.times(6));
                C e3 = xy.times(3).minus(z2.times(8)).times(dz);
                C e4 = xy.minus(z2).times(z2).times(3);
                C e5 = xy.times(z2).times(dz);
                // 1 - 3 E2/14 + E3/6 + 9 E2²/88 - 3 E4/22 - 9 E2 E3/52 + 3 E5/26 - E2³/16 + 3 E3²/40 + 3 E2 E4/20
                //   + 45 E2² E3/272 - 9 (E3 E4 + E2 E5)/68
                C polynomial = a.getStructure().one()
                    .minus(e2.times(3).dividedBy(14))
                    .plus(e3.dividedBy(6))
                    .plus(e2.sqr().times(9).dividedBy(88))
                    .minus(e4.times(3).dividedBy(22))
                    .minus(e2.times(e3).times(9).dividedBy(52))
                    .plus(e5.times(3).dividedBy(26))
                    .minus(e2.pow(3).dividedBy(16))
                    .plus(e3.sqr().times(3).dividedBy(40))
                    .plus(e2.times(e4).times(3).dividedBy(20))
                    .plus(e2.sqr().times(e3).times(45).dividedBy(272))
                    .minus(e3.times(e4).plus(e2.times(e5)).times(9).dividedBy(68));
                return sum.plus(factor.times(polynomial).dividedBy(a.times(a.sqrt())));
            }
            C lambda = lambda(x, y, z);
            sum = sum.plus(factor.times(3).dividedBy(z.sqrt().times(z.plus(lambda))));
            factor = factor.dividedBy(4);
            x = x.plus(lambda).dividedBy(4);
            y = y.plus(lambda).dividedBy(4);
            z = z.plus(lambda).dividedBy(4);
        }
    }

    /**
     * {@code √x √y + √y √z + √z √x}.
     */
    private static <C extends CompleteScalarFieldElement<C>> C lambda(C x, C y, C z) {
        C sx = x.sqrt();
        C sy = y.sqrt();
        C sz = z.sqrt();
        return sx.times(sy).plus(sy.times(sz)).plus(sz.times(sx));
    }

    /**
     * Whether the differences are so small that the error of the polynomials, of the order of their 8th power, is
     * below that of {@link java.math.BigDecimal}s with 34 digits (chosen by us).
     */
    @SafeVarargs
    private static <C extends CompleteScalarFieldElement<C>> boolean small(C... differences) {
        return Arrays.stream(differences).allMatch(d -> Math.abs(d.doubleValue()) < 1e-5);
    }

    /**
     * The sphere with the largest semi-axis as radius.
     */
    @Override
    public LocatedSolid<C, C, Sphere<C, C>> circumscribedSphere() {
        return LocatedSolid.atOrigin(new Sphere<>(largest()));
    }

    /**
     * {@inheritDoc}
     * <p>
     * The ends of the largest semi-axis, if it is the only one that large.
     */
    @Override
    public Stream<FieldVector3<C, C>> circumscribedSphereTouches() {
        List<C> radii = radii();
        C largest = largest();
        if (radii.stream().filter(r -> r.eq(largest)).count() != 1) {
            return Stream.empty();
        }
        int axis = radii.indexOf(largest);
        return Stream.of(largest.negation(), largest).map(value -> onAxis(axis, value));
    }

    /**
     * {@inheritDoc}
     * <p>
     * With its axes turned by the orientation to {@code u}, {@code v} and {@code w}, it reaches {@code √(Σ (uᵢ a)² + (vᵢ
     * b)² + (wᵢ c)²)} from the center along the axis {@code i}: the support function of the ellipsoid (calculated by
     * us).
     *
     * @see <a href="https://en.wikipedia.org/wiki/Support_function">Wikipedia: Support function</a>
     */
    @Override
    public LocatedSolid<C, C, RectangularCuboid<C, C>> circumscribedCuboid(Rotation<C> orientation) {
        List<C> reach = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            reach.add(reach(orientation, axis));
        }
        return LocatedSolid.atOrigin(new RectangularCuboid<>(reach.get(0).times(2), reach.get(1).times(2), reach.get(2).times(2)));
    }

    /**
     * {@inheritDoc}
     * <p>
     * Along the axis {@code i}, it touches the cuboid in {@code ± Σⱼ sⱼ² (Rⱼ)ᵢ Rⱼ / hᵢ}, with the semi-axes {@code sⱼ},
     * the turned axes {@code Rⱼ}, and the reach {@code hᵢ}, see {@link #circumscribedCuboid(Rotation)} (calculated by us).
     */
    @Override
    public List<FieldVector3<C, C>> circumscribedCuboidTouches(Rotation<C> orientation) {
        List<C> radii = radii();
        List<FieldVector3<C, C>> axes = axes(orientation);
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            C reach = reach(orientation, i);
            FieldVector3<C, C> point = FieldVector3.origin(reach.getStructure());
            for (int j = 0; j < 3; j++) {
                point = point.plus(axes.get(j).times(radii.get(j).sqr().times(axes.get(j).get(i)).dividedBy(reach)));
            }
            result.add(point.negation());
            result.add(point);
        }
        return result;
    }

    private C reach(Rotation<C> orientation, int axis) {
        List<C> radii = radii();
        List<FieldVector3<C, C>> axes = axes(orientation);
        C square = radii.get(0).getStructure().zero();
        for (int j = 0; j < 3; j++) {
            square = square.plus(axes.get(j).get(axis).times(radii.get(j)).sqr());
        }
        return square.sqrt();
    }

    private List<FieldVector3<C, C>> axes(Rotation<C> orientation) {
        C one = radiusx.complete().getStructure().one();
        List<FieldVector3<C, C>> result = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            result.add(orientation.rotate(onAxis(axis, one)));
        }
        return result;
    }

    private FieldVector3<C, C> onAxis(int axis, C value) {
        C zero = value.getStructure().zero();
        return FieldVector3.of(axis == 0 ? value : zero, axis == 1 ? value : zero, axis == 2 ? value : zero);
    }

    private List<C> radii() {
        return List.of(radiusx.complete(), radiusy.complete(), radiusz.complete());
    }

    private C largest() {
        return radii().stream().max(Comparator.comparingDouble(C::doubleValue)).orElseThrow();
    }

    @Override
    public Ellipsoid<C, C> complete() {
        return new Ellipsoid<>(radiusx.complete(), radiusy.complete(), radiusz.complete());
    }

    @Override
    public ScalarField<F, C> field() {
        return field;
    }

    @Override
    public boolean eq(Solid<F, C> other) {
        return other instanceof Ellipsoid<F, C> o && radiusx.eq(o.radiusx) && radiusy.eq(o.radiusy) && radiusz.eq(o.radiusz);
    }

    @Override
    public Ellipsoid<F, C> times(F multiplier) {
        return new Ellipsoid<>(radiusx.times(multiplier), radiusy.times(multiplier), radiusz.times(multiplier));
    }

    @Override
    public Ellipsoid<F, C> dividedBy(@NotZero long divisor) {
        return new Ellipsoid<>(radiusx.dividedBy(divisor), radiusy.dividedBy(divisor), radiusz.dividedBy(divisor));
    }

    @Override
    public Ellipsoid<F, C> times(long multiplier) {
        return new Ellipsoid<>(radiusx.times(multiplier), radiusy.times(multiplier), radiusz.times(multiplier));
    }

    @Override
    public Ellipsoid<F, C> times(double multiplier) {
        return new Ellipsoid<>(radiusx.times(multiplier), radiusy.times(multiplier), radiusz.times(multiplier));
    }

    @Override
    public String toString() {
        return "Ellipsoid{" + parametersString() + '}';
    }

    @Override
    public String parametersString() {
        return radiusx + ", " + radiusy + ", " + radiusz;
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
        return Objects.hash(radiusx, radiusy, radiusz);
    }

    @Override
    public boolean strictlyEquals(Object o) {
        return strictlyEqual(this, o, Ellipsoid::radiusx, Ellipsoid::radiusy, Ellipsoid::radiusz);
    }
}

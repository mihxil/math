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
package org.meeuw.math.shapes;

import lombok.Getter;

import java.math.BigDecimal;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalField;
import org.meeuw.math.abstractalgebra.circlegroup.CircleElement;
import org.meeuw.math.abstractalgebra.dim2.Rotation2;
import org.meeuw.math.abstractalgebra.dim2.Rotation2Group;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.text.configuration.AngleConfiguration;

/**
 * An orientation represented as an exact fraction of one complete turn.
 *
 * <p>Angles are elements of the additive circle group: values differing by a whole number of
 * turns represent the same angle. Their canonical representation is therefore in the half-open
 * interval {@code [0, 1)}. For example, {@code 0}, {@code 1}, and {@code -1} all denote the
 * zero angle; {@code 1/4}, {@code 1/2}, and {@code 3/4} denote right, straight, and three-quarter
 * turns respectively.</p>
 *
 * <p>Use {@link #degrees(int)} to construct an angle from degrees, or {@link #turns(RationalNumber)}
 * when an exact turn fraction is available.</p>
 *
 * @since 0.21
 */
public class Angle extends CircleElement<RationalNumber, BigDecimalElement>  {

    /**
     * The zero angle.
     */
    public static Angle ZERO = new Angle(RationalNumber.ZERO);

    /**
     * Creates an angle from a number of degrees.
     *
     * <p>The supplied value is normalized modulo {@code 360}; negative values and values exceeding
     * one turn are accepted.</p>
     *
     * @param degrees the angle in degrees
     * @return the corresponding normalized angle
     */
    public static Angle degrees(int degrees) {
        return new Angle(RationalNumber.of(degrees).dividedBy(360));
    }

    /**
     * Creates an angle from an exact fraction of a complete turn.
     *
     * <p>The supplied value is normalized modulo one turn.</p>
     *
     * @param turns the fraction of a complete turn
     * @return the corresponding normalized angle
     */
    public static Angle turns(RationalNumber turns) {
        return new Angle(turns);
    }
    /**
     * An angle in radians, as a fraction of a turn. That fraction is not exact: the angle keeps the uncertainty of
     * {@code radians}, and that of the division by {@code 2π}, so that it is not presented more precisely than it is
     * known.
     *
     * @throws IllegalArgumentException if it is not less than a whole turn
     */
    public static Angle radians(RealNumber radians) {
        RealNumber turns = radians.dividedBy(radians.getStructure().pi().times(2));
        if (turns.doubleValue() <= 0 || turns.doubleValue() >= 1) {
            throw new IllegalArgumentException("The arc must be shorter than the whole circle: less than 2π times the radius, but is " + radians);
        }
        return new Angle(
            RationalNumber.of(BigDecimal.valueOf(turns.doubleValue())),
            BigDecimal.valueOf(turns.doubleUncertainty())
        );
    }


    private static final RationalNumber QUARTER = RationalNumber.ONE.dividedBy(4);
    private static final RationalNumber HALF   = QUARTER.times(2);
    private static final RationalNumber THREE_QUARTER   = QUARTER.times(3);


    /**
     * Creates an angle from an exact turn fraction.
     *
     * @param turns the fraction of a complete turn
     */
    protected Angle(RationalNumber turns) {
        this(turns, BigDecimal.ZERO);
    }

    /**
     * Creates an angle from a turn fraction that is known up to an uncertainty.
     *
     * @param turns the fraction of a complete turn
     * @param uncertainty the uncertainty of {@code turns}
     */
    protected Angle(RationalNumber turns, BigDecimal uncertainty) {
        super(TurnsGroup.INSTANCE, turns);
        this.uncertainty = uncertainty;
    }

    /**
     * The uncertainty of the {@link #turns() fraction of a turn}: zero, unless the angle was made from an
     * {@link #radians(RealNumber) uncertain number of radians}.
     *
     * @since 1.1
     */
    @Getter
    private final BigDecimal uncertainty;

    /**
     * Returns this angle in radians, approximated by a {@link BigDecimalElement}.
     *
     * @return the angle in radians
     */
    public BigDecimalElement radians() {
        BigDecimalElement radians = radians(BigDecimalField.INSTANCE);
        if (uncertainty.signum() == 0) {
            return radians;
        }
        BigDecimal propagated = uncertainty.multiply(BigDecimalField.INSTANCE.pi().times(2).getValue());
        return new BigDecimalElement(radians.getValue(), radians.getUncertainty().max(propagated));
    }

    @Override
    public String toString() {
        if (uncertainty.signum() != 0) {
            // known to the precision of a double only, so formatted like one, with only its significant digits
            RealNumber turns = DoubleElement.of(value.doubleValue(), uncertainty.doubleValue());
            return switch (ConfigurationService.getConfigurationAspect(AngleConfiguration.class).getUnit()) {
                case RADIANS -> "" + turns.times(turns.getStructure().pi().times(2));
                case TURNS -> turns + " turns";
                case DEGREES -> turns.times(360) + "°";
                case GRADIANS -> turns.times(400) + " gon";
            };
        }
        return switch (ConfigurationService.getConfigurationAspect(AngleConfiguration.class).getUnit()) {
            case RADIANS -> "" + radians();
            case TURNS -> turns() + " turns";
            case DEGREES -> degrees() + "°";
            case GRADIANS -> gradians() + " gon";
        };
    }


    /**
     * The rotation in the plane by this angle, as an element of the {@link Rotation2Group rotation group} with elements
     * of the given field.
     *
     * @param field the field of the elements of the rotation matrix
     * @since 1.1
     */
    public <C extends CompleteScalarFieldElement<C>> Rotation2<C> rotation(CompleteScalarField<C> field) {
        return Rotation2Group.of(field).rotation(radians(field));
    }

    /**
     * Returns this angle in radians in the supplied complete field.
     *
     * @param field the field that provides the approximation of pi
     * @param <C> the element type of the complete field
     * @return {@code 2 * pi * turns()}
     */
    public <C extends CompleteFieldElement<C>> C radians(CompleteField<C> field) {
        return field.pi().times(2).times(value.getNumerator()).dividedBy(value.getDenominator());
    }

    /**
     * Tests whether this is the zero angle.
     *
     * @return whether this angle is congruent to zero turns
     */
    public boolean isZero() {
        return value.equals(RationalNumber.ZERO);
    }

    /**
     * Tests whether this is a right angle, in either direction.
     *
     * @return whether this angle is one-quarter or three-quarters of a turn
     */
    public boolean isRight() {
        return value.equals(QUARTER) || value.equals(THREE_QUARTER);
    }

    /**
     * Tests whether this is a straight angle.
     *
     * @return whether this angle is one-half turn
     */
    public boolean isStraight() {
        return value.equals(HALF);
    }

    /**
     * Returns this angle as an exact number of degrees.
     *
     * @return the normalized turn fraction multiplied by {@code 360}
     */
    public RationalNumber  degrees() {
        return value.times(360);
    }

    /**
     * How the angle of a turned shape is written after its other parameters, in the unit of the
     * {@link AngleConfiguration}: like {@code , 30°}, {@code , 33¹⁄₃ gon} or
     * {@code , ¹⁄₁₂ turns}. Radians have no unit to recognize them by, so those are written like {@code , angle: 0.52}.
     * Nothing if the shape isn't turned.
     *
     * @param angle how far the shape is turned, or {@code null} for not at all
     * @since 1.1
     */
    public static String parameter(Angle angle) {
        if (angle == null || angle.isZero()) {
            return "";
        }
        boolean radians = ConfigurationService.getConfigurationAspect(AngleConfiguration.class).getUnit() == AngleConfiguration.Unit.RADIANS;
        return (radians ? ", angle: " : ", ") + angle;
    }

    /**
     * Returns this angle as an exact number of gradians: a quarter turn is 100 gradians.
     *
     * @return the normalized turn fraction multiplied by {@code 400}
     * @see <a href="https://en.wikipedia.org/wiki/Gradian">Wikipedia: Gradian</a>
     * @since 1.1
     */
    public RationalNumber gradians() {
        return value.times(400);
    }

    /**
     * Returns the sine of this angle.
     *
     * <p>Cardinal angles return exact values; other angles are approximated in the big-decimal
     * field.</p>
     *
     * @return the sine of this angle
     */
    public BigDecimalElement sin() {
        if (isZero() || isStraight()) {
            return BigDecimalElement.ZERO;
        }
        if (value.equals(QUARTER)) {
            return BigDecimalElement.ONE;
        }
        if (value.equals(THREE_QUARTER)) {
            return BigDecimalElement.ONE.negation();
        }
        return radians().sin();
    }

    /**
     * Returns the cosine of this angle.
     *
     * <p>Cardinal angles return exact values; other angles are approximated in the big-decimal
     * field.</p>
     *
     * @return the cosine of this angle
     */
    public BigDecimalElement cos() {
        if (isZero()) {
            return BigDecimalElement.ONE;
        }
        if (isRight()) {
            return BigDecimalElement.ZERO;
        }
        if (isStraight()) {
            return BigDecimalElement.ONE.negation();
        }
        return radians().cos();
    }

    /**
     * Returns this angle as an exact, normalized fraction of a complete turn.
     *
     * @return a rational number in {@code [0, 1)}
     */
    public RationalNumber turns() {
        return value;
    }

    /**
     * Adds another angle, normalizing the result modulo one complete turn.
     *
     * @param other the angle to add
     * @return the normalized sum
     */
    public Angle plus(Angle other) {
        return new Angle(value.plus(other.value), uncertainty.add(other.uncertainty));
    }




}

package org.meeuw.test.math.shapes.dim2;

import java.util.stream.Collectors;

import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import org.junit.jupiter.api.Test;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.meeuw.jupiter.WithNumberConfiguration;
import org.meeuw.jupiter.WithRounding;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.abstractalgebra.integers.ModuloField;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.shapes.dim2.LocatedFigure;
import org.meeuw.math.shapes.dim2.Rectangle;

import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.assertj.Assertions.assertThatAlgebraically;
import static org.meeuw.math.abstractalgebra.reals.DoubleElement.exactly;
import static org.meeuw.math.abstractalgebra.reals.RealField.element;
import static org.meeuw.math.shapes.Angle.degrees;

@WithNumberConfiguration(rationals = "FRACTION")
public class RectangleTest implements FigureTheory<RealNumber, RealNumber, Rectangle<RealNumber, RealNumber>> {

    Rectangle<RealNumber, RealNumber> rectangle = new Rectangle<>(
        exactly(1024d), exactly(576d));

    ModuloField field = ModuloField.of(2002927);

    Rectangle<RationalNumber, BigDecimalElement> rationalRectangle = Rectangle.of(1024, 576);

    @Test
    void aspectRatio() {
        assertThat(rectangle.aspectRatio()).isEqualTo("16:9");
    }

    @Test
    void aspectRational() {
        assertThat(rectangle.aspectRational().toString()).isEqualTo("¹⁶⁄₉");
    }

    @Test
    void times() {
        assertThat(rectangle.times(2).toString()).isEqualTo("Rectangle{2048x1152}");
        assertThat(rectangle.times(exactly(2)).toString()).isEqualTo("Rectangle{2048x1152}");
        assertThat(rectangle.times(2.5).toString()).isEqualTo("Rectangle{2560x1440}");
        assertThat(rationalRectangle.times(2).toString()).isEqualTo("Rectangle{2048x1152}");
        assertThat(rationalRectangle.times(2.5).toString()).isEqualTo("Rectangle{2560x1440}");
    }

    @Test
    void circumscribedRectangle() {
        // 90 degrees
        assertThat(rectangle.circumscribedRectangle(degrees(90)).shape().aspectRatio()).isEqualTo("9:16");

        assertThat(LocatedFigure.atOrigin(rectangle, degrees(90)).circumscribedRectangle().shape()).hasToString("Rectangle{576x1024}");
    }

    @Test
    void circumscribedRectangleDegrees() {
        assertThat(rectangle.circumscribedRectangle(degrees(90)).shape().aspectRatio()).isEqualTo("9:16");
    }


    @Test
    void area() {
        assertThatAlgebraically(rectangle.area()).isEqTo(element(589824d));
    }

    @Test
    void intarea() {
        assertThatAlgebraically(rationalRectangle.exactArea()).isEqTo(RationalNumber.of(589824));
    }

    @Test
    void isSquare() {
        assertThat(rectangle.isSquare()).isFalse();
    }

    @Test
    void perimeter() {
        assertThat(rectangle.perimeter().eq(element(3200))).isTrue();
    }

    @Test
    void diagonal() {
        assertThatAlgebraically(rectangle.diagonal()).isEqTo(element(1174.8838240438924));
        assertThatAlgebraically(rationalRectangle.diagonal()).isEqTo(BigDecimalElement.of("1174.883824043892435103470049197259043278656528446924789769363975841904927049450497573774326053702080"));
    }

    @Test
    void vertical() {
        assertThat(rectangle.vertical()).isFalse();
    }

    @Test
    void string() {
        assertThat(rectangle.toString()).isEqualTo("Rectangle{1024x576}");
    }

    @Test
    void notEquals() {
        assertThat(rectangle.equals(rationalRectangle)).isFalse();
    }

    @Test
    @WithRounding
    void vertices() {
        assertThat(rectangle.vertices()
                .map(FieldVector2::toString)
                .collect(Collectors.joining(" "))
        ).isEqualTo("(-512,-288) (512,-288) (512,288) (-512,288)");
        assertThat(rationalRectangle.numberOfEdges()).isEqualTo(4);
    }

    @Test
    void rotated90() {
        assertThat(rectangle.circumscribedRectangle(degrees(90)).shape().toString()).isEqualTo("Rectangle{576x1024}");
        assertThat(rectangle.circumscribedRectangle(degrees(270)).shape().toString()).isEqualTo("Rectangle{576x1024}");
        assertThat(rectangle.circumscribedRectangle(degrees(180)).shape().toString()).isEqualTo("Rectangle{1024x576}");
    }

    @Test
    @WithNumberConfiguration(maxPrecision = 0)
    void rotated45() {
        assertThat(LocatedFigure.atOrigin(rectangle, degrees(45)).toString()).isEqualTo("Rectangle{1024x576} turned 45°");
        assertThat(rectangle.circumscribedRectangle(degrees(50)).shape().toString()).isEqualTo("Rectangle{1099x1155}");
    }


    @Override
    public Arbitrary<@NonNull Rectangle<RealNumber, RealNumber>> datapoints() {
        return Arbitraries.doubles().ofScale(3).between(0.001, 1000)
            .flatMap(width -> Arbitraries.doubles().ofScale(3).between(0.001, 1000)
                .map(height -> new Rectangle<>(element(width), element(height))));
    }
}

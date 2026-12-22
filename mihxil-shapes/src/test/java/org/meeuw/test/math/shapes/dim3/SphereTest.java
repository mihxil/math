package org.meeuw.test.math.shapes.dim3;

import lombok.extern.java.Log;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.dim3.Sphere;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@Log
public class SphereTest {

    final Sphere<RationalNumber, BigDecimalElement> sphere = new Sphere<>(RationalNumber.of(2));

    @Test
    void area() {
        log.info("Area of %s: %s".formatted(sphere, sphere.surfaceArea()));
        // 4 * pi * r^2 = 4 * pi * 4
        assertThat(sphere.surfaceArea().doubleValue()).isEqualTo(4 * Math.PI * 4);
    }

    @Test
    void volume() {
        log.info("Volume of %s: %s".formatted(sphere, sphere.volume()));
        // 4/3 * pi * r^3
        assertThat(sphere.volume().doubleValue()).isCloseTo(4 * Math.PI * 8 / 3, within(1e-10));
    }

    @Test
    void eq() {
        Sphere<RationalNumber, BigDecimalElement> same = new Sphere<>(RationalNumber.of(2));
        Sphere<RationalNumber, BigDecimalElement> different = new Sphere<>(RationalNumber.of(3));
        assertThat(sphere.eq(same)).isTrue();
        assertThat(sphere.eq(different)).isFalse();
    }

    @Test
    void tostring() {
        assertThat(sphere.toString()).contains("2");
    }
}

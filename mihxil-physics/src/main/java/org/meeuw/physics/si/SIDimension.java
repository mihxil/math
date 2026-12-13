package org.meeuw.physics.si;

import lombok.Getter;
import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * The seven SI dimensions.
 */
public enum SIDimension implements Dimension, DimensionExponent<SIDimension> {
    L("length"),
    M("mass"),
    T("time"),
    I("electric current"),
    Θ("thermodynamic temperature"),
    N("amount of substance"),
    J("luminous intensity");

    public static final SIDimension TH = Θ;
    public static final int NUMBER = values().length;

    @Getter
    private final String name;

    SIDimension(String name) {
        this.name = name;
    }

    @Override
    public SIDimension getDimension() {
        return this;
    }

    @Override
    public int getExponent() {
        return 1;
    }

    @Override
    public String toString() {
        return this == Θ ? "Θ" : name();
    }
}

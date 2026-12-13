package org.meeuw.physics.sevenc;

import org.meeuw.physics.Dimension;
import org.meeuw.physics.DimensionExponent;

/**
 * Coordinates of the independent 7C dimension system.
 */
public enum SevenCDimension implements Dimension, DimensionExponent<SevenCDimension> {
    SPEED("speed", 1, 0, -1, 0, 0, 0, 0),
    ENERGY("energy", 2, 1, -2, 0, 0, 0, 0),
    FREQUENCY("frequency", 0, 0, -1, 0, 0, 0, 0),
    CHARGE("charge", 0, 0, 1, 1, 0, 0, 0),
    TEMPERATURE("temperature"),
    AMOUNT("amount"),
    INTENSITY("intensity");

    private final String name;
    private final int[] physicalExponents;

    SevenCDimension(String name, int... physicalExponents) {
        this.name = name;
        this.physicalExponents = physicalExponents.length == 0
            ? Dimension.super.getPhysicalExponents()
            : physicalExponents;
    }

    public String getName() {
        return name;
    }

    @Override
    public SevenCDimension getDimension() {
        return this;
    }

    @Override
    public int getExponent() {
        return 1;
    }

    @Override
    public int[] getPhysicalExponents() {
        return physicalExponents.clone();
    }
}

package org.meeuw.test.math.shapes.dim2;

import java.util.Random;

import java.util.logging.Logger;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;


import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.theories.BasicObjectTheory;

import static org.meeuw.assertj.Assertions.assertThat;
import static org.meeuw.math.uncertainnumbers.CompareConfiguration.withLooseEquals;


public interface FigureTheory<E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>,  F extends Figure<E, C>> extends BasicObjectTheory<F> {


     /**
     * For any non-null reference values x and y, x.equals(y)
     * should return true if and only if y.equals(x) returns true.
     */
    @Property
    default void timesTwoAndTimesAHalf(@ForAll(DATAPOINTS) F x) {
        assertThat(x.times(2).times(0.5)).isEqualTo(x);
        assertThat(x.times(2).times(0.5).eq(x)).isTrue();
    }

    @Property
    default void timesRandom(@ForAll(DATAPOINTS) F x, @ForAll(RANDOMS) Random random) {
        E multiplier = x.field().nextRandom(random).abs();
        Figure<E, C> multiplied = x.times(multiplier);
        info("%s x %s = %s", x, multiplier, multiplied);
        // only approximately the same for uncertain numbers
        withLooseEquals(() -> assertThat(multiplied.times(multiplier.inverse())).isEqualTo(x));
    }


    @Property
    default void info(@ForAll(DATAPOINTS) F x) {
        Logger log = log();
        x.info().forEach(e -> log.info(e.key() + ": " + e.descriptionString()));
    }

    @Property
    default void showCircumscribedCircle(@ForAll(DATAPOINTS) F x) {
        LocatedFigure<C ,C,  Circle<C, C>> circumscribed = x.circumscribedCircle();
        info("Circumscribed of %s is %s", x, circumscribed);
    }

    @Property
    default void showCircumscribedRectangle(@ForAll(DATAPOINTS) F x) {
        LocatedFigure<C, C, Rectangle<C, C>> circumscribed = x.circumscribedRectangle();
        info("Circumscribed rectangle of %s is %s", x, circumscribed);
    }

    @Property
    default void isExact(@ForAll(DATAPOINTS) F x) {
        info("%s is exact: %s", x, x.isExact());
        if (! x.field().elementsAreUncertain()) {
            assertThat(x.isExact()).isTrue();
        }
    }

    @Property
    default void rotateDegrees(@ForAll(DATAPOINTS) F x) {
        assertThat(x.rotate(Angle.degrees(360))).isEqualTo(x);
    }







}

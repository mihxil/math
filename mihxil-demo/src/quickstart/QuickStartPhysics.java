import org.meeuw.physics.*;
import org.meeuw.physics.si.*;
import org.meeuw.physics.uscustomary.UnitedStatesCustomaryUnits;

import static org.meeuw.physics.Measurement.measurement;

void main() {
    // values have an uncertainty and a unit
    var distance = measurement(100, 1, SI.km);
    var time = measurement(80, 2, SI.min);

    // both are taken care of in calculations
    var speed = distance.dividedBy(time);
    IO.println(speed); // prints 1.25 ± 0.04 km·min⁻¹

    // convert to other units, or to another system of measurements
    IO.println(speed.toUnits(SI.km.per(SI.hour))); // prints 75 ± 3 km·h⁻¹
    IO.println(speed.toUnits(SI.INSTANCE)); // prints 20.8 ± 0.7 m·s⁻¹
    // in the units that are customary for a certain purpose
    IO.println(speed.toUnits(UnitedStatesCustomaryUnits.INSTANCE, UnitContext.ROAD)); // prints 46.6 ± 1.6 mph

    // physical constants are available too, e.g. for E = m·c²
    var mass = measurement(1, 0.01, SIUnit.kg);
    IO.println(mass.times(PhysicalConstant.c.sqr()).toUnits(SI.J)); // prints (8.99 ± 0.09)·10¹⁶ J

    // distance.plus(time) would throw a DimensionsMismatchException: Cannot add [L] to [T]
}

/*
 *  Copyright 2022 Michiel Meeuwissen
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
package org.meeuw.physics;

import lombok.Getter;

import java.util.List;

import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;


import static org.meeuw.math.text.TextUtils.subscript;
import org.meeuw.physics.si.SI;
import org.meeuw.physics.si.SIUnit;

/**
 * <p>A physical constant is a {@link PhysicalNumber} but to it are associated a {@code name} and a {@code symbol}
 * </p>
 * <p>
 * Some physical constants are principally error free. E.g. the value of {@link #c} has an uncertainty of {@link RealNumber#EXACT}, because {@code c} has indeed an exact value. Any remaining uncertainty is in the <em>units</em>, because {@code c} is used to <em>define</em> them.
 * </p>
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class PhysicalConstant extends PhysicalNumber {

    public static final PhysicalConstant NA = new PhysicalConstant("N" + subscript("A"), 6.02214076e23d, Units.DIMENSIONLESS.dividedBy(Units.of(SIUnit.mol)), "Avogadro's number");
    public static final PhysicalConstant c  = new PhysicalConstant("c", 299792458d, Units.of(SIUnit.m).dividedBy(Units.of(SIUnit.s)), "speed of light");


    /** Vacuum permittivity ε₀ (CODATA 2018). It is dimensionless in {@link ReducedDimension reduced} systems like Gaussian CGS. */
    public static final PhysicalConstant epsilon0 = new PhysicalConstant("ε" + subscript("0"), new DoubleElement(8.8541878128e-12, 0.0000000013e-12),
        Units.of(SIUnit.A, SIUnit.A, SIUnit.s, SIUnit.s, SIUnit.s, SIUnit.s)
            .dividedBy(Units.of(SIUnit.kg, SIUnit.m, SIUnit.m, SIUnit.m)), "Vacuum permittivity");

    /** Vacuum permeability μ₀ (CODATA 2018). It is dimensionless in electromagnetic CGS. */
    public static final PhysicalConstant mu0 = new PhysicalConstant("μ" + subscript("0"), new DoubleElement(1.25663706212e-6, 0.00000000019e-6),
        Units.of(SIUnit.kg, SIUnit.m).dividedBy(Units.of(SIUnit.s, SIUnit.s, SIUnit.A, SIUnit.A)), "Vacuum permeability");

    /** Elementary charge, exact since the 2019 redefinition of the SI. */
    public static final PhysicalConstant e  = new PhysicalConstant("e", 1.602176634e-19, Units.of(SIUnit.A, SIUnit.s), "Elementary charge");

    /** Electron mass (CODATA 2018). */
    public static final PhysicalConstant me = new PhysicalConstant("m" + subscript("e"), new DoubleElement(9.1093837015e-31, 0.0000000028e-31), Units.of(SIUnit.kg), "Electron mass");

    public static final PhysicalConstant h  = new PhysicalConstant("h", 6.62607015e-34, Units.of(SI.J).times(Units.of(SIUnit.s)), "Planck constant");

    public static final PhysicalConstant hbar  = new PhysicalConstant("ħ", 1.0545718176461563912624280033022807447228263300204131224219234705984359127347390624985306286124570001989184744174155120232087219301212030916619114529221059634766659521109532072460048990299368330557758e-34,  Units.of(SI.J).times(Units.of(SIUnit.s)), "Reduced Planck constant");

    public static final PhysicalConstant G  = new PhysicalConstant("G",
        new DoubleElement(6.6743e-11d, 0.00015e-11d),
        Units.of(SIUnit.m, SIUnit.m, SIUnit.m)
            .dividedBy(Units.of(SIUnit.kg, SIUnit.s, SIUnit.s)), "Gravitational Constant");

    public static final PhysicalConstant kB = new PhysicalConstant("kB",
        new DoubleElement(1.380_649e-23d, org.meeuw.math.uncertainnumbers.UncertainDouble.EXACT),
        SI.J.dividedBy(Units.of(SIUnit.K)), "Boltzmann constant");

    private static final List<PhysicalConstant> ALL =
        List.of(NA, c, epsilon0, mu0, e, me, h, hbar, G, kB);

    /**
     * All known physical constants.
     * @since 1.0
     */
    public static List<PhysicalConstant> all() {
        return ALL;
    }

    @Getter
    private final String name;

    @Getter
    private final String symbol;

    public PhysicalConstant(String symbol, double value, Units units, String name) {
        this(symbol, new DoubleElement(value, org.meeuw.math.uncertainnumbers.UncertainDouble.EXACT), units, name);
    }

    public PhysicalConstant(String symbol, RealNumber wrapped, Units units, String name) {
        super(wrapped, units);
        this.name = name;
        this.symbol = symbol;
    }

    @Override
    protected PhysicalConstant copy(RealNumber wrapped, Units units) {
        return new PhysicalConstant(symbol, wrapped, units, name);
    }

}

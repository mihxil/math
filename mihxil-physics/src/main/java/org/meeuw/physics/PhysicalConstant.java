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
 * <p>
 * The values are the ones of the 2022 CODATA adjustment, unless stated otherwise. Values that are exact but have no finite decimal expansion (e.g.
 * {@link #hbar}) are not literally listed there, but calculated by us from the defining constants, and rounded to a {@code double}.
 * </p>
 *
 * @see <a href="https://physics.nist.gov/cuu/Constants/Table/allascii.txt">NIST: complete listing of the 2022 CODATA adjustment</a>
 * @see <a href="https://www.bipm.org/en/measurement-units/si-defining-constants">BIPM: the defining constants of the SI</a>
 *
 * @author Michiel Meeuwissen
 * @since 0.4
 */
public class PhysicalConstant extends PhysicalNumber {

    /**
     * Avogadro constant, exact since the 2019 redefinition of the SI. This defines the mole.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?na">NIST</a>
     */
    public static final PhysicalConstant NA = new PhysicalConstant("N" + subscript("A"), 6.02214076e23d, Units.DIMENSIONLESS.dividedBy(Units.of(SIUnit.mol)), "Avogadro constant");
    /**
     * Speed of light in vacuum, exact. This defines the metre.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?c">NIST</a>
     */
    public static final PhysicalConstant c  = new PhysicalConstant("c", 299792458d, Units.of(SIUnit.m).dividedBy(Units.of(SIUnit.s)), "speed of light");


    /**
     * Vacuum permittivity ε₀. It is dimensionless in {@link ReducedDimension reduced} systems like Gaussian CGS.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?ep0">NIST</a>
     */
    public static final PhysicalConstant epsilon0 = new PhysicalConstant("ε" + subscript("0"), new DoubleElement(8.8541878188e-12, 0.0000000014e-12),
        Units.of(SIUnit.A, SIUnit.A, SIUnit.s, SIUnit.s, SIUnit.s, SIUnit.s)
            .dividedBy(Units.of(SIUnit.kg, SIUnit.m, SIUnit.m, SIUnit.m)), "Vacuum permittivity");

    /**
     * Vacuum permeability μ₀. It is dimensionless in electromagnetic CGS.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mu0">NIST</a>
     */
    public static final PhysicalConstant mu0 = new PhysicalConstant("μ" + subscript("0"), new DoubleElement(1.25663706127e-6, 0.00000000020e-6),
        Units.of(SIUnit.kg, SIUnit.m).dividedBy(Units.of(SIUnit.s, SIUnit.s, SIUnit.A, SIUnit.A)), "Vacuum permeability");

    /**
     * Elementary charge, exact since the 2019 redefinition of the SI.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?e">NIST</a>
     */
    public static final PhysicalConstant e  = new PhysicalConstant("e", 1.602176634e-19, Units.of(SI.C), "Elementary charge");

    /**
     * Electron mass.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?me">NIST</a>
     */
    public static final PhysicalConstant me = new PhysicalConstant("m" + subscript("e"), new DoubleElement(9.1093837139e-31, 0.0000000028e-31), Units.of(SIUnit.kg), "Electron mass");

    /**
     * Planck constant, exact since the 2019 redefinition of the SI. This defines the kilogram.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?h">NIST</a>
     */
    public static final PhysicalConstant h  = new PhysicalConstant("h", 6.62607015e-34, Units.of(SI.J).times(Units.of(SIUnit.s)), "Planck constant");

    /**
     * Reduced Planck constant. {@code h/2π}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?hbar">NIST</a>
     */
    public static final PhysicalConstant hbar  = new PhysicalConstant("ħ", 1.0545718176461563912624280033022807447228263300204131224219234705984359127347390624985306286124570001989184744174155120232087219301212030916619114529221059634766659521109532072460048990299368330557758e-34,  Units.of(SI.J).times(Units.of(SIUnit.s)), "Reduced Planck constant");

    /**
     * Newtonian constant of gravitation.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?bg">NIST</a>
     */
    public static final PhysicalConstant G  = new PhysicalConstant("G",
        new DoubleElement(6.6743e-11d, 0.00015e-11d),
        Units.of(SIUnit.m, SIUnit.m, SIUnit.m)
            .dividedBy(Units.of(SIUnit.kg, SIUnit.s, SIUnit.s)), "Gravitational Constant");

    /**
     * Boltzmann constant, exact since the 2019 redefinition of the SI. This defines the kelvin.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?k">NIST</a>
     */
    public static final PhysicalConstant kB = new PhysicalConstant("k",
        new DoubleElement(1.380_649e-23d, org.meeuw.math.uncertainnumbers.UncertainDouble.EXACT),
        SI.J.dividedBy(Units.of(SIUnit.K)), "Boltzmann constant");

    /**
     * The hyperfine transition frequency of caesium-133. This defines the second.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?nucs">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant deltaNuCs = new PhysicalConstant("ΔνCs", 9_192_631_770d,
        Units.of(SI.Hz), "Caesium hyperfine frequency");

    /**
     * Luminous efficacy of monochromatic radiation of 540 THz. This defines the candela.
     * It is listed in lm/W, but the lumen is cd·sr, and the steradian is dimensionless.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?kcd">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant Kcd = new PhysicalConstant("Kcd", 683d,
        Units.of(SIUnit.cd).dividedBy(Units.of(SI.W)), "Luminous efficacy");

    /**
     * Molar gas constant. {@code Nₐ·k}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?r">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant R = new PhysicalConstant("R", 8.31446261815324,
        Units.of(SI.J).dividedBy(Units.of(SIUnit.mol, SIUnit.K)), "Molar gas constant");

    /**
     * Faraday constant. {@code Nₐ·e}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?f">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant F = new PhysicalConstant("F", 96_485.3321233100184,
        Units.of(SI.C).dividedBy(Units.of(SIUnit.mol)), "Faraday constant");

    /**
     * Stefan–Boltzmann constant. {@code 2π⁵k⁴/(15h³c²)}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?sigma">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant sigma = new PhysicalConstant("σ", 5.670374419184429e-8,
        Units.of(SI.W).dividedBy(Units.of(SIUnit.m, SIUnit.m, SIUnit.K, SIUnit.K, SIUnit.K, SIUnit.K)), "Stefan–Boltzmann constant");

    /**
     * Wien wavelength displacement constant. {@code hc/(xk)}, where {@code x} is the solution of {@code x = 5(1 - e⁻ˣ)}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?bwien">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant b = new PhysicalConstant("b", 2.8977719551851727e-3,
        Units.of(SIUnit.m).times(Units.of(SIUnit.K)), "Wien wavelength displacement constant");

    /**
     * Magnetic flux quantum. {@code h/2e}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?flxquhs2e">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant Phi0 = new PhysicalConstant("Φ₀", 2.067833848461929e-15,
        Units.of(SI.Wb), "Magnetic flux quantum");

    /**
     * Conductance quantum. {@code 2e²/h}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?conqu2e2sh">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant G0 = new PhysicalConstant("G₀", 7.748091729863651e-5,
        Units.of(SI.S), "Conductance quantum");

    /**
     * Josephson constant. {@code 2e/h}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?kjos">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant KJ = new PhysicalConstant("Kⱼ", 4.835978484169836e14,
        Units.of(SI.Hz).dividedBy(Units.of(SI.V)), "Josephson constant");

    /**
     * Von Klitzing constant. {@code h/e²}, so exact.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?rk">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant RK = new PhysicalConstant("Rₖ", 25_812.80745930451,
        Units.of(SI.Ω), "Von Klitzing constant");

    /**
     * Standard acceleration of gravity. Exact, because it is a convention.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?gn">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant gn = new PhysicalConstant("gₙ", 9.80665,
        Units.of(SIUnit.m).dividedBy(Units.of(SIUnit.s, SIUnit.s)), "Standard acceleration of gravity");

    /**
     * Standard atmosphere. Exact, because it is a convention.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?stdatm">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant atm = new PhysicalConstant("atm", 101_325d,
        Units.of(SI.Pa), "Standard atmosphere");

    /**
     * Fine-structure constant.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?alph">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant alpha = new PhysicalConstant("α", new DoubleElement(7.2973525643e-3, 0.0000000011e-3),
        Units.DIMENSIONLESS, "Fine-structure constant");

    /**
     * Characteristic impedance of vacuum. {@code μ₀c}.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?z0">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant Z0 = new PhysicalConstant("Z₀", new DoubleElement(376.730313412, 0.000000059),
        Units.of(SI.Ω), "Characteristic impedance of vacuum");

    /**
     * Bohr radius.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?bohrrada0">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant a0 = new PhysicalConstant("a₀", new DoubleElement(5.29177210544e-11, 0.00000000082e-11),
        Units.of(SIUnit.m), "Bohr radius");

    /**
     * Rydberg constant.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?ryd">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant Rinf = new PhysicalConstant("R∞", new DoubleElement(10_973_731.568157, 0.000012),
        Units.DIMENSIONLESS.dividedBy(Units.of(SIUnit.m)), "Rydberg constant");

    /**
     * Hartree energy.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?hr">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant Eh = new PhysicalConstant("Eₕ", new DoubleElement(4.3597447222060e-18, 0.0000000000048e-18),
        Units.of(SI.J), "Hartree energy");

    /**
     * Classical electron radius.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?re">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant re = new PhysicalConstant("rₑ", new DoubleElement(2.8179403205e-15, 0.0000000013e-15),
        Units.of(SIUnit.m), "Classical electron radius");

    /**
     * Compton wavelength.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?ecomwl">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant lambdaC = new PhysicalConstant("λC", new DoubleElement(2.42631023538e-12, 0.00000000076e-12),
        Units.of(SIUnit.m), "Compton wavelength");

    /**
     * Bohr magneton.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mub">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant muB = new PhysicalConstant("μB", new DoubleElement(9.2740100657e-24, 0.0000000029e-24),
        Units.of(SI.J).dividedBy(Units.of(SI.T)), "Bohr magneton");

    /**
     * Nuclear magneton.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mun">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant muN = new PhysicalConstant("μₙ", new DoubleElement(5.0507837393e-27, 0.0000000016e-27),
        Units.of(SI.J).dividedBy(Units.of(SI.T)), "Nuclear magneton");

    /**
     * Proton mass.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mp">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant mp = new PhysicalConstant("mₚ", new DoubleElement(1.67262192595e-27, 0.00000000052e-27),
        Units.of(SIUnit.kg), "Proton mass");

    /**
     * Neutron mass.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mn">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant mn = new PhysicalConstant("mₙ", new DoubleElement(1.67492750056e-27, 0.00000000085e-27),
        Units.of(SIUnit.kg), "Neutron mass");

    /**
     * Muon mass.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mmu">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant mMuon = new PhysicalConstant("mμ", new DoubleElement(1.883531627e-28, 0.000000042e-28),
        Units.of(SIUnit.kg), "Muon mass");

    /**
     * Tau mass.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?mtau">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant mTau = new PhysicalConstant("mτ", new DoubleElement(3.16754e-27, 0.00021e-27),
        Units.of(SIUnit.kg), "Tau mass");

    /**
     * Atomic mass constant. One twelfth of the mass of a carbon-12 atom. The same as the {@link SI#Da dalton}.
     *
     * @see <a href="https://physics.nist.gov/cgi-bin/cuu/Value?u">NIST</a>
     * @since 1.1
     */
    public static final PhysicalConstant mU = new PhysicalConstant("mᵤ", new DoubleElement(1.66053906892e-27, 0.00000000052e-27),
        Units.of(SIUnit.kg), "Atomic mass constant");

    private static final List<PhysicalConstant> ALL = List.of(
        NA, c, epsilon0, mu0, e, me, h, hbar, G, kB,
        deltaNuCs, Kcd,
        R, F, sigma, b, Phi0, G0, KJ, RK,
        gn, atm,
        alpha, Z0, a0, Rinf, Eh, re, lambdaC, muB, muN,
        mp, mn, mMuon, mTau, mU
    );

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

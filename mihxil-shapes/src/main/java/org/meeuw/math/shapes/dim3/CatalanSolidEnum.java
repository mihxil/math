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

import org.meeuw.math.Formula;

/**
 * The 13 Catalan solids: the duals of the {@link ArchimedeanSolidEnum Archimedean solids}. Their faces are all alike,
 * and are where the vertices of the Archimedean solid are; their vertices are where its faces are. So they have as many
 * faces as it has vertices, as many vertices as it has faces, and as many edges. Which is the dual of which is from the
 * table in the article on Wikipedia.
 * <p>
 * The {@link Formula formulas} of their volumes and surface areas are in the length {@code a} of their shortest edges,
 * like {@link CatalanSolid#size()}. Wikipedia gives few of them. The others were calculated by us from the values that
 * Visual Polyhedra gives for the dual of the Archimedean solid with edge 1: its shortest edge {@code s}, its volume
 * {@code V} and its inradius {@code r}. Scaled to edge {@code a}, the volume is {@code V (a / s)³}, and, since all faces
 * touch the inscribed sphere, the surface area is {@code 3 V / r (a / s)²}. These were simplified to closed forms, which
 * we checked to agree with them to 45 digits, and with those of Wikipedia, where it has them.
 *
 * @see <a href="https://dmccooey.com/polyhedra/Catalan.html">Visual Polyhedra: Catalan solids</a>
 * @see <a href="https://en.wikipedia.org/wiki/Catalan_solid#List_of_Catalan_solids_and_their_duals">Wikipedia: Catalan solid</a>
 * @since 1.1
 */
@Getter
public enum CatalanSolidEnum {
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_tetrahedron">Wikipedia: Triakis tetrahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/TriakisTetrahedron.html">Visual Polyhedra: Triakis tetrahedron</a>
     */
    @Formula(of = "volume", value = "25 * sqrt(2) * a^3 / 36")
    @Formula(of = "surfaceArea", value = "5 * sqrt(11) * a^2 / 3")
    TRIAKIS_TETRAHEDRON(ArchimedeanSolidEnum.TRUNCATED_TETRAHEDRON),
    /**
     * The formulas are those of Wikipedia.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_dodecahedron">Wikipedia: Rhombic dodecahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/RhombicDodecahedron.html">Visual Polyhedra: Rhombic dodecahedron</a>
     */
    @Formula(of = "volume", value = "16 * sqrt(3) * a^3 / 9")
    @Formula(of = "surfaceArea", value = "8 * sqrt(2) * a^2")
    RHOMBIC_DODECAHEDRON(ArchimedeanSolidEnum.CUBOCTAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_octahedron">Wikipedia: Triakis octahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/TriakisOctahedron.html">Visual Polyhedra: Triakis octahedron</a>
     */
    @Formula(of = "volume", value = "(3 + 2 * sqrt(2)) * a^3 / 2")
    @Formula(of = "surfaceArea", value = "3 * sqrt(7 + 4 * sqrt(2)) * a^2")
    TRIAKIS_OCTAHEDRON(ArchimedeanSolidEnum.TRUNCATED_CUBE),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Tetrakis_hexahedron">Wikipedia: Tetrakis hexahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/TetrakisHexahedron.html">Visual Polyhedra: Tetrakis hexahedron</a>
     */
    @Formula(of = "volume", value = "32 * a^3 / 9")
    @Formula(of = "surfaceArea", value = "16 * sqrt(5) * a^2 / 3")
    TETRAKIS_HEXAHEDRON(ArchimedeanSolidEnum.TRUNCATED_OCTAHEDRON),
    /**
     * The formulas are those of Wikipedia.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Deltoidal_icositetrahedron">Wikipedia: Deltoidal icositetrahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/DeltoidalIcositetrahedron.html">Visual Polyhedra: Deltoidal icositetrahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(122 + 71 * sqrt(2)) * a^3")
    @Formula(of = "surfaceArea", value = "6 * sqrt(29 - 2 * sqrt(2)) * a^2")
    DELTOIDAL_ICOSITETRAHEDRON(ArchimedeanSolidEnum.RHOMBICUBOCTAHEDRON),
    /**
     * The formulas are those of Wikipedia.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Disdyakis_dodecahedron">Wikipedia: Disdyakis dodecahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/DisdyakisDodecahedron.html">Visual Polyhedra: Disdyakis dodecahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(3 * (2194 + 1513 * sqrt(2))) * a^3 / 7")
    @Formula(of = "surfaceArea", value = "6 * sqrt(783 + 436 * sqrt(2)) * a^2 / 7")
    DISDYAKIS_DODECAHEDRON(ArchimedeanSolidEnum.TRUNCATED_CUBOCTAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}, in the tribonacci constant {@code t}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pentagonal_icositetrahedron">Wikipedia: Pentagonal icositetrahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Tribonacci_ratio">Wikipedia: Tribonacci ratio</a>
     * @see <a href="https://dmccooey.com/polyhedra/LpentagonalIcositetrahedron.html">Visual Polyhedra: Pentagonal icositetrahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(126 + 195 * t + 232 * t^2) * a^3", where = "t = (1 + (19 + 3 * sqrt(33))^(1 / 3) + (19 - 3 * sqrt(33))^(1 / 3)) / 3")
    @Formula(of = "surfaceArea", value = "6 * sqrt(10 + 16 * t + 13 * t^2) * a^2", where = "t = (1 + (19 + 3 * sqrt(33))^(1 / 3) + (19 - 3 * sqrt(33))^(1 / 3)) / 3")
    PENTAGONAL_ICOSITETRAHEDRON(ArchimedeanSolidEnum.SNUB_CUBE),
    /**
     * The formulas are those of Wikipedia.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_triacontahedron">Wikipedia: Rhombic triacontahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/RhombicTriacontahedron.html">Visual Polyhedra: Rhombic triacontahedron</a>
     */
    @Formula(of = "volume", value = "4 * sqrt(5 + 2 * sqrt(5)) * a^3")
    @Formula(of = "surfaceArea", value = "12 * sqrt(5) * a^2")
    RHOMBIC_TRIACONTAHEDRON(ArchimedeanSolidEnum.ICOSIDODECAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_icosahedron">Wikipedia: Triakis icosahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/TriakisIcosahedron.html">Visual Polyhedra: Triakis icosahedron</a>
     */
    @Formula(of = "volume", value = "(19 + 13 * sqrt(5)) * a^3 / 4")
    @Formula(of = "surfaceArea", value = "3 * sqrt((173 - 9 * sqrt(5)) / 2) * a^2")
    TRIAKIS_ICOSAHEDRON(ArchimedeanSolidEnum.TRUNCATED_DODECAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pentakis_dodecahedron">Wikipedia: Pentakis dodecahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/PentakisDodecahedron.html">Visual Polyhedra: Pentakis dodecahedron</a>
     */
    @Formula(of = "volume", value = "5 * (41 + 25 * sqrt(5)) * a^3 / 36")
    @Formula(of = "surfaceArea", value = "5 * sqrt((421 + 63 * sqrt(5)) / 2) * a^2 / 3")
    PENTAKIS_DODECAHEDRON(ArchimedeanSolidEnum.TRUNCATED_ICOSAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Deltoidal_hexecontahedron">Wikipedia: Deltoidal hexecontahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/DeltoidalHexecontahedron.html">Visual Polyhedra: Deltoidal hexecontahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(29530 + 13204 * sqrt(5)) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "sqrt(10 * (437 + 185 * sqrt(5))) * a^2")
    DELTOIDAL_HEXECONTAHEDRON(ArchimedeanSolidEnum.RHOMBICOSIDODECAHEDRON),
    /**
     * The formulas were calculated by us, see {@link CatalanSolidEnum}.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Disdyakis_triacontahedron">Wikipedia: Disdyakis triacontahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/DisdyakisTriacontahedron.html">Visual Polyhedra: Disdyakis triacontahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(6 * (14765 + 6602 * sqrt(5))) * a^3 / 5")
    @Formula(of = "surfaceArea", value = "3 * sqrt(2 * (1257 + 541 * sqrt(5)) / 5) * a^2")
    DISDYAKIS_TRIACONTAHEDRON(ArchimedeanSolidEnum.TRUNCATED_ICOSIDODECAHEDRON),
    /**
     * The formulas are those of Wikipedia, in its short edge {@code b}, and the {@code t} defined there.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Pentagonal_hexecontahedron">Wikipedia: Pentagonal hexecontahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/LpentagonalHexecontahedron.html">Visual Polyhedra: Pentagonal hexecontahedron</a>
     */
    @Formula(of = "volume", value = "5 * (1 + t) * (2 + 3 * t) * a^3 / ((1 - 2 * t^2) * sqrt(1 - 2 * t))", where = "t = ((44 + 12 * phi * (9 + sqrt(81 * phi - 15)))^(1 / 3) + (44 + 12 * phi * (9 - sqrt(81 * phi - 15)))^(1 / 3) - 4) / 12")
    @Formula(of = "surfaceArea", value = "30 * (2 + 3 * t) * sqrt(1 - t^2) * a^2 / (1 - 2 * t^2)", where = "t = ((44 + 12 * phi * (9 + sqrt(81 * phi - 15)))^(1 / 3) + (44 + 12 * phi * (9 - sqrt(81 * phi - 15)))^(1 / 3) - 4) / 12")
    PENTAGONAL_HEXECONTAHEDRON(ArchimedeanSolidEnum.SNUB_DODECAHEDRON);

    /**
     * The Archimedean solid of which this is the dual.
     */
    private final ArchimedeanSolidEnum dual;

    CatalanSolidEnum(ArchimedeanSolidEnum dual) {
        this.dual = dual;
    }

    /**
     * The faces around each vertex of the dual, by their numbers of sides. A face of this solid has as many sides as
     * there are numbers, and the {@code V} says so.
     */
    public String faceConfiguration() {
        return "V" + dual.vertexConfiguration();
    }

    public int vertices() {
        return dual.faces();
    }

    public int edges() {
        return dual.edges();
    }

    public int faces() {
        return dual.vertices();
    }
}

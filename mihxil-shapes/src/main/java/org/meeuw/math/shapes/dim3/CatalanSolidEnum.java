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

/**
 * The 13 Catalan solids: the duals of the {@link ArchimedeanSolidEnum Archimedean solids}. Their faces are all alike,
 * and are where the vertices of the Archimedean solid are; their vertices are where its faces are. So they have as many
 * faces as it has vertices, as many vertices as it has faces, and as many edges. Which is the dual of which is from the
 * table in the article on Wikipedia.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Catalan_solid#List_of_Catalan_solids_and_their_duals">Wikipedia: Catalan solid</a>
 * @since 1.1
 */
@Getter
public enum CatalanSolidEnum {
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_tetrahedron">Wikipedia: Triakis tetrahedron</a>
     */
    TRIAKIS_TETRAHEDRON(ArchimedeanSolidEnum.TRUNCATED_TETRAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_dodecahedron">Wikipedia: Rhombic dodecahedron</a>
     */
    RHOMBIC_DODECAHEDRON(ArchimedeanSolidEnum.CUBOCTAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_octahedron">Wikipedia: Triakis octahedron</a>
     */
    TRIAKIS_OCTAHEDRON(ArchimedeanSolidEnum.TRUNCATED_CUBE),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Tetrakis_hexahedron">Wikipedia: Tetrakis hexahedron</a>
     */
    TETRAKIS_HEXAHEDRON(ArchimedeanSolidEnum.TRUNCATED_OCTAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Deltoidal_icositetrahedron">Wikipedia: Deltoidal icositetrahedron</a>
     */
    DELTOIDAL_ICOSITETRAHEDRON(ArchimedeanSolidEnum.RHOMBICUBOCTAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Disdyakis_dodecahedron">Wikipedia: Disdyakis dodecahedron</a>
     */
    DISDYAKIS_DODECAHEDRON(ArchimedeanSolidEnum.TRUNCATED_CUBOCTAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Pentagonal_icositetrahedron">Wikipedia: Pentagonal icositetrahedron</a>
     */
    PENTAGONAL_ICOSITETRAHEDRON(ArchimedeanSolidEnum.SNUB_CUBE),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombic_triacontahedron">Wikipedia: Rhombic triacontahedron</a>
     */
    RHOMBIC_TRIACONTAHEDRON(ArchimedeanSolidEnum.ICOSIDODECAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Triakis_icosahedron">Wikipedia: Triakis icosahedron</a>
     */
    TRIAKIS_ICOSAHEDRON(ArchimedeanSolidEnum.TRUNCATED_DODECAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Pentakis_dodecahedron">Wikipedia: Pentakis dodecahedron</a>
     */
    PENTAKIS_DODECAHEDRON(ArchimedeanSolidEnum.TRUNCATED_ICOSAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Deltoidal_hexecontahedron">Wikipedia: Deltoidal hexecontahedron</a>
     */
    DELTOIDAL_HEXECONTAHEDRON(ArchimedeanSolidEnum.RHOMBICOSIDODECAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Disdyakis_triacontahedron">Wikipedia: Disdyakis triacontahedron</a>
     */
    DISDYAKIS_TRIACONTAHEDRON(ArchimedeanSolidEnum.TRUNCATED_ICOSIDODECAHEDRON),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Pentagonal_hexecontahedron">Wikipedia: Pentagonal hexecontahedron</a>
     */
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

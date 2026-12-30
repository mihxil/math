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
 * The 13 Archimedean solids: the convex polyhedra, other than the {@link PlatonicSolidEnum Platonic solids}, prisms and
 * antiprisms, whose faces are regular polygons and whose vertices are all alike. The numbers of vertices, edges and faces
 * and the vertex configurations (the faces around a vertex) are from the table in the article on Wikipedia.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Archimedean_solid#Polyhedra">Wikipedia: Archimedean solid</a>
 * @since 1.1
 */
@Getter
public enum ArchimedeanSolidEnum {
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_tetrahedron">Wikipedia: Truncated tetrahedron</a>
     */
    @Formula(of = "volume", value = "23 * sqrt(2) * a^3 / 12")
    @Formula(of = "surfaceArea", value = "7 * sqrt(3) * a^2")
    TRUNCATED_TETRAHEDRON("3.6.6", 12, 18, 8),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Cuboctahedron">Wikipedia: Cuboctahedron</a>
     */
    @Formula(of = "volume", value = "5 * sqrt(2) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "(6 + 2 * sqrt(3)) * a^2")
    CUBOCTAHEDRON("3.4.3.4", 12, 24, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_cube">Wikipedia: Truncated cube</a>
     */
    @Formula(of = "volume", value = "(21 + 14 * sqrt(2)) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "2 * (6 + 6 * sqrt(2) + sqrt(3)) * a^2")
    TRUNCATED_CUBE("3.8.8", 24, 36, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_octahedron">Wikipedia: Truncated octahedron</a>
     */
    @Formula(of = "volume", value = "8 * sqrt(2) * a^3")
    @Formula(of = "surfaceArea", value = "(6 + 12 * sqrt(3)) * a^2")
    TRUNCATED_OCTAHEDRON("4.6.6", 24, 36, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombicuboctahedron">Wikipedia: Rhombicuboctahedron</a>
     */
    @Formula(of = "volume", value = "(12 + 10 * sqrt(2)) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "(18 + 2 * sqrt(3)) * a^2")
    RHOMBICUBOCTAHEDRON("3.4.4.4", 24, 48, 26),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_cuboctahedron">Wikipedia: Truncated cuboctahedron</a>
     */
    @Formula(of = "volume", value = "(22 + 14 * sqrt(2)) * a^3")
    @Formula(of = "surfaceArea", value = "12 * (2 + sqrt(2) + sqrt(3)) * a^2")
    TRUNCATED_CUBOCTAHEDRON("4.6.8", 48, 72, 26),
    /**
     * The volume is that of Wikipedia, in the tribonacci constant {@code t}, which is written out as in the
     * article about it.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Snub_cube">Wikipedia: Snub cube</a>
     * @see <a href="https://en.wikipedia.org/wiki/Tribonacci_ratio">Wikipedia: Tribonacci ratio</a>
     */
    @Formula(of = "volume", value = "(8 * t + 6) * a^3 / (3 * sqrt(2 * (t^2 - 3)))", where = "t = (1 + (19 + 3 * sqrt(33))^(1 / 3) + (19 - 3 * sqrt(33))^(1 / 3)) / 3")
    @Formula(of = "surfaceArea", value = "(6 + 8 * sqrt(3)) * a^2", where = "t = (1 + (19 + 3 * sqrt(33))^(1 / 3) + (19 - 3 * sqrt(33))^(1 / 3)) / 3")
    SNUB_CUBE("3.3.3.3.4", 24, 60, 38),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Icosidodecahedron">Wikipedia: Icosidodecahedron</a>
     */
    @Formula(of = "volume", value = "(45 + 17 * sqrt(5)) * a^3 / 6")
    @Formula(of = "surfaceArea", value = "(5 * sqrt(3) + 3 * sqrt(25 + 10 * sqrt(5))) * a^2")
    ICOSIDODECAHEDRON("3.5.3.5", 30, 60, 32),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_dodecahedron">Wikipedia: Truncated dodecahedron</a>
     */
    @Formula(of = "volume", value = "5 * (99 + 47 * sqrt(5)) * a^3 / 12")
    @Formula(of = "surfaceArea", value = "5 * (sqrt(3) + 6 * sqrt(5 + 2 * sqrt(5))) * a^2")
    TRUNCATED_DODECAHEDRON("3.10.10", 60, 90, 32),
    /**
     * The surface area is that of Wikipedia, simplified by us.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_icosahedron">Wikipedia: Truncated icosahedron</a>
     */
    @Formula(of = "volume", value = "(125 + 43 * sqrt(5)) * a^3 / 4")
    @Formula(of = "surfaceArea", value = "(30 * sqrt(3) + 15 * sqrt(1 + 2 / sqrt(5))) * a^2")
    TRUNCATED_ICOSAHEDRON("5.6.6", 60, 90, 32),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombicosidodecahedron">Wikipedia: Rhombicosidodecahedron</a>
     */
    @Formula(of = "volume", value = "(60 + 29 * sqrt(5)) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "(30 + 5 * sqrt(3) + 3 * sqrt(25 + 10 * sqrt(5))) * a^2")
    RHOMBICOSIDODECAHEDRON("3.4.5.4", 60, 120, 62),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_icosidodecahedron">Wikipedia: Truncated icosidodecahedron</a>
     */
    @Formula(of = "volume", value = "(95 + 50 * sqrt(5)) * a^3")
    @Formula(of = "surfaceArea", value = "30 * (1 + sqrt(3) + sqrt(5 + 2 * sqrt(5))) * a^2")
    TRUNCATED_ICOSIDODECAHEDRON("4.6.10", 120, 180, 62),
    /**
     * The volume is that of Visual Polyhedra, for edge 1, in the {@code x} defined there.
     *
     * @see <a href="https://en.wikipedia.org/wiki/Snub_dodecahedron">Wikipedia: Snub dodecahedron</a>
     * @see <a href="https://dmccooey.com/polyhedra/LsnubDodecahedron.html">Visual Polyhedra: Snub dodecahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(5 * (3 * x^2 * (157 + 201 * phi) + 21 * x * (31 + 58 * phi) + 209 * (2 + 3 * phi))) * a^3 / 6", where = "x = ((phi + sqrt(phi - 5 / 27)) / 2)^(1 / 3) + ((phi - sqrt(phi - 5 / 27)) / 2)^(1 / 3)")
    @Formula(of = "surfaceArea", value = "(20 * sqrt(3) + 3 * sqrt(25 + 10 * sqrt(5))) * a^2", where = "x = ((phi + sqrt(phi - 5 / 27)) / 2)^(1 / 3) + ((phi - sqrt(phi - 5 / 27)) / 2)^(1 / 3)")
    SNUB_DODECAHEDRON("3.3.3.3.5", 60, 150, 92);

    /**
     * The faces around each vertex, by their numbers of sides.
     */
    private final String vertexConfiguration;
    private final int vertices;
    private final int edges;
    private final int faces;

    ArchimedeanSolidEnum(String vertexConfiguration, int vertices, int edges, int faces) {
        this.vertexConfiguration = vertexConfiguration;
        this.vertices = vertices;
        this.edges = edges;
        this.faces = faces;
    }
}

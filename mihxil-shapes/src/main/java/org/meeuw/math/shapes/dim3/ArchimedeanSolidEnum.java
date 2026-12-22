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
    TRUNCATED_TETRAHEDRON("3.6.6", 12, 18, 8),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Cuboctahedron">Wikipedia: Cuboctahedron</a>
     */
    CUBOCTAHEDRON("3.4.3.4", 12, 24, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_cube">Wikipedia: Truncated cube</a>
     */
    TRUNCATED_CUBE("3.8.8", 24, 36, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_octahedron">Wikipedia: Truncated octahedron</a>
     */
    TRUNCATED_OCTAHEDRON("4.6.6", 24, 36, 14),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombicuboctahedron">Wikipedia: Rhombicuboctahedron</a>
     */
    RHOMBICUBOCTAHEDRON("3.4.4.4", 24, 48, 26),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_cuboctahedron">Wikipedia: Truncated cuboctahedron</a>
     */
    TRUNCATED_CUBOCTAHEDRON("4.6.8", 48, 72, 26),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Snub_cube">Wikipedia: Snub cube</a>
     */
    SNUB_CUBE("3.3.3.3.4", 24, 60, 38),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Icosidodecahedron">Wikipedia: Icosidodecahedron</a>
     */
    ICOSIDODECAHEDRON("3.5.3.5", 30, 60, 32),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_dodecahedron">Wikipedia: Truncated dodecahedron</a>
     */
    TRUNCATED_DODECAHEDRON("3.10.10", 60, 90, 32),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_icosahedron">Wikipedia: Truncated icosahedron</a>
     */
    TRUNCATED_ICOSAHEDRON("5.6.6", 60, 90, 32),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Rhombicosidodecahedron">Wikipedia: Rhombicosidodecahedron</a>
     */
    RHOMBICOSIDODECAHEDRON("3.4.5.4", 60, 120, 62),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Truncated_icosidodecahedron">Wikipedia: Truncated icosidodecahedron</a>
     */
    TRUNCATED_ICOSIDODECAHEDRON("4.6.10", 120, 180, 62),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Snub_dodecahedron">Wikipedia: Snub dodecahedron</a>
     */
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

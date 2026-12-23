package org.meeuw.math.shapes.dim3;

import org.meeuw.math.Formula;


/**
 * There exist exactly five convex regular polyhedra, known as the Platonic solids.
 * @see PlatonicSolid
 */
public enum PlatonicSolidEnum {
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Tetrahedron">Wikipedia: Tetrahedron</a>
     */
    @Formula(of = "volume", value = "a^3 / (6 * sqrt(2))")
    @Formula(of = "surfaceArea", value = "sqrt(3) * a^2")
    TETRAHEDRON(3, 3),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Cube">Wikipedia: Cube</a>
     */
    @Formula(of = "volume", value = "a^3")
    @Formula(of = "surfaceArea", value = "6 * a^2")
    CUBE(4, 3),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Octahedron">Wikipedia: Octahedron</a>
     */
    @Formula(of = "volume", value = "sqrt(2) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "2 * sqrt(3) * a^2")
    OCTAHEDRON(3, 4),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_dodecahedron">Wikipedia: Regular dodecahedron</a>
     */
    @Formula(of = "volume", value = "(15 + 7 * sqrt(5)) * a^3 / 4")
    @Formula(of = "surfaceArea", value = "3 * sqrt(25 + 10 * sqrt(5)) * a^2")
    DODECAHEDRON(5, 3),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_icosahedron">Wikipedia: Regular icosahedron</a>
     */
    @Formula(of = "volume", value = "5 * (3 + sqrt(5)) * a^3 / 12")
    @Formula(of = "surfaceArea", value = "5 * sqrt(3) * a^2")
    ICOSAHEDRON(3, 5);

    private final int faces;
    private final int vertices;
    private final int edges;

    private final int p;
    private final int q;


    PlatonicSolidEnum(int p, int q) {
        this.faces = 4 * q / (4 - (p - 2) * (q - 2));
        this.vertices = 4 * p / (4 - (p - 2) * (q - 2));
        this.edges = 2 * p * q / (4 - (p - 2) * (q - 2));
        this.p = p;
        this.q = q;
    }

    public int faces() {
        return faces;
    }

    public int vertices() {
        return vertices;
    }

    public int edges() {
        return edges;
    }

    /**
     * Number of edges per face
     */
    public int p() {
        return p;
    }
    /**
     * Number of faces meeting at each vertex
     */
    public int q() {
        return q;
    }

    public String toString() {
        return String.format("{%d,%d}", p, q);
    }
}

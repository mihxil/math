package org.meeuw.math.shapes.dim3;

import org.meeuw.math.Formula;


/**
 * There exist exactly five convex regular polyhedra, known as the Platonic solids.
 * @see PlatonicSolid
 */
public enum PlatonicSolidEnum {
    /**
     * The radii in the table of the Platonic solids are for edge 2, so we halved them.
     * @see <a href="https://en.wikipedia.org/wiki/Tetrahedron">Wikipedia: Tetrahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Table_of_polyhedron_dihedral_angles">Wikipedia: Table of polyhedron dihedral angles</a>
     * @see <a href="https://en.wikipedia.org/wiki/Platonic_solid#Radii,_area,_and_volume">Wikipedia: Platonic solid, Radii, area, and volume</a>
     */
    @Formula(of = "volume", value = "a^3 / (6 * sqrt(2))")
    @Formula(of = "surfaceArea", value = "sqrt(3) * a^2")
    @Formula(of = "dihedralAngle", value = "acos(1 / 3)")
    @Formula(of = "inradius", value = "a / sqrt(24)")
    @Formula(of = "circumradius", value = "sqrt(6) * a / 4")
    TETRAHEDRON(3, 3),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Cube">Wikipedia: Cube</a>
     * @see <a href="https://en.wikipedia.org/wiki/Table_of_polyhedron_dihedral_angles">Wikipedia: Table of polyhedron dihedral angles</a>
     */
    @Formula(of = "volume", value = "a^3")
    @Formula(of = "surfaceArea", value = "6 * a^2")
    @Formula(of = "dihedralAngle", value = "pi / 2")
    @Formula(of = "inradius", value = "a / 2")
    @Formula(of = "circumradius", value = "sqrt(3) * a / 2")
    CUBE(4, 3),
    /**
     * The radii in the table of the Platonic solids are for edge 2, so we halved them.
     * @see <a href="https://en.wikipedia.org/wiki/Octahedron">Wikipedia: Octahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Table_of_polyhedron_dihedral_angles">Wikipedia: Table of polyhedron dihedral angles</a>
     * @see <a href="https://en.wikipedia.org/wiki/Platonic_solid#Radii,_area,_and_volume">Wikipedia: Platonic solid, Radii, area, and volume</a>
     */
    @Formula(of = "volume", value = "sqrt(2) * a^3 / 3")
    @Formula(of = "surfaceArea", value = "2 * sqrt(3) * a^2")
    @Formula(of = "dihedralAngle", value = "acos(-1 / 3)")
    @Formula(of = "inradius", value = "sqrt(6) * a / 6")
    @Formula(of = "circumradius", value = "sqrt(2) * a / 2")
    OCTAHEDRON(3, 4),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_dodecahedron">Wikipedia: Regular dodecahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Table_of_polyhedron_dihedral_angles">Wikipedia: Table of polyhedron dihedral angles</a>
     */
    @Formula(of = "volume", value = "(15 + 7 * sqrt(5)) * a^3 / 4")
    @Formula(of = "surfaceArea", value = "3 * sqrt(25 + 10 * sqrt(5)) * a^2")
    @Formula(of = "dihedralAngle", value = "acos(-sqrt(5) / 5)")
    @Formula(of = "inradius", value = "sqrt(sqrt(5) * ((1 + sqrt(5)) / 2)^5 / 20) * a")
    @Formula(of = "circumradius", value = "sqrt(3) * (1 + sqrt(5)) * a / 4")
    DODECAHEDRON(5, 3),
    /**
     * @see <a href="https://en.wikipedia.org/wiki/Regular_icosahedron">Wikipedia: Regular icosahedron</a>
     * @see <a href="https://en.wikipedia.org/wiki/Table_of_polyhedron_dihedral_angles">Wikipedia: Table of polyhedron dihedral angles</a>
     */
    @Formula(of = "volume", value = "5 * (3 + sqrt(5)) * a^3 / 12")
    @Formula(of = "surfaceArea", value = "5 * sqrt(3) * a^2")
    @Formula(of = "dihedralAngle", value = "acos(-sqrt(5) / 3)")
    @Formula(of = "inradius", value = "((1 + sqrt(5)) / 2)^2 * a / (2 * sqrt(3))")
    @Formula(of = "circumradius", value = "sqrt(((1 + sqrt(5)) / 2)^2 + 1) * a / 2")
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

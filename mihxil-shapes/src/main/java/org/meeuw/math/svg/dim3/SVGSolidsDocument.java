package org.meeuw.math.svg.dim3;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.*;
import java.util.function.Consumer;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.shapes.Located;
import org.meeuw.math.shapes.dim3.*;
import org.meeuw.math.shapes.dim3.projection.CentralProjection;
import org.meeuw.math.shapes.dim3.projection.Projection;
import org.meeuw.math.svg.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * An SVG document with solids. Points in space are {@link #projection() projected} on the paper (the plane
 * {@code z = 0}), relative to the {@link #origin()}, which is translated to the given place in the image.
 */
@SuperBuilder
public class SVGSolidsDocument<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>
    > extends SVGDocument<E, C> {

    @Getter
    private final RectangularCuboid<E, C> size;

    @Getter
    private final FieldVector3<E, C> origin;

    private final @Nullable Projection<C, C> projection;

    private final @Nullable FieldVector3<E, C> light;

    private final @Nullable String lightColor;

    /**
     * While building the document: how each polyhedron that stands still hides others.
     */
    private Map<SVGSolidGroup<E, C>, Occluder> occluders;


    private SVGSolidsDocument(
        String stroke,
        float textSize,
        SVGMetadata metadata,
        List<? extends SVGGroup<E, C>> groups,
        List<? extends Located<E, C, ?>> shapes,
        RectangularCuboid<E, C> size,
        FieldVector3<E, C>  origin,
        @Nullable Projection<C, C> projection,
        @Nullable FieldVector3<E, C> light,
        @Nullable String lightColor
        ) {
        super(stroke, textSize, metadata, groups, shapes);
        this.size = size;
        this.origin = origin == null ?  size.asVector().dividedBy(2) :origin;
        this.projection = projection;
        this.light = light;
        this.lightColor = lightColor;
    }

    public SVGSolidsDocument<E, C> withSize(RectangularCuboid<E, C> size) {
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    public SVGSolidsDocument<E, C> withOrigin(FieldVector3<E, C> origin) {
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    /**
     * @param metadata what the document says about itself
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> withMetadata(SVGMetadata metadata) {
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    /**
     * @param light the direction the light comes from (y points down, and z to the eye); its length doesn't matter
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> withLight(FieldVector3<E, C> light) {
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    /**
     * @param lightColor the color of the light, as {@code #rgb} or {@code #rrggbb}; white, the default, only darkens
     * what is turned away from it, another color also colors what is turned to it
     * @throws IllegalArgumentException if it is no such color
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> withLightColor(String lightColor) {
        Drawing.Shade.of(lightColor);
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    /**
     * How the light shades surfaces, by its {@link #withLightColor(String) color}.
     */
    Drawing.Shade shade() {
        return lightColor == null ? Drawing.Shade.WHITE : Drawing.Shade.of(lightColor);
    }

    /**
     * The direction the light comes from, with length 1: as {@link #withLight(FieldVector3) set}, or else from the
     * upper left, in front.
     */
    double[] lightDirection() {
        double[] l = light == null ? Drawing.LIGHT : Drawing.doubles(light);
        double length = Math.sqrt(l[0] * l[0] + l[1] * l[1] + l[2] * l[2]);
        if (length == 0) {
            throw new IllegalArgumentException("The light has no direction");
        }
        return new double[]{l[0] / length, l[1] / length, l[2] / length};
    }

    /**
     * @param projection how to project points in space on the paper
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> withProjection(Projection<C, C> projection) {
        return new SVGSolidsDocument<>(stroke, textSize, metadata, groups, shapes, size, origin, projection, light, lightColor);
    }

    /**
     * How points in space (relative to the {@link #origin()}) are projected on the paper. If none was set, this is a
     * {@link CentralProjection} from an eye right in front of the origin, at a distance of twice the largest of the width
     * and the height of the {@link #size()}. That distance is our own choice: close enough to see the perspective, and
     * far enough to not distort it much.
     *
     * @since 1.1
     */
    public Projection<C, C> projection() {
        if (projection != null) {
            return projection;
        }
        C width = size.width().complete();
        C height = size.height().complete();
        C distance = (width.compareTo(height) >= 0 ? width : height).times(2);
        C zero = width.getStructure().zero();
        return new CentralProjection<>(FieldVector3.of(zero, zero, distance));
    }

    /**
     * Creates a DOM Document with the SVG root element and all groups added to this document.
     */
    @Override
    public Document buildDocument() {
        Document document = SVG.DOCUMENT_BUILDER.newDocument();
        Element root = root(document);
        root.setAttribute("width", String.valueOf(size.width().doubleValue()));
        root.setAttribute("height", String.valueOf(size.height().doubleValue()));
        Element parentG = SVG.createElement(document, "g");
        parentG.setAttribute("transform",  "translate(" + origin().getX() + "," + origin().getY() + ")");
        document.getDocumentElement().appendChild(parentG);
        occluders = new IdentityHashMap<>();
        Projection<C, C> projection = projection();
        for (SVGGroup<E, C> group : groups) {
            if (group instanceof SVGSolidGroup<E, C> solid) {
                Occluder occluder = solid.occluder(projection);
                if (occluder != null) {
                    occluders.put(solid, occluder);
                }
            }
        }
        try {
            for (SVGGroup<E, C> group : drawingOrder()) {
                group.accept(this, parentG);
            }
        } finally {
            occluders = null;
        }

        return document;
    }

    /**
     * The groups in the order to draw them: as they were added, except that the solids (polyhedra, spheres) are drawn
     * from far to near, so that nearer ones are drawn over farther ones.
     */
    private List<SVGGroup<E, C>> drawingOrder() {
        Projection<C, C> projection = projection();
        List<SVGGroup<E, C>> result = new ArrayList<>(groups);
        List<Integer> slots = new ArrayList<>();
        List<SVGSolidGroup<E, C>> solids = new ArrayList<>();
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i) instanceof SVGSolidGroup<E, C> solid) {
                slots.add(i);
                solids.add(solid);
            }
        }
        solids.sort(Comparator.comparingDouble((SVGSolidGroup<E, C> p) -> p.distance(projection)).reversed());
        for (int i = 0; i < slots.size(); i++) {
            result.set(slots.get(i), solids.get(i));
        }
        return result;
    }

    /**
     * How the other solids hide what is behind them: the spheres, and the polyhedra that stand still.
     */
    List<Occluder> occluders(SVGSolidGroup<E, C> self) {
        if (occluders == null) {
            return List.of();
        }
        List<Occluder> result = new ArrayList<>();
        occluders.forEach((solid, occluder) -> {
            if (solid != self) {
                result.add(occluder);
            }
        });
        return result;
    }

    /**
     * How a kind of solid is drawn: gives the builder of its drawing, see {@link #register}.
     *
     * @since 1.1
     */
    @FunctionalInterface
    public interface SolidDrawing {
        /**
         * @param solid a solid of the kind this drawing was {@link #register registered} for
         * @return the builder of its drawing, with the solid already set
         */
        <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> builder(
            LocatedSolid<E, C, ? extends Solid<E, C>> solid);
    }

    private static final DrawingRegistry<SolidDrawing> DRAWINGS = new DrawingRegistry<>(Solid.class);

    static {
        register(Sphere.class, SVGSolidsDocument::sphere);
        register(Ellipsoid.class, SVGSolidsDocument::ellipsoid);
        register(Torus.class, SVGSolidsDocument::torus);
        register(Cylinder.class, SVGSolidsDocument::revolution);
        register(Cone.class, SVGSolidsDocument::revolution);
        register(ConicalFrustum.class, SVGSolidsDocument::revolution);
        register(Polyhedron.class, SVGSolidsDocument::polyhedron);
    }

    /**
     * Registers how to draw a kind of solid in {@link #addSolid}: spheres, ellipsoids, tori, cylinders, cones, conical frusta
     * and polyhedra are registered already, see {@link DrawingRegistry}.
     *
     * @param type the class or interface of the solids, a {@link Solid}
     * @param drawing how to draw them; it replaces the drawing registered for the type before, if any
     * @throws IllegalArgumentException if the type is not a {@link Solid}
     * @since 1.1
     */
    public static void register(Class<?> type, SolidDrawing drawing) {
        DRAWINGS.register(type, drawing);
    }

    @SuppressWarnings("unchecked")
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> sphere(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGSphere.<E, C>builder()
            .sphere((LocatedSolid<E, C, Sphere<E, C>>) solid);
    }

    @SuppressWarnings("unchecked")
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> torus(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGTorus.<E, C>builder()
            .torus((LocatedSolid<E, C, Torus<E, C>>) solid);
    }

    @SuppressWarnings("unchecked")
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> ellipsoid(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGEllipsoid.<E, C>builder()
            .ellipsoid((LocatedSolid<E, C, Ellipsoid<E, C>>) solid);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> revolution(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGSolidOfRevolution.<E, C>builder()
            .solid(solid);
    }

    @SuppressWarnings("unchecked")
    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidBuilder<E, C, ?> polyhedron(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid) {
        return SVGPolyhedron.<E, C>builder()
            .polyhedron((LocatedSolid<E, C, ? extends Polyhedron<E, C>>) solid);
    }

    /**
     * Adds any solid, with the settings that all solids have, as the drawing {@link #register registered} for its
     * kind: a {@link SVGSphere}, a {@link SVGEllipsoid}, a {@link SVGTorus}, a {@link SVGSolidOfRevolution} (cylinders, cones and conical frusta) or a
     * {@link SVGPolyhedron}. The settings of only one kind of solid are set with {@link SVGSphere#settings},
     * {@link SVGSolidOfRevolution#settings} and {@link SVGPolyhedron#settings}, or by checking the kind of the builder,
     * like {@code if (builder instanceof SVGSolidOfRevolution.Builder<?, ?> revolution)}.
     *
     * @throws IllegalArgumentException if no drawing is registered for the kind of solid
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> addSolid(
        LocatedSolid<E, C, ? extends Solid<E, C>> solid,
        Consumer<SVGSolidBuilder<E, C, ?>> consumer) {
        SolidDrawing drawing = DRAWINGS.get(solid.shape().getClass())
            .orElseThrow(() -> new IllegalArgumentException("Cannot draw " + solid.shape()));
        SVGSolidBuilder<E, C, ?> builder = drawing.builder(solid);
        consumer.accept(builder);
        add(solid, builder.build());
        return this;
    }

    /**
     * Adds a solid at the origin, with no settings.
     *
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> addSolid(Solid<E, C> solid) {
        return addSolid(LocatedSolid.atOrigin(solid), builder -> {});
    }

    /**
     * Adds a grid on the back, the floor and the left side of the {@link #size()}, see {@link SVGCuboidGrid}.
     * @since 1.1
     */
    public SVGSolidsDocument<E, C> addGrid(Consumer<SVGCuboidGrid.Builder<E, C>> gridConsumer) {
        SVGCuboidGrid.Builder<E, C> gridBuilder = SVGCuboidGrid.<E, C>builder();
        gridConsumer.accept(gridBuilder);
        add(null, gridBuilder.build());
        return this;
    }

    @Override
    public SVGSolidsDocument<E, C> addInfo(Consumer<SVGInfo.Builder<E, C>> infoConsumer) {
        super.addInfo(infoConsumer);
        return this;
    }

    @Override
    public SVGSolidsDocument<E, C> addInfo() {
        super.addInfo();
        return this;
    }
}

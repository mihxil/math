package org.meeuw.math.svg.dim2;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.*;
import org.meeuw.math.abstractalgebra.dim2.FieldVector2;
import org.meeuw.math.shapes.Located;
import org.meeuw.math.shapes.dim2.*;
import org.meeuw.math.svg.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

@SuperBuilder
public class SVGFiguresDocument <
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    extends SVGDocument<E, C> {

    @Getter
    private final Rectangle<E, C> size;

    @Getter
    private final FieldVector2<E, C> origin;

    private SVGFiguresDocument(
        String stroke,
        float textSize,
        SVGMetadata metadata,
        Rectangle<E, C> size,
        FieldVector2<E, C> origin,
        List<? extends SVGGroup<E, C>> groups,
        List<? extends Located<E, C, ?>> shapes
        ) {
        super(stroke, textSize, metadata, groups, shapes);
        this.size = size;
        this.origin = origin == null ? size.asVector().dividedBy(2L) : origin;
    }

    public SVGFiguresDocument<E, C> withSize(Rectangle<E, C> size) {
        return new SVGFiguresDocument<>(stroke, textSize, metadata, size, origin, groups, shapes);
    }

    public SVGFiguresDocument<E, C> withOrigin(FieldVector2<E, C> origin) {
        return new SVGFiguresDocument<>(stroke, textSize, metadata, size, origin, groups, shapes);
    }

    /**
     * @param metadata what the document says about itself
     * @since 1.1
     */
    public SVGFiguresDocument<E, C> withMetadata(SVGMetadata metadata) {
        return new SVGFiguresDocument<>(stroke, textSize, metadata, size, origin, groups, shapes);
    }

    /**
     * Adds a figure, and the figure as it is placed to what the info is about.
     */
    private void add(SVGFigure<E, C, ?> figure) {
        add(figure.located(), figure);
    }

    /**
     * Creates a DOM Document with the SVG root element and all groups added to this document.
     */
    @Override
    public Document buildDocument() {
        Document document = SVG.DOCUMENT_BUILDER.newDocument();
        Element root = root(document);
        root.setAttribute("width", String.valueOf(size.width().longValue()));
        root.setAttribute("height", size.height().toString());
        Element parentG = SVG.createElement(document, "g");
        if (origin != null) {
            parentG.setAttribute("transform", "translate(" + origin.getX() + "," + origin.getY() + ")");
        }
        document.getDocumentElement().appendChild(parentG);
        for (SVGGroup<E, C> group : groups) {
            group.accept(this, parentG);
        }

        return document;
    }

    public SVGFiguresDocument<E, C> addGrid(Consumer<SVGGrid.Builder<E, C>> gridConsumer) {
        SVGGrid.Builder<E, C> gridBuilder = SVGGrid.<E, C>builder();
        gridConsumer.accept(gridBuilder);
        add(null, gridBuilder.build());
        return this;
    }

    public SVGFiguresDocument<E, C> addGrid() {
        return addGrid((builder) -> {});
    }

    public  SVGFiguresDocument<E, C> addInfo(
            Consumer<SVGInfo.Builder<E, C>> infoConsumer) {
        SVGInfo.Builder<E, C> infoBuilder = SVGInfo.<E, C>builder();
        infoConsumer.accept(infoBuilder);
        add(null, infoBuilder.build());
        return this;
    }

    public  SVGFiguresDocument<E, C> addInfo() {
        return addInfo((builder) -> {});
    }

    /**
     * How a kind of figure is drawn: gives the builder of its drawing, see {@link #register}.
     *
     * @since 1.1
     */
    @FunctionalInterface
    public interface FigureDrawing {
        /**
         * @param figure a figure of the kind this drawing was {@link #register registered} for
         * @return the builder of its drawing, with the figure already set
         */
        <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> builder(Figure<E, C> figure);
    }

    private static final DrawingRegistry<FigureDrawing> DRAWINGS = new DrawingRegistry<>(Figure.class);

    static {
        register(Circle.class, SVGFiguresDocument::circle);
        register(Ellipse.class, SVGFiguresDocument::ellipse);
        register(RegularPolygon.class, SVGFiguresDocument::regularPolygon);
        register(Polygon.class, SVGFiguresDocument::polygon);
        register(OutlinedFigure.class, SVGFiguresDocument::outlinedFigure);
    }

    /**
     * Registers how to draw a kind of figure in {@link #addFigure}: circles, ellipses, regular polygons, polygons and
     * outlined figures are registered already, see {@link DrawingRegistry}.
     *
     * @param type the class or interface of the figures, a {@link Figure}
     * @param drawing how to draw them; it replaces the drawing registered for the type before, if any
     * @throws IllegalArgumentException if the type is not a {@link Figure}
     * @since 1.1
     */
    public static void register(Class<?> type, FigureDrawing drawing) {
        DRAWINGS.register(type, drawing);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> circle(Figure<E, C> figure) {
        return SVGCircle.<E, C>builder()
            .circle((Circle<E, C>) figure);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> ellipse(Figure<E, C> figure) {
        return SVGEllipse.<E, C>builder()
            .ellipse((Ellipse<E, C>) figure);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> regularPolygon(Figure<E, C> figure) {
        return SVGRegularPolygon.<E, C>regularPolygonBuilder()
            .polygon((RegularPolygon<E, C>) figure);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> polygon(Figure<E, C> figure) {
        return SVGPolygon.<E, C, Polygon<E, C>>builder()
            .polygon((Polygon<E, C>) figure);
    }

    private static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFigureBuilder<E, C, ?> outlinedFigure(Figure<E, C> figure) {
        return SVGOutlinedFigure.<E, C>builder()
            .figure((OutlinedFigure<E, C>) figure);
    }

    /**
     * Adds any figure, with the settings that all figures have, as the drawing {@link #register registered} for its
     * kind: a {@link SVGCircle}, {@link SVGEllipse}, {@link SVGRegularPolygon}, {@link SVGPolygon} or
     * {@link SVGOutlinedFigure}. The settings of only one kind of figure are set with {@link SVGPolygon#settings} and
     * {@link SVGRegularPolygon#regularPolygonSettings}, or by checking the kind of the builder, like
     * {@code if (builder instanceof SVGPolygon.Builder<?, ?, ?> polygon)}.
     *
     * @throws IllegalArgumentException if no drawing is registered for the kind of figure
     * @since 1.1
     */
    public SVGFiguresDocument<E, C> addFigure(Figure<E, C> figure, Consumer<SVGFigureBuilder<E, C, ?>> consumer) {
        FigureDrawing drawing = DRAWINGS.get(figure.getClass())
            .orElseThrow(() -> new IllegalArgumentException("Cannot draw " + figure));
        SVGFigureBuilder<E, C, ?> builder = drawing.builder(figure);
        consumer.accept(builder);
        add(builder.build());
        return this;
    }

    /**
     * Adds a figure, with no settings.
     *
     * @since 1.1
     */
    public SVGFiguresDocument<E, C> addFigure(Figure<E, C> figure) {
        return addFigure(figure, builder -> {});
    }

}

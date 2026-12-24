package org.meeuw.math.svg;

import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarField;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.bigdecimals.BigDecimalElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.shapes.Located;
import org.meeuw.math.svg.dim2.SVGFiguresDocument;
import org.meeuw.math.svg.dim3.SVGSolidsDocument;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

@SuperBuilder
public abstract class SVGDocument<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>> {

    @Getter
    @lombok.Builder.Default
    protected final String stroke = "black";

    @Getter
    @lombok.Builder.Default
    protected final float textSize = 4;

    /**
     * What the document says about itself, see {@link SVGMetadata}.
     *
     * @since 1.1
     */
    @Getter
    @lombok.Builder.Default
    protected final SVGMetadata metadata = SVGMetadata.EMPTY;

    @Getter
    protected final List<SVGGroup<E, C>> groups = new ArrayList<>();

    /**
     * The shapes that are drawn, as they are placed: what the {@link SVGInfo info} is about.
     */
    @Getter
    protected final List<Located<E, C, ?>> shapes = new ArrayList<>();


    protected SVGDocument(
        String stroke,
        float textSize,
        SVGMetadata metadata,
        List<? extends SVGGroup<E, C>> groups,
        List<? extends Located<E, C, ?>> shapes
        ) {
        this.stroke = stroke;
        this.textSize = textSize;
        this.metadata = metadata == null ? SVGMetadata.EMPTY : metadata;
        this.groups.addAll(groups);
        this.shapes.addAll(shapes);
    }

    public static SVGFiguresDocument<RationalNumber, BigDecimalElement> default2DDocument() {
        return SVGFiguresDocument.<RationalNumber, BigDecimalElement>builder().build();
    }

    public static SVGSolidsDocument<RationalNumber, BigDecimalElement> default3DDocument() {
        return SVGSolidsDocument.<RationalNumber, BigDecimalElement>builder().build();
    }

    /**
     * A document of figures in the plane, for figures with elements of the given field, like
     * {@link #default2DDocument()} for rational numbers.
     *
     * @param field the field of the elements, e.g. {@code RealField.INSTANCE} to calculate with doubles
     * @since 1.1
     */
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGFiguresDocument<E, C> default2DDocument(ScalarField<E, C> field) {
        return SVGFiguresDocument.<E, C>builder().build();
    }

    /**
     * A document of solids, for solids with elements of the given field, like {@link #default3DDocument()} for
     * rational numbers.
     *
     * @param field the field of the elements, e.g. {@code RealField.INSTANCE} to calculate with doubles
     * @since 1.1
     */
    public static <E extends ScalarFieldElement<E, C>, C extends CompleteScalarFieldElement<C>> SVGSolidsDocument<E, C> default3DDocument(ScalarField<E, C> field) {
        return SVGSolidsDocument.<E, C>builder().build();
    }


    abstract public Document buildDocument();

    /**
     * The root element of a new document, with the {@link #metadata()} in it.
     */
    protected Element root(Document document) {
        Element root = document.createElementNS(SVG.SVG_NAMESPACE, "svg");
        document.appendChild(root);
        metadata.write(document, root);
        return root;
    }


    protected void add(Located<E, C, ?> shape, SVGGroup<E, C> svgGroup) {
        groups.add(svgGroup);
        if (shape != null) {
            shapes.add(shape);
        }

    }

    public SVGDocument<E, C> addInfo(Consumer<SVGInfo.Builder<E, C>> infoConsumer) {
        SVGInfo.Builder<E, C> infoBuilder = SVGInfo.<E, C>builder();
        infoConsumer.accept(infoBuilder);
        add(null, infoBuilder.build());
        return this;
    }

    public  SVGDocument<E, C> addInfo() {
        return addInfo((builder) -> {});
    }

}

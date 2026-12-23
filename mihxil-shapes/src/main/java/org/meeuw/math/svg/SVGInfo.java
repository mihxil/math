package org.meeuw.math.svg;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.text.configuration.NumberConfiguration;
import org.w3c.dom.Element;

import static org.meeuw.math.svg.SVG.createElement;

public class SVGInfo<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    implements SVGGroup<E, C> {

    private final Predicate<Info> filter;

    private final List<? extends Shape<E, C, ?, ?>> shapes;

    /**
     * @param filter which info to write, or {@code null} for all
     * @param shapes the shapes to describe, or {@code null} for those of the document. E.g. the shapes as large as
     *               they are, while they are drawn larger (since 1.1)
     */
    @lombok.Builder
    private SVGInfo(Predicate<Info> filter, List<? extends Shape<E, C, ?, ?>> shapes) {
        this.filter = filter == null ? i -> true : filter;
        this.shapes = shapes;
    }

    @Override
    public void append(Element parentG, Element g) {
        parentG.getOwnerDocument().getDocumentElement().appendChild(g);
    }

    @Override
    public void fill(SVGDocument<E, C>  svgDocument, Element g) {
        Element info = createElement(g.getOwnerDocument(), "text");
        info.setAttribute("id", "info");
        info.setAttribute("x", String.valueOf(0));
        info.setAttribute("y", String.valueOf(0));
        info.setAttribute("font-size", svgDocument.textSize() +"");
        info.setAttribute("fill", "blue");
        try (var reset = ConfigurationService.setConfiguration((b) -> b
            .configure(NumberConfiguration.class, (nc) ->
                nc.withMaximalPrecision(1))
            .configure(RationalNumberConfiguration.class, rc ->
                rc.withMode(RationalNumberConfiguration.Mode.DECIMAL_WITH_REPEAT)
            )
        )) {
            for (Shape<E, C, ?, ?> shape : shapes == null ? svgDocument.shapes : shapes) {
                fill(shape, svgDocument, info);
            }
        }
        g.appendChild(info);

    }


    private void fill(Shape<E, C, ?, ?> shape, SVGDocument<E, C> svgDocument, Element info) {
        tspan(svgDocument, info, shape.toString());
        List<Info> infos = shape.info().filter(filter).toList();
        Map<Info.Key, String> formulas = new EnumMap<>(Info.Key.class);
        for (Info i : infos) {
            i.key().method().flatMap(shape::formula).ifPresent(f -> formulas.put(i.key(), (f.approximation() ? "≈ " : "") + written(f.formula())));
        }
        if (!formulas.isEmpty()) {
            // what the symbols in the formulas are
            tspan(svgDocument, info, Formulas.symbols(shape).entrySet().stream()
                .map(s -> ExpressionFormatter.name(s.getKey(), ExpressionFormatter.Style.UNICODE) + " = " + s.getValue())
                .collect(Collectors.joining(", ")));
        }
        for (Info i : infos) {
            String formula = formulas.get(i.key());
            tspan(svgDocument, info, i.key() + ": " + (formula == null ? "" : formula + " = ") + i.descriptionString());
        }
    }

    /**
     * The formula as it is usual to write it, e.g. {@code π r² h}.
     */
    private static String written(String formula) {
        return ExpressionFormatter.unicode(AST.formula(formula, RealField.INSTANCE));
    }
    protected  void tspan(SVGDocument<E, C> document, Element info, String text) {
        Element tspan = createElement(info.getOwnerDocument(), "tspan");
        tspan.setAttribute("x", "0");
        tspan.setAttribute("dy", document.textSize()+ "");
        tspan.setTextContent(text);
        info.appendChild(tspan);
    }

}

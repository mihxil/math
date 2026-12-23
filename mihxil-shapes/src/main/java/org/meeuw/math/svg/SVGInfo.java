package org.meeuw.math.svg;

import java.io.IOException;
import java.io.StringReader;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.Expression;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.text.configuration.NumberConfiguration;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import static org.meeuw.math.svg.SVG.createElement;

public class SVGInfo<
    E extends ScalarFieldElement<E, C>,
    C extends CompleteScalarFieldElement<C>>
    implements SVGGroup<E, C> {

    private final Predicate<Info> filter;

    private final List<? extends Shape<E, C, ?, ?>> shapes;

    private final boolean mathml;

    private static final int MATHML_SCALE = 10;

    /**
     * @param filter which info to write, or {@code null} for all
     * @param shapes the shapes to describe, or {@code null} for those of the document. E.g. the shapes as large as
     *               they are, while they are drawn larger (since 1.1)
     * @param mathml whether to write the formulas also in MathML, for viewers that can show it, or {@code null} for
     *               {@code true} (since 1.1)
     */
    @lombok.Builder
    private SVGInfo(Predicate<Info> filter, List<? extends Shape<E, C, ?, ?>> shapes, Boolean mathml) {
        this.filter = filter == null ? i -> true : filter;
        this.shapes = shapes;
        this.mathml = mathml == null || mathml;
    }

    /**
     * A line of the info: as text, and as XHTML, with its formula in MathML, if it has one.
     */
    private record Line(String text, String xhtml, boolean formula) {
        static Line of(String text) {
            return new Line(text, escape(text), false);
        }
    }

    @Override
    public void append(Element parentG, Element g) {
        parentG.getOwnerDocument().getDocumentElement().appendChild(g);
    }

    @Override
    public void fill(SVGDocument<E, C>  svgDocument, Element g) {
        List<Line> lines = new ArrayList<>();
        try (var reset = ConfigurationService.setConfiguration((b) -> b
            .configure(NumberConfiguration.class, (nc) ->
                nc.withMaximalPrecision(1))
            .configure(RationalNumberConfiguration.class, rc ->
                rc.withMode(RationalNumberConfiguration.Mode.DECIMAL_WITH_REPEAT)
            )
        )) {
            for (Shape<E, C, ?, ?> shape : shapes == null ? svgDocument.shapes : shapes) {
                lines(shape, lines);
            }
        }
        Element info = createElement(g.getOwnerDocument(), "text");
        info.setAttribute("id", "info");
        info.setAttribute("x", String.valueOf(0));
        info.setAttribute("y", String.valueOf(0));
        info.setAttribute("font-size", svgDocument.textSize() +"");
        info.setAttribute("fill", "blue");
        for (Line line : lines) {
            tspan(svgDocument, info, line.text());
        }
        if (mathml && lines.stream().anyMatch(Line::formula)) {
            // viewers that can show MathML in a foreignObject do, the others show the text
            Element choice = createElement(g.getOwnerDocument(), "switch");
            Element foreign = createElement(g.getOwnerDocument(), "foreignObject");
            foreign.setAttribute("requiredExtensions", ExpressionFormatter.MATHML_NAMESPACE);
            foreign.setAttribute("x", "0");
            foreign.setAttribute("y", "0");
            // laid out ten times as large, and scaled down: browsers make lines (of fractions, roots) at least a pixel
            // thick before scaling, which is too thick for text this small
            foreign.setAttribute("transform", "scale(" + 1d / MATHML_SCALE + ")");
            foreign.setAttribute("width", (100 * MATHML_SCALE) + "%");
            foreign.setAttribute("height", (100 * MATHML_SCALE) + "%");
            foreign.appendChild(xhtml(g.getOwnerDocument(), svgDocument.textSize() * MATHML_SCALE, lines));
            choice.appendChild(foreign);
            choice.appendChild(info);
            g.appendChild(choice);
        } else {
            g.appendChild(info);
        }
    }

    private void lines(Shape<E, C, ?, ?> shape, List<Line> lines) {
        lines.add(Line.of(shape.toString()));
        List<Info> infos = shape.info().filter(filter).toList();
        Map<Info.Key, Formulas.Known> formulas = new EnumMap<>(Info.Key.class);
        for (Info i : infos) {
            i.key().method().flatMap(shape::formula).ifPresent(f -> formulas.put(i.key(), f));
        }
        if (!formulas.isEmpty()) {
            // what the symbols in the formulas are
            Map<String, Object> symbols = Formulas.symbols(shape);
            lines.add(new Line(
                symbols.entrySet().stream()
                    .map(s -> ExpressionFormatter.name(s.getKey(), ExpressionFormatter.Style.UNICODE) + " = " + s.getValue())
                    .collect(Collectors.joining(", ")),
                symbols.entrySet().stream()
                    .map(s -> math(ExpressionFormatter.name(s.getKey(), ExpressionFormatter.Style.MATHML)) + escape(" = " + s.getValue()))
                    .collect(Collectors.joining(escape(", "))),
                true));
        }
        for (Info i : infos) {
            Formulas.Known formula = formulas.get(i.key());
            if (formula == null) {
                lines.add(Line.of(i.key() + ": " + i.descriptionString()));
            } else {
                Expression<RealNumber> expression = AST.formula(formula.formula(), RealField.INSTANCE);
                String before = i.key() + ": " + (formula.approximation() ? "≈ " : "");
                String after = " = " + i.descriptionString();
                lines.add(new Line(
                    before + ExpressionFormatter.unicode(expression) + after,
                    escape(before) + ExpressionFormatter.mathml(expression) + escape(after),
                    true));
            }
        }
    }

    /**
     * The lines as XHTML, as large and as blue as the text.
     */
    private static Node xhtml(Document document, double textSize, List<Line> lines) {
        String xhtml = "<div xmlns=\"http://www.w3.org/1999/xhtml\" class=\"mihxil-info\" style=\"font-size: " + textSize + "px; line-height: 1.2; color: blue; white-space: nowrap\">"
            // fractions as large as the rest, not as small as is usual in a line of text (only here, if the svg is in a page)
            + "<style>.mihxil-info math { math-style: normal }</style>"
            + lines.stream().map(l -> "<div>" + l.xhtml() + "</div>").collect(Collectors.joining())
            + "</div>";
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Element parsed = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xhtml))).getDocumentElement();
            return document.importNode(parsed, true);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalStateException(xhtml + ": " + e.getMessage(), e);
        }
    }

    private static String math(String mathml) {
        return "<math xmlns=\"" + ExpressionFormatter.MATHML_NAMESPACE + "\">" + mathml + "</math>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    protected  void tspan(SVGDocument<E, C> document, Element info, String text) {
        Element tspan = createElement(info.getOwnerDocument(), "tspan");
        tspan.setAttribute("x", "0");
        tspan.setAttribute("dy", document.textSize()+ "");
        tspan.setTextContent(text);
        info.appendChild(tspan);
    }

}

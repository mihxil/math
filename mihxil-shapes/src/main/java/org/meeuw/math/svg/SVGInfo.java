package org.meeuw.math.svg;

import java.io.IOException;
import java.io.StringReader;
import java.time.Duration;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.meeuw.configuration.ConfigurationService;
import org.meeuw.math.Formulas;
import org.meeuw.math.abstractalgebra.CompleteScalarFieldElement;
import org.meeuw.math.abstractalgebra.ScalarFieldElement;
import org.meeuw.math.abstractalgebra.dim3.FieldVector3;
import org.meeuw.math.abstractalgebra.dim3.RotationGroup;
import org.meeuw.math.abstractalgebra.rationalnumbers.RationalNumber;
import org.meeuw.math.abstractalgebra.rationalnumbers.text.RationalNumberConfiguration;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.AST;
import org.meeuw.math.arithmetic.ast.Expression;
import org.meeuw.math.arithmetic.ast.ExpressionFormatter;
import org.meeuw.math.shapes.Angle;
import org.meeuw.math.shapes.Info;
import org.meeuw.math.shapes.Located;
import org.meeuw.math.shapes.Shape;
import org.meeuw.math.shapes.dim2.LocatedFigure;
import org.meeuw.math.shapes.dim3.LocatedSolid;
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

    private final List<? extends Located<E, C, ?>> shapes;

    private final boolean mathml;
    private final boolean formulas;

    private static final int MATHML_SCALE = 10;

    private final Duration period;

    private final FieldVector3<E, C> axis;

    /**
     * The color of the info, if none is given: a dark gray, which goes with everything.
     *
     * @since 1.1
     */
    public static final String DEFAULT_COLOR = "#444444";

    /**
     * How much of a fill color is left in {@link #colorFor(String) the color of the info} that goes with it: the rest
     * is black. Chosen by us, so that text in the colors of light fills is still easy to read.
     */
    private static final double SHADE = 0.45;

    private final String color;

    /**
     * For how many moments of a turn the info is calculated, if not given: it changes at those moments. Our choice: every 5°.
     */
    private static final int FRAMES = 72;

    private final int frames;

    /**
     * @param filter which info to write, or {@code null} for all
     * @param shapes the shapes to describe, as they are placed, or {@code null} for those of the document. E.g. the
     *               shapes as large as they are, while they are drawn larger (since 1.1)
     * @param mathml whether to write the formulas also in MathML, for viewers that can show it, or {@code null} for
     *               {@code true} (since 1.1)
     * @param formulas whether to write the {@link Formulas formulas} of what is known, or only its value, or
     *               {@code null} for {@code true}. They take room (since 1.1)
     * @param period if not {@code null}, the figures turn in this time, like they are drawn, and what changes with that
     *               (like the rectangle around them) is written apart, at the bottom, changing with it (since 1.1)
     * @param color  the color of the text, or {@code null} for {@link #DEFAULT_COLOR}. See also
     *               {@link #colorFor(String)} (since 1.1)
     * @param axis   the axis around which solids turn, with a {@code period}, or {@code null} for the y-axis, like they
     *               are drawn (since 1.1)
     * @param frames for how many moments of a turn what changes is calculated, or {@code null} for 72, i.e. every 5°.
     *               Fewer are calculated faster (since 1.1)
     */
    @lombok.Builder
    private SVGInfo(Predicate<Info> filter, List<? extends Located<E, C, ?>> shapes, Boolean mathml, Boolean formulas, Duration period, String color, FieldVector3<E, C> axis, Integer frames) {
        this.color = color == null ? DEFAULT_COLOR : color;
        if (period != null && (period.isNegative() || period.isZero())) {
            throw new IllegalArgumentException("The period of a turn must be positive, but is " + period);
        }
        this.period = period;
        this.axis = axis;
        this.frames = frames == null ? FRAMES : frames;
        if (this.frames < 1) {
            throw new IllegalArgumentException("The number of frames must be positive, but is " + frames);
        }
        this.filter = filter == null ? i -> true : filter;
        this.shapes = shapes;
        this.mathml = mathml == null || mathml;
        this.formulas = formulas == null || formulas;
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
        List<List<Line>> frames = new ArrayList<>();
        // the lines that are the same at every moment of a turn, like those with a formula, are made only once
        Map<Object, Object> cache = new HashMap<>();
        try (var reset = ConfigurationService.setConfiguration((b) -> b
            .configure(NumberConfiguration.class, (nc) ->
                nc.withMaximalPrecision(1))
            .configure(RationalNumberConfiguration.class, rc ->
                rc.withMode(RationalNumberConfiguration.Mode.DECIMAL_WITH_REPEAT)
            )
        )) {
            for (int frame = 0; frame < (period == null ? 1 : this.frames); frame++) {
                List<Line> lines = new ArrayList<>();
                for (Located<E, C, ?> shape : shapes == null ? svgDocument.shapes : shapes) {
                    lines(turned(shape, frame), lines, cache);
                }
                frames.add(lines);
            }
        }
        // what doesn't change as it turns is written as usual, what does at the bottom
        List<Line> lines = new ArrayList<>();
        List<Integer> changing = new ArrayList<>();
        for (int i = 0; i < frames.get(0).size(); i++) {
            int index = i;
            if (frames.stream().allMatch(f -> f.get(index).text().equals(frames.get(0).get(index).text()))) {
                lines.add(frames.get(0).get(i));
            } else {
                changing.add(i);
            }
        }
        if (!changing.isEmpty()) {
            g.appendChild(changing(svgDocument, g.getOwnerDocument(), frames, changing));
        }
        Element info = createElement(g.getOwnerDocument(), "text");
        info.setAttribute("id", "info");
        info.setAttribute("x", String.valueOf(0));
        info.setAttribute("y", String.valueOf(0));
        info.setAttribute("font-size", svgDocument.textSize() +"");
        info.setAttribute("fill", color);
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
            foreign.appendChild(xhtml(g.getOwnerDocument(), svgDocument.textSize() * MATHML_SCALE, color, lines));
            choice.appendChild(foreign);
            choice.appendChild(info);
            g.appendChild(choice);
        } else {
            g.appendChild(info);
        }
    }

    /**
     * The shape as it has turned at the frame: a figure around its location, a solid around the {@code axis}.
     */
    private Located<E, C, ?> turned(Located<E, C, ?> shape, int frame) {
        if (frame == 0) {
            return shape;
        }
        if (shape instanceof LocatedFigure<E, C, ?> figure) {
            return figure.rotate(Angle.turns(RationalNumber.of(frame, frames)));
        }
        if (shape instanceof LocatedSolid<E, C, ?> solid) {
            var field = solid.shape().field();
            RotationGroup<C> group = RotationGroup.of(field.completedField());
            C one = group.getField().one();
            C zero = group.getField().zero();
            FieldVector3<C, C> direction = axis == null ? FieldVector3.of(zero, one, zero) : axis.complete();
            return solid.rotate(group.rotation(direction, field.pi().times(2 * frame).dividedBy(frames)));
        }
        return shape;
    }

    /**
     * The lines that change as the figures turn, at the bottom: for each, a text for each of its values, shown only
     * at the moments it has that value.
     */
    private Element changing(SVGDocument<E, C> svgDocument, Document document, List<List<Line>> frames, List<Integer> changing) {
        Element group = createElement(document, "g");
        group.setAttribute("id", "turning-info");
        group.setAttribute("font-size", svgDocument.textSize() + "");
        group.setAttribute("fill", color);
        for (int n = 0; n < changing.size(); n++) {
            int index = changing.get(n);
            List<String> values = frames.stream().map(f -> f.get(index).text()).toList();
            for (String value : new LinkedHashSet<>(values)) {
                Element text = createElement(document, "text");
                text.setAttribute("x", "0");
                text.setAttribute("y", "100%");
                // from the bottom up, and a bit above it, for what goes below the line
                text.setAttribute("dy", String.valueOf(-svgDocument.textSize() * (changing.size() - n - 0.7)));
                text.setTextContent(value);
                Element animate = createElement(document, "animate");
                animate.setAttribute("attributeName", "display");
                animate.setAttribute("calcMode", "discrete");
                animate.setAttribute("dur", period.toMillis() / 1000d + "s");
                animate.setAttribute("repeatCount", "indefinite");
                // only the moments it appears or disappears
                StringJoiner keyTimes = new StringJoiner(";");
                StringJoiner displays = new StringJoiner(";");
                for (int frame = 0; frame < values.size(); frame++) {
                    boolean shown = values.get(frame).equals(value);
                    if (frame == 0 || shown != values.get(frame - 1).equals(value)) {
                        keyTimes.add(String.format(Locale.ROOT, "%.4f", (double) frame / values.size()));
                        displays.add(shown ? "inline" : "none");
                    }
                }
                animate.setAttribute("keyTimes", keyTimes.toString());
                animate.setAttribute("values", displays.toString());
                text.appendChild(animate);
                if (!values.get(0).equals(value)) {
                    // before the animation starts, only the first is shown
                    text.setAttribute("display", "none");
                }
                group.appendChild(text);
            }
        }
        return group;
    }

    @SuppressWarnings("unchecked")
    private void lines(Located<E, C, ?> located, List<Line> lines, Map<Object, Object> cache) {
        // what the shape is does not change when it turns, where it is placed may: that is a line of its own
        Shape<E, C, ?, ?> shape = located.shape();
        lines.add(Line.of(shape.toString()));
        String placement = located.placementString();
        // when turning, also when it is not turned yet: so that every moment has the same lines
        if (!placement.isEmpty() || period != null) {
            lines.add(Line.of(placement));
        }
        List<Info> infos = located.info().filter(filter).toList();
        Map<Info.Key, Formulas.Known> formulas = (Map<Info.Key, Formulas.Known>) cache.computeIfAbsent(List.of("formulas", shape), k -> {
            Map<Info.Key, Formulas.Known> result = new EnumMap<>(Info.Key.class);
            if (this.formulas) {
                for (Info i : infos) {
                    i.key().method().flatMap(shape::formula).ifPresent(f -> result.put(i.key(), f));
                }
            }
            return result;
        });
        if (!formulas.isEmpty()) {
            // what the symbols in the formulas are
            lines.add((Line) cache.computeIfAbsent(List.of("symbols", shape), k -> symbols(shape)));
        }
        for (Info i : infos) {
            Formulas.Known formula = formulas.get(i.key());
            if (formula == null) {
                lines.add(Line.of(i.key() + ": " + i.descriptionString()));
            } else {
                String description = i.descriptionString();
                lines.addAll((List<Line>) cache.computeIfAbsent(List.of(i.key(), formula, description), k -> formulaLines(i.key(), formula, description)));
            }
        }
    }

    /**
     * The formulas of what is known about the shape, as XHTML, with MathML, for a page that shows them next to a
     * drawing whose info has none, see {@link SVGInfoBuilder#formulas(Boolean)}: a line that says what the symbols
     * are, and then one for each formula, with its value, and its {@link org.meeuw.math.Formula#where() definitions}.
     *
     * @return a {@code div}, empty if the shape has no formulas
     * @since 1.1
     */
    public static String formulasXhtml(Shape<?, ?, ?, ?> shape) {
        List<Line> lines = new ArrayList<>();
        for (Info info : shape.info().toList()) {
            Optional<Formulas.Known> formula = info.key().method().flatMap(shape::formula);
            if (formula.isPresent()) {
                lines.addAll(formulaLines(info.key(), formula.get(), info.descriptionString()));
            }
        }
        if (!lines.isEmpty()) {
            lines.add(0, symbols(shape));
        }
        return "<div xmlns=\"http://www.w3.org/1999/xhtml\" class=\"mihxil-formulas\">"
            + lines.stream().map(l -> "<div>" + l.xhtml() + "</div>").collect(Collectors.joining())
            + "</div>";
    }

    /**
     * The line that says what the symbols in the formulas of the shape are.
     */
    private static Line symbols(Shape<?, ?, ?, ?> shape) {
        Map<String, Object> symbols = Formulas.symbols(shape);
        return new Line(
                symbols.entrySet().stream()
                    .map(s -> ExpressionFormatter.name(s.getKey(), ExpressionFormatter.Style.UNICODE) + " = " + s.getValue())
                    .collect(Collectors.joining(", ")),
                symbols.entrySet().stream()
                    .map(s -> math(ExpressionFormatter.name(s.getKey(), ExpressionFormatter.Style.MATHML)) + escape(" = " + s.getValue()))
                    .collect(Collectors.joining(escape(", "))),
                true);
    }

    /**
     * The lines of an info with a formula: the formula, and its value, and then a line for each of its
     * {@link org.meeuw.math.Formula#where() definitions}.
     */
    private static List<Line> formulaLines(Info.Key key, Formulas.Known formula, String description) {
        List<Line> result = new ArrayList<>();
        result.add(formulaLine(key + ": " + (formula.approximation() ? "≈ " : ""), formula.formula(), " = " + description));
        formula.definitions().forEach((name, definition) ->
            result.add(formulaLine("    where " + ExpressionFormatter.name(name, ExpressionFormatter.Style.UNICODE) + " = ", definition, ""))
        );
        return result;
    }

    private static Line formulaLine(String before, String formula, String after) {
        Expression<RealNumber> expression = AST.formula(formula, RealField.INSTANCE);
        return new Line(
            before + ExpressionFormatter.unicode(expression) + after,
            escape(before) + ExpressionFormatter.mathml(expression) + escape(after),
            true);
    }

    /**
     * The lines as XHTML, as large and in the same color as the text.
     */
    private static Node xhtml(Document document, double textSize, String color, List<Line> lines) {
        String xhtml = "<div xmlns=\"http://www.w3.org/1999/xhtml\" class=\"mihxil-info\" style=\"font-size: " + textSize + "px; line-height: 1.2; color: " + escape(color) + "; white-space: nowrap\">"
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

    /**
     * A color for the info that goes with a fill color: the same, but darker, so that it is easy to read on white.
     *
     * @param fill a color like {@code #b3cce6} (or {@code #bce}), or {@code null}
     * @return the darker color, or {@link #DEFAULT_COLOR} if the fill is not a color like that
     * @since 1.1
     */
    public static String colorFor(String fill) {
        if (fill == null || !fill.matches("#(\\p{XDigit}{3}|\\p{XDigit}{6})")) {
            return DEFAULT_COLOR;
        }
        String hex = fill.length() == 4
            ? "" + fill.charAt(1) + fill.charAt(1) + fill.charAt(2) + fill.charAt(2) + fill.charAt(3) + fill.charAt(3)
            : fill.substring(1);
        StringBuilder result = new StringBuilder("#");
        for (int i = 0; i < 6; i += 2) {
            result.append(String.format("%02x", (int) Math.round(Integer.parseInt(hex.substring(i, i + 2), 16) * SHADE)));
        }
        return result.toString();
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

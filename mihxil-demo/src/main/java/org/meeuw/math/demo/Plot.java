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
package org.meeuw.math.demo;

import java.util.*;
import java.util.function.DoubleUnaryOperator;

import org.meeuw.math.DoubleUtils;
import org.meeuw.math.abstractalgebra.reals.DoubleElement;
import org.meeuw.math.abstractalgebra.reals.RealField;
import org.meeuw.math.abstractalgebra.reals.RealNumber;
import org.meeuw.math.arithmetic.ast.*;
import org.meeuw.math.symbolic.Simplifier;

/**
 * A plot of functions of one variable, as SVG, for {@code Plot[...]} in the {@link Notebook}: their values at
 * {@link #SAMPLES} points, connected. Where a function is not defined, like {@code ln(x)} for negative {@code x}, there is
 * a gap, and so there is where it jumps far out of sight, like {@code tan(x)} at its asymptotes. How high it is drawn
 * leaves out such extremes: the values between the 2nd and the 98th percentile are shown, if all of them would make
 * the rest too small to see. These choices, and the sizes, are ours.
 */
final class Plot {

    /**
     * At how many points the functions are calculated.
     */
    static final int SAMPLES = 400;

    /**
     * The range if none is given, like {@code Plot[sin(x)]}. Mathematica needs one.
     */
    static final double DEFAULT_FROM = -5;
    static final double DEFAULT_TO = 5;

    private static final double WIDTH = 480;
    private static final double HEIGHT = 300;
    private static final double LEFT = 40;
    private static final double RIGHT = 10;
    private static final double TOP = 10;
    private static final double BOTTOM = 25;

    /**
     * The colors of the functions, in their order: the first that of the demos.
     */
    private static final String[] COLORS = {"#009999", "#c0392b", "#2c4fa3", "#b9770e", "#7d3c98"};

    /**
     * The variable and the values it goes through, like {@code {x, 0, 2 pi}} in Mathematica.
     */
    record Range(String variable, double from, double to) {
        Range {
            if (!(from < to)) {
                throw new IllegalArgumentException("The range of " + variable + " must go up, not from " + from + " to " + to);
            }
        }
    }

    private Plot() {
    }

    /**
     * The functions, as SVG.
     *
     * @throws IllegalArgumentException if none of them has a value anywhere in the range
     */
    static String svg(List<Expression<RealNumber>> functions, Range range) {
        double[] xs = new double[SAMPLES + 1];
        for (int i = 0; i <= SAMPLES; i++) {
            xs[i] = range.from() + (range.to() - range.from()) * i / SAMPLES;
        }
        List<double[]> values = new ArrayList<>();
        for (Expression<RealNumber> function : functions) {
            double[] ys = new double[xs.length];
            for (int i = 0; i < xs.length; i++) {
                ys[i] = value(function, range.variable(), xs[i]);
            }
            values.add(ys);
        }
        double[] heights = heights(values);
        double low = heights[0];
        double high = heights[1];

        DoubleUnaryOperator px = x -> LEFT + (x - range.from()) / (range.to() - range.from()) * (WIDTH - LEFT - RIGHT);
        DoubleUnaryOperator py = y -> HEIGHT - BOTTOM - (y - low) / (high - low) * (HEIGHT - TOP - BOTTOM);

        StringBuilder svg = new StringBuilder()
            .append("<svg xmlns=\"http://www.w3.org/2000/svg\" class=\"plot\" viewBox=\"0 0 ")
            .append(format(WIDTH)).append(' ').append(format(HEIGHT)).append("\" role=\"img\">")
            .append("<title>").append(escape(title(functions, range))).append("</title>");
        grid(svg, range.from(), range.to(), low, high, px, py);
        // the area of the plot, as an svg of its own, which cuts off what is outside it, in the same coordinates
        String area = format(LEFT) + " " + format(TOP) + " " + format(WIDTH - LEFT - RIGHT) + " " + format(HEIGHT - TOP - BOTTOM);
        svg.append("<svg x=\"").append(format(LEFT)).append("\" y=\"").append(format(TOP))
            .append("\" width=\"").append(format(WIDTH - LEFT - RIGHT)).append("\" height=\"").append(format(HEIGHT - TOP - BOTTOM))
            .append("\" viewBox=\"").append(area).append("\">");
        for (int f = 0; f < values.size(); f++) {
            svg.append("<path fill=\"none\" stroke-width=\"1.5\" stroke=\"")
                .append(COLORS[f % COLORS.length]).append("\" d=\"")
                .append(path(xs, values.get(f), low, high, px, py))
                .append("\"/>");
        }
        svg.append("</svg>");
        if (functions.size() > 1) {
            for (int f = 0; f < functions.size(); f++) {
                svg.append("<text x=\"").append(format(WIDTH - RIGHT - 4)).append("\" y=\"").append(format(TOP + 12 + 13 * f))
                    .append("\" text-anchor=\"end\" font-size=\"11\" fill=\"").append(COLORS[f % COLORS.length]).append("\">")
                    .append(escape(ExpressionFormatter.unicode(functions.get(f)))).append("</text>");
            }
        }
        return svg.append("</svg>").toString();
    }

    /**
     * What is plotted, like {@code Plot[sin(x), {x, -5, 5}]}.
     */
    static String title(List<Expression<RealNumber>> functions, Range range) {
        String plotted = functions.size() == 1
            ? ExpressionFormatter.unicode(functions.get(0))
            : "{" + String.join(", ", functions.stream().map(ExpressionFormatter::unicode).toList()) + "}";
        return "Plot[" + plotted + ", {" + range.variable() + ", " + format(range.from()) + ", " + format(range.to()) + "}]";
    }

    /**
     * The variables of the functions, but not the constants, like {@code pi}.
     */
    static SortedSet<String> variables(Expression<RealNumber> expression) {
        SortedSet<String> result = new TreeSet<>();
        collect(expression, result);
        return result;
    }

    private static void collect(Expression<RealNumber> expression, Set<String> result) {
        if (expression instanceof Variable<RealNumber> variable) {
            if (RealField.INSTANCE.getConstant(variable.getName()).isEmpty()) {
                result.add(variable.getName());
            }
        } else if (expression instanceof BinaryOperation<RealNumber> binary) {
            collect(binary.getLeft(), result);
            collect(binary.getRight(), result);
        } else if (expression instanceof UnaryOperation<RealNumber> unary) {
            collect(unary.getOperand(), result);
        } else if (expression instanceof FunctionApplication<RealNumber> application) {
            collect(application.getArgument(), result);
        } else if (expression instanceof RootSum<RealNumber> sum) {
            Set<String> summand = new TreeSet<>();
            collect(sum.getSummand(), summand);
            summand.remove(sum.getRoot().getName());
            result.addAll(summand);
        }
    }

    /**
     * The value of the function at {@code x}, or {@code NaN} if it has none there.
     */
    private static double value(Expression<RealNumber> function, String variable, double x) {
        try {
            double y = Simplifier.substitute(function, variable, new Value<>(DoubleElement.of(x))).eval().doubleValue();
            return Double.isFinite(y) ? y : Double.NaN;
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }

    /**
     * The lowest and the highest value that is shown.
     */
    private static double[] heights(List<double[]> values) {
        double[] finite = values.stream()
            .flatMapToDouble(Arrays::stream)
            .filter(Double::isFinite)
            .sorted()
            .toArray();
        if (finite.length == 0) {
            throw new IllegalArgumentException("Nothing to plot: no values in this range");
        }
        double low = finite[0];
        double high = finite[finite.length - 1];
        double lowPercentile = finite[(int) (0.02 * (finite.length - 1))];
        double highPercentile = finite[(int) Math.ceil(0.98 * (finite.length - 1))];
        if (high - low > 10 * (highPercentile - lowPercentile) && highPercentile > lowPercentile) {
            low = lowPercentile;
            high = highPercentile;
        }
        if (high == low) {
            low -= 1;
            high += 1;
        }
        double margin = (high - low) * 0.05;
        return new double[]{low - margin, high + margin};
    }

    /**
     * The values connected, but not over a gap, nor where a value is far above or below what is shown.
     */
    private static String path(double[] xs, double[] ys, double low, double high, DoubleUnaryOperator px, DoubleUnaryOperator py) {
        double height = high - low;
        StringBuilder d = new StringBuilder();
        boolean drawing = false;
        for (int i = 0; i < xs.length; i++) {
            double y = ys[i];
            boolean visible = Double.isFinite(y) && y > low - height && y < high + height;
            if (!visible || (drawing && Math.abs(y - ys[i - 1]) > 2 * height)) {
                drawing = false;
                if (!visible) {
                    continue;
                }
            }
            d.append(drawing ? 'L' : 'M').append(format(px.applyAsDouble(xs[i]))).append(',').append(format(py.applyAsDouble(y)));
            drawing = true;
        }
        return d.toString();
    }

    /**
     * Lines at round values, with their values, and the axes, if they are in sight.
     */
    private static void grid(StringBuilder svg, double from, double to, double low, double high, DoubleUnaryOperator px, DoubleUnaryOperator py) {
        double xStep = step(to - from);
        double yStep = step(high - low);
        svg.append("<g stroke=\"#ddd\" stroke-width=\"0.5\">");
        for (double x = Math.ceil(from / xStep) * xStep; x <= to; x += xStep) {
            svg.append("<line x1=\"").append(format(px.applyAsDouble(x))).append("\" y1=\"").append(format(TOP))
                .append("\" x2=\"").append(format(px.applyAsDouble(x))).append("\" y2=\"").append(format(HEIGHT - BOTTOM)).append("\"/>");
        }
        for (double y = Math.ceil(low / yStep) * yStep; y <= high; y += yStep) {
            svg.append("<line x1=\"").append(format(LEFT)).append("\" y1=\"").append(format(py.applyAsDouble(y)))
                .append("\" x2=\"").append(format(WIDTH - RIGHT)).append("\" y2=\"").append(format(py.applyAsDouble(y))).append("\"/>");
        }
        svg.append("</g><g font-size=\"10\" fill=\"#5f6b6b\">");
        for (double x = Math.ceil(from / xStep) * xStep; x <= to; x += xStep) {
            svg.append("<text text-anchor=\"middle\" x=\"").append(format(px.applyAsDouble(x))).append("\" y=\"").append(format(HEIGHT - BOTTOM + 14))
                .append("\">").append(label(x, xStep)).append("</text>");
        }
        for (double y = Math.ceil(low / yStep) * yStep; y <= high; y += yStep) {
            svg.append("<text text-anchor=\"end\" x=\"").append(format(LEFT - 4)).append("\" y=\"").append(format(py.applyAsDouble(y) + 3))
                .append("\">").append(label(y, yStep)).append("</text>");
        }
        svg.append("</g><g stroke=\"#5f6b6b\" stroke-width=\"1\">");
        if (from <= 0 && to >= 0) {
            svg.append("<line x1=\"").append(format(px.applyAsDouble(0))).append("\" y1=\"").append(format(TOP))
                .append("\" x2=\"").append(format(px.applyAsDouble(0))).append("\" y2=\"").append(format(HEIGHT - BOTTOM)).append("\"/>");
        }
        if (low <= 0 && high >= 0) {
            svg.append("<line x1=\"").append(format(LEFT)).append("\" y1=\"").append(format(py.applyAsDouble(0)))
                .append("\" x2=\"").append(format(WIDTH - RIGHT)).append("\" y2=\"").append(format(py.applyAsDouble(0))).append("\"/>");
        }
        svg.append("</g>");
    }

    /**
     * A round step, 1, 2 or 5 times a power of ten, so that there are about six in the length.
     */
    static double step(double length) {
        double rough = length / 6;
        double power = Math.pow(10, Math.floor(Math.log10(rough)));
        double fraction = rough / power;
        return (fraction < 1.5 ? 1 : fraction < 3.5 ? 2 : fraction < 7.5 ? 5 : 10) * power;
    }

    private static String label(double value, double step) {
        int decimals = Math.max(0, (int) -Math.floor(Math.log10(step)));
        // not -0
        double rounded = Math.abs(value) < step / 2 ? 0 : value;
        return DoubleUtils.format(rounded, decimals, true).replace('-', '−');
    }

    private static String format(double value) {
        return DoubleUtils.format(value, 1, true);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

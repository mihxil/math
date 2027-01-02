/*
 *  Copyright 2027 Michiel Meeuwissen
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
package org.meeuw.math.demo.server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.meeuw.math.demo.Notebook;

/**
 * The {@link Notebook} on the command line, without other dependencies: every line that is read is evaluated, and
 * what comes out is printed, numbered, like {@code In[1]:=} and {@code Out[1]=} in Mathematica. As there, {@code %} is
 * the last output, {@code %%} the one before, and {@code %n} {@code Out[n]}. A plot is written to a file,
 * {@code plot-n.svg}.
 * <p>
 * Lines that start with a colon are commands: {@code :field real}, {@code :field complex},
 * {@code :field real-algebraic} or {@code :field algebraic} chooses the field, {@code :format unicode}, {@code formula}, {@code latex} or {@code mathml} how the outputs are written, {@code :help}
 * says this, and {@code :quit} stops, like the end of the input.
 * <p>
 * With {@code --field} and {@code --format} the field and format can be chosen at the start, and the other arguments
 * are evaluated as inputs, instead of the lines of the standard input. Line editing and a history are not offered:
 * {@code rlwrap} can do that, like {@code rlwrap java -jar math-demo.jar notebook}. The jar of the
 * {@link DemoServer demo server} starts it, with {@code notebook} as first argument.
 *
 * @since 1.1
 */
public class NotebookCli {

    private static final Pattern PERCENT = Pattern.compile("%(\\d+|%*)");

    private static final List<String> FORMATS = List.of("unicode", "formula", "latex", "mathml");

    private final PrintStream out;
    private final boolean prompt;
    private final Path directory;
    private final List<String> outputs = new ArrayList<>();
    private String field = "real";
    private String format = "unicode";

    /**
     * @param out       where the outputs are printed
     * @param prompt    whether to print {@code In[n]:=} before reading a line, and echo nothing
     * @param directory where plots are written
     */
    NotebookCli(PrintStream out, boolean prompt, Path directory) {
        this.out = out;
        this.prompt = prompt;
        this.directory = directory;
    }

    /**
     * @param arguments {@code --field real|complex|real-algebraic|algebraic}, {@code --format unicode|formula|latex|mathml}, and inputs to
     *                  evaluate, instead of the lines of the standard input
     */
    public static void main(String[] arguments) throws IOException {
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        main(arguments, out, new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)), System.console() != null);
    }

    static void main(String[] arguments, PrintStream out, BufferedReader in, boolean prompt) throws IOException {
        List<String> inputs = new ArrayList<>();
        NotebookCli cli = new NotebookCli(out, prompt, Path.of("."));
        for (int i = 0; i < arguments.length; i++) {
            String argument = arguments[i];
            if (argument.equals("--field") && i + 1 < arguments.length && Notebook.FIELDS.containsKey(arguments[i + 1])) {
                cli.field = arguments[++i];
            } else if (argument.equals("--format") && i + 1 < arguments.length && FORMATS.contains(arguments[i + 1])) {
                cli.format = arguments[++i];
            } else if (argument.equals("--help") || argument.equals("-h")) {
                cli.help();
                return;
            } else if (argument.startsWith("--")) {
                out.println("Unknown option, or value, " + argument + ", see --help");
                return;
            } else {
                inputs.add(argument);
            }
        }
        if (!inputs.isEmpty()) {
            NotebookCli echoing = new NotebookCli(out, false, Path.of("."));
            echoing.field = cli.field;
            echoing.format = cli.format;
            for (String input : inputs) {
                echoing.enter(input);
            }
            return;
        }
        if (cli.prompt) {
            out.println("mihxil-math notebook, of " + cli.field + " numbers. :help for help, :quit to stop.");
        }
        cli.run(in);
    }

    /**
     * Reads lines and evaluates them, until {@code :quit}, or the end.
     */
    void run(BufferedReader in) throws IOException {
        while (true) {
            if (prompt) {
                out.print("In[" + (outputs.size() + 1) + "]:= ");
                out.flush();
            }
            String line = in.readLine();
            if (line == null) {
                if (prompt) {
                    out.println();
                }
                return;
            }
            String entered = line.strip();
            if (entered.isEmpty()) {
                continue;
            }
            if (entered.startsWith(":")) {
                if (!command(entered)) {
                    return;
                }
                continue;
            }
            enter(entered);
        }
    }

    /**
     * Evaluates an input, and prints the output, or why it can't be evaluated.
     */
    void enter(String entered) {
        int n = outputs.size() + 1;
        if (!prompt) {
            out.println("In[" + n + "]:= " + entered);
        }
        try {
            Notebook.Result result = Notebook.result(substituted(entered), field);
            if (result.svg() != null) {
                Path file = directory.resolve("plot-" + n + ".svg");
                Files.writeString(file, result.svg(), StandardCharsets.UTF_8);
                outputs.add(null);
                out.println("Out[" + n + "]= " + result.text() + ", written to " + file);
            } else {
                outputs.add(result.formula());
                out.println("Out[" + n + "]= " + written(result));
            }
        } catch (IOException | RuntimeException e) {
            out.println(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    private String written(Notebook.Result result) {
        return switch (format) {
            case "formula" -> result.formula();
            case "latex" -> result.latex();
            case "mathml" -> result.mathml();
            default -> result.text();
        };
    }

    /**
     * As in Mathematica, {@code %} is the last output, {@code %%} the one before, and {@code %n} {@code Out[n]}, in
     * parentheses.
     *
     * @throws IllegalArgumentException if there is no such output, or it is a plot
     */
    String substituted(String text) {
        Matcher matcher = PERCENT.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String after = matcher.group(1);
            int n = after.matches("\\d+") ? Integer.parseInt(after) : outputs.size() - after.length();
            if (n < 1 || n > outputs.size()) {
                throw new IllegalArgumentException("There is no Out[" + n + "]");
            }
            String formula = outputs.get(n - 1);
            if (formula == null) {
                throw new IllegalArgumentException("Out[" + n + "] is a plot, not an expression");
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement("(" + formula + ")"));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Executes a command, like {@code :field algebraic}.
     *
     * @return whether to go on
     */
    boolean command(String line) {
        String[] parts = line.substring(1).strip().split("\\s+", 2);
        String argument = parts.length > 1 ? parts[1].strip() : "";
        switch (parts[0]) {
            case "quit", "q", "exit" -> {
                return false;
            }
            case "field" -> {
                if (Notebook.FIELDS.containsKey(argument)) {
                    field = argument;
                } else if (!argument.isEmpty()) {
                    out.println("Unknown field " + argument + ", known are " + new TreeSet<>(Notebook.FIELDS.keySet()));
                }
                out.println("The field is " + field);
            }
            case "format" -> {
                if (FORMATS.contains(argument)) {
                    format = argument;
                } else if (!argument.isEmpty()) {
                    out.println("Unknown format " + argument + ", known are " + FORMATS);
                }
                out.println("The format is " + format);
            }
            case "help", "h", "?" -> help();
            default -> out.println("Unknown command :" + parts[0] + ", see :help");
        }
        return true;
    }

    private void help() {
        out.println("""
            Enter expressions, like sin(x)^2 + cos(x)^2, equations, like x^2 = 5, or functions of them:
              D[x^2 sin(x), x]            the derivative
              Integrate[x exp(x^2), x]    the integral
              Solve[x^2 = 5]              the solutions
              Simplify, Expand, Factor, Together, TrigExpand, TrigReduce, N
              Plot[sin(x), {x, 0, 2 pi}]  a plot, written to plot-n.svg
            % is the last output, %% the one before, %n Out[n].
            Commands:
              :field real|complex|real-algebraic|algebraic
                                          the numbers: ℝ, ℂ, the real algebraic numbers, or ℚ̄,
                                          with i; those algebraic ones with exact roots
              :format unicode|formula|latex|mathml
              :help                       this
              :quit                       stop (or the end of the input)
            Arguments (after notebook): --field ..., --format ..., and inputs to evaluate instead of reading them.""");
    }
}

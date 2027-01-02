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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class NotebookCliTest {

    @TempDir
    Path directory;

    private String run(String input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new NotebookCli(out, false, directory).run(new BufferedReader(new StringReader(input)));
        // println writes the line separator of the platform, \r\n on windows
        return bytes.toString(StandardCharsets.UTF_8).replace(System.lineSeparator(), "\n");
    }

    private String main(String... arguments) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        NotebookCli.main(arguments, out, new BufferedReader(new StringReader("")), false);
        return bytes.toString(StandardCharsets.UTF_8).replace(System.lineSeparator(), "\n");
    }

    @Test
    void help() throws IOException {
        assertThat(main("--help")).startsWith("Enter expressions");
        assertThat(main("-h")).startsWith("Enter expressions");
    }

    @Test
    void helpHasTheTips() throws IOException {
        String help = main("--help");
        assertThat(help)
            .contains("  - D[x^2 * sin(x), x] is the derivative to x, and they can be nested: D[D[x^3, x], x]\n")
            .contains("Expand[...] multiplies it out")
            .doesNotContain("Clicking an output")
            .doesNotContain("$")
            .doesNotContain("`");
        assertThat(help.substring(0, help.indexOf("Commands:")).lines()).allMatch(line -> line.length() <= 100);
    }

    @Test
    void examples() throws IOException {
        assertThat(run("""
            :examples
            """)).contains("  1  2 x (x + 1) - x^2")
            .contains("multiplied out and collected")
            .doesNotContain("in ℚ̄");
        assertThat(run("""
            :field algebraic
            :examples
            """)).contains("in ℚ̄: exact square roots").doesNotContain("sin² + cos² = 1");
    }

    @Test
    void enterExample() throws IOException {
        assertThat(run("""
            :example 2
            :example 999
            :example x
            """)).isEqualTo("""
            In[1]:= x / 3 + x / 6
            Out[1]= x / 2
            There is no example 999, see :examples
            There is no example x, see :examples
            """);
    }

    @Test
    void unknownOption() throws IOException {
        assertThat(main("--fields", "real")).isEqualTo("Unknown option, or value, --fields, see --help\n");
    }

    @Test
    void inputsAsArguments() throws IOException {
        assertThat(main("--field", "algebraic", "Solve[x^2 = -1]")).contains("x = -i");
    }

    @Test
    void outputsCanBeUsedAgain() throws IOException {
        assertThat(run("""
            x^2 sin(x)
            D[%, x]
            Integrate[%, x]
            %1 - %%
            """)).isEqualTo("""
            In[1]:= x^2 sin(x)
            Out[1]= x² sin(x)
            In[2]:= D[%, x]
            Out[2]= x² cos(x) + 2 x sin(x)
            In[3]:= Integrate[%, x]
            Out[3]= x² sin(x)
            In[4]:= %1 - %%
            Out[4]= x² sin(x) - x² cos(x) - 2 x sin(x)
            """);
    }

    @Test
    void equations() throws IOException {
        assertThat(run("""
            sqrt(x + 2) = x
            Solve[%]
            """)).endsWith("Out[2]= {x = 2}\n");
    }

    @Test
    void commands() throws IOException {
        assertThat(run("""
            :field algebraic
            sqrt(-4)
            :format latex
            1 / x
            :format nonsense
            :quit
            x
            """)).isEqualTo("""
            The field is algebraic
            In[1]:= sqrt(-4)
            Out[1]= 2 i
            The format is latex
            In[2]:= 1 / x
            Out[2]= \\frac{1}{x}
            Unknown format nonsense, known are [unicode, formula, latex, mathml]
            The format is latex
            """);
    }

    @Test
    void errors() throws IOException {
        assertThat(run("""
            %
            x +
            """)).startsWith("""
            In[1]:= %
            There is no Out[0]
            In[1]:= x +
            """);
    }

    @Test
    void plotsAreWritten() throws IOException {
        assertThat(run("Plot[sin(x), {x, 0, 1}]\n%\n")).contains("Out[1]= ").contains("plot-1.svg")
            .contains("Out[1] is a plot, not an expression");
        assertThat(Files.readString(directory.resolve("plot-1.svg"))).startsWith("<svg");
    }

    @Test
    void saveAndLoad() throws IOException {
        assertThat(run("""
            :field algebraic
            sqrt(-4)
            % * i
            :save notebook.txt
            """)).endsWith("Saved 2 cells to " + directory.resolve("notebook.txt") + "\n");
        assertThat(Files.readString(directory.resolve("notebook.txt"))).isEqualTo("""
            # mihxil-math notebook
            :field algebraic
            sqrt(-4)
            # Out[1]= 2 i
            % * i
            # Out[2]= -2
            """);
        assertThat(run("""
            x
            :load notebook.txt
            %1
            """)).isEqualTo("""
            In[1]:= x
            Out[1]= x
            In[1]:= sqrt(-4)
            Out[1]= 2 i
            In[2]:= % * i
            Out[2]= -2
            The field is algebraic
            In[3]:= %1
            Out[3]= 2 i
            """);
    }

    @Test
    void savedNotebookAsInput() throws IOException {
        Files.writeString(directory.resolve("notebook.txt"), "# a comment\nx + x\n# Out[1]= 2 x\n");
        assertThat(run(Files.readString(directory.resolve("notebook.txt")))).isEqualTo("""
            In[1]:= x + x
            Out[1]= 2 x
            """);
        assertThat(run(":load missing.txt\n")).startsWith("Could not load ");
    }
}

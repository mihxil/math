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
package org.meeuw.javadoc.links;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import javax.tools.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;

class JavadocLinksProcessorTest {

    @TempDir
    Path directory;

    private List<Diagnostic<? extends JavaFileObject>> compile(String name, String source) throws IOException {
        Path file = directory.resolve(name.replace('.', '/') + ".java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, null)) {
            JavaCompiler.CompilationTask task = compiler.getTask(null, files, diagnostics,
                List.of("-d", directory.resolve("out").toString(), "-proc:only"), null, files.getJavaFileObjects(file));
            task.setProcessors(List.of(new JavadocLinksProcessor()));
            assertThat(task.call()).isTrue();
        }
        return diagnostics.getDiagnostics();
    }

    private Path resource(String binaryName) {
        return directory.resolve("out").resolve(JavadocLinksProcessor.DIRECTORY + binaryName + JavadocLinksProcessor.EXTENSION);
    }

    @Test
    void classFieldsConstantsAndMethods() throws IOException {
        compile("test.Sample", """
            package test;

            import java.util.List;

            /**
             * Something.
             * @see <a href="https://example.org/class">The class</a>
             */
            public enum Sample {
                /**
                 * @see <a href="https://example.org/one">One</a>
                 * @see <a href="https://example.org/uno">Uno <em>&amp;</em> {@code un}</a>
                 */
                ONE,
                TWO;

                /** @see <a href='https://example.org/field'>A
                 *  field</a> */
                static final int FIELD = 1;

                /** @see <a href="https://example.org/method">Method</a> */
                static <T extends Number> void method(List<String> list, T[] numbers, int i, Sample.Inner inner) {
                }

                /** @see <a href="https://example.org/inner">Inner</a> */
                static class Inner {
                }
            }
            """);

        assertThat(resource("test.Sample")).content().isEqualTo("""
            \thttps://example.org/class\tThe class
            ONE\thttps://example.org/one\tOne
            ONE\thttps://example.org/uno\tUno & un
            FIELD\thttps://example.org/field\tA field
            method(java.util.List,java.lang.Number[],int,test.Sample$Inner)\thttps://example.org/method\tMethod
            """);
        assertThat(resource("test.Sample$Inner")).content().isEqualTo("\thttps://example.org/inner\tInner\n");
    }

    @Test
    void nothingWrittenWithoutLinks() throws IOException {
        compile("test.Plain", """
            package test;

            /** Just text, and a {@link String}.
             * @see String
             */
            public class Plain {
            }
            """);

        assertThat(resource("test.Plain")).doesNotExist();
    }

    @Test
    void relativeLinksAreSkippedWithAWarning() throws IOException {
        List<Diagnostic<? extends JavaFileObject>> diagnostics = compile("test.Relative", """
            package test;

            /**
             * @see <a href="relative.html">Relative</a>
             * @see <a href="https://example.org/absolute">Absolute</a>
             */
            public class Relative {
            }
            """);

        assertThat(resource("test.Relative")).content().isEqualTo("\thttps://example.org/absolute\tAbsolute\n");
        assertThat(diagnostics).extracting(d -> d.getMessage(null)).anyMatch(m -> m.contains("relative.html"));
    }
}

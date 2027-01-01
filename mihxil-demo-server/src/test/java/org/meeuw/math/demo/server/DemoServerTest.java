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
package org.meeuw.math.demo.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.meeuw.math.demo.Shapes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

/**
 * The demo server, on a free port, serving the page of {@code mihxil-demo}.
 */
class DemoServerTest {

    private static DemoServer server;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @BeforeAll
    static void start() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        // tests run in the directory of this module
        server = DemoServer.start(port, Paths.get("..", DemoServer.DIRECTORY));
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    /**
     * The page of the demo is found from anywhere in the project, like from where the jar is built. In a project of its
     * own, as the index.html of the real one is generated, and not checked in.
     */
    @Test
    void findDirectory(@TempDir Path project) throws IOException {
        Path demo = Files.createDirectories(project.resolve(DemoServer.DIRECTORY));
        Files.writeString(demo.resolve("index.html"), "<html></html>");
        Path resources = Files.createDirectories(demo.resolve("resources"));
        Path target = Files.createDirectories(project.resolve("mihxil-demo-server").resolve("target"));
        assertThat(DemoServer.findDirectory(target)).isEqualTo(demo);
        assertThat(DemoServer.findDirectory(project)).isEqualTo(demo);
        assertThat(DemoServer.findDirectory(resources)).isEqualTo(demo);
        assertThat(DemoServer.findDirectory(project.getParent())).isEqualTo(project.getParent().resolve(DemoServer.DIRECTORY));
    }

    @Test
    void types() throws Exception {
        HttpResponse<String> response = get("/api/shapes/types");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(t -> assertThat(t).startsWith("application/json"));
        assertThat(response.body()).contains("\"TRIANGLE\"");
    }

    @Test
    void figure() throws Exception {
        HttpResponse<String> response = get("/api/shapes/figure?type=TRIANGLE&height=0.75&angle=20&fill=%236699cc&opaque=true&period=10&turnAround=centroid");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(t -> assertThat(t).startsWith(Shapes.SVG_MEDIA_TYPE));
        assertThat(response.body()).contains("<svg").contains("animateTransform").contains("data-centroid-at-origin=\"false\"");
    }

    @Test
    void solid() throws Exception {
        HttpResponse<String> response = get("/api/shapes/solid?type=CUBE&period=10&circumscribedSphere=true&touching=true");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("<svg").contains("Circumscribed sphere");
    }

    @Test
    void formulas() throws Exception {
        HttpResponse<String> response = get("/api/shapes/formulas?type=ELLIPSOID&height=0.8&ratio=0.4");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("<math", "volume: ");
    }

    @Test
    void unitConverter() throws Exception {
        HttpResponse<String> systems = get("/api/unitconverter/systems");
        assertThat(systems.statusCode()).isEqualTo(200);
        assertThat(systems.body()).contains("\"name\":\"SI\"");
        HttpResponse<String> table = get("/api/unitconverter/table?input=1%20m&system=all&digits=4");
        assertThat(table.statusCode()).isEqualTo(200);
        assertThat(table.body()).contains("\"units\":\"cm\"");
    }

    /**
     * Something that cannot be converted: the message says why, as in the browser.
     */
    @Test
    void notConvertible() throws Exception {
        HttpResponse<String> response = get("/api/unitconverter/table?input=blabla&system=all");
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("Not a physical number");
    }

    /**
     * The expression finder sends what it finds as server-sent events, and closes them when done.
     */
    @Test
    void expressionFinderEvents() throws Exception {
        HttpResponse<String> response = get("/api/expressionfinder/find?outcome=24&input=8%208%203%203");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(type -> assertThat(type).startsWith("text/event-stream"));
        assertThat(response.body())
            .contains("event: match\ndata: 8 / (3 - (8 / 3)) = 24")
            .contains("event: mathml\ndata: <math xmlns=\"http://www.w3.org/1998/Math/MathML\"><mfrac>")
            .contains("event: done\ndata: {\"field\":\"ℚ\",\"matches\":1,");
    }

    @Test
    void expressionFinderFailure() throws Exception {
        assertThat(get("/api/expressionfinder/find?outcome=24&input=8%20x").body()).contains("event: failure");
    }

    @Test
    void expressionFinderValidation() throws Exception {
        assertThat(get("/api/expressionfinder/outcomeError?outcome=24&input=8%208%203%203").body()).isEmpty();
        assertThat(get("/api/expressionfinder/inputError?outcome=24&input=8%20x").body()).isNotEmpty();
    }

    @Test
    void calculatorFields() throws Exception {
        assertThat(get("/api/calculator/fields").body()).contains("\"name\":\"rational\"");
        assertThat(get("/api/calculator/keys?field=integers").body()).contains("\"type\":\"element\"");
        assertThat(get("/api/calculator/validMaximalDuration?duration=5s").body()).isEqualTo("true");
    }

    /**
     * A shown result, rounded, is used with its full precision, like in the browser: but only by the same page.
     */
    @Test
    void calculatorRemembers() throws Exception {
        String calculate = "/api/calculator/calculate?field=real&maximalPrecision=3&session=";
        assertThat(get(calculate + "one&input=1%2F3").body()).contains("\"result\":\"0.333\"");
        assertThat(get(calculate + "one&input=0.333%20*%203").body()).contains("\"result\":\"1\"");
        assertThat(get(calculate + "other&input=0.333%20*%203").body()).contains("\"result\":\"0.999\"");
    }

    @Test
    void dateParser() throws Exception {
        assertThat(get("/api/dateparser/parse?input=2000-01-01%2016:00&zone=Europe/Amsterdam").body())
            .isEqualTo("2000-01-01T16:00+01:00[Europe/Amsterdam]");
        HttpResponse<String> wrong = get("/api/dateparser/parse?input=blabla%20x");
        assertThat(wrong.statusCode()).isEqualTo(400);
        assertThat(wrong.body()).contains("Lexical error");
    }

    @Test
    void notebook() throws Exception {
        assertThat(get("/api/notebook/evaluate?input=D%5Bx%5E3%2C%20x%5D").body()).contains("\"text\":\"3 x²\"");
        // (1 + 2 * i)^2, in the algebraic numbers
        assertThat(get("/api/notebook/evaluate?field=algebraic&input=(1%20%2B%202%20*%20i)%5E2").body()).contains("\"text\":\"-3 + 4 i\"");
        HttpResponse<String> wrong = get("/api/notebook/evaluate?input=N%5Bx%5D");
        assertThat(wrong.statusCode()).isEqualTo(400);
        assertThat(wrong.body()).contains("No value for x");
    }

    /**
     * A wrong parameter is the fault of the request, and the message says what is wrong.
     */
    @Test
    void wrongParameter() throws Exception {
        HttpResponse<String> response = get("/api/shapes/solid?type=CUBE&axis=1,2");
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("three numbers");
        HttpResponse<String> unknown = get("/api/shapes/solid?type=CUBE&colour=red");
        assertThat(unknown.statusCode()).isEqualTo(400);
        assertThat(unknown.body()).contains("colour");
    }

    /**
     * The page tells the frontend where the services are, instead of to run java in the browser.
     */
    @Test
    void backend() throws Exception {
        HttpResponse<String> response = get("/resources/js/backend.js");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("export const API = 'api';");
    }

    /**
     * Without a directory, the page bundled in the jar: here a small one, in the resources of the test. Its backend.js
     * is still replaced.
     */
    @Test
    void bundledPage() throws Exception {
        assertThat(DemoServer.bundled()).isTrue();
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        try (DemoServer bundled = DemoServer.start(port, null)) {
            String base = "http://localhost:" + bundled.getPort();
            assertThat(CLIENT.send(HttpRequest.newBuilder(URI.create(base + "/")).build(), HttpResponse.BodyHandlers.ofString()).body())
                .contains("a bundled page");
            assertThat(CLIENT.send(HttpRequest.newBuilder(URI.create(base + "/resources/js/backend.js")).build(), HttpResponse.BodyHandlers.ofString()).body())
                .contains("export const API = 'api';");
        }
    }

    /**
     * The rest of the page is that of the demo itself, also what it links to elsewhere in the project. Not its index.html,
     * which is generated, and not checked in, but see {@link #bundledPage()}.
     */
    @Test
    void page() throws Exception {
        assertThat(get("/resources/js/base.js").body()).contains("import { API as SERVER } from './backend.js';");
        assertThat(get("/resources/js/jars.js").statusCode()).isEqualTo(200);
    }

    /**
     * What the page links to elsewhere in the project, with symbolic links.
     */
    @Test
    void linked() throws Exception {
        assumeLinks();
        assertThat(get("/resources/css/demo.css").statusCode()).isEqualTo(200);
    }

    /**
     * The page links to its css and jars in docs/, with symbolic links, which git on windows normally makes files with
     * the path in them.
     */
    private static void assumeLinks() {
        assumeThat(Paths.get("..", DemoServer.DIRECTORY, "resources", "jars"))
            .as("resources/jars of the demo is a symbolic link, to docs/resources/jars")
            .isDirectory();
    }

    /**
     * java in the browser gets its jars in parts, also when it has some parts already, and asks for the others only if
     * the jar has not changed ({@code If-Range}).
     */
    @Test
    void parts() throws Exception {
        assumeLinks();
        String jar = "/resources/jars/" + JARS.matcher(get("/resources/js/jars.js").body()).results().findFirst().orElseThrow().group(1);
        HttpResponse<String> first = send(HttpRequest.newBuilder(uri(jar)).header("Range", "bytes=0-99").build());
        assertThat(first.statusCode()).isEqualTo(206);
        String lastModified = first.headers().firstValue("Last-Modified").orElseThrow();
        HttpResponse<String> second = send(HttpRequest.newBuilder(uri(jar)).header("Range", "bytes=100-199").header("If-Range", lastModified).build());
        assertThat(second.statusCode()).isEqualTo(206);
        assertThat(second.headers().firstValue("Content-Range")).hasValueSatisfying(r -> assertThat(r).startsWith("bytes 100-199/"));
        // changed since: all of it
        HttpResponse<String> changed = send(HttpRequest.newBuilder(uri(jar)).header("Range", "bytes=100-199").header("If-Range", "Thu, 01 Jan 2015 00:00:00 GMT").build());
        assertThat(changed.statusCode()).isEqualTo(200);
    }

    private static final java.util.regex.Pattern JARS = java.util.regex.Pattern.compile("\"([^\"]+\\.jar)\"");

    private static URI uri(String path) {
        return URI.create("http://localhost:" + server.getPort() + path);
    }

    private static HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + server.getPort() + path)).build(), HttpResponse.BodyHandlers.ofString());
    }
}

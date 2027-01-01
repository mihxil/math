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

import io.undertow.Undertow;
import io.undertow.server.handlers.resource.*;
import lombok.Getter;
import lombok.extern.java.Log;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import org.jboss.resteasy.plugins.server.undertow.UndertowJaxrsServer;

/**
 * Serves the demo, with the java work done here instead of in the browser: the services of {@link DemoApplication}
 * under {@value DemoApplication#PATH}, and the page of the demo, as it is: from a directory, or from the jar itself, if it
 * was {@link #PAGE bundled} in it. Only its {@code resources/js/backend.js} is replaced by one that tells the frontend
 * where the services are, so that it calls them instead of running java itself, for as far as there are services for it.
 * <p>
 * Run it with {@code java -jar mihxil-demo-server/target/mihxil-demo-server-<version>.jar [port] [directory] [host]}: by default
 * on port {@value #PORT}, only for this computer itself ({@value #HOST}), and with the page bundled in the jar, or else from
 * the directory {@value #DIRECTORY} of the project, which it looks for where it is started, and above that, see
 * {@link #findDirectory(Path)}. In a container it listens to all its addresses, {@code 0.0.0.0}: {@code java -jar <jar> 8080 - 0.0.0.0},
 * see the {@code Dockerfile}.
 *
 * @since 1.1
 */
@Log
public final class DemoServer implements AutoCloseable {

    /**
     * The port, if none is given.
     */
    public static final int PORT = 8080;

    /**
     * The directory of the page of the demo, if none is given: that of {@code mihxil-demo}, relative to the root of
     * the project.
     */
    public static final String DIRECTORY = "mihxil-demo";

    /**
     * The host, or address, to listen to, if none is given: only this computer itself.
     */
    public static final String HOST = "localhost";

    /**
     * Where on the class path the files are that replace those of the directory.
     */
    static final String OWN = "org/meeuw/math/demo/server/static";

    /**
     * Where on the class path the page of the demo is, if it is bundled in the jar, by {@code bundle-page.sh}.
     */
    static final String PAGE = "org/meeuw/math/demo/server/page";

    /**
     * An argument that stands for the default.
     */
    static final String DEFAULT = "-";

    @Getter
    private final int port;
    private final UndertowJaxrsServer server;

    private DemoServer(int port, UndertowJaxrsServer server) {
        this.port = port;
        this.server = server;
    }

    /**
     * Starts serving, only for this computer itself.
     *
     * @param port      the port
     * @param directory the directory of the page of the demo, with its {@code index.html}, or {@code null} for the
     *                  page bundled in the jar
     */
    public static DemoServer start(int port, Path directory) {
        return start(HOST, port, directory);
    }

    /**
     * Starts serving.
     *
     * @param host      the host, or address, to listen to, like {@code 0.0.0.0} for all
     * @param port      the port
     * @param directory the directory of the page of the demo, with its {@code index.html}, or {@code null} for the
     *                  page bundled in the jar
     */
    public static DemoServer start(String host, int port, Path directory) {
        ResourceManager page;
        String from;
        if (directory == null) {
            page = new ClassPathResourceManager(DemoServer.class.getClassLoader(), PAGE);
            from = "the page in the jar";
        } else {
            Path base = directory.toAbsolutePath().normalize();
            // its resources link to the generated ones elsewhere in the project, like docs/resources/jars
            // relative to the base: undertow takes only a path starting with the separator as absolute, so on
            // windows an absolute one, like D:\a\math, would be appended to the base, and no link followed
            page = PathResourceManager.builder()
                .setBase(base)
                .setFollowLinks(true)
                .setSafePaths(new String[] {".."})
                .build();
            from = base.toString();
        }
        ClassPathResourceManager own = new ClassPathResourceManager(DemoServer.class.getClassLoader(), OWN);
        ResourceSupplier both = (exchange, path) -> {
            Resource replaced = own.getResource(path);
            return replaced != null ? replaced : page.getResource(path);
        };
        UndertowJaxrsServer server = new UndertowJaxrsServer();
        // in a context of its own, next to the files
        server.deploy(DemoApplication.class, DemoApplication.PATH);
        server.addResourcePrefixPath("/", new RangeResourceHandler(both).setWelcomeFiles("index.html"));
        server.start(Undertow.builder().addHttpListener(port, host));
        log.info(() -> "Serving " + from + " on http://" + host + ":" + port + "/, with the services under " + DemoApplication.PATH);
        return new DemoServer(port, server);
    }

    @Override
    public void close() {
        server.stop();
    }

    /**
     * @param args the port, the directory of the page of the demo ({@value #DEFAULT} for the default, to be able to give
     *             a host), and the host to listen to, all optional; or {@code notebook}, and the arguments of the
     *             {@link NotebookCli notebook on the command line}, which is then started instead
     */
    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("notebook")) {
            // the notebook on the command line, instead of the server
            NotebookCli.main(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        int port = args.length > 0 ? Integer.parseInt(args[0]) : PORT;
        Path directory;
        if (args.length > 1 && !args[1].equals(DEFAULT)) {
            directory = Paths.get(args[1]);
        } else if (bundled()) {
            directory = null;
        } else {
            directory = findDirectory(Paths.get("").toAbsolutePath());
        }
        if (directory != null && !Files.isRegularFile(directory.resolve("index.html"))) {
            throw new IllegalArgumentException("No index.html in " + directory.toAbsolutePath().normalize() + ": give the directory of the page of the demo");
        }
        DemoServer server = start(args.length > 2 ? args[2] : HOST, port, directory);
        // it serves until the process stops, like with ctrl-c
        Runtime.getRuntime().addShutdownHook(new Thread(server::close, "stop"));
    }

    /**
     * Whether the page of the demo is bundled in the jar.
     */
    static boolean bundled() {
        return DemoServer.class.getClassLoader().getResource(PAGE + "/index.html") != null;
    }

    /**
     * The directory {@value #DIRECTORY}, with the page of the demo: the given directory itself, or that in it, or else
     * in one of the directories above it. So it is found from anywhere in the project, like from where the jar is built.
     *
     * @param from where to start looking, like where the server is started
     * @return the directory, or, if it is not found, {@value #DIRECTORY} in the given one, which then does not exist
     */
    static Path findDirectory(Path from) {
        for (Path dir = from.toAbsolutePath().normalize(); dir != null; dir = dir.getParent()) {
            if (dir.getFileName() != null && dir.getFileName().toString().equals(DIRECTORY) && Files.isRegularFile(dir.resolve("index.html"))) {
                return dir;
            }
            Path in = dir.resolve(DIRECTORY);
            if (Files.isRegularFile(in.resolve("index.html"))) {
                return in;
            }
        }
        return from.resolve(DIRECTORY);
    }
}

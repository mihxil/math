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
package org.meeuw.math.text;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The {@code @see <a href="https://...">title</a>} links of the Javadoc of classes, fields, enum constants and methods, at runtime.
 * <p>
 * This makes it possible to have the sources of facts and values only in the Javadoc, and still show them to the user, e.g. in
 * a {@link org.meeuw.math.abstractalgebra.Description}. The links are copied from the Javadoc to resources during the build, by an
 * annotation processor ({@code mihxil-javadoc-links}, which is only used at build time). If that was not used while compiling
 * the class (or if the class has no such links) the result is simply empty.
 * <p>
 * A link without text gets a title derived from its url (see {@link Link#of(URI)}).
 *
 * @since 1.1
 */
public final class JavadocLinks {

    // Must be the same as what the annotation processor writes.
    private static final String DIRECTORY = "/META-INF/javadoc-links/";
    private static final String EXTENSION = ".links";

    private static final ClassValue<Map<String, List<Link>>> CACHE = new ClassValue<>() {
        @Override
        protected Map<String, List<Link>> computeValue(Class<?> type) {
            return read(type);
        }
    };

    private JavadocLinks() {
    }

    /**
     * The links of the Javadoc of the class itself.
     */
    public static List<Link> of(Class<?> type) {
        return of(type, "");
    }

    /**
     * The links of the Javadoc of a field (or enum constant) of the given class.
     *
     * @param name the name of the field
     */
    public static List<Link> of(Class<?> type, String name) {
        return CACHE.get(type).getOrDefault(name, List.of());
    }

    public static List<Link> of(Field field) {
        return of(field.getDeclaringClass(), field.getName());
    }

    public static List<Link> of(Enum<?> constant) {
        return of(constant.getDeclaringClass(), constant.name());
    }

    public static List<Link> of(Method method) {
        return of(method.getDeclaringClass(), method.getName() + Arrays.stream(method.getParameterTypes())
            .map(Class::getTypeName)
            .collect(Collectors.joining(",", "(", ")")));
    }

    /**
     * Concatenates links, leaving out those with an url that is already present earlier.
     * Useful to combine links from Javadoc with explicit ones.
     */
    @SafeVarargs
    public static List<Link> merge(List<Link>... links) {
        Map<String, Link> result = new LinkedHashMap<>();
        Stream.of(links).flatMap(List::stream).forEach(l -> result.putIfAbsent(l.url(), l));
        return List.copyOf(result.values());
    }

    private static Map<String, List<Link>> read(Class<?> type) {
        try (InputStream stream = type.getResourceAsStream(DIRECTORY + type.getName() + EXTENSION)) {
            if (stream == null) {
                return Map.of();
            }
            Map<String, List<Link>> result = new HashMap<>();
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] columns = line.split("\t", 3);
                if (columns.length < 2) {
                    continue;
                }
                URI url = URI.create(columns[1]);
                String title = columns.length > 2 ? columns[2] : "";
                Link link = title.isEmpty() ? Link.of(url) : new Link(title, columns[1]);
                result.computeIfAbsent(columns[0], k -> new ArrayList<>()).add(link);
            }
            result.replaceAll((k, v) -> List.copyOf(v));
            return Map.copyOf(result);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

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

import org.meeuw.math.text.Link;

/**
 * Writes {@link Writable objects}, collections, maps, strings, numbers and booleans as JSON, which javascript can simply parse. A complete
 * JSON library would be overkill, and would have to be downloaded by the browser too.
 * <p>
 * Objects name their fields themselves. Determining them by reflection (e.g. of records) is not supported by cheerpj.
 */
final class Json {

    private Json() {
    }

    /**
     * Something that is written as a JSON object.
     */
    interface Writable {
        /**
         * @return the fields, in the order in which they are written. Values can be {@code null}.
         */
        Map<String, Object> fields();
    }

    /**
     * The fields of a {@link Writable}.
     *
     * @param namesAndValues alternately a name and its value
     */
    static Map<String, Object> fields(Object... namesAndValues) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            result.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }
        return result;
    }

    static String of(Object object) {
        StringBuilder builder = new StringBuilder();
        write(builder, object);
        return builder.toString();
    }

    private static void write(StringBuilder builder, Object object) {
        if (object == null) {
            builder.append("null");
        } else if (object instanceof CharSequence string) {
            string(builder, string);
        } else if (object instanceof Number || object instanceof Boolean) {
            builder.append(object);
        } else if (object instanceof Collection<?> collection) {
            builder.append('[');
            String separator = "";
            for (Object element : collection) {
                builder.append(separator);
                write(builder, element);
                separator = ",";
            }
            builder.append(']');
        } else if (object instanceof Writable writable) {
            write(builder, writable.fields());
        } else if (object instanceof Link link) {
            write(builder, fields("title", link.title(), "url", link.url()));
        } else if (object instanceof Map<?, ?> map) {
            builder.append('{');
            String separator = "";
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                builder.append(separator);
                string(builder, String.valueOf(entry.getKey()));
                builder.append(':');
                write(builder, entry.getValue());
                separator = ",";
            }
            builder.append('}');
        } else {
            throw new IllegalArgumentException("Cannot write " + object.getClass() + " as JSON");
        }
    }

    private static void string(StringBuilder builder, CharSequence string) {
        builder.append('"');
        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            switch (c) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\n' -> builder.append("\\n");
                case '\t' -> builder.append("\\t");
                default -> {
                    if (c < 0x20) {
                        builder.append(String.format("\\u%04x", (int) c));
                    } else {
                        builder.append(c);
                    }
                }
            }
        }
        builder.append('"');
    }
}

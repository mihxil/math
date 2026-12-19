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
package org.meeuw.math.abstractalgebra;

import java.net.URI;
import java.util.List;

import org.checkerframework.checker.nullness.qual.NonNull;

import org.meeuw.math.text.Link;

/**
 * A description of an {@link AlgebraicStructure algebraic structure} (see {@link AlgebraicStructure#getDescription()}), or of other things
 * like numerals or systems of measurements: a text, and optionally some {@link Link links}
 * to more information (like a wikipedia page). Similar to 'external documentation' in OpenAPI.
 *
 * @param text a (short) text describing the structure
 * @param links links to more information, empty if there are none. Since 1.1 there can be more than one (it was a single, optional, url before).
 * @since 0.24
 */
public record Description(@NonNull String text, @NonNull List<Link> links) {

    public Description {
        if (text == null) {
            throw new IllegalArgumentException("The text of a description cannot be null");
        }
        links = links == null ? List.of() : List.copyOf(links);
    }

    public static Description of(@NonNull String text) {
        return new Description(text, List.of());
    }

    /**
     * The title of the link is derived from the url, see {@link Link#of(URI)}.
     */
    public static Description of(@NonNull String text, @NonNull String url) {
        return new Description(text, List.of(Link.of(URI.create(url))));
    }

    /**
     * @since 1.1
     */
    public static Description of(@NonNull String text, @NonNull Link... links) {
        return new Description(text, List.of(links));
    }

    /**
     * @since 1.1
     */
    public static Description of(@NonNull String text, @NonNull List<Link> links) {
        return new Description(text, links);
    }

    @Override
    public String toString() {
        return text;
    }
}

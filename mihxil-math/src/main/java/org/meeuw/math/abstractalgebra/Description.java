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
import java.util.Optional;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * A description of an {@link AlgebraicStructure algebraic structure} (see {@link AlgebraicStructure#getDescription()}): a text, and optionally a link
 * to more information (like a wikipedia page). Similar to 'external documentation' in OpenAPI.
 *
 * @param text a (short) text describing the structure
 * @param url a link to more information, or {@code null}
 * @since 0.24
 */
public record Description(@NonNull String text, @Nullable URI url) {

    public Description {
        if (text == null) {
            throw new IllegalArgumentException("The text of a description cannot be null");
        }
    }

    public static Description of(@NonNull String text) {
        return new Description(text, null);
    }

    public static Description of(@NonNull String text, @NonNull String url) {
        return new Description(text, URI.create(url));
    }

    /**
     * @return the link to more information, if there is one
     */
    public Optional<URI> getUrl() {
        return Optional.ofNullable(url);
    }

    @Override
    public String toString() {
        return text;
    }
}

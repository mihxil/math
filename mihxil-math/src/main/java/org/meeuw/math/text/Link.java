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

import java.net.URI;
import java.util.Objects;

/**
 * A link to a page with more information, e.g. the source of a value or a notation. These are the same as the {@code @see} links in the
 * Javadoc, but available at runtime, so that they can be shown to the user.
 *
 * @param title what the link is called, like {@code Wikipedia: Roman numerals}
 * @param url   where it points to. Must be an absolute URL.
 * @since 1.1
 */
public record Link(String title, String url) {

    public Link {
        Objects.requireNonNull(title, "title");
        if (!URI.create(url).isAbsolute()) {
            throw new IllegalArgumentException("Not an absolute URL: " + url);
        }
    }

    /**
     * A link of which the title is derived from the url: {@code Wikipedia: Group (mathematics)} for a Wikipedia page, and otherwise the host.
     */
    public static Link of(URI url) {
        String host = url.getHost();
        String path = url.getPath();
        if (host != null && host.endsWith(".wikipedia.org") && path != null && path.startsWith("/wiki/")) {
            return new Link("Wikipedia: " + path.substring("/wiki/".length()).replace('_', ' '), url.toString());
        }
        return new Link(host == null ? url.toString() : host, url.toString());
    }

    @Override
    public String toString() {
        return title + " <" + url + ">";
    }
}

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
package org.meeuw.test.math.text;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.meeuw.math.text.JavadocLinks;
import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * These links come from the build: the annotation processor copies them from the Javadoc of this very class.
 *
 * @see <a href="https://en.wikipedia.org/wiki/Javadoc">Javadoc</a>
 */
class JavadocLinksTest {

    /**
     * @see <a href="https://example.org/field">A field</a>
     */
    static final String FIELD = "field";

    enum Constants {
        /**
         * @see <a href="https://example.org/a">A</a>
         * @see <a href="https://example.org/b">B</a>
         */
        A,
        B
    }

    /**
     * @see <a href="https://example.org/method">A method</a>
     */
    static void method(int i, String[] strings, List<String> list, Constants constants) {
    }

    @Test
    void ofClass() {
        assertThat(JavadocLinks.of(JavadocLinksTest.class)).containsExactly(
            new Link("Javadoc", "https://en.wikipedia.org/wiki/Javadoc"));
    }

    @Test
    void ofField() throws NoSuchFieldException {
        assertThat(JavadocLinks.of(JavadocLinksTest.class.getDeclaredField("FIELD"))).containsExactly(
            new Link("A field", "https://example.org/field"));
    }

    @Test
    void ofEnumConstant() {
        assertThat(JavadocLinks.of(Constants.A)).containsExactly(
            new Link("A", "https://example.org/a"),
            new Link("B", "https://example.org/b"));
        assertThat(JavadocLinks.of(Constants.B)).isEmpty();
    }

    @Test
    void ofMethod() throws NoSuchMethodException {
        assertThat(JavadocLinks.of(JavadocLinksTest.class.getDeclaredMethod("method", int.class, String[].class, List.class, Constants.class)))
            .containsExactly(new Link("A method", "https://example.org/method"));
    }

    @Test
    void withoutLinks() {
        assertThat(JavadocLinks.of(String.class)).isEmpty();
        assertThat(JavadocLinks.of(JavadocLinksTest.class, "doesNotExist")).isEmpty();
    }

    @Test
    void mergeLeavesOutDuplicateUrls() {
        Link a = new Link("A", "https://example.org/a");
        assertThat(JavadocLinks.merge(
            List.of(a),
            List.of(new Link("Other title", "https://example.org/a"), new Link("B", "https://example.org/b"))
        )).containsExactly(a, new Link("B", "https://example.org/b"));
    }
}

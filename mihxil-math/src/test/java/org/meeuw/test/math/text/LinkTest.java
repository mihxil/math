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

import java.net.URI;

import org.junit.jupiter.api.Test;

import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LinkTest {

    @Test
    void absoluteUrl() {
        Link link = new Link("Wikipedia: Roman numerals", "https://en.wikipedia.org/wiki/Roman_numerals");
        assertThat(link.title()).isEqualTo("Wikipedia: Roman numerals");
        assertThat(link.url()).isEqualTo("https://en.wikipedia.org/wiki/Roman_numerals");
    }

    @Test
    void relativeUrlIsRejected() {
        assertThatThrownBy(() -> new Link("Roman numerals", "wiki/Roman_numerals")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void titleFromUrl() {
        assertThat(Link.of(URI.create("https://en.wikipedia.org/wiki/Group_(mathematics)")))
            .isEqualTo(new Link("Wikipedia: Group (mathematics)", "https://en.wikipedia.org/wiki/Group_(mathematics)"));
        assertThat(Link.of(URI.create("https://arxiv.org/abs/2603.21852")).title()).isEqualTo("arxiv.org");
    }
}

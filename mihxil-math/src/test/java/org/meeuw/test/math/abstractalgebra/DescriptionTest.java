/*
 *  Copyright 2026 Michiel Meeuwissen
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.meeuw.test.math.abstractalgebra;

import org.junit.jupiter.api.Test;

import org.meeuw.math.abstractalgebra.Description;
import org.meeuw.math.text.Link;

import static org.assertj.core.api.Assertions.assertThat;

class DescriptionTest {

    @Test
    void withUrl() {
        Description description = Description.of("A group", "https://en.wikipedia.org/wiki/Group_(mathematics)");
        assertThat(description.links()).containsExactly(new Link("Wikipedia: Group (mathematics)", "https://en.wikipedia.org/wiki/Group_(mathematics)"));
    }

    @Test
    void withMoreLinks() {
        Description description = Description.of("A group", new Link("a", "https://a.org/"), new Link("b", "https://b.org/"));
        assertThat(description.links()).extracting(Link::title).containsExactly("a", "b");
    }

    @Test
    void withoutLink() {
        assertThat(Description.of("A group").links()).isEmpty();
    }
}

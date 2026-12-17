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

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonTest {

    record Unit(String symbol, List<String> aliases, boolean own, Integer size) implements Json.Writable {

        @Override
        public Map<String, Object> fields() {
            return Json.fields("symbol", symbol, "aliases", aliases, "own", own, "size", size);
        }
    }

    @Test
    void objects() {
        assertThat(Json.of(List.of(new Unit("m", List.of("meter", "metre"), true, null))))
            .isEqualTo("[{\"symbol\":\"m\",\"aliases\":[\"meter\",\"metre\"],\"own\":true,\"size\":null}]");
    }

    @Test
    void escapes() {
        assertThat(Json.of("a \"b\" c\\d\ne\tf\u0001 𓎆")).isEqualTo("\"a \\\"b\\\" c\\\\d\\ne\\tf\\u0001 𓎆\"");
    }

    @Test
    void maps() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("a", 1);
        map.put("b", List.of());
        assertThat(Json.of(map)).isEqualTo("{\"a\":1,\"b\":[]}");
    }

    @Test
    void otherObjects() {
        assertThatThrownBy(() -> Json.of(new Object())).isInstanceOf(IllegalArgumentException.class);
    }
}

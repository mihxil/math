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

import io.undertow.server.HttpServerExchange;
import io.undertow.server.handlers.resource.Resource;
import io.undertow.server.handlers.resource.ResourceHandler;
import io.undertow.server.handlers.resource.ResourceSupplier;
import io.undertow.util.DateUtils;
import io.undertow.util.Headers;

import java.util.Date;

/**
 * Serves files, like {@link ResourceHandler}, but decides itself whether a part of a file is asked for only if it has
 * not changed ({@code If-Range}). Undertow compares the time in that to the millisecond, while it is in seconds, so it
 * sends the whole file instead of the part even if the file has not changed. java in the browser (cheerpj) gets its jars
 * in parts, and stops at that.
 *
 * @see <a href="https://www.rfc-editor.org/rfc/rfc9110#name-if-range">RFC 9110: If-Range</a>
 * @since 1.1
 */
class RangeResourceHandler extends ResourceHandler {

    private final ResourceSupplier resources;

    RangeResourceHandler(ResourceSupplier resources) {
        super(resources);
        this.resources = resources;
    }

    @Override
    public void handleRequest(HttpServerExchange exchange) throws Exception {
        String ifRange = exchange.getRequestHeaders().getFirst(Headers.IF_RANGE);
        if (ifRange != null) {
            // the part if it has not changed since then, otherwise all of it
            if (!unchangedSince(resources.getResource(exchange, exchange.getRelativePath()), DateUtils.parseDate(ifRange))) {
                exchange.getRequestHeaders().remove(Headers.RANGE);
            }
            exchange.getRequestHeaders().remove(Headers.IF_RANGE);
        }
        super.handleRequest(exchange);
    }

    /**
     * Whether the resource has not changed since then, in whole seconds, like the times in HTTP. Not if that is not
     * known, like for an ETag instead of a time, which these files do not have.
     */
    static boolean unchangedSince(Resource resource, Date since) {
        Date lastModified = resource == null ? null : resource.getLastModified();
        return lastModified != null && since != null && lastModified.getTime() / 1000 <= since.getTime() / 1000;
    }
}

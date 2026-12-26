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

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import java.time.DateTimeException;
import java.time.ZoneId;

import org.meeuw.time.parser.DynamicDateTime;

/**
 * Parses dates and times, like {@code tomorrow at noon}, with {@link DynamicDateTime}, for the date demo.
 * <p>
 * It is used in two ways. In the browser, the demo calls its java directly: <a href="https://cheerpj.com/">cheerpj</a>
 * runs it there. And it is a REST service of a server ({@code mihxil-demo-server}), by its JAX-RS annotations, with
 * {@link #parse}. cheerpj has no JAX-RS, so it ignores the annotations, which are only needed while compiling.
 *
 * @since 1.1
 */
@Path("dateparser")
public class DateParser {

    /**
     * Only for JAX-RS, which makes an instance to call the {@link #parse service} on, though it is static.
     */
    public DateParser() {
    }

    /**
     * @param input what to parse
     * @param zone  the time zone, like {@code Europe/Amsterdam}, that of the page, as the server may be in another one. Empty for
     *              that of the java that runs it.
     * @return the date and time
     * @throws IllegalArgumentException if it cannot be parsed, with the reason, and where
     */
    @GET
    @Path("parse")
    @Produces(MediaType.TEXT_PLAIN)
    public static String parse(@QueryParam("input") @DefaultValue("") String input, @QueryParam("zone") @DefaultValue("") String zone) {
        ZoneId zoneId;
        try {
            zoneId = zone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zone);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Not a time zone: " + zone, e);
        }
        return DynamicDateTime.parse(input, zoneId).toString();
    }
}

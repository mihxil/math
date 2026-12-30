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

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;

import javax.xml.transform.TransformerException;

import org.meeuw.math.demo.Shapes;

/**
 * {@link Shapes} as a REST service: its methods get the query of the request as it is, like
 * {@code /shapes/solid?type=CUBE&period=10&info=true}, which they read as {@link Shapes.Parameters}. In the browser the
 * same methods get the same query as a string, from javascript.
 *
 * @since 1.1
 */
@Path("shapes")
public class ShapesResource {

    @Context
    UriInfo uriInfo;

    /**
     * See {@link Shapes#types()}.
     */
    @GET
    @Path("types")
    @Produces(MediaType.APPLICATION_JSON)
    public String types() {
        return Shapes.types();
    }

    /**
     * See {@link Shapes#svg(String)}.
     */
    @GET
    @Path("solid")
    @Produces(Shapes.SVG_MEDIA_TYPE)
    public String solid() throws TransformerException {
        return Shapes.svg(query());
    }

    /**
     * See {@link Shapes#figure(String)}.
     */
    @GET
    @Path("figure")
    @Produces(Shapes.SVG_MEDIA_TYPE)
    public String figure() throws TransformerException {
        return Shapes.figure(query());
    }

    /**
     * See {@link Shapes#formulas(String)}.
     */
    @GET
    @Path("formulas")
    @Produces(MediaType.TEXT_HTML)
    public String formulas() {
        return Shapes.formulas(query());
    }

    private String query() {
        return uriInfo.getRequestUri().getRawQuery();
    }
}

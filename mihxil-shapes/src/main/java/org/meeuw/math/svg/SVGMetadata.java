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
package org.meeuw.math.svg;

import lombok.With;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * What an SVG document says about itself. Every document says what created it, in a comment before its root element,
 * like other programs do, with where it comes from and where it can be tried. The rest is optional, and only written if set: a {@code <title>}, and a {@code <metadata>} block with the
 * title, author, license and source, in Dublin Core and Creative Commons terms (in RDF), like Inkscape writes it.
 *
 * @param title   the title of the image
 * @param author  who made it
 * @param license the URL of its license, e.g. {@code https://creativecommons.org/licenses/by-sa/4.0/}
 * @param source  where it comes from, e.g. the URL of the page or the code that made it
 * @see <a href="https://www.w3.org/TR/SVG2/struct.html#MetadataElement">SVG 2: The metadata element</a>
 * @see <a href="https://www.dublincore.org/specifications/dublin-core/dces/">Dublin Core Metadata Element Set</a>
 * @see <a href="https://wiki.creativecommons.org/wiki/CC_REL">Creative Commons Rights Expression Language</a>
 * @since 1.1
 */
@With
public record SVGMetadata(@Nullable String title, @Nullable String author, @Nullable String license, @Nullable String source) {

    /**
     * Nothing but what created it.
     */
    public static final SVGMetadata EMPTY = new SVGMetadata(null, null, null, null);

    /**
     * Where this library comes from.
     */
    public static final String URL = "https://github.com/mihxil/math";

    /**
     * Where it can be tried, in the browser.
     */
    public static final String DEMO = "https://mihxil.github.io/math/DEMO.html#demo_shapes";

    static final String RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#";
    static final String DC = "http://purl.org/dc/elements/1.1/";
    static final String CC = "http://creativecommons.org/ns#";
    static final String XMLNS = "http://www.w3.org/2000/xmlns/";

    /**
     * What creates the documents: this library, and where it comes from. Without its version, so that the documents
     * don't change with every version.
     */
    public static String generator() {
        return "mihxil-shapes (" + URL + ")";
    }

    /**
     * Writes it: the comment before the root element of the document, the rest at the top of it.
     */
    void write(Document document, Element root) {
        document.insertBefore(document.createComment(" Created with " + generator() + ", see also " + DEMO + " "), root);
        if (title != null) {
            Element element = SVG.createElement(document, "title");
            element.setTextContent(title);
            root.appendChild(element);
        }
        if (title == null && author == null && license == null && source == null) {
            return;
        }
        Element metadata = SVG.createElement(document, "metadata");
        Element rdf = document.createElementNS(RDF, "rdf:RDF");
        rdf.setAttributeNS(XMLNS, "xmlns:rdf", RDF);
        rdf.setAttributeNS(XMLNS, "xmlns:dc", DC);
        rdf.setAttributeNS(XMLNS, "xmlns:cc", CC);
        Element work = document.createElementNS(CC, "cc:Work");
        work.setAttributeNS(RDF, "rdf:about", "");
        text(document, work, DC, "dc:format", "image/svg+xml");
        if (title != null) {
            text(document, work, DC, "dc:title", title);
        }
        if (author != null) {
            Element creator = document.createElementNS(DC, "dc:creator");
            Element agent = document.createElementNS(CC, "cc:Agent");
            text(document, agent, DC, "dc:title", author);
            creator.appendChild(agent);
            work.appendChild(creator);
        }
        if (source != null) {
            text(document, work, DC, "dc:source", source);
        }
        if (license != null) {
            Element element = document.createElementNS(CC, "cc:license");
            element.setAttributeNS(RDF, "rdf:resource", license);
            work.appendChild(element);
        }
        rdf.appendChild(work);
        metadata.appendChild(rdf);
        root.appendChild(metadata);
    }

    private static void text(Document document, Element parent, String namespace, String name, String text) {
        Element element = document.createElementNS(namespace, name);
        element.setTextContent(text);
        parent.appendChild(element);
    }
}

package org.meeuw.math.svg;

import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static java.lang.System.Logger.Level.WARNING;

public class SVG {

    private static final System.Logger log = System.getLogger(SVG.class.getName());

    public static final DocumentBuilder DOCUMENT_BUILDER;

    static final Transformer TRANSFORMER;

    static {

        final DocumentBuilderFactory documentBuilderFactory = DocumentBuilderFactory.newInstance();
        DocumentBuilder proposal;
        try {
            proposal = documentBuilderFactory.newDocumentBuilder();

        } catch (ParserConfigurationException e) {
            log.log(WARNING, e.getMessage());
            proposal = null; // will fail later
        }
        DOCUMENT_BUILDER = proposal;
    }
    static {
        final TransformerFactory transFactory = TransformerFactory.newInstance();
        Transformer proposal;
        try {
            proposal = transFactory.newTransformer();
            proposal.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            proposal.setOutputProperty(OutputKeys.INDENT, "yes");
        } catch (TransformerConfigurationException e) {
            log.log(WARNING, e.getMessage());
            proposal = null; // will fail later
        }
        TRANSFORMER = proposal;
    }



    public static final String SVG_NAMESPACE = "http://www.w3.org/2000/svg";

    /**
     * The {@code class} of what is drawn around a shape, like its circumscribed circle or cuboid, so that it can be
     * styled, e.g. to stand out against another background.
     *
     * @since 1.1
     */
    public static final String CIRCUMSCRIBED = "mihxil-circumscribed";

    /**
     * The {@code class} of what is drawn in a shape, like the inscribed circle of a regular polygon.
     *
     * @since 1.1
     */
    public static final String INSCRIBED = "mihxil-inscribed";

    private SVG() {
        // utility class
    }

    public static  Element createElement(Document document, String name) {
        return document.createElementNS(SVG_NAMESPACE, name);
    }


    public static void marshal(
        Document document, StreamResult result) throws TransformerException {
        TRANSFORMER.transform(new DOMSource(document), result);
    }

    public static void marshal(SVGDocument<?, ?> document, StreamResult result) throws TransformerException {
        marshal(
            document.buildDocument(),
            result
        );
    }


}

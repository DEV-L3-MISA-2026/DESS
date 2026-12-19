package com.dess.shared.text;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;

/**
 * Opens uploaded XML with the JDK streaming parser, with document type declarations and
 * external entities turned off, so a file cannot make the server read other files or expand
 * entities without limit (XXE, XML external entity attacks).
 */
final class SafeXml
{
    private SafeXml()
    {
    }

    /**
     * @param content XML bytes; the parser reads the encoding from the XML declaration
     * @return a reader positioned before the first event
     * @throws XMLStreamException when the parser cannot start
     */
    static XMLStreamReader open(byte[] content) throws XMLStreamException
    {
        // The JDK factory, not the server's, so tests and WildFly parse the same way.
        XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.IS_COALESCING, true);
        return factory.createXMLStreamReader(new ByteArrayInputStream(content));
    }
}

/*
 * Copyright (c) 2008-2026, Heng Yuan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.yuanheng.cookcc.input.xml;

import java.io.IOException;

import org.apache.xerces.parsers.DOMParser;
import org.apache.xerces.xni.*;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.ext.EntityResolver2;

/**
 * An XML parser that keeps the line number of each element, as its user data "line".
 *
 * @author  Heng Yuan
 * @since   1.0.0
 */
class LineNumberDOMParser extends DOMParser
{
    /**
     * Reads the DTD that comes with CookCC, whatever the DOCTYPE names, so that no
     * file is downloaded.  No other file is read.
     */
    private final EntityResolver2 m_entityResolver = new EntityResolver2 ()
    {
        @Override
        public InputSource getExternalSubset (String name, String baseURI)
        {
            return null;
        }

        @Override
        public InputSource resolveEntity (String publicId, String systemId) throws SAXException, IOException
        {
            return resolveEntity ("[dtd]", publicId, null, systemId);
        }

        @Override
        public InputSource resolveEntity (String name, String publicId, String baseURI, String systemId) throws SAXException, IOException
        {
            if (!"[dtd]".equals (name))
            {
                throw new SAXParseException ("The entity \"" + name + "\" is in another file, which is not supported.",
                                             publicId, systemId, m_locator.getLineNumber (), m_locator.getColumnNumber ());
            }
            return new InputSource (getClass ().getClassLoader ().getResourceAsStream ("cookcc.dtd"));
        }
    };
    private XMLLocator m_locator;

    public LineNumberDOMParser ()
    {
        try
        {
            setFeature ("http://apache.org/xml/features/dom/defer-node-expansion", false);
            // The text of an element is put together from its child nodes, so
            // there must be none for comments, and entities must be replaced by
            // their text.
            setFeature ("http://apache.org/xml/features/include-comments", false);
            setFeature ("http://apache.org/xml/features/dom/create-entity-ref-nodes", false);
            setEntityResolver (m_entityResolver);
        }
        catch (Exception ex)
        {
            ex.printStackTrace ();
        }
    }

    @Override
    public void startElement (QName element, XMLAttributes attributes, Augmentations augs) throws XNIException
    {
        super.startElement (element, attributes, augs);

        Node node = null;
        try
        {
            node = (Node)this.getProperty ("http://apache.org/xml/properties/dom/current-element-node");
        }
        catch (Exception ex)
        {
            ex.printStackTrace ();
        }
        if (node != null)
            node.setUserData ("line", Integer.valueOf (m_locator.getLineNumber ()), null);
    }

    @Override
    public void startDocument (XMLLocator locator, String encoding, NamespaceContext namespaceContext, Augmentations augs) throws XNIException
    {
        m_locator = locator;
        super.startDocument (locator, encoding, namespaceContext, augs);
        Node node = null;
        try
        {
            node = (Node)this.getProperty ("http://apache.org/xml/properties/dom/current-element-node");
        }
        catch (Exception ex)
        {
        }

        if (node != null)
            node.setUserData ("line", Integer.valueOf (locator.getLineNumber ()), null);
    }
}

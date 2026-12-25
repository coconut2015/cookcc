/*
 * Copyright (c) 2026, Heng Yuan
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
package org.yuanheng.cookcc.codegen.xtx;

import java.io.StringReader;
import java.util.*;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Small helpers for reading an XTX document.
 *
 * @author  Heng Yuan
 * @since   1.0
 */
public class XtxReader
{
    private XtxReader ()
    {
    }

    /**
     * Parses an XTX document.  A DOCTYPE line is allowed, but the DTD is
     * not read.
     *
     * @param   xtx
     *          the document.
     * @return  the root element.
     * @throws  Exception
     *          if the document cannot be parsed, or its version is not one this reader knows.
     */
    public static Element parse (String xtx) throws Exception
    {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance ();
        factory.setFeature ("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder ();
        Element root = builder.parse (new InputSource (new StringReader (xtx))).getDocumentElement ();
        if (!"xtx".equals (root.getTagName ()))
        {
            throw new IllegalArgumentException ("not an XTX document: <" + root.getTagName () + ">");
        }
        int version = Integer.parseInt (root.getAttribute ("version"));
        if (version > XtxWriter.VERSION)
        {
            throw new IllegalArgumentException ("XTX version " + version + " is newer than this reader, which knows version " + XtxWriter.VERSION + ".");
        }
        return root;
    }

    /**
     * Gets the child elements with a tag name.
     *
     * @param   parent
     *          the parent element.
     * @param   tag
     *          the tag name.
     * @return  the child elements, in document order.
     */
    public static List<Element> children (Element parent, String tag)
    {
        List<Element> list = new ArrayList<Element> ();
        if (parent == null)
        {
            return list;
        }
        NodeList nodes = parent.getChildNodes ();
        for (int i = 0; i < nodes.getLength (); ++i)
        {
            Node node = nodes.item (i);
            if (node instanceof Element && tag.equals (((Element)node).getTagName ()))
            {
                list.add ((Element)node);
            }
        }
        return list;
    }

    /**
     * Gets the first child element with a tag name.
     *
     * @param   parent
     *          the parent element.
     * @param   tag
     *          the tag name.
     * @return  the child element, or null if there is none.
     */
    public static Element child (Element parent, String tag)
    {
        List<Element> list = children (parent, tag);
        return list.isEmpty () ? null : list.get (0);
    }

    /**
     * Gets an attribute value.
     *
     * @param   elm
     *          the element.
     * @param   name
     *          the attribute name.
     * @return  the value, or null if the element does not have it.
     */
    public static String attr (Element elm, String name)
    {
        return elm.hasAttribute (name) ? elm.getAttribute (name) : null;
    }

    public static int intAttr (Element elm, String name)
    {
        return Integer.parseInt (elm.getAttribute (name));
    }

    public static boolean boolAttr (Element elm, String name)
    {
        return "true".equals (elm.getAttribute (name));
    }

    /**
     * Parses numbers separated by white space.
     *
     * @param   text
     *          the numbers.
     * @return  the numbers.
     */
    public static int[] ints (String text)
    {
        StringTokenizer tokenizer = new StringTokenizer (text);
        int[] a = new int[tokenizer.countTokens ()];
        for (int i = 0; i < a.length; ++i)
        {
            a[i] = Integer.parseInt (tokenizer.nextToken ());
        }
        return a;
    }

    /**
     * Turns numbers separated by white space into the string of those chars.
     *
     * @param   text
     *          the numbers.
     * @return  the string.
     */
    public static String chars (String text)
    {
        int[] a = ints (text);
        StringBuilder b = new StringBuilder (a.length);
        for (int v : a)
        {
            b.append ((char)v);
        }
        return b.toString ();
    }

    /**
     * Reads the arrays of a lexer or parser element, checking the size, min
     * and max of each.
     *
     * @param   parent
     *          the lexer or parser element.
     * @return  the arrays by name.
     */
    public static Map<String, int[]> arrays (Element parent)
    {
        Map<String, int[]> map = new HashMap<String, int[]> ();
        for (Element elm : children (parent, "array"))
        {
            int[] a = ints (elm.getTextContent ());
            String name = elm.getAttribute ("name");
            if (a.length != intAttr (elm, "size"))
            {
                throw new IllegalArgumentException ("array " + name + " has " + a.length + " values, not " + elm.getAttribute ("size") + ".");
            }
            for (int v : a)
            {
                if (v < intAttr (elm, "min") || v > intAttr (elm, "max"))
                {
                    throw new IllegalArgumentException ("array " + name + " has " + v + ", outside its min and max.");
                }
            }
            map.put (name, a);
        }
        return map;
    }

    /**
     * Gets a two-dimensional array as rows.
     *
     * @param   parent
     *          the lexer or parser element.
     * @param   name
     *          the array name.
     * @return  the rows, or null if there is no such array with rows.
     */
    public static int[][] rows (Element parent, String name)
    {
        for (Element elm : children (parent, "array"))
        {
            if (name.equals (elm.getAttribute ("name")) && elm.hasAttribute ("rows"))
            {
                int rows = intAttr (elm, "rows");
                int columns = intAttr (elm, "columns");
                int[] a = ints (elm.getTextContent ());
                int[][] table = new int[rows][columns];
                for (int i = 0; i < rows; ++i)
                {
                    System.arraycopy (a, i * columns, table[i], 0, columns);
                }
                return table;
            }
        }
        return null;
    }
}

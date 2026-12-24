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
package org.yuanheng.cookcc.codegen.xml;

/**
 * Helpers that escape text for the XML output.
 *
 * @author  Heng Yuan
 */
class Utils
{
    /**
     * Converts text to XML element content.  Text that has characters with
     * special meaning in XML is wrapped in a CDATA section, and any
     * <code>]]&gt;</code> inside it is split across two sections.
     *
     * @param   inputStr
     *          the text.  It can be null.
     * @return  the text, ready to be put in an XML element.
     */
    public static String translate (String inputStr)
    {
        if (inputStr == null)
        {
            return "";
        }
        if (inputStr.indexOf ('<') >= 0 ||
            inputStr.indexOf ("--") >= 0 ||
            inputStr.indexOf ('&') >= 0 ||
            inputStr.indexOf ("]]>") >= 0)
        {
            return "<![CDATA[" + inputStr.replace ("]]>", "]]]]><![CDATA[>") + "]]>";
        }
        return inputStr;
    }

    /**
     * Converts a pattern to XML element content.  An XML parser reads a
     * carriage return as a new line, so it is written as a character
     * reference.
     *
     * @param   inputStr
     *          the pattern.  It can be null.
     * @return  the pattern, ready to be put in an XML element.
     */
    public static String translatePattern (String inputStr)
    {
        String text = translate (inputStr);
        if (text.startsWith ("<![CDATA["))
        {
            // A CDATA section cannot have a character reference.  There must be
            // no empty section between two of them, since reading that back
            // loses one.
            text = text.replaceAll ("\r+", "]]>$0<![CDATA[");
        }
        return text.replace ("\r", "&#13;");
    }

    /**
     * Gets the id attribute of an element.
     *
     * @param   id
     *          the id of the element.  It can be null.
     * @return  <code> id="..."</code>, or an empty string if there is no id.
     */
    public static String id (String id)
    {
        if (id == null)
        {
            return "";
        }
        return " id=\"" + attr (id) + "\"";
    }

    /**
     * Gets an attribute that is only written if it is set.
     *
     * @param   name
     *          the name of the attribute.
     * @param   value
     *          the value of the attribute.
     * @return  <code> name="true"</code>, or an empty string if value is false.
     */
    public static String flag (String name, boolean value)
    {
        return value ? " " + name + "=\"true\"" : "";
    }

    /**
     * Gets an attribute with any value.
     *
     * @param   name
     *          the name of the attribute.
     * @param   value
     *          the value of the attribute.  It can be null.
     * @return  the attribute, or an empty string if value is null.
     */
    public static String attribute (String name, Object value)
    {
        return value == null ? "" : " " + name + "=\"" + attr (value.toString ()) + "\"";
    }

    /**
     * Escapes text for use as an XML attribute value in double quotes.
     *
     * @param   inputStr
     *          the text.  It can be null.
     * @return  the escaped text.
     */
    public static String attr (String inputStr)
    {
        if (inputStr == null)
        {
            return "";
        }
        StringBuilder builder = new StringBuilder (inputStr.length ());
        for (int i = 0; i < inputStr.length (); ++i)
        {
            char ch = inputStr.charAt (i);
            switch (ch)
            {
                case '&':
                    builder.append ("&amp;");
                    break;
                case '<':
                    builder.append ("&lt;");
                    break;
                case '>':
                    builder.append ("&gt;");
                    break;
                case '"':
                    builder.append ("&quot;");
                    break;
                case '\n':
                    builder.append ("&#10;");
                    break;
                case '\r':
                    builder.append ("&#13;");
                    break;
                case '\t':
                    builder.append ("&#9;");
                    break;
                default:
                    builder.append (ch);
                    break;
            }
        }
        return builder.toString ();
    }
}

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

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Helpers that escape text for the XML output.
 *
 * @author  Heng Yuan
 */
class Utils
{
    /** A character in quotes, with the same escapes as TokenParser and YaccParser. */
    private final static Pattern s_quoted = Pattern.compile ("'([^\\\\']|\\\\(.|u[0-9a-fA-F]{4}|[0-9]{1,3}|x[0-9a-fA-F]{1,2}))'", Pattern.DOTALL);

    /**
     * Converts text to XML element content.  Text that has characters with
     * special meaning in XML is wrapped in a CDATA section, and any
     * <code>]]&gt;</code> inside it is split across two sections.  XML cannot
     * have form feeds and vertical tabs, so they are written as spaces.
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
        inputStr = spaces (inputStr);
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
     * reference.  Characters that XML cannot have are written as escapes.
     *
     * @param   inputStr
     *          the pattern.  It can be null.
     * @return  the pattern, ready to be put in an XML element.
     */
    public static String translatePattern (String inputStr)
    {
        String text = translate (escapePattern (inputStr));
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
     * Converts code to a line of text for an attribute.  Like in {@link
     * #translate}, form feeds and vertical tabs become spaces.
     *
     * @param   code
     *          the code.  It can be null.
     * @return  the code, which still has to be escaped for XML.
     */
    public static String spaces (String code)
    {
        return code == null ? null : code.replace ('\f', ' ').replace ('\u000b', ' ');
    }

    /**
     * Converts a list of symbols.  A character in quotes is a token, so one that
     * XML cannot have, or that an XML parser changes, is written as an escape.
     * Between the symbols, form feeds and vertical tabs become spaces.
     *
     * @param   symbols
     *          the symbols.  It can be null.
     * @return  the symbols, which still have to be escaped for XML.
     */
    public static String symbols (String symbols)
    {
        if (symbols == null)
        {
            return null;
        }
        StringBuilder builder = new StringBuilder (symbols.length ());
        Matcher matcher = s_quoted.matcher (symbols);
        int end = 0;
        while (matcher.find ())
        {
            builder.append (spaces (symbols.substring (end, matcher.start ())));
            end = matcher.end ();
            String token = matcher.group ();
            char ch = token.charAt (token.length () - 2);
            if (ch == '\r' || findInvalid (token) >= 0)
            {
                builder.append (String.format (Locale.ROOT, ch < 0x20 ? "'\\x%02x'" : "'\\u%04x'", (int)ch));
            }
            else
            {
                builder.append (token);
            }
        }
        return builder.append (spaces (symbols.substring (end))).toString ();
    }

    private static String escapePattern (String pattern)
    {
        if (pattern == null || findInvalid (pattern) < 0)
        {
            return pattern;
        }
        // the form with braces, since two escapes with four digits can be a pair
        StringBuilder builder = new StringBuilder (pattern.length () + 16);
        // whether there is a backslash that belongs to the next character
        boolean escaped = false;
        for (int i = 0; i < pattern.length (); ++i)
        {
            char ch = pattern.charAt (i);
            if (isInvalid (pattern, i))
            {
                builder.append (escaped ? "" : "\\").append (String.format (Locale.ROOT, ch < 0x20 ? "x%02x" : "u{%x}", (int)ch));
            }
            else
            {
                builder.append (ch);
            }
            escaped = ch == '\\' && !escaped;
        }
        return builder.toString ();
    }

    /**
     * Finds a character that XML cannot have, not even as a character reference.
     *
     * @param   text
     *          the text.
     * @return  the index of the first one, or -1.
     */
    static int findInvalid (String text)
    {
        for (int i = 0; i < text.length (); ++i)
        {
            if (isInvalid (text, i))
            {
                return i;
            }
        }
        return -1;
    }

    private static boolean isInvalid (String text, int index)
    {
        char ch = text.charAt (index);
        if (Character.isHighSurrogate (ch))
        {
            return index + 1 == text.length () || !Character.isLowSurrogate (text.charAt (index + 1));
        }
        if (Character.isLowSurrogate (ch))
        {
            return index == 0 || !Character.isHighSurrogate (text.charAt (index - 1));
        }
        return (ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') || ch >= 0xfffe;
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

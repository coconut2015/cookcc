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
package org.yuanheng.cookcc.codegen.xml;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests the XML escaping of the <code>-lang xcc</code> output.
 *
 * @author  Heng Yuan
 */
public class UtilsTest
{
    @Test
    public void testTranslatePlain ()
    {
        Assertions.assertEquals ("", Utils.translate (null));
        Assertions.assertEquals ("return 0;", Utils.translate ("return 0;"));
        Assertions.assertEquals ("a > b", Utils.translate ("a > b"));
    }

    @Test
    public void testTranslateCData ()
    {
        Assertions.assertEquals ("<![CDATA[a < b]]>", Utils.translate ("a < b"));
        Assertions.assertEquals ("<![CDATA[a && b]]>", Utils.translate ("a && b"));
        // "]]>" can't be in a CDATA section, so it is split across two
        Assertions.assertEquals ("<![CDATA[if (a[b[0]]]]><![CDATA[>1) x = 1;]]>", Utils.translate ("if (a[b[0]]>1) x = 1;"));
        Assertions.assertEquals ("<![CDATA[x < a[b[0]]]]><![CDATA[>]]>", Utils.translate ("x < a[b[0]]>"));
    }

    @Test
    public void testTranslatePattern ()
    {
        Assertions.assertEquals ("", Utils.translatePattern (null));
        Assertions.assertEquals ("[a-z]+\n", Utils.translatePattern ("[a-z]+\n"));
        Assertions.assertEquals ("[a&#13;]", Utils.translatePattern ("[a\r]"));
        Assertions.assertEquals ("<![CDATA[<a]]>&#13;&#13;<![CDATA[b]]>", Utils.translatePattern ("<a\r\rb"));
        // an escape is not a carriage return
        Assertions.assertEquals ("\\r", Utils.translatePattern ("\\r"));
        // code can keep its line ends
        Assertions.assertEquals ("a;\r\nb;", Utils.translate ("a;\r\nb;"));
    }

    /**
     * XML cannot have most control characters.
     */
    @Test
    public void testInvalidCharacters ()
    {
        Assertions.assertEquals ("a; \n b;", Utils.translate ("a;\f\n\u000bb;"));
        Assertions.assertEquals ("[ \t\\x0c\\x0b]", Utils.translatePattern ("[ \t\f\u000b]"));
        Assertions.assertEquals ("a\\x01b\\x00\\x1f", Utils.translatePattern ("a\u0001b\0\u001f"));
        Assertions.assertEquals ("\\u{ffff}\\u{d800}x\\u{dc00}", Utils.translatePattern ("\uffff\ud800x\udc00"));
        // half of a pair at the end and at the start
        Assertions.assertEquals ("a\\u{d800}", Utils.translatePattern ("a\ud800"));
        Assertions.assertEquals ("\\u{dc00}a", Utils.translatePattern ("\udc00a"));
        // a backslash before the character is the start of the escape, but not
        // one that is escaped itself
        Assertions.assertEquals ("\\x0c", Utils.translatePattern ("\\\f"));
        Assertions.assertEquals ("\\\\\\x0c", Utils.translatePattern ("\\\\\f"));
        // not a pair with the escape next to it
        Assertions.assertEquals ("\\ud800\\u{dc00}{2}", Utils.translatePattern ("\\ud800\udc00{2}"));
        Assertions.assertEquals ("\\u{d800}\\udc00{2}", Utils.translatePattern ("\ud800\\udc00{2}"));
        // these are valid
        Assertions.assertEquals ("\ud83d\ude00\u007f\\f\ufffd", Utils.translatePattern ("\ud83d\ude00\u007f\\f\ufffd"));
        Assertions.assertEquals (-1, Utils.findInvalid ("\t\n\r\ud83d\ude00\ufffd"));
        Assertions.assertEquals (-1, Utils.findInvalid (""));
        Assertions.assertEquals (2, Utils.findInvalid ("ab\0"));
    }

    /**
     * A token in quotes is not a space, but there can be spaces between tokens.
     */
    @Test
    public void testSymbols ()
    {
        Assertions.assertNull (Utils.symbols (null));
        Assertions.assertEquals ("", Utils.symbols (""));
        Assertions.assertEquals ("A 'a' B ", Utils.symbols ("A\f'a'\fB\f"));
        // these stay the same
        String valid = "A '\\f' '\\'' '\\\\' '\\12' '\\x0c' '\\u000c' '\n' '\t' '\\\n' 'a'\r\n'b'\r\n";
        Assertions.assertEquals (valid, Utils.symbols (valid));

        for (String token : new String[]{ "\f", "\u000b", "\r", "\u0007", "\0", "\\\f", "\\\r" })
        {
            String escape = String.format ("'\\x%02x'", (int)token.charAt (token.length () - 1));
            IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> Utils.symbols ("A '" + token + "'"));
            Assertions.assertTrue (ex.getMessage ().endsWith ("Write it as " + escape + " in the grammar."), ex.getMessage ());
            Assertions.assertEquals ("A " + escape, Utils.symbols ("A " + escape));
        }
        IllegalArgumentException ex = Assertions.assertThrows (IllegalArgumentException.class, () -> Utils.symbols ("'\uffff' A"));
        Assertions.assertEquals ("The xcc output cannot have a token with the character U+FFFF.  Write it as '\\uffff' in the grammar.", ex.getMessage ());
    }

    @Test
    public void testAttr ()
    {
        Assertions.assertEquals ("", Utils.attr (null));
        Assertions.assertEquals ("((java.util.List&lt;String&gt;){0})", Utils.attr ("((java.util.List<String>){0})"));
        Assertions.assertEquals ("&quot;a&quot; &amp; b", Utils.attr ("\"a\" & b"));
        Assertions.assertEquals ("a&#10;b&#9;c&#13;", Utils.attr ("a\nb\tc\r"));
    }
}

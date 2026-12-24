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
        Assertions.assertEquals ("<![CDATA[<a]]>&#13;<![CDATA[]]>&#13;<![CDATA[b]]>", Utils.translatePattern ("<a\r\rb"));
        // an escape is not a carriage return
        Assertions.assertEquals ("\\r", Utils.translatePattern ("\\r"));
        // code can keep its line ends
        Assertions.assertEquals ("a;\r\nb;", Utils.translate ("a;\r\nb;"));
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

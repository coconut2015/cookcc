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
package org.yuanheng.cookcc.input.xml;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.OptionMap;
import org.yuanheng.cookcc.codegen.xml.XmlCodeGen;
import org.yuanheng.cookcc.doc.Document;

/**
 * Tests XML comments and entities inside the text of the tags.
 *
 * @author  Heng Yuan
 */
public class XmlTextTest
{
    private static final String DTD = "<!DOCTYPE cookcc PUBLIC \"-//CookCC//1.0\" \"http://localhost/nosuch.dtd\"";

    @TempDir
    public File m_folder;

    /**
     * Reads a grammar and writes it again as .xcc.
     */
    private String export (String subset, String text) throws Exception
    {
        File file = new File (m_folder, "text.xcc");
        Files.write (file.toPath (), (DTD + subset + ">" + text).getBytes ("UTF-8"));
        Document doc = XmlParser.parse (file);
        XmlCodeGen codeGen = new XmlCodeGen ();
        File output = new File (m_folder, "output.xcc");
        OptionMap options = codeGen.getOptions ();
        options.addOption ("-o", output.getPath ());
        codeGen.generateOutput (doc);
        return new String (Files.readAllBytes (output.toPath ()), "UTF-8");
    }

    private void check (String subset, String expected, String text) throws Exception
    {
        Assertions.assertEquals (export ("", expected), export (subset, text));
    }

    private static String lexer (String pattern, String action)
    {
        return "<cookcc><lexer><rule><pattern>" + pattern + "</pattern><action>" + action + "</action></rule></lexer></cookcc>";
    }

    private static String parser (String tokens, String type, String rhs, String code)
    {
        return "<cookcc><tokens>" + tokens + "</tokens><parser start=\"s\"><type format=\"(Integer){0}\">" + type +
               "</type><grammar rule=\"s\"><rhs>" + rhs + "</rhs><action>x ();</action></grammar></parser><code>" + code + "</code></cookcc>";
    }

    @Test
    public void testComments () throws Exception
    {
        check ("", lexer ("ab", "x (); y ();"), lexer ("a<!-- c -->b", "x (); <!-- old (); -->y ();"));
        // at the start and end, several, and an empty one
        check ("", lexer ("ab", "x ();"), lexer ("<!-- 1 -->a<!---->b<!-- 2 -->", "<!-- 1 --><!-- 2 -->x ();<!-- 3 -->"));
        check ("", parser ("A B", "s", "A B", "int m_x;"),
               parser ("A <!-- C -->B", "s<!-- A -->", "A <!-- | -->B", "int <!-- m_y, -->m_x;"));
        check ("", "<cookcc><lexer><shortcut name=\"d\">[0-9]</shortcut><rule><pattern>{d}</pattern></rule></lexer></cookcc>",
               "<cookcc><lexer><shortcut name=\"d\">[0<!-- 1 -->-9]</shortcut><rule><pattern>{d}</pattern></rule></lexer></cookcc>");
    }

    /**
     * Text that only looks like a comment stays.
     */
    @Test
    public void testCData () throws Exception
    {
        check ("", lexer ("a", "x (\"&lt;!-- c --&gt;\");"), lexer ("a", "<![CDATA[x (\"<!-- c -->\");]]>"));
        check ("", lexer ("&lt;!--", "x ();"), lexer ("<![CDATA[<!--]]>", "x ();"));
        check ("", lexer ("a&lt;b", "x ();"), lexer ("a<!-- 1 --><![CDATA[<]]><!-- 2 -->b", "x ();"));
    }

    @Test
    public void testEntities () throws Exception
    {
        check (" [<!ENTITY d \"[0-9]\">]", lexer ("a[0-9]b", "x ();"), lexer ("a&d;b", "x ();"));
        check (" [<!ENTITY d \"[0-9]\"><!ENTITY n \"&d;+\">]", lexer ("[0-9]+", "x ();"), lexer ("&n;", "x ();"));
        check (" [<!ENTITY y \"y ();\">]", lexer ("a", "x (); y (); z ();"), lexer ("a", "x (); &y; z ();"));
        check (" [<!ENTITY t \"A B\">]", parser ("A B", "s", "A B", "int m_x;"), parser ("&t;", "s", "&t;", "int m_x;"));
        // tags in an entity
        check (" [<!ENTITY r \"<rule><pattern>a</pattern><action>x ();</action></rule>\">]", lexer ("a", "x ();"),
               "<cookcc><lexer>&r;</lexer></cookcc>");
        // the ones that XML has, and a character reference
        check ("", lexer ("<![CDATA[<&>A]]>", "x ();"), lexer ("&lt;&amp;&gt;&#65;", "x ();"));
        // an entity that is not used can be in another file
        check (" [<!ENTITY r SYSTEM \"nosuch.xml\">]", lexer ("a", "x ();"), lexer ("a", "x ();"));
    }
}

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
package org.yuanheng.cookcc.codegen.java;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.yuanheng.cookcc.GeneratedCode;
import org.yuanheng.cookcc.Main;
import org.yuanheng.cookcc.exception.FatalErrorException;

/**
 * Tests the errors in grammars that only matter for Java code, and text on
 * several lines, which is written into comments of the generated class.
 *
 * @author  Heng Yuan
 */
public class JavaCheckerTest
{
    @TempDir
    public File m_folder;

    private void run (String lang, String text) throws Exception
    {
        File file = new File (m_folder, "test.xcc");
        Files.write (file.toPath (), ("<cookcc>\n" + text + "\n</cookcc>\n").getBytes ("UTF-8"));
        if ("java".equals (lang))
        {
            Main.run (new String[]{ "-quiet", "-d", m_folder.getPath (), file.getPath () });
        }
        else
        {
            Main.run (new String[]{ "-quiet", "-lang", lang, "-o", new File (m_folder, "out").getPath (), file.getPath () });
        }
    }

    private void checkError (String expected, String text)
    {
        FatalErrorException ex = Assertions.assertThrows (FatalErrorException.class, () -> run ("java", text), text);
        Assertions.assertEquals (expected, ex.getMessage ());
        Assertions.assertFalse (new File (m_folder, "Lexer.java").exists (), "wrote a file in spite of the error");
    }

    private static String lexer (String tokens, String state)
    {
        return "<tokens>" + tokens + "</tokens>\n<lexer><rule state=\"" + state + "\"><pattern>a</pattern></rule></lexer>";
    }

    private static String parser (String rhs, String action)
    {
        return "<tokens>A B</tokens>\n<parser><grammar rule=\"s\">\n<rhs>" + rhs + "</rhs><action>" + action + "</action></grammar></parser>";
    }

    @Test
    public void testNames () throws Exception
    {
        checkError ("Error: The lexer state class is not a valid Java name.", lexer ("A", "class"));
        checkError ("Error: The lexer state 1A is not a valid Java name.", lexer ("A", "1A"));
        checkError ("Error: The lexer state * is not a valid Java name.", lexer ("A", "*"));
        checkError ("Error: A is both a token and a lexer state.", lexer ("B A", "A"));
        checkError ("Error on line 2: The token int is a Java keyword.", lexer ("A int", "B"));
        // characters have no constants, and case matters
        run ("java", lexer ("A 'B'", "a, B"));
        // other languages have other names
        run ("plain", lexer ("int A", "class, A"));
    }

    @Test
    public void testValues () throws Exception
    {
        checkError ("Error on line 4: $3 is used in the action of a rule of s that has only $1 to $2.", parser ("A B", "$$ = $3;"));
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("A", "$$ = $1 + $2;"));
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("(A B)*", "$$ = $2;"));
        // a choice is one symbol, also without parentheses
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("A B | A", "$$ = $2;"));
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("(A B | A)", "$$ = $2;"));
        checkError ("Error on line 4: $1 is used in the action of a rule of s that has no symbols.", parser ("", "$$ = $1;"));
        checkError ("Error on line 4: $0 is used in the action of a rule of s that has only $1.", parser ("A", "$$ = $0;"));
        checkError ("Error on line 4: $99999999999 is used in the action of a rule of s that has only $1.", parser ("A", "$99999999999;"));
        // the value after a text block, and a price in one
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("A", "String s = \"\"\"\n  $5.00 /*\n  \"\"\" + $2; /* */"));
        run ("java", parser ("A (B A)", "$$ = $3;"));
        run ("java", parser ("A", "String s = \"\"\"\n  $5.00 \\\"/* \n  \"\"\" + $1;"));
        // $$ and then a number
        run ("java", parser ("A", "String s = \"$$0$$2\";"));
        // an action of another language is not checked
        run ("plain", parser ("A", "$$ = $3;"));
    }

    /**
     * $08 is the same as $8, although 08 is not a number in Java and 010 is 8.
     */
    @Test
    public void testLeadingZero () throws Exception
    {
        String code = "<lexer><rule><pattern>.</pattern><action>_yyValue = yyText (); return 'a';</action></rule>" +
                      "<rule><pattern>&lt;&lt;EOF>></pattern><action>return 0;</action></rule></lexer>\n<parser><grammar rule=\"s\">" +
                      "<rhs>" + "'a' 'a' 'a' 'a' 'a' 'a' 'a' 'a' 'a' 'a'" + "</rhs><action>text = \"\" + $08 + $010 + $00000000001;</action></grammar></parser>" +
                      "<code>public String text;</code>";
        File file = new File (m_folder, "zero.xcc");
        Files.write (file.toPath (), ("<cookcc>" + code + "</cookcc>").getBytes ("UTF-8"));
        GeneratedCode parser = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Zero");
        Assertions.assertEquals (0, parser.parse ("abcdefghij"));
        Assertions.assertEquals ("hja", parser.getInstance ().getClass ().getField ("text").get (parser.getInstance ()));
        checkError ("Error on line 4: $2 is used in the action of a rule of s that has only $1.", parser ("A", "$$ = $02;"));
        checkError ("Error on line 4: $0 is used in the action of a rule of s that has only $1.", parser ("A", "$$ = $00;"));
    }

    /**
     * An error that is found while the template runs has no template in its
     * message.
     */
    @Test
    public void testErrorInTemplate ()
    {
        // the tests through XTX find it before the template does
        String prefix = Boolean.getBoolean ("cookcc.viaxtx") ? "XTX round trip failed: " : "";
        checkError (prefix + "Error on line 2: Invalid token name: 1.", lexer ("1a", "B"));
    }

    /**
     * javac reads unicode escapes in comments too.
     */
    @Test
    public void testEscapesInComments () throws Exception
    {
        File file = new File (m_folder, "escape.xcc");
        Files.write (file.toPath (), ("<cookcc>\n<lexer><rule><pattern>(?#\\unit \\uu000a \\u12 \\\\u)a</pattern><action>return 5;</action></rule>\n" +
                                      "<rule><pattern>\\u000a|\\u0062</pattern><action>return 6;</action></rule></lexer>\n" +
                                      "<parser><grammar rule=\"s\">\n<rhs>'\\5'\n'\\x6'</rhs></grammar></parser></cookcc>").getBytes ("UTF-8"));
        GeneratedCode code = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "Escape");
        code.setInput ("ab");
        Assertions.assertEquals (5, code.call ("yyLex"));
        Assertions.assertEquals (6, code.call ("yyLex"));
    }

    /**
     * A pattern and a rule on several lines.
     */
    @Test
    public void testSeveralLines () throws Exception
    {
        GeneratedCode code = GeneratedCode.generate (GeneratedCode.parseXml (GeneratedCode.grammar ("several-lines.xcc")), m_folder, "SeveralLines");
        String text = new String (Files.readAllBytes (new File (m_folder, "SeveralLines.java").toPath ()), "US-ASCII");
        Assertions.assertTrue (text.contains ("// a\\nb"), "the pattern is not in a comment");
        Assertions.assertTrue (text.contains ("// list : list (B | 'c')"), "the rule is not in a comment");
        code.setInput ("a\nbbcb");
        Assertions.assertEquals (0, code.call ("yyParse"));
        Assertions.assertEquals (3, code.getInstance ().getClass ().getField ("result").get (code.getInstance ()));
    }
}

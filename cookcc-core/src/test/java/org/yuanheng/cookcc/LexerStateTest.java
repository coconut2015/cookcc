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
package org.yuanheng.cookcc;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests what a generated lexer knows about the current token after an action
 * changed it: its length, and whether the next one is at the beginning of a
 * line.
 *
 * @author  Heng Yuan
 */
public class LexerStateTest
{
    @TempDir
    public File m_folder;

    private static String rule (String pattern, String action)
    {
        return "<rule><pattern><![CDATA[" + pattern + "]]></pattern><action><![CDATA[" + action + "]]></action></rule>\n";
    }

    private GeneratedCode lexer (String attributes, String rules, String code, String... options) throws Exception
    {
        File file = new File (m_folder, "lexer.xcc");
        String text = "<cookcc><lexer" + attributes + ">" + rules + "</lexer><code><![CDATA[\n" +
                      "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                      "private void add (String name) { out.add (name + \":\" + yyText () + \":\" + yyLength ()); }\n" +
                      code + "]]></code></cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "StateLexer", options);
    }

    private static void check (GeneratedCode lexer, String input, String... out) throws Exception
    {
        Assertions.assertEquals (GeneratedCode.list (out), lexer.newInstance ().lex (input), input);
    }

    @ParameterizedTest
    @CsvSource ({ "on", "off" })
    public void testYyLess (String eob) throws Exception
    {
        GeneratedCode lexer = lexer ("",
                                     rule ("^[a-z]+", "if (m_state == 0) { yyLess (0); m_state = 1; } else { if (yyLength () > 2) yyLess (2); add (\"BOL\"); }") +
                                     rule ("[a-z]+", "yyLess (yyLength ()); add (\"WORD\");") +
                                     rule ("[0-9]{3}", "yyLess (2); yyLess (1); add (\"NUMBER\");") +
                                     rule (".|\\n", "add (\"CHAR\");") +
                                     rule ("<<EOF>>", "return 0;"),
                                     "private int m_state;\n", "-eob", eob);
        // the token is still at the beginning of the line after yyLess (0)
        check (lexer, "hello", "BOL:he:2", "WORD:llo:3");
        check (lexer, "a\nb c", "BOL:a:1", "CHAR:\n:1", "BOL:b:1", "CHAR: :1", "WORD:c:1");
        // ^ does not match the rest of a token
        check (lexer, "123", "NUMBER:1:1", "CHAR:2:1", "CHAR:3:1");
    }

    @ParameterizedTest
    @CsvSource ({ "on", "off" })
    public void testSetBOL (String eob) throws Exception
    {
        GeneratedCode lexer = lexer ("",
                                     rule ("^a", "add (\"BOL\");") +
                                     rule ("\\\\\\n", "add (\"JOIN\"); setBOL (false);") +
                                     rule (";", "add (\"NEXT\"); setBOL (true);") +
                                     rule (".|\\n", "add (\"CHAR\");") +
                                     rule ("<<EOF>>", "return 0;"), "", "-eob", eob);
        check (lexer, "aa\na", "BOL:a:1", "CHAR:a:1", "CHAR:\n:1", "BOL:a:1");
        // the action decides, also when the token ends with a new line
        check (lexer, "\\\na\na", "JOIN:\\\n:2", "CHAR:a:1", "CHAR:\n:1", "BOL:a:1");
        check (lexer, ";aa", "NEXT:;:1", "BOL:a:1", "CHAR:a:1");
    }

    /**
     * An empty token does not see the new line of the token before it, whether
     * or not that one is still in the buffer.
     */
    @ParameterizedTest
    @CsvSource ({ "on,2", "off,2", "on,4096", "off,4096" })
    public void testEmptyToken (String eob, int bufferSize) throws Exception
    {
        GeneratedCode lexer = lexer ("",
                                     "<state name=\"INITIAL\">" + rule ("\\\\\\n", "setBOL (false); add (\"JOIN\");") +
                                     rule ("\\n", "add (\"LINE\"); if (m_return) return 1;") +
                                     rule ("a", "yyLess (0); begin (S);") + rule ("<<EOF>>", "return 0;") + "</state>" +
                                     "<state name=\"S\">" + rule ("^a", "add (\"BOL\"); begin (INITIAL);") + rule ("a", "add (\"MID\"); begin (INITIAL);") + "</state>",
                                     "private boolean m_return;\n{ setBufferSize (" + bufferSize + "); }\n", "-eob", eob);
        check (lexer, "\\\na", "JOIN:\\\n:2", "MID:a:1");
        check (lexer, "\na", "LINE:\n:1", "BOL:a:1");
        check (lexer, "aa", "BOL:a:1", "MID:a:1");
    }

    /**
     * setBOL () before the first token and in an action that returns.
     */
    @ParameterizedTest
    @CsvSource ({ "on", "off" })
    public void testSetBOLOutside (String eob) throws Exception
    {
        String rules = rule ("^a", "add (\"BOL\");") + rule ("\\\\\\n", "setBOL (false); add (\"JOIN\"); return 1;") +
                       rule (".|\\n", "add (\"CHAR\");") + rule ("<<EOF>>", "return 0;");
        GeneratedCode lexer = lexer ("", rules, "{ setBOL (false); }\n", "-eob", eob);
        check (lexer, "a\na", "CHAR:a:1", "CHAR:\n:1", "BOL:a:1");
        GeneratedCode code = lexer ("", rules, "", "-eob", eob).setInput ("\\\na\na");
        Assertions.assertEquals (1, code.call ("yyLex"));
        Assertions.assertEquals (0, code.call ("yyLex"));
        Assertions.assertEquals (GeneratedCode.list ("JOIN:\\\n:2", "CHAR:a:1", "CHAR:\n:1", "BOL:a:1"), code.getOut ());
    }

    /**
     * yyWrap () calls setBOL () while a token is being matched.
     */
    @ParameterizedTest
    @CsvSource ({ "on", "off" })
    public void testSetBOLInWrap (String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" yywrap=\"true\"",
                                     rule ("^b", "add (\"BOL\");") + rule (".|\\n", "add (\"CHAR\");") + rule ("<<EOF>>", "return 0;"),
                                     "private boolean m_done;\n" +
                                     "protected boolean yyWrap () throws java.io.IOException { if (m_done) return true; m_done = true;\n" +
                                     "setInput (new java.io.ByteArrayInputStream (\"b\".getBytes ())); setBOL (true); return false; }\n", "-eob", eob);
        check (lexer, "a\n", "CHAR:a:1", "CHAR:\n:1", "BOL:b:1");
    }

    /**
     * With yywrap, the lexer goes back through one input at a time.  It reads
     * one character ahead, so it leaves an input before the action of the last
     * token.
     */
    @ParameterizedTest
    @CsvSource ({ "on,1", "off,1", "on,4096", "off,4096" })
    public void testWrap (String eob, int bufferSize) throws Exception
    {
        GeneratedCode lexer = lexer (" yywrap=\"true\"",
                                     rule ("[0-9]", "out.add (yyText () + \"@\" + yyInputStackSize ()); push (yyText ());") +
                                     rule (".|\\n", "out.add (yyText () + \"@\" + yyInputStackSize ());") +
                                     rule ("<<EOF>>", "out.add (\"EOF\"); return 0;"),
                                     "{ setBufferSize (" + bufferSize + "); }\n" +
                                     "private void push (String text) { String next = text.equals (\"1\") ? \"b2cc\" : text.equals (\"2\") ? \"d3\" : \"\";\n" +
                                     "yyPushInput (new java.io.ByteArrayInputStream (next.getBytes ())); }\n" +
                                     "protected boolean yyWrap () { if (yyInputStackSize () == 0) return true; out.add (\"pop\"); yyPopInput (); return false; }\n",
                                     "-eob", eob);
        check (lexer, "a1z", "a@0", "1@0", "b@1", "2@1", "d@2", "pop", "3@1", "pop", "c@1", "pop", "c@0", "z@0", "EOF");
        check (lexer, "1", "1@0", "b@1", "2@1", "d@2", "pop", "3@1", "pop", "c@1", "pop", "c@0", "EOF");
        check (lexer, "3", "3@0", "pop", "EOF");
        check (lexer, "", "EOF");
    }
}

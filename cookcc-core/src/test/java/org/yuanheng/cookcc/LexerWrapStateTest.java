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
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests begin () and setBOL () called from yyWrap ().  They are for the first
 * token of the next input.  A token that began before keeps its state.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "table={0}, eob={1}")
@MethodSource ("parameters")
public class LexerWrapStateTest
{
    @TempDir
    public File m_folder;

    private final String m_table;
    private final String m_eob;

    public LexerWrapStateTest (String table, String eob)
    {
        m_table = table;
        m_eob = eob;
    }

    public static List<Arguments> parameters ()
    {
        List<Arguments> list = new ArrayList<Arguments> ();
        for (String table : new String[] { "ecs", "full", "compressed" })
        {
            list.add (Arguments.of (table, "on"));
            list.add (Arguments.of (table, "off"));
        }
        return list;
    }

    private static String rule (String pattern, String action)
    {
        return "<rule><pattern><![CDATA[" + pattern + "]]></pattern><action><![CDATA[" + action + "]]></action></rule>\n";
    }

    private static String state (String name, String bol)
    {
        return "<state name=\"" + name + "\">" +
               (bol.isEmpty () ? "" : rule ("^a", "add (\"" + name + "^\");")) +
               rule ("ab?", "add (\"" + name + "\");") +
               rule ("1(23)?", "add (\"" + name + "\");") +
               rule ("\\n", "add (\"" + name + "\");") +
               rule ("<<EOF>>", "add (\"" + name + "\"); return 0;") + "</state>";
    }

    /**
     * Generates a lexer whose tokens show the state that they were matched in.
     *
     * @param   bol
     *          empty for a lexer without ^.
     * @param   wrap
     *          the code of yyWrap ().
     */
    private GeneratedCode lexer (String bol, String wrap) throws Exception
    {
        File file = new File (m_folder, "lexer.xcc");
        String text = "<cookcc><lexer yywrap=\"true\">" + state ("INITIAL", bol) + state ("S", bol) + "</lexer><code><![CDATA[\n" +
                      "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                      "private int m_wraps;\n" +
                      "private void add (String name) { out.add (name.replace (\"INITIAL\", \"I\") + \":\" + (yyLength () == 0 ? \"\" : yyText ())); }\n" +
                      "protected boolean yyWrap () throws java.io.IOException { ++m_wraps; " + wrap + " }\n" +
                      "private static java.io.InputStream text (String text) { return new java.io.ByteArrayInputStream (text.getBytes ()); }\n" +
                      "public int next () { while (true) try { return yyLex (); } catch (java.io.IOException ex) { out.add (\"retry\"); } }\n" +
                      // gives one character at a time, and fails once before the second one
                      "private static class Failing extends java.io.InputStream\n{\n" +
                      "private final String m_text; private int m_at; private boolean m_failed;\n" +
                      "Failing (String text) { m_text = text; }\n" +
                      "public int read () { throw new IllegalStateException (); }\n" +
                      "public int read (byte[] b, int offset, int length) throws java.io.IOException\n{\n" +
                      "if (m_at == 1 && !m_failed) { m_failed = true; throw new java.io.IOException (); }\n" +
                      "if (m_at == m_text.length ()) return -1;\n" +
                      "b[offset] = (byte)m_text.charAt (m_at++); return 1;\n}\n}\n]]></code></cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "WrapStateLexer", "-lexertable", m_table, "-eob", m_eob);
    }

    private static void check (GeneratedCode lexer, String input, String... out) throws Exception
    {
        for (int size : new int[] { 1, 2, 4096 })
        {
            GeneratedCode code = lexer.newInstance ();
            code.getInstance ().getClass ().getMethod ("setBufferSize", int.class).invoke (code.getInstance (), size);
            code.setInput (input);
            Assertions.assertEquals (0, code.call ("next"));
            Assertions.assertEquals (GeneratedCode.list (out), code.getOut (), input + ", " + size);
        }
    }

    @ParameterizedTest
    @CsvSource ({ "''", "^" })
    public void testBegin (String bol) throws Exception
    {
        GeneratedCode lexer = lexer (bol, "if (m_wraps > 1) return true; setInput (text (\"aa\")); begin (S); return false;");
        // the first token of the next input
        check (lexer, "", "S" + bol + ":a", "S:a", "S:");
        check (lexer, "\n", "I:\n", "S" + bol + ":a", "S:a", "S:");
        // the lexer looks for more text of these before their action
        check (lexer, "1", "I:1", "S:a", "S:a", "S:");
        check (lexer, "11", "I:1", "I:1", "S:a", "S:a", "S:");
        check (lexer, "a", "I" + bol + ":a", "S:a", "S:a", "S:");
    }

    /**
     * A token that goes on after the end of its input keeps its state.
     */
    @ParameterizedTest
    @CsvSource ({ "''", "^" })
    public void testTokenAcrossTheEnd (String bol) throws Exception
    {
        GeneratedCode lexer = lexer (bol, "if (m_wraps > 1) return true; setInput (text (\"3a\")); begin (S); return false;");
        check (lexer, "12", "I:123", "S:a", "S:");
        lexer = lexer (bol, "if (m_wraps > 2) return true; setInput (text (m_wraps == 1 ? \"2\" : \"3a\")); if (m_wraps == 2) begin (S); return false;");
        check (lexer, "1", "I:123", "S:a", "S:");
    }

    /**
     * &lt;&lt;EOF>> has no characters, so it is matched in the new state too.
     */
    @ParameterizedTest
    @CsvSource ({ "''", "^" })
    public void testLastInput (String bol) throws Exception
    {
        GeneratedCode lexer = lexer (bol, "begin (S); return true;");
        check (lexer, "", "S:");
        check (lexer, "1", "I:1", "S:");
        check (lexer, "1\n", "I:1", "I:\n", "S:");
    }

    @ParameterizedTest
    @CsvSource ({ "true", "false" })
    public void testBeginAndSetBOL (boolean value) throws Exception
    {
        String first = value ? "S^:a" : "S:a";
        for (String calls : new String[] { "begin (S); setBOL (" + value + ");", "setBOL (" + value + "); begin (S);" })
        {
            GeneratedCode lexer = lexer ("^", "if (m_wraps > 1) return true; setInput (text (\"aa\")); " + calls + " return false;");
            check (lexer, "", first, "S:a", "S:");
            check (lexer, "\n", "I:\n", first, "S:a", "S:");
            check (lexer, "1", "I:1", first, "S:a", "S:");
        }
        GeneratedCode lexer = lexer ("^", "begin (S); setBOL (" + value + "); return true;");
        check (lexer, "", "S:");
    }

    /**
     * Reading the next input fails after its first character.  The token is
     * matched again, with the same status.
     */
    @ParameterizedTest
    @CsvSource ({ "true", "false" })
    public void testException (boolean value) throws Exception
    {
        GeneratedCode lexer = lexer ("^", "if (m_wraps > 1) return true; setInput (new Failing (\"aa\")); setBOL (" + value + "); return false;");
        check (lexer, "", "retry", value ? "I^:a" : "I:a", "I:a", "I:");
        check (lexer, "\n", "I:\n", "retry", value ? "I^:a" : "I:a", "I:a", "I:");
        lexer = lexer ("^", "if (m_wraps > 1) return true; setInput (new Failing (\"aa\")); setBOL (" + value + "); begin (S); return false;");
        check (lexer, "", "retry", value ? "S^:a" : "S:a", "S:a", "S:");
    }

    /**
     * yyPopInput () brings back text that is matched in the new state.
     */
    @ParameterizedTest
    @CsvSource ({ "''", "^" })
    public void testPopInput (String bol) throws Exception
    {
        GeneratedCode lexer = lexer (bol, "if (m_wraps == 1) { yyPushInput (text (\"\")); setInput (text (\"1\")); return false; } " +
                                          "if (yyInputStackSize () == 0) return true; yyPopInput (); setInput (text (\"a\")); begin (S); return false;");
        check (lexer, "", "I:1", "S:a", "S:");
    }

    /**
     * isBOL () in the action of &lt;&lt;EOF>> after setBOL () in yyWrap ().
     */
    @ParameterizedTest
    @CsvSource ({ "true", "false" })
    public void testSetBOLAtTheEnd (boolean value) throws Exception
    {
        File file = new File (m_folder, "eof.xcc");
        String text = "<cookcc><lexer yywrap=\"true\" bol=\"true\">" + rule (".|\\n", "") + rule ("<<EOF>>", "out.add (String.valueOf (isBOL ())); return 0;") +
                      "</lexer><code><![CDATA[public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                      "protected boolean yyWrap () { setBOL (" + value + "); return true; }]]></code></cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        GeneratedCode lexer = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "WrapEndLexer", "-lexertable", m_table, "-eob", m_eob);
        for (String input : new String[] { "", "x", "\n" })
        {
            Assertions.assertEquals (GeneratedCode.list (String.valueOf (value)), lexer.newInstance ().lex (input), input);
        }
    }
}

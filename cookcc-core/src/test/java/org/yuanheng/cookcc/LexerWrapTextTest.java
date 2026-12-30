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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedClass;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests yyWrap () when it takes the text of a token that is being matched out of
 * the buffer.  The lexer matches again from the start of the new text.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "table={0}, eob={1}")
@MethodSource ("parameters")
public class LexerWrapTextTest
{
    private static final String POP = "if (yyInputStackSize () == 0) return true; yyPopInput (); return false;";

    @TempDir
    public File m_folder;

    private final String m_table;
    private final String m_eob;

    public LexerWrapTextTest (String table, String eob)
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

    /**
     * Generates a lexer that records the text of its tokens.  A . marks the
     * tokens of the rule for one character.
     *
     * @param   patterns
     *          more rules: the name to record and the pattern of each.
     * @param   wrap
     *          the code of yyWrap (), which counts its calls in m_wraps.
     */
    private GeneratedCode lexer (String[] patterns, String wrap) throws Exception
    {
        StringBuilder text = new StringBuilder ("<cookcc><lexer yywrap=\"true\" position=\"true\"><state name=\"INITIAL\">");
        for (int i = 0; i < patterns.length; i += 2)
        {
            text.append (rule (patterns[i + 1], "add (\"" + patterns[i] + "\");"));
        }
        text.append (rule (".|\\n", "add (\".\");")).append (rule ("<<EOF>>", "out.add (\"end\"); return 0;"));
        text.append ("</state><state name=\"S\">").append (rule (".|\\n", "add (\"S\");")).append (rule ("<<EOF>>", "out.add (\"S end\"); return 0;"));
        text.append ("</state></lexer><code><![CDATA[\n" +
                     "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                     "public int m_wraps;\n" +
                     "private void add (String name) { out.add (name + yyText ().replace ('\\0', '0') + '@' + yyOffset ()); }\n" +
                     "protected boolean yyWrap () throws java.io.IOException { ++m_wraps; " + wrap + " }\n" +
                     "private static java.io.InputStream text (String text) { return new java.io.ByteArrayInputStream (text.getBytes ()); }\n" +
                     "]]></code></cookcc>");
        File file = new File (m_folder, "lexer.xcc");
        Files.write (file.toPath (), text.toString ().getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "WrapTextLexer", "-lexertable", m_table, "-eob", m_eob);
    }

    private static void check (GeneratedCode lexer, String input, int wraps, String... out) throws Exception
    {
        for (int size : new int[] { 1, 2, 3, 4096 })
        {
            GeneratedCode code = lexer.newInstance ();
            code.getInstance ().getClass ().getMethod ("setBufferSize", int.class).invoke (code.getInstance (), size);
            code.setInput (input);
            Assertions.assertEquals (0, code.call ("yyLex"));
            Assertions.assertEquals (GeneratedCode.list (out), code.getOut (), input + ", " + size);
            Assertions.assertEquals (wraps, code.getField ("m_wraps"), input + ", " + size);
        }
    }

    @Test
    public void testPushInput () throws Exception
    {
        String wrap = "if (m_wraps == 1) { yyPushInput (text (\"bc\")); return false; } " + POP;
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, wrap);
        // the a is matched after the pushed text, and yyWrap () is called again for it
        check (lexer, "a", 4, ".b@0", ".c@1", ".a@0", "end");
        // the lexer reads more before the action of these too
        check (lexer, "x", 4, ".b@0", ".c@1", ".x@0", "end");
        check (lexer, "ac", 4, ".b@0", ".c@1", "ac=ac@0", "end");

        // with a state in the middle that does not accept
        lexer = lexer (new String[] { "long=", "aabc" }, wrap);
        check (lexer, "aa", 5, ".b@0", ".c@1", ".a@0", ".a@1", "end");
        check (lexer, "aab", 5, ".b@0", ".c@1", ".a@0", ".a@1", ".b@2", "end");
    }

    /**
     * The new text is matched as a whole, also if it starts like the old one.
     */
    @Test
    public void testSameStart () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps == 1) { yyPushInput (text (\"acc\")); return false; } " + POP);
        check (lexer, "a", 4, "ac=ac@0", ".c@2", ".a@0", "end");
    }

    /**
     * The new text ends within a token too.
     */
    @Test
    public void testTwoSwitches () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps <= 2) { yyPushInput (text (m_wraps == 1 ? \"ba\" : \"c\")); return false; } " + POP);
        // the a of the first pushed text goes on in the text that yyPopInput () brings back
        check (lexer, "a", 6, ".b@0", ".c@0", ".a@1", ".a@0", "end");
    }

    @Test
    public void testResetBuffer () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps > 1) return true; yyResetBuffer (); setInput (text (\"bc\")); return false;");
        check (lexer, "a", 3, ".b@0", ".c@1", "end");
        lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps > 1) return true; reset (); setInput (text (\"bc\")); return false;");
        check (lexer, "a", 3, ".b@0", ".c@1", "end");
    }

    /**
     * yyWrap () drops the start of the token and there is no more input.
     */
    @Test
    public void testDropAtTheEnd () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "long=", "aabc" }, "yyResetBuffer (); return true;");
        check (lexer, "xaa", 1, ".x@0", "end");
        lexer = lexer (new String[] { "long=", "aabc" }, "yyResetBuffer (); begin (S); return true;");
        check (lexer, "xaa", 1, ".x@0", "S end");
    }

    /**
     * The text that yyPopInput () brings back is shorter than the dropped one.
     * It is matched before yyWrap () is called again.
     */
    @Test
    public void testDropThenPopInput () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "long=", "aabc", "<push>", "<push>" },
                                     "if (yyInputStackSize () == 0) return true; out.add (\"pop\"); yyResetBuffer (); yyPopInput (); return false;");
        GeneratedCode code = lexer.newInstance ();
        code.setInput ("x");
        code.getInstance ().getClass ().getMethod ("yyPushInput", java.io.InputStream.class).invoke (code.getInstance (), new java.io.ByteArrayInputStream ("aab".getBytes ()));
        Assertions.assertEquals (0, code.call ("yyLex"));
        Assertions.assertEquals (GeneratedCode.list ("pop", ".x@0", "end"), code.getOut ());

        // with the rest of the old input in the buffer
        lexer = lexer (new String[] { "long=", "aabc" },
                       "if (m_wraps == 1) { yyPushInput (text (\"aab\")); return false; } if (yyInputStackSize () == 0) return true; yyResetBuffer (); yyPopInput (); return false;");
        check (lexer, "a", 4, ".a@0", "end");
    }

    /**
     * begin () and setBOL () are for the first token of the new text.
     */
    @Test
    public void testBeginAndSetBOL () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps > 1) return true; yyResetBuffer (); begin (S); setInput (text (\"bc\")); return false;");
        check (lexer, "a", 3, "Sb@0", "Sc@1", "S end");

        for (String calls : new String[] { "yyPushInput (text (\"bb\")); setBOL (true);", "setBOL (true); yyPushInput (text (\"bb\"));" })
        {
            lexer = lexer (new String[] { "ac=", "ac", "^", "^b" }, "if (m_wraps == 1) { " + calls + " return false; } " + POP);
            check (lexer, "xa", 4, ".x@0", "^b@0", ".b@1", ".a@1", "end");
        }
        lexer = lexer (new String[] { "ac=", "ac", "^", "^b" }, "if (m_wraps == 1) { yyPushInput (text (\"bb\")); setBOL (false); return false; } " + POP);
        check (lexer, "a", 4, ".b@0", ".b@1", ".a@0", "end");
    }

    /**
     * A \0 in the token takes the slower way with an end-of-buffer check.
     */
    @Test
    public void testNul () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "nul=", "\\0ac" }, "if (m_wraps == 1) { yyPushInput (text (\"bc\")); return false; } " + POP);
        check (lexer, "\0a", 5, ".b@0", ".c@1", ".0@0", ".a@1", "end");
        lexer = lexer (new String[] { "nul=", "\\0ac" }, "if (m_wraps > 1) return true; yyResetBuffer (); begin (S); setInput (text (\"\\0ac\")); return false;");
        check (lexer, "\0a", 3, "S0@0", "Sa@1", "Sc@2", "S end");
        lexer = lexer (new String[] { "nul=", "\\0ac" }, "yyResetBuffer (); return true;");
        check (lexer, "\0a", 1, "end");
    }

    /**
     * The text comes back before yyWrap () returns or in a later call, so the
     * token goes on in its state.
     */
    @Test
    public void testTextComesBack () throws Exception
    {
        String[] patterns = { "ac=", "ac", "nul=", "\\0ac" };
        for (String calls : new String[] { "yyPushInput (text (\"x\")); yyPopInput ();", "yyPushInput (text (\"x\")); yyResetBuffer (); yyPopInput ();" })
        {
            GeneratedCode lexer = lexer (patterns, "if (m_wraps > 1) return true; " + calls + " setInput (text (\"c\")); begin (S); return false;");
            check (lexer, "a", 3, "ac=ac@0", "S end");
            check (lexer, "\0a", 3, "nul=0ac@0", "S end");
        }
        // the text comes back with the last input: yyWrap () is called again for <<EOF>> only
        GeneratedCode lexer = lexer (patterns, "out.add (\"wrap\"); if (m_wraps == 1) { yyPushInput (text (\"\")); return false; } if (m_wraps == 2) yyPopInput (); return true;");
        check (lexer, "a", 3, "wrap", "wrap", ".a@0", "wrap", "end");
        check (lexer, "\0a", 4, "wrap", "wrap", ".0@0", "wrap", ".a@1", "wrap", "end");
    }

    /**
     * yyWrap () returns true, but brings back text, which is matched first.
     */
    @Test
    public void testTextWithoutMoreInput () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac" }, "if (m_wraps == 1) { yyPushInput (text (\"\")); setInput (text (\"b\")); return false; } if (yyInputStackSize () > 0) yyPopInput (); return true;");
        check (lexer, "xa", 4, ".x@0", ".b@0", ".a@1", "end");
    }

    /**
     * A setBOL () call for what comes after the token stays with its text.
     */
    @Test
    public void testSetBOLWithSeveralWraps () throws Exception
    {
        String[] patterns = { "ac=", "ac", "^", "^b" };
        GeneratedCode lexer = lexer (patterns, "switch (m_wraps) { case 1: setInput (text (\"\")); setBOL (true); return false; case 2: yyPushInput (text (\"\")); return false; " +
                                               "case 3: yyPopInput (); return false; case 4: setInput (text (\"b\")); return false; default: return true; }");
        check (lexer, "xa", 6, ".x@0", ".a@1", "^b@0", "end");
        // the pushed input is empty, so the call is for the text that comes back
        for (String value : new String[] { "true", "false" })
        {
            lexer = lexer (new String[] { "^", "^bb", "bb=", "bbc?" }, "if (m_wraps == 1) { setInput (text (\"b\")); yyPushInput (text (\"\")); setBOL (" + value + "); return false; } " + POP);
            check (lexer, "xbb", 4, ".x@0", value.equals ("true") ? "^bb@1" : "bb=bb@1", ".b@0", "end");
            check (lexer, "bb", 4, value.equals ("true") ? "^bb@0" : "bb=bb@0", ".b@0", "end");
        }
        // the text does not come back, so the call does not count
        lexer = lexer (patterns, "switch (m_wraps) { case 1: setInput (text (\"\")); setBOL (true); return false; " +
                                 "case 2: yyResetBuffer (); setInput (text (\"bb\")); return false; default: return true; }");
        check (lexer, "xa", 4, ".x@0", ".b@0", ".b@1", "end");
    }

    /**
     * setBOL () with an empty input is for the text that comes back, and yyWrap ()
     * returns true.  The token is matched again without another yyWrap () call,
     * which could go on forever.
     */
    @Test
    public void testSetBOLAtTheEnd () throws Exception
    {
        String[] patterns = { "^", "^b", "nul^", "^\\0a", "nul=", "\\0ac?" };
        for (String value : new String[] { "true", "false" })
        {
            boolean bol = value.equals ("true");
            GeneratedCode lexer = lexer (patterns, "if (m_wraps > 20) throw new IllegalStateException (); if (yyInputStackSize () == 0 && m_wraps < 4) { yyPushInput (text (\"\")); setBOL (" + value + "); return false; } " +
                                                   "if (yyInputStackSize () > 0) yyPopInput (); return true;");
            check (lexer, "xb", 4, ".x@0", bol ? "^b@1" : ".b@1", "end");
            check (lexer, "b", 4, bol ? "^b@0" : ".b@0", "end");
            check (lexer, "x\0a", 4, ".x@0", bol ? "nul^0a@1" : "nul=0a@1", "end");
        }
    }

    /**
     * The token matched again after setBOL () keeps its state.
     */
    @Test
    public void testSetBOLAndBegin () throws Exception
    {
        String[] patterns = { "ac=", "ac", "^", "^a", "nul^", "^\\0a", "nul=", "\\0ac?" };
        for (String wrap : new String[] {
                 "if (m_wraps == 1) { yyPushInput (text (\"\")); setBOL (true); return false; } if (m_wraps == 2) { yyPopInput (); begin (S); } return true;",
                 "if (m_wraps == 1) { yyPushInput (text (\"\")); setBOL (true); begin (S); return false; } if (m_wraps == 2) yyPopInput (); return true;",
                 "if (m_wraps == 1) { yyPushInput (text (\"\")); setBOL (true); begin (S); return false; } if (m_wraps == 2) { yyPopInput (); return false; } return true;" })
        {
            GeneratedCode lexer = lexer (patterns, wrap);
            int wraps = wrap.endsWith ("return false; } return true;") ? 4 : 3;
            check (lexer, "xa", wraps, ".x@0", "^a@1", "S end");
            check (lexer, "x\0a", wraps, ".x@0", "nul^0a@1", "S end");
        }
        // the token goes on in the input after the one that comes back
        GeneratedCode lexer = lexer (patterns, "if (m_wraps == 1) { setInput (text (\"c\")); yyPushInput (text (\"\")); setBOL (false); begin (S); return false; } if (m_wraps == 2) { yyPopInput (); return false; } return true;");
        check (lexer, "a", 4, "ac=ac@0", "S end");
        check (lexer, "\0a", 4, "nul=0ac@0", "S end");
    }

    /**
     * After reset (), the next input is at the beginning of a line.
     */
    @Test
    public void testResetAndSetBOL () throws Exception
    {
        String[] patterns = { "ac=", "ac", "^", "^b" };
        GeneratedCode lexer = lexer (patterns, "if (m_wraps == 1) { setInput (text (\"\")); setBOL (false); return false; } if (m_wraps > 2) return true; reset (); setInput (text (\"bb\")); return false;");
        check (lexer, "xa", 4, ".x@0", "^b@0", ".b@1", "end");
        check (lexer, "", 4, "^b@0", ".b@1", "end");
        lexer = lexer (patterns, "if (m_wraps > 1) return true; reset (); setBOL (false); setInput (text (\"bb\")); return false;");
        check (lexer, "a", 3, ".b@0", ".b@1", "end");
    }

    /**
     * The lines that yyWrap () drops count for the token after them.
     */
    @Test
    public void testDroppedLines () throws Exception
    {
        File file = new File (m_folder, "lines.xcc");
        String text = "<cookcc><lexer yywrap=\"true\" linemode=\"true\">" + rule ("<", "add (); yyPushInput (text (m_text));") + rule ("ac|.", "add ();") + rule ("\\n", "") +
                      rule ("<<EOF>>", "add (); return 0;") + "</lexer><code><![CDATA[public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                      "public String m_text = \"\"; private int m_wraps;\n" +
                      "private void add () { out.add ((yyLength () == 0 ? \"end\" : yyText ()) + getLineNumber ()); }\n" +
                      "private static java.io.InputStream text (String text) { return new java.io.ByteArrayInputStream (text.getBytes ()); }\n" +
                      "protected boolean yyWrap () { if (++m_wraps > 1) return true; yyPopInput (); yyResetBuffer (); setInput (text (m_next)); return false; }\n" +
                      "public String m_next = \"b\\nc\";]]></code></cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        GeneratedCode lexer = GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "DroppedLinesLexer", "-lexertable", m_table, "-eob", m_eob);
        for (String pushed : new String[] { "", "a", "\0a" })
        {
            GeneratedCode code = lexer.newInstance ();
            code.getInstance ().getClass ().getField ("m_text").set (code.getInstance (), pushed);
            String first = pushed.length () == 2 ? "\0001" : null;
            List<String> out = code.lex ("<\nz");
            Assertions.assertEquals (first == null ? GeneratedCode.list ("<1", "b2", "c3", "end3") : GeneratedCode.list ("<1", first, "b2", "c3", "end3"), out, pushed);
            // no more input after the dropped line
            code = lexer.newInstance ();
            code.getInstance ().getClass ().getField ("m_text").set (code.getInstance (), pushed);
            code.getInstance ().getClass ().getField ("m_next").set (code.getInstance (), "");
            out = code.lex ("<\nz");
            Assertions.assertEquals (first == null ? GeneratedCode.list ("<1", "end2") : GeneratedCode.list ("<1", first, "end2"), out, pushed);
        }
    }

    /**
     * Reading the new text fails after its first character.  The token is
     * matched again, with the status that setBOL () gave it.
     */
    @Test
    public void testException () throws Exception
    {
        String failing = "new java.io.ByteArrayInputStream (\"bb\".getBytes ()) { boolean m_failed; " +
                         "public int read (byte[] b, int offset, int length) { if (pos == 1 && !m_failed) { m_failed = true; throw new IllegalStateException (); } return super.read (b, offset, 1); } }";
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac", "nul=", "\\0ac", "^", "^b" },
                                     "if (m_wraps > 1) return true; yyResetBuffer (); setInput (" + failing + "); setBOL (true); return false;");
        for (String input : new String[] { "xa", "x\0a" })
        {
            GeneratedCode code = lexer.newInstance ();
            code.setInput (input);
            Assertions.assertThrows (IllegalStateException.class, () -> code.call ("yyLex"));
            Assertions.assertEquals (0, code.call ("yyLex"));
            Assertions.assertEquals (GeneratedCode.list (".x@0", "^b@0", ".b@1", "end"), code.getOut (), input);
        }
    }

    /**
     * setInput () leaves the text in the buffer, so the token goes on.
     */
    @Test
    public void testSetInput () throws Exception
    {
        GeneratedCode lexer = lexer (new String[] { "ac=", "ac", "nul=", "\\0ac" }, "if (m_wraps > 1) return true; setInput (text (\"cb\")); return false;");
        check (lexer, "a", 3, "ac=ac@0", ".b@1", "end");
        check (lexer, "\0a", 3, "nul=0ac@0", ".b@1", "end");
        check (lexer, "x", 3, ".x@0", ".c@0", ".b@1", "end");
    }
}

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
 * Tests the token positions when an action changes the input, the buffer or the
 * length of the token.  Each position is written as
 * name:line:column@offset-endline:endcolumn@endoffset.
 *
 * @author  Heng Yuan
 */
@ParameterizedClass (name = "table={0}, eob={1}")
@MethodSource ("parameters")
public class LexerPositionActionTest
{
    private static final int[] SIZES = { 1, 2, 3, 4096 };
    /** A buffer that has the whole input before the first action. */
    private static final int[] LARGE = { 4096 };

    @TempDir
    public File m_folder;

    private final String m_table;
    private final String m_eob;

    public LexerPositionActionTest (String table, String eob)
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

    private GeneratedCode generate (String text) throws Exception
    {
        File file = new File (m_folder, "lexer.xcc");
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "PositionActionLexer", "-lexertable", m_table, "-eob", m_eob);
    }

    /**
     * Generates a lexer that records the position of the letters and the end.
     */
    private GeneratedCode lexer (String... rules) throws Exception
    {
        StringBuilder text = new StringBuilder ("<cookcc><lexer position=\"true\" yywrap=\"true\">");
        for (int i = 0; i < rules.length; i += 2)
        {
            text.append (rule (rules[i], rules[i + 1]));
        }
        text.append (rule ("[a-z]", "add ();")).append (rule ("\\n", "")).append (rule ("<<EOF>>", "add (); return 0;"));
        text.append ("</lexer><code><![CDATA[\n" +
                     "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                     "private void add () { out.add (yyInputName () + ':' + yyLine () + ':' + yyColumn () + '@' + yyOffset () + '-' + yyEndLine () + ':' + yyEndColumn () + '@' + yyEndOffset ()); }\n" +
                     "protected boolean yyWrap () { if (yyInputStackSize () == 0) return true; yyPopInput (); return false; }\n" +
                     "private static java.io.InputStream text (String text) { return new java.io.ByteArrayInputStream (text.getBytes ()); }\n" +
                     "public int next () throws java.io.IOException { return yyLex (); }\n" +
                     "]]></code></cookcc>");
        return generate (text.toString ());
    }

    private static void check (GeneratedCode lexer, int[] sizes, String input, String... out) throws Exception
    {
        for (int size : sizes)
        {
            GeneratedCode code = lexer.newInstance ();
            code.getInstance ().getClass ().getMethod ("setBufferSize", int.class).invoke (code.getInstance (), size);
            code.setInput (input);
            Assertions.assertEquals (0, code.call ("next"));
            Assertions.assertEquals (GeneratedCode.list (out), code.getOut (), input + ", " + size);
        }
    }

    /**
     * The text that yyResetBuffer () drops is not a part of the token, but it
     * counts for the next one.
     */
    @Test
    public void testResetBuffer () throws Exception
    {
        GeneratedCode lexer = lexer ("<drop>", "yyResetBuffer (); add (); yyResetBuffer (); add ();",
                                     "<set>", "yyResetBuffer (); setInput (text (\"z\"), \"new\"); add ();",
                                     "<after>", "setInput (text (\"z\"), \"new\"); yyResetBuffer (); add ();",
                                     "<push>", "yyResetBuffer (); yyPushInput (text (\"x\"), \"in\"); add ();");
        check (lexer, LARGE, "<drop>b\nc", "null:1:1@0-1:7@6", "null:1:1@0-1:7@6", "null:2:2@9-2:2@9");
        // nothing to drop
        check (lexer, SIZES, "<drop>", "null:1:1@0-1:7@6", "null:1:1@0-1:7@6", "null:1:7@6-1:7@6");
        check (lexer, LARGE, "<set>b\nc", "null:1:1@0-1:6@5", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        check (lexer, LARGE, "<after>b\nc", "null:1:1@0-1:8@7", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        // the old input goes on after what was dropped
        check (lexer, LARGE, "<push>b\nc", "null:1:1@0-1:7@6", "in:1:1@0-1:2@1", "null:2:2@9-2:2@9");
        // the rest of the input is read after what was dropped, "<drop>b"
        check (lexer, new int[] { 7 }, "<drop>b\nc", "null:1:1@0-1:7@6", "null:1:1@0-1:7@6", "null:2:1@8-2:2@9", "null:2:2@9-2:2@9");
    }

    /**
     * yyLess () after setInput (): the text given back is from the old input.
     */
    @Test
    public void testLessAfterSetInput () throws Exception
    {
        GeneratedCode lexer = lexer ("abc", "add (); setInput (text (\"z\"), \"new\"); add (); yyLess (1); add ();",
                                     "a\\nc", "setInput (text (\"y\"), \"one\"); setInput (text (\"z\"), \"two\"); yyLess (2); add (); yyLess (1); add ();");
        check (lexer, SIZES, "abc", "null:1:1@0-1:4@3", "null:1:1@0-1:4@3", "null:1:1@0-1:2@1",
               "null:1:2@1-1:3@2", "null:1:3@2-1:4@3", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        // the d is in the buffer already
        check (lexer, LARGE, "abcd", "null:1:1@0-1:4@3", "null:1:1@0-1:4@3", "null:1:1@0-1:2@1",
               "null:1:2@1-1:3@2", "null:1:3@2-1:4@3", "null:1:4@3-1:5@4", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        // over a new line, and nothing is read from the input "one"
        check (lexer, SIZES, "a\nc", "null:1:1@0-2:1@2", "null:1:1@0-1:2@1", "null:2:1@2-2:2@3", "two:1:1@0-1:2@1", "two:1:2@1-1:2@1");
    }

    /**
     * Without yyLess (), the position of the token stays the same as well.
     */
    @Test
    public void testSwitch () throws Exception
    {
        GeneratedCode lexer = lexer ("<set>", "setInput (text (\"z\"), \"new\"); add ();",
                                     "<push>", "yyPushInput (text (\"x\\ny\"), \"in\"); add ();",
                                     "<two>", "yyPushInput (text (\"x\"), \"in\"); yyPushInput (text (\"y\"), \"deep\"); add ();");
        check (lexer, SIZES, "<set>", "null:1:1@0-1:6@5", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        check (lexer, LARGE, "<set>b", "null:1:1@0-1:6@5", "null:1:6@5-1:7@6", "new:1:1@0-1:2@1", "new:1:2@1-1:2@1");
        check (lexer, SIZES, "a\n<push>b", "null:1:1@0-1:2@1", "null:2:1@2-2:7@8", "in:1:1@0-1:2@1", "in:2:1@2-2:2@3", "null:2:7@8-2:8@9", "null:2:8@9-2:8@9");
        check (lexer, SIZES, "<two>b", "null:1:1@0-1:6@5", "deep:1:1@0-1:2@1", "in:1:1@0-1:2@1", "null:1:6@5-1:7@6", "null:1:7@6-1:7@6");
    }

    /**
     * A parse that starts after a token of yyLex (), which looked past its end
     * and found the next input.  A symbol without text is where the first token is.
     */
    @Test
    public void testParseAfterToken () throws Exception
    {
        GeneratedCode parser = generate ("<cookcc><tokens>A B</tokens><lexer position=\"true\" yywrap=\"true\">" +
            rule ("a+", "return A;") + rule ("b", "return B;") + rule ("<<EOF>>", "return 0;") + "</lexer><parser>" +
            "<grammar rule=\"s\"><rhs>e B</rhs><action>add (1); add (2);</action>" +
            "<rhs>e B B</rhs><action>add (1); add (2); add (3);</action></grammar><grammar rule=\"e\"><rhs></rhs></grammar></parser><code><![CDATA[\n" +
            "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
            "private boolean m_wrapped;\n" +
            "private void add (int i) { out.add (yyGetInputName (i) + ':' + yyGetLine (i) + ':' + yyGetColumn (i) + '@' + yyGetOffset (i)); }\n" +
            "protected boolean yyWrap () { if (m_wrapped) return true; m_wrapped = true; setInput (new java.io.ByteArrayInputStream (\"b\".getBytes ()), \"new\"); return false; }\n" +
            "public int next () throws java.io.IOException { yyLex (); out.add (String.valueOf (yyEndOffset ())); return yyParse (); }\n" +
            "]]></code></cookcc>");
        check (parser, SIZES, "aa", "2", "new:1:1@0", "new:1:1@0");
        // the first token is still in the old input
        check (parser, SIZES, "aab", "2", "null:1:3@2", "null:1:3@2", "new:1:1@0");
    }
}

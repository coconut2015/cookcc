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

import java.io.*;
import java.nio.file.Files;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Tests a lexer that goes on after an exception from its input, such as a timeout.
 *
 * @author  Heng Yuan
 */
public class LexerReadErrorTest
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
        String text = "<cookcc><lexer" + attributes + ">" + rules + "</lexer>" + code + "</cookcc>";
        Files.write (file.toPath (), text.getBytes ("UTF-8"));
        return GeneratedCode.generate (GeneratedCode.parseXml (file), m_folder, "TestLexer", options);
    }

    private static final String CODE = "<code><![CDATA[\n" +
                                        "public final java.util.List<String> out = new java.util.ArrayList<String> ();\n" +
                                        "private boolean m_wrapped;\n" +
                                        "protected boolean yyWrap () throws IOException { if (m_wrapped) return true; m_wrapped = true; throw new IOException (\"wrap\"); }\n" +
                                        "]]></code>";

    private static final String RULES = rule ("^[a-z]+", "out.add (\"BOL:\" + yyText ());") + rule ("[a-z]+", "out.add (\"MID:\" + yyText ());") +
                                        rule ("\\n", "out.add (\"NL\" + getLineNumber ());") + rule ("\\0", "out.add (\"NUL\");") +
                                        rule ("^<<EOF>>", "out.add (\"BOLEOF\"); return 0;") + rule ("<<EOF>>", "out.add (\"EOF\"); return 0;");

    /** Gives one byte at a time, and throws an exception once before the one at failAt. */
    private static InputStream input (final String text, final int failAt)
    {
        return new InputStream ()
        {
            private int m_pos;
            private boolean m_failed;

            @Override
            public int read () throws IOException
            {
                if (m_pos == failAt && !m_failed)
                {
                    m_failed = true;
                    throw new IOException ("timeout");
                }
                return m_pos == text.length () ? -1 : text.charAt (m_pos++);
            }

            @Override
            public int read (byte[] buffer, int offset, int length) throws IOException
            {
                int ch = read ();
                if (ch < 0)
                {
                    return -1;
                }
                buffer[offset] = (byte)ch;
                return 1;
            }
        };
    }

    private static List<String> lex (GeneratedCode lexer, String text, int failAt, int failures) throws Exception
    {
        GeneratedCode code = lexer.newInstance ();
        code.getInstance ().getClass ().getMethod ("setInput", InputStream.class).invoke (code.getInstance (), input (text, failAt));
        int count = 0;
        for (;;)
        {
            try
            {
                code.call ("yyLex");
                Assertions.assertEquals (failures, count);
                return code.getOut ();
            }
            catch (IOException ex)
            {
                ++count;
            }
        }
    }

    /**
     * The tokens are the same wherever the input fails: before, in or after a
     * token, and at the end.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testReadError (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" linemode=\"true\"", RULES, CODE, "-lexertable", table, "-eob", eob);
        String text = "ab\nab\0ab\n\nab";
        for (int failAt = 0; failAt <= text.length (); ++failAt)
        {
            Assertions.assertEquals (GeneratedCode.list ("BOL:ab", "NL1", "BOL:ab", "NUL", "MID:ab", "NL2", "NL3", "BOL:ab", "EOF"),
                                     lex (lexer, text, failAt, 1), "" + failAt);
        }
        Assertions.assertEquals (GeneratedCode.list ("BOLEOF"), lex (lexer, "", 0, 1));
    }

    /**
     * The same for an exception from yyWrap ().
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off", "ecs,on", "compressed,off", "compressed,on", "full,off", "full,on" })
    public void testWrapError (String table, String eob) throws Exception
    {
        GeneratedCode lexer = lexer (" linemode=\"true\" yywrap=\"true\"", RULES, CODE, "-lexertable", table, "-eob", eob);
        Assertions.assertEquals (GeneratedCode.list ("BOL:ab", "NL1", "BOLEOF"), lex (lexer, "ab\n", -1, 1));
        Assertions.assertEquals (GeneratedCode.list ("BOL:ab", "EOF"), lex (lexer, "ab", 1, 2));
        Assertions.assertEquals (GeneratedCode.list ("NL1", "BOL:ab", "NUL", "EOF"), lex (lexer, "\nab\0", 1, 2));
    }

    /**
     * yyWrap () calls setBOL () and then throws an exception.  The call is for
     * the first token after the switch, not for the one being matched.
     */
    @ParameterizedTest
    @CsvSource ({ "ecs,off,true", "ecs,on,true", "compressed,on,false", "full,off,false" })
    public void testSetBOLBeforeWrapError (String table, String eob, boolean bol) throws Exception
    {
        String code = CODE.replace ("m_wrapped = true;", "m_wrapped = true; setInput (new java.io.ByteArrayInputStream (\"!cd\".getBytes ())); setBOL (" + bol + ");");
        GeneratedCode lexer = lexer (" linemode=\"true\" yywrap=\"true\"",
                                     rule ("^!", "out.add (\"BOL:!\");") + rule ("!", "out.add (\"MID:!\");") + RULES,
                                     code, "-lexertable", table, "-eob", eob);
        String mark = bol ? "BOL:!" : "MID:!";
        Assertions.assertEquals (GeneratedCode.list ("NUL", "MID:ab", mark, "MID:cd", "EOF"), lex (lexer, "\0ab", -1, 1));
        Assertions.assertEquals (GeneratedCode.list ("BOL:ab", mark, "MID:cd", "EOF"), lex (lexer, "ab", -1, 1));
        Assertions.assertEquals (GeneratedCode.list ("BOL:ab", "NL1", mark, "MID:cd", "EOF"), lex (lexer, "ab\n", -1, 1));
    }
}
